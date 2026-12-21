package com.oosd.bonsaicare.model;

/**
 * Đơn vị bán chuẩn hóa theo đơn vị nguyên (Metric.UNIT).
 */
public enum SaleUnit {

	BAG("Túi"),
	BOX("Hộp"),
	SACK("Bao"),
	PIECE("Cái"),
	SET("Bộ");

	private final String displayName;

	SaleUnit(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

}
