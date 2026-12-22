package com.oosd.bonsaicare.exception;

public class InvalidVoucherException extends RuntimeException {

	public static final String ERROR_CODE = "INVALID_VOUCHER";

	private final String errorCode;

	public InvalidVoucherException(String message) {
		super(message);
		this.errorCode = ERROR_CODE;
	}

	public String getErrorCode() {
		return errorCode;
	}

}
