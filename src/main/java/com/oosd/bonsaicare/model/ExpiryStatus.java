package com.oosd.bonsaicare.model;

/**
 * Tình trạng hạn sử dụng dẫn xuất theo ngày hiện hành (UTC+7).
 */
public enum ExpiryStatus {

	VALID("Còn hạn"),
	EXPIRED("Đã hết hạn"),
	NOT_APPLICABLE("Không áp dụng");

	private final String displayName;

	ExpiryStatus(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

}
