package com.oosd.bonsaicare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Ngoại lệ ném ra khi không tìm thấy đơn hàng theo định danh yêu cầu hoặc mã đơn sai định dạng (FR-12, UC-ORD-01 EF-2).
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class OrderNotFoundException extends BusinessRuleException {

	public static final String ERROR_CODE = "ORDER_NOT_FOUND";

	public OrderNotFoundException(String message) {
		super(ERROR_CODE, message);
	}

	public OrderNotFoundException(String message, Throwable cause) {
		super(ERROR_CODE, message, cause);
	}

}
