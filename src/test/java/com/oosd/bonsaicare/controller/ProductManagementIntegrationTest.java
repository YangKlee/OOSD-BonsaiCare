package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.HtmlUtils;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.ExpiryStatus;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;

/**
 * Kiểm thử tích hợp quản trị thêm mới và cập nhật sản phẩm cho US-03
 * ({@code TC-PRD-01..06}, {@code TC-PRD-12}), bao gồm quy tắc hạn sử dụng D3,
 * khóa 04 trường D4, bất biến lịch sử đơn hàng BR-08, phân quyền BR-09 và ngày biên {@code today}
 * theo múi giờ {@code UTC+7} ({@code Asia/Ho_Chi_Minh}).
 *
 * <p>Cố ý không gắn {@code @Transactional} ở mức lớp để kiểm chứng thực tế {@code open-in-view=false}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ProductManagementIntegrationTest {

	private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
	private static final DateTimeFormatter VI_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BonsaiCatalog catalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private StockReceiptRepository stockReceiptRepository;

	@Autowired
	private OrderManagement<BonsaiOrder> orderManagement;

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private BusinessTime businessTime;

	@Autowired
	private TransactionTemplate transactionTemplate;

	@Autowired
	private EntityManager entityManager;

	private final List<OrderIdentifier> createdOrderIds = new ArrayList<>();
	private final List<String> createdUsernames = new ArrayList<>();
	private final Set<String> createdProductCodes = new LinkedHashSet<>();

	@AfterEach
	void tearDown() {
		try {
			transactionTemplate.executeWithoutResult(status -> {
				for (OrderIdentifier orderId : createdOrderIds) {
					orderManagement.get(orderId).ifPresent(orderManagement::delete);
				}
				entityManager.flush();

				for (String username : createdUsernames) {
					userAccountManagement.findByUsername(username).ifPresent(userAccountManagement::delete);
				}
				entityManager.flush();

				for (String code : createdProductCodes) {
					catalog.findByProductCode(code).ifPresent(this::deleteProductWithDependencies);
				}
			});
		} finally {
			createdOrderIds.clear();
			createdUsernames.clear();
			createdProductCodes.clear();
			businessTime.reset();
		}
	}

	private void deleteProductWithDependencies(BonsaiProduct product) {
		List<StockReceipt> receipts = stockReceiptRepository
				.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(product.getProductCode())
				.stream()
				.filter(receipt -> product.getId().equals(receipt.getProduct().getId()))
				.toList();
		if (!receipts.isEmpty()) {
			stockReceiptRepository.deleteAll(receipts);
			entityManager.flush();
		}
		inventory.findByProductIdentifier(product.getId()).ifPresent(item -> {
			inventory.delete(item);
			entityManager.flush();
		});
		catalog.delete(product);
		entityManager.flush();
	}

	/**
	 * TC-PRD-01: Thêm FERTILIZER hạn tương lai và kiểm chứng biên today theo múi giờ UTC+7 -> tồn = 0, ACTIVE.
	 */
	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcPrd01_createFertilizerWithFutureAndTodayUtc7ExpiryInitializesActiveAndZeroStock() throws Exception {
		assertThat(TimeZone.getDefault().getID()).isEqualTo("Asia/Ho_Chi_Minh");
		LocalDate vnToday = LocalDate.now(VN_ZONE);
		LocalDate today = businessTime.getTime().toLocalDate();
		assertThat(today).isEqualTo(vnToday);

		String futureCode = uniqueCode("PB01F");
		LocalDate futureExpiry = today.plusMonths(6);
		MvcResult createResult = mockMvc.perform(post("/products").with(csrf())
						.param("productCode", "  " + futureCode.toLowerCase() + "  ")
						.param("name", "Phân hữu cơ vi sinh Nhật Bản")
						.param("price", "120000")
						.param("category", "FERTILIZER")
						.param("saleUnit", "BAG")
						.param("packagingSpec", "Túi 1 kg")
						.param("suitablePlantTypes", "BONSAI", "ORCHID")
						.param("carePurposes", "NUTRITION", "ROOT_FLOWER_BOOST")
						.param("expiryDate", futureExpiry.toString())
						.param("description", "Phân bón hữu cơ tan chậm"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products"))
				.andExpect(flash().attribute("flashSuccess", containsString(futureCode)))
				.andReturn();

		MvcResult afterCreatePage = mockMvc.perform(get(createResult.getResponse().getRedirectedUrl())
						.session((MockHttpSession) createResult.getRequest().getSession(false))
						.flashAttrs(createResult.getFlashMap()))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/manage"))
				.andReturn();
		assertThat(unescapedBody(afterCreatePage)).contains(
				"bonsai-alert-success",
				"Đã thêm sản phẩm " + futureCode);

		BonsaiProduct futureProduct = catalog.findByProductCode(futureCode).orElseThrow();
		assertThat(futureProduct.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(futureProduct.getPriceVnd()).isEqualTo(120_000L);
		assertThat(futureProduct.getExpiryDate()).isEqualTo(futureExpiry);
		assertThat(futureProduct.getExpiryStatus(today)).isEqualTo(ExpiryStatus.VALID);
		assertThat(futureProduct.isSellableOn(today)).isTrue();
		assertThat(inventory.findByProductIdentifier(futureProduct.getId()).orElseThrow().getQuantity())
				.isEqualTo(Quantity.of(0));

		// Biên hợp lệ: expiryDate == today (UTC+7)
		String todayCode = uniqueCode("PB01T");
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", todayCode)
						.param("name", "Phân bón hết hạn hôm nay")
						.param("price", "85000")
						.param("category", "FERTILIZER")
						.param("saleUnit", "BOX")
						.param("packagingSpec", "Hộp 500 g")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "NUTRITION")
						.param("expiryDate", today.toString()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products"));

		BonsaiProduct todayProduct = catalog.findByProductCode(todayCode).orElseThrow();
		assertThat(todayProduct.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(todayProduct.getExpiryStatus(today)).isEqualTo(ExpiryStatus.VALID);
		assertThat(todayProduct.isSellableOn(today)).isTrue();
		assertThat(todayProduct.getExpiryStatus(today.plusDays(1))).isEqualTo(ExpiryStatus.EXPIRED);
		assertThat(todayProduct.isSellableOn(today.plusDays(1))).isFalse();
		assertThat(inventory.findByProductIdentifier(todayProduct.getId()).orElseThrow().getQuantity())
				.isEqualTo(Quantity.of(0));

		// Dịch chuyển đồng hồ nghiệp vụ sang ngày hôm sau (UTC+7) -> expiryDate = today cũ bị từ chối 400
		String shiftedCode = uniqueCode("PB01S");
		try {
			businessTime.forward(Duration.ofDays(1));
			LocalDate newToday = businessTime.getTime().toLocalDate();
			assertThat(newToday).isEqualTo(today.plusDays(1));

			MvcResult shiftedResult = mockMvc.perform(post("/products").with(csrf())
							.param("productCode", shiftedCode)
							.param("name", "Phân bón qua mốc ngày UTC+7")
							.param("price", "85000")
							.param("category", "FERTILIZER")
							.param("saleUnit", "BOX")
							.param("packagingSpec", "Hộp 500 g")
							.param("suitablePlantTypes", "GENERAL")
							.param("carePurposes", "NUTRITION")
							.param("expiryDate", today.toString()))
					.andExpect(status().isBadRequest())
					.andExpect(view().name("catalog/form"))
					.andReturn();

			assertThat(unescapedBody(shiftedResult)).contains(newToday.format(VI_DATE));
			assertThat(catalog.existsByProductCode(shiftedCode)).isFalse();
		} finally {
			businessTime.reset();
		}
	}

	/**
	 * TC-PRD-02: Thêm WATERING_CAN và PRUNING_TOOL luôn lưu expiryDate = null (cấm gán ngày giả).
	 */
	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcPrd02_createWateringCanAndPruningToolStoresNullExpiryDate() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();

		String wateringCode = uniqueCode("BT02");
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", wateringCode)
						.param("name", "Bình tưới vòi dài inox")
						.param("price", "140000")
						.param("category", "WATERING_CAN")
						.param("saleUnit", "PIECE")
						.param("packagingSpec", "Cái 1 lít")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "WATERING_MISTING")
						.param("expiryDate", ""))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products"));

		BonsaiProduct wateringCan = catalog.findByProductCode(wateringCode).orElseThrow();
		assertThat(wateringCan.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(wateringCan.getExpiryDate()).isNull();
		assertThat(wateringCan.getExpiryStatus(today)).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		assertThat(inventory.findByProductIdentifier(wateringCan.getId()).orElseThrow().getQuantity())
				.isEqualTo(Quantity.of(0));

		String pruningCode = uniqueCode("DC02");
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", pruningCode)
						.param("name", "Kéo tỉa dăm thép carbon")
						.param("price", "195000")
						.param("category", "PRUNING_TOOL")
						.param("saleUnit", "PIECE")
						.param("packagingSpec", "Cái 20 cm")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "PRUNING_SHAPING")
						.param("expiryDate", "2099-12-31"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products"));

		BonsaiProduct pruningTool = catalog.findByProductCode(pruningCode).orElseThrow();
		assertThat(pruningTool.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(pruningTool.getExpiryDate()).isNull();
		assertThat(pruningTool.getExpiryStatus(today)).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		assertThat(inventory.findByProductIdentifier(pruningTool.getId()).orElseThrow().getQuantity())
				.isEqualTo(Quantity.of(0));
	}

	/**
	 * TC-PRD-03: Từ chối mã trùng (khác hoa/thường và trùng mã đang INACTIVE) với HTTP 400 và giữ form.
	 */
	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcPrd03_rejectDuplicateProductCodeCaseInsensitiveAndInactive() throws Exception {
		String activeCode = uniqueCode("ACT03");
		persistProduct(
				activeCode, "Bình tưới đang bán", 120_000L,
				ProductCategory.WATERING_CAN, SaleUnit.PIECE, "Cái 1 lít", null, 0, false);

		MvcResult dupActiveResult = mockMvc.perform(post("/products").with(csrf())
						.param("productCode", "  " + activeCode.toLowerCase() + "  ")
						.param("name", "Tên nhập nháp trùng ACTIVE")
						.param("price", "130000")
						.param("category", "WATERING_CAN")
						.param("saleUnit", "PIECE")
						.param("packagingSpec", "Cái 1,5 lít")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "WATERING_MISTING"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andReturn();

		assertThat(unescapedBody(dupActiveResult)).contains(
				"đã tồn tại",
				"Tên nhập nháp trùng ACTIVE",
				"130000",
				"Cái 1,5 lít");

		String inactiveCode = uniqueCode("INA03");
		BonsaiProduct inactiveProduct = persistProduct(
				inactiveCode, "Kéo tỉa ngừng kinh doanh", 110_000L,
				ProductCategory.PRUNING_TOOL, SaleUnit.PIECE, "Cái 18 cm", null, 0, true);

		MvcResult dupInactiveResult = mockMvc.perform(post("/products").with(csrf())
						.param("productCode", "  " + inactiveCode.toLowerCase() + "  ")
						.param("name", "Tên nhập nháp trùng INACTIVE")
						.param("price", "150000")
						.param("category", "PRUNING_TOOL")
						.param("saleUnit", "PIECE")
						.param("packagingSpec", "Cái 20 cm")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "PRUNING_SHAPING"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andReturn();

		assertThat(unescapedBody(dupInactiveResult)).contains(
				"đã tồn tại",
				"Tên nhập nháp trùng INACTIVE",
				"150000",
				"Cái 20 cm");

		BonsaiProduct reloadedInactive = catalog.findById(inactiveProduct.getId()).orElseThrow();
		assertThat(reloadedInactive.getBusinessStatus()).isEqualTo(ProductStatus.INACTIVE);
		assertThat(reloadedInactive.getName()).isEqualTo("Kéo tỉa ngừng kinh doanh");
	}

	/**
	 * TC-PRD-04: Từ chối giá <= 0 / không nguyên, thiếu trường bắt buộc và chọn GENERAL kèm loại cây cụ thể (D6).
	 */
	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcPrd04_rejectInvalidPriceMissingRequiredFieldsAndGeneralCombined() throws Exception {
		String code = uniqueCode("ERR04");

		for (String badPrice : new String[] { "0", "-50000" }) {
			MvcResult result = mockMvc.perform(post("/products").with(csrf())
							.param("productCode", code)
							.param("name", "Sản phẩm kiểm thử giá")
							.param("price", badPrice)
							.param("category", "SOIL")
							.param("saleUnit", "SACK")
							.param("packagingSpec", "Bao 5 lít")
							.param("suitablePlantTypes", "BONSAI")
							.param("carePurposes", "REPOTTING_SOIL"))
					.andExpect(status().isBadRequest())
					.andExpect(view().name("catalog/form"))
					.andReturn();
			assertThat(unescapedBody(result)).contains(
					"Giá bán phải là số nguyên dương lớn hơn 0 VND",
					"Sản phẩm kiểm thử giá",
					"Bao 5 lít");
		}

		for (String nonIntegerPrice : new String[] { "abc", "120.5" }) {
			MvcResult result = mockMvc.perform(post("/products").with(csrf())
							.param("productCode", code)
							.param("name", "Sản phẩm giá sai định dạng")
							.param("price", nonIntegerPrice)
							.param("category", "SOIL")
							.param("saleUnit", "SACK")
							.param("packagingSpec", "Bao 5 lít")
							.param("suitablePlantTypes", "BONSAI")
							.param("carePurposes", "REPOTTING_SOIL"))
					.andExpect(status().isBadRequest())
					.andExpect(view().name("catalog/form"))
					.andReturn();
			assertThat(unescapedBody(result)).contains(
					"Giá bán phải là số nguyên dương (VND) hợp lệ.",
					"Sản phẩm giá sai định dạng");
		}

		// Thiếu quy cách, loại cây, mục đích, tên, nhóm hàng, đơn vị bán
		MvcResult missingResult = mockMvc.perform(post("/products").with(csrf())
						.param("productCode", code)
						.param("name", "")
						.param("price", "90000")
						.param("category", "")
						.param("saleUnit", "")
						.param("packagingSpec", ""))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andReturn();
		assertThat(unescapedBody(missingResult)).contains(
				"Tên sản phẩm không được để trống",
				"Vui lòng chọn nhóm hàng",
				"Vui lòng chọn đơn vị bán",
				"Quy cách đóng gói không được để trống",
				"Phải chọn ít nhất 01 loại cây phù hợp",
				"Phải chọn ít nhất 01 mục đích chăm sóc");

		// GENERAL kèm loại cây cụ thể (D6)
		MvcResult mixedGeneralResult = mockMvc.perform(post("/products").with(csrf())
						.param("productCode", code)
						.param("name", "Sản phẩm trộn Dùng chung")
						.param("price", "90000")
						.param("category", "SOIL")
						.param("saleUnit", "BAG")
						.param("packagingSpec", "Túi 2 kg")
						.param("suitablePlantTypes", "GENERAL", "BONSAI")
						.param("carePurposes", "REPOTTING_SOIL"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andReturn();
		assertThat(unescapedBody(mixedGeneralResult)).contains(
				"Dùng chung",
				"Sản phẩm trộn Dùng chung",
				"Túi 2 kg");

		assertThat(catalog.existsByProductCode(code)).isFalse();
	}

	/**
	 * TC-PRD-05: Phân biệt hạn sử dụng nhóm FERTILIZER vs SOIL (Akadama) kèm biên today theo UTC+7 (D3).
	 */
	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcPrd05_enforceExpiryDateRulesForFertilizerAndSoilWithUtc7TodayBoundary() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();

		// FERTILIZER thiếu hạn -> 400
		String fertMissingCode = uniqueCode("PB05M");
		MvcResult fertMissingResult = mockMvc.perform(post("/products").with(csrf())
						.param("productCode", fertMissingCode)
						.param("name", "Phân bón thiếu HSD")
						.param("price", "95000")
						.param("category", "FERTILIZER")
						.param("saleUnit", "BOX")
						.param("packagingSpec", "Hộp 500 g")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "NUTRITION")
						.param("expiryDate", ""))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andReturn();
		assertThat(unescapedBody(fertMissingResult)).contains(
				"Phân bón",
				"Phân bón thiếu HSD",
				"95000");
		assertThat(catalog.existsByProductCode(fertMissingCode)).isFalse();

		// FERTILIZER quá khứ (today - 1, UTC+7) -> 400
		String fertPastCode = uniqueCode("PB05P");
		MvcResult fertPastResult = mockMvc.perform(post("/products").with(csrf())
						.param("productCode", fertPastCode)
						.param("name", "Phân bón hạn hôm qua")
						.param("price", "95000")
						.param("category", "FERTILIZER")
						.param("saleUnit", "BOX")
						.param("packagingSpec", "Hộp 500 g")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "NUTRITION")
						.param("expiryDate", today.minusDays(1).toString()))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andReturn();
		assertThat(unescapedBody(fertPastResult)).contains(today.format(VI_DATE));
		assertThat(catalog.existsByProductCode(fertPastCode)).isFalse();

		// SOIL (Akadama) bỏ trống hạn -> lưu thành công với expiryDate = null
		String akadamaCode = uniqueCode("DT05A");
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", akadamaCode)
						.param("name", "Đất Akadama hạt trung")
						.param("price", "250000")
						.param("category", "SOIL")
						.param("saleUnit", "SACK")
						.param("packagingSpec", "Bao 5 lít")
						.param("suitablePlantTypes", "BONSAI", "SUCCULENT_CACTUS")
						.param("carePurposes", "REPOTTING_SOIL")
						.param("expiryDate", ""))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products"));

		BonsaiProduct akadama = catalog.findByProductCode(akadamaCode).orElseThrow();
		assertThat(akadama.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(akadama.getExpiryDate()).isNull();
		assertThat(akadama.getExpiryStatus(today)).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		assertThat(inventory.findByProductIdentifier(akadama.getId()).orElseThrow().getQuantity())
				.isEqualTo(Quantity.of(0));

		// SOIL có hạn == today (biên hợp lệ UTC+7) -> thành công
		String soilTodayCode = uniqueCode("DT05T");
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", soilTodayCode)
						.param("name", "Đất trộn vi sinh biên today")
						.param("price", "110000")
						.param("category", "SOIL")
						.param("saleUnit", "BAG")
						.param("packagingSpec", "Túi 2 kg")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "REPOTTING_SOIL")
						.param("expiryDate", today.toString()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products"));

		BonsaiProduct soilToday = catalog.findByProductCode(soilTodayCode).orElseThrow();
		assertThat(soilToday.getExpiryDate()).isEqualTo(today);
		assertThat(soilToday.getExpiryStatus(today)).isEqualTo(ExpiryStatus.VALID);

		// SOIL có hạn < today (today - 1, UTC+7) -> 400
		String soilPastCode = uniqueCode("DT05P");
		MvcResult soilPastResult = mockMvc.perform(post("/products").with(csrf())
						.param("productCode", soilPastCode)
						.param("name", "Đất trộn vi sinh quá hạn")
						.param("price", "110000")
						.param("category", "SOIL")
						.param("saleUnit", "BAG")
						.param("packagingSpec", "Túi 2 kg")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "REPOTTING_SOIL")
						.param("expiryDate", today.minusDays(1).toString()))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andReturn();
		assertThat(unescapedBody(soilPastResult)).contains(today.format(VI_DATE));
		assertThat(catalog.existsByProductCode(soilPastCode)).isFalse();
	}

	/**
	 * TC-PRD-06: Cập nhật sản phẩm chưa khóa, khóa 04 trường theo cả 3 nhánh (stock > 0, StockReceipt,
	 * BonsaiOrder) và bảo toàn bản chụp lịch sử đơn hàng BR-08.
	 */
	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcPrd06_updateUnlockedAndLockedProductsAndPreserveHistoricalOrderSnapshot() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		LocalDate futureExpiry = today.plusMonths(8);

		// ---- Nhánh A: Sản phẩm chưa khóa (stock == 0, không StockReceipt, không BonsaiOrder) ----
		BonsaiProduct unlocked = persistProduct(
				uniqueCode("UNL06"), "Phân bón chưa khóa", 100_000L,
				ProductCategory.FERTILIZER, SaleUnit.BAG, "Túi 1 kg", futureExpiry, 0, false);

		MvcResult unlockedEditGet = mockMvc.perform(get("/products/{id}/edit", unlocked.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/form"))
				.andReturn();
		assertThat(unescapedBody(unlockedEditGet))
				.contains("name=\"category\"", "name=\"saleUnit\"", "name=\"packagingSpec\"", "name=\"expiryDate\"")
				.doesNotContain("bonsai-form-lock-banner");

		// Biên today - 1 (UTC+7) khi cập nhật SP chưa khóa -> 400
		mockMvc.perform(post("/products/{id}", unlocked.getId()).with(csrf())
						.param("name", "Phân bón sửa hạn quá khứ")
						.param("price", "105000")
						.param("category", "FERTILIZER")
						.param("saleUnit", "BAG")
						.param("packagingSpec", "Túi 1 kg")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "NUTRITION")
						.param("expiryDate", today.minusDays(1).toString()))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"));

		// Cố sửa productCode -> 400
		mockMvc.perform(post("/products/{id}", unlocked.getId()).with(csrf())
						.param("productCode", "HACKED06")
						.param("name", "Phân bón sửa mã")
						.param("price", "105000")
						.param("category", "FERTILIZER")
						.param("saleUnit", "BAG")
						.param("packagingSpec", "Túi 1 kg")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "NUTRITION")
						.param("expiryDate", futureExpiry.toString()))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"));

		// Cập nhật cả 4 trường khi chưa khóa -> thành công 302 /products/{id}
		LocalDate newExpiry = today.plusMonths(12);
		mockMvc.perform(post("/products/{id}", unlocked.getId()).with(csrf())
						.param("name", "Đất trộn cao cấp")
						.param("price", "160000")
						.param("category", "SOIL")
						.param("saleUnit", "SACK")
						.param("packagingSpec", "Bao 5 lít")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "REPOTTING_SOIL")
						.param("expiryDate", newExpiry.toString()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products/" + unlocked.getId()));

		BonsaiProduct updatedUnlocked = catalog.findById(unlocked.getId()).orElseThrow();
		assertThat(updatedUnlocked.getCategory()).isEqualTo(ProductCategory.SOIL);
		assertThat(updatedUnlocked.getSaleUnit()).isEqualTo(SaleUnit.SACK);
		assertThat(updatedUnlocked.getPackagingSpec()).isEqualTo("Bao 5 lít");
		assertThat(updatedUnlocked.getExpiryDate()).isEqualTo(newExpiry);

		// ---- Nhánh B: Khóa do stock > 0 ----
		BonsaiProduct stocked = persistProduct(
				uniqueCode("STK06"), "Phân bón có tồn", 120_000L,
				ProductCategory.FERTILIZER, SaleUnit.BAG, "Túi 1 kg", futureExpiry, 6, false);

		MvcResult stockedEditGet = mockMvc.perform(get("/products/{id}/edit", stocked.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/form"))
				.andReturn();
		assertThat(unescapedBody(stockedEditGet))
				.contains("bonsai-form-lock-banner", stocked.getProductCode(), "6 túi")
				.doesNotContain("name=\"category\"", "name=\"saleUnit\"", "name=\"packagingSpec\"", "name=\"expiryDate\"");

		assertLockedFieldRejected(stocked.getId(), "productCode", "OTHER06");
		assertLockedFieldRejected(stocked.getId(), "category", "SOIL");
		assertLockedFieldRejected(stocked.getId(), "saleUnit", "BOX");
		assertLockedFieldRejected(stocked.getId(), "packagingSpec", "Túi 2 kg");
		assertLockedFieldRejected(stocked.getId(), "expiryDate", today.plusYears(2).toString());
		assertLockedFieldRejected(stocked.getId(), "expiryDate", "");

		mockMvc.perform(post("/products/{id}", stocked.getId()).with(csrf())
						.param("name", "Phân bón có tồn (đổi tên)")
						.param("price", "135000")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "NUTRITION"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products/" + stocked.getId()));

		BonsaiProduct reloadedStocked = catalog.findById(stocked.getId()).orElseThrow();
		assertThat(reloadedStocked.getName()).isEqualTo("Phân bón có tồn (đổi tên)");
		assertThat(reloadedStocked.getPriceVnd()).isEqualTo(135_000L);
		assertThat(inventory.findByProductIdentifier(stocked.getId()).orElseThrow().getQuantity())
				.isEqualTo(Quantity.of(6));

		// ---- Nhánh C: Khóa do StockReceipt khi stock == 0 ----
		BonsaiProduct receipted = persistProduct(
				uniqueCode("RCP06"), "Đất Akadama từng nhập", 220_000L,
				ProductCategory.SOIL, SaleUnit.SACK, "Bao 5 lít", null, 0, false);
		transactionTemplate.executeWithoutResult(status -> {
			BonsaiProduct p = catalog.findById(receipted.getId()).orElseThrow();
			stockReceiptRepository.save(new StockReceipt(p, 5, 0, "manager", LocalDateTime.now(), "Nhập thử D4"));
		});

		assertLockedFieldRejected(receipted.getId(), "category", "FERTILIZER");
		assertLockedFieldRejected(receipted.getId(), "saleUnit", "BAG");
		assertLockedFieldRejected(receipted.getId(), "packagingSpec", "Bao 10 lít");
		assertLockedFieldRejected(receipted.getId(), "expiryDate", futureExpiry.toString());

		// ---- Nhánh D: Khóa do BonsaiOrder khi stock == 0 & Bảo toàn OrderItemSnapshot (BR-08) ----
		BonsaiProduct ordered = persistProduct(
				uniqueCode("ORD06"), "Phân bón đã có đơn gốc", 140_000L,
				ProductCategory.FERTILIZER, SaleUnit.BOX, "Hộp 500 g", futureExpiry, 3, false);
		String username = "staff_" + UUID.randomUUID().toString().substring(0, 6).toLowerCase();
		createdUsernames.add(username);

		BonsaiOrder savedOrder = transactionTemplate.execute(status -> {
			BonsaiProduct p = catalog.findById(ordered.getId()).orElseThrow();
			UserAccount staff = userAccountManagement.create(
					username,
					UnencryptedPassword.of("Secret@12345"),
					username + "@bonsaicare.local",
					Role.of("STAFF"));

			Cart cart = new Cart();
			cart.addOrUpdateItem(p, Quantity.of(3));

			BonsaiOrder o = new BonsaiOrder(
					null,
					staff.getId(),
					staff.getUsername(),
					null,
					null,
					new BonsaiPaymentMethod(PaymentMethodType.CASH, "Tiền mặt tại quầy", "CASH"),
					PaymentStatus.PAID,
					UUID.randomUUID().toString(),
					"method=CASH;received=400000",
					420_000L,
					"TCPRD06",
					"TCPRD06|FIXED_AMOUNT|20000",
					20_000L,
					"Voucher TCPRD06: -20.000 VND");
			cart.addItemsTo(o);
			// Salespoint 11.0.0 Order.getTotal() trả 0 EUR khi danh sách ChargeLine rỗng.
			o.addChargeLine(BonsaiCurrencies.vnd(-20_000L), "Voucher TCPRD06 (-20.000 VND)");
			o.addItemSnapshot(OrderItemSnapshot.fromProduct(p, 3));
			o = orderManagement.save(o);
			createdOrderIds.add(o.getId());
			orderManagement.payOrder(o);
			orderManagement.completeOrder(o);
			return o;
		});

		assertThat(inventory.findByProductIdentifier(ordered.getId()).orElseThrow().getQuantity())
				.isEqualTo(Quantity.of(0));
		assertThat(catalog.existsInAnyOrder(ordered.getId())).isTrue();

		assertLockedFieldRejected(ordered.getId(), "category", "SOIL");
		assertLockedFieldRejected(ordered.getId(), "saleUnit", "BAG");
		assertLockedFieldRejected(ordered.getId(), "packagingSpec", "Hộp 1 kg");
		assertLockedFieldRejected(ordered.getId(), "expiryDate", today.plusYears(2).toString());

		// Sửa tên/giá hợp lệ (không gửi 4 input disabled) -> thành công, tồn kho = 0 và snapshot đơn cũ bất biến
		MvcResult orderedUpdateResult = mockMvc.perform(post("/products/{id}", ordered.getId()).with(csrf())
						.param("name", "Phân bón tên mới sau bán")
						.param("price", "210000")
						.param("suitablePlantTypes", "ORCHID")
						.param("carePurposes", "ROOT_FLOWER_BOOST"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products/" + ordered.getId()))
				.andReturn();

		MvcResult afterOrderedUpdatePage = mockMvc.perform(get(orderedUpdateResult.getResponse().getRedirectedUrl())
						.session((MockHttpSession) orderedUpdateResult.getRequest().getSession(false))
						.flashAttrs(orderedUpdateResult.getFlashMap()))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/detail"))
				.andReturn();
		assertThat(unescapedBody(afterOrderedUpdatePage)).contains(
				"bonsai-alert-success",
				"Đã cập nhật sản phẩm " + ordered.getProductCode(),
				"Phân bón tên mới sau bán");

		BonsaiProduct reloadedOrdered = catalog.findById(ordered.getId()).orElseThrow();
		assertThat(reloadedOrdered.getName()).isEqualTo("Phân bón tên mới sau bán");
		assertThat(reloadedOrdered.getPriceVnd()).isEqualTo(210_000L);
		assertThat(reloadedOrdered.getCategory()).isEqualTo(ProductCategory.FERTILIZER);
		assertThat(reloadedOrdered.getSaleUnit()).isEqualTo(SaleUnit.BOX);
		assertThat(reloadedOrdered.getPackagingSpec()).isEqualTo("Hộp 500 g");
		assertThat(reloadedOrdered.getExpiryDate()).isEqualTo(futureExpiry);
		assertThat(inventory.findByProductIdentifier(ordered.getId()).orElseThrow().getQuantity())
				.isEqualTo(Quantity.of(0));

		transactionTemplate.executeWithoutResult(status -> {
			BonsaiOrder reloadedOrder = orderManagement.get(savedOrder.getId()).orElseThrow();
			assertThat(reloadedOrder.getItemSnapshots()).hasSize(1);
			OrderItemSnapshot snap = reloadedOrder.getItemSnapshots().getFirst();
			assertThat(snap.getProductCode()).isEqualTo(ordered.getProductCode());
			assertThat(snap.getProductName()).isEqualTo("Phân bón đã có đơn gốc");
			assertThat(snap.getPackagingSpec()).isEqualTo("Hộp 500 g");
			assertThat(snap.getSaleUnit()).isEqualTo(SaleUnit.BOX.name());
			assertThat(snap.getUnitPriceAtSale()).isEqualTo(140_000L);
			assertThat(snap.getQuantity()).isEqualTo(3);
			assertThat(snap.getLineTotal()).isEqualTo(420_000L);
		});
	}

	/**
	 * TC-PRD-12 (ẩn danh): Chuyển hướng về trang đăng nhập khi chưa xác thực.
	 */
	@Test
	void tcPrd12_anonymousRedirectedToLoginOnProductsRoutes() throws Exception {
		mockMvc.perform(get("/products/new"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/products/any-id/edit"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	/**
	 * TC-PRD-12 (STAFF thuần): Toàn bộ tuyến /products/** bị chặn HTTP 403 và dữ liệu không đổi.
	 */
	@Test
	@WithMockUser(username = "staff", roles = "STAFF")
	void tcPrd12_staffForbiddenOnAllProductsRoutes() throws Exception {
		assertForbiddenOnAllProductsRoutes();
	}

	/**
	 * TC-PRD-12 (MANAGER + STAFF và CSRF): Tài khoản kiêm nhiệm truy cập hợp lệ; POST thiếu CSRF bị 403.
	 */
	@Test
	@WithMockUser(username = "dual_manager", roles = { "MANAGER", "STAFF" })
	void tcPrd12_dualRoleManagerStaffAllowedAndMissingCsrfRejected() throws Exception {
		String code = uniqueCode("DUAL12");
		mockMvc.perform(get("/products/new")).andExpect(status().isOk());

		// Thiếu _csrf -> 403
		mockMvc.perform(post("/products")
						.param("productCode", code)
						.param("name", "Bình tưới thiếu CSRF")
						.param("price", "120000")
						.param("category", "WATERING_CAN")
						.param("saleUnit", "PIECE")
						.param("packagingSpec", "Cái 1 lít")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "WATERING_MISTING"))
				.andExpect(status().isForbidden());
		assertThat(catalog.existsByProductCode(code)).isFalse();

		// Hợp lệ kèm _csrf -> tạo thành công
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", code)
						.param("name", "Bình tưới kiêm nhiệm")
						.param("price", "120000")
						.param("category", "WATERING_CAN")
						.param("saleUnit", "PIECE")
						.param("packagingSpec", "Cái 1 lít")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "WATERING_MISTING"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products"));

		BonsaiProduct created = catalog.findByProductCode(code).orElseThrow();
		mockMvc.perform(post("/products/{id}", created.getId())
						.param("name", "Sửa thiếu CSRF")
						.param("price", "130000"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/products/{id}", created.getId()).with(csrf())
						.param("name", "Bình tưới kiêm nhiệm cập nhật")
						.param("price", "130000")
						.param("category", "WATERING_CAN")
						.param("saleUnit", "PIECE")
						.param("packagingSpec", "Cái 1 lít")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "WATERING_MISTING"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products/" + created.getId()));
		assertThat(catalog.findById(created.getId()).orElseThrow().getName())
				.isEqualTo("Bình tưới kiêm nhiệm cập nhật");
	}

	/**
	 * Tái hiện đồng thời theo review D4: giao dịch A đang giữ khóa ghi PESSIMISTIC_WRITE khi nhập kho lần đầu
	 * (từ 0 lên 10 túi, đã flush nhưng chưa commit) -> POST sửa quy cách sang 5 kg phải chờ khóa và bị từ chối HTTP 400.
	 */
	@Test
	void d4_postEditPackagingSpecWaitsForFirstRestockLockAndReturns400AfterCommit() throws Exception {
		BonsaiProduct product = persistProduct(
				uniqueCode("D4CONC"), "Đất trộn nhập lần đầu", 150_000L,
				ProductCategory.SOIL, SaleUnit.BAG, "Túi 2 kg", null, 0, false);

		CountDownLatch restockFlushed = new CountDownLatch(1);
		CountDownLatch allowCommit = new CountDownLatch(1);
		CountDownLatch postStarted = new CountDownLatch(1);

		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<?> restockFuture = executor.submit(() -> transactionTemplate.executeWithoutResult(status -> {
				UniqueInventoryItem lockedItem = entityManager.createQuery(
								"SELECT i FROM UniqueInventoryItem i WHERE i.product.id = :productId",
								UniqueInventoryItem.class)
						.setParameter("productId", product.getId())
						.setLockMode(LockModeType.PESSIMISTIC_WRITE)
						.getSingleResult();
				int stockBefore = lockedItem.getQuantity().getAmount().intValueExact();
				lockedItem.increaseQuantity(Quantity.of(10));
				inventory.save(lockedItem);

				BonsaiProduct refProduct = catalog.findById(product.getId()).orElseThrow();
				stockReceiptRepository.save(new StockReceipt(
						refProduct, 10, stockBefore, "manager", LocalDateTime.now(), "Nhập kho lần đầu 10 túi"));
				entityManager.flush();

				restockFlushed.countDown();
				try {
					assertThat(allowCommit.await(5, TimeUnit.SECONDS)).isTrue();
				} catch (InterruptedException ex) {
					Thread.currentThread().interrupt();
					throw new IllegalStateException(ex);
				}
			}));

			assertThat(restockFlushed.await(5, TimeUnit.SECONDS)).isTrue();

			Future<MvcResult> postFuture = executor.submit(() -> {
				postStarted.countDown();
				return mockMvc.perform(post("/products/{id}", product.getId())
								.with(user("manager").roles("MANAGER"))
								.with(csrf())
								.param("name", "Đất trộn nhập lần đầu")
								.param("price", "150000")
								.param("category", "SOIL")
								.param("saleUnit", "BAG")
								.param("packagingSpec", "Túi 5 kg")
								.param("suitablePlantTypes", "BONSAI")
								.param("carePurposes", "NUTRITION"))
						.andReturn();
			});

			assertThat(postStarted.await(5, TimeUnit.SECONDS)).isTrue();
			Thread.sleep(200);
			assertThat(postFuture.isDone())
					.as("POST sửa quy cách phải chờ khóa ghi PESSIMISTIC_WRITE từ giao dịch nhập kho")
					.isFalse();

			allowCommit.countDown();
			restockFuture.get(5, TimeUnit.SECONDS);

			MvcResult postResult = postFuture.get(5, TimeUnit.SECONDS);
			assertThat(postResult.getResponse().getStatus()).isEqualTo(400);
			assertThat(postResult.getModelAndView()).isNotNull();
			assertThat(postResult.getModelAndView().getViewName()).isEqualTo("catalog/form");
			assertThat(unescapedBody(postResult)).contains(
					"bonsai-form-lock-banner",
					"10 túi",
					"Túi 2 kg",
					"không được sửa quy cách đóng gói");

			BonsaiProduct after = catalog.findById(product.getId()).orElseThrow();
			assertThat(after.getPackagingSpec()).isEqualTo("Túi 2 kg");
			assertThat(inventory.findByProductIdentifier(product.getId()).orElseThrow().getQuantity())
					.isEqualTo(Quantity.of(10));
			assertThat(stockReceiptRepository.existsByProduct(after)).isTrue();
		} finally {
			allowCommit.countDown();
			executor.shutdownNow();
		}
	}

	/**
	 * TC-PRD-03 (đồng thời): 4 POST /products cùng product_code chạy song song -> đúng 1 request 302
	 * (theo Location nhận 200 + flashSuccess), 3 request 400 kèm lỗi ở trường productCode và giữ form;
	 * không để DataIntegrityViolationException thoát khỏi controller.
	 */
	@Test
	void tcPrd03_concurrentCreateWithSameProductCodeReturnsOne302AndThree400() throws Exception {
		String sharedCode = uniqueCode("CONC03");
		int threads = 4;
		CyclicBarrier barrier = new CyclicBarrier(threads);
		List<Throwable> uncaughtErrors = new CopyOnWriteArrayList<>();

		record PostAttempt(int index, String name, String price, String spec, MvcResult result) {
		}

		ExecutorService executor = Executors.newFixedThreadPool(threads);
		List<PostAttempt> attempts = new ArrayList<>();
		try {
			List<Future<PostAttempt>> futures = new ArrayList<>();
			for (int i = 0; i < threads; i++) {
				int idx = i;
				String codeVariant = (idx % 2 == 0) ? sharedCode : "  " + sharedCode.toLowerCase() + "  ";
				String name = "Bình tưới đồng thời #" + idx;
				String price = String.valueOf(120_000 + idx * 10_000);
				String spec = "Cái " + (idx + 1) + " lít";

				futures.add(executor.submit(() -> {
					try {
						barrier.await(5, TimeUnit.SECONDS);
						MvcResult result = mockMvc.perform(post("/products")
										.with(user("manager").roles("MANAGER"))
										.with(csrf())
										.param("productCode", codeVariant)
										.param("name", name)
										.param("price", price)
										.param("category", "WATERING_CAN")
										.param("saleUnit", "PIECE")
										.param("packagingSpec", spec)
										.param("suitablePlantTypes", "GENERAL")
										.param("carePurposes", "WATERING_MISTING"))
								.andReturn();
						return new PostAttempt(idx, name, price, spec, result);
					} catch (Throwable ex) {
						uncaughtErrors.add(ex);
						return null;
					}
				}));
			}

			for (Future<PostAttempt> future : futures) {
				PostAttempt attempt = future.get(10, TimeUnit.SECONDS);
				if (attempt != null) {
					attempts.add(attempt);
				}
			}
		} finally {
			executor.shutdownNow();
		}

		assertThat(uncaughtErrors).isEmpty();
		assertThat(attempts).hasSize(threads);

		List<PostAttempt> redirects = attempts.stream()
				.filter(a -> a.result().getResponse().getStatus() == 302)
				.toList();
		List<PostAttempt> badRequests = attempts.stream()
				.filter(a -> a.result().getResponse().getStatus() == 400)
				.toList();

		assertThat(redirects).hasSize(1);
		assertThat(badRequests).hasSize(threads - 1);

		// Follow Location của request thành công -> HTTP 200 + flashSuccess
		MvcResult winner = redirects.getFirst().result();
		assertThat(winner.getResponse().getRedirectedUrl()).isEqualTo("/products");
		MvcResult afterWinnerRedirect = mockMvc.perform(get(winner.getResponse().getRedirectedUrl())
						.with(user("manager").roles("MANAGER"))
						.session((MockHttpSession) winner.getRequest().getSession(false))
						.flashAttrs(winner.getFlashMap()))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/manage"))
				.andReturn();
		assertThat(unescapedBody(afterWinnerRedirect)).contains(
				"bonsai-alert-success",
				"Đã thêm sản phẩm " + sharedCode);

		// 3 request thất bại đều trả 400, lỗi ở productCode và giữ nguyên dữ liệu form đã nhập
		for (PostAttempt failed : badRequests) {
			assertThat(failed.result().getModelAndView()).isNotNull();
			assertThat(failed.result().getModelAndView().getViewName()).isEqualTo("catalog/form");
			String body = unescapedBody(failed.result());
			assertThat(body).contains(
					"id=\"productCode\"",
					"is-invalid",
					"đã tồn tại",
					failed.name(),
					failed.price(),
					failed.spec());
		}

		long matchCount = catalog.findAll().stream()
				.filter(p -> sharedCode.equals(p.getProductCode()))
				.count();
		assertThat(matchCount).isEqualTo(1);
		BonsaiProduct saved = catalog.findByProductCode(sharedCode).orElseThrow();
		assertThat(inventory.findByProductIdentifier(saved.getId()).orElseThrow().getQuantity())
				.isEqualTo(Quantity.of(0));
	}

	private void assertForbiddenOnAllProductsRoutes() throws Exception {
		BonsaiProduct existing = persistProduct(
				uniqueCode("FORB12"), "Sản phẩm gốc", 100_000L,
				ProductCategory.WATERING_CAN, SaleUnit.PIECE, "Cái 1 lít", null, 0, false);
		String newCode = uniqueCode("NO12");

		mockMvc.perform(get("/products/new")).andExpect(status().isForbidden());
		mockMvc.perform(post("/products/new").with(csrf())).andExpect(status().isForbidden());
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", newCode)
						.param("name", "Tạo trái quyền")
						.param("price", "50000")
						.param("category", "WATERING_CAN")
						.param("saleUnit", "PIECE")
						.param("packagingSpec", "Cái 1 lít")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "WATERING_MISTING"))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/products/{id}/edit", existing.getId())).andExpect(status().isForbidden());
		mockMvc.perform(post("/products/{id}/edit", existing.getId()).with(csrf())).andExpect(status().isForbidden());
		mockMvc.perform(post("/products/{id}", existing.getId()).with(csrf())
						.param("name", "Sửa trái quyền")
						.param("price", "999999"))
				.andExpect(status().isForbidden());

		assertThat(catalog.existsByProductCode(newCode)).isFalse();
		assertThat(catalog.findById(existing.getId()).orElseThrow().getName()).isEqualTo("Sản phẩm gốc");
	}

	private void assertLockedFieldRejected(Object productId, String field, String value) throws Exception {
		mockMvc.perform(post("/products/{id}", productId).with(csrf())
						.param("name", "Tên hợp lệ khi thử sửa trường khóa")
						.param("price", "150000")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "NUTRITION")
						.param(field, value))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"));
	}

	private BonsaiProduct persistProduct(
			String code,
			String name,
			long priceVnd,
			ProductCategory category,
			SaleUnit saleUnit,
			String packagingSpec,
			LocalDate expiryDate,
			int initialStock,
			boolean discontinued) {
		return transactionTemplate.execute(status -> {
			BonsaiProduct p = new BonsaiProduct(
					code,
					name,
					BonsaiCurrencies.vnd(priceVnd),
					category,
					saleUnit,
					packagingSpec,
					Set.of(PlantType.BONSAI),
					Set.of(CarePurpose.NUTRITION),
					expiryDate,
					"Sản phẩm kiểm thử TC-PRD");
			if (discontinued) {
				p.discontinue();
			}
			BonsaiProduct saved = catalog.save(p);
			createdProductCodes.add(saved.getProductCode());
			inventory.save(new UniqueInventoryItem(saved, Quantity.of(initialStock)));
			return saved;
		});
	}

	private static String unescapedBody(MvcResult result) throws Exception {
		return HtmlUtils.htmlUnescape(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
	}

	private String uniqueCode(String prefix) {
		String code = prefix + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		createdProductCodes.add(code);
		return code;
	}

}
