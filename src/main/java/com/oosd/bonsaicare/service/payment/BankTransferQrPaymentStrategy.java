package com.oosd.bonsaicare.service.payment;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import javax.money.MonetaryAmount;

import org.salespointframework.time.BusinessTime;
import org.springframework.stereotype.Component;

import com.oosd.bonsaicare.exception.InvalidPaymentException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.PaymentMethodType;

/**
 * Chiến lược thanh toán chuyển khoản ngân hàng qua mã QR tại quầy
 * (TASK-57, PAY-BR02, PAY-BR04..06, TC-PAY-03, TC-PAY-04, D18).
 */
@Component
public class BankTransferQrPaymentStrategy implements PaymentStrategy {

	private static final long DEFAULT_QR_TTL_MINUTES = 15L;
	private static final String FAILURE_MESSAGE = "Chưa xác nhận được giao dịch chuyển khoản QR mô phỏng.";

	private final BusinessTime businessTime;

	/**
	 * Khởi tạo chiến lược thanh toán chuyển khoản QR gắn nguồn thời gian {@link BusinessTime} của Salespoint
	 * (múi giờ {@code Asia/Ho_Chi_Minh}, {@code D13}).
	 *
	 * @param businessTime nguồn thời gian nghiệp vụ chuẩn của Salespoint
	 */
	public BankTransferQrPaymentStrategy(BusinessTime businessTime) {
		this.businessTime = Objects.requireNonNull(businessTime, "BusinessTime không được để trống");
	}

	@Override
	public PaymentMethodType getSupportedMethod() {
		return PaymentMethodType.BANK_TRANSFER_QR;
	}

	public QrPaymentPreview generatePreview(MonetaryAmount totalAmount) {
		return generatePreview(totalAmount, UUID.randomUUID().toString());
	}

	public QrPaymentPreview generatePreview(MonetaryAmount totalAmount, String qrTransferReference) {
		long totalVnd = parseTotalVnd(totalAmount);
		if (qrTransferReference == null || qrTransferReference.isBlank()) {
			throw new InvalidPaymentException(
					"qrTransferReference",
					"Mã tham chiếu phiên chuyển khoản QR không được để trống.");
		}
		String normalizedRef = qrTransferReference.trim();
		String transferContent = buildTransferContent(normalizedRef);
		LocalDateTime now = Objects.requireNonNull(
				businessTime.getTime(),
				"Thời gian nghiệp vụ không được để trống.");
		LocalDateTime expiresAt = now.plusMinutes(DEFAULT_QR_TTL_MINUTES);
		return new QrPaymentPreview(normalizedRef, totalVnd, transferContent, expiresAt);
	}

	@Override
	public void validate(PaymentRequest request) {
		if (request == null) {
			throw new InvalidPaymentException("Dữ liệu thanh toán chuyển khoản QR không được để trống.");
		}
		parseTotalVnd(request.totalAmount());
		if (!request.qrConfirmed()) {
			throw new InvalidPaymentException(
					"qrConfirmed",
					"Vui lòng xác nhận khách hàng đã chuyển khoản qua mã QR trước khi hoàn tất.");
		}
		if (request.transferReference() == null || request.transferReference().isBlank()) {
			throw new InvalidPaymentException(
					"transferReference",
					"Vui lòng nhập mã tham chiếu giao dịch chuyển khoản QR.");
		}
		String expectedSession = request.qrSessionId();
		if (expectedSession != null && !expectedSession.isBlank()
				&& !expectedSession.trim().equals(request.transferReference().trim())) {
			throw new InvalidPaymentException(
					"transferReference",
					"Mã tham chiếu không khớp với phiên thanh toán QR hiện tại.");
		}
	}

	@Override
	public PaymentExecutionResult process(PaymentRequest request) {
		validate(request);
		String normalizedRef = request.transferReference().trim();
		String transferContent = buildTransferContent(normalizedRef);
		String paymentReference = UUID.randomUUID().toString();

		BonsaiPaymentMethod paymentMethod = new BonsaiPaymentMethod(
				PaymentMethodType.BANK_TRANSFER_QR,
				PaymentMethodType.BANK_TRANSFER_QR.getDisplayName(),
				"Mã GD: " + normalizedRef);
		// Định dạng key=value tương thích trực tiếp với OrderPaymentSnapshotFormatter.appendQrRows
		String snapshot = "txCode=" + normalizedRef + "; transferContent=" + transferContent;

		if (!request.simulateSuccess()) {
			return PaymentExecutionResult.failed(
					paymentMethod,
					paymentReference,
					snapshot,
					null,
					null,
					FAILURE_MESSAGE);
		}
		return PaymentExecutionResult.paid(
				paymentMethod,
				paymentReference,
				snapshot,
				null,
				null);
	}

	private static String buildTransferContent(String reference) {
		String shortCode = reference.replaceAll("[^A-Za-z0-9]", "");
		if (shortCode.length() > 8) {
			shortCode = shortCode.substring(0, 8);
		}
		return "BONSAICARE " + shortCode.toUpperCase(Locale.ROOT);
	}

	private static long parseTotalVnd(MonetaryAmount totalAmount) {
		try {
			long totalVnd = BonsaiCurrencies.toVndLong(totalAmount);
			if (totalVnd < 0L) {
				throw new InvalidPaymentException("Tổng tiền cần thanh toán không được âm.");
			}
			return totalVnd;
		} catch (NullPointerException | IllegalArgumentException ex) {
			throw new InvalidPaymentException("Tổng tiền thanh toán phải là số nguyên VND hợp lệ.");
		}
	}

}
