package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.mvc.annotation.ResponseStatusExceptionResolver;

import com.oosd.bonsaicare.dto.CatalogSearchCriteria;
import com.oosd.bonsaicare.dto.CatalogSearchResult;
import com.oosd.bonsaicare.dto.ProductDetailView;
import com.oosd.bonsaicare.exception.InvalidFilterCriteriaException;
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

@ExtendWith(MockitoExtension.class)
class CatalogSearchUnitTest {

	private static final LocalDate TODAY = LocalDate.of(2026, 12, 23);

	@Mock BonsaiCatalog catalog;
	@Mock UniqueInventory<UniqueInventoryItem> inventory;
	@Mock StockReceiptRepository receipts;
	@Mock BusinessTime businessTime;
	@InjectMocks ProductService service;

	@ParameterizedTest
	@CsvSource({
			"UNKNOWN, BONSAI, NUTRITION, ACTIVE",
			"SOIL, UNKNOWN, NUTRITION, ACTIVE",
			"SOIL, BONSAI, UNKNOWN, ACTIVE",
			"SOIL, BONSAI, NUTRITION, UNKNOWN"
	})
	void invalidFilterReturns400WithoutEchoingRawInput(String category, String plant, String purpose, String status) {
		InvalidFilterCriteriaException exception = assertThrows(InvalidFilterCriteriaException.class,
				() -> CatalogSearchCriteria.fromParams("", category, plant, purpose, status));
		assertThat(exception.getMessage()).doesNotContain("UNKNOWN");
		assertHttpStatus(exception, 400);
	}

	@Test
	void blankFiltersResetToTheCatalogForTheCurrentRole() {
		CatalogSearchCriteria reset = CatalogSearchCriteria.fromParams("  ", " ", null, "", " ");
		BonsaiProduct product = tool("DC-01", "Kéo tỉa", PlantType.BONSAI);
		when(catalog.findByBusinessStatus(ProductStatus.ACTIVE)).thenReturn(List.of(product));
		when(businessTime.getTime()).thenReturn(TODAY.atStartOfDay());

		assertThat(service.searchActiveCatalog(reset).products()).extracting(ProductDetailView::productCode)
				.containsExactly("DC-01");
		assertThat(reset).isEqualTo(new CatalogSearchCriteria());
	}

