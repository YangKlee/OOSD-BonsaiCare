package com.oosd.bonsaicare.repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.springframework.stereotype.Repository;

import com.oosd.bonsaicare.model.BonsaiProduct;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

/**
 * Cài đặt fragment {@link BonsaiCatalogCustom} sử dụng {@link EntityManager} trong transaction của caller.
 */
@Repository
public class BonsaiCatalogCustomImpl implements BonsaiCatalogCustom {

	private final EntityManager entityManager;

	public BonsaiCatalogCustomImpl(EntityManager entityManager) {
		this.entityManager = Objects.requireNonNull(entityManager, "EntityManager không được để trống");
	}

	@Override
	public void flush() {
		entityManager.flush();
	}

	@Override
	public Optional<UniqueInventoryItem> findInventoryItemForUpdate(ProductIdentifier productId) {
		Objects.requireNonNull(productId, "ID sản phẩm không được để trống");
		List<UniqueInventoryItem> items = entityManager.createQuery(
						"SELECT i FROM UniqueInventoryItem i WHERE i.product.id = :productId",
						UniqueInventoryItem.class)
				.setParameter("productId", productId)
				.setLockMode(LockModeType.PESSIMISTIC_WRITE)
				.getResultList();
		if (items.isEmpty()) {
			return Optional.empty();
		}
		UniqueInventoryItem lockedItem = items.getFirst();
		entityManager.refresh(lockedItem, LockModeType.PESSIMISTIC_WRITE);
		return Optional.of(lockedItem);
	}

	@Override
	public void refreshProduct(BonsaiProduct product) {
		Objects.requireNonNull(product, "Sản phẩm không được để trống");
		entityManager.refresh(product);
	}

}
