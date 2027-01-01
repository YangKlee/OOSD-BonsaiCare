package com.oosd.bonsaicare.service.pricing;

import java.util.Objects;

/**
 * Abstract Decorator đóng vai trò khung chuẩn hóa (Template Method) cho mọi tầng khuyến mãi
 * trong chuỗi tính giá động của gói {@code com.oosd.bonsaicare.service.pricing}.
 *
 * <p>Phương thức {@link #calculate(PricingContext)} được khóa {@code final} nhằm bảo đảm
 * bất biến thứ tự thực thi từ trong ra ngoài: luôn gọi {@code wrappedCalculator.calculate(context)}
 * trước để thu nhận {@link PriceBreakdown} của bước trước, sau đó mới ủy quyền sang hook
 * {@link #applyDiscount(PriceBreakdown, PricingContext)}. Nhờ đó các lớp con không thể bỏ qua
 * tầng trong hoặc đảo ngược thứ tự cộng dồn khuyến mãi.
 */
public abstract class PricingDecorator implements PriceCalculator {

	protected final PriceCalculator wrappedCalculator;

	protected PricingDecorator(PriceCalculator wrappedCalculator) {
		this.wrappedCalculator = Objects.requireNonNull(
				wrappedCalculator,
				"Bộ tính giá được bọc không được để trống.");
	}

	@Override
	public final PriceBreakdown calculate(PricingContext context) {
		Objects.requireNonNull(context, "Ngữ cảnh tính giá không được để trống.");
		PriceBreakdown current = Objects.requireNonNull(
				wrappedCalculator.calculate(context),
				"Kết quả tính giá từ tầng trong không được để trống.");
		return applyDiscount(current, context);
	}

	/**
	 * Hook để từng Concrete Decorator áp dụng duy nhất công thức giảm giá của riêng mình
	 * trên kết quả {@code current} đã được tầng trong tính toán.
	 *
	 * @param current kết quả tính giá tích lũy từ tầng trong
	 * @param context ngữ cảnh tính giá bất biến mang tạm tính gốc và mốc thời gian
	 * @return kết quả tính giá sau khi áp dụng ưu đãi của tầng hiện tại
	 */
	protected abstract PriceBreakdown applyDiscount(PriceBreakdown current, PricingContext context);

}
