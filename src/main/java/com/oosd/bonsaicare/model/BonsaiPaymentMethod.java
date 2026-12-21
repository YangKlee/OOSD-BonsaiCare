package com.oosd.bonsaicare.model;

import java.io.Serial;
import java.util.Objects;

import org.salespointframework.payment.PaymentMethod;

/**
 * Value object phương thức thanh toán lưu đa hình ({@code @Lob}) trên {@code Order.paymentMethod}.
 * Tuyệt đối không lưu số thẻ đầy đủ hoặc mã CVV.
 */
public class BonsaiPaymentMethod extends PaymentMethod {

	@Serial
	private static final long serialVersionUID = 1L;

	private final PaymentMethodType methodType;
	private final String description;
	private final String maskedSummary;

	public BonsaiPaymentMethod(PaymentMethodType methodType, String description, String maskedSummary) {
		super(validateDescription(description));
		this.methodType = Objects.requireNonNull(methodType, "Loại phương thức thanh toán không được để trống");
		this.description = description.trim();
		this.maskedSummary = Objects.requireNonNull(maskedSummary, "Tóm tắt thanh toán không được để trống").trim();
	}

	private static String validateDescription(String description) {
		if (description == null || description.isBlank()) {
			throw new IllegalArgumentException("Mô tả phương thức thanh toán không được để trống");
		}
		return description.trim();
	}

	public PaymentMethodType getMethodType() {
		return methodType;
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
		if (!(o instanceof BonsaiPaymentMethod that)) {
			return false;
		}
		return super.equals(o)
				&& methodType == that.methodType
				&& Objects.equals(description, that.description)
				&& Objects.equals(maskedSummary, that.maskedSummary);
	}

	@Override
	public int hashCode() {
		return Objects.hash(super.hashCode(), methodType, description, maskedSummary);
	}

	@Override
	public String toString() {
		return description + " (" + maskedSummary + ")";
	}

}
