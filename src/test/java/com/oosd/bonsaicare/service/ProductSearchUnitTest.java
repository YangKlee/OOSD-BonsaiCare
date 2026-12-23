package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;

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
class ProductSearchUnitTest {

	private static final LocalDate TODAY = LocalDate.of(2026, 12, 23);

	@Mock BonsaiCatalog catalog;
	@Mock UniqueInventory<UniqueInventoryItem> inventory;
	@Mock StockReceiptRepository stockReceiptRepository;
	@Mock BusinessTime businessTime;
	@InjectMocks ProductService service;

	@Nested
	@DisplayName("Tìm theo mã hoặc tên và xóa bộ lọc (FR-03, EX04-BR03)")
	class Keyword {

		@ParameterizedTest
		@CsvSource({
				"'  pb-npk  ', pb-npk, PB-NPK-01",
				"' _nPk-0 ', _nPk-0, PB_NPK-02",
				"'   kÉo TỉA cÀnH   ', kÉo TỉA cÀnH, DC-01"
		})
		void matchesPartialCodeOrVietnameseNameIgnoringCase(String input, String trimmed, String expectedCode) {
			givenActiveProducts(fertilizer("PB-NPK-01", TODAY), fertilizer("PB_NPK-02", TODAY),
					tool("DC-01", "Kéo tỉa cành Nhật Bản", PlantType.BONSAI),
					tool("DC-02", "Kéo tỉa lá", PlantType.BONSAI));

			CatalogSearchResult result = service.searchActiveCatalog(
					new CatalogSearchCriteria(input, null, null, null, null));

			assertThat(result.criteria().keyword()).isEqualTo(trimmed);
			assertThat(result.products()).extracting(ProductDetailView::productCode).containsExactly(expectedCode);
		}

		@ParameterizedTest
		@NullSource
		@ValueSource(strings = {"", "   ", "\t\n"})
		void blankKeywordReturnsEveryProductInTheSelectedScope(String keyword) {
			BonsaiProduct current = fertilizer("PB-01", TODAY);
			BonsaiProduct old = inactive(soil("DT-01", null));
			givenActiveProducts(current);
			when(catalog.findByBusinessStatus(ProductStatus.INACTIVE)).thenReturn(List.of(old));
			when(catalog.findByBusinessStatus(null)).thenReturn(List.of(old, current));

			CatalogSearchCriteria all = new CatalogSearchCriteria(keyword, null, null, null, null);
			CatalogSearchCriteria discontinued = new CatalogSearchCriteria(
					keyword, null, null, null, ProductStatus.INACTIVE);

			assertThat(all.keyword()).isEmpty();
			assertThat(service.searchActiveCatalog(all).products())
					.extracting(ProductDetailView::id).containsExactly(current.getId());
			assertThat(service.searchManagedProducts(all).products())
					.extracting(ProductDetailView::id).containsExactly(old.getId(), current.getId());
			assertThat(service.searchManagedProducts(all.activeOnly()).products())
					.extracting(ProductDetailView::id).containsExactly(current.getId());
			assertThat(service.searchManagedProducts(discontinued).products())
					.extracting(ProductDetailView::id).containsExactly(old.getId());
		}

		@Test
		void nullCriteriaUseTheDefaultScopeForEachScreen() {
			BonsaiProduct current = fertilizer("PB-01", TODAY);
			BonsaiProduct old = inactive(soil("DT-01", null));
			givenActiveProducts(current);
			when(catalog.findByBusinessStatus(null)).thenReturn(List.of(current, old));

			CatalogSearchResult active = service.searchActiveCatalog(null);
			CatalogSearchResult managed = service.searchManagedProducts(null);

			assertThat(active.criteria()).isEqualTo(new CatalogSearchCriteria().activeOnly());
			assertThat(active.products()).extracting(ProductDetailView::id).containsExactly(current.getId());
			assertThat(managed.criteria()).isEqualTo(new CatalogSearchCriteria());
			assertThat(managed.products()).extracting(ProductDetailView::id)
					.containsExactly(current.getId(), old.getId());
		}
	}

