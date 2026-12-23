package com.oosd.bonsaicare.config;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.InvalidObjectException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.ObjectStreamField;
import java.io.Serial;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.salespointframework.payment.PaymentMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.LegacyPaymentMethod;
import com.oosd.bonsaicare.model.PaymentMethodType;

/**
 * Bộ di trú lũy đẳng lúc khởi động cho dữ liệu đơn hàng cũ ({@code COD}, {@code PAY_LATER})
 * được tạo trước quyết định D18 (commit {@code cea0ec9}).
 *
 * <p>Thành phần này triển khai {@link SmartInitializingSingleton} (KHÔNG triển khai
 * {@link org.salespointframework.core.DataInitializer} để không xung đột bean duy nhất trong test).
 * Với mỗi bản ghi {@code ORDERS} có BLOB {@code payment_method} chứa {@code BonsaiPaymentMethod}
 * tham chiếu hằng enum đã bị gỡ khỏi {@link PaymentMethodType}, bộ di trú giải tuần tự hóa an toàn
 * bằng danh sách trắng và ghi lại dưới dạng {@link LegacyPaymentMethod}. Nếu cột cũ
 * {@code payment_due_date} tồn tại, ngày đến hạn của đơn {@code PAY_LATER} được bảo toàn vào
 * {@code payment_details_snapshot}. Các cột {@code payment_method_type} và {@code payment_status}
 * được giữ nguyên để đảm bảo lịch sử (BR-08) và tương thích ràng buộc {@code CHECK} cũ.
 */
@Component
public class LegacyOrderPaymentMigrator implements SmartInitializingSingleton {

	private static final Logger LOG = LoggerFactory.getLogger(LegacyOrderPaymentMigrator.class);
	private static final int MAX_SNAPSHOT_LENGTH = 1000;
	private static final Set<String> DUE_DATE_KEYS = Set.of(
			"duedate", "due_date", "paymentduedate", "payment_due_date", "hanthanhtoan");
	private static final Pattern JSON_KEY_PATTERN = Pattern.compile("\"([^\"]+)\"\\s*:");

	private final JdbcTemplate jdbcTemplate;
	private final TransactionTemplate transactionTemplate;

	public LegacyOrderPaymentMigrator(DataSource dataSource, PlatformTransactionManager transactionManager) {
		this.jdbcTemplate = new JdbcTemplate(dataSource);
		this.transactionTemplate = new TransactionTemplate(transactionManager);
	}

	@Override
	public void afterSingletonsInstantiated() {
		migrate();
	}

	/**
	 * Thực thi di trú dữ liệu thanh toán cũ trong một giao dịch.
	 *
	 * @return số dòng {@code ORDERS} đã được cập nhật
	 */
	public int migrate() {
		Integer updated = transactionTemplate.execute(status -> doMigrate());
		return updated == null ? 0 : updated;
	}

