package com.oosd.bonsaicare.service.pricing;

import java.util.Objects;

import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.Voucher;

/**
 * Concrete Decorator áp dụng voucher giảm số tiền cố định ({@link DiscountType#FIXED_AMOUNT}).
 *
 * <p>Tuân thủ {@code EX05-BR02}, {@code EX05-BR05} và {@code EX05-BR08} bằng số nguyên {@code long} VND:
 * kẹp mức giảm tối đa bằng {@code current.payableTotal()} để không phát sinh tổng tiền âm, và
 * bỏ qua (trả nguyên {@code current}) nếu mức thực giảm {@code <= 0 VND} nhằm không sinh
 * {@link AppliedDiscount} bằng {@code 0 VND}.
 */
public class FixedAmountVoucherDecorator extends PricingDecorator {

	private final Voucher voucher;

	public FixedAmountVoucherDecorator(PriceCalculator wrappedCalculator, Voucher voucher) {
		super(wrappedCalculator);
		Objects.requireNonNull(voucher, "Voucher không được để trống.");
		if (voucher.getDiscountType() != DiscountType.FIXED_AMOUNT) {
			throw new IllegalArgumentException(
					"FixedAmountVoucherDecorator chỉ chấp nhận voucher loại FIXED_AMOUNT.");
		}
		this.voucher = voucher;
	}

	@Override
	protected PriceBreakdown applyDiscount(PriceBreakdown current, PricingContext context) {
		Objects.requireNonNull(current, "Kết quả tính giá hiện tại không được để trống.");
		Objects.requireNonNull(context, "Ngữ cảnh tính giá không được để trống.");

		long discount = Math.min(voucher.getDiscountValue(), current.payableTotal());
		if (discount <= 0L) {
			return current;
		}

		return current.withDiscount(new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_FIXED,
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
