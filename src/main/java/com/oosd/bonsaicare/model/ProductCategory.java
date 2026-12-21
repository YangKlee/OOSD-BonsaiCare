package com.oosd.bonsaicare.model;

/**
 * Nhóm hàng sản phẩm chăm sóc cây cảnh.
 */
public enum ProductCategory {

	FERTILIZER("Phân bón"),
	SOIL("Đất trồng"),
	WATERING_CAN("Bình tưới"),
	PRUNING_TOOL("Dụng cụ cắt tỉa");

	private final String displayName;

	ProductCategory(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

	public boolean requiresExpiryDate() {
		return this == FERTILIZER;
	}

	public boolean supportsExpiryDate() {
		return this == FERTILIZER || this == SOIL;
	}

}