	private int doMigrate() {
		TableSchemaInfo tableInfo = jdbcTemplate.execute((ConnectionCallback<TableSchemaInfo>) this::inspectOrdersTable);
		if (tableInfo == null) {
			return 0;
		}

		String selectSql = tableInfo.hasPaymentDueDate()
				? "SELECT order_id, payment_method, payment_method_type, payment_details_snapshot, payment_due_date FROM "
						+ tableInfo.tableName()
				: "SELECT order_id, payment_method, payment_method_type, payment_details_snapshot FROM "
						+ tableInfo.tableName();

		List<PendingMigration> pendingMigrations = jdbcTemplate.query(selectSql, (rs, rowNum) -> {
			String orderId = rs.getString("order_id");
			byte[] blob = rs.getBytes("payment_method");
			String methodTypeCode = rs.getString("payment_method_type");
			String snapshot = rs.getString("payment_details_snapshot");
			LocalDate dueDate = null;
			if (tableInfo.hasPaymentDueDate()) {
				Date sqlDate = rs.getDate("payment_due_date");
				if (sqlDate != null) {
					dueDate = sqlDate.toLocalDate();
				}
			}

			MigrationResult blobResult = migratePaymentMethodBlobIfLegacyInternal(blob, methodTypeCode);
			String effectiveMethodCode = blobResult.migratedMethodCode() != null
					? blobResult.migratedMethodCode()
					: methodTypeCode;
			String updatedSnapshot = null;
			if (dueDate != null && "PAY_LATER".equalsIgnoreCase(trimToNull(effectiveMethodCode))) {
				updatedSnapshot = appendDueDateIfMissing(snapshot, dueDate, orderId);
			}

			if (blobResult.migratedBlob() == null && updatedSnapshot == null) {
				return null;
			}
			return new PendingMigration(orderId, blobResult.migratedBlob(), updatedSnapshot);
		});

		String updateBothSql = "UPDATE " + tableInfo.tableName()
				+ " SET payment_method = ?, payment_details_snapshot = ? WHERE order_id = ?";
		String updateBlobOnlySql = "UPDATE " + tableInfo.tableName()
				+ " SET payment_method = ? WHERE order_id = ?";
		String updateSnapshotOnlySql = "UPDATE " + tableInfo.tableName()
				+ " SET payment_details_snapshot = ? WHERE order_id = ?";

		int migratedCount = 0;
		for (PendingMigration migration : pendingMigrations) {
			if (migration == null) {
				continue;
			}
			if (migration.migratedBlob() != null && migration.updatedSnapshot() != null) {
				migratedCount += jdbcTemplate.update(updateBothSql, ps -> {
					ps.setBytes(1, migration.migratedBlob());
					ps.setString(2, migration.updatedSnapshot());
					ps.setString(3, migration.orderId());
				});
			} else if (migration.migratedBlob() != null) {
				migratedCount += jdbcTemplate.update(updateBlobOnlySql, ps -> {
					ps.setBytes(1, migration.migratedBlob());
					ps.setString(2, migration.orderId());
				});
			} else if (migration.updatedSnapshot() != null) {
				migratedCount += jdbcTemplate.update(updateSnapshotOnlySql, ps -> {
					ps.setString(1, migration.updatedSnapshot());
					ps.setString(2, migration.orderId());
				});
			}
		}

		if (migratedCount > 0) {
			LOG.info("Đã di trú an toàn {} bản ghi đơn hàng có phương thức thanh toán lịch sử.", migratedCount);
		}
		return migratedCount;
	}

	private TableSchemaInfo inspectOrdersTable(Connection connection) throws SQLException {
		DatabaseMetaData meta = connection.getMetaData();
		String catalog = connection.getCatalog();
		String schema = connection.getSchema();
		String discoveredTable = null;

		try (ResultSet tables = meta.getTables(catalog, schema, "%", new String[] { "TABLE" })) {
			while (tables.next()) {
				String tableName = tables.getString("TABLE_NAME");
				if ("orders".equalsIgnoreCase(tableName)) {
					discoveredTable = tableName;
					break;
				}
			}
		}

		if (discoveredTable == null || (!"orders".equals(discoveredTable) && !"ORDERS".equals(discoveredTable))) {
			return null;
		}

		Set<String> columns = new HashSet<>();
		try (ResultSet cols = meta.getColumns(catalog, schema, discoveredTable, "%")) {
			while (cols.next()) {
				String columnName = cols.getString("COLUMN_NAME");
				if (columnName != null) {
					columns.add(columnName.toLowerCase(Locale.ROOT));
				}
			}
		}

		if (!columns.contains("order_id")
				|| !columns.contains("payment_method")
				|| !columns.contains("payment_method_type")
				|| !columns.contains("payment_details_snapshot")) {
			return null;
		}
		return new TableSchemaInfo(discoveredTable, columns.contains("payment_due_date"));
	}

