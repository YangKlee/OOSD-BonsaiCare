package com.oosd.bonsaicare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidVoucherException extends BusinessRuleException {

	public static final String ERROR_CODE = "INVALID_VOUCHER";

	private final String field;

	public InvalidVoucherException(String message) {
		this(null, message, null);
	}

	public InvalidVoucherException(String message, Throwable cause) {
		this(null, message, cause);
	}

	public InvalidVoucherException(String field, String message) {
		this(field, message, null);
	}

	public InvalidVoucherException(String field, String message, Throwable cause) {
		super(ERROR_CODE, message, cause);
		this.field = field;
	}

	public String getField() {
		return field;
	}

}
