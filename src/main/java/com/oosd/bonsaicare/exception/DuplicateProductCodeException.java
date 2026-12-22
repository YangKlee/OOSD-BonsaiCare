package com.oosd.bonsaicare.exception;

/**
 * Ngoại lệ ném ra khi mã sản phẩm đã tồn tại trong hệ thống (không phân biệt hoa/thường,
 * kể cả sản phẩm đang ở trạng thái {@code INACTIVE}).
 */
public class DuplicateProductCodeException extends BusinessRuleException {

	public static final String ERROR_CODE = "DUPLICATE_PRODUCT_CODE";

	public DuplicateProductCodeException(String message) {
		super(ERROR_CODE, message);
	}

	public DuplicateProductCodeException(String message, Throwable cause) {
		super(ERROR_CODE, message, cause);
	}

}
