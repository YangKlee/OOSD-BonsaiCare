package com.oosd.bonsaicare.service.payment;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * DTO chứa thông tin hiển thị mã QR chuyển khoản tạm thời tại quầy (TASK-55, TASK-57, D18).
 */
public record QrPaymentPreview(
		String qrSessionId,
		long amountVnd,
		String transferContent,
		LocalDateTime expiresAt) {

	public QrPaymentPreview {
		if (qrSessionId == null || qrSessionId.isBlank()) {
			throw new IllegalArgumentException("Mã phiên QR không được để trống");
		}
		if (amountVnd < 0) {
			throw new IllegalArgumentException("Số tiền chuyển khoản QR không được âm");
		}
		if (transferContent == null || transferContent.isBlank()) {
			throw new IllegalArgumentException("Nội dung chuyển khoản QR không được để trống");
		}
		Objects.requireNonNull(expiresAt, "Thời gian hiệu lực mã QR không được để trống");
	}

}
