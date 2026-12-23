package com.oosd.bonsaicare.service.pricing;

import java.util.Objects;

/**
 * Concrete Component gốc khởi tạo {@link PriceBreakdown} chưa có khoản giảm giá từ {@link PricingContext}.
 * Thuần Java, không phụ thuộc Spring Context, cơ sở dữ liệu hay bảo mật.
 */
public class BaseOrderPriceCalculator implements PriceCalculator {

	@Override
	public PriceBreakdown calculate(PricingContext context) {
		Objects.requireNonNull(context, "Ngữ cảnh tính giá không được để trống.");
		return PriceBreakdown.ofBase(context.subtotalAmount());
	}

}
