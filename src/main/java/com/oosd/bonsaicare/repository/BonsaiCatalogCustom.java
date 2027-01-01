package com.oosd.bonsaicare.repository;

import java.util.Optional;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventoryItem;

import com.oosd.bonsaicare.model.BonsaiProduct;

/**
 * Fragment mở rộng cho {@link BonsaiCatalog} bổ sung {@code flush()}, làm mới thực thể sau khi khóa
 * và truy vấn khóa ghi {@code PESSIMISTIC_WRITE} trên {@link UniqueInventoryItem}.
 */
public interface BonsaiCatalogCustom {

	/**
	 * Đẩy các thay đổi chờ trong persistence context xuống CSDL ngay trong transaction hiện tại
	 * để phát hiện sớm vi phạm ràng buộc duy nhất (ví dụ {@code uk_product_code}).
	 */
	void flush();

	/**
	 * Lấy {@link UniqueInventoryItem} theo {@code productId} kèm khóa ghi {@code PESSIMISTIC_WRITE}
	 * và làm mới trạng thái thực thể để đọc dữ liệu mới nhất sau khi có được khóa.
	 */
	Optional<UniqueInventoryItem> findInventoryItemForUpdate(ProductIdentifier productId);

	/**
	 * Làm mới trạng thái {@link BonsaiProduct} từ CSDL trong transaction hiện tại (sau khi đã nắm giữ khóa tồn kho)
	 * để đảm bảo đọc đúng {@code businessStatus} và {@code expiryDate} mới nhất.
	 *
	 * @param product thực thể sản phẩm đang được quản lý trong persistence context
	 */
	void refreshProduct(BonsaiProduct product);

}
