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
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

import com.oosd.bonsaicare.exception.InventoryRestockException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;
import com.oosd.bonsaicare.service.InventoryService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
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

	@Autowired
	private TransactionTemplate transactionTemplate;

	@Autowired
	private EntityManager entityManager;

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
	void tcInv02ManagerRestocksActiveProductAtomicallyAndIgnoresSpoofedClientFields(CapturedOutput output)
			throws Exception {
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
		assertThat(output.getOut())
				.contains("INFO")
				.contains(savedReceipt.getReceiptNumber())
				.contains(savedReceipt.getProductCode())
				.contains("quantity=50")
				.contains("performedBy=manager");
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

		for (String invalidQty : List.of(
				"0", "-5", "2.5", "abc", "", "   ",
				"1 2", "0x10", "0xFF", "#10", "+5", "010", "1e2")) {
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

		mockMvc.perform(post("/inventory/restock")
				.with(csrf())
				.param("productId", soil.getId().toString())
				.param("quantity", "99999999999")
				.param("note", "Tràn số nguyên"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("inventory/restock"))
				.andExpect(content().string(containsString("vượt quá giới hạn tồn kho")));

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

	@Test
	void restockWaitsForLockAndRejectsWhenConcurrentTransactionDiscontinuesProduct() throws Exception {
		String suffix = uniqueSuffix();
		BonsaiProduct soil = createProductWithStock(
				"DT-LCK-" + suffix,
				"Đất khóa đồng thời " + suffix,
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				null,
				false,
				10);

		CountDownLatch txALockedAndDiscontinued = new CountDownLatch(1);
		CountDownLatch allowTxACommit = new CountDownLatch(1);
		CountDownLatch txBStarted = new CountDownLatch(1);

		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<?> txAFuture = executor.submit(() -> transactionTemplate.executeWithoutResult(status -> {
				entityManager.createQuery(
						"SELECT i FROM UniqueInventoryItem i WHERE i.product.id = :productId",
						UniqueInventoryItem.class)
						.setParameter("productId", soil.getId())
						.setLockMode(LockModeType.PESSIMISTIC_WRITE)
						.getSingleResult();

				BonsaiProduct managedProduct = catalog.findById(soil.getId()).orElseThrow();
				managedProduct.discontinue();
				catalog.save(managedProduct);
				entityManager.flush();

				txALockedAndDiscontinued.countDown();
				try {
					assertThat(allowTxACommit.await(5, TimeUnit.SECONDS)).isTrue();
				} catch (InterruptedException ex) {
					Thread.currentThread().interrupt();
					throw new IllegalStateException(ex);
				}
			}));

			assertThat(txALockedAndDiscontinued.await(5, TimeUnit.SECONDS)).isTrue();

			Future<Throwable> txBFuture = executor.submit(() -> withManagerSecurityContext(() -> {
				txBStarted.countDown();
				try {
					inventoryService.restock(soil.getId(), 5, "Nhập đồng thời", "manager");
					return null;
				} catch (Throwable ex) {
					return ex;
				}
			}));

			assertThat(txBStarted.await(5, TimeUnit.SECONDS)).isTrue();
			Thread.sleep(200);
			assertThat(txBFuture.isDone())
					.as("restock phải chờ khóa PESSIMISTIC_WRITE trước khi đọc trạng thái sản phẩm")
					.isFalse();

			allowTxACommit.countDown();
			txAFuture.get(5, TimeUnit.SECONDS);

			Throwable txBError = txBFuture.get(5, TimeUnit.SECONDS);
			assertThat(txBError)
					.isInstanceOf(InventoryRestockException.class)
					.hasMessageContaining("đã ngừng kinh doanh")
					.satisfies(ex -> assertThat(((InventoryRestockException) ex).getErrorCode())
							.isEqualTo(InventoryRestockException.CODE_PRODUCT_NOT_SELLABLE));

			assertThat(catalog.findById(soil.getId()).orElseThrow().getBusinessStatus())
					.isEqualTo(ProductStatus.INACTIVE);
			assertThat(inventory.findByProduct(soil).orElseThrow().getQuantity().getAmount().intValueExact())
					.isEqualTo(10);
			assertThat(stockReceiptRepository
					.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(soil.getProductCode()))
					.isEmpty();
		} finally {
			allowTxACommit.countDown();
			executor.shutdownNow();
		}
	}

	@Test
	void restockWaitsForLockAndRejectsWhenConcurrentTransactionExpiresProduct() throws Exception {
		String suffix = uniqueSuffix();
		BonsaiProduct fertilizer = createProductWithStock(
				"PB-LCK-" + suffix,
				"Phân bón khóa HSD " + suffix,
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				LocalDate.now().plusMonths(6),
				false,
				0);

		CountDownLatch txALockedAndExpired = new CountDownLatch(1);
		CountDownLatch allowTxACommit = new CountDownLatch(1);
		CountDownLatch txBStarted = new CountDownLatch(1);

		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<?> txAFuture = executor.submit(() -> transactionTemplate.executeWithoutResult(status -> {
				entityManager.createQuery(
						"SELECT i FROM UniqueInventoryItem i WHERE i.product.id = :productId",
						UniqueInventoryItem.class)
						.setParameter("productId", fertilizer.getId())
						.setLockMode(LockModeType.PESSIMISTIC_WRITE)
						.getSingleResult();

				BonsaiProduct managedProduct = catalog.findById(fertilizer.getId()).orElseThrow();
				managedProduct.updateClassificationAndExpiry(
						managedProduct.getCategory(),
						managedProduct.getSaleUnit(),
						managedProduct.getPackagingSpec(),
						LocalDate.now().minusDays(1));
				catalog.save(managedProduct);
				entityManager.flush();

				txALockedAndExpired.countDown();
				try {
					assertThat(allowTxACommit.await(5, TimeUnit.SECONDS)).isTrue();
				} catch (InterruptedException ex) {
					Thread.currentThread().interrupt();
					throw new IllegalStateException(ex);
				}
			}));

			assertThat(txALockedAndExpired.await(5, TimeUnit.SECONDS)).isTrue();

			Future<Throwable> txBFuture = executor.submit(() -> withManagerSecurityContext(() -> {
				txBStarted.countDown();
				try {
					inventoryService.restock(fertilizer.getId(), 5, "Nhập đồng thời HSD", "manager");
					return null;
				} catch (Throwable ex) {
					return ex;
				}
			}));

			assertThat(txBStarted.await(5, TimeUnit.SECONDS)).isTrue();
			Thread.sleep(200);
			assertThat(txBFuture.isDone())
					.as("restock phải chờ khóa PESSIMISTIC_WRITE trước khi kiểm tra hạn sử dụng")
					.isFalse();

			allowTxACommit.countDown();
			txAFuture.get(5, TimeUnit.SECONDS);

			Throwable txBError = txBFuture.get(5, TimeUnit.SECONDS);
			assertThat(txBError)
					.isInstanceOf(InventoryRestockException.class)
					.hasMessageContaining("đã hết hạn sử dụng");

			assertThat(inventory.findByProduct(fertilizer).orElseThrow().getQuantity().getAmount().intValueExact())
					.isEqualTo(0);
			assertThat(stockReceiptRepository
					.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(fertilizer.getProductCode()))
					.isEmpty();
		} finally {
			allowTxACommit.countDown();
			executor.shutdownNow();
		}
	}

	private static <T> T withManagerSecurityContext(Callable<T> action) {
		SecurityContext previous = SecurityContextHolder.getContext();
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(new UsernamePasswordAuthenticationToken(
				"manager",
				"n/a",
				List.of(new SimpleGrantedAuthority("ROLE_MANAGER"))));
		SecurityContextHolder.setContext(context);
		try {
			return action.call();
		} catch (Exception ex) {
			throw new RuntimeException(ex);
		} finally {
			SecurityContextHolder.setContext(previous);
		}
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
