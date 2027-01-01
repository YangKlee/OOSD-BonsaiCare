package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.springframework.dao.DataIntegrityViolationException;

import com.oosd.bonsaicare.dto.ProductCreateRequest;
import com.oosd.bonsaicare.dto.ProductDetailView;
import com.oosd.bonsaicare.dto.ProductUpdateRequest;
import com.oosd.bonsaicare.exception.DuplicateProductCodeException;
import com.oosd.bonsaicare.exception.InvalidExpiryDateException;
import com.oosd.bonsaicare.exception.InvalidProductException;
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

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

@ExtendWith(MockitoExtension.class)
class ProductServiceUnitTest {

	private static final LocalDateTime FIXED_NOW = LocalDateTime.of(2026, 12, 22, 10, 30, 0);
	private static final LocalDate TODAY = FIXED_NOW.toLocalDate();

	@Mock
	private BonsaiCatalog catalog;

	@Mock
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Mock
	private StockReceiptRepository stockReceiptRepository;

	@Mock
	private BusinessTime businessTime;

	private ProductService productService;
	private Validator validator;

	@BeforeEach
	void setUp() {
		productService = new ProductService(catalog, inventory, stockReceiptRepository, businessTime);
		lenient().when(businessTime.getTime()).thenReturn(FIXED_NOW);
		lenient().when(catalog.save(any(BonsaiProduct.class))).thenAnswer(inv -> inv.getArgument(0));
		lenient().when(inventory.save(any(UniqueInventoryItem.class))).thenAnswer(inv -> inv.getArgument(0));
		try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
			validator = factory.getValidator();
		}
	}

	// ---- AC-1, TC-PRD-01, TC-PRD-02, TC-PRD-05: Tạo mới hợp lệ & khởi tạo tồn = 0 ----

	@Test
	void createFertilizerNormalizesCodeSavesActiveAndInitializesZeroInventory() {
		ProductCreateRequest request = validFertilizerRequest("  pb_bs-01  ", TODAY.plusMonths(6));
		when(catalog.existsByProductCode("PB_BS-01")).thenReturn(false);

		ProductDetailView view = productService.createProduct(request);

		assertThat(view.productCode()).isEqualTo("PB_BS-01");
		assertThat(view.name()).isEqualTo("Phân hữu cơ vi sinh Nhật Bản");
		assertThat(view.priceVnd()).isEqualTo(120_000L);
		assertThat(view.category()).isEqualTo(ProductCategory.FERTILIZER);
		assertThat(view.saleUnit()).isEqualTo(SaleUnit.BAG);
		assertThat(view.packagingSpec()).isEqualTo("Túi 1 kg");
		assertThat(view.expiryDate()).isEqualTo(TODAY.plusMonths(6));
		assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.VALID);
		assertThat(view.businessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(view.stockQuantity()).isZero();
		assertThat(view.fieldsLocked()).isFalse();
		assertThat(view.sellable()).isTrue();

		ArgumentCaptor<BonsaiProduct> productCaptor = ArgumentCaptor.forClass(BonsaiProduct.class);
		verify(catalog).save(productCaptor.capture());
		assertThat(productCaptor.getValue().getProductCode()).isEqualTo("PB_BS-01");
		assertThat(productCaptor.getValue().getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);

		ArgumentCaptor<UniqueInventoryItem> inventoryCaptor = ArgumentCaptor.forClass(UniqueInventoryItem.class);
		verify(inventory).save(inventoryCaptor.capture());
		assertThat(inventoryCaptor.getValue().getProduct()).isSameAs(productCaptor.getValue());
		assertThat(inventoryCaptor.getValue().getQuantity()).isEqualTo(Quantity.of(0));
	}

	@Test
	void createFertilizerWithExpiryEqualToTodaySucceeds() {
		ProductCreateRequest request = validFertilizerRequest("PB-TODAY", TODAY);
		when(catalog.existsByProductCode("PB-TODAY")).thenReturn(false);

		ProductDetailView view = productService.createProduct(request);

		assertThat(view.expiryDate()).isEqualTo(TODAY);
		assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.VALID);
		assertThat(view.sellable()).isTrue();
	}

	@Test
	void createSoilWithoutExpiryDateSucceedsAsNotApplicable() {
		ProductCreateRequest request = validSoilRequest("dt-akd-01", null);
		when(catalog.existsByProductCode("DT-AKD-01")).thenReturn(false);

		ProductDetailView view = productService.createProduct(request);

		assertThat(view.productCode()).isEqualTo("DT-AKD-01");
		assertThat(view.category()).isEqualTo(ProductCategory.SOIL);
		assertThat(view.expiryDate()).isNull();
		assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		assertThat(view.stockQuantity()).isZero();
		assertThat(view.sellable()).isTrue();
	}

	@Test
	void createSoilWithValidExpiryDateSucceeds() {
		ProductCreateRequest request = validSoilRequest("DT-ORG-01", TODAY.plusDays(1));
		when(catalog.existsByProductCode("DT-ORG-01")).thenReturn(false);

		ProductDetailView view = productService.createProduct(request);

		assertThat(view.expiryDate()).isEqualTo(TODAY.plusDays(1));
		assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.VALID);
	}

	@ParameterizedTest
	@ValueSource(strings = { "WATERING_CAN", "PRUNING_TOOL" })
	void createDurableToolAlwaysForcesExpiryDateNullEvenIfFakeDateSent(ProductCategory category) {
		ProductCreateRequest request = new ProductCreateRequest();
		request.setProductCode("DC-" + category.name().substring(0, 3));
		request.setName("Dụng cụ chăm sóc cây cảnh bền");
		request.setPrice(185_000L);
		request.setCategory(category);
		request.setSaleUnit(SaleUnit.PIECE);
		request.setPackagingSpec("Cái 20 cm");
		request.setSuitablePlantTypes(Set.of(PlantType.GENERAL));
		request.setCarePurposes(Set.of(CarePurpose.PRUNING_SHAPING));
		request.setExpiryDate(LocalDate.of(2099, 12, 31));
		request.setDescription("Dụng cụ bền không áp dụng hạn sử dụng");

		when(catalog.existsByProductCode(request.getProductCode())).thenReturn(false);

		ProductDetailView view = productService.createProduct(request);

		assertThat(view.expiryDate()).isNull();
		assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		assertThat(view.stockQuantity()).isZero();
	}

	// ---- AC-2, D3, BR-PRD-05, BR-PRD-06, TC-PRD-05: Quy tắc hạn sử dụng ----

	@Test
	void createFertilizerWithoutExpiryThrowsInvalidExpiryDateException() {
		ProductCreateRequest request = validFertilizerRequest("PB-NOEXP", null);
		when(catalog.existsByProductCode("PB-NOEXP")).thenReturn(false);

		assertThatThrownBy(() -> productService.createProduct(request))
				.isInstanceOf(InvalidExpiryDateException.class)
				.hasMessageContaining("Phân bón");

		verify(catalog, never()).save(any());
		verify(inventory, never()).save(any());
	}

	@Test
	void createFertilizerWithPastExpiryThrowsInvalidExpiryDateException() {
		ProductCreateRequest request = validFertilizerRequest("PB-PAST", TODAY.minusDays(1));
		when(catalog.existsByProductCode("PB-PAST")).thenReturn(false);

		assertThatThrownBy(() -> productService.createProduct(request))
				.isInstanceOf(InvalidExpiryDateException.class)
				.hasMessageContaining("22/12/2026");

		verify(catalog, never()).save(any());
		verify(inventory, never()).save(any());
	}

	@Test
	void createSoilWithPastExpiryThrowsInvalidExpiryDateException() {
		ProductCreateRequest request = validSoilRequest("DT-PAST", TODAY.minusDays(1));
		when(catalog.existsByProductCode("DT-PAST")).thenReturn(false);

		assertThatThrownBy(() -> productService.createProduct(request))
				.isInstanceOf(InvalidExpiryDateException.class)
				.hasMessageContaining("22/12/2026");

		verify(catalog, never()).save(any());
		verify(inventory, never()).save(any());
	}

	// ---- AC-3, D6, BR-PRD-01..03, TC-PRD-03, TC-PRD-04, TC-PRD-10 ----

	@Test
	void createProductWithDuplicateCodeThrowsDuplicateProductCodeException() {
		ProductCreateRequest request = validFertilizerRequest("  pb-dup  ", TODAY.plusMonths(3));
		when(catalog.existsByProductCode("PB-DUP")).thenReturn(true);

		assertThatThrownBy(() -> productService.createProduct(request))
				.isInstanceOf(DuplicateProductCodeException.class)
				.hasMessageContaining("PB-DUP");

		verify(catalog, never()).save(any());
		verify(inventory, never()).save(any());
	}

	@Test
	void createProductTranslatesDataIntegrityViolationToDuplicateProductCodeException() {
		ProductCreateRequest request = validFertilizerRequest("PB-RACE", TODAY.plusMonths(3));
		when(catalog.existsByProductCode("PB-RACE")).thenReturn(false);
		when(catalog.save(any(BonsaiProduct.class))).thenThrow(new DataIntegrityViolationException("uk_product_code"));

		assertThatThrownBy(() -> productService.createProduct(request))
				.isInstanceOf(DuplicateProductCodeException.class)
				.hasMessageContaining("PB-RACE");

		verify(inventory, never()).save(any());
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = { "   ", "AB", "PB@01", "PB 01", "A123456789012345678901234567890" })
	void createProductRejectsInvalidProductCode(String invalidCode) {
		ProductCreateRequest request = validFertilizerRequest(invalidCode, TODAY.plusMonths(3));

		assertThatThrownBy(() -> productService.createProduct(request))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("productCode");
	}

	@Test
	void createProductRejectsInvalidNamePriceCategorySaleUnitPackagingAndDescription() {
		ProductCreateRequest badName = validFertilizerRequest("PB-01", TODAY.plusMonths(3));
		badName.setName("A");
		assertThatThrownBy(() -> productService.createProduct(badName))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("name");

		ProductCreateRequest tooLongName = validFertilizerRequest("PB-02", TODAY.plusMonths(3));
		tooLongName.setName("X".repeat(151));
		assertThatThrownBy(() -> productService.createProduct(tooLongName))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("name");

		for (Long invalidPrice : new Long[] { null, 0L, -10_000L }) {
			ProductCreateRequest badPrice = validFertilizerRequest("PB-03", TODAY.plusMonths(3));
			badPrice.setPrice(invalidPrice);
			assertThatThrownBy(() -> productService.createProduct(badPrice))
					.isInstanceOf(InvalidProductException.class)
					.extracting("field")
					.isEqualTo("price");
		}

		ProductCreateRequest nullCategory = validFertilizerRequest("PB-04", TODAY.plusMonths(3));
		nullCategory.setCategory(null);
		assertThatThrownBy(() -> productService.createProduct(nullCategory))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("category");

		ProductCreateRequest nullUnit = validFertilizerRequest("PB-05", TODAY.plusMonths(3));
		nullUnit.setSaleUnit(null);
		assertThatThrownBy(() -> productService.createProduct(nullUnit))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("saleUnit");

		ProductCreateRequest badSpec = validFertilizerRequest("PB-06", TODAY.plusMonths(3));
		badSpec.setPackagingSpec("1");
		assertThatThrownBy(() -> productService.createProduct(badSpec))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("packagingSpec");

		ProductCreateRequest tooLongSpec = validFertilizerRequest("PB-07", TODAY.plusMonths(3));
		tooLongSpec.setPackagingSpec("S".repeat(101));
		assertThatThrownBy(() -> productService.createProduct(tooLongSpec))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("packagingSpec");

		ProductCreateRequest tooLongDesc = validFertilizerRequest("PB-08", TODAY.plusMonths(3));
		tooLongDesc.setDescription("D".repeat(501));
		assertThatThrownBy(() -> productService.createProduct(tooLongDesc))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("description");
	}

	@Test
	void createProductRejectsGeneralCombinedWithSpecificPlantTypeAndEmptyOrNullSets() {
		ProductCreateRequest mixedGeneral = validFertilizerRequest("PB-MIX", TODAY.plusMonths(3));
		mixedGeneral.setSuitablePlantTypes(Set.of(PlantType.GENERAL, PlantType.BONSAI));
		assertThatThrownBy(() -> productService.createProduct(mixedGeneral))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("suitablePlantTypes");

		ProductCreateRequest emptyPlants = validFertilizerRequest("PB-EMP1", TODAY.plusMonths(3));
		emptyPlants.setSuitablePlantTypes(Set.of());
		assertThatThrownBy(() -> productService.createProduct(emptyPlants))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("suitablePlantTypes");

		Set<PlantType> plantsWithNull = new LinkedHashSet<>();
		plantsWithNull.add(null);
		ProductCreateRequest nullPlant = validFertilizerRequest("PB-NULL1", TODAY.plusMonths(3));
		nullPlant.setSuitablePlantTypes(plantsWithNull);
		assertThatThrownBy(() -> productService.createProduct(nullPlant))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("suitablePlantTypes");

		ProductCreateRequest emptyPurposes = validFertilizerRequest("PB-EMP2", TODAY.plusMonths(3));
		emptyPurposes.setCarePurposes(Set.of());
		assertThatThrownBy(() -> productService.createProduct(emptyPurposes))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("carePurposes");

		Set<CarePurpose> purposesWithNull = new LinkedHashSet<>();
		purposesWithNull.add(null);
		ProductCreateRequest nullPurpose = validFertilizerRequest("PB-NULL2", TODAY.plusMonths(3));
		nullPurpose.setCarePurposes(purposesWithNull);
		assertThatThrownBy(() -> productService.createProduct(nullPurpose))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("carePurposes");
	}

	@Test
	void createProductAllowsOnlyGeneralPlantType() {
		ProductCreateRequest request = validFertilizerRequest("PB-GEN", TODAY.plusMonths(3));
		request.setSuitablePlantTypes(Set.of(PlantType.GENERAL));
		when(catalog.existsByProductCode("PB-GEN")).thenReturn(false);

		ProductDetailView view = productService.createProduct(request);

		assertThat(view.suitablePlantTypes()).containsExactly(PlantType.GENERAL);
	}

	// ---- AC-4, D4, BR-PRD-01, BR-PRD-07, TC-PRD-06: Cập nhật & Khóa 04 trường ----

	@Test
	void updateProductThrowsNotFoundWhenIdDoesNotExist() {
		ProductIdentifier missingId = ProductIdentifier.of("missing-id");
		when(catalog.findById(missingId)).thenReturn(Optional.empty());

		ProductUpdateRequest request = new ProductUpdateRequest();
		request.setName("Tên mới");
		request.setPrice(100_000L);

		assertThatThrownBy(() -> productService.updateProduct(missingId, request))
				.isInstanceOf(ProductNotFoundException.class);
	}

	@Test
	void updateProductRejectsChangingProductCodeOrSendingBlankCode() {
		BonsaiProduct existing = createFertilizerEntity("PB-01", TODAY.plusMonths(6));
		when(catalog.findById(existing.getId())).thenReturn(Optional.of(existing));

		ProductUpdateRequest changedCode = ProductUpdateRequest.fromEntity(existing);
		changedCode.setProductCode("PB-99");
		assertThatThrownBy(() -> productService.updateProduct(existing.getId(), changedCode))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("productCode");

		ProductUpdateRequest blankCode = ProductUpdateRequest.fromEntity(existing);
		blankCode.setProductCode("   ");
		assertThatThrownBy(() -> productService.updateProduct(existing.getId(), blankCode))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("productCode");

		verify(catalog, never()).save(any());
	}

	@Test
	void updateProductAcceptsNullOrSameProductCodeCaseInsensitive() {
		BonsaiProduct existing = createFertilizerEntity("PB-01", TODAY.plusMonths(6));
		when(catalog.findById(existing.getId())).thenReturn(Optional.of(existing));
		when(catalog.findInventoryItemForUpdate(existing.getId()))
				.thenReturn(Optional.of(new UniqueInventoryItem(existing, Quantity.of(0))));
		when(stockReceiptRepository.existsByProduct(existing)).thenReturn(false);
		when(catalog.existsInAnyOrder(existing.getId())).thenReturn(false);

		ProductUpdateRequest withNullCode = ProductUpdateRequest.fromEntity(existing);
		withNullCode.setProductCode(null);
		withNullCode.setName("Tên cập nhật 1");
		ProductDetailView view1 = productService.updateProduct(existing.getId(), withNullCode);
		assertThat(view1.productCode()).isEqualTo("PB-01");
		assertThat(view1.name()).isEqualTo("Tên cập nhật 1");

		ProductUpdateRequest withLowerCode = ProductUpdateRequest.fromEntity(existing);
		withLowerCode.setProductCode("  pb-01  ");
		withLowerCode.setName("Tên cập nhật 2");
		ProductDetailView view2 = productService.updateProduct(existing.getId(), withLowerCode);
		assertThat(view2.productCode()).isEqualTo("PB-01");
		assertThat(view2.name()).isEqualTo("Tên cập nhật 2");
	}

	@Test
	void isFieldsLockedReflectsStockReceiptAndOrderConditions() {
		BonsaiProduct product = createFertilizerEntity("PB-LCK", TODAY.plusMonths(6));

		when(inventory.findByProductIdentifier(product.getId()))
				.thenReturn(Optional.of(new UniqueInventoryItem(product, Quantity.of(0))));
		when(stockReceiptRepository.existsByProduct(product)).thenReturn(false);
		when(catalog.existsInAnyOrder(product.getId())).thenReturn(false);
		assertThat(productService.isFieldsLocked(product)).isFalse();

		when(inventory.findByProductIdentifier(product.getId()))
				.thenReturn(Optional.of(new UniqueInventoryItem(product, Quantity.of(3))));
		assertThat(productService.isFieldsLocked(product)).isTrue();

		when(inventory.findByProductIdentifier(product.getId()))
				.thenReturn(Optional.of(new UniqueInventoryItem(product, Quantity.of(0))));
		when(stockReceiptRepository.existsByProduct(product)).thenReturn(true);
		assertThat(productService.isFieldsLocked(product)).isTrue();

		when(stockReceiptRepository.existsByProduct(product)).thenReturn(false);
		when(catalog.existsInAnyOrder(product.getId())).thenReturn(true);
		assertThat(productService.isFieldsLocked(product)).isTrue();
	}

	@Test
	void updateUnlockedProductAllowsChangingAllFourSpecialFieldsAndEnforcesExpiryRules() {
		BonsaiProduct existing = createFertilizerEntity("PB-OPEN", TODAY.plusMonths(6));
		when(catalog.findById(existing.getId())).thenReturn(Optional.of(existing));
		when(catalog.findInventoryItemForUpdate(existing.getId()))
				.thenReturn(Optional.of(new UniqueInventoryItem(existing, Quantity.of(0))));
		when(stockReceiptRepository.existsByProduct(existing)).thenReturn(false);
		when(catalog.existsInAnyOrder(existing.getId())).thenReturn(false);

		ProductUpdateRequest invalidExpiry = ProductUpdateRequest.fromEntity(existing);
		invalidExpiry.setExpiryDate(TODAY.minusDays(1));
		assertThatThrownBy(() -> productService.updateProduct(existing.getId(), invalidExpiry))
				.isInstanceOf(InvalidExpiryDateException.class);

		ProductUpdateRequest changeToTool = ProductUpdateRequest.fromEntity(existing);
		changeToTool.setCategory(ProductCategory.PRUNING_TOOL);
		changeToTool.setSaleUnit(SaleUnit.PIECE);
		changeToTool.setPackagingSpec("Cái 20 cm");
		changeToTool.setExpiryDate(LocalDate.of(2099, 12, 31));
		changeToTool.setName("Kéo tỉa bonsai chuyển đổi");
		changeToTool.setPrice(220_000L);

		ProductDetailView view = productService.updateProduct(existing.getId(), changeToTool);

		assertThat(view.category()).isEqualTo(ProductCategory.PRUNING_TOOL);
		assertThat(view.saleUnit()).isEqualTo(SaleUnit.PIECE);
		assertThat(view.packagingSpec()).isEqualTo("Cái 20 cm");
		assertThat(view.expiryDate()).isNull();
		assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		assertThat(view.fieldsLocked()).isFalse();
		assertThat(view.priceVnd()).isEqualTo(220_000L);
	}

	@Test
	void updateLockedProductAllowsNamePriceTagsAndDescriptionEvenWhenFertilizerExpired() {
		LocalDate expiredDate = TODAY.minusDays(10);
		BonsaiProduct existing = createFertilizerEntity("PB-EXP-LCK", expiredDate);
		when(catalog.findById(existing.getId())).thenReturn(Optional.of(existing));
		when(catalog.findInventoryItemForUpdate(existing.getId()))
				.thenReturn(Optional.of(new UniqueInventoryItem(existing, Quantity.of(7))));

		ProductUpdateRequest request = ProductUpdateRequest.fromEntity(existing);
		request.setName("Phân hữu cơ lô cũ (chờ ngừng bán)");
		request.setPrice(135_000L);
		request.setSuitablePlantTypes(Set.of(PlantType.ORCHID));
		request.setCarePurposes(Set.of(CarePurpose.ROOT_FLOWER_BOOST));
		request.setDescription("Đã cập nhật mô tả kiểm kê");

		ProductDetailView view = productService.updateProduct(existing.getId(), request);

		assertThat(view.name()).isEqualTo("Phân hữu cơ lô cũ (chờ ngừng bán)");
		assertThat(view.priceVnd()).isEqualTo(135_000L);
		assertThat(view.suitablePlantTypes()).containsExactly(PlantType.ORCHID);
		assertThat(view.carePurposes()).containsExactly(CarePurpose.ROOT_FLOWER_BOOST);
		assertThat(view.description()).isEqualTo("Đã cập nhật mô tả kiểm kê");
		assertThat(view.expiryDate()).isEqualTo(expiredDate);
		assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.EXPIRED);
		assertThat(view.stockQuantity()).isEqualTo(7);
		assertThat(view.fieldsLocked()).isTrue();
		verify(inventory, never()).save(any());
	}

	@Test
	void updateLockedProductRejectsModificationOfEachLockedField() {
		BonsaiProduct existing = createFertilizerEntity("PB-LOCKED", TODAY.plusMonths(6));
		when(catalog.findById(existing.getId())).thenReturn(Optional.of(existing));
		when(catalog.findInventoryItemForUpdate(existing.getId()))
				.thenReturn(Optional.of(new UniqueInventoryItem(existing, Quantity.of(5))));

		ProductUpdateRequest changeCategory = ProductUpdateRequest.fromEntity(existing);
		changeCategory.setCategory(ProductCategory.SOIL);
		assertThatThrownBy(() -> productService.updateProduct(existing.getId(), changeCategory))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("category");

		ProductUpdateRequest changeUnit = ProductUpdateRequest.fromEntity(existing);
		changeUnit.setSaleUnit(SaleUnit.BOX);
		assertThatThrownBy(() -> productService.updateProduct(existing.getId(), changeUnit))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("saleUnit");

		ProductUpdateRequest changeSpec = ProductUpdateRequest.fromEntity(existing);
		changeSpec.setPackagingSpec("Túi 2 kg");
		assertThatThrownBy(() -> productService.updateProduct(existing.getId(), changeSpec))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("packagingSpec");

		ProductUpdateRequest changeExpiry = ProductUpdateRequest.fromEntity(existing);
		changeExpiry.setExpiryDate(TODAY.plusMonths(9));
		assertThatThrownBy(() -> productService.updateProduct(existing.getId(), changeExpiry))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("expiryDate");

		ProductUpdateRequest nullExpiry = ProductUpdateRequest.fromEntity(existing);
		nullExpiry.setExpiryDate(null);
		assertThatThrownBy(() -> productService.updateProduct(existing.getId(), nullExpiry))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("expiryDate");

		verify(catalog, never()).save(any());
	}

	@Test
	void updateLockedDurableToolRejectsNonNullExpiryDateBeforeNormalization() {
		BonsaiProduct tool = new BonsaiProduct(
				"BT-LCK",
				"Bình tưới vòi dài 1 lít",
				BonsaiCurrencies.vnd(140_000L),
				ProductCategory.WATERING_CAN,
				SaleUnit.PIECE,
				"Cái 1 lít",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.WATERING_MISTING),
				null,
				"Bình inox");
		when(catalog.findById(tool.getId())).thenReturn(Optional.of(tool));
		when(catalog.findInventoryItemForUpdate(tool.getId()))
				.thenReturn(Optional.of(new UniqueInventoryItem(tool, Quantity.of(0))));
		when(stockReceiptRepository.existsByProduct(tool)).thenReturn(false);
		when(catalog.existsInAnyOrder(tool.getId())).thenReturn(true);

		ProductUpdateRequest request = ProductUpdateRequest.fromEntity(tool);
		request.setExpiryDate(LocalDate.of(2099, 12, 31));

		assertThatThrownBy(() -> productService.updateProduct(tool.getId(), request))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("expiryDate");

		verify(catalog, never()).save(any());
	}

	// ---- Bean Validation trên DTO ----

	@Test
	void beanValidationOnCreateAndUpdateRequestsMatchesContract() {
		ProductCreateRequest validCreate = validFertilizerRequest("pb_12-ab", TODAY.plusMonths(1));
		assertThat(validator.validate(validCreate)).isEmpty();

		ProductCreateRequest invalidCreate = new ProductCreateRequest();
		invalidCreate.setProductCode("a!");
		invalidCreate.setName("X");
		invalidCreate.setPrice(0L);
		invalidCreate.setCategory(null);
		invalidCreate.setSaleUnit(null);
		invalidCreate.setPackagingSpec(" ");
		invalidCreate.setSuitablePlantTypes(Set.of());
		invalidCreate.setCarePurposes(Set.of());
		invalidCreate.setDescription("D".repeat(501));

		Set<ConstraintViolation<ProductCreateRequest>> violations = validator.validate(invalidCreate);
		assertThat(violations)
				.extracting(v -> v.getPropertyPath().toString())
				.contains(
						"productCode",
						"name",
						"price",
						"category",
						"saleUnit",
						"packagingSpec",
						"suitablePlantTypes",
						"carePurposes",
						"description");

		ProductUpdateRequest validUpdateWithoutCode = ProductUpdateRequest.fromEntity(
				createFertilizerEntity("PB-UPD", TODAY.plusMonths(1)));
		validUpdateWithoutCode.setProductCode(null);
		assertThat(validator.validate(validUpdateWithoutCode)).isEmpty();
	}

	private static ProductCreateRequest validFertilizerRequest(String code, LocalDate expiryDate) {
		ProductCreateRequest request = new ProductCreateRequest();
		request.setProductCode(code);
		request.setName("  Phân hữu cơ vi sinh Nhật Bản  ");
		request.setPrice(120_000L);
		request.setCategory(ProductCategory.FERTILIZER);
		request.setSaleUnit(SaleUnit.BAG);
		request.setPackagingSpec("  Túi 1 kg  ");
		request.setSuitablePlantTypes(Set.of(PlantType.BONSAI));
		request.setCarePurposes(Set.of(CarePurpose.NUTRITION));
		request.setExpiryDate(expiryDate);
		request.setDescription("  Dùng cho bonsai và cây cảnh  ");
		return request;
	}

	private static ProductCreateRequest validSoilRequest(String code, LocalDate expiryDate) {
		ProductCreateRequest request = new ProductCreateRequest();
		request.setProductCode(code);
		request.setName("Đất Akadama hạt trung");
		request.setPrice(250_000L);
		request.setCategory(ProductCategory.SOIL);
		request.setSaleUnit(SaleUnit.SACK);
		request.setPackagingSpec("Bao 5 lít");
		request.setSuitablePlantTypes(Set.of(PlantType.BONSAI, PlantType.SUCCULENT_CACTUS));
		request.setCarePurposes(Set.of(CarePurpose.REPOTTING_SOIL));
		request.setExpiryDate(expiryDate);
		request.setDescription("Giá thể vô cơ Nhật Bản");
		return request;
	}

	private static BonsaiProduct createFertilizerEntity(String code, LocalDate expiryDate) {
		return new BonsaiProduct(
				code,
				"Phân hữu cơ vi sinh",
				BonsaiCurrencies.vnd(120_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				expiryDate,
				"Phân bón hữu cơ tan chậm");
	}

}
