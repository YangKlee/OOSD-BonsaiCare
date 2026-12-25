package com.oosd.bonsaicare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Ngoại lệ ném ra khi dữ liệu thanh toán tại quầy không hợp lệ (PAY-BR01..04, D18, SDD §6.3).
 * Tuyệt đối không chứa số thẻ đầy đủ, {@code CVV} hay dữ liệu nhạy cảm trong thông điệp lỗi.
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidPaymentException extends BusinessRuleException {

	public static final String ERROR_CODE = "INVALID_PAYMENT";

	private final String field;

	/**
	 * Tạo ngoại lệ lỗi thanh toán mức tổng thể.
	 *
	 * @param message thông báo tiếng Việt thân thiện, không chứa dữ liệu thẻ nhạy cảm
	 */
	public InvalidPaymentException(String message) {
		this(null, message);
	}

	/**
	 * Tạo ngoại lệ lỗi thanh toán gắn với một trường biểu mẫu cụ thể (phục vụ TASK-54).
	 *
	 * @param field tên trường bị lỗi (có thể {@code null})
	 * @param message thông báo tiếng Việt thân thiện, không chứa dữ liệu thẻ nhạy cảm
	 */
	public InvalidPaymentException(String field, String message) {
		super(ERROR_CODE, message);
		this.field = field;
	}

	/**
	 * Tạo ngoại lệ lỗi thanh toán kèm nguyên nhân gốc.
	 *
	 * @param field tên trường bị lỗi (có thể {@code null})
	 * @param message thông báo tiếng Việt thân thiện
	 * @param cause ngoại lệ gốc (chỉ ghi log nội bộ)
	 */
	public InvalidPaymentException(String field, String message, Throwable cause) {
		super(ERROR_CODE, message, cause);
		this.field = field;
	}

	/**
	 * Trả về tên trường biểu mẫu bị lỗi, hoặc {@code null} nếu là lỗi mức tổng thể.
	 *
	 * @return tên trường lỗi hoặc {@code null}
	 */
	public String getField() {
		return field;
	}

}
