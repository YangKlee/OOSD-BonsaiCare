package com.oosd.bonsaicare.service.pricing;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Value Object bất biến mang dữ liệu đầu vào cố định xuyên suốt chuỗi Decorator tính giá.
 *
 * @param subtotalAmount tạm tính gốc của đơn hàng (số nguyên VND, không âm)
 * @param evaluatedAt thời điểm đánh giá điều kiện khuyến mãi
 */
public record PricingContext(long subtotalAmount, LocalDateTime evaluatedAt) {

	public PricingContext {
		if (subtotalAmount < 0L) {
			throw new IllegalArgumentException("Tạm tính đơn hàng không được nhỏ hơn 0 VND.");
		}
		Objects.requireNonNull(evaluatedAt, "Thời điểm đánh giá giá không được để trống.");
	}

}
