package com.oosd.bonsaicare.service;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.salespointframework.payment.PaymentMethod;

import com.oosd.bonsaicare.dto.OrderDetailView.PaymentDetailRow;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.LegacyPaymentMethod;

/**
 * Helper chuyển đổi bản chụp thanh toán {@code paymentDetailsSnapshot} sang các dòng hiển thị an toàn theo chuẩn PCI
 * (PAY-BR03, PAY-BR06) cho ba phương thức tại quầy (D18) và tương thích đọc lại đơn hàng lịch sử (COD, PAY_LATER).
 */
final class OrderPaymentSnapshotFormatter {

	private static final Locale VI_LOCALE = Locale.forLanguageTag("vi-VN");
	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final Pattern RAW_CARD_NUMBER_PATTERN = Pattern.compile("\\b(?:\\d[\\s-]?){13,19}\\b");
	private static final Pattern CVV_FRAGMENT_PATTERN =
			Pattern.compile("(?i)(?:^|[;,\\s])(?:card_?cvv|cvv|cvc|security_?code)\\s*[:=]\\s*[^;,\\r\\n]+");
	private static final Pattern JSON_PAIR_PATTERN =
			Pattern.compile("\"([^\"]+)\"\\s*:\\s*(?:\"([^\"]*)\"|([^,}\\s]+))");

	private OrderPaymentSnapshotFormatter() {
	}

	static String paymentMethodLabel(BonsaiOrder order) {
		return paymentMethodLabel(order.getPaymentMethodTypeCode(), order.getPaymentMethod());
	}

	static String paymentMethodLabel(String methodTypeCode, PaymentMethod paymentMethod) {
		String normalized = methodTypeCode == null ? "" : methodTypeCode.trim().toUpperCase(Locale.ROOT);
		return switch (normalized) {
			case "CASH" -> "Tiền mặt tại quầy";
			case "CREDIT_CARD" -> "Thẻ tín dụng";
			case "BANK_TRANSFER_QR" -> "Chuyển khoản QR";
			case "COD" -> "Thanh toán khi nhận hàng";
			case "PAY_LATER" -> "Mua trước trả sau";
			default -> {
				if (paymentMethod instanceof LegacyPaymentMethod legacy && !legacy.getDescription().isBlank()) {
					yield legacy.getDescription();
				}
				yield normalized.isEmpty() ? "Không xác định" : methodTypeCode.trim();
			}
		};
	}

	static String paymentStatusLabel(String statusCode) {
		String normalized = statusCode == null ? "" : statusCode.trim().toUpperCase(Locale.ROOT);
		return switch (normalized) {
			case "PAID" -> "Đã thanh toán";
			case "FAILED" -> "Thất bại";
			case "PENDING_COD" -> "Chờ thu hộ";
			case "DEFERRED" -> "Trả sau";
			default -> normalized.isEmpty() ? "Không xác định" : statusCode.trim();
		};
	}

	static String formatVnd(long amount) {
		NumberFormat formatter = NumberFormat.getIntegerInstance(VI_LOCALE);
		formatter.setGroupingUsed(true);
		return formatter.format(amount) + " đ";
	}

	static List<PaymentDetailRow> formatPaymentRows(BonsaiOrder order) {
		Map<String, String> parsed = parseKeyValues(order.getPaymentDetailsSnapshot());
		List<PaymentDetailRow> rows = new ArrayList<>();

		String methodCode = order.getPaymentMethodTypeCode();
		if (methodCode != null) {
			switch (methodCode.toUpperCase(Locale.ROOT)) {
				case "CASH" -> appendCashRows(rows, parsed);
				case "COD" -> appendLegacyCodRows(rows, parsed);
				case "CREDIT_CARD" -> appendCreditCardRows(rows, parsed, order);
				case "BANK_TRANSFER_QR" -> appendQrRows(rows, parsed, order);
				case "PAY_LATER" -> appendLegacyPayLaterRows(rows, parsed);
				default -> {
					// Rơi về nhánh sanitizeFallback bên dưới.
				}
			}
		}

		if (rows.isEmpty()) {
			String fallback = sanitizeFallback(order);
			if (fallback != null && !fallback.isBlank()) {
				rows.add(new PaymentDetailRow("Chi tiết thanh toán", fallback));
			}
		}
		return List.copyOf(rows);
	}

