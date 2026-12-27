package com.oosd.bonsaicare.dto;

import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.service.payment.PaymentRequest;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CartCheckoutForm {

	private PaymentMethodType methodType = PaymentMethodType.CASH;
	private boolean simulateSuccess = true;

	@Size(max = 100, message = "Tên khách hàng tối đa 100 ký tự.")
	private String customerName;

	@Pattern(regexp = "^$|^0[0-9]{9,10}$", message = "Số điện thoại phải gồm 10–11 chữ số và bắt đầu bằng 0.")
	private String customerPhone;

	private Long cashReceived;
	private String cardNumber;
	private String cardHolderName;
	private String cardExpiry;
	private String cardCvv;
	private String qrTransferReference;
	private boolean qrTransferConfirmed;

	public CartCheckoutForm() {
	}

	public static CartCheckoutForm defaultForm(String qrTransferReference) {
		CartCheckoutForm form = new CartCheckoutForm();
		form.setMethodType(PaymentMethodType.CASH);
		form.setSimulateSuccess(true);
		form.setQrTransferReference(qrTransferReference);
		return form;
	}

	public void clearSensitiveCardFields() {
		this.cardNumber = null;
		this.cardCvv = null;
	}

	/**
	 * Chuyển dữ liệu biểu mẫu sang {@link PaymentRequest} để truyền vào {@code SalesService.checkout}
	 * ({@code BR-04}, {@code D18}, {@code TC-SAL-08}).
	 *
	 * <p>Trường {@code totalAmount} luôn để {@code null} vì tổng thanh toán bắt buộc do máy chủ tính lại
	 * từ giá niêm yết trong CSDL.
	 *
	 * @param expectedQrSessionId mã tham chiếu phiên QR do máy chủ lưu trong phiên làm việc
	 * @return bản ghi {@link PaymentRequest} mang dữ liệu đầu vào từ biểu mẫu
	 */
	public PaymentRequest toPaymentRequest(String expectedQrSessionId) {
		return new PaymentRequest(
				methodType,
				null,
				cashReceived,
				cardNumber,
				cardHolderName,
				cardExpiry,
				cardCvv,
				qrTransferReference,
				expectedQrSessionId,
				qrTransferConfirmed,
				simulateSuccess,
				customerName,
				customerPhone);
	}

	public PaymentMethodType getMethodType() {
		return methodType;
	}

	public void setMethodType(PaymentMethodType methodType) {
		this.methodType = (methodType == null) ? PaymentMethodType.CASH : methodType;
	}

	public boolean isSimulateSuccess() {
		return simulateSuccess;
	}

	public void setSimulateSuccess(boolean simulateSuccess) {
		this.simulateSuccess = simulateSuccess;
	}

	public String getCustomerName() {
		return customerName;
	}

	public void setCustomerName(String customerName) {
		this.customerName = normalizeBlankToNull(customerName);
	}

	public String getCustomerPhone() {
		return customerPhone;
	}

	public void setCustomerPhone(String customerPhone) {
		this.customerPhone = normalizeBlankToNull(customerPhone);
	}

	public Long getCashReceived() {
		return cashReceived;
	}

	public void setCashReceived(Long cashReceived) {
		this.cashReceived = cashReceived;
	}

	public String getCardNumber() {
		return cardNumber;
	}

	public void setCardNumber(String cardNumber) {
		this.cardNumber = cardNumber;
	}

	public String getCardHolderName() {
		return cardHolderName;
	}

	public void setCardHolderName(String cardHolderName) {
		this.cardHolderName = (cardHolderName == null) ? null : cardHolderName.trim();
	}

	public String getCardExpiry() {
		return cardExpiry;
	}

	public void setCardExpiry(String cardExpiry) {
		this.cardExpiry = (cardExpiry == null) ? null : cardExpiry.trim();
	}

	public String getCardCvv() {
		return cardCvv;
	}

	public void setCardCvv(String cardCvv) {
		this.cardCvv = cardCvv;
	}

	public String getQrTransferReference() {
		return qrTransferReference;
	}

	public void setQrTransferReference(String qrTransferReference) {
		this.qrTransferReference = (qrTransferReference == null) ? null : qrTransferReference.trim();
	}

	public boolean isQrTransferConfirmed() {
		return qrTransferConfirmed;
	}

	public void setQrTransferConfirmed(boolean qrTransferConfirmed) {
		this.qrTransferConfirmed = qrTransferConfirmed;
	}

	@Override
	public String toString() {
		return "CartCheckoutForm[methodType=" + methodType
				+ ", simulateSuccess=" + simulateSuccess
				+ ", qrTransferConfirmed=" + qrTransferConfirmed
				+ ", hasCashReceived=" + (cashReceived != null)
				+ ", hasQrTransferReference=" + (qrTransferReference != null && !qrTransferReference.isBlank())
				+ "]";
	}

	private static String normalizeBlankToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

}
