package com.oosd.bonsaicare.dto;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.salespointframework.catalog.Product.ProductIdentifier;

import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.ExpiryStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;

/**
 * DTO chỉ đọc chứa chi tiết sản phẩm phục vụ tầng View khi {@code spring.jpa.open-in-view=false}.
 */
public record ProductDetailView(
		ProductIdentifier id,
		String productCode,
		String name,
		long priceVnd,
		ProductCategory category,
		SaleUnit saleUnit,
		String packagingSpec,
		Set<PlantType> suitablePlantTypes,
		Set<CarePurpose> carePurposes,
		LocalDate expiryDate,
		ExpiryStatus expiryStatus,
		String description,
		ProductStatus businessStatus,
		int stockQuantity,
		boolean fieldsLocked,
		boolean sellable) {

	public ProductDetailView {
		suitablePlantTypes = suitablePlantTypes == null
				? Set.of()
				: Collections.unmodifiableSet(new LinkedHashSet<>(suitablePlantTypes));
		carePurposes = carePurposes == null
				? Set.of()
				: Collections.unmodifiableSet(new LinkedHashSet<>(carePurposes));
	}

	/**
	 * Chuyển đổi từ {@link BonsaiProduct} cùng thông tin tồn kho, ngày nghiệp vụ và cờ khóa 04 trường đặc thù.
	 */
	public static ProductDetailView from(
			BonsaiProduct product,
			int stockQuantity,
			LocalDate today,
			boolean fieldsLocked) {
		Objects.requireNonNull(product, "Sản phẩm không được để trống");
		Objects.requireNonNull(today, "Ngày hiện tại không được để trống");
		return new ProductDetailView(
				product.getId(),
				product.getProductCode(),
				product.getName(),
				product.getPriceVnd(),
				product.getCategory(),
				product.getSaleUnit(),
				product.getPackagingSpec(),
				product.getSuitablePlantTypes(),
				product.getCarePurposes(),
				product.getExpiryDate(),
				product.getExpiryStatus(today),
				product.getDescription(),
				product.getBusinessStatus(),
				stockQuantity,
				fieldsLocked,
				product.isSellableOn(today));
	}

	public boolean canAddToCart() {
		return sellable && stockQuantity > 0;
	}

	/**
	 * Chuỗi hiển thị tiếng Việt của danh sách loại cây phù hợp.
	 */
	public String suitablePlantTypesDisplay() {
		if (suitablePlantTypes.isEmpty()) {
			return "";
		}
		return suitablePlantTypes.stream()
				.map(PlantType::getDisplayName)
				.collect(Collectors.joining(", "));
	}

	/**
	 * Chuỗi hiển thị tiếng Việt của danh sách mục đích chăm sóc.
	 */
	public String carePurposesDisplay() {
		if (carePurposes.isEmpty()) {
			return "";
		}
		return carePurposes.stream()
				.map(CarePurpose::getDisplayName)
				.collect(Collectors.joining(", "));
	}

}
