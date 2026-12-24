package com.oosd.bonsaicare.service.pricing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;

/**
 * Bộ kiểm thử đơn vị thuần (JUnit 5 + Mockito) cho chuỗi Decorator và Simple Factory tính giá
 * khuyến mãi của gói {@code com.oosd.bonsaicare.service.pricing} ({@code TASK-48}).
 *
 * <p>Kiểm chứng chính xác đến từng đồng VND nguyên {@code long} cho các kịch bản
 * {@code TC-VCH-01..05} ({@code T02 §4.4}), quy tắc xét ngưỡng trên tạm tính gốc
 * ({@code EX05-BR01}, {@code EX05-BR05}, {@code EX05-BR08}, {@code D8}), cơ chế đọc động
 * {@link OrderThresholdPolicy} không lưu đệm ({@code AC-5}, {@code SDD §4.2}), và hợp đồng
 * tiền điều kiện Design by Contract.
 */
@ExtendWith(MockitoExtension.class)
class PricingPipelineTest {

	private static final LocalDateTime EVALUATED_AT = LocalDateTime.of(2026, 12, 23, 21, 0, 0);
	private static final LocalDateTime VALID_FROM = LocalDateTime.of(2026, 12, 1, 0, 0, 0);
	private static final LocalDateTime VALID_TO = LocalDateTime.of(2026, 12, 31, 23, 59, 59);

	@Mock
	private OrderThresholdPolicyRepository thresholdPolicyRepository;

	private PricingPipelineFactory pricingPipelineFactory;

	@BeforeEach
	void setUp() {
		pricingPipelineFactory = new PricingPipelineFactory(thresholdPolicyRepository);
	}

	@Test
	void tcVch01_percentageVoucherBelowCapAndBelowThreshold() {
		stubThresholdPolicy(defaultThresholdPolicy());

		PriceCalculator calculator = pricingPipelineFactory.buildCalculator(bonsai10Voucher());
		PriceBreakdown breakdown = calculator.calculate(contextOf(220_000L));

		assertThat(breakdown.subtotalAmount()).isEqualTo(220_000L);
		assertThat(breakdown.totalDiscountAmount()).isEqualTo(22_000L);
		assertThat(breakdown.payableTotal()).isEqualTo(198_000L);
		assertThat(breakdown.discounts()).hasSize(1);

		AppliedDiscount voucherDiscount = breakdown.discounts().getFirst();
		assertThat(voucherDiscount.sourceType()).isEqualTo(AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE);
		assertThat(voucherDiscount.code()).isEqualTo("BONSAI10");
		assertThat(voucherDiscount.label()).isNotBlank().contains("BONSAI10");
		assertThat(voucherDiscount.amount()).isEqualTo(22_000L);
	}

	@Test
	void tcVch02_percentageVoucherFloorsOddVndDownToExactDong() {
		stubThresholdPolicy(defaultThresholdPolicy());

		PriceCalculator calculator = pricingPipelineFactory.buildCalculator(bonsai10Voucher());
		PriceBreakdown breakdown = calculator.calculate(contextOf(205_555L));

		assertThat(breakdown.subtotalAmount()).isEqualTo(205_555L);
		assertThat(breakdown.totalDiscountAmount()).isEqualTo(20_555L);
		assertThat(breakdown.payableTotal()).isEqualTo(185_000L);
		assertThat(breakdown.discounts()).hasSize(1);

		AppliedDiscount voucherDiscount = breakdown.discounts().getFirst();
		assertThat(voucherDiscount.sourceType()).isEqualTo(AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE);
		assertThat(voucherDiscount.code()).isEqualTo("BONSAI10");
		assertThat(voucherDiscount.label()).isNotBlank().contains("BONSAI10");
		assertThat(voucherDiscount.amount()).isEqualTo(20_555L);
	}

