package com.oosd.bonsaicare.model;

import java.io.Serial;
import java.util.Locale;
import java.util.Objects;

import org.salespointframework.payment.PaymentMethod;

/**
 * Value object chỉ đọc đại diện cho phương thức thanh toán lịch sử trước quyết định D18
 * (ví dụ: {@code COD}, {@code PAY_LATER}) khi nâng cấp CSDL cũ.
 *
 * <p>Lớp này cố ý KHÔNG kế thừa {@link BonsaiPaymentMethod} và KHÔNG tham chiếu {@link PaymentMethodType}
 * để đảm bảo trình biên dịch chặn việc tạo đơn hàng mới bằng phương thức đã ngừng hỗ trợ.
 */
public final class LegacyPaymentMethod extends PaymentMethod {

	@Serial
	private static final long serialVersionUID = 1L;

	private final String legacyMethodCode;
	private final String description;
	private final String maskedSummary;

	public LegacyPaymentMethod(String legacyMethodCode, String description, String maskedSummary) {
		this(normalizeCode(legacyMethodCode), resolveDescription(normalizeCode(legacyMethodCode), description),
				maskedSummary == null ? "" : maskedSummary.trim(), true);
	}

	private LegacyPaymentMethod(
			String normalizedCode,
			String resolvedDescription,
			String normalizedMaskedSummary,
			boolean validated) {
		super(resolvedDescription);
		this.legacyMethodCode = normalizedCode;
		this.description = resolvedDescription;
		this.maskedSummary = normalizedMaskedSummary;
	}

	private static String normalizeCode(String legacyMethodCode) {
		if (legacyMethodCode == null || legacyMethodCode.isBlank()) {
			throw new IllegalArgumentException("Mã phương thức thanh toán lịch sử không được để trống");
		}
		return legacyMethodCode.trim().toUpperCase(Locale.ROOT);
	}

	private static String resolveDescription(String normalizedCode, String description) {
		if (description != null && !description.isBlank()) {
			return description.trim();
		}
		return switch (normalizedCode) {
			case "COD" -> "Thanh toán khi nhận hàng (COD)";
			case "PAY_LATER" -> "Mua trước trả sau";
			default -> normalizedCode;
		};
	}

	public String getLegacyMethodCode() {
		return legacyMethodCode;
	}

	public String getDescription() {
		return description;
	}

	public String getMaskedSummary() {
		return maskedSummary;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof LegacyPaymentMethod that)) {
			return false;
		}
		return super.equals(o)
				&& Objects.equals(legacyMethodCode, that.legacyMethodCode)
				&& Objects.equals(description, that.description)
				&& Objects.equals(maskedSummary, that.maskedSummary);
	}

	@Override
	public int hashCode() {
		return Objects.hash(super.hashCode(), legacyMethodCode, description, maskedSummary);
	}

	@Override
	public String toString() {
		return maskedSummary.isEmpty() ? description : description + " (" + maskedSummary + ")";
	}

}
