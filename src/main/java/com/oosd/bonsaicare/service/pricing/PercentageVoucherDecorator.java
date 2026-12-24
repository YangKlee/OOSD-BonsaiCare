package com.oosd.bonsaicare.service.pricing;

import java.util.Objects;

import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.Voucher;

/**
 * Concrete Decorator áp dụng voucher giảm giá theo phần trăm ({@link DiscountType#PERCENTAGE}).
 *
 * <p>Công thức tuân thủ {@code EX05-BR02}, {@code EX05-BR05} và {@code EX05-BR08} bằng số nguyên
 * {@code long} VND (không dùng số thực dấu phẩy động):
 * <ol>
 *   <li>Tính {@code raw = floor(subtotalAmount * rate / 100)} bằng thương và số dư.</li>
 *   <li>Cắt trần theo {@code maxDiscountAmount} nếu voucher có cấu hình mức giảm tối đa.</li>
 *   <li>Kẹp số tiền thực giảm không vượt quá {@code current.payableTotal()} để chặn âm tiền.</li>
 *   <li>Bỏ qua và trả nguyên {@code current} nếu mức thực giảm {@code <= 0 VND}.</li>
 * </ol>
 */
public class PercentageVoucherDecorator extends PricingDecorator {

	private static final long PERCENT_BASE = 100L;

	private final long rate;
	private final Long maxDiscountAmount;
	private final String code;
	private final String label;

	/**
	 * Chụp thông tin voucher để việc cập nhật sau đó chỉ ảnh hưởng đến bộ tính mới (EX-05.1).
	 *
	 * @param wrappedCalculator bộ tính giá tầng trong
	 * @param voucher voucher phần trăm đã được xác thực
	 * @throws NullPointerException nếu thiếu bộ tính giá hoặc voucher
	 * @throws IllegalArgumentException nếu voucher không thuộc loại phần trăm
	 */
	public PercentageVoucherDecorator(PriceCalculator wrappedCalculator, Voucher voucher) {
		super(wrappedCalculator);
		Objects.requireNonNull(voucher, "Voucher không được để trống.");
		if (voucher.getDiscountType() != DiscountType.PERCENTAGE) {
			throw new IllegalArgumentException(
					"PercentageVoucherDecorator chỉ chấp nhận voucher loại PERCENTAGE.");
		}
		this.rate = voucher.getDiscountValue();
		this.maxDiscountAmount = voucher.getMaxDiscountAmount();
		this.code = voucher.getCode();
		this.label = buildVoucherLabel(voucher);
	}

	@Override
	protected PriceBreakdown applyDiscount(PriceBreakdown current, PricingContext context) {
		Objects.requireNonNull(current, "Kết quả tính giá hiện tại không được để trống.");
		Objects.requireNonNull(context, "Ngữ cảnh tính giá không được để trống.");

		// Với tỷ lệ 1..99%, tách số dư trước khi nhân để tránh tràn long và chỉ làm tròn xuống một lần.
		long subtotal = context.subtotalAmount();
		long rawDiscount = (subtotal / PERCENT_BASE) * rate
				+ (subtotal % PERCENT_BASE) * rate / PERCENT_BASE;
		long cappedDiscount = (maxDiscountAmount != null)
				? Math.min(rawDiscount, maxDiscountAmount)
				: rawDiscount;
		long discount = Math.min(cappedDiscount, current.payableTotal());

		if (discount <= 0L) {
			return current;
		}

		return current.withDiscount(new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE,
				code,
				label,
				discount));
	}

	private static String buildVoucherLabel(Voucher voucher) {
		String description = voucher.getDescription();
		if (description == null || description.isBlank()) {
			return "Voucher " + voucher.getCode();
		}
		return "Voucher " + voucher.getCode() + " - " + description.trim();
	}

}
