package com.oosd.bonsaicare.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class PaymentSnapshotSanitizer {

	private static final Pattern RAW_CARD_NUMBER_PATTERN = Pattern.compile("\\b(?:\\d[\\s-]?){13,19}\\b");
	private static final Pattern CVV_FRAGMENT_PATTERN =
			Pattern.compile("(?i)(?:^|[;,\\s])(?:card_?cvv|cvv|cvc|security_?code)\\s*[:=]\\s*[^;,\\r\\n]+");

	private PaymentSnapshotSanitizer() {
	}

	static boolean isSensitiveKey(String normalizedKey) {
		return normalizedKey.contains("cvv")
				|| normalizedKey.contains("cvc")
				|| normalizedKey.contains("securitycode");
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

	static String maskCardNumber(String rawCard) {
		String card = rawCard == null ? "" : rawCard.replaceAll("[\\s-]", "");
		if (!card.matches("[0-9*Xx•]{0,15}[0-9]{4}")) {
			return "**** **** **** ****";
		}
		return "**** **** **** " + card.substring(card.length() - 4);
	}

	static String sanitizeRawText(String raw) {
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