	@Nested
	@DisplayName("Chuẩn hóa tham số lọc (UC-PRD-02, EF-4)")
	class CriteriaParsing {

		@Test
		void trimsAndParsesAllEnumsIgnoringCase() {
			assertThat(CatalogSearchCriteria.fromParams("  Đất  ", "  soil ", " bonsai ", " nutrition ", " inactive "))
					.isEqualTo(new CatalogSearchCriteria("Đất", ProductCategory.SOIL, PlantType.BONSAI,
							CarePurpose.NUTRITION, ProductStatus.INACTIVE));
		}

		@ParameterizedTest
		@NullSource
		@ValueSource(strings = {"", "   ", "\t\n"})
		void blankFiltersMeanAllValues(String blank) {
			assertThat(CatalogSearchCriteria.fromParams("", blank, blank, blank, blank))
					.isEqualTo(new CatalogSearchCriteria());
		}

		@ParameterizedTest
		@CsvSource({
				"bad-input, BONSAI, NUTRITION, ACTIVE",
				"SOIL, bad-input, NUTRITION, ACTIVE",
				"SOIL, BONSAI, bad-input, ACTIVE",
				"SOIL, BONSAI, NUTRITION, bad-input"
		})
		void rejectsInvalidEnumWithoutEchoingInput(String category, String plant, String purpose, String status) {
			assertThatThrownBy(() -> CatalogSearchCriteria.fromParams("", category, plant, purpose, status))
					.isInstanceOf(InvalidFilterCriteriaException.class)
					.hasMessageNotContaining("bad-input")
					.hasMessageNotContaining("BAD-INPUT");
		}
	}

	@Nested
	@DisplayName("Phép giao và thứ tự kết quả (EX04-BR01, EX04-BR03, EX04-BR05)")
	class CombinedFilters {

		@ParameterizedTest
		@CsvSource({
				"FERTILIZER, , , PB-01",
				", BONSAI, , PB-01",
				", ORCHID, , PB-01",
				", SUCCULENT_CACTUS, , DC-01",
				", , NUTRITION, PB-01",
				", , ROOT_FLOWER_BOOST, PB-01",
				", , PRUNING_SHAPING, DC-01"
		})
		void eachFilterMatchesAnyAssignedValue(ProductCategory category, PlantType plant,
				CarePurpose purpose, String expectedCode) {
			givenActiveProducts(fertilizer("PB-01", TODAY), tool("DC-01", "Kéo", PlantType.SUCCULENT_CACTUS));

			CatalogSearchResult result = service.searchActiveCatalog(
					new CatalogSearchCriteria("", category, plant, purpose, null));

			assertThat(result.products()).extracting(ProductDetailView::productCode).containsExactly(expectedCode);
		}

		@Test
		void bothManagerSearchesRequireAllFiveCriteria() {
			BonsaiProduct target = fertilizer("PB-NPK-01", TODAY);
			BonsaiProduct wrongCode = fertilizer("PB-HC-02", TODAY);
			BonsaiProduct wrongCategory = fertilizer("PB-NPK-03", TODAY);
			wrongCategory.setCategory(ProductCategory.SOIL);
			BonsaiProduct wrongPlant = fertilizer("PB-NPK-04", TODAY);
			wrongPlant.setSuitablePlantTypes(Set.of(PlantType.ORCHID));
			BonsaiProduct wrongPurpose = fertilizer("PB-NPK-05", TODAY);
			wrongPurpose.setCarePurposes(Set.of(CarePurpose.ROOT_FLOWER_BOOST));
			List<BonsaiProduct> products = List.of(wrongCode, wrongCategory, target, wrongPlant, wrongPurpose);
			products.forEach(BonsaiProduct::discontinue);
			when(catalog.findByBusinessStatus(ProductStatus.INACTIVE)).thenReturn(products);
			when(businessTime.getTime()).thenReturn(TODAY.atStartOfDay());
			CatalogSearchCriteria criteria = new CatalogSearchCriteria("npk", ProductCategory.FERTILIZER,
					PlantType.BONSAI, CarePurpose.NUTRITION, ProductStatus.INACTIVE);

			CatalogSearchResult result = service.searchManagedProducts(criteria);
			List<ProductDetailView> views = service.searchProductsForManager(criteria.keyword(), criteria.category(),
					criteria.plantType(), criteria.carePurpose(), criteria.status());

			assertThat(result.criteria()).isEqualTo(criteria);
			assertThat(result.products()).extracting(ProductDetailView::id).containsExactly(target.getId());
			assertThat(views).containsExactlyElementsOf(result.products());
		}

