package com.oosd.bonsaicare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InventoryRestockException extends BusinessRuleException {

	public static final String CODE_PRODUCT_NOT_SELLABLE = "PRODUCT_NOT_SELLABLE";
	public static final String CODE_INVALID_QUANTITY = "INVALID_RESTOCK_QUANTITY";
	public static final String CODE_INVALID_NOTE = "INVALID_RESTOCK_NOTE";
	public static final String CODE_STOCK_OVERFLOW = "STOCK_OVERFLOW";

	private final String field;

	public InventoryRestockException(String errorCode, String message) {
		this(errorCode, null, message);
	}

	public InventoryRestockException(String errorCode, String field, String message) {
		super(errorCode, message);
		this.field = field;
	}

	public String getField() {
		return field;
	}

}
