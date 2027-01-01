package com.oosd.bonsaicare.service.pricing;

import java.util.Objects;

import com.oosd.bonsaicare.model.OrderThresholdPolicy;

/**
 * Concrete Decorator áp dụng ưu đãi tự động theo ngưỡng giá trị đơn hàng ({@code ORDER_THRESHOLD}).
 *
 * <p>Điều kiện đạt ngưỡng luôn được xét trên <b>tạm tính gốc</b> {@code context.subtotalAmount()}
 * thay vì {@code current.payableTotal()} sau khi áp voucher (tuân thủ {@code EX05-BR01}, {@code D8}).
 * Số tiền thực giảm được kẹp theo {@code current.payableTotal()} bằng số nguyên {@code long} VND;
 * nếu kết quả {@code <= 0 VND} thì bỏ qua hoàn toàn để không sinh {@link AppliedDiscount}
 * hay {@code ChargeLine} giá trị {@code 0 VND} ({@code EX05-BR08}, {@code D8}).
 */
public class OrderThresholdDiscountDecorator extends PricingDecorator {

	private final long minOrderAmount;
	private final long discountAmount;
	private final String label;

	public OrderThresholdDiscountDecorator(
			PriceCalculator wrappedCalculator,
			long minOrderAmount,
			long discountAmount,
			String label) {
		super(wrappedCalculator);
		if (minOrderAmount < 0L) {
			throw new IllegalArgumentException("Ngưỡng đơn tối thiểu không được nhỏ hơn 0 VND.");
		}
		if (discountAmount < 0L) {
			throw new IllegalArgumentException("Số tiền giảm theo ngưỡng không được nhỏ hơn 0 VND.");
		}
		if (label == null || label.isBlank()) {
			throw new IllegalArgumentException("Nhãn hiển thị ưu đãi ngưỡng không được để trống.");
		}
		this.minOrderAmount = minOrderAmount;
		this.discountAmount = discountAmount;
		this.label = label.trim();
	}

	/**
	 * Chụp chính sách tại thời điểm dựng bộ tính. Chính sách đang tắt không giảm tiền (EX05-BR05).
	 *
	 * @param wrappedCalculator bộ tính giá tầng trong
	 * @param policy chính sách ưu đãi theo ngưỡng
	 * @throws NullPointerException nếu thiếu bộ tính giá hoặc chính sách
	 */
	public OrderThresholdDiscountDecorator(PriceCalculator wrappedCalculator, OrderThresholdPolicy policy) {
		this(
				wrappedCalculator,
				Objects.requireNonNull(policy, "Chính sách ưu đãi ngưỡng không được để trống.").getMinOrderAmount(),
				policy.isEnabled() ? policy.getDiscountAmount() : 0L,
				policy.getLabel());
	}

	@Override
	protected PriceBreakdown applyDiscount(PriceBreakdown current, PricingContext context) {
		Objects.requireNonNull(current, "Kết quả tính giá hiện tại không được để trống.");
		Objects.requireNonNull(context, "Ngữ cảnh tính giá không được để trống.");

		if (context.subtotalAmount() < minOrderAmount) {
			return current;
		}

		long discount = Math.min(discountAmount, current.payableTotal());
		if (discount <= 0L) {
			return current;
		}

		return current.withDiscount(new AppliedDiscount(
				AppliedDiscount.SOURCE_ORDER_THRESHOLD,
				null,
				label,
				discount));
	}

}