	private static void appendCashRows(List<PaymentDetailRow> rows, Map<String, String> parsed) {
		String cashReceived = firstPresent(parsed, "cashreceived", "cash_received", "tendered", "tienkhachdua");
		String changeAmount = firstPresent(parsed, "changeamount", "change_amount", "change", "tienthoilai");

		if (cashReceived != null) {
			rows.add(new PaymentDetailRow("Tiền khách đưa", formatAmountOrRaw(cashReceived)));
		}
		if (changeAmount != null) {
			rows.add(new PaymentDetailRow("Tiền thối lại", formatAmountOrRaw(changeAmount)));
		}
	}

	private static void appendLegacyCodRows(List<PaymentDetailRow> rows, Map<String, String> parsed) {
		String recipientName = firstPresent(parsed, "recipientname", "recipient_name", "recipient", "nguoinhan", "name");
		String recipientPhone = firstPresent(parsed, "recipientphone", "recipient_phone", "phone", "sdt");
		String address = firstPresent(parsed, "shippingaddress", "shipping_address", "address", "diachi");

		if (recipientName != null || recipientPhone != null) {
			String maskedPhone = recipientPhone != null ? maskPhone(recipientPhone) : null;
			String recipientDisplay = joinWithDot(recipientName, maskedPhone);
			rows.add(new PaymentDetailRow("Người nhận", recipientDisplay));
		}
		if (address != null) {
			rows.add(new PaymentDetailRow("Địa chỉ", address));
		}
	}

	private static void appendCreditCardRows(
			List<PaymentDetailRow> rows,
			Map<String, String> parsed,
			BonsaiOrder order) {
		String card = firstPresent(parsed, "card", "maskedcard", "masked_card", "cardnumber", "card_number",
				"last4", "cardlast4", "card_last4");
		if (card == null && order.getPaymentMethod() instanceof BonsaiPaymentMethod bpm) {
			card = bpm.getMaskedSummary().split("\\|", 2)[0];
		}
		// Không hiển thị nguyên văn bản chụp thẻ, kể cả khi dữ liệu cũ đã có dấu che.
		rows.add(new PaymentDetailRow("Số thẻ", maskCardNumber(card)));
	}

	private static void appendQrRows(
			List<PaymentDetailRow> rows,
			Map<String, String> parsed,
			BonsaiOrder order) {
		String txCode = firstPresent(
				parsed,
				"txcode", "tx_code", "transactioncode", "transaction_code",
				"qrtransferreference", "qr_transfer_reference", "qrref", "reference", "ref");
		String transferContent = firstPresent(
				parsed,
				"transfercontent", "transfer_content", "memo", "content", "description", "noidung");

		if (txCode == null && order.getPaymentReference() != null && !order.getPaymentReference().isBlank()) {
			txCode = order.getPaymentReference();
		}
		if (transferContent == null && txCode != null) {
			transferContent = txCode;
		}

		if (txCode != null) {
			rows.add(new PaymentDetailRow("Mã giao dịch", txCode));
		}
		if (transferContent != null) {
			rows.add(new PaymentDetailRow("Nội dung chuyển khoản", transferContent));
		}
	}

	private static void appendLegacyPayLaterRows(List<PaymentDetailRow> rows, Map<String, String> parsed) {
		String term = firstPresent(parsed, "termdays", "term_days", "paylatertermdays", "pay_later_term_days", "term", "kyhan");
		if (term != null) {
			rows.add(new PaymentDetailRow("Kỳ hạn", formatTerm(term)));
		}

		String rawDueDate = firstPresent(parsed, "duedate", "due_date", "paymentduedate", "payment_due_date", "hanthanhtoan");
		if (rawDueDate != null) {
			rows.add(new PaymentDetailRow("Hạn thanh toán", formatDateOrRaw(rawDueDate)));
		}
	}

	static Map<String, String> parseKeyValues(String snapshot) {
		Map<String, String> result = new LinkedHashMap<>();
		if (snapshot == null || snapshot.isBlank()) {
			return result;
		}
		String trimmed = snapshot.trim();
		if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
			Matcher matcher = JSON_PAIR_PATTERN.matcher(trimmed);
			while (matcher.find()) {
				String key = normalizeKey(matcher.group(1));
				String value = matcher.group(2) != null ? matcher.group(2) : matcher.group(3);
				putIfSafe(result, key, value);
			}
			if (!result.isEmpty()) {
				return result;
			}
		}

