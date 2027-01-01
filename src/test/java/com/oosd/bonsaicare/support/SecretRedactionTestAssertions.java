package com.oosd.bonsaicare.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Pattern;

/**
 * Tiện ích kiểm thử dùng chung (DRY) giúp xác minh HTML và log không rò rỉ số thẻ hay mã {@code CVV},
 * đồng thời loại trừ các chuỗi ngẫu nhiên hợp lệ ({@code _csrf}, UUID, dấu thời gian mili-giây)
 * để loại bỏ hoàn toàn lỗi kiểm thử không ổn định (flaky test) khi chuỗi 3 chữ số trùng ngẫu nhiên.
 */
public final class SecretRedactionTestAssertions {

	private static final Pattern CSRF_INPUT_PATTERN = Pattern.compile(
			"<input\\b[^>]*\\bname\\s*=\\s*\"_csrf\"[^>]*>",
			Pattern.CASE_INSENSITIVE);
	private static final Pattern UUID_PATTERN = Pattern.compile(
			"\\b[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\b");
	private static final Pattern TIMESTAMP_PATTERN = Pattern.compile(
			"\\b\\d{4}-\\d{2}-\\d{2}[T ]\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?(?:[+-]\\d{2}:\\d{2}|Z)?\\b"
					+ "|\\b\\d{2}:\\d{2}:\\d{2}\\.\\d{3}\\b");

	private SecretRedactionTestAssertions() {
	}

	/**
	 * Loại bỏ input {@code _csrf}, chuỗi UUID và dấu thời gian log khỏi nội dung trước khi kiểm tra
	 * chuỗi ngắn như mã {@code CVV} 3–4 chữ số.
	 */
	public static String stripDynamicTokens(String rawContent) {
		if (rawContent == null) {
			return "";
		}
		String stripped = CSRF_INPUT_PATTERN.matcher(rawContent).replaceAll("");
		stripped = UUID_PATTERN.matcher(stripped).replaceAll("");
		return TIMESTAMP_PATTERN.matcher(stripped).replaceAll("");
	}

	/**
	 * Khẳng định HTML phản hồi tuyệt đối không chứa số thẻ đầy đủ hoặc mã {@code CVV}.
	 */
	public static void assertHtmlRedactsCardSecrets(String html, String cvv, String... pans) {
		String sanitized = stripDynamicTokens(html);
		for (String pan : pans) {
			assertThat(html)
					.as("HTML không được chứa số thẻ đầy đủ")
					.doesNotContain(pan);
		}
		assertThat(sanitized)
				.as("HTML (sau khi bỏ _csrf/UUID ngẫu nhiên) không được chứa mã CVV")
				.doesNotContain(cvv);
		assertThat(html)
				.as("HTML không được echo mã CVV trong thuộc tính value hoặc nội dung thẻ")
				.doesNotContain("value=\"" + cvv + "\"")
				.doesNotContain(">" + cvv + "<");
	}

	/**
	 * Khẳng định nội dung log không chứa mã {@code CVV} hoặc các giá trị nhạy cảm bị cấm ghi log.
	 */
	public static void assertLogRedactsSensitiveData(String logContent, String cvv, String... forbiddenValues) {
		String sanitized = stripDynamicTokens(logContent);
		assertThat(sanitized)
				.as("Log (sau khi bỏ UUID/timestamp) tuyệt đối không được chứa mã CVV")
				.doesNotContain(cvv);
		for (String forbidden : forbiddenValues) {
			assertThat(logContent)
					.as("Log tuyệt đối không được chứa dữ liệu nhạy cảm")
					.doesNotContain(forbidden);
		}
	}

}
