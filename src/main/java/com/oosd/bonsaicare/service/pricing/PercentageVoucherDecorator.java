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
 *   <li>Tính {@code raw = floor(subtotalAmount * discountValue / 100)} qua {@link Math#multiplyExact}
 *       và {@link Math#floorDiv}.</li>
 *   <li>Cắt trần theo {@code maxDiscountAmount} nếu voucher có cấu hình mức giảm tối đa.</li>
 *   <li>Kẹp số tiền thực giảm không vượt quá {@code current.payableTotal()} để chặn âm tiền.</li>
 *   <li>Bỏ qua và trả nguyên {@code current} nếu mức thực giảm {@code <= 0 VND}.</li>
 * </ol>
 */
public class PercentageVoucherDecorator extends PricingDecorator {

	private final Voucher voucher;

	public PercentageVoucherDecorator(PriceCalculator wrappedCalculator, Voucher voucher) {
		super(wrappedCalculator);
		Objects.requireNonNull(voucher, "Voucher không được để trống.");
		if (voucher.getDiscountType() != DiscountType.PERCENTAGE) {
			throw new IllegalArgumentException(
					"PercentageVoucherDecorator chỉ chấp nhận voucher loại PERCENTAGE.");
		}
		this.voucher = voucher;
	}

	@Override
	protected PriceBreakdown applyDiscount(PriceBreakdown current, PricingContext context) {
		Objects.requireNonNull(current, "Kết quả tính giá hiện tại không được để trống.");
		Objects.requireNonNull(context, "Ngữ cảnh tính giá không được để trống.");

		long rawDiscount = Math.floorDiv(
				Math.multiplyExact(context.subtotalAmount(), voucher.getDiscountValue()),
				100L);
		Long maxDiscountAmount = voucher.getMaxDiscountAmount();
		long cappedDiscount = (maxDiscountAmount != null)
				? Math.min(rawDiscount, maxDiscountAmount)
				: rawDiscount;
		long discount = Math.min(cappedDiscount, current.payableTotal());

		if (discount <= 0L) {
			return current;
		}

		return current.withDiscount(new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE,
				voucher.getCode(),
				buildVoucherLabel(voucher),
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