		String[] segments = trimmed.split("[;\\r\\n]+");
		for (String segment : segments) {
			String part = segment.trim();
			if (part.isEmpty()) {
				continue;
			}
			int sepIndex = part.indexOf('=');
			if (sepIndex < 0) {
				sepIndex = part.indexOf(':');
			}
			if (sepIndex <= 0 || sepIndex >= part.length() - 1) {
				continue;
			}
			String key = normalizeKey(part.substring(0, sepIndex));
			String value = part.substring(sepIndex + 1).trim();
			putIfSafe(result, key, value);
		}
		return result;
	}

	private static void putIfSafe(Map<String, String> target, String key, String value) {
		if (key.isEmpty() || value == null || value.isBlank()) {
			return;
		}
		if (isSensitiveKey(key)) {
			return;
		}
		target.putIfAbsent(key, value.trim());
	}

	private static boolean isSensitiveKey(String normalizedKey) {
		return normalizedKey.contains("cvv")
				|| normalizedKey.contains("cvc")
				|| normalizedKey.contains("securitycode");
	}

	private static String normalizeKey(String rawKey) {
		return rawKey.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s-]+", "");
	}

	private static String firstPresent(Map<String, String> map, String... keys) {
		for (String key : keys) {
			String value = map.get(key);
			if (value != null && !value.isBlank()) {
				return value;
			}
		}
		return null;
	}

	private static String formatAmountOrRaw(String raw) {
		String digitsOnly = raw.replaceAll("[.,\\sđVNDvnd]+", "");
		if (digitsOnly.matches("-?\\d+")) {
			try {
				return formatVnd(Long.parseLong(digitsOnly));
			} catch (NumberFormatException ignored) {
				return raw;
			}
		}
		return raw;
	}

	private static String formatTerm(String rawTerm) {
		if (rawTerm.matches("\\d+")) {
			return rawTerm + " ngày";
		}
		return rawTerm;
	}

	private static String formatDateOrRaw(String rawDate) {
		try {
			return LocalDate.parse(rawDate.trim()).format(DATE_FORMAT);
		} catch (DateTimeParseException ex) {
			return rawDate;
		}
	}

	static String maskPhone(String rawPhone) {
		if (rawPhone == null || rawPhone.isBlank()) {
			return "";
		}
		String trimmed = rawPhone.trim();
		if (trimmed.contains("•") || trimmed.contains("*")) {
			return trimmed;
		}
		String digits = trimmed.replaceAll("\\D", "");
		if (digits.length() >= 7) {
			String prefix = digits.substring(0, 2);
			String suffix = digits.substring(digits.length() - 3);
			return prefix + "•• ••• " + suffix;
		}
		return trimmed;
	}

	private static String joinWithDot(String left, String right) {
		if (left != null && !left.isBlank() && right != null && !right.isBlank()) {
			return left + " · " + right;
		}
		if (left != null && !left.isBlank()) {
			return left;
		}
		return right == null ? "" : right;
	}

	static String maskCardNumber(String rawCard) {
		String card = rawCard == null ? "" : rawCard.replaceAll("[\\s-]", "");
		if (!card.matches("[0-9*Xx•]{0,15}[0-9]{4}")) {
			return "**** **** **** ****";
		}
		return "**** **** **** " + card.substring(card.length() - 4);
	}

	private static String sanitizeFallback(BonsaiOrder order) {
		String raw = order.getPaymentDetailsSnapshot();
		if (raw == null || raw.isBlank()) {
			if (order.getPaymentMethod() instanceof BonsaiPaymentMethod bpm) {
				raw = bpm.getMaskedSummary();
			} else if (order.getPaymentMethod() instanceof LegacyPaymentMethod legacy) {
				raw = legacy.getMaskedSummary();
			}
		}
		if (raw == null || raw.isBlank()) {
			return null;
		}
		String withoutCvv = CVV_FRAGMENT_PATTERN.matcher(raw).replaceAll("").trim();
		Matcher cardMatcher = RAW_CARD_NUMBER_PATTERN.matcher(withoutCvv);
		StringBuilder sb = new StringBuilder();
		while (cardMatcher.find()) {
			String matched = cardMatcher.group();
			String digits = matched.replaceAll("\\D", "");
			if (digits.length() >= 13) {
				cardMatcher.appendReplacement(sb, Matcher.quoteReplacement(maskCardNumber(digits)));
			} else {
				cardMatcher.appendReplacement(sb, Matcher.quoteReplacement(matched));
			}
		}
		cardMatcher.appendTail(sb);
		return sb.toString().trim();
	}

}
