package com.oosd.bonsaicare.exception;

/**
 * Ngoại lệ ném ra khi hạn sử dụng của sản phẩm vi phạm quy tắc theo nhóm hàng (D3, BR-PRD-05, BR-PRD-06).
 */
public class InvalidExpiryDateException extends BusinessRuleException {

	public static final String ERROR_CODE = "INVALID_EXPIRY_DATE";

	public InvalidExpiryDateException(String message) {
		super(ERROR_CODE, message);
	}

}
