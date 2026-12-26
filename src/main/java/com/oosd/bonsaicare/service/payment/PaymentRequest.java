package com.oosd.bonsaicare.service.payment;

import java.util.Objects;

import javax.money.MonetaryAmount;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.PaymentMethodType;

/**
 * Value object chứa dữ liệu đầu vào cho một lần thanh toán mô phỏng tại quầy (D18, PAY-BR01..03).
 *
 * <p>Tuân thủ an toàn PCI và chính sách ẩn dữ liệu nhạy cảm ({@code PAY-BR03}, {@code NFR-02}):
 * {@link #toString()} tuyệt đối không xuất số thẻ đầy đủ, mã {@code CVV}, tên hay số điện thoại khách hàng.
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
		boolean simulateSuccess,
		String customerName,
		String customerPhone) {

	/**
	 * Constructor tương thích ngược khi chưa truyền thông tin khách vãng lai.
	 */
	public PaymentRequest(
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
		this(
				methodType,
				totalAmount,
				cashTendered,
				cardNumber,
				cardHolder,
				expiry,
				cvv,
				transferReference,
				qrSessionId,
				qrConfirmed,
				simulateSuccess,
				null,
				null);
	}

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
				simulateSuccess,
				null,
				null);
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
				simulateSuccess,
				null,
				null);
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
				simulateSuccess,
				null,
				null);
	}

	/**
	 * Tạo bản sao bất biến gắn thêm thông tin khách vãng lai tùy chọn.
	 *
	 * @param customerName tên khách vãng lai (có thể {@code null})
	 * @param customerPhone số điện thoại khách vãng lai (có thể {@code null})
	 * @return bản ghi {@link PaymentRequest} mới giữ nguyên toàn bộ dữ liệu thanh toán
	 */
	public PaymentRequest withCustomer(String customerName, String customerPhone) {
		return new PaymentRequest(
				methodType,
				totalAmount,
				cashTendered,
				cardNumber,
				cardHolder,
				expiry,
				cvv,
				transferReference,
				qrSessionId,
				qrConfirmed,
				simulateSuccess,
				customerName,
				customerPhone);
	}

	/**
	 * Tạo bản sao bất biến ghi đè ngữ cảnh do máy chủ xác lập nhằm ngăn giả mạo tổng tiền hoặc phiên QR
	 * từ phía trình duyệt ({@code BR-04}, {@code PAY-BR02}, {@code TC-SAL-08}).
	 *
	 * @param serverTotalAmount tổng tiền phải thanh toán do máy chủ tính toán lại
	 * @param expectedQrSessionId mã tham chiếu phiên QR do máy chủ lưu trong {@code HttpSession}
	 * @param normalizedCustomerName tên khách vãng lai đã chuẩn hóa (hoặc {@code null})
	 * @param normalizedCustomerPhone số điện thoại khách vãng lai đã chuẩn hóa (hoặc {@code null})
	 * @return bản ghi {@link PaymentRequest} mới mang giá trị chuẩn phía máy chủ
	 */
	public PaymentRequest withServerContext(
			MonetaryAmount serverTotalAmount,
			String expectedQrSessionId,
			String normalizedCustomerName,
			String normalizedCustomerPhone) {
		return new PaymentRequest(
				methodType,
				serverTotalAmount,
				cashTendered,
				cardNumber,
				cardHolder,
				expiry,
				cvv,
				transferReference,
				expectedQrSessionId,
				qrConfirmed,
				simulateSuccess,
				normalizedCustomerName,
				normalizedCustomerPhone);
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
	 * Không bao giờ xuất {@code cardNumber}, {@code cvv}, {@code customerName} hay {@code customerPhone}
	 * vào chuỗi log / debug (PAY-BR03, NFR-02).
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
				+ ", simulateSuccess=" + simulateSuccess
				+ ", hasCustomerName=" + (customerName != null && !customerName.isBlank())
				+ ", hasCustomerPhone=" + (customerPhone != null && !customerPhone.isBlank()) + "]";
	}

}
