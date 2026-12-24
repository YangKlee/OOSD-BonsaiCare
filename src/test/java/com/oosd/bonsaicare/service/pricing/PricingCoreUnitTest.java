package com.oosd.bonsaicare.service.pricing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class PricingCoreUnitTest {

	private static final LocalDateTime EVALUATED_AT = LocalDateTime.of(2026, 12, 23, 21, 0, 0);

	@Test
	void pricingContextAcceptsZeroAndLargePositiveSubtotal() {
		PricingContext zero = new PricingContext(0L, EVALUATED_AT);
		assertThat(zero.subtotalAmount()).isEqualTo(0L);
		assertThat(zero.evaluatedAt()).isEqualTo(EVALUATED_AT);

		PricingContext normal = new PricingContext(500_000L, EVALUATED_AT);
		assertThat(normal.subtotalAmount()).isEqualTo(500_000L);

		PricingContext large = new PricingContext(10_000_000_000L, EVALUATED_AT);
		assertThat(large.subtotalAmount()).isEqualTo(10_000_000_000L);
	}

	@Test
	void pricingContextRejectsNegativeSubtotalAndNullEvaluatedAt() {
		assertThatThrownBy(() -> new PricingContext(-1L, EVALUATED_AT))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new PricingContext(-100_000L, EVALUATED_AT))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new PricingContext(100_000L, null))
				.isInstanceOf(NullPointerException.class);
	}

	@Test
	void appliedDiscountExposesStandardConstantsAndNormalizesFields() {
		assertThat(AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE).isEqualTo("VOUCHER_PERCENTAGE");
		assertThat(AppliedDiscount.SOURCE_VOUCHER_FIXED).isEqualTo("VOUCHER_FIXED");
		assertThat(AppliedDiscount.SOURCE_ORDER_THRESHOLD).isEqualTo("ORDER_THRESHOLD");

		AppliedDiscount percentage = new AppliedDiscount(
				"  VOUCHER_PERCENTAGE  ",
				"  BONSAI10  ",
				"  Giảm 10% đơn hàng  ",
				50_000L);
		assertThat(percentage.sourceType()).isEqualTo(AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE);
		assertThat(percentage.code()).isEqualTo("BONSAI10");
		assertThat(percentage.label()).isEqualTo("Giảm 10% đơn hàng");
		assertThat(percentage.amount()).isEqualTo(50_000L);

		AppliedDiscount fixed = new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_FIXED,
				"GIAM30K",
				"Giảm cố định 30.000đ",
				30_000L);
		assertThat(fixed.sourceType()).isEqualTo(AppliedDiscount.SOURCE_VOUCHER_FIXED);
		assertThat(fixed.code()).isEqualTo("GIAM30K");

		AppliedDiscount thresholdNullCode = new AppliedDiscount(
				AppliedDiscount.SOURCE_ORDER_THRESHOLD,
				null,
				"Ưu đãi đơn từ 500.000đ",
				20_000L);
		assertThat(thresholdNullCode.code()).isNull();

		AppliedDiscount thresholdEmptyCode = new AppliedDiscount(
				AppliedDiscount.SOURCE_ORDER_THRESHOLD,
				"",
				"Ưu đãi đơn từ 500.000đ",
				20_000L);
		assertThat(thresholdEmptyCode.code()).isNull();

		AppliedDiscount thresholdBlankCode = new AppliedDiscount(
				AppliedDiscount.SOURCE_ORDER_THRESHOLD,
				"   ",
				"Ưu đãi đơn từ 500.000đ",
				20_000L);
		assertThat(thresholdBlankCode.code()).isNull();
	}

	@Test
	void appliedDiscountRejectsNonPositiveAmountAndBlankSourceOrLabel() {
		assertThatThrownBy(() -> new AppliedDiscount(AppliedDiscount.SOURCE_VOUCHER_FIXED, "C1", "Giảm", 0L))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new AppliedDiscount(AppliedDiscount.SOURCE_VOUCHER_FIXED, "C1", "Giảm", -5_000L))
				.isInstanceOf(IllegalArgumentException.class);

		assertThatThrownBy(() -> new AppliedDiscount(null, "C1", "Giảm", 10_000L))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new AppliedDiscount("", "C1", "Giảm", 10_000L))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new AppliedDiscount("   ", "C1", "Giảm", 10_000L))
				.isInstanceOf(IllegalArgumentException.class);

		assertThatThrownBy(() -> new AppliedDiscount(AppliedDiscount.SOURCE_VOUCHER_FIXED, "C1", null, 10_000L))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new AppliedDiscount(AppliedDiscount.SOURCE_VOUCHER_FIXED, "C1", "", 10_000L))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new AppliedDiscount(AppliedDiscount.SOURCE_VOUCHER_FIXED, "C1", "   ", 10_000L))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void priceBreakdownOfBaseAndConstructorEnforceNonNegativeAndNullSafeList() {
		PriceBreakdown zeroBase = PriceBreakdown.ofBase(0L);
		assertThat(zeroBase.subtotalAmount()).isEqualTo(0L);
		assertThat(zeroBase.totalDiscountAmount()).isEqualTo(0L);
		assertThat(zeroBase.payableTotal()).isEqualTo(0L);
		assertThat(zeroBase.discounts()).isEmpty();

		PriceBreakdown normalBase = PriceBreakdown.ofBase(500_000L);
		assertThat(normalBase.subtotalAmount()).isEqualTo(500_000L);
		assertThat(normalBase.totalDiscountAmount()).isEqualTo(0L);
		assertThat(normalBase.payableTotal()).isEqualTo(500_000L);
		assertThat(normalBase.discounts()).isEmpty();

		assertThatThrownBy(() -> PriceBreakdown.ofBase(-1L))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new PriceBreakdown(-1L, 0L, 0L, List.of()))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new PriceBreakdown(100_000L, -1L, 100_000L, List.of()))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new PriceBreakdown(100_000L, 0L, -1L, List.of()))
				.isInstanceOf(IllegalArgumentException.class);

		PriceBreakdown nullList = new PriceBreakdown(100_000L, 0L, 100_000L, null);
		assertThat(nullList.discounts()).isEmpty();
		assertThatThrownBy(() -> nullList.discounts().add(new AppliedDiscount(
				AppliedDiscount.SOURCE_ORDER_THRESHOLD, null, "Giảm", 10_000L)))
				.isInstanceOf(UnsupportedOperationException.class);

		List<AppliedDiscount> listWithNull = new ArrayList<>();
		listWithNull.add(null);
		assertThatThrownBy(() -> new PriceBreakdown(100_000L, 0L, 100_000L, listWithNull))
				.isInstanceOf(NullPointerException.class);
	}

	@Test
	void priceBreakdownRejectsIncorrectPayableTotalEvenWhenDiscountLinesMatch() {
		AppliedDiscount voucher = new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE, "BONSAI10", "Giảm 10%", 50_000L);

		assertThatThrownBy(() -> new PriceBreakdown(500_000L, 50_000L, 500_000L, List.of(voucher)))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void priceBreakdownRejectsMissingOrMismatchedDiscountLines() {
		AppliedDiscount voucher = new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_FIXED, "GIAM30K", "Giảm 30.000 VND", 30_000L);

		assertThatThrownBy(() -> new PriceBreakdown(500_000L, 50_000L, 450_000L, List.of()))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new PriceBreakdown(500_000L, 50_000L, 450_000L, List.of(voucher)))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void priceBreakdownWithDiscountIgnoresNullAndAccumulatesImmutablyInOrder() {
		PriceBreakdown base = PriceBreakdown.ofBase(500_000L);
		assertThat(base.withDiscount(null)).isSameAs(base);

		AppliedDiscount voucher = new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE,
				"BONSAI10",
				"Giảm 10%",
				50_000L);
		AppliedDiscount threshold = new AppliedDiscount(
				AppliedDiscount.SOURCE_ORDER_THRESHOLD,
				null,
				"Ưu đãi ngưỡng 500.000đ",
				20_000L);

		PriceBreakdown afterVoucher = base.withDiscount(voucher);
		PriceBreakdown afterThreshold = afterVoucher.withDiscount(threshold);

		assertThat(base.totalDiscountAmount()).isEqualTo(0L);
		assertThat(base.payableTotal()).isEqualTo(500_000L);
		assertThat(base.discounts()).isEmpty();

		assertThat(afterVoucher.totalDiscountAmount()).isEqualTo(50_000L);
		assertThat(afterVoucher.payableTotal()).isEqualTo(450_000L);
		assertThat(afterVoucher.discounts()).containsExactly(voucher);

		assertThat(afterThreshold.totalDiscountAmount()).isEqualTo(70_000L);
		assertThat(afterThreshold.payableTotal()).isEqualTo(430_000L);
		assertThat(afterThreshold.discounts()).containsExactly(voucher, threshold);
		assertThat(afterThreshold.withDiscount(null)).isSameAs(afterThreshold);
	}

	@Test
	void priceBreakdownClampsPayableTotalToZeroWhenDiscountsExceedSubtotal() {
		AppliedDiscount largeSingle = new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_FIXED,
				"MEGA100K",
				"Giảm 100.000đ",
				100_000L);
		PriceBreakdown singleClamped = PriceBreakdown.ofBase(60_000L).withDiscount(largeSingle);
		assertThat(singleClamped.subtotalAmount()).isEqualTo(60_000L);
		assertThat(singleClamped.totalDiscountAmount()).isEqualTo(100_000L);
		assertThat(singleClamped.payableTotal()).isEqualTo(0L);
		assertThat(singleClamped.discounts()).containsExactly(largeSingle);

		AppliedDiscount first = new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_FIXED,
				"G40K",
				"Giảm 40.000đ",
				40_000L);
		AppliedDiscount second = new AppliedDiscount(
				AppliedDiscount.SOURCE_ORDER_THRESHOLD,
				null,
				"Ưu đãi ngưỡng",
				50_000L);
		PriceBreakdown stackedClamped = PriceBreakdown.ofBase(60_000L)
				.withDiscount(first)
				.withDiscount(second);
		assertThat(stackedClamped.subtotalAmount()).isEqualTo(60_000L);
		assertThat(stackedClamped.totalDiscountAmount()).isEqualTo(90_000L);
		assertThat(stackedClamped.payableTotal()).isEqualTo(0L);
		assertThat(stackedClamped.discounts()).containsExactly(first, second);
	}

	@Test
	void priceBreakdownRejectsOverflowWhenConstructingOrAppendingDiscounts() {
		AppliedDiscount existing = new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_FIXED,
				"MAX",
				"Giảm tối đa",
				Long.MAX_VALUE);
		PriceBreakdown maxed = new PriceBreakdown(100_000L, Long.MAX_VALUE, 0L, List.of(existing));
		AppliedDiscount oneMore = new AppliedDiscount(
				AppliedDiscount.SOURCE_ORDER_THRESHOLD,
				null,
				"Ưu đãi thêm",
				1L);

		assertThatThrownBy(() -> new PriceBreakdown(100_000L, Long.MAX_VALUE, 0L, List.of(existing, oneMore)))
				.isInstanceOf(ArithmeticException.class);
		assertThatThrownBy(() -> maxed.withDiscount(oneMore))
				.isInstanceOf(ArithmeticException.class);
	}

	@Test
	void priceBreakdownDefensivelyCopiesAndFreezesDiscountList() {
		AppliedDiscount first = new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_FIXED,
				"G10K",
				"Giảm 10.000đ",
				10_000L);
		AppliedDiscount extra = new AppliedDiscount(
				AppliedDiscount.SOURCE_ORDER_THRESHOLD,
				null,
				"Ưu đãi thêm",
				5_000L);

		List<AppliedDiscount> mutableInput = new ArrayList<>();
		mutableInput.add(first);

		PriceBreakdown breakdown = new PriceBreakdown(100_000L, 10_000L, 90_000L, mutableInput);
		mutableInput.add(extra);

		assertThat(breakdown.discounts()).containsExactly(first);
		assertThatThrownBy(() -> breakdown.discounts().add(extra))
				.isInstanceOf(UnsupportedOperationException.class);
		assertThatThrownBy(() -> breakdown.discounts().clear())
				.isInstanceOf(UnsupportedOperationException.class);
	}

	@Test
	void baseOrderPriceCalculatorReturnsBaseBreakdownAndRejectsNullContext() {
		PriceCalculator calculator = new BaseOrderPriceCalculator();

		PriceBreakdown zero = calculator.calculate(new PricingContext(0L, EVALUATED_AT));
		assertThat(zero.subtotalAmount()).isEqualTo(0L);
		assertThat(zero.totalDiscountAmount()).isEqualTo(0L);
		assertThat(zero.payableTotal()).isEqualTo(0L);
		assertThat(zero.discounts()).isEmpty();

		PriceBreakdown normal = calculator.calculate(new PricingContext(500_000L, EVALUATED_AT));
		assertThat(normal.subtotalAmount()).isEqualTo(500_000L);
		assertThat(normal.totalDiscountAmount()).isEqualTo(0L);
		assertThat(normal.payableTotal()).isEqualTo(500_000L);
		assertThat(normal.discounts()).isEmpty();

		assertThatThrownBy(() -> calculator.calculate(null))
				.isInstanceOf(NullPointerException.class);
	}

}