		@Test
		void noMatchRetainsAllCriteriaAndSkipsClockInventoryAndHistory() {
			when(catalog.findByBusinessStatus(ProductStatus.ACTIVE)).thenReturn(List.of(fertilizer("PB-01", TODAY)));
			CatalogSearchCriteria criteria = new CatalogSearchCriteria("pb", ProductCategory.FERTILIZER,
					PlantType.BONSAI, CarePurpose.PRUNING_SHAPING, ProductStatus.ACTIVE);

			CatalogSearchResult result = service.searchManagedProducts(criteria);

			assertThat(result.products()).isEmpty();
			assertThat(result.criteria()).isEqualTo(criteria);
			verifyNoInteractions(businessTime, inventory, stockReceiptRepository);
			verify(catalog, never()).findInventoryItems(any());
			verify(catalog, never()).findProductIdsWithHistory(any());
		}
	}

	@Nested
	@DisplayName("Loại cây dùng chung (EX04-BR02, D6)")
	class GeneralPlantType {

		@ParameterizedTest
		@EnumSource(value = PlantType.class, mode = EnumSource.Mode.EXCLUDE, names = "GENERAL")
		void matchesEverySpecificPlantAndPreservesCatalogOrder(PlantType plant) {
			PlantType other = plant == PlantType.BONSAI ? PlantType.ORCHID : PlantType.BONSAI;
			givenActiveProducts(tool("DC-03", "Kéo chung", PlantType.GENERAL),
					tool("DC-02", "Kéo khác", other), tool("DC-01", "Kéo chuyên dụng", plant));

			CatalogSearchResult result = service.searchActiveCatalog(
					new CatalogSearchCriteria("", null, plant, null, null));

			assertThat(result.products()).extracting(ProductDetailView::productCode).containsExactly("DC-03", "DC-01");
		}

		@Test
		void selectingGeneralExcludesProductsForSpecificPlants() {
			givenActiveProducts(tool("DC-01", "Kéo bonsai", PlantType.BONSAI),
					tool("DC-02", "Kéo chung", PlantType.GENERAL), tool("DC-03", "Kéo lan", PlantType.ORCHID));

			CatalogSearchResult result = service.searchActiveCatalog(
					new CatalogSearchCriteria("", null, PlantType.GENERAL, null, null));

			assertThat(result.products()).extracting(ProductDetailView::productCode).containsExactly("DC-02");
		}

		@Test
		void generalDoesNotOverrideCategoryPurposeOrKeyword() {
			BonsaiProduct wrongCategory = tool("DC-02", "Bộ kéo và bình tưới", PlantType.GENERAL);
			wrongCategory.setCategory(ProductCategory.WATERING_CAN);
			BonsaiProduct wrongPurpose = tool("DC-03", "Kéo làm vườn", PlantType.GENERAL);
			wrongPurpose.setCarePurposes(Set.of(CarePurpose.REPOTTING_SOIL));
			givenActiveProducts(tool("DC-01", "Kéo cắt cành", PlantType.GENERAL), wrongCategory,
					wrongPurpose, tool("DC-04", "Cưa tay", PlantType.GENERAL));

			CatalogSearchResult result = service.searchActiveCatalog(new CatalogSearchCriteria(
					"kéo", ProductCategory.PRUNING_TOOL, PlantType.ORCHID, CarePurpose.PRUNING_SHAPING, null));

			assertThat(result.products()).extracting(ProductDetailView::productCode).containsExactly("DC-01");
		}
	}

