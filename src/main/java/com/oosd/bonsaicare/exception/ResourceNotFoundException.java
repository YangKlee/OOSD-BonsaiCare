package com.oosd.bonsaicare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class ResourceNotFoundException extends BusinessRuleException {

	public static final String ERROR_CODE = "RESOURCE_NOT_FOUND";

	public ResourceNotFoundException(String message) {
		super(ERROR_CODE, message);
	}

	public ResourceNotFoundException(String message, Throwable cause) {
		super(ERROR_CODE, message, cause);
	}

}
