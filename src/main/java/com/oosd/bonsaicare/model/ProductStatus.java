package com.oosd.bonsaicare.model;

/**
 * Trạng thái kinh doanh của sản phẩm (xóa mềm bằng {@link #INACTIVE}).
 */
public enum ProductStatus {

	ACTIVE("Đang kinh doanh"),
	INACTIVE("Ngừng kinh doanh");

	private final String displayName;

	ProductStatus(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

}
