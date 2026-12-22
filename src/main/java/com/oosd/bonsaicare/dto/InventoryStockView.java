package com.oosd.bonsaicare.dto;

import java.time.LocalDate;

import org.salespointframework.catalog.Product.ProductIdentifier;

import com.oosd.bonsaicare.model.ExpiryStatus;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;

public record InventoryStockView(
		ProductIdentifier productId,
		String productCode,
		String name,
		ProductCategory category,
		SaleUnit saleUnit,
		String packagingSpec,
		int stockQuantity,
		ProductStatus businessStatus,
		LocalDate expiryDate,
		ExpiryStatus expiryStatus) {

	public boolean isOutOfStock() {
		return stockQuantity == 0;
	}

	public boolean isRestockAllowed() {
		return businessStatus == ProductStatus.ACTIVE && expiryStatus != ExpiryStatus.EXPIRED;
	}

}