	@Test
	void tcVch02_percentageVoucherCapsAtMaxDiscountAmountWhenThresholdDisabled() {
		stubThresholdPolicy(disabledThresholdPolicy());

		PriceCalculator calculator = pricingPipelineFactory.buildCalculator(bonsai10Voucher());
		PriceBreakdown breakdown = calculator.calculate(contextOf(700_000L));

		assertThat(breakdown.subtotalAmount()).isEqualTo(700_000L);
		assertThat(breakdown.totalDiscountAmount()).isEqualTo(50_000L);
		assertThat(breakdown.payableTotal()).isEqualTo(650_000L);
		assertThat(breakdown.discounts()).hasSize(1);

		AppliedDiscount voucherDiscount = breakdown.discounts().getFirst();
		assertThat(voucherDiscount.sourceType()).isEqualTo(AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE);
		assertThat(voucherDiscount.code()).isEqualTo("BONSAI10");
		assertThat(voucherDiscount.label()).isNotBlank().contains("BONSAI10");
		assertThat(voucherDiscount.amount()).isEqualTo(50_000L);
	}

	@Test
	void percentageCalculatorKeepsRateCapAndLabelAfterVoucherChangesToFixedAmount() {
		stubThresholdPolicy(null);
		Voucher voucher = bonsai10Voucher();
		PriceCalculator original = pricingPipelineFactory.buildCalculator(voucher);

		voucher.updateDetails("Giảm 30.000 VND", DiscountType.FIXED_AMOUNT, 30_000L, null,
				0L, VALID_FROM, VALID_TO);
		PriceCalculator updated = pricingPipelineFactory.buildCalculator(voucher);

		assertThat(original.calculate(contextOf(500_000L)).discounts()).containsExactly(new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE, "BONSAI10",
				"Voucher BONSAI10 - Giảm 10% tối đa 50.000 VND", 50_000L));
		assertThat(original.calculate(contextOf(220_000L)).totalDiscountAmount()).isEqualTo(22_000L);
		assertThat(original.calculate(contextOf(700_000L)).totalDiscountAmount()).isEqualTo(50_000L);
		assertThat(updated.calculate(contextOf(500_000L)).discounts()).containsExactly(new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_FIXED, "BONSAI10", "Voucher BONSAI10 - Giảm 30.000 VND", 30_000L));
	}

	@Test
	void fixedCalculatorKeepsAmountAndLabelAfterVoucherChangesToPercentage() {
		stubThresholdPolicy(null);
		Voucher voucher = giam30kVoucher();
		PriceCalculator original = pricingPipelineFactory.buildCalculator(voucher);

		voucher.updateDetails("Giảm 10%", DiscountType.PERCENTAGE, 10L, null, 0L, VALID_FROM, VALID_TO);
		PriceCalculator updated = pricingPipelineFactory.buildCalculator(voucher);

		assertThat(original.calculate(contextOf(500_000L)).discounts()).containsExactly(new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_FIXED, "GIAM30K", "Voucher GIAM30K - Giảm cố định 30.000 VND", 30_000L));
		assertThat(updated.calculate(contextOf(500_000L)).discounts()).containsExactly(new AppliedDiscount(
				AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE, "GIAM30K", "Voucher GIAM30K - Giảm 10%", 50_000L));
	}

	@Test
	void percentageVoucherWithoutMaxCapAppliesFullFlooredPercentage() {
		stubThresholdPolicy(null);

		PriceCalculator calculator = pricingPipelineFactory.buildCalculator(
				uncappedPercentVoucher("NOCAP10", 10L));
		PriceBreakdown breakdown = calculator.calculate(contextOf(700_000L));

		assertThat(breakdown.subtotalAmount()).isEqualTo(700_000L);
		assertThat(breakdown.totalDiscountAmount()).isEqualTo(70_000L);
		assertThat(breakdown.payableTotal()).isEqualTo(630_000L);
		assertThat(breakdown.discounts()).hasSize(1);

		AppliedDiscount voucherDiscount = breakdown.discounts().getFirst();
		assertThat(voucherDiscount.sourceType()).isEqualTo(AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE);
		assertThat(voucherDiscount.code()).isEqualTo("NOCAP10");
		assertThat(voucherDiscount.label()).isNotBlank().contains("NOCAP10");
		assertThat(voucherDiscount.amount()).isEqualTo(70_000L);
	}

	@Test
	void percentageVoucherAppliesCapEvenWhenSubtotalTimesRateExceedsLongRange() {
		PriceCalculator calculator = new PercentageVoucherDecorator(new BaseOrderPriceCalculator(), bonsai10Voucher());

		PriceBreakdown breakdown = calculator.calculate(contextOf(1_000_000_000_000_000_000L));

		assertThat(breakdown.totalDiscountAmount()).isEqualTo(50_000L);
		assertThat(breakdown.payableTotal()).isEqualTo(999_999_999_999_950_000L);
	}

	@Test
	void uncappedPercentageFloorsAtMaximumSubtotalAndRate() {
		PriceCalculator calculator = new PercentageVoucherDecorator(
				new BaseOrderPriceCalculator(), uncappedPercentVoucher("MAX99", 99L));

		PriceBreakdown breakdown = calculator.calculate(contextOf(Long.MAX_VALUE));

		assertThat(breakdown.totalDiscountAmount()).isEqualTo(9_131_138_316_486_228_048L);
		assertThat(breakdown.payableTotal()).isEqualTo(92_233_720_368_547_759L);
	}

	@Test
	void percentageVoucherSkipsZeroVndDiscountWhenFloorRoundsToZero() {
		stubThresholdPolicy(null);

		PriceCalculator calculator = pricingPipelineFactory.buildCalculator(
				uncappedPercentVoucher("SMALL10", 10L));
		PriceBreakdown breakdown = calculator.calculate(contextOf(9L));

		assertThat(breakdown.subtotalAmount()).isEqualTo(9L);
		assertThat(breakdown.totalDiscountAmount()).isEqualTo(0L);
		assertThat(breakdown.payableTotal()).isEqualTo(9L);
		assertThat(breakdown.discounts()).isEmpty();
	}

	@Test
	void tcVch03_fixedAmountVoucherDeductsExactAmount() {
		stubThresholdPolicy(defaultThresholdPolicy());

		PriceCalculator calculator = pricingPipelineFactory.buildCalculator(giam30kVoucher());
		PriceBreakdown breakdown = calculator.calculate(contextOf(180_000L));

		assertThat(breakdown.subtotalAmount()).isEqualTo(180_000L);
		assertThat(breakdown.totalDiscountAmount()).isEqualTo(30_000L);
		assertThat(breakdown.payableTotal()).isEqualTo(150_000L);
		assertThat(breakdown.discounts()).hasSize(1);

		AppliedDiscount voucherDiscount = breakdown.discounts().getFirst();
		assertThat(voucherDiscount.sourceType()).isEqualTo(AppliedDiscount.SOURCE_VOUCHER_FIXED);
		assertThat(voucherDiscount.code()).isEqualTo("GIAM30K");
		assertThat(voucherDiscount.label()).isNotBlank().contains("GIAM30K");
		assertThat(voucherDiscount.amount()).isEqualTo(30_000L);
	}

	@Test
	void tcVch04_stacksPercentageVoucherWithCapAndOrderThresholdInOrder() {
		stubThresholdPolicy(defaultThresholdPolicy());

		PriceCalculator calculator = pricingPipelineFactory.buildCalculator(bonsai10Voucher());
		PriceBreakdown breakdown = calculator.calculate(contextOf(600_000L));

		assertThat(breakdown.subtotalAmount()).isEqualTo(600_000L);
		assertThat(breakdown.totalDiscountAmount()).isEqualTo(70_000L);
		assertThat(breakdown.payableTotal()).isEqualTo(530_000L);
		assertThat(breakdown.discounts()).hasSize(2);

		AppliedDiscount first = breakdown.discounts().get(0);
		assertThat(first.sourceType()).isEqualTo(AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE);
		assertThat(first.code()).isEqualTo("BONSAI10");
		assertThat(first.label()).isNotBlank().contains("BONSAI10");
		assertThat(first.amount()).isEqualTo(50_000L);

		AppliedDiscount second = breakdown.discounts().get(1);
		assertThat(second.sourceType()).isEqualTo(AppliedDiscount.SOURCE_ORDER_THRESHOLD);
		assertThat(second.code()).isNull();
		assertThat(second.label()).isEqualTo("Ưu đãi đơn từ 500.000 VND");
		assertThat(second.amount()).isEqualTo(20_000L);
	}

	@Test
	void tcVch05_clampsPayableToZeroAndSkipsZeroVndThresholdDiscountEvenWhenEligible() {
		// Giỏ 60.000 VND thỏa ngưỡng 50.000 VND nhưng đã về 0 VND sau voucher TANG100K (T02 §4.4 Ví dụ 4)
		stubThresholdPolicy(lowThresholdPolicy50k());

		PriceCalculator calculator = pricingPipelineFactory.buildCalculator(tang100kVoucher());
		PriceBreakdown breakdown = calculator.calculate(contextOf(60_000L));

		assertThat(breakdown.subtotalAmount()).isEqualTo(60_000L);
		assertThat(breakdown.totalDiscountAmount()).isEqualTo(60_000L);
		assertThat(breakdown.payableTotal()).isEqualTo(0L);
		assertThat(breakdown.discounts()).hasSize(1);
		assertThat(breakdown.discounts().stream().allMatch(discount -> discount.amount() > 0L)).isTrue();

		AppliedDiscount voucherDiscount = breakdown.discounts().getFirst();
		assertThat(voucherDiscount.sourceType()).isEqualTo(AppliedDiscount.SOURCE_VOUCHER_FIXED);
		assertThat(voucherDiscount.code()).isEqualTo("TANG100K");
		assertThat(voucherDiscount.label()).isNotBlank().contains("TANG100K");
		assertThat(voucherDiscount.amount()).isEqualTo(60_000L);
	}

	@Test
	void thresholdBoundaryEvaluatesAgainstOriginalSubtotalEvenAfterVoucherDropsPayableBelowThreshold() {
		// Tạm tính gốc 500.000 VND đạt ngưỡng; sau BONSAI10 còn 450.000 VND vẫn được giảm thêm 20.000 VND
		stubThresholdPolicy(defaultThresholdPolicy());

		PriceCalculator calculator = pricingPipelineFactory.buildCalculator(bonsai10Voucher());
		PriceBreakdown breakdown = calculator.calculate(contextOf(500_000L));

		assertThat(breakdown.subtotalAmount()).isEqualTo(500_000L);
		assertThat(breakdown.totalDiscountAmount()).isEqualTo(70_000L);
		assertThat(breakdown.payableTotal()).isEqualTo(430_000L);
		assertThat(breakdown.discounts()).hasSize(2);

		AppliedDiscount first = breakdown.discounts().get(0);
		assertThat(first.sourceType()).isEqualTo(AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE);
		assertThat(first.code()).isEqualTo("BONSAI10");
		assertThat(first.label()).isNotBlank().contains("BONSAI10");
		assertThat(first.amount()).isEqualTo(50_000L);

		AppliedDiscount second = breakdown.discounts().get(1);
		assertThat(second.sourceType()).isEqualTo(AppliedDiscount.SOURCE_ORDER_THRESHOLD);
		assertThat(second.code()).isNull();
		assertThat(second.label()).isEqualTo("Ưu đãi đơn từ 500.000 VND");
		assertThat(second.amount()).isEqualTo(20_000L);
	}

	@Test
	void thresholdDiscountPartiallyClampsToRemainingPayableAfterVoucher() {
		stubThresholdPolicy(defaultThresholdPolicy());

		PriceCalculator calculator = pricingPipelineFactory.buildCalculator(
				fixedVoucher("GIAM490K", 490_000L));
		PriceBreakdown breakdown = calculator.calculate(contextOf(500_000L));

		assertThat(breakdown.subtotalAmount()).isEqualTo(500_000L);
		assertThat(breakdown.totalDiscountAmount()).isEqualTo(500_000L);
		assertThat(breakdown.payableTotal()).isEqualTo(0L);
		assertThat(breakdown.discounts()).hasSize(2);

		AppliedDiscount first = breakdown.discounts().get(0);
		assertThat(first.sourceType()).isEqualTo(AppliedDiscount.SOURCE_VOUCHER_FIXED);
		assertThat(first.code()).isEqualTo("GIAM490K");
		assertThat(first.label()).isNotBlank().contains("GIAM490K");
		assertThat(first.amount()).isEqualTo(490_000L);

		AppliedDiscount second = breakdown.discounts().get(1);
		assertThat(second.sourceType()).isEqualTo(AppliedDiscount.SOURCE_ORDER_THRESHOLD);
		assertThat(second.code()).isNull();
		assertThat(second.label()).isEqualTo("Ưu đãi đơn từ 500.000 VND");
		assertThat(second.amount()).isEqualTo(10_000L);
	}

	@Test
	void thresholdBelowMinOrderAmountDoesNotApply() {
		stubThresholdPolicy(defaultThresholdPolicy());

		PriceCalculator calculator = pricingPipelineFactory.buildCalculator(null);
		PriceBreakdown breakdown = calculator.calculate(contextOf(499_999L));

		assertThat(breakdown.subtotalAmount()).isEqualTo(499_999L);
		assertThat(breakdown.totalDiscountAmount()).isEqualTo(0L);
		assertThat(breakdown.payableTotal()).isEqualTo(499_999L);
		assertThat(breakdown.discounts()).isEmpty();
	}

	@Test
	void directThresholdDecoratorIgnoresDisabledPolicyWithPositiveDiscount() {
		PriceCalculator calculator = new OrderThresholdDiscountDecorator(
				new BaseOrderPriceCalculator(), disabledThresholdPolicy());

		PriceBreakdown breakdown = calculator.calculate(contextOf(500_000L));

		assertThat(breakdown.payableTotal()).isEqualTo(500_000L);
		assertThat(breakdown.discounts()).isEmpty();
	}

	@Test
	void factoryReadsOrderThresholdPolicyDynamicallyWithoutCachingAcrossCalls() {
		OrderThresholdPolicy updatedPolicy = new OrderThresholdPolicy(
				true,
				500_000L,
				35_000L,
				"Ưu đãi đơn từ 500.000 VND (35k)",
				EVALUATED_AT.plusMinutes(5));
		when(thresholdPolicyRepository.findTopByOrderByIdAsc())
				.thenReturn(Optional.of(defaultThresholdPolicy()))
				.thenReturn(Optional.of(updatedPolicy))
				.thenReturn(Optional.of(disabledThresholdPolicy()))
				.thenReturn(Optional.empty());

		PriceBreakdown initialBreakdown = pricingPipelineFactory.buildCalculator(null)
				.calculate(contextOf(600_000L));
		assertThat(initialBreakdown.subtotalAmount()).isEqualTo(600_000L);
		assertThat(initialBreakdown.totalDiscountAmount()).isEqualTo(20_000L);
		assertThat(initialBreakdown.payableTotal()).isEqualTo(580_000L);
		assertThat(initialBreakdown.discounts()).hasSize(1);
		assertThat(initialBreakdown.discounts().getFirst())
				.satisfies(discount -> {
					assertThat(discount.sourceType()).isEqualTo(AppliedDiscount.SOURCE_ORDER_THRESHOLD);
					assertThat(discount.code()).isNull();
					assertThat(discount.label()).isEqualTo("Ưu đãi đơn từ 500.000 VND");
					assertThat(discount.amount()).isEqualTo(20_000L);
				});

		PriceBreakdown updatedBreakdown = pricingPipelineFactory.buildCalculator(null)
				.calculate(contextOf(600_000L));
		assertThat(updatedBreakdown.subtotalAmount()).isEqualTo(600_000L);
		assertThat(updatedBreakdown.totalDiscountAmount()).isEqualTo(35_000L);
		assertThat(updatedBreakdown.payableTotal()).isEqualTo(565_000L);
		assertThat(updatedBreakdown.discounts()).hasSize(1);
		assertThat(updatedBreakdown.discounts().getFirst())
				.satisfies(discount -> {
					assertThat(discount.sourceType()).isEqualTo(AppliedDiscount.SOURCE_ORDER_THRESHOLD);
					assertThat(discount.code()).isNull();
					assertThat(discount.label()).isEqualTo("Ưu đãi đơn từ 500.000 VND (35k)");
					assertThat(discount.amount()).isEqualTo(35_000L);
				});

		PriceBreakdown disabledBreakdown = pricingPipelineFactory.buildCalculator(null)
				.calculate(contextOf(600_000L));
		assertThat(disabledBreakdown.subtotalAmount()).isEqualTo(600_000L);
		assertThat(disabledBreakdown.totalDiscountAmount()).isEqualTo(0L);
		assertThat(disabledBreakdown.payableTotal()).isEqualTo(600_000L);
		assertThat(disabledBreakdown.discounts()).isEmpty();

		PriceBreakdown missingBreakdown = pricingPipelineFactory.buildCalculator(null)
				.calculate(contextOf(600_000L));
		assertThat(missingBreakdown.subtotalAmount()).isEqualTo(600_000L);
		assertThat(missingBreakdown.totalDiscountAmount()).isEqualTo(0L);
		assertThat(missingBreakdown.payableTotal()).isEqualTo(600_000L);
		assertThat(missingBreakdown.discounts()).isEmpty();

		verify(thresholdPolicyRepository, times(4)).findTopByOrderByIdAsc();
	}

	@Test
	void zeroSubtotalCartWithVoucherAndZeroThresholdProducesNoZeroVndDiscounts() {
		stubThresholdPolicy(new OrderThresholdPolicy(true, 0L, 20_000L, "Ưu đãi mọi đơn", EVALUATED_AT));

		PriceBreakdown withFixed = pricingPipelineFactory.buildCalculator(tang100kVoucher())
				.calculate(contextOf(0L));
		assertThat(withFixed.subtotalAmount()).isEqualTo(0L);
		assertThat(withFixed.totalDiscountAmount()).isEqualTo(0L);
		assertThat(withFixed.payableTotal()).isEqualTo(0L);
		assertThat(withFixed.discounts()).isEmpty();

		PriceBreakdown withPercentage = pricingPipelineFactory
				.buildCalculator(uncappedPercentVoucher("PCT10", 10L))
				.calculate(contextOf(0L));
		assertThat(withPercentage.subtotalAmount()).isEqualTo(0L);
		assertThat(withPercentage.totalDiscountAmount()).isEqualTo(0L);
		assertThat(withPercentage.payableTotal()).isEqualTo(0L);
		assertThat(withPercentage.discounts()).isEmpty();
	}

	@Test
	void pricingPipelineFactoryRejectsNullRepository() {
		assertThatThrownBy(() -> new PricingPipelineFactory(null))
				.isInstanceOf(NullPointerException.class);
	}

	@Test
	void percentageVoucherDecoratorEnforcesPreconditions() {
		PriceCalculator base = new BaseOrderPriceCalculator();
		Voucher percentageVoucher = bonsai10Voucher();
		Voucher fixedAmountVoucher = giam30kVoucher();

		assertThatThrownBy(() -> new PercentageVoucherDecorator(null, percentageVoucher))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new PercentageVoucherDecorator(base, null))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new PercentageVoucherDecorator(base, fixedAmountVoucher))
				.isInstanceOf(IllegalArgumentException.class);

		PriceCalculator decorator = new PercentageVoucherDecorator(base, percentageVoucher);
		assertThatThrownBy(() -> decorator.calculate(null))
				.isInstanceOf(NullPointerException.class);
	}

	@Test
	void fixedAmountVoucherDecoratorEnforcesPreconditions() {
		PriceCalculator base = new BaseOrderPriceCalculator();
		Voucher fixedAmountVoucher = giam30kVoucher();
		Voucher percentageVoucher = bonsai10Voucher();

		assertThatThrownBy(() -> new FixedAmountVoucherDecorator(null, fixedAmountVoucher))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new FixedAmountVoucherDecorator(base, null))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new FixedAmountVoucherDecorator(base, percentageVoucher))
				.isInstanceOf(IllegalArgumentException.class);

		PriceCalculator decorator = new FixedAmountVoucherDecorator(base, fixedAmountVoucher);
		assertThatThrownBy(() -> decorator.calculate(null))
				.isInstanceOf(NullPointerException.class);
	}

	@Test
	void orderThresholdDiscountDecoratorEnforcesPreconditionsAndZeroDiscount() {
		PriceCalculator base = new BaseOrderPriceCalculator();
		OrderThresholdPolicy policy = defaultThresholdPolicy();

		assertThatThrownBy(() -> new OrderThresholdDiscountDecorator(null, 500_000L, 20_000L, "Ưu đãi"))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new OrderThresholdDiscountDecorator(null, policy))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new OrderThresholdDiscountDecorator(base, null))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new OrderThresholdDiscountDecorator(base, -1L, 20_000L, "Ưu đãi"))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new OrderThresholdDiscountDecorator(base, 500_000L, -1L, "Ưu đãi"))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new OrderThresholdDiscountDecorator(base, 500_000L, 20_000L, null))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new OrderThresholdDiscountDecorator(base, 500_000L, 20_000L, ""))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new OrderThresholdDiscountDecorator(base, 500_000L, 20_000L, "   "))
				.isInstanceOf(IllegalArgumentException.class);

		PriceCalculator decorator = new OrderThresholdDiscountDecorator(base, policy);
		assertThatThrownBy(() -> decorator.calculate(null))
				.isInstanceOf(NullPointerException.class);

		PriceCalculator zeroDiscountDecorator = new OrderThresholdDiscountDecorator(
				base, 500_000L, 0L, "Không giảm");
		PriceBreakdown breakdown = zeroDiscountDecorator.calculate(contextOf(600_000L));
		assertThat(breakdown.subtotalAmount()).isEqualTo(600_000L);
		assertThat(breakdown.totalDiscountAmount()).isEqualTo(0L);
		assertThat(breakdown.payableTotal()).isEqualTo(600_000L);
		assertThat(breakdown.discounts()).isEmpty();
	}

	@Test
	void pricingDecoratorRejectsNullBreakdownFromWrappedCalculator() {
		PriceCalculator nullReturningInner = context -> null;
		PriceCalculator decorator = new OrderThresholdDiscountDecorator(
				nullReturningInner, defaultThresholdPolicy());

		assertThatThrownBy(() -> decorator.calculate(contextOf(600_000L)))
				.isInstanceOf(NullPointerException.class);
	}

	private void stubThresholdPolicy(OrderThresholdPolicy policy) {
		when(thresholdPolicyRepository.findTopByOrderByIdAsc()).thenReturn(Optional.ofNullable(policy));
	}

	private static PricingContext contextOf(long subtotal) {
		return new PricingContext(subtotal, EVALUATED_AT);
	}

	private static Voucher bonsai10Voucher() {
		return new Voucher(
				"BONSAI10",
				"Giảm 10% tối đa 50.000 VND",
				DiscountType.PERCENTAGE,
				10L,
				50_000L,
				200_000L,
				VALID_FROM,
				VALID_TO,
				true);
	}

	private static Voucher uncappedPercentVoucher(String code, long rate) {
		return new Voucher(
				code,
				"Giảm " + rate + "% không giới hạn trần",
				DiscountType.PERCENTAGE,
				rate,
				null,
				0L,
				VALID_FROM,
				VALID_TO,
				true);
	}

	private static Voucher giam30kVoucher() {
		return new Voucher(
				"GIAM30K",
				"Giảm cố định 30.000 VND",
				DiscountType.FIXED_AMOUNT,
				30_000L,
				null,
				150_000L,
				VALID_FROM,
				VALID_TO,
				true);
	}

	private static Voucher tang100kVoucher() {
		return new Voucher(
				"TANG100K",
				"Tặng 100.000 VND",
				DiscountType.FIXED_AMOUNT,
				100_000L,
				null,
				0L,
				VALID_FROM,
				VALID_TO,
				true);
	}

	private static Voucher fixedVoucher(String code, long amount) {
		return new Voucher(
				code,
				"Giảm cố định " + amount + " VND",
				DiscountType.FIXED_AMOUNT,
				amount,
				null,
				0L,
				VALID_FROM,
				VALID_TO,
				true);
	}

	private static OrderThresholdPolicy defaultThresholdPolicy() {
		return OrderThresholdPolicy.defaultPolicy(EVALUATED_AT);
	}

	private static OrderThresholdPolicy lowThresholdPolicy50k() {
		return new OrderThresholdPolicy(
				true,
				50_000L,
				20_000L,
				"Ưu đãi đơn từ 50.000 VND",
				EVALUATED_AT);
	}

	private static OrderThresholdPolicy disabledThresholdPolicy() {
		return new OrderThresholdPolicy(
				false,
				500_000L,
				20_000L,
				"Ưu đãi đơn từ 500.000 VND",
				EVALUATED_AT);
	}

}
