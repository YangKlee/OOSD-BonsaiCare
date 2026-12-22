package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;

/**
 * Kiểm thử MockMvc cho US-06 (TC-INV-01, TC-INV-06, TC-INV-07).
 * Cố ý KHÔNG gắn {@code @Transactional} trên lớp test để kiểm chứng thực tế {@code spring.jpa.open-in-view=false}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class InventoryQueryWebTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BonsaiCatalog catalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private StockReceiptRepository stockReceiptRepository;

	private final List<StockReceipt> createdReceipts = new ArrayList<>();
	private final List<UniqueInventoryItem> createdInventoryItems = new ArrayList<>();
	private final List<BonsaiProduct> createdProducts = new ArrayList<>();

	@AfterEach
	void tearDown() {
		if (!createdReceipts.isEmpty()) {
			stockReceiptRepository.deleteAll(createdReceipts);
			createdReceipts.clear();
		}
		if (!createdInventoryItems.isEmpty()) {
			inventory.deleteAll(createdInventoryItems);
			createdInventoryItems.clear();
		}
		if (!createdProducts.isEmpty()) {
			catalog.deleteAll(createdProducts);
			createdProducts.clear();
		}
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcInv01ManagerListsInventoryWithStatusesDisabledRestockAndSearchByNameOnly() throws Exception {
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		String inStockCode = "DT-IN-" + suffix;
		String outOfStockCode = "BT-OUT-" + suffix;
		String expiredCode = "PB-EXP-" + suffix;
		String inactiveExpiredCode = "PB-STOP-" + suffix;
		String uniqueSoilName = "AkadamaDacBiet" + suffix;

		BonsaiProduct inStockProduct = trackProduct(new BonsaiProduct(
				inStockCode,
				uniqueSoilName,
				BonsaiCurrencies.vnd(220_000L),
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.REPOTTING_SOIL),
				null,
				"Sản phẩm còn hàng"));

		BonsaiProduct outOfStockProduct = trackProduct(new BonsaiProduct(
				outOfStockCode,
				"Bình tưới hết hàng " + suffix,
				BonsaiCurrencies.vnd(130_000L),
				ProductCategory.WATERING_CAN,
				SaleUnit.PIECE,
				"Bình 1 lít",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.WATERING_MISTING),
				null,
				"Sản phẩm hết hàng"));

		BonsaiProduct expiredProduct = trackProduct(new BonsaiProduct(
				expiredCode,
				"Phân bón quá hạn " + suffix,
				BonsaiCurrencies.vnd(95_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BOX,
				"Hộp 250 g",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.ROOT_FLOWER_BOOST),
				LocalDate.of(2026, 11, 30),
				"Hết hạn"));

		BonsaiProduct inactiveAndExpired = new BonsaiProduct(
				inactiveExpiredCode,
				"Phân bón ngừng bán quá hạn " + suffix,
				BonsaiCurrencies.vnd(90_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 500 g",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				LocalDate.of(2026, 10, 15),
				"Ngừng kinh doanh và quá hạn");
		inactiveAndExpired.discontinue();
		inactiveAndExpired = trackProduct(inactiveAndExpired);

		trackInventory(inStockProduct, 12);
		trackInventory(outOfStockProduct, 0);
		trackInventory(expiredProduct, 5);
		trackInventory(inactiveAndExpired, 3);

		mockMvc.perform(get("/inventory").param("keyword", suffix))
				.andExpect(status().isOk())
				.andExpect(view().name("inventory/list"))
				.andExpect(content().string(allOf(
						containsString(inStockCode),
						containsString(outOfStockCode),
						containsString(expiredCode),
						containsString(inactiveExpiredCode),
						containsString("Còn hàng"),
						containsString("Hết hàng"),
						containsString("Quá hạn"),
						containsString("Ngừng bán"),
						containsString("30/11/2026"),
						containsString("15/10/2026"),
						containsString("(Quá hạn)"),
						containsString("<span>12</span>"),
						containsString("bao"),
						containsString("<span>0</span>"),
						containsString("cái"),
						containsString("disabled"))));

		// Lọc Hết hàng (stock == 0)
		mockMvc.perform(get("/inventory")
				.param("filter", "out_of_stock")
				.param("keyword", suffix))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(outOfStockCode)))
				.andExpect(content().string(not(containsString(inStockCode))))
				.andExpect(content().string(not(containsString(expiredCode))));

		// Lọc Còn hàng (stock > 0)
		mockMvc.perform(get("/inventory")
				.param("filter", "in_stock")
				.param("keyword", suffix))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(inStockCode)))
				.andExpect(content().string(not(containsString(outOfStockCode))));

		// Tìm riêng theo tên SP (từ khóa không có trong mã SP)
		mockMvc.perform(get("/inventory").param("keyword", uniqueSoilName))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(inStockCode)))
				.andExpect(content().string(not(containsString(outOfStockCode))));
	}

	@Test
	void tcInv06AnonymousUserIsRedirectedToLoginOnInventoryRoutes() throws Exception {
		mockMvc.perform(get("/inventory"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/inventory/receipts"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	@Test
	@WithMockUser(username = "staff", roles = "STAFF")
	void tcInv06StaffCannotAccessAnyInventoryRoute() throws Exception {
		assertForbiddenForAllInventoryRoutes();
	}

	@Test
	@WithMockUser(username = "customer", roles = "CUSTOMER")
	void tcInv06CustomerCannotAccessAnyInventoryRoute() throws Exception {
		assertForbiddenForAllInventoryRoutes();
	}

	@Test
	@WithMockUser(username = "dual_manager", roles = { "MANAGER", "STAFF" })
	void dualRoleManagerAndStaffCanAccessInventoryAndReceiptHistory() throws Exception {
		mockMvc.perform(get("/inventory")).andExpect(status().isOk());
		mockMvc.perform(get("/inventory/receipts")).andExpect(status().isOk());
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcInv07ReceiptHistoryVerifiesOpenInViewFalseFormattingTieBreakerNullNoteNameSearchAndImmutableSnapshot()
			throws Exception {
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		String codeA = "PB-A-" + suffix;
		String codeB = "DC-B-" + suffix;
		String originalNameA = "PhanBonGoc" + suffix;
		String uniqueNameB = "KeoTiaRieng" + suffix;

		BonsaiProduct productA = trackProduct(new BonsaiProduct(
				codeA,
				originalNameA,
				BonsaiCurrencies.vnd(110_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				LocalDate.now().plusMonths(9),
				"Phân bón"));

		BonsaiProduct productB = trackProduct(new BonsaiProduct(
				codeB,
				uniqueNameB,
				BonsaiCurrencies.vnd(190_000L),
				ProductCategory.PRUNING_TOOL,
				SaleUnit.PIECE,
				"Cái 20 cm",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.PRUNING_SHAPING),
				null,
				"Dụng cụ"));

		LocalDateTime sameSecond = LocalDateTime.of(2026, 12, 22, 11, 30, 45);
		StockReceipt firstAtSameSecond = trackReceipt(
				new StockReceipt(productA, 10, 5, "manager", sameSecond, null));
		StockReceipt secondAtSameSecond = trackReceipt(
				new StockReceipt(productB, 25, 0, "manager", sameSecond, "Đợt nhập trưa"));

		// Đổi tên sản phẩm A sau khi đã lập phiếu nhập để kiểm chứng bản chụp tên SP bất biến
		productA.setName("TenMoiSauKhiNhap" + suffix);
		catalog.save(productA);

		MvcResult allResult = mockMvc.perform(get("/inventory/receipts").param("keyword", suffix))
				.andExpect(status().isOk())
				.andExpect(view().name("inventory/receipts"))
				.andExpect(content().string(allOf(
						containsString(secondAtSameSecond.getReceiptNumber()),
						containsString(firstAtSameSecond.getReceiptNumber()),
						containsString("22/12/2026 11:30:45"),
						containsString("Đợt nhập trưa"),
						containsString("Không có"),
						containsString(originalNameA),
						not(containsString("TenMoiSauKhiNhap" + suffix)),
						containsString(">5<"),
						containsString("+<span>10</span>"),
						containsString(">15<"),
						containsString(">0<"),
						containsString("+<span>25</span>"),
						containsString(">25<"),
						containsString("manager"))))
				.andReturn();

		// Cùng receivedAt -> tie-breaker IdDesc đưa phiếu tạo sau lên trước
		String html = allResult.getResponse().getContentAsString();
		assertThat(html.indexOf(secondAtSameSecond.getReceiptNumber()))
				.isLessThan(html.indexOf(firstAtSameSecond.getReceiptNumber()));

		// Tìm theo mã SP
		mockMvc.perform(get("/inventory/receipts").param("keyword", codeA))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(firstAtSameSecond.getReceiptNumber())))
				.andExpect(content().string(not(containsString(secondAtSameSecond.getReceiptNumber()))));

		// Tìm riêng theo tên SP (không chứa mã SP)
		mockMvc.perform(get("/inventory/receipts").param("keyword", uniqueNameB))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(secondAtSameSecond.getReceiptNumber())))
				.andExpect(content().string(not(containsString(firstAtSameSecond.getReceiptNumber()))));
	}

	private void assertForbiddenForAllInventoryRoutes() throws Exception {
		mockMvc.perform(get("/inventory")).andExpect(status().isForbidden());
		mockMvc.perform(get("/inventory/receipts")).andExpect(status().isForbidden());
		mockMvc.perform(post("/inventory").with(csrf())).andExpect(status().isForbidden());
		mockMvc.perform(get("/inventory/restock")).andExpect(status().isForbidden());
		mockMvc.perform(post("/inventory/restock").with(csrf())).andExpect(status().isForbidden());
		mockMvc.perform(delete("/inventory/receipts").with(csrf())).andExpect(status().isForbidden());
		mockMvc.perform(get("/inventory/abc")).andExpect(status().isForbidden());
	}

	private BonsaiProduct trackProduct(BonsaiProduct product) {
		BonsaiProduct saved = catalog.save(product);
		createdProducts.add(saved);
		return saved;
	}

	private void trackInventory(BonsaiProduct product, int quantity) {
		UniqueInventoryItem saved = inventory.save(new UniqueInventoryItem(product, Quantity.of(quantity)));
		createdInventoryItems.add(saved);
	}

	private StockReceipt trackReceipt(StockReceipt receipt) {
		StockReceipt saved = stockReceiptRepository.save(receipt);
		createdReceipts.add(saved);
		return saved;
	}

}
