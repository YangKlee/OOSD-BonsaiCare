package com.oosd.bonsaicare.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.InvalidObjectException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Constructor;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.LegacyPaymentMethod;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;

/**
 * Kiểm thử đơn vị cho {@link LegacyOrderPaymentMigrator} và tính bất biến của enum thanh toán D18.
 */
class LegacyOrderPaymentMigratorUnitTest {

	@ParameterizedTest
	@CsvSource({
			"COD, Thanh toán khi nhận hàng (COD), Nguyễn Minh An | 09•• ••• 678",
			"PAY_LATER, Mua trước trả sau, Kỳ hạn 14 ngày | Hạn 03/01/2027"
	})
	void migratesLegacySerializedBonsaiPaymentMethodAndIsIdempotent(
			String legacyMethodName,
			String description,
			String maskedSummary) throws Exception {
		byte[] legacyBlob = serializeLegacyBonsaiPaymentMethod(legacyMethodName, description, maskedSummary);

		// Xác nhận chính stream cea0ec9 này gây lỗi InvalidObjectException trên ObjectInputStream tiêu chuẩn.
		assertThatThrownBy(() -> deserializePlain(legacyBlob))
				.isInstanceOf(InvalidObjectException.class)
				.hasMessageContaining(legacyMethodName)
				.hasMessageContaining(PaymentMethodType.class.getName());

		byte[] migratedBlob = LegacyOrderPaymentMigrator.migratePaymentMethodBlobIfLegacy(legacyBlob, legacyMethodName);
		assertThat(migratedBlob).isNotNull();

		Object deserialized = deserializePlain(migratedBlob);
		assertThat(deserialized).isInstanceOf(LegacyPaymentMethod.class);
		LegacyPaymentMethod legacy = (LegacyPaymentMethod) deserialized;
		assertThat(legacy.getLegacyMethodCode()).isEqualTo(legacyMethodName);
		assertThat(legacy.getDescription()).isEqualTo(description);
		assertThat(legacy.getMaskedSummary()).isEqualTo(maskedSummary);

		// Chạy lại trên BLOB đã di trú phải là no-op (lũy đẳng).
		assertThat(LegacyOrderPaymentMigrator.migratePaymentMethodBlobIfLegacy(migratedBlob, legacyMethodName))
				.isNull();
	}

	@Test
	void leavesCurrentCounterPaymentMethodsUntouched() throws Exception {
		for (PaymentMethodType type : PaymentMethodType.values()) {
			byte[] blob = serializeObject(new BonsaiPaymentMethod(type, type.getDisplayName(), "Tóm tắt an toàn"));
			assertThat(LegacyOrderPaymentMigrator.migratePaymentMethodBlobIfLegacy(blob, type.name())).isNull();
		}
	}

	@Test
	void rejectsUnexpectedSerializedClassesOutsideAllowlist() throws Exception {
		byte[] unexpectedBlob = serializeObject(new HashMap<String, String>());
		assertThatThrownBy(() -> LegacyOrderPaymentMigrator.migratePaymentMethodBlobIfLegacy(unexpectedBlob, "COD"))
				.isInstanceOf(IllegalStateException.class)
				.hasCauseInstanceOf(InvalidClassException.class);
	}

	@Test
	void appendsDueDateIdempotentlyAndEnforcesMaxLength() {
		LocalDate dueDate = LocalDate.of(2027, 1, 3);

		assertThat(LegacyOrderPaymentMigrator.appendDueDateIfMissing(null, dueDate, "ord-1"))
				.isEqualTo("dueDate=2027-01-03");
		assertThat(LegacyOrderPaymentMigrator.appendDueDateIfMissing("termDays=14", dueDate, "ord-1"))
				.isEqualTo("termDays=14;dueDate=2027-01-03");
		assertThat(LegacyOrderPaymentMigrator.appendDueDateIfMissing("termDays=14;", dueDate, "ord-1"))
				.isEqualTo("termDays=14;dueDate=2027-01-03");
		assertThat(LegacyOrderPaymentMigrator.appendDueDateIfMissing("{\"termDays\":\"14\"}", dueDate, "ord-1"))
				.isEqualTo("{\"termDays\":\"14\",\"dueDate\":\"2027-01-03\"}");

		// Đã có hạn thanh toán -> không ghi đè hoặc nhân đôi.
		assertThat(LegacyOrderPaymentMigrator.appendDueDateIfMissing("termDays=14;dueDate=2027-01-03", dueDate, "ord-1"))
				.isNull();
		assertThat(LegacyOrderPaymentMigrator.appendDueDateIfMissing("{\"due_date\":\"2027-01-03\"}", dueDate, "ord-1"))
				.isNull();

		// Vượt quá 1000 ký tự -> bỏ qua an toàn thay vì làm lỗi cắt chuỗi SQL.
		String nearLimit = "termDays=" + "1".repeat(985);
		assertThat(LegacyOrderPaymentMigrator.appendDueDateIfMissing(nearLimit, dueDate, "ord-1")).isNull();
	}

