package com.oosd.bonsaicare.dto;

import java.util.Locale;
import java.util.function.Predicate;

public enum InventoryStockFilter {

	ALL("all", view -> true),
	IN_STOCK("in_stock", view -> view.stockQuantity() > 0),
	OUT_OF_STOCK("out_of_stock", InventoryStockView::isOutOfStock);

	private final String paramValue;
	private final Predicate<InventoryStockView> matcher;

	InventoryStockFilter(String paramValue, Predicate<InventoryStockView> matcher) {
		this.paramValue = paramValue;
		this.matcher = matcher;
	}

	public String paramValue() {
		return paramValue;
	}

	public boolean matches(InventoryStockView view) {
		return matcher.test(view);
	}

	public static InventoryStockFilter fromParam(String rawFilter) {
		if (rawFilter == null || rawFilter.isBlank()) {
			return ALL;
		}
		String lowered = rawFilter.trim().toLowerCase(Locale.ROOT);
		for (InventoryStockFilter candidate : values()) {
			if (candidate.paramValue.equals(lowered)) {
				return candidate;
			}
		}
		return ALL;
	}

}
