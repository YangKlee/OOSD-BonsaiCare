package com.oosd.bonsaicare.model;

/**
 * Loại cây phù hợp với sản phẩm (giá trị {@link #GENERAL} loại trừ lẫn nhau với các loại cây cụ thể).
 */
public enum PlantType {

	BONSAI("Bonsai"),
	INDOOR_PLANT("Cây nội thất"),
	ORCHID("Hoa lan"),
	SUCCULENT_CACTUS("Sen đá & Xương rồng"),
	ORNAMENTAL_FRUIT("Cây ăn trái cảnh"),
	GARDEN_PLANT("Cây sân vườn / Công trình"),
	GENERAL("Dùng chung");

	private final String displayName;

	PlantType(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

}
