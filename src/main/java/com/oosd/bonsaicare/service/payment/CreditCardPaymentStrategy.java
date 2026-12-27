package com.oosd.bonsaicare.service.payment;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

import org.salespointframework.time.BusinessTime;
import org.springframework.stereotype.Component;

import com.oosd.bonsaicare.exception.InvalidPaymentException;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.PaymentMethodType;

/**
 * Chiến lược thanh toán bằng thẻ tín dụng / ghi nợ mô phỏng tại quầy (TASK-57,
 * PAY-BR02..06, TC-PAY-01, TC-PAY-02).
 *
 * <p>
 * Tuân thủ nghiêm ngặt chuẩn an toàn PCI ({@code PAY-BR03}, {@code NFR-02}):
 * chỉ lưu 4 số cuối dạng {@code XXXX-XXXX-XXXX-1234}; tuyệt đối không lưu,
 * không ghi log hay đưa
 * số thẻ đầy đủ và {@code CVV} vào kết quả thực thi hoặc thông điệp ngoại lệ.
 */
@Component
public class CreditCardPaymentStrategy implements PaymentStrategy {

	private static final Pattern CARD_DIGITS_PATTERN = Pattern.compile("^\\d{13,19}$");
	private static final Pattern EXPIRY_PATTERN = Pattern.compile("^(0[1-9]|1[0-2])/(\\d{2})$");
	private static final Pattern CVV_PATTERN = Pattern.compile("^\\d{3,4}$");
	private static final String FAILURE_MESSAGE = "Ngân hàng phát hành từ chối giao dịch thẻ mô phỏng.";

	private final BusinessTime businessTime;

	public CreditCardPaymentStrategy(BusinessTime businessTime) {
		this.businessTime = Objects.requireNonNull(businessTime, "BusinessTime không được để trống");
	}

	@Override
	public PaymentMethodType getSupportedMethod() {
		return PaymentMethodType.CREDIT_CARD;
	}

	@Override
	public void validate(PaymentRequest request) {
		if (request == null) {
			throw new InvalidPaymentException("Dữ liệu thanh toán thẻ không được để trống.");
		}
		parseTotalVnd(request);
		String digits = normalizeCardDigits(request.cardNumber());
		if (!CARD_DIGITS_PATTERN.matcher(digits).matches() || !passesLuhn(digits)) {
			throw new InvalidPaymentException("cardNumber", "Số thẻ thanh toán không hợp lệ.");
		}
		validateCardHolder(request.cardHolder());
		validateExpiry(request.expiry());
		validateCvv(request.cvv());
	}

	@Override
	public PaymentExecutionResult process(PaymentRequest request) {
		validate(request);
		String digits = normalizeCardDigits(request.cardNumber());
		String last4Digits = digits.substring(digits.length() - 4);
		String maskedCard = "XXXX-XXXX-XXXX-" + last4Digits;
		String holder = request.cardHolder().trim();
		String expiry = request.expiry().trim();
		String paymentReference = UUID.randomUUID().toString();

		BonsaiPaymentMethod paymentMethod = new BonsaiPaymentMethod(
				PaymentMethodType.CREDIT_CARD,
				PaymentMethodType.CREDIT_CARD.getDisplayName(),
				maskedCard + " | " + holder + " | " + expiry);
		// Chỉ lưu bản chụp đã che theo chuẩn PCI, tuyệt đối không lưu full PAN hay CVV
		String snapshot = "maskedCard=" + maskedCard + "; cardHolder=" + holder + "; expiry=" + expiry;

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

	private void validateExpiry(String rawExpiry) {
		if (rawExpiry == null || rawExpiry.isBlank()) {
			throw new InvalidPaymentException("expiry", "Vui lòng nhập hạn thẻ theo định dạng MM/YY.");
		}
		var matcher = EXPIRY_PATTERN.matcher(rawExpiry.trim());
		if (!matcher.matches()) {
			throw new InvalidPaymentException("expiry", "Hạn thẻ phải đúng định dạng MM/YY.");
		}
		int month = Integer.parseInt(matcher.group(1));
		int year = 2000 + Integer.parseInt(matcher.group(2));
		YearMonth cardExpiry = YearMonth.of(year, month);
		LocalDateTime now = Objects.requireNonNull(
				businessTime.getTime(),
				"Thời gian nghiệp vụ không được để trống.");
		YearMonth currentMonth = YearMonth.from(now);
		if (cardExpiry.isBefore(currentMonth)) {
			throw new InvalidPaymentException("expiry", "Thẻ thanh toán đã hết hạn sử dụng.");
		}
	}

	private static void validateCardHolder(String rawHolder) {
		if (rawHolder == null || rawHolder.isBlank()) {
			throw new InvalidPaymentException("cardHolder", "Tên chủ thẻ không được để trống.");
		}
		String trimmed = rawHolder.trim();
		if (trimmed.length() < 2 || trimmed.length() > 100) {
			throw new InvalidPaymentException("cardHolder", "Tên chủ thẻ phải từ 2 đến 100 ký tự.");
		}
	}

	private static void validateCvv(String rawCvv) {
		if (rawCvv == null || !CVV_PATTERN.matcher(rawCvv.trim()).matches()) {
			throw new InvalidPaymentException("cvv", "Mã bảo mật CVV phải gồm 3 hoặc 4 chữ số.");
		}
	}

	private static String normalizeCardDigits(String rawCardNumber) {
		if (rawCardNumber == null) {
			return "";
		}
		return rawCardNumber.replaceAll("[\\s-]+", "");
	}

	private static boolean passesLuhn(String digits) {
		int sum = 0;
		boolean doubleDigit = false;
		for (int i = digits.length() - 1; i >= 0; i--) {
			int value = digits.charAt(i) - '0';
			if (doubleDigit) {
				value *= 2;
				if (value > 9) {
					value -= 9;
				}
			}
			sum += value;
			doubleDigit = !doubleDigit;
		}
		return sum % 10 == 0;
	}

	private static void parseTotalVnd(PaymentRequest request) {
		try {
			long totalVnd = request.totalAmountVnd();
			if (totalVnd < 0L) {
				throw new InvalidPaymentException("Tổng tiền cần thanh toán không được âm.");
			}
		} catch (NullPointerException | IllegalArgumentException ex) {
			throw new InvalidPaymentException("Tổng tiền thanh toán phải là số nguyên VND hợp lệ.");
		}
	}

}
