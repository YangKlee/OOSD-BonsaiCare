package com.oosd.bonsaicare.service;

import java.time.format.DateTimeFormatter;

final class ServiceFormatters {

	static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

	private ServiceFormatters() {
	}

	static String normalizeOptionalText(String value) {
		return (value == null || value.isBlank()) ? null : value.trim();
	}

}