	@Nested
	@DisplayName("Phạm vi bán hàng và chi tiết sản phẩm (EX04-BR04, UC-PRD-02, D6)")
	class CatalogScope {

		@ParameterizedTest
		@NullSource
		@EnumSource(ProductStatus.class)
		void salesCatalogForcesActiveRegardlessOfRequestedStatus(ProductStatus status) {
			givenActiveProducts(fertilizer("PB-01", TODAY));
			CatalogSearchCriteria requested = new CatalogSearchCriteria("pb", ProductCategory.FERTILIZER,
					PlantType.ORCHID, CarePurpose.NUTRITION, status);

			CatalogSearchResult result = service.searchActiveCatalog(requested);

			assertThat(result.criteria()).isEqualTo(new CatalogSearchCriteria("pb", ProductCategory.FERTILIZER,
					PlantType.ORCHID, CarePurpose.NUTRITION, ProductStatus.ACTIVE));
			assertThat(result.products()).extracting(ProductDetailView::productCode).containsExactly("PB-01");
			verify(catalog).findByBusinessStatus(ProductStatus.ACTIVE);
			verify(catalog, never()).findByBusinessStatus(ProductStatus.INACTIVE);
			verify(catalog, never()).findByBusinessStatus(null);
		}

		@Test
		void inactiveProductIsNotFoundAtTheCounterBeforeReadingStock() {
			BonsaiProduct product = inactive(fertilizer("PB-01", TODAY));
			when(catalog.findById(product.getId())).thenReturn(Optional.of(product));

			assertThatThrownBy(() -> service.getActiveProductDetail(product.getId()))
					.isInstanceOf(ProductNotFoundException.class);

			verifyNoInteractions(inventory, stockReceiptRepository, businessTime);
			verify(catalog, never()).existsInAnyOrder(any());
		}

		@Test
		void missingProductIsNotFoundInEitherScope() {
			ProductIdentifier id = ProductIdentifier.of("missing");
			when(catalog.findById(id)).thenReturn(Optional.empty());

			assertThatThrownBy(() -> service.getActiveProductDetail(id)).isInstanceOf(ProductNotFoundException.class);
			assertThatThrownBy(() -> service.getManagedProductDetail(id)).isInstanceOf(ProductNotFoundException.class);

			verifyNoInteractions(inventory, stockReceiptRepository, businessTime);
		}

		@Test
		void nullIdIsRejectedWithoutLookingUpAnyData() {
			assertThatThrownBy(() -> service.getActiveProductDetail(null)).isInstanceOf(ProductNotFoundException.class);

			verifyNoInteractions(catalog, inventory, stockReceiptRepository, businessTime);
		}

