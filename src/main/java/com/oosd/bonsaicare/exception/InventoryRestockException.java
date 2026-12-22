package com.oosd.bonsaicare.exception;

public class InventoryRestockException extends RuntimeException {

	public static final String CODE_PRODUCT_NOT_SELLABLE = "PRODUCT_NOT_SELLABLE";
	public static final String CODE_INVALID_QUANTITY = "INVALID_RESTOCK_QUANTITY";
	public static final String CODE_INVALID_NOTE = "INVALID_RESTOCK_NOTE";
	public static final String CODE_STOCK_OVERFLOW = "STOCK_OVERFLOW";

	private final String errorCode;
	private final String field;

	public InventoryRestockException(String errorCode, String message) {
		this(errorCode, null, message);
	}

	public InventoryRestockException(String errorCode, String field, String message) {
		super(message);
		this.errorCode = errorCode;
		this.field = field;
	}

	public String getErrorCode() {
		return errorCode;
	}

	public String getField() {
		return field;
	}

}
