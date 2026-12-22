package com.oosd.bonsaicare.exception;

/**
 * Ngoại lệ ném ra khi dữ liệu sản phẩm không hợp lệ hoặc cố tình chỉnh sửa các trường đã bị khóa bất biến.
 */
public class InvalidProductException extends BusinessRuleException {

	public static final String ERROR_CODE = "INVALID_PRODUCT";

	private final String field;

	public InvalidProductException(String message) {
		this(null, message);
	}

	public InvalidProductException(String field, String message) {
		super(ERROR_CODE, message);
		this.field = field;
	}

	public InvalidProductException(String field, String message, Throwable cause) {
		super(ERROR_CODE, message, cause);
		this.field = field;
	}

	/**
	 * Tên trường bị lỗi để Controller gắn trực tiếp vào {@code BindingResult}; có thể {@code null} nếu lỗi mức tổng thể.
	 */
	public String getField() {
		return field;
	}

}
