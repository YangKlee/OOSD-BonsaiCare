package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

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

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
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

import jakarta.persistence.EntityManager;

/**
 * Kiểm thử MockMvc cho US-03 (thêm mới và cập nhật sản phẩm qua {@link ProductController}
 * và {@code catalog/form.html}). Cố ý KHÔNG gắn {@code @Transactional} ở mức lớp để kiểm chứng
 * thực tế {@code spring.jpa.open-in-view=false}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ProductFormWebTests {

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

	// ---- AC-1: GET /products/new & POST /products hợp lệ ----

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void getNewProductFormRendersCatalogFormWithCsrfAndAllEnums() throws Exception {
		mockMvc.perform(get("/products/new"))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/form"))
				.andExpect(content().string(allOf(
						containsString("Thêm sản phẩm"),
						containsString("name=\"_csrf\""),
						containsString("Phân bón"),
						containsString("Đất trồng"),
						containsString("Bình tưới"),
						containsString("Dụng cụ cắt tỉa"),
						containsString("Túi"),
						containsString("Hộp"),
						containsString("Bao"),
						containsString("Cái"),
						containsString("Bộ"),
						containsString("Bonsai"),
						containsString("Dùng chung"),
						containsString("Bón dinh dưỡng"),
						containsString("Phòng trừ sâu bệnh cơ bản"),
						containsString("Sản phẩm mới được mở bán với tồn kho bằng 0. Hãy nhập hàng trước khi bán."))));
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void postCreateFertilizerSoilAndDurableToolFollowExpiryRulesAndInitZeroStock() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		String fertCode = uniqueCode("PB");
		LocalDate futureExpiry = today.plusMonths(9);

		MvcResult createResult = mockMvc.perform(post("/products").with(csrf())
						.param("productCode", "  " + fertCode.toLowerCase() + "  ")
						.param("name", "Phân hữu cơ viên nén")
						.param("price", "80000")
						.param("category", "FERTILIZER")
						.param("saleUnit", "BAG")
						.param("packagingSpec", "Túi 1 kg")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "NUTRITION")
						.param("expiryDate", futureExpiry.toString())
						.param("description", "Phân bón chậm tan"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products"))
				.andExpect(flash().attribute("flashSuccess", containsString(fertCode)))
				.andReturn();

		String createLocation = createResult.getResponse().getRedirectedUrl();
		assertThat(createLocation).isEqualTo("/products");
		MvcResult afterCreatePage = mockMvc.perform(get(createLocation)
						.session((MockHttpSession) createResult.getRequest().getSession(false))
						.flashAttrs(createResult.getFlashMap()))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/manage"))
				.andReturn();
		assertThat(unescapedBody(afterCreatePage)).contains(
				"bonsai-alert-success",
				"Đã thêm sản phẩm " + fertCode,
				"Phân hữu cơ viên nén");

		BonsaiProduct fert = catalog.findByProductCode(fertCode).orElseThrow();
		assertThat(fert.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(fert.getPriceVnd()).isEqualTo(80_000L);
		assertThat(fert.getExpiryDate()).isEqualTo(futureExpiry);
		assertThat(inventory.findByProductIdentifier(fert.getId()).orElseThrow().getQuantity())
				.isEqualTo(Quantity.of(0));

		// SOIL không nhập hạn -> lưu thành công expiryDate = null
		String soilCode = uniqueCode("DT");
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", soilCode)
						.param("name", "Đất Akadama Nhật Bản")
						.param("price", "250000")
						.param("category", "SOIL")
						.param("saleUnit", "SACK")
						.param("packagingSpec", "Bao 5 lít")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "REPOTTING_SOIL")
						.param("expiryDate", ""))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products"));

		BonsaiProduct soil = catalog.findByProductCode(soilCode).orElseThrow();
		assertThat(soil.getExpiryDate()).isNull();
		assertThat(inventory.findByProductIdentifier(soil.getId()).orElseThrow().getQuantity())
				.isEqualTo(Quantity.of(0));

		// PRUNING_TOOL gửi kèm ngày giả 2099-12-31 -> vẫn lưu expiryDate = null
		String toolCode = uniqueCode("DC");
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", toolCode)
						.param("name", "Kéo tỉa cành đa năng")
						.param("price", "180000")
						.param("category", "PRUNING_TOOL")
						.param("saleUnit", "PIECE")
						.param("packagingSpec", "Cái 20 cm")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "PRUNING_SHAPING")
						.param("expiryDate", "2099-12-31"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products"));

		BonsaiProduct tool = catalog.findByProductCode(toolCode).orElseThrow();
		assertThat(tool.getExpiryDate()).isNull();
	}

	// ---- AC-2: Từ chối vi phạm hạn sử dụng, giữ dữ liệu hợp lệ ----

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void postCreateRejectsInvalidExpiryDatesAndRetainsValidFields() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		String fertMissingCode = uniqueCode("PBNO");

		MvcResult fertMissingResult = mockMvc.perform(post("/products").with(csrf())
						.param("productCode", fertMissingCode)
						.param("name", "Phân bón thiếu hạn")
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
				fertMissingCode,
				"Phân bón thiếu hạn",
				"95000",
				"Hộp 500 g",
				"Sản phẩm nhóm Phân bón bắt buộc phải nhập hạn sử dụng");
		assertThat(catalog.existsByProductCode(fertMissingCode)).isFalse();

		String fertPastCode = uniqueCode("PBPA");
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", fertPastCode)
						.param("name", "Phân bón quá hạn")
						.param("price", "95000")
						.param("category", "FERTILIZER")
						.param("saleUnit", "BOX")
						.param("packagingSpec", "Hộp 500 g")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "NUTRITION")
						.param("expiryDate", today.minusDays(1).toString()))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andExpect(content().string(containsString(today.format(VI_DATE))));
		assertThat(catalog.existsByProductCode(fertPastCode)).isFalse();

		String soilPastCode = uniqueCode("DTPA");
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", soilPastCode)
						.param("name", "Đất trộn quá hạn")
						.param("price", "120000")
						.param("category", "SOIL")
						.param("saleUnit", "BAG")
						.param("packagingSpec", "Túi 2 kg")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "REPOTTING_SOIL")
						.param("expiryDate", today.minusDays(1).toString()))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andExpect(content().string(containsString(today.format(VI_DATE))));
		assertThat(catalog.existsByProductCode(soilPastCode)).isFalse();
	}

	// ---- AC-3: Trùng mã (kể cả INACTIVE), giá sai định dạng/<=0, GENERAL kèm loại cây cụ thể ----

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void postCreateRejectsDuplicateCodeEvenWhenInactiveAndRetainsValues() throws Exception {
		String code = uniqueCode("DUP");
		persistProduct(code, "Sản phẩm ngừng bán", 100_000L, ProductCategory.WATERING_CAN, SaleUnit.PIECE,
				"Cái 1 lít", null, 0, true);

		MvcResult dupResult = mockMvc.perform(post("/products").with(csrf())
						.param("productCode", "  " + code.toLowerCase() + "  ")
						.param("name", "Tên sản phẩm mới")
						.param("price", "125000")
						.param("category", "WATERING_CAN")
						.param("saleUnit", "PIECE")
						.param("packagingSpec", "Cái 2 lít")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "WATERING_MISTING"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andReturn();
		assertThat(unescapedBody(dupResult)).contains(
				"đã tồn tại",
				"Tên sản phẩm mới",
				"125000",
				"Cái 2 lít");
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void postCreateRejectsInvalidPriceTypeMismatchMissingFieldsAndMixedGeneral() throws Exception {
		String code = uniqueCode("ERR");

		// Giá thập phân / chữ -> thông báo tiếng Việt từ messages.properties
		MvcResult alphaPriceResult = mockMvc.perform(post("/products").with(csrf())
						.param("productCode", code)
						.param("name", "Sản phẩm test giá chữ")
						.param("price", "abc")
						.param("category", "SOIL")
						.param("saleUnit", "SACK")
						.param("packagingSpec", "Bao 5 lít")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "REPOTTING_SOIL"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andReturn();
		assertThat(unescapedBody(alphaPriceResult)).contains(
				"Giá bán phải là số nguyên dương (VND) hợp lệ.",
				"Sản phẩm test giá chữ");

		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", code)
						.param("name", "Sản phẩm test giá lẻ")
						.param("price", "80.5")
						.param("category", "SOIL")
						.param("saleUnit", "SACK")
						.param("packagingSpec", "Bao 5 lít")
						.param("suitablePlantTypes", "BONSAI")
						.param("carePurposes", "REPOTTING_SOIL"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andExpect(content().string(containsString("Giá bán phải là số nguyên dương (VND) hợp lệ.")));

		// Giá <= 0 và thiếu thuộc tính bắt buộc
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", "x")
						.param("name", "")
						.param("price", "0")
						.param("category", "")
						.param("saleUnit", "")
						.param("packagingSpec", ""))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andExpect(content().string(allOf(
						containsString("Mã sản phẩm phải từ 3 đến 30 ký tự"),
						containsString("Tên sản phẩm không được để trống"),
						containsString("Giá bán phải là số nguyên dương lớn hơn 0 VND"),
						containsString("Vui lòng chọn nhóm hàng"),
						containsString("Vui lòng chọn đơn vị bán"),
						containsString("Quy cách đóng gói không được để trống"),
						containsString("Phải chọn ít nhất 01 loại cây phù hợp"),
						containsString("Phải chọn ít nhất 01 mục đích chăm sóc"))));

		// GENERAL kèm loại cây cụ thể (D6)
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", code)
						.param("name", "Sản phẩm trộn GENERAL")
						.param("price", "90000")
						.param("category", "SOIL")
						.param("saleUnit", "BAG")
						.param("packagingSpec", "Túi 2 kg")
						.param("suitablePlantTypes", "GENERAL", "BONSAI")
						.param("carePurposes", "REPOTTING_SOIL"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andExpect(content().string(containsString("Dùng chung")));
		assertThat(catalog.existsByProductCode(code)).isFalse();
	}

	// ---- AC-4: GET/POST /products/{id}/edit (chưa khóa, đã khóa, disabled fields, 404, BR-08) ----

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void editUnlockedProductAllowsChangingAllFourFieldsAndNotFoundReturns404() throws Exception {
		mockMvc.perform(get("/products/khong-ton-tai/edit"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/products/ /edit"))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/products/khong-ton-tai").with(csrf())
						.param("name", "Không có")
						.param("price", "10000")
						.param("category", "SOIL")
						.param("saleUnit", "BAG")
						.param("packagingSpec", "Túi 1 kg")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "REPOTTING_SOIL"))
				.andExpect(status().isNotFound());

		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct unlocked = persistProduct(
				uniqueCode("OPEN"), "Phân bón chưa khóa", 110_000L,
				ProductCategory.FERTILIZER, SaleUnit.BAG, "Túi 1 kg", today.plusMonths(6), 0, false);

		mockMvc.perform(get("/products/{id}/edit", unlocked.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/form"))
				.andExpect(content().string(allOf(
						containsString("Chỉnh sửa sản phẩm"),
						containsString(unlocked.getProductCode()),
						containsString("Mã sản phẩm luôn bị khóa bất biến"),
						containsString("name=\"category\""),
						containsString("name=\"saleUnit\""),
						containsString("name=\"packagingSpec\""),
						containsString("name=\"expiryDate\""),
						not(containsString("bonsai-form-lock-banner")))));

		MvcResult updateUnlockedResult = mockMvc.perform(post("/products/{id}", unlocked.getId()).with(csrf())
						.param("name", "Bình tưới đã chuyển đổi")
						.param("price", "175000")
						.param("category", "WATERING_CAN")
						.param("saleUnit", "PIECE")
						.param("packagingSpec", "Cái 1,5 lít")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "WATERING_MISTING")
						.param("expiryDate", "2099-12-31"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products/" + unlocked.getId()))
				.andReturn();

		String updateUnlockedLocation = updateUnlockedResult.getResponse().getRedirectedUrl();
		assertThat(updateUnlockedLocation).isEqualTo("/products/" + unlocked.getId());
		MvcResult afterUpdateUnlockedPage = mockMvc.perform(get(updateUnlockedLocation)
						.session((MockHttpSession) updateUnlockedResult.getRequest().getSession(false))
						.flashAttrs(updateUnlockedResult.getFlashMap()))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/detail"))
				.andReturn();
		assertThat(unescapedBody(afterUpdateUnlockedPage)).contains(
				"bonsai-alert-success",
				"Đã cập nhật sản phẩm " + unlocked.getProductCode(),
				"Bình tưới đã chuyển đổi",
				"175.000 đ",
				"Chưa khóa");

		BonsaiProduct reloaded = catalog.findById(unlocked.getId()).orElseThrow();
		assertThat(reloaded.getName()).isEqualTo("Bình tưới đã chuyển đổi");
		assertThat(reloaded.getPriceVnd()).isEqualTo(175_000L);
		assertThat(reloaded.getCategory()).isEqualTo(ProductCategory.WATERING_CAN);
		assertThat(reloaded.getSaleUnit()).isEqualTo(SaleUnit.PIECE);
		assertThat(reloaded.getPackagingSpec()).isEqualTo("Cái 1,5 lít");
		assertThat(reloaded.getExpiryDate()).isNull();
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void editLockedProductDisablesFourFieldsPreservesValuesOnSubmitAndRejectsTamperingAndKeepsOrderSnapshot()
			throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		LocalDate expiry = today.plusMonths(8);
		BonsaiProduct product = persistProduct(
				uniqueCode("LCK"), "Phân hữu cơ gốc", 120_000L,
				ProductCategory.FERTILIZER, SaleUnit.BAG, "Túi 1 kg", expiry, 5, false);

		String username = "staff_" + UUID.randomUUID().toString().substring(0, 6).toLowerCase();
		createdUsernames.add(username);
		BonsaiOrder order = transactionTemplate.execute(status -> {
			BonsaiProduct p = catalog.findById(product.getId()).orElseThrow();
			UserAccount account = userAccountManagement.create(
					username,
					UnencryptedPassword.of("Secret@12345"),
					username + "@bonsaicare.local",
					Role.of("STAFF"));

			Cart cart = new Cart();
			cart.addOrUpdateItem(p, Quantity.of(2));

			BonsaiOrder o = new BonsaiOrder(
					null,
					account.getId(),
					account.getUsername(),
					null,
					null,
					new BonsaiPaymentMethod(PaymentMethodType.CASH, "Tiền mặt tại quầy", "CASH"),
					PaymentStatus.PAID,
					UUID.randomUUID().toString(),
					"method=CASH;received=240000",
					240_000L,
					"TEST20K",
					"TEST20K|FIXED_AMOUNT|20000",
					20_000L,
					"Voucher TEST20K: -20.000 VND");
			cart.addItemsTo(o);
			// Salespoint 11.0.0 Order.getTotal() trả 0 EUR khi danh sách ChargeLine rỗng.
			o.addChargeLine(BonsaiCurrencies.vnd(-20_000L), "Voucher TEST20K (-20.000 VND)");
			o.addItemSnapshot(OrderItemSnapshot.fromProduct(p, 2));
			o = orderManagement.save(o);
			createdOrderIds.add(o.getId());
			orderManagement.payOrder(o);
			orderManagement.completeOrder(o);
			return o;
		});

		// GET edit hiển thị banner khóa và không gắn attribute name cho 4 trường khóa
		mockMvc.perform(get("/products/{id}/edit", product.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/form"))
				.andExpect(content().string(allOf(
						containsString("bonsai-form-lock-banner"),
						containsString("đã được khóa bất biến"),
						containsString(product.getProductCode()),
						containsString("Phân bón"),
						containsString("Túi"),
						containsString("Túi 1 kg"),
						containsString(expiry.format(VI_DATE)),
						containsString("3 túi"),
						not(containsString("name=\"category\"")),
						not(containsString("name=\"saleUnit\"")),
						not(containsString("name=\"packagingSpec\"")),
						not(containsString("name=\"expiryDate\"")))));

		// POST hợp lệ giống trình duyệt thật (KHÔNG gửi 4 trường disabled) -> server tự giữ giá trị cũ từ DB
		MvcResult lockedUpdateResult = mockMvc.perform(post("/products/{id}", product.getId()).with(csrf())
						.param("name", "Phân hữu cơ tên mới")
						.param("price", "150000")
						.param("suitablePlantTypes", "ORCHID")
						.param("carePurposes", "ROOT_FLOWER_BOOST")
						.param("description", "Cập nhật khi đã khóa"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products/" + product.getId()))
				.andExpect(flash().attribute("flashSuccess", containsString(product.getProductCode())))
				.andReturn();

		MvcResult afterLockedUpdatePage = mockMvc.perform(get(lockedUpdateResult.getResponse().getRedirectedUrl())
						.session((MockHttpSession) lockedUpdateResult.getRequest().getSession(false))
						.flashAttrs(lockedUpdateResult.getFlashMap()))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/detail"))
				.andReturn();
		assertThat(unescapedBody(afterLockedUpdatePage)).contains(
				"bonsai-alert-success",
				"Đã cập nhật sản phẩm " + product.getProductCode(),
				"Phân hữu cơ tên mới",
				"Đã khóa bất biến",
				"3 túi");

		BonsaiProduct afterValidEdit = catalog.findById(product.getId()).orElseThrow();
		assertThat(afterValidEdit.getName()).isEqualTo("Phân hữu cơ tên mới");
		assertThat(afterValidEdit.getPriceVnd()).isEqualTo(150_000L);
		assertThat(afterValidEdit.getCategory()).isEqualTo(ProductCategory.FERTILIZER);
		assertThat(afterValidEdit.getSaleUnit()).isEqualTo(SaleUnit.BAG);
		assertThat(afterValidEdit.getPackagingSpec()).isEqualTo("Túi 1 kg");
		assertThat(afterValidEdit.getExpiryDate()).isEqualTo(expiry);
		assertThat(inventory.findByProductIdentifier(product.getId()).orElseThrow().getQuantity())
				.isEqualTo(Quantity.of(3));

		// Kiểm chứng BR-08: OrderItemSnapshot đơn cũ không đổi
		transactionTemplate.executeWithoutResult(status -> {
			BonsaiOrder reloadedOrder = orderManagement.get(order.getId()).orElseThrow();
			assertThat(reloadedOrder.getItemSnapshots()).hasSize(1);
			OrderItemSnapshot snap = reloadedOrder.getItemSnapshots().getFirst();
			assertThat(snap.getProductName()).isEqualTo("Phân hữu cơ gốc");
			assertThat(snap.getUnitPriceAtSale()).isEqualTo(120_000L);
			assertThat(snap.getLineTotal()).isEqualTo(240_000L);
		});

		// Lỗi ở trường editable (price=0) khi fieldsLocked=true vẫn giữ đủ hiển thị 4 trường khóa & productCode
		MvcResult lockedErrorResult = mockMvc.perform(post("/products/{id}", product.getId()).with(csrf())
						.param("name", "Tên nháp khi lỗi giá")
						.param("price", "0")
						.param("suitablePlantTypes", "ORCHID")
						.param("carePurposes", "ROOT_FLOWER_BOOST"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andReturn();
		assertThat(unescapedBody(lockedErrorResult)).contains(
				"Tên nháp khi lỗi giá",
				"Giá bán phải là số nguyên dương lớn hơn 0 VND",
				product.getProductCode(),
				"Phân bón",
				"Túi 1 kg",
				expiry.format(VI_DATE),
				"bonsai-form-lock-banner");

		// Cố tình gửi giả mạo từng trường khóa -> tất cả đều HTTP 400 và không đổi DB
		assertTamperingRejected(product.getId(), "productCode", "HACKED");
		assertTamperingRejected(product.getId(), "category", "SOIL");
		assertTamperingRejected(product.getId(), "saleUnit", "BOX");
		assertTamperingRejected(product.getId(), "packagingSpec", "Túi 5 kg");
		assertTamperingRejected(product.getId(), "expiryDate", today.plusYears(2).toString());
		assertTamperingRejected(product.getId(), "expiryDate", "");

		BonsaiProduct unchanged = catalog.findById(product.getId()).orElseThrow();
		assertThat(unchanged.getProductCode()).isEqualTo(product.getProductCode());
		assertThat(unchanged.getCategory()).isEqualTo(ProductCategory.FERTILIZER);
		assertThat(unchanged.getSaleUnit()).isEqualTo(SaleUnit.BAG);
		assertThat(unchanged.getPackagingSpec()).isEqualTo("Túi 1 kg");
		assertThat(unchanged.getExpiryDate()).isEqualTo(expiry);
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void editLockedProductByStockReceiptAloneShowsLockBanner() throws Exception {
		BonsaiProduct product = persistProduct(
				uniqueCode("RCP"), "Đất Akadama đã nhập", 220_000L,
				ProductCategory.SOIL, SaleUnit.SACK, "Bao 5 lít", null, 0, false);

		transactionTemplate.executeWithoutResult(status -> {
			BonsaiProduct p = catalog.findById(product.getId()).orElseThrow();
			stockReceiptRepository.save(new StockReceipt(p, 5, 0, "manager", LocalDateTime.now(), "Nhập thử"));
		});

		mockMvc.perform(get("/products/{id}/edit", product.getId()))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("bonsai-form-lock-banner"),
						containsString("Không áp dụng"))));
	}

	// ---- GET /products & GET /products/{id} ----

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void getProductsListShowsActiveAndInactiveFiltersAndHandlesInvalidParamsSafely() throws Exception {
		String activeCode = uniqueCode("LSTACT");
		String inactiveCode = uniqueCode("LSTINA");
		persistProduct(
				activeCode, "Bình tưới danh sách", 120_000L,
				ProductCategory.WATERING_CAN, SaleUnit.PIECE, "Cái 1 lít", null, 4, false);
		persistProduct(
				inactiveCode, "Phân bón ngừng danh sách", 90_000L,
				ProductCategory.FERTILIZER, SaleUnit.BAG, "Túi 1 kg",
				businessTime.getTime().toLocalDate().plusMonths(3), 0, true);

		MvcResult allResult = mockMvc.perform(get("/products"))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/manage"))
				.andReturn();
		assertThat(unescapedBody(allResult)).contains(activeCode, inactiveCode, "Đang bán", "Ngừng bán", "+ Thêm sản phẩm");

		MvcResult filteredResult = mockMvc.perform(get("/products")
						.param("keyword", inactiveCode.toLowerCase())
						.param("status", "INACTIVE"))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/manage"))
				.andReturn();
		assertThat(unescapedBody(filteredResult)).contains(inactiveCode).doesNotContain(activeCode);

		MvcResult invalidFilterResult = mockMvc.perform(get("/products")
						.param("category", "KHONG_HOP_LE")
						.param("status", "SAI"))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/manage"))
				.andReturn();
		assertThat(unescapedBody(invalidFilterResult)).contains("Một số tiêu chí lọc không hợp lệ đã được bỏ qua.");
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void getProductDetailReturns200WithLockAndStockAnd404ForMissing() throws Exception {
		mockMvc.perform(get("/products/khong-ton-tai")).andExpect(status().isNotFound());
		mockMvc.perform(get("/products/ ")).andExpect(status().isNotFound());

		BonsaiProduct product = persistProduct(
				uniqueCode("DTL"), "Đất Akadama chi tiết", 210_000L,
				ProductCategory.SOIL, SaleUnit.SACK, "Bao 5 lít", null, 7, false);

		MvcResult detailResult = mockMvc.perform(get("/products/{id}", product.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/detail"))
				.andReturn();
		assertThat(unescapedBody(detailResult)).contains(
				product.getProductCode(),
				"Đất Akadama chi tiết",
				"210.000 đ",
				"7 bao",
				"Đã khóa bất biến",
				"/products/" + product.getId() + "/edit");
	}

	// ---- AC-5 & CSRF ----

	@Test
	void anonymousUserIsRedirectedToLoginOnProductFormRoutes() throws Exception {
		mockMvc.perform(get("/products"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/products/some-id"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/products/new"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/products/some-id/edit"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	@Test
	@WithMockUser(username = "staff", roles = "STAFF")
	void pureStaffGets403OnAllCreateAndEditProductRoutes() throws Exception {
		assertForbiddenOnAllProductFormRoutes();
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void postWithoutCsrfTokenReturns403() throws Exception {
		String code = uniqueCode("CSRF");
		mockMvc.perform(post("/products")
						.param("productCode", code)
						.param("name", "Không có CSRF")
						.param("price", "50000")
						.param("category", "SOIL")
						.param("saleUnit", "BAG")
						.param("packagingSpec", "Túi 1 kg")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "REPOTTING_SOIL"))
				.andExpect(status().isForbidden());
		assertThat(catalog.existsByProductCode(code)).isFalse();

		BonsaiProduct existing = persistProduct(
				uniqueCode("CSRFU"), "Gốc", 50_000L,
				ProductCategory.WATERING_CAN, SaleUnit.PIECE, "Cái 1 lít", null, 0, false);
		mockMvc.perform(post("/products/{id}", existing.getId())
						.param("name", "Bị chặn CSRF")
						.param("price", "60000"))
				.andExpect(status().isForbidden());
		assertThat(catalog.findById(existing.getId()).orElseThrow().getName()).isEqualTo("Gốc");
	}

	@Test
	@WithMockUser(username = "dual_manager", roles = { "MANAGER", "STAFF" })
	void dualRoleManagerAndStaffCanOpenCreateAndSubmitProduct() throws Exception {
		String code = uniqueCode("DUAL");
		mockMvc.perform(get("/products/new")).andExpect(status().isOk());

		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", code)
						.param("name", "Bình tưới kiêm nhiệm")
						.param("price", "145000")
						.param("category", "WATERING_CAN")
						.param("saleUnit", "PIECE")
						.param("packagingSpec", "Cái 1 lít")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "WATERING_MISTING"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products"));
		assertThat(catalog.existsByProductCode(code)).isTrue();
	}

	private void assertForbiddenOnAllProductFormRoutes() throws Exception {
		String code = uniqueCode("FORB");
		BonsaiProduct existing = persistProduct(
				code, "Không được sửa", 100_000L,
				ProductCategory.WATERING_CAN, SaleUnit.PIECE, "Cái 1 lít", null, 0, false);

		mockMvc.perform(get("/products")).andExpect(status().isForbidden());
		mockMvc.perform(get("/products/{id}", existing.getId())).andExpect(status().isForbidden());
		mockMvc.perform(get("/products/new")).andExpect(status().isForbidden());
		mockMvc.perform(post("/products/new").with(csrf())).andExpect(status().isForbidden());
		mockMvc.perform(post("/products").with(csrf())
						.param("productCode", uniqueCode("NO"))
						.param("name", "Trái quyền")
						.param("price", "50000"))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/products/{id}/edit", existing.getId())).andExpect(status().isForbidden());
		mockMvc.perform(post("/products/{id}/edit", existing.getId()).with(csrf())).andExpect(status().isForbidden());
		mockMvc.perform(post("/products/{id}", existing.getId()).with(csrf())
						.param("name", "Sửa trái quyền")
						.param("price", "999999"))
				.andExpect(status().isForbidden());

		assertThat(catalog.findById(existing.getId()).orElseThrow().getName()).isEqualTo("Không được sửa");
	}

	private void assertTamperingRejected(Object productId, String field, String value) throws Exception {
		mockMvc.perform(post("/products/{id}", productId).with(csrf())
						.param("name", "Phân hữu cơ tên mới")
						.param("price", "150000")
						.param("suitablePlantTypes", "ORCHID")
						.param("carePurposes", "ROOT_FLOWER_BOOST")
						.param(field, value))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/form"))
				.andExpect(content().string(containsString("bonsai-form-lock-banner")));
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
					"Sản phẩm kiểm thử MockMvc");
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
