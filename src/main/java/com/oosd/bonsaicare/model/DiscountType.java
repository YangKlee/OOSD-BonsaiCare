package com.oosd.bonsaicare.model;

/**
 * Loại giảm giá áp dụng cho mã voucher.
 */
public enum DiscountType {

	PERCENTAGE("Phần trăm (%)"),
	FIXED_AMOUNT("Số tiền cố định (VND)");

	private final String displayName;

	DiscountType(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

}
