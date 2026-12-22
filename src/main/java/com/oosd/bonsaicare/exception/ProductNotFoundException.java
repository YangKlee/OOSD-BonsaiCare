package com.oosd.bonsaicare.exception;

/**
 * Ngoại lệ ném ra khi không tìm thấy sản phẩm theo định danh được yêu cầu.
 */
public class ProductNotFoundException extends BusinessRuleException {

	public static final String ERROR_CODE = "PRODUCT_NOT_FOUND";

	public ProductNotFoundException(String message) {
		super(ERROR_CODE, message);
	}

}
