package com.oosd.bonsaicare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidFilterCriteriaException extends BusinessRuleException {

	public InvalidFilterCriteriaException() {
		super("INVALID_FILTER_CRITERIA", "Tiêu chí lọc sản phẩm không hợp lệ.");
	}

}
