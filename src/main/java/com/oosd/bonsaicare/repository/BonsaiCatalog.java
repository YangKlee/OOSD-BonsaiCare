package com.oosd.bonsaicare.repository;

import java.util.List;
import java.util.Optional;

import org.salespointframework.catalog.Catalog;

import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.ProductStatus;

/**
 * Repository sản phẩm kế thừa {@link Catalog} của Salespoint.
 */
public interface BonsaiCatalog extends Catalog<BonsaiProduct> {

	boolean existsByProductCode(String productCode);

	Optional<BonsaiProduct> findByProductCode(String productCode);

	List<BonsaiProduct> findByBusinessStatus(ProductStatus status);

}
