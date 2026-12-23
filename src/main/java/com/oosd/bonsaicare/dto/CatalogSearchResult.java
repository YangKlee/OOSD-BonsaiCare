package com.oosd.bonsaicare.dto;

import java.util.List;

/** Kết quả chỉ đọc kèm tiêu chí đã áp dụng, kể cả khi không tìm thấy sản phẩm. */
public record CatalogSearchResult(List<ProductDetailView> products, CatalogSearchCriteria criteria) {

	public CatalogSearchResult {
		products = List.copyOf(products);
	}

}
