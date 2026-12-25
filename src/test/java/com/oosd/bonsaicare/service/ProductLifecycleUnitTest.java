package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;

import com.oosd.bonsaicare.dto.ProductDetailView;
import com.oosd.bonsaicare.exception.InvalidExpiryDateException;
import com.oosd.bonsaicare.exception.InvalidProductException;
import com.oosd.bonsaicare.exception.ProductAlreadyInactiveException;
import com.oosd.bonsaicare.exception.ProductNotFoundException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.ExpiryStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;

/**
 * Kiểm thử đơn vị cho vòng đời kinh doanh sản phẩm: {@link ProductService#discontinueProduct},
 * {@link ProductService#reactivateProduct}, {@link ProductService#changeStatus} và các phương thức
 * trạng thái trên {@link BonsaiProduct} (TASK-84, US-04, BR-PRD-04, BR-PRD-06, BR-PRD-08).
 */
@ExtendWith(MockitoExtension.class)
class ProductLifecycleUnitTest {

	private static final LocalDate TODAY = LocalDate.of(2026, 12, 24);
	private static final LocalDateTime NOW = TODAY.atTime(10, 30);

	@Mock
	private BonsaiCatalog catalog;

	@Mock
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Mock
	private StockReceiptRepository stockReceiptRepository;

	@Mock
	private BusinessTime businessTime;

	@InjectMocks
	private ProductService service;

	@Test
	void discontinueActiveProductTransitionsToInactiveAndPreservesStock() {
		BonsaiProduct product = fertilizer("PB-LIFE-01", TODAY.plusMonths(6));
		ProductIdentifier id = product.getId();
		UniqueInventoryItem stockItem = new UniqueInventoryItem(product, Quantity.of(15));

		when(catalog.findInventoryItemForUpdate(id)).thenReturn(Optional.of(stockItem));
		when(catalog.findById(id)).thenReturn(Optional.of(product));
		when(catalog.save(product)).thenReturn(product);
		when(businessTime.getTime()).thenReturn(NOW);

		ProductDetailView result = service.discontinueProduct(id);

		assertThat(product.getBusinessStatus()).isEqualTo(ProductStatus.INACTIVE);
		assertThat(result.businessStatus()).isEqualTo(ProductStatus.INACTIVE);
		assertThat(result.stockQuantity()).isEqualTo(15);
		assertThat(result.sellable()).isFalse();
		assertThat(result.fieldsLocked()).isTrue();
		assertThat(stockItem.getQuantity()).isEqualTo(Quantity.of(15));
		verify(catalog).findInventoryItemForUpdate(id);
		verify(catalog).save(product);
	}

	@Test
	void discontinueAlreadyInactiveProductThrowsProductAlreadyInactiveException() {
		BonsaiProduct product = tool("DC-LIFE-01");
		product.discontinue();
		ProductIdentifier id = product.getId();

		when(catalog.findInventoryItemForUpdate(id)).thenReturn(Optional.empty());
		when(catalog.findById(id)).thenReturn(Optional.of(product));

		assertThatThrownBy(() -> service.discontinueProduct(id))
				.isInstanceOf(ProductAlreadyInactiveException.class)
				.hasMessageContaining("DC-LIFE-01");
		verify(catalog, never()).save(any());
	}

	@Test
	void discontinueOrReactivateMissingProductThrowsProductNotFoundException() {
		ProductIdentifier missingId = ProductIdentifier.of("missing-product-id");
		when(catalog.findInventoryItemForUpdate(missingId)).thenReturn(Optional.empty());
		when(catalog.findById(missingId)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.discontinueProduct(missingId))
				.isInstanceOf(ProductNotFoundException.class);
		assertThatThrownBy(() -> service.reactivateProduct(missingId))
				.isInstanceOf(ProductNotFoundException.class);
		verify(catalog, never()).save(any());
	}

