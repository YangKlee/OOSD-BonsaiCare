package com.oosd.bonsaicare.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.salespointframework.catalog.Catalog;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.springframework.data.jpa.repository.EntityGraph;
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

	/** Nạp cả hai tập thuộc tính EX-04. Chỉ màn hình quản lý được tra cứu mọi trạng thái (null). */
	@EntityGraph(attributePaths = { "suitablePlantTypes", "carePurposes" })
	@Query("""
			SELECT p FROM BonsaiProduct p
			WHERE :status IS NULL OR p.businessStatus = :status
			ORDER BY p.productCode
			""")
	List<BonsaiProduct> findByBusinessStatus(@Param("status") ProductStatus status);

	@Query("SELECT i FROM UniqueInventoryItem i WHERE i.product.id IN :ids")
	List<UniqueInventoryItem> findInventoryItems(@Param("ids") List<ProductIdentifier> ids);

	/** D4 vẫn khóa sản phẩm đã hết tồn nếu có phiếu nhập hoặc đã từng xuất hiện trên đơn. */
	@Query("""
			SELECT p.id FROM BonsaiProduct p
			WHERE p.id IN :ids AND (
			    EXISTS (SELECT 1 FROM StockReceipt r WHERE r.product = p)
			    OR EXISTS (SELECT 1 FROM BonsaiOrder o JOIN o.itemSnapshots s WHERE s.productId = p.id)
			    OR EXISTS (SELECT 1 FROM OrderLine l WHERE l.productIdentifier = p.id)
			)
			""")
	Set<ProductIdentifier> findProductIdsWithHistory(@Param("ids") List<ProductIdentifier> ids);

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
