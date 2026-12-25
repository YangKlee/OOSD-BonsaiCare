package com.oosd.bonsaicare.service;

import java.time.LocalDateTime;
import java.util.Objects;

import org.salespointframework.time.BusinessTime;
import org.springframework.stereotype.Component;

import com.oosd.bonsaicare.exception.InvalidVoucherException;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.service.pricing.PriceBreakdown;
import com.oosd.bonsaicare.service.pricing.PriceCalculator;
import com.oosd.bonsaicare.service.pricing.PricingContext;
import com.oosd.bonsaicare.service.pricing.PricingPipelineFactory;

@Component
class CartPricingEvaluator {

	private final VoucherService voucherService;
	private final PricingPipelineFactory pricingPipelineFactory;
	private final BusinessTime businessTime;

	CartPricingEvaluator(
			VoucherService voucherService,
			PricingPipelineFactory pricingPipelineFactory,
			BusinessTime businessTime) {
		this.voucherService = Objects.requireNonNull(voucherService, "VoucherService không được để trống.");
		this.pricingPipelineFactory = Objects.requireNonNull(
				pricingPipelineFactory,
				"PricingPipelineFactory không được để trống.");
		this.businessTime = Objects.requireNonNull(businessTime, "BusinessTime không được để trống.");
	}

	Voucher validateVoucherForApply(String rawCode, long subtotal) {
		return voucherService.validateAndGet(rawCode, subtotal, businessTime.getTime());
	}

	PricingEvaluation evaluate(long subtotal, String appliedVoucherCode) {
		if (subtotal <= 0L) {
			return new PricingEvaluation(PriceBreakdown.ofBase(0L), null, false, null);
		}

		String normalizedCode = normalizeOptionalText(appliedVoucherCode);
		LocalDateTime now = businessTime.getTime();
		Voucher validVoucher = null;
		String voucherError = null;

		if (normalizedCode != null) {
			try {
				validVoucher = voucherService.validateAndGet(normalizedCode, subtotal, now);
				normalizedCode = validVoucher.getCode();
			} catch (InvalidVoucherException ex) {
				voucherError = ex.getMessage();
			}
		}

		PriceCalculator calculator = pricingPipelineFactory.buildCalculator(validVoucher);
		PriceBreakdown breakdown = calculator.calculate(new PricingContext(subtotal, now));
		return new PricingEvaluation(breakdown, normalizedCode, validVoucher != null, voucherError);
	}

	private static String normalizeOptionalText(String value) {
		return (value == null || value.isBlank()) ? null : value.trim();
	}

	record PricingEvaluation(
			PriceBreakdown priceBreakdown,
			String normalizedVoucherCode,
			boolean voucherValid,
			String voucherError) {
	}

}
