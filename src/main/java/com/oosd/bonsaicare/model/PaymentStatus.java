package com.oosd.bonsaicare.model;

/**
 * Trạng thái thanh toán nghiệp vụ trên đơn hàng {@link BonsaiOrder}.
 */
public enum PaymentStatus {

	PAID("Đã thanh toán"),
	PENDING_COD("Chờ thu hộ COD"),
	DEFERRED("Ghi nợ trả sau"),
	FAILED("Thanh toán thất bại");

	private final String displayName;

	PaymentStatus(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

}
