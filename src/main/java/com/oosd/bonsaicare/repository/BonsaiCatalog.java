package com.oosd.bonsaicare.repository;

import java.util.List;
import java.util.Optional;

import org.salespointframework.catalog.Catalog;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.ProductStatus;

/**
 * Repository sản phẩm kế thừa {@link Catalog} của Salespoint.
 */
public interface BonsaiCatalog extends Catalog<BonsaiProduct>, BonsaiCatalogCustom {

	boolean existsByProductCode(String productCode);

	Optional<BonsaiProduct> findByProductCode(String productCode);

	List<BonsaiProduct> findByBusinessStatus(ProductStatus status);

	/**
	 * Kiểm tra sản phẩm đã từng xuất hiện trong bất kỳ đơn hàng nào ({@code ORDER_ITEM_SNAPSHOT}
	 * hoặc {@code ORDER_LINE}) để cưỡng chế khóa 04 trường đặc thù theo D4/BR-PRD-07.
	 */
	@Query("""
			SELECT (COUNT(p) > 0)
			FROM BonsaiProduct p
			WHERE p.id = :productId
			  AND (
			      EXISTS (SELECT 1 FROM BonsaiOrder o JOIN o.itemSnapshots s WHERE s.productId = :productId)
			      OR EXISTS (SELECT 1 FROM OrderLine l WHERE l.productIdentifier = :productId)
			  )
			""")
	boolean existsInAnyOrder(@Param("productId") ProductIdentifier productId);

}
