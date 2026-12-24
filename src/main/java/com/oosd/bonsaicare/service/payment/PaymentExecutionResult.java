package com.oosd.bonsaicare.service.payment;

import java.util.Objects;

import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;

/**
 * Kết quả thực thi thanh toán mô phỏng tại quầy (PAY-BR03..06, D9, D18).
 *
 * <p>Cưỡng chế bất biến: thanh toán thành công phải mang {@link PaymentStatus#PAID};
 * thanh toán thất bại phải mang {@link PaymentStatus#FAILED} kèm lý do không rỗng.
 */
public record PaymentExecutionResult(
		boolean success,
		PaymentStatus paymentStatus,
		BonsaiPaymentMethod paymentMethod,
		String paymentReference,
		String paymentDetailsSnapshot,
		Long cashTendered,
		Long changeAmount,
		String failureReason) {

	public PaymentExecutionResult {
		Objects.requireNonNull(paymentStatus, "Trạng thái thanh toán không được để trống");
		Objects.requireNonNull(paymentMethod, "Phương thức thanh toán không được để trống");
		if (paymentReference == null || paymentReference.isBlank()) {
			throw new IllegalArgumentException("Mã tham chiếu thanh toán không được để trống");
		}
		if (paymentDetailsSnapshot == null || paymentDetailsSnapshot.isBlank()) {
			throw new IllegalArgumentException("Bản chụp thông tin thanh toán không được để trống");
		}
		if (success && paymentStatus != PaymentStatus.PAID) {
			throw new IllegalArgumentException("Kết quả thành công phải có trạng thái PAID");
		}
		if (!success && paymentStatus != PaymentStatus.FAILED) {
			throw new IllegalArgumentException("Kết quả thất bại phải có trạng thái FAILED");
		}
		if (!success && (failureReason == null || failureReason.isBlank())) {
			throw new IllegalArgumentException("Kết quả thất bại bắt buộc phải có lý do rõ ràng");
		}
		if (paymentMethod.getMethodType() == PaymentMethodType.CASH && changeAmount != null && changeAmount < 0) {
			throw new IllegalArgumentException("Tiền thối lại không được âm");
		}
	}

	/**
	 * Tạo kết quả thanh toán thành công ({@link PaymentStatus#PAID}).
	 */
	public static PaymentExecutionResult paid(
			BonsaiPaymentMethod paymentMethod,
			String paymentReference,
			String paymentDetailsSnapshot,
			Long cashTendered,
			Long changeAmount) {
		return new PaymentExecutionResult(
				true,
				PaymentStatus.PAID,
				paymentMethod,
				paymentReference,
				paymentDetailsSnapshot,
				cashTendered,
				changeAmount,
				null);
	}

	/**
	 * Tạo kết quả thanh toán thất bại mô phỏng ({@link PaymentStatus#FAILED}).
	 */
	public static PaymentExecutionResult failed(
			BonsaiPaymentMethod paymentMethod,
			String paymentReference,
			String paymentDetailsSnapshot,
			Long cashTendered,
			Long changeAmount,
			String failureReason) {
		return new PaymentExecutionResult(
				false,
				PaymentStatus.FAILED,
				paymentMethod,
				paymentReference,
				paymentDetailsSnapshot,
				cashTendered,
				changeAmount,
				failureReason);
	}

}
