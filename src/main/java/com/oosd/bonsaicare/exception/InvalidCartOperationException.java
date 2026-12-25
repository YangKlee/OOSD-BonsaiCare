package com.oosd.bonsaicare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidCartOperationException extends BusinessRuleException {

	public static final String ERROR_CODE = "INVALID_CART_OPERATION";

	public InvalidCartOperationException(String message) {
		super(ERROR_CODE, message);
	}

	public InvalidCartOperationException(String message, Throwable cause) {
		super(ERROR_CODE, message, cause);
	}

}
