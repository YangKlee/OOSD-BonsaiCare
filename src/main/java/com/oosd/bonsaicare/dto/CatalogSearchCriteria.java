package com.oosd.bonsaicare.dto;

import java.util.Locale;

import com.oosd.bonsaicare.exception.InvalidFilterCriteriaException;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;

/** Mỗi bộ lọc enum để trống (null) tương ứng với lựa chọn "Tất cả". */
public record CatalogSearchCriteria(
		String keyword,
		ProductCategory category,
		PlantType plantType,
		CarePurpose carePurpose,
		ProductStatus status) {

	public CatalogSearchCriteria {
		keyword = keyword == null ? "" : keyword.trim();
	}

	public CatalogSearchCriteria() {
		this("", null, null, null, null);
	}

	/** Chuyển các tham số URL thành bộ lọc hợp lệ trước khi tra cứu (UC-PRD-02, EF-4). */
	public static CatalogSearchCriteria fromParams(
			String keyword, String category, String plantType, String carePurpose, String status) {
		return new CatalogSearchCriteria(keyword,
				parseFilter(ProductCategory.class, category),
				parseFilter(PlantType.class, plantType),
				parseFilter(CarePurpose.class, carePurpose),
				parseFilter(ProductStatus.class, status));
	}

	private static <E extends Enum<E>> E parseFilter(Class<E> type, String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException ex) {
			throw new InvalidFilterCriteriaException();
		}
	}

	public CatalogSearchCriteria activeOnly() {
		return new CatalogSearchCriteria(keyword, category, plantType, carePurpose, ProductStatus.ACTIVE);
	}

}
