package com.oosd.bonsaicare.model;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;

import javax.money.CurrencyUnit;
import javax.money.Monetary;
import javax.money.MonetaryAmount;

import org.javamoney.moneta.Money;

public final class BonsaiCurrencies {

	public static final CurrencyUnit VND = Monetary.getCurrency("VND");
	private static final Locale VIETNAMESE_LOCALE = Locale.forLanguageTag("vi-VN");

	private BonsaiCurrencies() {
	}

	public static MonetaryAmount vnd(long amount) {
		return Money.of(amount, VND);
	}

	public static long toVndLong(MonetaryAmount amount) {
		Objects.requireNonNull(amount, "Số tiền không được để trống");
		if (!VND.equals(amount.getCurrency())) {
			throw new IllegalArgumentException("Đơn vị tiền tệ phải là VND, nhận được: " + amount.getCurrency());
		}
		return amount.getNumber().longValueExact();
	}

	public static String formatVnd(long amount) {
		return formatInteger(amount) + " đ";
	}

	public static String formatVndWithCode(long amount) {
		return formatInteger(amount) + " VND";
	}

	private static String formatInteger(long amount) {
		NumberFormat formatter = NumberFormat.getIntegerInstance(VIETNAMESE_LOCALE);
		formatter.setGroupingUsed(true);
		return formatter.format(amount);
	}

}