	/**
	 * Chuyển đổi BLOB {@code BonsaiPaymentMethod} cũ chứa hằng enum đã gỡ sang {@link LegacyPaymentMethod}.
	 * Trả về {@code null} nếu BLOB hiện đã hợp lệ hoặc rỗng.
	 */
	static byte[] migratePaymentMethodBlobIfLegacy(byte[] blob, String fallbackMethodTypeCode) {
		return migratePaymentMethodBlobIfLegacyInternal(blob, fallbackMethodTypeCode).migratedBlob();
	}

	private static MigrationResult migratePaymentMethodBlobIfLegacyInternal(
			byte[] blob,
			String fallbackMethodTypeCode) {
		if (blob == null || blob.length == 0) {
			return MigrationResult.NO_CHANGE;
		}
		try {
			tryDeserializeCurrentPaymentMethod(blob);
			return MigrationResult.NO_CHANGE;
		} catch (InvalidObjectException ex) {
			LegacySerializedPaymentMethod legacyRaw = deserializeLegacyBonsaiPaymentMethod(blob);
			String legacyCode = trimToNull(legacyRaw.methodType != null ? legacyRaw.methodType.name() : null);
			if (legacyCode == null) {
				legacyCode = trimToNull(fallbackMethodTypeCode);
			}
			if (legacyCode == null) {
				throw new IllegalStateException(
						"Không thể xác định mã phương thức thanh toán lịch sử từ BLOB đơn hàng cũ.", ex);
			}
			LegacyPaymentMethod replacement = new LegacyPaymentMethod(
					legacyCode,
					legacyRaw.description,
					legacyRaw.maskedSummary);
			return new MigrationResult(replacement.getLegacyMethodCode(), serializePaymentMethod(replacement));
		}
	}

	private static PaymentMethod tryDeserializeCurrentPaymentMethod(byte[] blob) throws InvalidObjectException {
		try (ObjectInputStream ois = new AllowlistedPaymentMethodObjectInputStream(new ByteArrayInputStream(blob))) {
			Object value = ois.readObject();
			if (value instanceof PaymentMethod paymentMethod) {
				return paymentMethod;
			}
			throw new IllegalStateException("Dữ liệu payment_method không phải PaymentMethod hợp lệ.");
		} catch (InvalidObjectException ex) {
			throw ex;
		} catch (IOException | ClassNotFoundException ex) {
			throw new IllegalStateException("Không thể giải tuần tự hóa payment_method hiện có.", ex);
		}
	}

	private static LegacySerializedPaymentMethod deserializeLegacyBonsaiPaymentMethod(byte[] blob) {
		try (ObjectInputStream ois = new LegacyBonsaiPaymentMethodObjectInputStream(new ByteArrayInputStream(blob))) {
			Object value = ois.readObject();
			if (value instanceof LegacySerializedPaymentMethod legacy) {
				return legacy;
			}
			throw new IllegalStateException("Dữ liệu payment_method lịch sử không đúng định dạng BonsaiPaymentMethod.");
		} catch (IOException | ClassNotFoundException ex) {
			throw new IllegalStateException("Không thể giải tuần tự hóa dữ liệu payment_method lịch sử.", ex);
		}
	}

