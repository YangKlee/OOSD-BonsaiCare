package com.oosd.bonsaicare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class ResourceNotFoundException extends RuntimeException {

	public static final String ERROR_CODE = "RESOURCE_NOT_FOUND";

	private final String errorCode;

	public ResourceNotFoundException(String message) {
		super(message);
		this.errorCode = ERROR_CODE;
	}

	public String getErrorCode() {
		return errorCode;
	}

}
