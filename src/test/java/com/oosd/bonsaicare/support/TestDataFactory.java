package com.oosd.bonsaicare.support;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.service.payment.PaymentRequest;

/** Dữ liệu miền mẫu dùng chung trong kiểm thử. */
public final class TestDataFactory {

	private TestDataFactory() {
	}

	public static BonsaiProduct bonsai(String code) {
		return product(code, ProductCategory.SOIL, SaleUnit.SACK, 250_000L, null);
	}

	public static BonsaiProduct fertilizer(String code) {
		return product(code, ProductCategory.FERTILIZER, SaleUnit.BAG, 80_000L, LocalDate.now().plusMonths(6));
	}

	public static BonsaiProduct soil(String code) {
		return product(code, ProductCategory.SOIL, SaleUnit.SACK, 120_000L, null);
	}

	public static BonsaiProduct tool(String code) {
		return product(code, ProductCategory.PRUNING_TOOL, SaleUnit.PIECE, 220_000L, null);
	}

	public static Voucher percentageVoucher(String code) {
		return new Voucher(code, "Voucher kiểm thử", DiscountType.PERCENTAGE, 10L, 50_000L,
				100_000L, LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(30), true);
	}

	public static Voucher fixedAmountVoucher(String code) {
		return new Voucher(code, "Voucher kiểm thử", DiscountType.FIXED_AMOUNT, 25_000L, null,
				100_000L, LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(30), true);
	}

	public static PaymentRequest cashPayment(long totalVnd) {
		return PaymentRequest.cash(BonsaiCurrencies.vnd(totalVnd), totalVnd, true);
	}

	public static PaymentRequest luhnCardPayment(long totalVnd) {
		return PaymentRequest.creditCard(
				BonsaiCurrencies.vnd(totalVnd), "4111111111111111", "NGUYEN VAN A", "12/30", "789", true);
	}

	public static PaymentRequest qrPayment(long totalVnd, String sessionId, String reference) {
		return PaymentRequest.bankTransferQr(BonsaiCurrencies.vnd(totalVnd), sessionId, reference, true, true);
	}

	private static BonsaiProduct product(
			String code, ProductCategory category, SaleUnit unit, long price, LocalDate expiryDate) {
		return new BonsaiProduct(code, "Sản phẩm kiểm thử " + code, BonsaiCurrencies.vnd(price), category, unit,
				"Quy cách kiểm thử", Set.of(PlantType.BONSAI), Set.of(CarePurpose.WATERING_MISTING), expiryDate,
				"Dữ liệu kiểm thử tự sinh");
	}
}
