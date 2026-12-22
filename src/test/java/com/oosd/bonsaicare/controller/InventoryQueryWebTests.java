package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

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
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InventoryQueryWebTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BonsaiCatalog catalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private StockReceiptRepository stockReceiptRepository;

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcInv01ManagerListsInventoryAndFiltersOutOfStockAndInStock() throws Exception {
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		String inStockCode = "DT-IN-" + suffix;
		String outOfStockCode = "BT-OUT-" + suffix;

		BonsaiProduct inStockProduct = catalog.save(new BonsaiProduct(
				inStockCode,
				"Đất trồng kiểm thử " + suffix,
				BonsaiCurrencies.vnd(220_000L),
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.REPOTTING_SOIL),
				null,
				"Sản phẩm còn hàng"));

		BonsaiProduct outOfStockProduct = catalog.save(new BonsaiProduct(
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

		inventory.save(new UniqueInventoryItem(inStockProduct, Quantity.of(12)));
		inventory.save(new UniqueInventoryItem(outOfStockProduct, Quantity.of(0)));

		mockMvc.perform(get("/inventory").param("keyword", suffix))
				.andExpect(status().isOk())
				.andExpect(view().name("inventory/list"))
				.andExpect(content().string(allOf(
						containsString(inStockCode),
						containsString(outOfStockCode),
						containsString("Còn hàng"),
						containsString("Hết hàng"))));

		mockMvc.perform(get("/inventory")
				.param("filter", "out_of_stock")
				.param("keyword", suffix))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(outOfStockCode)))
				.andExpect(content().string(not(containsString(inStockCode))));

		mockMvc.perform(get("/inventory")
				.param("filter", "in_stock")
				.param("keyword", suffix))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(inStockCode)))
				.andExpect(content().string(not(containsString(outOfStockCode))));
	}

	@Test
	@WithMockUser(username = "staff", roles = "STAFF")
	void tcInv06StaffCannotAccessInventoryOrReceiptHistory() throws Exception {
		mockMvc.perform(get("/inventory")).andExpect(status().isForbidden());
		mockMvc.perform(get("/inventory/receipts")).andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "customer", roles = "CUSTOMER")
	void tcInv06CustomerCannotAccessInventoryOrReceiptHistory() throws Exception {
		mockMvc.perform(get("/inventory")).andExpect(status().isForbidden());
		mockMvc.perform(get("/inventory/receipts")).andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "dual_manager", roles = { "MANAGER", "STAFF" })
	void dualRoleManagerAndStaffCanAccessInventoryAndReceiptHistory() throws Exception {
		mockMvc.perform(get("/inventory")).andExpect(status().isOk());
		mockMvc.perform(get("/inventory/receipts")).andExpect(status().isOk());
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcInv07ManagerViewsImmutableReceiptHistoryNewestFirstAndFiltersByKeyword() throws Exception {
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		String codeA = "PB-A-" + suffix;
		String codeB = "DC-B-" + suffix;

		BonsaiProduct productA = catalog.save(new BonsaiProduct(
				codeA,
				"Phân bón kiểm thử " + suffix,
				BonsaiCurrencies.vnd(110_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				LocalDate.now().plusMonths(9),
				"Phân bón"));

		BonsaiProduct productB = catalog.save(new BonsaiProduct(
				codeB,
				"Kéo tỉa kiểm thử " + suffix,
				BonsaiCurrencies.vnd(190_000L),
				ProductCategory.PRUNING_TOOL,
				SaleUnit.PIECE,
				"Cái 20 cm",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.PRUNING_SHAPING),
				null,
				"Dụng cụ"));

		LocalDateTime now = LocalDateTime.of(2026, 12, 22, 11, 30, 0);
		StockReceipt older = stockReceiptRepository.save(
				new StockReceipt(productA, 10, 5, "manager", now.minusHours(2), "Đợt nhập sáng"));
		StockReceipt newer = stockReceiptRepository.save(
				new StockReceipt(productB, 25, 0, "manager", now, "Đợt nhập trưa"));

		MvcResult allResult = mockMvc.perform(get("/inventory/receipts").param("keyword", suffix))
				.andExpect(status().isOk())
				.andExpect(view().name("inventory/receipts"))
				.andExpect(content().string(allOf(
						containsString(newer.getReceiptNumber()),
						containsString(older.getReceiptNumber()),
						containsString("Đợt nhập trưa"),
						containsString("Đợt nhập sáng"),
						containsString("manager"))))
				.andReturn();

		String html = allResult.getResponse().getContentAsString();
		assertThat(html.indexOf(newer.getReceiptNumber()))
				.isLessThan(html.indexOf(older.getReceiptNumber()));

		mockMvc.perform(get("/inventory/receipts").param("keyword", codeA))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(older.getReceiptNumber())))
				.andExpect(content().string(not(containsString(newer.getReceiptNumber()))));
	}

}