	@Test
	void keepsOnlyThreeCounterPaymentMethodsAndTwoPaymentStatuses() {
		assertThat(PaymentMethodType.values()).containsExactlyInAnyOrder(
				PaymentMethodType.CASH,
				PaymentMethodType.CREDIT_CARD,
				PaymentMethodType.BANK_TRANSFER_QR);
		assertThat(PaymentStatus.values()).containsExactlyInAnyOrder(
				PaymentStatus.PAID,
				PaymentStatus.FAILED);
	}

	@Test
	void bonsaiOrderConstructorsOnlyAcceptCounterPaymentMethodAndStatus() {
		assertThat(BonsaiPaymentMethod.class.isAssignableFrom(LegacyPaymentMethod.class)).isFalse();
		for (Constructor<?> constructor : BonsaiOrder.class.getConstructors()) {
			assertThat(constructor.getParameterTypes())
					.doesNotContain(LegacyPaymentMethod.class)
					.contains(BonsaiPaymentMethod.class, PaymentStatus.class);
		}
	}

	private static byte[] serializeLegacyBonsaiPaymentMethod(
			String legacyMethodName,
			String description,
			String maskedSummary) throws IOException {
		byte[] baseBytes = serializeObject(new BonsaiPaymentMethod(PaymentMethodType.CASH, description, maskedSummary));
		return replaceSerializedEnumString(baseBytes, "CASH", legacyMethodName);
	}

	private static byte[] serializeObject(Object value) throws IOException {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
			oos.writeObject(value);
			oos.flush();
		}
		return baos.toByteArray();
	}

	private static Object deserializePlain(byte[] blob) throws IOException, ClassNotFoundException {
		try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(blob))) {
			return ois.readObject();
		}
	}

	private static byte[] replaceSerializedEnumString(byte[] data, String oldName, String newName) {
		byte[] target = encodeTcString(oldName);
		byte[] replacement = encodeTcString(newName);
		int matchIndex = -1;
		int matchCount = 0;
		for (int i = 0; i <= data.length - target.length; i++) {
			boolean matches = true;
			for (int j = 0; j < target.length; j++) {
				if (data[i + j] != target[j]) {
					matches = false;
					break;
				}
			}
			if (matches) {
				matchIndex = i;
				matchCount++;
			}
		}
		assertThat(matchCount)
				.as("Phải tìm thấy đúng một token TC_STRING cho hằng enum '%s'", oldName)
				.isEqualTo(1);
		ByteArrayOutputStream out = new ByteArrayOutputStream(data.length - target.length + replacement.length);
		out.write(data, 0, matchIndex);
		out.write(replacement, 0, replacement.length);
		out.write(data, matchIndex + target.length, data.length - matchIndex - target.length);
		return out.toByteArray();
	}

	private static byte[] encodeTcString(String value) {
		byte[] utf8 = value.getBytes(StandardCharsets.UTF_8);
		byte[] encoded = new byte[3 + utf8.length];
		encoded[0] = 0x74; // ObjectStreamConstants.TC_STRING
		encoded[1] = (byte) ((utf8.length >>> 8) & 0xFF);
		encoded[2] = (byte) (utf8.length & 0xFF);
		System.arraycopy(utf8, 0, encoded, 3, utf8.length);
		return encoded;
	}

}
