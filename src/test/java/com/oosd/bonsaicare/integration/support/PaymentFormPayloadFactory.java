package com.oosd.bonsaicare.integration.support;

import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.service.payment.PaymentRequest;

public final class PaymentFormPayloadFactory {

	private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
	private static final DateTimeFormatter CARD_EXPIRY_FORMATTER = DateTimeFormatter.ofPattern("MM/yy");

	public static final String TEST_VALID_CARD_16 = "4532015112830366";

	public static final String TEST_VALID_CARD_LAST4 = "0366";

	public static final String TEST_VALID_CARD_MASKED = "XXXX-XXXX-XXXX-0366";

	public static final String TEST_INVALID_LUHN_CARD_16 = "4532015112830367";

	public static final String TEST_VALID_CVV = "847";

	public static final String TEST_CARD_HOLDER = "NGUYEN VAN TEST";

	private PaymentFormPayloadFactory() {
	}

	public record GuestInfo(String customerName, String customerPhone) {

		public static final GuestInfo NONE = new GuestInfo(null, null);
		public static final GuestInfo NAME_ONLY = new GuestInfo("Nguyễn Minh An", null);
		public static final GuestInfo PHONE_ONLY = new GuestInfo(null, "0912345678");
		public static final GuestInfo FULL = new GuestInfo("Trần Thị Bảo Ngọc", "0987654321");
	}

	public static String validCardExpiry() {
		return YearMonth.now(VN_ZONE).plusYears(2).format(CARD_EXPIRY_FORMATTER);
	}

	public static String expiredCardExpiry() {
		return YearMonth.now(VN_ZONE).minusMonths(2).format(CARD_EXPIRY_FORMATTER);
	}

	public static MultiValueMap<String, String> cashParams(
			Long cashReceived,
			GuestInfo guest,
			boolean simulateSuccess) {
		MultiValueMap<String, String> params = baseParams(PaymentMethodType.CASH, guest, simulateSuccess);
		if (cashReceived != null) {
			params.add("cashReceived", String.valueOf(cashReceived));
		}
		return params;
	}

	public static MultiValueMap<String, String> validCreditCardParams(GuestInfo guest, boolean simulateSuccess) {
		return creditCardParams(
				TEST_VALID_CARD_16,
				TEST_CARD_HOLDER,
				validCardExpiry(),
				TEST_VALID_CVV,
				guest,
				simulateSuccess);
	}

	public static MultiValueMap<String, String> creditCardParams(
			String cardNumber,
			String cardHolderName,
			String cardExpiry,
			String cardCvv,
			GuestInfo guest,
			boolean simulateSuccess) {
		MultiValueMap<String, String> params = baseParams(PaymentMethodType.CREDIT_CARD, guest, simulateSuccess);
		addIfNotNull(params, "cardNumber", cardNumber);
		addIfNotNull(params, "cardHolderName", cardHolderName);
		addIfNotNull(params, "cardExpiry", cardExpiry);
		addIfNotNull(params, "cardCvv", cardCvv);
		return params;
	}

	public static MultiValueMap<String, String> qrParams(
			String qrTransferReference,
			boolean confirmed,
			GuestInfo guest,
			boolean simulateSuccess) {
		MultiValueMap<String, String> params = baseParams(
				PaymentMethodType.BANK_TRANSFER_QR,
				guest,
				simulateSuccess);
		addIfNotNull(params, "qrTransferReference", qrTransferReference);
		params.add("qrTransferConfirmed", String.valueOf(confirmed));
		return params;
	}

	public static MultiValueMap<String, String> withTamperedPriceFields(MultiValueMap<String, String> source) {
		MultiValueMap<String, String> copy = new LinkedMultiValueMap<>(source);
		copy.add("total", "1");
		copy.add("payableTotal", "1");
		copy.add("subtotal", "1");
		copy.add("unitPrice", "1");
		return copy;
	}

	public static PaymentRequest cashPaymentRequest(long payableTotalVnd, long cashReceivedVnd) {
		return PaymentRequest.cash(BonsaiCurrencies.vnd(payableTotalVnd), cashReceivedVnd, true);
	}

	private static MultiValueMap<String, String> baseParams(
			PaymentMethodType methodType,
			GuestInfo guest,
			boolean simulateSuccess) {
		MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
		params.add("methodType", methodType.name());
		params.add("simulateSuccess", String.valueOf(simulateSuccess));
		if (guest != null) {
			addIfNotNull(params, "customerName", guest.customerName());
			addIfNotNull(params, "customerPhone", guest.customerPhone());
		}
		return params;
	}

	private static void addIfNotNull(MultiValueMap<String, String> params, String key, String value) {
		if (value != null) {
			params.add(key, value);
		}
	}

}
