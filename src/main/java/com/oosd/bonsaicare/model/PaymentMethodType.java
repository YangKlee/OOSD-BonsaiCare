package com.oosd.bonsaicare.model;

/**
 * Phương thức thanh toán mô phỏng tại quầy.
 */
public enum PaymentMethodType {

	CASH("Tiền mặt tại quầy"),
	CREDIT_CARD("Thẻ tín dụng / ghi nợ"),
	BANK_TRANSFER_QR("Chuyển khoản ngân hàng (QR)");

	private final String displayName;

	PaymentMethodType(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

}
