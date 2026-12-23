package com.oosd.bonsaicare.service.pricing;

/**
 * Hợp đồng Component dùng chung cho bộ tính giá gốc và mọi tầng Decorator khuyến mãi.
 */
public interface PriceCalculator {

	/**
	 * Tính toán chi tiết giá và các khoản giảm áp dụng từ ngữ cảnh đầu vào.
	 *
	 * @param context ngữ cảnh tính giá bất biến
	 * @return kết quả tính giá bất biến
	 */
	PriceBreakdown calculate(PricingContext context);

}