	@Test
	void discontinueOrReactivateNullIdThrowsNullPointerException() {
		assertThatThrownBy(() -> service.discontinueProduct(null))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> service.reactivateProduct(null))
				.isInstanceOf(NullPointerException.class);
	}

	@Test
	void reactivateValidInactiveProductOnExpiryDateBoundarySucceeds() {
		BonsaiProduct product = fertilizer("PB-BOUND-01", TODAY);
		product.discontinue();
		ProductIdentifier id = product.getId();
		UniqueInventoryItem stockItem = new UniqueInventoryItem(product, Quantity.of(8));

		when(catalog.findInventoryItemForUpdate(id)).thenReturn(Optional.of(stockItem));
		when(catalog.findById(id)).thenReturn(Optional.of(product));
		when(catalog.save(product)).thenReturn(product);
		when(businessTime.getTime()).thenReturn(NOW);

		ProductDetailView result = service.reactivateProduct(id);

		assertThat(product.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(result.businessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(result.expiryStatus()).isEqualTo(ExpiryStatus.VALID);
		assertThat(result.sellable()).isTrue();
		assertThat(result.stockQuantity()).isEqualTo(8);
		verify(catalog).save(product);
	}

	@Test
	void reactivateInactiveSoilWithoutExpiryDateSucceeds() {
		BonsaiProduct inorganicSoil = soil("DT-AKADAMA", null);
		inorganicSoil.discontinue();
		ProductIdentifier id = inorganicSoil.getId();

		when(catalog.findInventoryItemForUpdate(id)).thenReturn(Optional.empty());
		when(catalog.findById(id)).thenReturn(Optional.of(inorganicSoil));
		when(catalog.save(inorganicSoil)).thenReturn(inorganicSoil);
		when(businessTime.getTime()).thenReturn(NOW);

		ProductDetailView result = service.reactivateProduct(id);

		assertThat(result.businessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(result.expiryStatus()).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		assertThat(result.sellable()).isTrue();
	}

	@Test
	void reactivateAlreadyActiveProductThrowsInvalidProductException() {
		BonsaiProduct product = tool("DC-ACTIVE-01");
		ProductIdentifier id = product.getId();

		when(catalog.findInventoryItemForUpdate(id)).thenReturn(Optional.empty());
		when(catalog.findById(id)).thenReturn(Optional.of(product));

		assertThatThrownBy(() -> service.reactivateProduct(id))
				.isInstanceOf(InvalidProductException.class)
				.hasMessageContaining("DC-ACTIVE-01");
		verify(catalog, never()).save(any());
	}

	@Test
	void reactivateExpiredFertilizerAndSoilThrowInvalidExpiryDateException() {
		LocalDate yesterday = TODAY.minusDays(1);
		BonsaiProduct expiredFertilizer = fertilizer("PB-EXP-01", yesterday);
		expiredFertilizer.discontinue();
		BonsaiProduct expiredSoil = soil("DT-EXP-01", yesterday);
		expiredSoil.discontinue();

		when(businessTime.getTime()).thenReturn(NOW);

		when(catalog.findInventoryItemForUpdate(expiredFertilizer.getId())).thenReturn(Optional.empty());
		when(catalog.findById(expiredFertilizer.getId())).thenReturn(Optional.of(expiredFertilizer));
		assertThatThrownBy(() -> service.reactivateProduct(expiredFertilizer.getId()))
				.isInstanceOf(InvalidExpiryDateException.class)
				.hasMessageContaining("23/12/2026");
		assertThat(expiredFertilizer.getBusinessStatus()).isEqualTo(ProductStatus.INACTIVE);

		when(catalog.findInventoryItemForUpdate(expiredSoil.getId())).thenReturn(Optional.empty());
		when(catalog.findById(expiredSoil.getId())).thenReturn(Optional.of(expiredSoil));
		assertThatThrownBy(() -> service.reactivateProduct(expiredSoil.getId()))
				.isInstanceOf(InvalidExpiryDateException.class)
				.hasMessageContaining("23/12/2026");
		assertThat(expiredSoil.getBusinessStatus()).isEqualTo(ProductStatus.INACTIVE);

		verify(catalog, never()).save(any());
	}

	@Test
	void changeStatusDelegatesToDiscontinueAndReactivate() {
		BonsaiProduct product = tool("DC-DELEG-01");
		ProductIdentifier id = product.getId();

		when(catalog.findInventoryItemForUpdate(id)).thenReturn(Optional.empty());
		when(catalog.findById(id)).thenReturn(Optional.of(product));
		when(catalog.save(product)).thenReturn(product);
		when(businessTime.getTime()).thenReturn(NOW);

		service.changeStatus(id, ProductStatus.INACTIVE);
		assertThat(product.getBusinessStatus()).isEqualTo(ProductStatus.INACTIVE);

		service.changeStatus(id, ProductStatus.ACTIVE);
		assertThat(product.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);

		assertThatThrownBy(() -> service.changeStatus(id, null))
				.isInstanceOf(NullPointerException.class);
	}

	@Test
	void bonsaiProductDomainLifecycleAndExpiryInvariants() {
		BonsaiProduct fertilizer = fertilizer("PB-DOM-01", TODAY);
		assertThat(fertilizer.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(fertilizer.getExpiryStatus(TODAY)).isEqualTo(ExpiryStatus.VALID);
		assertThat(fertilizer.isExpiredOn(TODAY)).isFalse();
		assertThat(fertilizer.isSellableOn(TODAY)).isTrue();

		// Bước sang ngày sau HSD (UTC+7) -> hết hạn và không còn bán được
		LocalDate nextDay = TODAY.plusDays(1);
		assertThat(fertilizer.getExpiryStatus(nextDay)).isEqualTo(ExpiryStatus.EXPIRED);
		assertThat(fertilizer.isExpiredOn(nextDay)).isTrue();
		assertThat(fertilizer.isSellableOn(nextDay)).isFalse();

		fertilizer.discontinue();
		assertThat(fertilizer.getBusinessStatus()).isEqualTo(ProductStatus.INACTIVE);
		assertThat(fertilizer.isSellableOn(TODAY)).isFalse();

		assertThatThrownBy(() -> fertilizer.reactivate(nextDay))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining(TODAY.toString());
		assertThat(fertilizer.getBusinessStatus()).isEqualTo(ProductStatus.INACTIVE);

		fertilizer.reactivate(TODAY);
		assertThat(fertilizer.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(fertilizer.isSellableOn(TODAY)).isTrue();
	}

	private static BonsaiProduct fertilizer(String code, LocalDate expiryDate) {
		return new BonsaiProduct(
				code,
				"Phân hữu cơ " + code,
				BonsaiCurrencies.vnd(80_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				expiryDate,
				"Phân bón kiểm thử vòng đời");
	}

	private static BonsaiProduct soil(String code, LocalDate expiryDate) {
		return new BonsaiProduct(
				code,
				"Đất trồng " + code,
				BonsaiCurrencies.vnd(120_000L),
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.REPOTTING_SOIL),
				expiryDate,
				"Đất trồng kiểm thử vòng đời");
	}

	private static BonsaiProduct tool(String code) {
		return new BonsaiProduct(
				code,
				"Kéo tỉa " + code,
				BonsaiCurrencies.vnd(220_000L),
				ProductCategory.PRUNING_TOOL,
				SaleUnit.PIECE,
				"Cái 20 cm",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.PRUNING_SHAPING),
				null,
				"Dụng cụ kiểm thử vòng đời");
	}

}
