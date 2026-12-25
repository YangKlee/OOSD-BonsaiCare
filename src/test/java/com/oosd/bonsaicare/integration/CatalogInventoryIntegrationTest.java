package com.oosd.bonsaicare.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.dto.CatalogSearchCriteria;
import com.oosd.bonsaicare.dto.CatalogSearchResult;
import com.oosd.bonsaicare.dto.ProductCreateRequest;
import com.oosd.bonsaicare.dto.ProductDetailView;
import com.oosd.bonsaicare.dto.ProductUpdateRequest;
import com.oosd.bonsaicare.exception.InvalidExpiryDateException;
import com.oosd.bonsaicare.exception.InvalidProductException;
import com.oosd.bonsaicare.exception.InventoryRestockException;
import com.oosd.bonsaicare.exception.ProductAlreadyInactiveException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.ExpiryStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;
import com.oosd.bonsaicare.service.InventoryService;
import com.oosd.bonsaicare.service.ProductService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Kiểm thử tích hợp liên phân hệ Danh mục ({@code EX-04}), quy tắc khóa 04 trường ({@code D4}),
 * vòng đời ngừng bán / mở bán lại ({@code BR-PRD-04..08}) và nhập kho ({@code StockReceipt})
 * (TASK-93, US-15).
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CatalogInventoryIntegrationTest {

	@Autowired
	private ProductService productService;

	@Autowired
	private InventoryService inventoryService;

	@Autowired
	private BonsaiCatalog bonsaiCatalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private StockReceiptRepository stockReceiptRepository;

	@Autowired
	private BusinessTime businessTime;

	@PersistenceContext
	private EntityManager entityManager;

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void createProductsEnforcesCategoryExpiryRulesAndInitializesZeroStock() {
		LocalDate today = businessTime.getTime().toLocalDate();
		String suffix = randomSuffix();

		// 1. FERTILIZER thiếu HSD -> bị từ chối
		ProductCreateRequest missingExpiryFert = createRequest(
				"PB-NOEXP-" + suffix, "Phân bón thiếu hạn", 85_000L,
				ProductCategory.FERTILIZER, SaleUnit.BAG, "Túi 1 kg",
				Set.of(PlantType.BONSAI), Set.of(CarePurpose.NUTRITION), null);
		assertThatThrownBy(() -> productService.createProduct(missingExpiryFert))
				.isInstanceOf(InvalidExpiryDateException.class);

		// 2. FERTILIZER hợp lệ -> ACTIVE, tồn kho ban đầu = 0, fieldsLocked = false
		ProductDetailView fertilizer = productService.createProduct(createRequest(
				"PB-OK-" + suffix, "Phân bón kiểm thử", 95_000L,
				ProductCategory.FERTILIZER, SaleUnit.BAG, "Túi 1 kg",
				Set.of(PlantType.BONSAI), Set.of(CarePurpose.NUTRITION), today.plusMonths(6)));
		assertThat(fertilizer.businessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(fertilizer.stockQuantity()).isZero();
		assertThat(fertilizer.fieldsLocked()).isFalse();
		assertThat(fertilizer.expiryStatus()).isEqualTo(ExpiryStatus.VALID);

		// 3. SOIL tùy chọn HSD (null -> NOT_APPLICABLE)
		ProductDetailView inorganicSoil = productService.createProduct(createRequest(
				"DT-NULL-" + suffix, "Đất Akadama vô cơ", 180_000L,
				ProductCategory.SOIL, SaleUnit.SACK, "Bao 5 lít",
				Set.of(PlantType.GENERAL), Set.of(CarePurpose.REPOTTING_SOIL), null));
		assertThat(inorganicSoil.expiryDate()).isNull();
		assertThat(inorganicSoil.expiryStatus()).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		assertThat(inorganicSoil.stockQuantity()).isZero();

		// 4. WATERING_CAN luôn ép expiryDate = null
		ProductDetailView tool = productService.createProduct(createRequest(
				"BT-NULL-" + suffix, "Bình tưới vòi dài", 75_000L,
				ProductCategory.WATERING_CAN, SaleUnit.PIECE, "Cái 1 lít",
				Set.of(PlantType.GENERAL), Set.of(CarePurpose.WATERING_MISTING), today.plusYears(2)));
		assertThat(tool.expiryDate()).isNull();
		assertThat(tool.expiryStatus()).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
	}

	@Test
	@WithMockUser(username = "owner", roles = { "MANAGER", "STAFF" })
	void ex04FilteringCombinesCriteriaWithGeneralMatchingAndActiveScope() {
		LocalDate today = businessTime.getTime().toLocalDate();
		String suffix = randomSuffix();

		ProductDetailView bonsaiOnly = productService.createProduct(createRequest(
				"EX-BS-" + suffix, "Phân chuyên Bonsai " + suffix, 100_000L,
				ProductCategory.FERTILIZER, SaleUnit.BAG, "Túi 500 g",
				Set.of(PlantType.BONSAI), Set.of(CarePurpose.NUTRITION), today.plusMonths(6)));
		ProductDetailView generalActive = productService.createProduct(createRequest(
				"EX-GN-" + suffix, "Phân đa năng " + suffix, 90_000L,
				ProductCategory.FERTILIZER, SaleUnit.BOX, "Hộp 500 g",
				Set.of(PlantType.GENERAL), Set.of(CarePurpose.NUTRITION), today.plusMonths(6)));
		ProductDetailView inactiveMatch = productService.createProduct(createRequest(
				"EX-OFF-" + suffix, "Phân đã ngừng " + suffix, 80_000L,
				ProductCategory.FERTILIZER, SaleUnit.BAG, "Túi 500 g",
				Set.of(PlantType.BONSAI), Set.of(CarePurpose.NUTRITION), today.plusMonths(6)));
		productService.discontinueProduct(inactiveMatch.id());

		// Kênh bán (STAFF): ép chỉ ACTIVE, lọc Bonsai khớp cả BONSAI và GENERAL
		CatalogSearchCriteria counterCriteria = new CatalogSearchCriteria(
				suffix, ProductCategory.FERTILIZER, PlantType.BONSAI, CarePurpose.NUTRITION, ProductStatus.INACTIVE);
		CatalogSearchResult counterResult = productService.searchActiveCatalog(counterCriteria);
		assertThat(counterResult.products())
				.extracting(ProductDetailView::productCode)
				.containsExactlyInAnyOrder(bonsaiOnly.productCode(), generalActive.productCode());

		// Kênh quản lý (MANAGER): lọc đúng INACTIVE
		CatalogSearchCriteria inactiveCriteria = new CatalogSearchCriteria(
				suffix, ProductCategory.FERTILIZER, PlantType.BONSAI, CarePurpose.NUTRITION, ProductStatus.INACTIVE);
		CatalogSearchResult managedResult = productService.searchManagedProducts(inactiveCriteria);
		assertThat(managedResult.products())
				.extracting(ProductDetailView::productCode)
				.containsExactly(inactiveMatch.productCode());
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void d4LockingAndRestockLifecycleEnforceInvariants() {
		LocalDate today = businessTime.getTime().toLocalDate();
		String suffix = randomSuffix();

		// 1. Tạo mới (tồn = 0, chưa lịch sử) -> được phép sửa 4 trường đặc thù trừ productCode
		ProductDetailView created = productService.createProduct(createRequest(
				"LK-" + suffix, "Đất trộn ban đầu", 110_000L,
				ProductCategory.SOIL, SaleUnit.BAG, "Túi 2 kg",
				Set.of(PlantType.INDOOR_PLANT), Set.of(CarePurpose.REPOTTING_SOIL), today.plusMonths(8)));
		assertThat(created.fieldsLocked()).isFalse();

		ProductUpdateRequest editableUpdate = ProductUpdateRequest.fromDetailView(created);
		editableUpdate.setPackagingSpec("Túi 3 kg");
		ProductDetailView updatedBeforeLock = productService.updateProduct(created.id(), editableUpdate);
		assertThat(updatedBeforeLock.packagingSpec()).isEqualTo("Túi 3 kg");

		// 2. Nhập kho -> tăng tồn chính xác kèm StockReceipt và kích hoạt khóa 4 trường D4
		entityManager.flush();
		StockReceipt receipt = inventoryService.restock(created.id(), 20, "Nhập lô đầu kỳ", "manager");
		assertThat(receipt.getQuantity()).isEqualTo(20);
		assertThat(receipt.getStockBefore()).isZero();
		assertThat(receipt.getStockAfter()).isEqualTo(20);
		assertThat(stockReceiptRepository.findByReceiptNumber(receipt.getReceiptNumber())).isPresent();

		ProductDetailView lockedDetail = productService.getManagedProductDetail(created.id());
		assertThat(lockedDetail.stockQuantity()).isEqualTo(20);
		assertThat(lockedDetail.fieldsLocked()).isTrue();

		// Thử sửa mã sản phẩm, nhóm hàng, đơn vị bán, HSD -> bị chặn
		ProductUpdateRequest tamperCode = ProductUpdateRequest.fromDetailView(lockedDetail);
		tamperCode.setProductCode("NEW-CODE-" + suffix);
		assertThatThrownBy(() -> productService.updateProduct(created.id(), tamperCode))
				.isInstanceOf(InvalidProductException.class);

		ProductUpdateRequest tamperCategory = ProductUpdateRequest.fromDetailView(lockedDetail);
		tamperCategory.setCategory(ProductCategory.FERTILIZER);
		assertThatThrownBy(() -> productService.updateProduct(created.id(), tamperCategory))
				.isInstanceOf(InvalidProductException.class);

		ProductUpdateRequest tamperSaleUnit = ProductUpdateRequest.fromDetailView(lockedDetail);
		tamperSaleUnit.setSaleUnit(SaleUnit.SACK);
		assertThatThrownBy(() -> productService.updateProduct(created.id(), tamperSaleUnit))
				.isInstanceOf(InvalidProductException.class);

		ProductUpdateRequest tamperExpiry = ProductUpdateRequest.fromDetailView(lockedDetail);
		tamperExpiry.setExpiryDate(today.plusMonths(12));
		assertThatThrownBy(() -> productService.updateProduct(created.id(), tamperExpiry))
				.isInstanceOf(InvalidProductException.class);

		// Vẫn được sửa tên, giá và mô tả khi đã khóa 4 trường
		ProductUpdateRequest allowedUpdate = ProductUpdateRequest.fromDetailView(lockedDetail);
		allowedUpdate.setName("Đất trộn giá mới");
		allowedUpdate.setPrice(125_000L);
		ProductDetailView afterAllowed = productService.updateProduct(created.id(), allowedUpdate);
		assertThat(afterAllowed.name()).isEqualTo("Đất trộn giá mới");
		assertThat(afterAllowed.priceVnd()).isEqualTo(125_000L);
		assertThat(afterAllowed.stockQuantity()).isEqualTo(20);

		// 3. Ngừng bán -> bảo toàn tồn kho = 20, chặn nhập kho và chặn ngừng bán lặp lại
		ProductDetailView discontinued = productService.discontinueProduct(created.id());
		entityManager.flush();
		assertThat(discontinued.businessStatus()).isEqualTo(ProductStatus.INACTIVE);
		assertThat(discontinued.stockQuantity()).isEqualTo(20);

		assertThatThrownBy(() -> productService.discontinueProduct(created.id()))
				.isInstanceOf(ProductAlreadyInactiveException.class);
		assertThatThrownBy(() -> inventoryService.restock(created.id(), 5, "Nhập khi ngừng bán", "manager"))
				.isInstanceOf(InventoryRestockException.class);

		// 4. Mở bán lại hợp lệ -> ACTIVE, tồn kho giữ nguyên và nhập kho tiếp được
		ProductDetailView reactivated = productService.reactivateProduct(created.id());
		entityManager.flush();
		assertThat(reactivated.businessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(reactivated.stockQuantity()).isEqualTo(20);
		StockReceipt secondReceipt = inventoryService.restock(created.id(), 5, "Nhập bổ sung", "manager");
		assertThat(secondReceipt.getStockBefore()).isEqualTo(20);
		assertThat(secondReceipt.getStockAfter()).isEqualTo(25);

		// 5. Sản phẩm đã hết hạn bị chặn cả mở bán lại lẫn nhập kho
		BonsaiProduct expiredFert = bonsaiCatalog.save(new BonsaiProduct(
				"EXP-" + suffix,
				"Phân bón đã quá hạn",
				BonsaiCurrencies.vnd(70_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				today.minusDays(1),
				"Kiểm thử hết hạn"));
		inventory.save(new UniqueInventoryItem(expiredFert, Quantity.of(3)));
		entityManager.flush();

		assertThatThrownBy(() -> inventoryService.restock(expiredFert.getId(), 5, "Nhập hàng hết hạn", "manager"))
				.isInstanceOf(InventoryRestockException.class);

		productService.discontinueProduct(expiredFert.getId());
		entityManager.flush();
		assertThatThrownBy(() -> productService.reactivateProduct(expiredFert.getId()))
				.isInstanceOf(InvalidExpiryDateException.class);
	}

	private static ProductCreateRequest createRequest(
			String code,
			String name,
			long price,
			ProductCategory category,
			SaleUnit saleUnit,
			String packagingSpec,
			Set<PlantType> plantTypes,
			Set<CarePurpose> purposes,
			LocalDate expiryDate) {
		ProductCreateRequest request = new ProductCreateRequest();
		request.setProductCode(code);
		request.setName(name);
		request.setPrice(price);
		request.setCategory(category);
		request.setSaleUnit(saleUnit);
		request.setPackagingSpec(packagingSpec);
		request.setSuitablePlantTypes(plantTypes);
		request.setCarePurposes(purposes);
		request.setExpiryDate(expiryDate);
		request.setDescription("Dữ liệu kiểm thử tích hợp CatalogInventoryIntegrationTest");
		return request;
	}

	private static String randomSuffix() {
		return UUID.randomUUID().toString().substring(0, 6).toUpperCase();
	}

}
