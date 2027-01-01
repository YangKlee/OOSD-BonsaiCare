package com.oosd.bonsaicare.service.pricing;

/**
 * Value Object bất biến mô tả một khoản giảm giá đã áp dụng để ánh xạ 1-1 sang {@code ChargeLine} âm của Salespoint.
 * Thứ tự thành phần {@code (sourceType, code, label, amount)} theo hợp đồng {@code TASK-46}; dùng {@code String}
 * cho {@code sourceType} để dễ mở rộng thêm nguồn ưu đãi mới mà không khóa cứng vào enum đóng.
 *
 * @param sourceType mã loại nguồn giảm giá (ví dụ {@link #SOURCE_VOUCHER_PERCENTAGE})
 * @param code mã voucher nếu có; cho phép {@code null} với ưu đãi tự động theo ngưỡng
 * @param label nhãn hiển thị khoản giảm giá
 * @param amount số tiền thực giảm (số nguyên VND dương)
 */
public record AppliedDiscount(String sourceType, String code, String label, long amount) {

	public static final String SOURCE_VOUCHER_PERCENTAGE = "VOUCHER_PERCENTAGE";
	public static final String SOURCE_VOUCHER_FIXED = "VOUCHER_FIXED";
	public static final String SOURCE_ORDER_THRESHOLD = "ORDER_THRESHOLD";

	public AppliedDiscount {
		if (sourceType == null || sourceType.isBlank()) {
			throw new IllegalArgumentException("Loại nguồn giảm giá không được để trống.");
		}
		if (label == null || label.isBlank()) {
			throw new IllegalArgumentException("Nhãn hiển thị khoản giảm giá không được để trống.");
		}
		if (amount <= 0L) {
			throw new IllegalArgumentException("Số tiền giảm giá phải lớn hơn 0 VND.");
		}
		sourceType = sourceType.trim();
		code = (code == null || code.isBlank()) ? null : code.trim();
		label = label.trim();
	}

}
