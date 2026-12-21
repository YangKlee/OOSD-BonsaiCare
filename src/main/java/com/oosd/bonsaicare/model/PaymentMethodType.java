package com.oosd.bonsaicare.model;

/**
 * Phương thức thanh toán mô phỏng theo kênh bán quầy / mua trực tuyến.
 */
public enum PaymentMethodType {

	CASH("Tiền mặt tại quầy"),
	COD("Thanh toán khi nhận hàng (COD)"),
	CREDIT_CARD("Thẻ tín dụng / ghi nợ"),
	BANK_TRANSFER_QR("Chuyển khoản ngân hàng (QR)"),
	PAY_LATER("Mua trước trả sau");

	private final String displayName;

	PaymentMethodType(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

}