	@Test
	void staffCombinesTrimmedNameAndAllFiltersEvenForGeneralProducts() {
		BonsaiProduct direct = tool("DC-01", "Kéo tỉa lá", PlantType.BONSAI);
		BonsaiProduct general = tool("DC-02", "Kéo tỉa cành", PlantType.GENERAL);
		BonsaiProduct otherName = tool("DC-03", "Cưa tay", PlantType.GENERAL);
		BonsaiProduct otherPlant = tool("DC-04", "Kéo tỉa lan", PlantType.ORCHID);
		BonsaiProduct otherPurpose = tool("DC-05", "Kéo tỉa", PlantType.GENERAL);
		otherPurpose.setCarePurposes(Set.of(CarePurpose.REPOTTING_SOIL));
		BonsaiProduct otherCategory = tool("DC-06", "Kéo tỉa", PlantType.GENERAL);
		otherCategory.setCategory(ProductCategory.WATERING_CAN);
		when(catalog.findByBusinessStatus(ProductStatus.ACTIVE)).thenReturn(
				List.of(direct, general, otherName, otherPlant, otherPurpose, otherCategory));
		when(businessTime.getTime()).thenReturn(TODAY.atStartOfDay());
		when(catalog.findInventoryItems(List.of(direct.getId(), general.getId())))
				.thenReturn(List.of(new UniqueInventoryItem(direct, Quantity.of(3))));

		CatalogSearchResult result = service.searchActiveCatalog(new CatalogSearchCriteria(
				"  ÉO tỈ  ", ProductCategory.PRUNING_TOOL, PlantType.BONSAI, CarePurpose.PRUNING_SHAPING,
				ProductStatus.INACTIVE));

		assertThat(result.criteria().keyword()).isEqualTo("ÉO tỈ");
		assertThat(result.criteria().status()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(result.products()).extracting(ProductDetailView::productCode).containsExactly("DC-01", "DC-02");
		ProductDetailView inStock = result.products().getFirst();
		assertThat(inStock.stockQuantity()).isEqualTo(3);
		assertThat(inStock.fieldsLocked()).isTrue();
		assertThat(inStock.canAddToCart()).isTrue();
		ProductDetailView missingStock = result.products().getLast();
		assertThat(missingStock.stockQuantity()).isZero();
		assertThat(missingStock.canAddToCart()).isFalse();
		assertThatThrownBy(() -> result.products().clear()).isInstanceOf(UnsupportedOperationException.class);
	}

	@Test
	void managerFindsPartialCodeAndRetainsAllCriteriaOnEmptyResults() {
		BonsaiProduct old = tool("DC-OLD", "Kéo cũ", PlantType.GENERAL);
		old.discontinue();
		when(catalog.findByBusinessStatus(ProductStatus.INACTIVE)).thenReturn(List.of(old));
		when(businessTime.getTime()).thenReturn(TODAY.atStartOfDay());
		CatalogSearchCriteria matching = CatalogSearchCriteria.fromParams(" c-oL ", null, " orchid ", null, "inactive");
		assertThat(service.searchManagedProducts(matching).products())
				.extracting(ProductDetailView::productCode).containsExactly("DC-OLD");

		CatalogSearchCriteria empty = new CatalogSearchCriteria(
				"c-oL", ProductCategory.PRUNING_TOOL, PlantType.ORCHID, CarePurpose.NUTRITION, ProductStatus.INACTIVE);
		CatalogSearchResult result = service.searchManagedProducts(empty);
		assertThat(result.products()).isEmpty();
		assertThat(result.criteria()).isEqualTo(empty);
	}

	@Test
	void staffGetsTheSame404ForMissingAndInactiveProducts() {
		BonsaiProduct old = tool("DC-OLD", "Kéo cũ", PlantType.GENERAL);
		old.discontinue();
		when(catalog.findById(old.getId())).thenReturn(Optional.of(old));

		for (ProductIdentifier id : List.of(old.getId(), ProductIdentifier.of("missing"))) {
			ProductNotFoundException exception = assertThrows(ProductNotFoundException.class,
					() -> service.getActiveProductDetail(id));
			assertHttpStatus(exception, 404);
		}
	}

	@Test
	void expiryIsInclusiveAndExpiredStockRemainsVisibleAfterMidnight() {
		BonsaiProduct product = new BonsaiProduct("PB-01", "Phân hữu cơ", BonsaiCurrencies.vnd(90_000L),
				ProductCategory.FERTILIZER, SaleUnit.BAG, "Túi 1 kg", Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.NUTRITION), TODAY, null);
		when(catalog.findById(product.getId())).thenReturn(Optional.of(product));
		when(inventory.findByProductIdentifier(product.getId()))
				.thenReturn(Optional.of(new UniqueInventoryItem(product, Quantity.of(4))));
		when(businessTime.getTime()).thenReturn(TODAY.atTime(23, 59), TODAY.plusDays(1).atStartOfDay());

		ProductDetailView valid = service.getActiveProductDetail(product.getId());
		assertThat(valid.expiryStatus()).isEqualTo(ExpiryStatus.VALID);
		assertThat(valid.canAddToCart()).isTrue();
		ProductDetailView expired = service.getActiveProductDetail(product.getId());
		assertThat(expired.expiryStatus()).isEqualTo(ExpiryStatus.EXPIRED);
		assertThat(expired.stockQuantity()).isEqualTo(4);
		assertThat(expired.canAddToCart()).isFalse();
	}

	private static void assertHttpStatus(Exception exception, int expectedStatus) {
		MockHttpServletResponse response = new MockHttpServletResponse();
		new ResponseStatusExceptionResolver().resolveException(new MockHttpServletRequest(), response, null, exception);
		assertThat(response.getStatus()).isEqualTo(expectedStatus);
	}

	private static BonsaiProduct tool(String code, String name, PlantType type) {
		return new BonsaiProduct(code, name, BonsaiCurrencies.vnd(180_000L), ProductCategory.PRUNING_TOOL,
				SaleUnit.PIECE, "Cái 20 cm", Set.of(type), Set.of(CarePurpose.PRUNING_SHAPING), null, null);
	}
}