		@ParameterizedTest
		@EnumSource(ProductStatus.class)
		void bothManagerDetailMethodsShowDiscontinuedProductsButBlockSales(ProductStatus status) {
			BonsaiProduct product = fertilizer("PB-01", TODAY.plusDays(1));
			if (status == ProductStatus.INACTIVE) {
				product.discontinue();
			}
			givenDetail(product, Optional.of(stock(product, 5)));

			ProductDetailView view = service.getManagedProductDetail(product.getId());

			assertThat(view.id()).isEqualTo(product.getId());
			assertThat(view.businessStatus()).isEqualTo(status);
			assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.VALID);
			assertThat(view.stockQuantity()).isEqualTo(5);
			assertThat(view.sellable()).isEqualTo(status == ProductStatus.ACTIVE);
			assertThat(view.canAddToCart()).isEqualTo(status == ProductStatus.ACTIVE);
			assertThat(service.getProductDetail(product.getId())).isEqualTo(view);
		}
	}

	@Nested
	@DisplayName("Hạn sử dụng và tồn kho trên danh mục (BR-PRD-05..08, UC-PRD-02 EF-3)")
	class CatalogViews {

		@Test
		void fertilizerAndSoilRemainVisibleButCannotBeSoldAfterMidnight() {
			BonsaiProduct fertilizer = fertilizer("PB-01", TODAY);
			BonsaiProduct soil = soil("DT-01", TODAY);
			when(catalog.findByBusinessStatus(ProductStatus.ACTIVE)).thenReturn(List.of(fertilizer, soil));
			when(catalog.findInventoryItems(List.of(fertilizer.getId(), soil.getId())))
					.thenReturn(List.of(stock(fertilizer, 3), stock(soil, 8)));
			when(businessTime.getTime()).thenReturn(TODAY.atTime(23, 59, 59), TODAY.plusDays(1).atStartOfDay());

			CatalogSearchResult lastSecond = service.searchActiveCatalog(null);
			CatalogSearchResult midnight = service.searchActiveCatalog(null);

			assertThat(lastSecond.products()).extracting(ProductDetailView::productCode,
					ProductDetailView::expiryStatus, ProductDetailView::sellable, ProductDetailView::canAddToCart)
					.containsExactly(tuple("PB-01", ExpiryStatus.VALID, true, true),
							tuple("DT-01", ExpiryStatus.VALID, true, true));
			assertThat(midnight.products()).extracting(ProductDetailView::productCode, ProductDetailView::stockQuantity,
					ProductDetailView::expiryStatus, ProductDetailView::sellable, ProductDetailView::canAddToCart)
					.containsExactly(tuple("PB-01", 3, ExpiryStatus.EXPIRED, false, false),
							tuple("DT-01", 8, ExpiryStatus.EXPIRED, false, false));
		}

		@Test
		void productsWithoutExpiryMapStockByIdAndSkipHistoryWhenAllAreInStock() {
			BonsaiProduct shears = tool("DC-01", "Kéo tỉa", PlantType.BONSAI);
			BonsaiProduct can = tool("BT-01", "Bình tưới", PlantType.GENERAL, ProductCategory.WATERING_CAN);
			BonsaiProduct soil = soil("DT-01", null);
			givenActiveProducts(shears, can, soil);
			when(catalog.findInventoryItems(List.of(shears.getId(), can.getId(), soil.getId())))
					.thenReturn(List.of(stock(soil, 7), stock(shears, 2), stock(can, 4)));

			CatalogSearchResult result = service.searchActiveCatalog(null);

			assertThat(result.products()).extracting(ProductDetailView::productCode, ProductDetailView::stockQuantity)
					.containsExactly(tuple("DC-01", 2), tuple("BT-01", 4), tuple("DT-01", 7));
			assertThat(result.products()).allSatisfy(view -> {
				assertThat(view.expiryDate()).isNull();
				assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
				assertThat(view.fieldsLocked()).isTrue();
				assertThat(view.sellable()).isTrue();
				assertThat(view.canAddToCart()).isTrue();
			});
			verify(catalog, never()).findProductIdsWithHistory(any());
			verifyNoInteractions(inventory, stockReceiptRepository);
		}

		@Test
		void checksHistoryOnlyForZeroOrMissingStockAndDisablesCartAccessForBoth() {
			BonsaiProduct available = fertilizer("PB-01", TODAY);
			BonsaiProduct sold = fertilizer("PB-02", TODAY);
			BonsaiProduct empty = fertilizer("PB-03", TODAY);
			BonsaiProduct missing = fertilizer("PB-04", TODAY);
			givenActiveProducts(available, sold, empty, missing);
			when(catalog.findInventoryItems(List.of(available.getId(), sold.getId(), empty.getId(), missing.getId())))
					.thenReturn(List.of(stock(sold, 0), stock(available, 6), stock(empty, 0)));
			List<ProductIdentifier> withoutStock = List.of(sold.getId(), empty.getId(), missing.getId());
			when(catalog.findProductIdsWithHistory(withoutStock)).thenReturn(Set.of(sold.getId()));

			CatalogSearchResult result = service.searchActiveCatalog(null);

			verify(catalog).findProductIdsWithHistory(withoutStock);
			verifyNoInteractions(inventory, stockReceiptRepository);
			assertThat(result.products()).extracting(ProductDetailView::productCode, ProductDetailView::stockQuantity,
					ProductDetailView::fieldsLocked, ProductDetailView::sellable, ProductDetailView::canAddToCart)
					.containsExactly(tuple("PB-01", 6, true, true, true),
							tuple("PB-02", 0, true, true, false),
							tuple("PB-03", 0, false, true, false),
							tuple("PB-04", 0, false, true, false));
		}

		@Test
		void mapsAllProductFieldsAndExposesReadOnlyCollections() {
			LocalDate expiry = TODAY.plusDays(1);
			BonsaiProduct product = fertilizer("PB-01", expiry);
			givenActiveProducts(product);
			when(catalog.findInventoryItems(List.of(product.getId()))).thenReturn(List.of(stock(product, 9)));

			CatalogSearchResult result = service.searchActiveCatalog(null);

			assertThat(result.products()).hasSize(1);
			ProductDetailView view = result.products().getFirst();
			assertThat(view.id()).isEqualTo(product.getId());
			assertThat(view.productCode()).isEqualTo("PB-01");
			assertThat(view.name()).isEqualTo("Phân hữu cơ");
			assertThat(view.priceVnd()).isEqualTo(95_000L);
			assertThat(view.category()).isEqualTo(ProductCategory.FERTILIZER);
			assertThat(view.saleUnit()).isEqualTo(SaleUnit.BAG);
			assertThat(view.packagingSpec()).isEqualTo("Túi 1 kg");
			assertThat(view.suitablePlantTypes()).containsExactly(PlantType.BONSAI, PlantType.ORCHID);
			assertThat(view.suitablePlantTypesDisplay()).isEqualTo("Bonsai, Hoa lan");
			assertThat(view.carePurposes()).containsExactly(CarePurpose.NUTRITION, CarePurpose.ROOT_FLOWER_BOOST);
			assertThat(view.carePurposesDisplay()).isEqualTo("Bón dinh dưỡng, Kích rễ / Kích hoa");
			assertThat(view.expiryDate()).isEqualTo(expiry);
			assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.VALID);
			assertThat(view.description()).isEqualTo("Bón gốc định kỳ");
			assertThat(view.businessStatus()).isEqualTo(ProductStatus.ACTIVE);
			assertThat(view.stockQuantity()).isEqualTo(9);
			assertThat(view.fieldsLocked()).isTrue();
			assertThat(view.sellable()).isTrue();
			assertThat(view.canAddToCart()).isTrue();
			assertThatThrownBy(() -> result.products().clear()).isInstanceOf(UnsupportedOperationException.class);
			assertThatThrownBy(() -> view.suitablePlantTypes().clear())
					.isInstanceOf(UnsupportedOperationException.class);
			assertThatThrownBy(() -> view.carePurposes().clear()).isInstanceOf(UnsupportedOperationException.class);
		}

		@Test
		void resultKeepsItsProductsWhenTheSourceListChanges() {
			ProductDetailView view = ProductDetailView.from(fertilizer("PB-01", TODAY), 2, TODAY, true);
			List<ProductDetailView> source = new ArrayList<>(List.of(view));
			CatalogSearchResult result = new CatalogSearchResult(source, new CatalogSearchCriteria());

			source.clear();

			assertThat(result.products()).containsExactly(view);
		}
	}

	@Nested
	@DisplayName("Khóa trường khi xem chi tiết theo tồn kho và lịch sử (D4, BR-PRD-07)")
	class DetailInventory {

		private final BonsaiProduct product = fertilizer("PB-01", TODAY);

		@Test
		void positiveStockLocksFieldsWithoutConsultingReceiptsOrOrders() {
			givenDetail(product, Optional.of(stock(product, 7)));

			ProductDetailView view = service.getActiveProductDetail(product.getId());

			assertThat(view.stockQuantity()).isEqualTo(7);
			assertThat(view.fieldsLocked()).isTrue();
			assertThat(view.canAddToCart()).isTrue();
			verifyNoInteractions(stockReceiptRepository);
			verify(catalog, never()).existsInAnyOrder(any());
		}

		@Test
		void receiptLocksFieldsAtZeroStockWithoutConsultingOrders() {
			givenDetail(product, Optional.of(stock(product, 0)));
			when(stockReceiptRepository.existsByProduct(product)).thenReturn(true);

			ProductDetailView view = service.getActiveProductDetail(product.getId());

			assertThat(view.stockQuantity()).isZero();
			assertThat(view.fieldsLocked()).isTrue();
			assertThat(view.canAddToCart()).isFalse();
			verify(catalog, never()).existsInAnyOrder(any());
		}

		@ParameterizedTest
		@ValueSource(booleans = {true, false})
		void orderHistoryDeterminesLockAtZeroStockWithoutReceipts(boolean hasOrder) {
			givenDetail(product, Optional.of(stock(product, 0)));
			when(stockReceiptRepository.existsByProduct(product)).thenReturn(false);
			when(catalog.existsInAnyOrder(product.getId())).thenReturn(hasOrder);

			ProductDetailView view = service.getActiveProductDetail(product.getId());

			assertThat(view.stockQuantity()).isZero();
			assertThat(view.fieldsLocked()).isEqualTo(hasOrder);
			assertThat(view.canAddToCart()).isFalse();
		}

		@Test
		void missingInventoryAndNoHistoryLeaveFieldsEditableButPreventAddingToCart() {
			givenDetail(product, Optional.empty());

			ProductDetailView view = service.getManagedProductDetail(product.getId());

			assertThat(view.stockQuantity()).isZero();
			assertThat(view.fieldsLocked()).isFalse();
			assertThat(view.canAddToCart()).isFalse();
			verify(stockReceiptRepository).existsByProduct(product);
			verify(catalog).existsInAnyOrder(product.getId());
		}
	}

	private void givenActiveProducts(BonsaiProduct... products) {
		when(catalog.findByBusinessStatus(ProductStatus.ACTIVE)).thenReturn(List.of(products));
		when(businessTime.getTime()).thenReturn(TODAY.atStartOfDay());
	}

	private void givenDetail(BonsaiProduct product, Optional<UniqueInventoryItem> item) {
		when(catalog.findById(product.getId())).thenReturn(Optional.of(product));
		when(inventory.findByProductIdentifier(product.getId())).thenReturn(item);
		when(businessTime.getTime()).thenReturn(TODAY.atStartOfDay());
	}

	private static UniqueInventoryItem stock(BonsaiProduct product, int quantity) {
		return new UniqueInventoryItem(product, Quantity.of(quantity));
	}

	private static BonsaiProduct inactive(BonsaiProduct product) {
		product.discontinue();
		return product;
	}

	private static BonsaiProduct fertilizer(String code, LocalDate expiryDate) {
		return new BonsaiProduct(code, "Phân hữu cơ", BonsaiCurrencies.vnd(95_000L),
				ProductCategory.FERTILIZER, SaleUnit.BAG, "Túi 1 kg", EnumSet.of(PlantType.BONSAI, PlantType.ORCHID),
				EnumSet.of(CarePurpose.NUTRITION, CarePurpose.ROOT_FLOWER_BOOST), expiryDate, "Bón gốc định kỳ");
	}

	private static BonsaiProduct soil(String code, LocalDate expiryDate) {
		return new BonsaiProduct(code, "Đất trồng", BonsaiCurrencies.vnd(50_000L), ProductCategory.SOIL,
				SaleUnit.BAG, "Túi 2 kg", Set.of(PlantType.GENERAL), Set.of(CarePurpose.REPOTTING_SOIL),
				expiryDate, null);
	}

	private static BonsaiProduct tool(String code, String name, PlantType plant) {
		return tool(code, name, plant, ProductCategory.PRUNING_TOOL);
	}

	private static BonsaiProduct tool(String code, String name, PlantType plant, ProductCategory category) {
		CarePurpose purpose = category == ProductCategory.WATERING_CAN
				? CarePurpose.WATERING_MISTING : CarePurpose.PRUNING_SHAPING;
		return new BonsaiProduct(code, name, BonsaiCurrencies.vnd(180_000L), category,
				SaleUnit.PIECE, "Cái 20 cm", Set.of(plant), Set.of(purpose), null, null);
	}
}