	private static byte[] serializePaymentMethod(PaymentMethod paymentMethod) {
		try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
				ObjectOutputStream oos = new ObjectOutputStream(baos)) {
			oos.writeObject(paymentMethod);
			oos.flush();
			return baos.toByteArray();
		} catch (IOException ex) {
			throw new IllegalStateException("Không thể tuần tự hóa LegacyPaymentMethod.", ex);
		}
	}

	static String appendDueDateIfMissing(String snapshot, LocalDate dueDate, String orderId) {
		if (dueDate == null) {
			return null;
		}
		if (containsDueDateKey(snapshot)) {
			return null;
		}
		String isoDate = dueDate.toString();
		String candidate;
		if (snapshot == null || snapshot.isBlank()) {
			candidate = "dueDate=" + isoDate;
		} else {
			String trimmed = snapshot.trim();
			if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
				String inner = trimmed.substring(1, trimmed.length() - 1).trim();
				candidate = inner.isEmpty()
						? "{\"dueDate\":\"" + isoDate + "\"}"
						: trimmed.substring(0, trimmed.length() - 1).trim() + ",\"dueDate\":\"" + isoDate + "\"}";
			} else if (trimmed.endsWith(";")) {
				candidate = trimmed + "dueDate=" + isoDate;
			} else {
				candidate = trimmed + ";dueDate=" + isoDate;
			}
		}
		if (candidate.length() > MAX_SNAPSHOT_LENGTH) {
			LOG.warn(
					"Không thể bổ sung dueDate vào payment_details_snapshot cho đơn hàng {} vì vượt quá {} ký tự ({} ký tự).",
					orderId,
					MAX_SNAPSHOT_LENGTH,
					candidate.length());
			return null;
		}
		return candidate;
	}

	private static boolean containsDueDateKey(String snapshot) {
		if (snapshot == null || snapshot.isBlank()) {
			return false;
		}
		String trimmed = snapshot.trim();
		if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
			Matcher matcher = JSON_KEY_PATTERN.matcher(trimmed);
			boolean foundJsonKey = false;
			while (matcher.find()) {
				foundJsonKey = true;
				if (DUE_DATE_KEYS.contains(normalizeKey(matcher.group(1)))) {
					return true;
				}
			}
			if (foundJsonKey) {
				return false;
			}
		}
		String[] segments = trimmed.split("[;\\r\\n]+");
		for (String segment : segments) {
			String part = segment.trim();
			int sepIndex = part.indexOf('=');
			if (sepIndex < 0) {
				sepIndex = part.indexOf(':');
			}
			if (sepIndex <= 0) {
				continue;
			}
			if (DUE_DATE_KEYS.contains(normalizeKey(part.substring(0, sepIndex)))) {
				return true;
			}
		}
		return false;
	}

	private static String normalizeKey(String rawKey) {
		return rawKey.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s-]+", "");
	}

	private static String trimToNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

	private record TableSchemaInfo(String tableName, boolean hasPaymentDueDate) {
	}

	private record MigrationResult(String migratedMethodCode, byte[] migratedBlob) {
		private static final MigrationResult NO_CHANGE = new MigrationResult(null, null);
	}

	private record PendingMigration(String orderId, byte[] migratedBlob, String updatedSnapshot) {
	}

	private static final class AllowlistedPaymentMethodObjectInputStream extends ObjectInputStream {

		AllowlistedPaymentMethodObjectInputStream(ByteArrayInputStream in) throws IOException {
			super(in);
		}

		@Override
		protected Class<?> resolveClass(ObjectStreamClass desc) throws IOException, ClassNotFoundException {
			String name = desc.getName();
			if (BonsaiPaymentMethod.class.getName().equals(name)
					|| LegacyPaymentMethod.class.getName().equals(name)
					|| PaymentMethodType.class.getName().equals(name)
					|| name.startsWith("org.salespointframework.payment.")
					|| Enum.class.getName().equals(name)
					|| String.class.getName().equals(name)) {
				return super.resolveClass(desc);
			}
			throw new InvalidClassException(name, "Không cho phép giải tuần tự hóa lớp ngoài danh sách trắng");
		}

		@Override
		protected Class<?> resolveProxyClass(String[] interfaces) throws IOException {
			throw new InvalidClassException("Không cho phép giải tuần tự hóa proxy");
		}

	}

	private static final class LegacyBonsaiPaymentMethodObjectInputStream extends ObjectInputStream {

		private static final String PAYMENT_METHOD_TYPE_DESC =
				"L" + PaymentMethodType.class.getName().replace('.', '/') + ";";

		LegacyBonsaiPaymentMethodObjectInputStream(ByteArrayInputStream in) throws IOException {
			super(in);
		}

		@Override
		protected ObjectStreamClass readClassDescriptor() throws IOException, ClassNotFoundException {
			ObjectStreamClass streamDesc = super.readClassDescriptor();
			String name = streamDesc.getName();
			if (BonsaiPaymentMethod.class.getName().equals(name)) {
				validateLegacyBonsaiPaymentMethodDescriptor(streamDesc);
				return ObjectStreamClass.lookup(LegacySerializedPaymentMethod.class);
			}
			if (PaymentMethodType.class.getName().equals(name)) {
				if (streamDesc.getFields().length != 0) {
					throw new InvalidClassException(name, "Descriptor enum PaymentMethodType lịch sử không hợp lệ");
				}
				return ObjectStreamClass.lookup(LegacySerializedPaymentMethodType.class);
			}
			if (PaymentMethod.class.getName().equals(name)
					|| Enum.class.getName().equals(name)
					|| String.class.getName().equals(name)) {
				return streamDesc;
			}
			throw new InvalidClassException(name, "Không cho phép giải tuần tự hóa lớp lịch sử ngoài danh sách trắng");
		}

		@Override
		protected Class<?> resolveClass(ObjectStreamClass desc) throws IOException, ClassNotFoundException {
			String name = desc.getName();
			if (LegacySerializedPaymentMethod.class.getName().equals(name)
					|| LegacySerializedPaymentMethodType.class.getName().equals(name)
					|| PaymentMethod.class.getName().equals(name)
					|| Enum.class.getName().equals(name)
					|| String.class.getName().equals(name)) {
				return super.resolveClass(desc);
			}
			throw new InvalidClassException(name, "Không cho phép giải tuần tự hóa lớp lịch sử ngoài danh sách trắng");
		}

		@Override
		protected Class<?> resolveProxyClass(String[] interfaces) throws IOException {
			throw new InvalidClassException("Không cho phép giải tuần tự hóa proxy");
		}

		private static void validateLegacyBonsaiPaymentMethodDescriptor(ObjectStreamClass streamDesc)
				throws InvalidClassException {
			if (streamDesc.getSerialVersionUID() != 1L) {
				throw new InvalidClassException(
						streamDesc.getName(),
						"serialVersionUID không khớp với BonsaiPaymentMethod lịch sử");
			}
			ObjectStreamField[] fields = streamDesc.getFields();
			if (fields.length != 3) {
				throw new InvalidClassException(
						streamDesc.getName(),
						"Số lượng trường không khớp với BonsaiPaymentMethod lịch sử");
			}
			boolean hasDescription = false;
			boolean hasMaskedSummary = false;
			boolean hasMethodType = false;
			for (ObjectStreamField field : fields) {
				String fieldName = field.getName();
				String typeString = field.getTypeString();
				if ("description".equals(fieldName) && "Ljava/lang/String;".equals(typeString)) {
					hasDescription = true;
				} else if ("maskedSummary".equals(fieldName) && "Ljava/lang/String;".equals(typeString)) {
					hasMaskedSummary = true;
				} else if ("methodType".equals(fieldName) && PAYMENT_METHOD_TYPE_DESC.equals(typeString)) {
					hasMethodType = true;
				} else {
					throw new InvalidClassException(
							streamDesc.getName(),
							"Trường không khớp với BonsaiPaymentMethod lịch sử: " + fieldName);
				}
			}
			if (!hasDescription || !hasMaskedSummary || !hasMethodType) {
				throw new InvalidClassException(
						streamDesc.getName(),
						"Thiếu trường bắt buộc của BonsaiPaymentMethod lịch sử");
			}
		}

	}

	private enum LegacySerializedPaymentMethodType {
		CASH,
		COD,
		CREDIT_CARD,
		BANK_TRANSFER_QR,
		PAY_LATER
	}

	private static final class LegacySerializedPaymentMethod extends PaymentMethod {

		@Serial
		private static final long serialVersionUID = 1L;

		private String description;
		private String maskedSummary;
		private LegacySerializedPaymentMethodType methodType;

		@SuppressWarnings("unused")
		private LegacySerializedPaymentMethod() {
			super("legacy");
		}

	}

}
