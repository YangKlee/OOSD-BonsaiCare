package com.oosd.bonsaicare.service.payment;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.oosd.bonsaicare.exception.InvalidPaymentException;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.PaymentMethodType;

/**
 * Chiến lược thanh toán tiền mặt tại quầy (TASK-56, PAY-BR02, PAY-BR04..06, TC-PAY-06, D18).
 */
@Component
public class CashPaymentStrategy implements PaymentStrategy {

	private static final Locale VI_LOCALE = Locale.forLanguageTag("vi-VN");
	private static final String FAILURE_MESSAGE = "Mô phỏng thanh toán tiền mặt tại quầy thất bại.";

	@Override
	public PaymentMethodType getSupportedMethod() {
		return PaymentMethodType.CASH;
	}

	@Override
	public void validate(PaymentRequest request) {
		if (request == null) {
			throw new InvalidPaymentException("Dữ liệu thanh toán tiền mặt không được để trống.");
		}
		long totalVnd = parseTotalVnd(request);
		Long cashTendered = request.cashTendered();
		if (cashTendered == null) {
			throw new InvalidPaymentException("cashTendered", "Vui lòng nhập số tiền khách đưa.");
		}
		if (cashTendered < 0L) {
			throw new InvalidPaymentException("cashTendered", "Số tiền khách đưa không được âm.");
		}
		if (cashTendered < totalVnd) {
			long missingAmount = totalVnd - cashTendered;
			throw new InvalidPaymentException(
					"cashTendered",
					"Số tiền khách đưa chưa đủ, còn thiếu " + formatVnd(missingAmount) + ".");
		}
	}

	@Override
	public PaymentExecutionResult process(PaymentRequest request) {
		validate(request);
		long totalVnd = parseTotalVnd(request);
		long cashTendered = request.cashTendered();
		long changeAmount = cashTendered - totalVnd;
		String paymentReference = UUID.randomUUID().toString();

		BonsaiPaymentMethod paymentMethod = new BonsaiPaymentMethod(
				PaymentMethodType.CASH,
				PaymentMethodType.CASH.getDisplayName(),
				"Khách đưa " + formatVnd(cashTendered) + " | Thối lại " + formatVnd(changeAmount));
		// Định dạng key=value tương thích trực tiếp với OrderPaymentSnapshotFormatter.appendCashRows
		String snapshot = "cashReceived=" + cashTendered + "; changeAmount=" + changeAmount;

		if (!request.simulateSuccess()) {
			return PaymentExecutionResult.failed(
					paymentMethod,
					paymentReference,
					snapshot,
					cashTendered,
					changeAmount,
					FAILURE_MESSAGE);
		}
		return PaymentExecutionResult.paid(
				paymentMethod,
				paymentReference,
				snapshot,
				cashTendered,
				changeAmount);
	}

	private static long parseTotalVnd(PaymentRequest request) {
		try {
			long totalVnd = request.totalAmountVnd();
			if (totalVnd < 0L) {
				throw new InvalidPaymentException("Tổng tiền cần thanh toán không được âm.");
			}
			return totalVnd;
		} catch (NullPointerException | IllegalArgumentException ex) {
			throw new InvalidPaymentException("totalAmount", "Tổng tiền thanh toán phải là số nguyên VND hợp lệ.", ex);
		}
	}

	private static String formatVnd(long amount) {
		NumberFormat formatter = NumberFormat.getIntegerInstance(VI_LOCALE);
		formatter.setGroupingUsed(true);
		return formatter.format(amount) + " đ";
	}

}
