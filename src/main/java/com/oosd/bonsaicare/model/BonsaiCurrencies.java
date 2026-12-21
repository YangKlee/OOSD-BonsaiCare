package com.oosd.bonsaicare.model;

import java.util.Objects;

import javax.money.CurrencyUnit;
import javax.money.Monetary;
import javax.money.MonetaryAmount;

import org.javamoney.moneta.Money;

/**
 * Tiện ích tiền tệ VND số nguyên cho toàn hệ thống (không dùng float/double).
 */
public final class BonsaiCurrencies {

	public static final CurrencyUnit VND = Monetary.getCurrency("VND");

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

}
