package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.hibernate.exception.ConstraintViolationException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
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

/**
 * Kiểm thử đơn vị thuần (JUnit 5 + Mockito) cho logic CRUD sản phẩm trong {@link ProductService}:
 * chuẩn hóa &amp; chống trùng {@code productCode}, khởi tạo tồn kho = 0, quy tắc hạn sử dụng D3
 * theo biên {@code today} / {@code today - 1} ({@code UTC+7}), loại trừ {@link PlantType#GENERAL} (D6)
 * và khóa 04 trường bất biến D4 (US-03 / TASK-25).
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService CRUD Unit Tests (US-03 / TASK-25)")
class ProductServiceCrudTest {

	private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

	/**
	 * 00:30:00 giờ Việt Nam (UTC+7) ngày 22/12/2026 — tương ứng 17:30:00 ngày 21/12/2026 theo UTC,
	 * giúp kiểm chứng rõ ranh giới ngày nghiệp vụ luôn bám theo múi giờ UTC+7.
	 */
	private static final LocalDateTime FIXED_VN_NOW = ZonedDateTime
			.of(2026, 12, 22, 0, 30, 0, 0, VN_ZONE)
			.toLocalDateTime();
	private static final LocalDate TODAY = FIXED_VN_NOW.toLocalDate();

	@Mock
	private BonsaiCatalog catalog;

	@Mock
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Mock
	private StockReceiptRepository stockReceiptRepository;

	@Mock
	private BusinessTime businessTime;

	private ProductService productService;

	@BeforeEach
	void setUp() {
		productService = new ProductService(catalog, inventory, stockReceiptRepository, businessTime);
		lenient().when(businessTime.getTime()).thenReturn(FIXED_VN_NOW);
		lenient().when(catalog.save(any(BonsaiProduct.class))).thenAnswer(inv -> inv.getArgument(0));
		lenient().when(inventory.save(any(UniqueInventoryItem.class))).thenAnswer(inv -> inv.getArgument(0));
	}

	@Nested
	@DisplayName("Tạo sản phẩm, chuẩn hóa mã & khởi tạo tồn kho = 0 (BR-PRD-01..03)")
	class CreateProductAndInventoryInitTests {

		@Test
		@DisplayName("Chuẩn hóa productCode (trim + uppercase), lưu ACTIVE và khởi tạo UniqueInventoryItem tồn = 0 sau khi lưu SP")
		void normalizesCodeSavesActiveAndInitializesZeroInventoryInOrder() {
			ProductCreateRequest request = validFertilizerRequest("  pb_bs-01  ", TODAY.plusMonths(6));
			when(catalog.existsByProductCode("PB_BS-01")).thenReturn(false);

			ProductDetailView view = productService.createProduct(request);

			assertThat(view.productCode()).isEqualTo("PB_BS-01");
			assertThat(view.name()).isEqualTo("Phân hữu cơ vi sinh Nhật Bản");
			assertThat(view.priceVnd()).isEqualTo(120_000L);
			assertThat(view.businessStatus()).isEqualTo(ProductStatus.ACTIVE);
			assertThat(view.stockQuantity()).isZero();
			assertThat(view.fieldsLocked()).isFalse();
			assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.VALID);
			assertThat(view.sellable()).isTrue();

			ArgumentCaptor<BonsaiProduct> productCaptor = ArgumentCaptor.forClass(BonsaiProduct.class);
			ArgumentCaptor<UniqueInventoryItem> inventoryCaptor = ArgumentCaptor.forClass(UniqueInventoryItem.class);

			InOrder order = inOrder(catalog, inventory);
			order.verify(catalog).existsByProductCode("PB_BS-01");
			order.verify(catalog).save(productCaptor.capture());
			order.verify(catalog).flush();
			order.verify(inventory).save(inventoryCaptor.capture());

			BonsaiProduct savedProduct = productCaptor.getValue();
			UniqueInventoryItem savedItem = inventoryCaptor.getValue();
			assertThat(savedProduct.getProductCode()).isEqualTo("PB_BS-01");
			assertThat(savedProduct.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);
			assertThat(savedItem.getProduct()).isSameAs(savedProduct);
			assertThat(savedItem.getQuantity()).isEqualTo(Quantity.of(0));
		}

		@Test
		@DisplayName("Trùng mã sản phẩm (kể cả khác hoa/thường và khoảng trắng thừa) -> DuplicateProductCodeException")
		void rejectsDuplicateCodeNormalizedCaseInsensitive() {
			ProductCreateRequest request = validFertilizerRequest("  pb-dup  ", TODAY.plusMonths(3));
			when(catalog.existsByProductCode("PB-DUP")).thenReturn(true);

			assertThatThrownBy(() -> productService.createProduct(request))
					.isInstanceOf(DuplicateProductCodeException.class)
					.hasMessageContaining("PB-DUP");

			verify(catalog, never()).save(any());
			verify(inventory, never()).save(any());
		}

		@Test
		@DisplayName("DataIntegrityViolationException khi catalog.save (race condition) -> DuplicateProductCodeException")
		void translatesDataIntegrityViolationToDuplicateCodeException() {
			ProductCreateRequest request = validFertilizerRequest("PB-RACE", TODAY.plusMonths(3));
			when(catalog.existsByProductCode("PB-RACE")).thenReturn(false);
			when(catalog.save(any(BonsaiProduct.class))).thenThrow(new DataIntegrityViolationException("uk_product_code"));

			assertThatThrownBy(() -> productService.createProduct(request))
					.isInstanceOf(DuplicateProductCodeException.class)
					.hasMessageContaining("PB-RACE");

			verifyNoInteractions(inventory);
		}

		@Test
		@DisplayName("DataIntegrityViolationException khi catalog.flush (trùng mã đồng thời) -> DuplicateProductCodeException")
		void translatesFlushDataIntegrityViolationToDuplicateCodeException() {
			ProductCreateRequest request = validFertilizerRequest("PB-FLUSH", TODAY.plusMonths(3));
			when(catalog.existsByProductCode("PB-FLUSH")).thenReturn(false);
			SQLException sqlEx = new SQLException(
					"Unique index or primary key violation: UK_PRODUCT_CODE", "23505");
			ConstraintViolationException hibernateEx = new ConstraintViolationException(
					"could not execute statement", sqlEx, "uk_product_code");
			doThrow(new DataIntegrityViolationException("duplicate", hibernateEx)).when(catalog).flush();

			assertThatThrownBy(() -> productService.createProduct(request))
					.isInstanceOf(DuplicateProductCodeException.class)
					.hasMessageContaining("PB-FLUSH");

			verify(inventory, never()).save(any());
		}

		@Test
		@DisplayName("DataIntegrityViolationException không liên quan product_code không bị quy nhầm thành trùng mã")
		void doesNotMisclassifyUnrelatedDataIntegrityViolation() {
			ProductCreateRequest request = validFertilizerRequest("PB-OTHER-DB", TODAY.plusMonths(3));
			when(catalog.existsByProductCode("PB-OTHER-DB")).thenReturn(false);
			doThrow(new DataIntegrityViolationException("NULL not allowed for column PRICE")).when(catalog).flush();

			assertThatThrownBy(() -> productService.createProduct(request))
					.isInstanceOf(DataIntegrityViolationException.class)
					.isNotInstanceOf(DuplicateProductCodeException.class);

			verify(inventory, never()).save(any());
		}

		@ParameterizedTest
		@NullAndEmptySource
		@ValueSource(strings = { "   ", "AB", "PB@01", "PB 01", "A123456789012345678901234567890" })
		@DisplayName("Mã sản phẩm rỗng / sai độ dài / chứa ký tự cấm -> InvalidProductException(productCode)")
		void rejectsInvalidProductCodes(String invalidCode) {
			ProductCreateRequest request = validFertilizerRequest(invalidCode, TODAY.plusMonths(3));

			assertThatThrownBy(() -> productService.createProduct(request))
					.isInstanceOf(InvalidProductException.class)
					.extracting("field")
					.isEqualTo("productCode");

			verify(catalog, never()).save(any());
			verify(inventory, never()).save(any());
		}

		@Test
		@DisplayName("Từ chối dữ liệu không hợp lệ ở các trường bắt buộc và mô tả vượt 500 ký tự")
		void rejectsInvalidCoreFields() {
			ProductCreateRequest badName = validFertilizerRequest("PB-N1", TODAY.plusMonths(3));
			badName.setName("A");
			assertInvalidField(() -> productService.createProduct(badName), "name");

			ProductCreateRequest tooLongName = validFertilizerRequest("PB-N2", TODAY.plusMonths(3));
			tooLongName.setName("N".repeat(151));
			assertInvalidField(() -> productService.createProduct(tooLongName), "name");

			for (Long invalidPrice : new Long[] { null, 0L, -1L }) {
				ProductCreateRequest badPrice = validFertilizerRequest("PB-P1", TODAY.plusMonths(3));
				badPrice.setPrice(invalidPrice);
				assertInvalidField(() -> productService.createProduct(badPrice), "price");
			}

			ProductCreateRequest nullCategory = validFertilizerRequest("PB-C1", TODAY.plusMonths(3));
			nullCategory.setCategory(null);
			assertInvalidField(() -> productService.createProduct(nullCategory), "category");

			ProductCreateRequest nullUnit = validFertilizerRequest("PB-U1", TODAY.plusMonths(3));
			nullUnit.setSaleUnit(null);
			assertInvalidField(() -> productService.createProduct(nullUnit), "saleUnit");

			ProductCreateRequest badSpec = validFertilizerRequest("PB-S1", TODAY.plusMonths(3));
			badSpec.setPackagingSpec("1");
			assertInvalidField(() -> productService.createProduct(badSpec), "packagingSpec");

			ProductCreateRequest tooLongSpec = validFertilizerRequest("PB-S2", TODAY.plusMonths(3));
			tooLongSpec.setPackagingSpec("S".repeat(101));
			assertInvalidField(() -> productService.createProduct(tooLongSpec), "packagingSpec");

			ProductCreateRequest emptyPurposes = validFertilizerRequest("PB-CP", TODAY.plusMonths(3));
			emptyPurposes.setCarePurposes(Set.of());
			assertInvalidField(() -> productService.createProduct(emptyPurposes), "carePurposes");

			ProductCreateRequest tooLongDesc = validFertilizerRequest("PB-D1", TODAY.plusMonths(3));
			tooLongDesc.setDescription("D".repeat(501));
			assertInvalidField(() -> productService.createProduct(tooLongDesc), "description");

			verify(catalog, never()).save(any());
			verify(inventory, never()).save(any());
		}

	}

	@Nested
	@DisplayName("Quy tắc hạn sử dụng D3 theo biên today / today - 1 (UTC+7)")
	class ExpiryDateD3BoundaryTests {

		@Test
		@DisplayName("FERTILIZER: expiryDate == today (22/12/2026 UTC+7) hợp lệ")
		void fertilizerAcceptsExpiryEqualToTodayUtc7() {
			ProductCreateRequest request = validFertilizerRequest("PB-TODAY", TODAY);
			when(catalog.existsByProductCode("PB-TODAY")).thenReturn(false);

			ProductDetailView view = productService.createProduct(request);

			assertThat(view.expiryDate()).isEqualTo(TODAY);
			assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.VALID);
			assertThat(view.sellable()).isTrue();
		}

		@Test
		@DisplayName("FERTILIZER: expiryDate == today.plusDays(1) hợp lệ")
		void fertilizerAcceptsFutureExpiryDate() {
			LocalDate tomorrow = TODAY.plusDays(1);
			ProductCreateRequest request = validFertilizerRequest("PB-TMRW", tomorrow);
			when(catalog.existsByProductCode("PB-TMRW")).thenReturn(false);

			ProductDetailView view = productService.createProduct(request);

			assertThat(view.expiryDate()).isEqualTo(tomorrow);
			assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.VALID);
		}

		@Test
		@DisplayName("FERTILIZER: expiryDate == today.minusDays(1) (21/12/2026) bị chặn InvalidExpiryDateException")
		void fertilizerRejectsYesterdayExpiryUtc7() {
			ProductCreateRequest request = validFertilizerRequest("PB-YEST", TODAY.minusDays(1));
			when(catalog.existsByProductCode("PB-YEST")).thenReturn(false);

			assertThatThrownBy(() -> productService.createProduct(request))
					.isInstanceOf(InvalidExpiryDateException.class)
					.hasMessageContaining("22/12/2026");

			verify(catalog, never()).save(any());
			verify(inventory, never()).save(any());
		}

		@Test
		@DisplayName("FERTILIZER: bỏ trống expiryDate bị chặn InvalidExpiryDateException")
		void fertilizerRejectsNullExpiryDate() {
			ProductCreateRequest request = validFertilizerRequest("PB-NULL", null);
			when(catalog.existsByProductCode("PB-NULL")).thenReturn(false);

			assertThatThrownBy(() -> productService.createProduct(request))
					.isInstanceOf(InvalidExpiryDateException.class)
					.hasMessageContaining("Phân bón");

			verify(catalog, never()).save(any());
			verify(inventory, never()).save(any());
		}

		@Test
		@DisplayName("SOIL (Akadama): bỏ trống expiryDate hợp lệ và lưu null / NOT_APPLICABLE")
		void soilAllowsNullExpiryDate() {
			ProductCreateRequest request = validSoilRequest("DT-AKD", null);
			when(catalog.existsByProductCode("DT-AKD")).thenReturn(false);

			ProductDetailView view = productService.createProduct(request);

			assertThat(view.expiryDate()).isNull();
			assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
			assertThat(view.sellable()).isTrue();
		}

		@Test
		@DisplayName("SOIL: expiryDate == today (UTC+7) hợp lệ")
		void soilAcceptsExpiryEqualToTodayUtc7() {
			ProductCreateRequest request = validSoilRequest("DT-TODAY", TODAY);
			when(catalog.existsByProductCode("DT-TODAY")).thenReturn(false);

			ProductDetailView view = productService.createProduct(request);

			assertThat(view.expiryDate()).isEqualTo(TODAY);
			assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.VALID);
			assertThat(view.sellable()).isTrue();
		}

		@Test
		@DisplayName("SOIL: expiryDate == today.minusDays(1) (UTC+7) bị chặn InvalidExpiryDateException")
		void soilRejectsYesterdayExpiryUtc7() {
			ProductCreateRequest request = validSoilRequest("DT-YEST", TODAY.minusDays(1));
			when(catalog.existsByProductCode("DT-YEST")).thenReturn(false);

			assertThatThrownBy(() -> productService.createProduct(request))
					.isInstanceOf(InvalidExpiryDateException.class)
					.hasMessageContaining("22/12/2026");

			verify(catalog, never()).save(any());
			verify(inventory, never()).save(any());
		}

		@ParameterizedTest
		@EnumSource(value = ProductCategory.class, names = { "WATERING_CAN", "PRUNING_TOOL" })
		@DisplayName("WATERING_CAN / PRUNING_TOOL: luôn ép expiryDate = null kể cả khi gửi 2099-12-31 hoặc ngày quá khứ")
		void durableToolsAlwaysForceExpiryDateToNull(ProductCategory category) {
			for (LocalDate fakeDate : new LocalDate[] { LocalDate.of(2099, 12, 31), TODAY.minusDays(10) }) {
				String code = "DC-" + category.name().substring(0, 3) + (fakeDate.getYear() == 2099 ? "F" : "P");
				ProductCreateRequest request = new ProductCreateRequest();
				request.setProductCode(code);
				request.setName("Dụng cụ chăm sóc cây bền");
				request.setPrice(175_000L);
				request.setCategory(category);
				request.setSaleUnit(SaleUnit.PIECE);
				request.setPackagingSpec("Cái 20 cm");
				request.setSuitablePlantTypes(Set.of(PlantType.GENERAL));
				request.setCarePurposes(Set.of(CarePurpose.PRUNING_SHAPING));
				request.setExpiryDate(fakeDate);

				when(catalog.existsByProductCode(code)).thenReturn(false);

				ProductDetailView view = productService.createProduct(request);

				assertThat(view.expiryDate()).isNull();
				assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
				assertThat(view.sellable()).isTrue();
			}
		}

	}

	@Nested
	@DisplayName("Loại trừ lẫn nhau của PlantType.GENERAL (D6)")
	class GeneralPlantTypeExclusivityTests {

		@Test
		@DisplayName("Cho phép chọn đơn lẻ PlantType.GENERAL khi tạo và cập nhật")
		void allowsGeneralAloneOnCreateAndUpdate() {
			ProductCreateRequest createReq = validSoilRequest("DT-GEN", null);
			createReq.setSuitablePlantTypes(Set.of(PlantType.GENERAL));
			when(catalog.existsByProductCode("DT-GEN")).thenReturn(false);

			ProductDetailView created = productService.createProduct(createReq);
			assertThat(created.suitablePlantTypes()).containsExactly(PlantType.GENERAL);

			BonsaiProduct existing = createFertilizerEntity("PB-GEN", TODAY.plusMonths(4));
			when(catalog.findById(existing.getId())).thenReturn(Optional.of(existing));
			when(catalog.findInventoryItemForUpdate(existing.getId()))
					.thenReturn(Optional.of(new UniqueInventoryItem(existing, Quantity.of(0))));
			when(stockReceiptRepository.existsByProduct(existing)).thenReturn(false);
			when(catalog.existsInAnyOrder(existing.getId())).thenReturn(false);

			ProductUpdateRequest updateReq = ProductUpdateRequest.fromEntity(existing);
			updateReq.setSuitablePlantTypes(Set.of(PlantType.GENERAL));
			ProductDetailView updated = productService.updateProduct(existing.getId(), updateReq);
			assertThat(updated.suitablePlantTypes()).containsExactly(PlantType.GENERAL);
		}

		@ParameterizedTest
		@EnumSource(value = PlantType.class, mode = EnumSource.Mode.EXCLUDE, names = { "GENERAL" })
		@DisplayName("Từ chối GENERAL kết hợp bất kỳ loại cây cụ thể nào trên create và update")
		void rejectsGeneralCombinedWithAnySpecificPlantType(PlantType specificType) {
			ProductCreateRequest createReq = validSoilRequest("DT-MIX", null);
			createReq.setSuitablePlantTypes(Set.of(PlantType.GENERAL, specificType));
			assertInvalidField(() -> productService.createProduct(createReq), "suitablePlantTypes");

			BonsaiProduct existing = createFertilizerEntity("PB-MIX", TODAY.plusMonths(4));
			when(catalog.findById(existing.getId())).thenReturn(Optional.of(existing));

			ProductUpdateRequest updateReq = ProductUpdateRequest.fromEntity(existing);
			updateReq.setSuitablePlantTypes(Set.of(PlantType.GENERAL, specificType));
			assertInvalidField(() -> productService.updateProduct(existing.getId(), updateReq), "suitablePlantTypes");

			verify(catalog, never()).save(any());
		}

		@Test
		@DisplayName("Từ chối tập suitablePlantTypes rỗng hoặc chứa phần tử null")
		void rejectsEmptyOrNullPlantTypes() {
			ProductCreateRequest emptyReq = validSoilRequest("DT-EMP", null);
			emptyReq.setSuitablePlantTypes(Set.of());
			assertInvalidField(() -> productService.createProduct(emptyReq), "suitablePlantTypes");

			Set<PlantType> withNull = new LinkedHashSet<>();
			withNull.add(null);
			ProductCreateRequest nullReq = validSoilRequest("DT-NULL", null);
			nullReq.setSuitablePlantTypes(withNull);
			assertInvalidField(() -> productService.createProduct(nullReq), "suitablePlantTypes");

			verify(catalog, never()).save(any());
		}

	}

	@Nested
	@DisplayName("isFieldsLocked & khóa 04 trường bất biến D4 (BR-PRD-01, BR-PRD-07)")
	class FieldsLockD4AndUpdateTests {

		@Test
		@DisplayName("isFieldsLocked trả false khi chưa có tồn/phiếu nhập/đơn hàng (kể cả inventory Optional.empty)")
		void isFieldsLockedReturnsFalseWhenNoStockReceiptOrOrder() {
			BonsaiProduct product = createFertilizerEntity("PB-FREE", TODAY.plusMonths(5));
			when(inventory.findByProductIdentifier(product.getId())).thenReturn(Optional.empty());
			when(stockReceiptRepository.existsByProduct(product)).thenReturn(false);
			when(catalog.existsInAnyOrder(product.getId())).thenReturn(false);

			assertThat(productService.isFieldsLocked(product)).isFalse();
		}

		@Test
		@DisplayName("isFieldsLocked trả true và đánh giá ngắn mạch theo thứ tự: stock > 0 -> StockReceipt -> BonsaiOrder")
		void isFieldsLockedReturnsTrueWithShortCircuitForEachCondition() {
			BonsaiProduct byStock = createFertilizerEntity("PB-STK", TODAY.plusMonths(5));
			when(inventory.findByProductIdentifier(byStock.getId()))
					.thenReturn(Optional.of(new UniqueInventoryItem(byStock, Quantity.of(2))));
			assertThat(productService.isFieldsLocked(byStock)).isTrue();
			verifyNoInteractions(stockReceiptRepository);
			verify(catalog, never()).existsInAnyOrder(byStock.getId());

			BonsaiProduct byReceipt = createFertilizerEntity("PB-RCP", TODAY.plusMonths(5));
			when(inventory.findByProductIdentifier(byReceipt.getId()))
					.thenReturn(Optional.of(new UniqueInventoryItem(byReceipt, Quantity.of(0))));
			when(stockReceiptRepository.existsByProduct(byReceipt)).thenReturn(true);
			assertThat(productService.isFieldsLocked(byReceipt)).isTrue();
			verify(catalog, never()).existsInAnyOrder(byReceipt.getId());

			BonsaiProduct byOrder = createFertilizerEntity("PB-ORD", TODAY.plusMonths(5));
			when(inventory.findByProductIdentifier(byOrder.getId()))
					.thenReturn(Optional.of(new UniqueInventoryItem(byOrder, Quantity.of(0))));
			when(stockReceiptRepository.existsByProduct(byOrder)).thenReturn(false);
			when(catalog.existsInAnyOrder(byOrder.getId())).thenReturn(true);
			assertThat(productService.isFieldsLocked(byOrder)).isTrue();
		}

		@Test
		@DisplayName("Chưa khóa: cho phép sửa cả 4 trường, ép null khi đổi sang dụng cụ bền, nhưng vẫn kiểm biên HSD UTC+7 và khóa productCode")
		void updateUnlockedProductAllowsAllFourFieldsEnforcesUtc7AndLocksProductCode() {
			BonsaiProduct existing = createFertilizerEntity("PB-UNL", TODAY.plusMonths(6));
			when(catalog.findById(existing.getId())).thenReturn(Optional.of(existing));
			when(catalog.findInventoryItemForUpdate(existing.getId()))
					.thenReturn(Optional.of(new UniqueInventoryItem(existing, Quantity.of(0))));
			when(stockReceiptRepository.existsByProduct(existing)).thenReturn(false);
			when(catalog.existsInAnyOrder(existing.getId())).thenReturn(false);

			ProductUpdateRequest changeCode = ProductUpdateRequest.fromEntity(existing);
			changeCode.setProductCode("PB-OTHER");
			assertInvalidField(() -> productService.updateProduct(existing.getId(), changeCode), "productCode");

			ProductUpdateRequest blankCode = ProductUpdateRequest.fromEntity(existing);
			blankCode.setProductCode("");
			assertInvalidField(() -> productService.updateProduct(existing.getId(), blankCode), "productCode");

			ProductUpdateRequest pastExpiry = ProductUpdateRequest.fromEntity(existing);
			pastExpiry.setExpiryDate(TODAY.minusDays(1));
			assertThatThrownBy(() -> productService.updateProduct(existing.getId(), pastExpiry))
					.isInstanceOf(InvalidExpiryDateException.class)
					.hasMessageContaining("22/12/2026");

			ProductUpdateRequest todayExpiry = ProductUpdateRequest.fromEntity(existing);
			todayExpiry.setExpiryDate(TODAY);
			ProductDetailView updatedToday = productService.updateProduct(existing.getId(), todayExpiry);
			assertThat(updatedToday.expiryDate()).isEqualTo(TODAY);
			assertThat(updatedToday.expiryStatus()).isEqualTo(ExpiryStatus.VALID);

			ProductUpdateRequest toTool = ProductUpdateRequest.fromEntity(existing);
			toTool.setCategory(ProductCategory.WATERING_CAN);
			toTool.setSaleUnit(SaleUnit.PIECE);
			toTool.setPackagingSpec("Cái 1,5 lít");
			toTool.setExpiryDate(LocalDate.of(2099, 12, 31));
			ProductDetailView updatedTool = productService.updateProduct(existing.getId(), toTool);
			assertThat(updatedTool.category()).isEqualTo(ProductCategory.WATERING_CAN);
			assertThat(updatedTool.saleUnit()).isEqualTo(SaleUnit.PIECE);
			assertThat(updatedTool.packagingSpec()).isEqualTo("Cái 1,5 lít");
			assertThat(updatedTool.expiryDate()).isNull();
			assertThat(updatedTool.expiryStatus()).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		}

		@ParameterizedTest
		@ValueSource(strings = { "STOCK", "RECEIPT", "ORDER" })
		@DisplayName("Đã khóa (stock > 0 / StockReceipt / BonsaiOrder): chặn sửa từng trường trong 4 trường khóa & productCode")
		void updateLockedProductBlocksEveryLockedFieldAcrossAllThreeTriggers(String lockReason) {
			BonsaiProduct existing = createFertilizerEntity("PB-LCK-" + lockReason, TODAY.plusMonths(6));
			when(catalog.findById(existing.getId())).thenReturn(Optional.of(existing));

			int stock = "STOCK".equals(lockReason) ? 5 : 0;
			when(catalog.findInventoryItemForUpdate(existing.getId()))
					.thenReturn(Optional.of(new UniqueInventoryItem(existing, Quantity.of(stock))));
			if (!"STOCK".equals(lockReason)) {
				boolean hasReceipt = "RECEIPT".equals(lockReason);
				when(stockReceiptRepository.existsByProduct(existing)).thenReturn(hasReceipt);
				if (!hasReceipt) {
					when(catalog.existsInAnyOrder(existing.getId())).thenReturn(true);
				}
			}

			ProductUpdateRequest badCode = ProductUpdateRequest.fromEntity(existing);
			badCode.setProductCode("PB-HACKED");
			assertInvalidField(() -> productService.updateProduct(existing.getId(), badCode), "productCode");

			ProductUpdateRequest badCategory = ProductUpdateRequest.fromEntity(existing);
			badCategory.setCategory(ProductCategory.SOIL);
			assertInvalidField(() -> productService.updateProduct(existing.getId(), badCategory), "category");

			ProductUpdateRequest badUnit = ProductUpdateRequest.fromEntity(existing);
			badUnit.setSaleUnit(SaleUnit.BOX);
			assertInvalidField(() -> productService.updateProduct(existing.getId(), badUnit), "saleUnit");

			ProductUpdateRequest badSpec = ProductUpdateRequest.fromEntity(existing);
			badSpec.setPackagingSpec("Túi 2 kg");
			assertInvalidField(() -> productService.updateProduct(existing.getId(), badSpec), "packagingSpec");

			ProductUpdateRequest changedExpiry = ProductUpdateRequest.fromEntity(existing);
			changedExpiry.setExpiryDate(TODAY.plusMonths(10));
			assertInvalidField(() -> productService.updateProduct(existing.getId(), changedExpiry), "expiryDate");

			ProductUpdateRequest clearedExpiry = ProductUpdateRequest.fromEntity(existing);
			clearedExpiry.setExpiryDate(null);
			assertInvalidField(() -> productService.updateProduct(existing.getId(), clearedExpiry), "expiryDate");

			verify(catalog, never()).save(any());
			verify(inventory, never()).save(any());
		}

		@Test
		@DisplayName("Đã khóa nhưng chỉ sửa tên, giá, mô tả, loại cây, mục đích: thành công kể cả khi FERTILIZER đã quá hạn và không sửa tồn kho")
		void updateLockedExpiredFertilizerAllowsEditableFieldsAndKeepsStockUntouched() {
			LocalDate expiredDate = TODAY.minusDays(5);
			BonsaiProduct existing = createFertilizerEntity("PB-EXP-LCK", expiredDate);
			when(catalog.findById(existing.getId())).thenReturn(Optional.of(existing));
			when(catalog.findInventoryItemForUpdate(existing.getId()))
					.thenReturn(Optional.of(new UniqueInventoryItem(existing, Quantity.of(9))));

			ProductUpdateRequest request = ProductUpdateRequest.fromEntity(existing);
			request.setName("Phân hữu cơ lô cũ (đang kiểm kê)");
			request.setPrice(145_000L);
			request.setDescription("Cập nhật mô tả kiểm kê");
			request.setSuitablePlantTypes(Set.of(PlantType.ORCHID));
			request.setCarePurposes(Set.of(CarePurpose.ROOT_FLOWER_BOOST));

			ProductDetailView view = productService.updateProduct(existing.getId(), request);

			assertThat(view.name()).isEqualTo("Phân hữu cơ lô cũ (đang kiểm kê)");
			assertThat(view.priceVnd()).isEqualTo(145_000L);
			assertThat(view.description()).isEqualTo("Cập nhật mô tả kiểm kê");
			assertThat(view.expiryDate()).isEqualTo(expiredDate);
			assertThat(view.expiryStatus()).isEqualTo(ExpiryStatus.EXPIRED);
			assertThat(view.stockQuantity()).isEqualTo(9);
			assertThat(view.fieldsLocked()).isTrue();
			verify(catalog).save(existing);
			verify(inventory, never()).save(any());
		}

		@Test
		@DisplayName("Đã khóa trên SOIL/WATERING_CAN có expiryDate = null: chặn gán ngày mới != null")
		void updateLockedNullExpiryProductRejectsSettingExpiryDate() {
			BonsaiProduct soil = new BonsaiProduct(
					"DT-LCK",
					"Đất Akadama hạt trung",
					BonsaiCurrencies.vnd(250_000L),
					ProductCategory.SOIL,
					SaleUnit.SACK,
					"Bao 5 lít",
					Set.of(PlantType.BONSAI),
					Set.of(CarePurpose.REPOTTING_SOIL),
					null,
					"Giá thể vô cơ");
			when(catalog.findById(soil.getId())).thenReturn(Optional.of(soil));
			when(catalog.findInventoryItemForUpdate(soil.getId()))
					.thenReturn(Optional.of(new UniqueInventoryItem(soil, Quantity.of(4))));

			ProductUpdateRequest soilReq = ProductUpdateRequest.fromEntity(soil);
			soilReq.setExpiryDate(TODAY.plusMonths(6));
			assertInvalidField(() -> productService.updateProduct(soil.getId(), soilReq), "expiryDate");

			BonsaiProduct tool = new BonsaiProduct(
					"BT-LCK",
					"Bình tưới inox 1 lít",
					BonsaiCurrencies.vnd(140_000L),
					ProductCategory.WATERING_CAN,
					SaleUnit.PIECE,
					"Cái 1 lít",
					Set.of(PlantType.GENERAL),
					Set.of(CarePurpose.WATERING_MISTING),
					null,
					"Bình tưới");
			when(catalog.findById(tool.getId())).thenReturn(Optional.of(tool));
			when(catalog.findInventoryItemForUpdate(tool.getId()))
					.thenReturn(Optional.of(new UniqueInventoryItem(tool, Quantity.of(0))));
			when(stockReceiptRepository.existsByProduct(tool)).thenReturn(true);

			ProductUpdateRequest toolReq = ProductUpdateRequest.fromEntity(tool);
			toolReq.setExpiryDate(LocalDate.of(2099, 12, 31));
			assertInvalidField(() -> productService.updateProduct(tool.getId(), toolReq), "expiryDate");

			verify(catalog, never()).save(any());
		}

		@Test
		@DisplayName("updateProduct lấy khóa ghi PESSIMISTIC_WRITE trước khi đọc sản phẩm, phiếu nhập và đơn hàng")
		void updateProductAcquiresWriteLockBeforeReadingStateAndHistory() {
			BonsaiProduct existing = createFertilizerEntity("PB-LOCK-ORDER", TODAY.plusMonths(6));
			when(catalog.findInventoryItemForUpdate(existing.getId()))
					.thenReturn(Optional.of(new UniqueInventoryItem(existing, Quantity.of(0))));
			when(catalog.findById(existing.getId())).thenReturn(Optional.of(existing));
			when(stockReceiptRepository.existsByProduct(existing)).thenReturn(false);
			when(catalog.existsInAnyOrder(existing.getId())).thenReturn(false);

			ProductUpdateRequest request = ProductUpdateRequest.fromEntity(existing);
			request.setPackagingSpec("Túi 2 kg");
			productService.updateProduct(existing.getId(), request);

			InOrder order = inOrder(catalog, stockReceiptRepository);
			order.verify(catalog).findInventoryItemForUpdate(existing.getId());
			order.verify(catalog).findById(existing.getId());
			order.verify(stockReceiptRepository).existsByProduct(existing);
			order.verify(catalog).existsInAnyOrder(existing.getId());
			order.verify(catalog).save(existing);
			verify(inventory, never()).findByProductIdentifier(existing.getId());
		}

		@Test
		@DisplayName("searchProductsForManager lọc AND theo từ khóa, nhóm, loại cây (khớp GENERAL), mục đích và trạng thái")
		void searchProductsForManagerFiltersCorrectlyWithGeneralRule() {
			BonsaiProduct activeBonsai = createFertilizerEntity("PB-01", TODAY.plusMonths(6));
			BonsaiProduct inactiveGeneral = new BonsaiProduct(
					"DC-01",
					"Kéo tỉa cành đa năng",
					BonsaiCurrencies.vnd(180_000L),
					ProductCategory.PRUNING_TOOL,
					SaleUnit.PIECE,
					"Cái 20 cm",
					Set.of(PlantType.GENERAL),
					Set.of(CarePurpose.PRUNING_SHAPING),
					null,
					"Dụng cụ");
			inactiveGeneral.discontinue();

			when(catalog.findByBusinessStatus(null)).thenReturn(List.of(inactiveGeneral, activeBonsai));
			when(catalog.findByBusinessStatus(ProductStatus.INACTIVE)).thenReturn(List.of(inactiveGeneral));
			when(catalog.findInventoryItems(any())).thenReturn(List.of(
					new UniqueInventoryItem(activeBonsai, Quantity.of(5)),
					new UniqueInventoryItem(inactiveGeneral, Quantity.of(0))));

			List<ProductDetailView> all = productService.searchProductsForManager(null, null, null, null, null);
			assertThat(all).extracting(ProductDetailView::productCode).containsExactly("DC-01", "PB-01");

			List<ProductDetailView> bonsaiFilter = productService.searchProductsForManager(
					"", null, PlantType.BONSAI, null, null);
			assertThat(bonsaiFilter).extracting(ProductDetailView::productCode).containsExactly("DC-01", "PB-01");

			List<ProductDetailView> onlyGeneral = productService.searchProductsForManager(
					"", null, PlantType.GENERAL, null, null);
			assertThat(onlyGeneral).extracting(ProductDetailView::productCode).containsExactly("DC-01");

			List<ProductDetailView> inactivePruning = productService.searchProductsForManager(
					"kéo", ProductCategory.PRUNING_TOOL, PlantType.ORCHID, CarePurpose.PRUNING_SHAPING,
					ProductStatus.INACTIVE);
			assertThat(inactivePruning).extracting(ProductDetailView::productCode).containsExactly("DC-01");
		}

		@Test
		@DisplayName("updateProduct và getProductDetail với ID không tồn tại -> ProductNotFoundException")
		void throwsProductNotFoundWhenIdMissing() {
			ProductIdentifier missingId = ProductIdentifier.of("missing-id");
			when(catalog.findById(missingId)).thenReturn(Optional.empty());

			assertThatThrownBy(() -> productService.getProductDetail(missingId))
					.isInstanceOf(ProductNotFoundException.class);
			assertThatThrownBy(() -> productService.updateProduct(missingId, new ProductUpdateRequest()))
					.isInstanceOf(ProductNotFoundException.class);
		}

	}

	private static void assertInvalidField(Runnable action, String expectedField) {
		assertThatThrownBy(action::run)
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo(expectedField);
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
		request.setDescription("Dùng cho bonsai và cây cảnh");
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
		request.setSuitablePlantTypes(Set.of(PlantType.BONSAI));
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
