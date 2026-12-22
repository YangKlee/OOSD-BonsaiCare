package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

import java.time.LocalDate;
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
import com.oosd.bonsaicare.service.InventoryService;

@SpringBootTest
@AutoConfigureMockMvc
class InventoryRestockIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BonsaiCatalog catalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private StockReceiptRepository stockReceiptRepository;

	@Autowired
	private InventoryService inventoryService;

	private final List<String> createdProductCodes = new ArrayList<>();
	private final List<UniqueInventoryItem> createdInventoryItems = new ArrayList<>();
	private final List<BonsaiProduct> createdProducts = new ArrayList<>();

	@AfterEach
	void tearDown() {
		for (String code : createdProductCodes) {
			List<StockReceipt> receipts = stockReceiptRepository
					.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(code);
			if (!receipts.isEmpty()) {
				stockReceiptRepository.deleteAll(receipts);
			}
		}
		createdProductCodes.clear();

		for (BonsaiProduct product : createdProducts) {
			inventory.findByProduct(product).ifPresent(inventory::delete);
		}
		createdInventoryItems.clear();

		if (!createdProducts.isEmpty()) {
			catalog.deleteAll(createdProducts);
			createdProducts.clear();
		}
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcInv02ManagerRestocksActiveProductAtomicallyAndIgnoresSpoofedClientFields() throws Exception {
		String suffix = uniqueSuffix();
		BonsaiProduct fertilizer = createProductWithStock(
				"PB-RS-" + suffix,
				"Phân bón hữu cơ " + suffix,
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				LocalDate.now().plusMonths(8),
				false,
				10);

		mockMvc.perform(get("/inventory/restock").param("productId", fertilizer.getId().toString()))
				.andExpect(status().isOk())
				.andExpect(view().name("inventory/restock"))
				.andExpect(content().string(allOf(
						containsString("Nhập thêm hàng"),
						containsString(fertilizer.getProductCode()),
						containsString("Đối chiếu tồn kho"),
						containsString("10 túi"))));

		MvcResult postResult = mockMvc.perform(post("/inventory/restock")
				.with(csrf())
				.param("productId", fertilizer.getId().toString())
				.param("quantity", "50")
				.param("note", "Nhập lô tháng 12")
				.param("performedBy", "hacker_spoofed")
				.param("stockBefore", "999")
				.param("stockAfter", "1049")
				.param("receiptNumber", "FAKE-RECEIPT-001"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/inventory"))
				.andExpect(flash().attributeExists("flashSuccess"))
				.andReturn();

		int updatedStock = inventory.findByProduct(fertilizer)
				.orElseThrow()
				.getQuantity()
				.getAmount()
				.intValueExact();
		assertThat(updatedStock).isEqualTo(60);

		List<StockReceipt> receipts = stockReceiptRepository
				.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(fertilizer.getProductCode());
		assertThat(receipts).hasSize(1);

		StockReceipt savedReceipt = receipts.get(0);
		assertThat(savedReceipt.getStockBefore()).isEqualTo(10);
		assertThat(savedReceipt.getQuantity()).isEqualTo(50);
		assertThat(savedReceipt.getStockAfter()).isEqualTo(60);
		assertThat(savedReceipt.getPerformedBy()).isEqualTo("manager");
		assertThat(savedReceipt.getReceiptNote()).isEqualTo("Nhập lô tháng 12");
		assertThat(savedReceipt.getReceiptNumber()).hasSize(36);
		assertThat(UUID.fromString(savedReceipt.getReceiptNumber())).isNotNull();

		Object flashMessage = postResult.getFlashMap().get("flashSuccess");
		assertThat(String.valueOf(flashMessage)).contains(savedReceipt.getReceiptNumber());
	}

	@Test
	@WithMockUser(username = "owner", roles = { "MANAGER", "STAFF" })
	void tcInv02DualRoleManagerCanRestockInorganicSoilWithoutExpiryDate() throws Exception {
		String suffix = uniqueSuffix();
		BonsaiProduct soil = createProductWithStock(
				"DT-RS-" + suffix,
				"Đất Akadama " + suffix,
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				null,
				false,
				28);

		mockMvc.perform(post("/inventory/restock")
				.with(csrf())
				.param("productId", soil.getId().toString())
				.param("quantity", "20")
				.param("note", ""))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/inventory"));

		int updatedStock = inventory.findByProduct(soil).orElseThrow().getQuantity().getAmount().intValueExact();
		assertThat(updatedStock).isEqualTo(48);

		List<StockReceipt> receipts = stockReceiptRepository
				.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(soil.getProductCode());
		assertThat(receipts).hasSize(1);
		assertThat(receipts.get(0).getPerformedBy()).isEqualTo("owner");
		assertThat(receipts.get(0).getReceiptNote()).isNull();
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcInv03InvalidQuantityReturns400WithVietnameseMessageAndNoDbMutation() throws Exception {
		String suffix = uniqueSuffix();
		BonsaiProduct soil = createProductWithStock(
				"DT-Q-" + suffix,
				"Đất Pumice " + suffix,
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 3 lít",
				null,
				false,
				15);

		for (String invalidQty : List.of("0", "-5", "2.5", "abc", "")) {
			mockMvc.perform(post("/inventory/restock")
					.with(csrf())
					.param("productId", soil.getId().toString())
					.param("quantity", invalidQty)
					.param("note", "Thử biên số lượng"))
					.andExpect(status().isBadRequest())
					.andExpect(view().name("inventory/restock"))
					.andExpect(content().string(allOf(
							containsString("Số lượng phải là số nguyên lớn hơn 0."),
							not(containsString("Failed to convert")))));
		}

		assertThat(inventory.findByProduct(soil).orElseThrow().getQuantity().getAmount().intValueExact()).isEqualTo(15);
		assertThat(stockReceiptRepository
				.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(soil.getProductCode()))
				.isEmpty();
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcInv04InactiveAndExpiredProductsAreRejectedWith400AndClearGuidance() throws Exception {
		String suffix = uniqueSuffix();
		BonsaiProduct inactive = createProductWithStock(
				"DC-OFF-" + suffix,
				"Kéo ngừng bán " + suffix,
				ProductCategory.PRUNING_TOOL,
				SaleUnit.PIECE,
				"Cái 18 cm",
				null,
				true,
				4);

		BonsaiProduct expired = createProductWithStock(
				"PB-OLD-" + suffix,
				"Phân bón hết hạn " + suffix,
				ProductCategory.FERTILIZER,
				SaleUnit.BOX,
				"Hộp 250 g",
				LocalDate.now().minusDays(1),
				false,
				7);

		mockMvc.perform(post("/inventory/restock")
				.with(csrf())
				.param("productId", inactive.getId().toString())
				.param("quantity", "10"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("inventory/restock"))
				.andExpect(content().string(containsString("đã ngừng kinh doanh")));

		mockMvc.perform(post("/inventory/restock")
				.with(csrf())
				.param("productId", expired.getId().toString())
				.param("quantity", "10"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("inventory/restock"))
				.andExpect(content().string(allOf(
						containsString("đã hết hạn sử dụng"),
						containsString("A-05"))));

		assertThat(inventory.findByProduct(inactive).orElseThrow().getQuantity().getAmount().intValueExact())
				.isEqualTo(4);
		assertThat(inventory.findByProduct(expired).orElseThrow().getQuantity().getAmount().intValueExact())
				.isEqualTo(7);
		assertThat(stockReceiptRepository
				.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(inactive.getProductCode()))
				.isEmpty();
		assertThat(stockReceiptRepository
				.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(expired.getProductCode()))
				.isEmpty();
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcInv05NoteOver255Returns400AndMissingProductIdReturns404() throws Exception {
		String suffix = uniqueSuffix();
		BonsaiProduct tool = createProductWithStock(
				"BT-N-" + suffix,
				"Bình tưới " + suffix,
				ProductCategory.WATERING_CAN,
				SaleUnit.PIECE,
				"Bình 1 lít",
				null,
				false,
				6);

		mockMvc.perform(post("/inventory/restock")
				.with(csrf())
				.param("productId", tool.getId().toString())
				.param("quantity", "5")
				.param("note", "N".repeat(256)))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("inventory/restock"))
				.andExpect(content().string(containsString("tối đa 255 ký tự")));

		assertThat(inventory.findByProduct(tool).orElseThrow().getQuantity().getAmount().intValueExact()).isEqualTo(6);
		assertThat(stockReceiptRepository
				.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(tool.getProductCode()))
				.isEmpty();

		mockMvc.perform(get("/inventory/restock").param("productId", "non-existent-id-" + suffix))
				.andExpect(status().isNotFound());

		mockMvc.perform(post("/inventory/restock")
				.with(csrf())
				.param("productId", "non-existent-id-" + suffix)
				.param("quantity", "5"))
				.andExpect(status().isNotFound());
	}

	@Test
	void tcInv06AnonymousRedirectsAndMissingCsrfReturns403() throws Exception {
		mockMvc.perform(get("/inventory/restock"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));

		mockMvc.perform(post("/inventory/restock")
				.param("productId", "any-id")
				.param("quantity", "5"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "staff1", roles = "STAFF")
	void tcInv06StaffCannotGetOrPostRestock() throws Exception {
		mockMvc.perform(get("/inventory/restock")).andExpect(status().isForbidden());
		mockMvc.perform(post("/inventory/restock")
				.with(csrf())
				.param("productId", "any-id")
				.param("quantity", "5"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "customer1", roles = "CUSTOMER")
	void tcInv06CustomerCannotGetOrPostRestock() throws Exception {
		mockMvc.perform(get("/inventory/restock")).andExpect(status().isForbidden());
		mockMvc.perform(post("/inventory/restock")
				.with(csrf())
				.param("productId", "any-id")
				.param("quantity", "5"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void managerPostWithoutCsrfIsRejectedWith403() throws Exception {
		mockMvc.perform(post("/inventory/restock")
				.param("productId", "any-id")
				.param("quantity", "5"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void atomicRestockRollsBackInventoryIncreaseWhenReceiptCreationFails() {
		String suffix = uniqueSuffix();
		BonsaiProduct soil = createProductWithStock(
				"DT-RB-" + suffix,
				"Đất kiểm chứng rollback " + suffix,
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				null,
				false,
				12);

		// performedBy dài 31 ký tự gây lỗi tại constructor StockReceipt SAU khi
		// UniqueInventoryItem đã increaseQuantity + save
		String invalidLongUsername = "u".repeat(31);
		assertThatThrownBy(() -> inventoryService.restock(soil.getId(), 15, "Rollback test", invalidLongUsername))
				.isInstanceOf(IllegalArgumentException.class);

		// Kiểm chứng DB thực: tồn kho phải rollback về đúng 12 và không có StockReceipt
		// nào được ghi
		int stockAfterRollback = inventory.findByProduct(soil)
				.orElseThrow()
				.getQuantity()
				.getAmount()
				.intValueExact();
		assertThat(stockAfterRollback).isEqualTo(12);
		assertThat(stockReceiptRepository
				.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(soil.getProductCode()))
				.isEmpty();
	}

	private BonsaiProduct createProductWithStock(
			String code,
			String name,
			ProductCategory category,
			SaleUnit unit,
			String spec,
			LocalDate expiryDate,
			boolean inactive,
			int initialStock) {
		BonsaiProduct product = new BonsaiProduct(
				code,
				name,
				BonsaiCurrencies.vnd(150_000L),
				category,
				unit,
				spec,
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				expiryDate,
				"Sản phẩm kiểm thử US-07");
		if (inactive) {
			product.discontinue();
		}
		BonsaiProduct saved = catalog.save(product);
		createdProducts.add(saved);
		createdProductCodes.add(saved.getProductCode());

		UniqueInventoryItem item = inventory.save(new UniqueInventoryItem(saved, Quantity.of(initialStock)));
		createdInventoryItems.add(item);
		return saved;
	}

	private static String uniqueSuffix() {
		return UUID.randomUUID().toString().substring(0, 6).toUpperCase();
	}

}
