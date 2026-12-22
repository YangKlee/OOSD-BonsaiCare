package com.oosd.bonsaicare.exception;

import java.util.Objects;

/**
 * Ngoại lệ cơ sở cho các vi phạm quy tắc nghiệp vụ trong BonsaiCare.
 * Mỗi ngoại lệ mang một {@code errorCode} chuẩn và thông báo tiếng Việt thân thiện.
 */
public abstract class BusinessRuleException extends RuntimeException {

	private final String errorCode;

	protected BusinessRuleException(String errorCode, String message) {
		super(message);
		this.errorCode = Objects.requireNonNull(errorCode, "Mã lỗi nghiệp vụ không được để trống");
	}

	protected BusinessRuleException(String errorCode, String message, Throwable cause) {
		super(message, cause);
		this.errorCode = Objects.requireNonNull(errorCode, "Mã lỗi nghiệp vụ không được để trống");
	}

	public String getErrorCode() {
		return errorCode;
	}

}
