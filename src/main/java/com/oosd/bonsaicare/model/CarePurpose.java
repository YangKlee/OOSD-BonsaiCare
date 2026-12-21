package com.oosd.bonsaicare.model;

/**
 * Mục đích chăm sóc cây cảnh của sản phẩm.
 */
public enum CarePurpose {

	NUTRITION("Bón dinh dưỡng"),
	ROOT_FLOWER_BOOST("Kích rễ / Kích hoa"),
	REPOTTING_SOIL("Thay đất & Cải tạo giá thể"),
	WATERING_MISTING("Tưới nước & Phun sương"),
	PRUNING_SHAPING("Cắt tỉa & Tạo dáng"),
	BASIC_PEST_CONTROL("Phòng trừ sâu bệnh cơ bản");

	private final String displayName;

	CarePurpose(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

}
