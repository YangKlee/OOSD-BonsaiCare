package com.oosd.bonsaicare.service.payment;

import java.util.Objects;

import javax.money.MonetaryAmount;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.PaymentMethodType;

/**
 * Value object chứa dữ liệu đầu vào cho một lần thanh toán mô phỏng tại quầy (D18, PAY-BR01..03).
 *
 * <p>Tuân thủ an toàn PCI ({@code PAY-BR03}): {@link #toString()} tuyệt đối không xuất số thẻ đầy đủ
 * hay mã {@code CVV}.
 */
public record PaymentRequest(
		PaymentMethodType methodType,
		MonetaryAmount totalAmount,
		Long cashTendered,
		String cardNumber,
		String cardHolder,
		String expiry,
		String cvv,
		String transferReference,
		String qrSessionId,
		boolean qrConfirmed,
		boolean simulateSuccess) {

	/**
	 * Tạo yêu cầu thanh toán tiền mặt tại quầy.
	 */
	public static PaymentRequest cash(MonetaryAmount totalAmount, Long cashTendered, boolean simulateSuccess) {
		return new PaymentRequest(
				PaymentMethodType.CASH,
				totalAmount,
				cashTendered,
				null,
				null,
				null,
				null,
				null,
				null,
				false,
				simulateSuccess);
	}

	/**
	 * Tạo yêu cầu thanh toán bằng thẻ tín dụng / ghi nợ mô phỏng.
	 */
	public static PaymentRequest creditCard(
			MonetaryAmount totalAmount,
			String cardNumber,
			String cardHolder,
			String expiry,
			String cvv,
			boolean simulateSuccess) {
		return new PaymentRequest(
				PaymentMethodType.CREDIT_CARD,
				totalAmount,
				null,
				cardNumber,
				cardHolder,
				expiry,
				cvv,
				null,
				null,
				false,
				simulateSuccess);
	}

	/**
	 * Tạo yêu cầu thanh toán chuyển khoản ngân hàng qua mã QR tại quầy.
	 */
	public static PaymentRequest bankTransferQr(
			MonetaryAmount totalAmount,
			String qrSessionId,
			String transferReference,
			boolean qrConfirmed,
			boolean simulateSuccess) {
		return new PaymentRequest(
				PaymentMethodType.BANK_TRANSFER_QR,
				totalAmount,
				null,
				null,
				null,
				null,
				null,
				transferReference,
				qrSessionId,
				qrConfirmed,
				simulateSuccess);
	}

	/**
	 * Chuyển {@link #totalAmount()} sang số nguyên VND.
	 *
	 * @return tổng tiền cần thanh toán tính theo VND nguyên
	 * @throws NullPointerException nếu {@code totalAmount} là {@code null}
	 * @throws IllegalArgumentException nếu đơn vị tiền tệ không phải VND hoặc có phần thập phân
	 */
	public long totalAmountVnd() {
		Objects.requireNonNull(totalAmount, "Tổng tiền cần thanh toán không được để trống");
		return BonsaiCurrencies.toVndLong(totalAmount);
	}

	/**
	 * Không bao giờ xuất {@code cardNumber} hay {@code cvv} vào chuỗi log / debug (PAY-BR03, NFR-02).
	 */
	@Override
	public String toString() {
		return "PaymentRequest[methodType=" + methodType
				+ ", totalAmount=" + totalAmount
				+ ", cashTendered=" + cashTendered
				+ ", cardNumber=***REDACTED***"
				+ ", cardHolder=" + (cardHolder == null ? null : cardHolder.trim())
				+ ", expiry=" + expiry
				+ ", cvv=***REDACTED***"
				+ ", transferReference=" + transferReference
				+ ", qrSessionId=" + qrSessionId
				+ ", qrConfirmed=" + qrConfirmed
				+ ", simulateSuccess=" + simulateSuccess + "]";
	}

}
