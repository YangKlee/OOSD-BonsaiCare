package com.oosd.bonsaicare.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import com.oosd.bonsaicare.BonsaicareApplication;
import com.oosd.bonsaicare.config.DataInitializer;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;
import com.oosd.bonsaicare.repository.StockReceiptRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;

/**
 * Kiểm thử tích hợp tính bền vững dữ liệu H2 file / JPA và tính lũy đẳng (idempotency)
 * của {@link DataInitializer} (TASK-94, US-15, TC-NFR-04).
 */
@SpringBootTest
@ActiveProfiles("test")
class PersistenceAndSeedIntegrationTest {

	private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

	@Autowired
	private org.salespointframework.core.DataInitializer dataInitializer;

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private BonsaiCatalog bonsaiCatalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private StockReceiptRepository stockReceiptRepository;

	@Autowired
	private VoucherRepository voucherRepository;

	@Autowired
	private OrderThresholdPolicyRepository orderThresholdPolicyRepository;

	@Test
	void dataInitializerSeedsAllBaselineRecordsAndIsStrictlyIdempotent() {
		// Xác nhận 4 tài khoản nội bộ mẫu với đúng vai trò
		assertThat(userAccountManagement.findByUsername("manager")).isPresent()
				.get().satisfies(acc -> assertThat(acc.hasRole(Role.of("MANAGER"))).isTrue());
		assertThat(userAccountManagement.findByUsername("staff1")).isPresent()
				.get().satisfies(acc -> assertThat(acc.hasRole(Role.of("STAFF"))).isTrue());
		assertThat(userAccountManagement.findByUsername("staff2")).isPresent()
				.get().satisfies(acc -> assertThat(acc.hasRole(Role.of("STAFF"))).isTrue());
		assertThat(userAccountManagement.findByUsername("owner")).isPresent()
				.get().satisfies(acc -> {
					assertThat(acc.hasRole(Role.of("MANAGER"))).isTrue();
					assertThat(acc.hasRole(Role.of("STAFF"))).isTrue();
				});

		// Xác nhận dữ liệu danh mục, tồn kho, phiếu nhập, voucher và chính sách ngưỡng đơn đã có
		long initialUsers = userAccountManagement.findAll().stream().count();
		long initialProducts = bonsaiCatalog.count();
		long initialInventory = inventory.findAll().stream().count();
		long initialReceipts = stockReceiptRepository.count();
		long initialVouchers = voucherRepository.count();
		long initialPolicies = orderThresholdPolicyRepository.count();

		assertThat(initialProducts).isGreaterThanOrEqualTo(8);
		assertThat(initialInventory).isGreaterThanOrEqualTo(8);
		assertThat(initialReceipts).isGreaterThanOrEqualTo(7);
		assertThat(initialVouchers).isGreaterThanOrEqualTo(4);
		assertThat(initialPolicies).isEqualTo(1);

		// Chạy lặp lại DataInitializer nhiều lần -> tuyệt đối không tạo bản ghi trùng lặp
		dataInitializer.initialize();
		dataInitializer.initialize();

		assertThat(userAccountManagement.findAll().stream().count()).isEqualTo(initialUsers);
		assertThat(bonsaiCatalog.count()).isEqualTo(initialProducts);
		assertThat(inventory.findAll().stream().count()).isEqualTo(initialInventory);
		assertThat(stockReceiptRepository.count()).isEqualTo(initialReceipts);
		assertThat(voucherRepository.count()).isEqualTo(initialVouchers);
		assertThat(orderThresholdPolicyRepository.count()).isEqualTo(initialPolicies);
	}

	@Test
	@SuppressWarnings("unchecked")
	void tcNfr04_dataPersistsAcrossH2FileRestartsWithoutDuplicatingSeedData(@TempDir Path tempDir) {
		assertThat(TimeZone.getDefault().toZoneId()).isEqualTo(VN_ZONE);

		String dbPath = tempDir.resolve("bonsaicare-persist-test").toString().replace("\\", "/");
		String jdbcUrl = "jdbc:h2:file:" + dbPath + ";DB_CLOSE_ON_EXIT=FALSE";
		String customCode = "PERSIST-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		String receiptNumber;
		long productsAfterFirstRun;
		long receiptsAfterFirstRun;
		long vouchersAfterFirstRun;

		// Lần khởi động 1: seed dữ liệu mẫu + tạo sản phẩm, nhập kho và ngừng bán
		try (ConfigurableApplicationContext ctx1 = startFileH2Context(jdbcUrl)) {
			BonsaiCatalog catalog1 = ctx1.getBean(BonsaiCatalog.class);
			UniqueInventory<UniqueInventoryItem> inventory1 = ctx1.getBean(UniqueInventory.class);
			StockReceiptRepository receipts1 = ctx1.getBean(StockReceiptRepository.class);
			VoucherRepository vouchers1 = ctx1.getBean(VoucherRepository.class);
			BusinessTime time1 = ctx1.getBean(BusinessTime.class);

			LocalDate today = time1.getTime().toLocalDate();
			BonsaiProduct saved = catalog1.save(new BonsaiProduct(
					customCode,
					"Phân bón kiểm thử bền vững",
					BonsaiCurrencies.vnd(135_000L),
					ProductCategory.FERTILIZER,
					SaleUnit.BAG,
					"Túi 1 kg",
					Set.of(PlantType.BONSAI),
					Set.of(CarePurpose.NUTRITION),
					today.plusMonths(10),
					"Lưu bền vững qua H2 file"));
			UniqueInventoryItem item = inventory1.save(new UniqueInventoryItem(saved, Quantity.of(12)));
			assertThat(item.getQuantity()).isEqualTo(Quantity.of(12));

			StockReceipt receipt = receipts1.save(new StockReceipt(
					saved, 12, 0, "manager", time1.getTime(), "Kiểm thử persistence"));
			receiptNumber = receipt.getReceiptNumber();

			saved.discontinue();
			catalog1.save(saved);

			productsAfterFirstRun = catalog1.count();
			receiptsAfterFirstRun = receipts1.count();
			vouchersAfterFirstRun = vouchers1.count();
		}

		// Lần khởi động 2: dữ liệu cũ nguyên vẹn và DataInitializer không sinh bản ghi trùng
		try (ConfigurableApplicationContext ctx2 = startFileH2Context(jdbcUrl)) {
			BonsaiCatalog catalog2 = ctx2.getBean(BonsaiCatalog.class);
			UniqueInventory<UniqueInventoryItem> inventory2 = ctx2.getBean(UniqueInventory.class);
			StockReceiptRepository receipts2 = ctx2.getBean(StockReceiptRepository.class);
			VoucherRepository vouchers2 = ctx2.getBean(VoucherRepository.class);

			assertThat(catalog2.count()).isEqualTo(productsAfterFirstRun);
			assertThat(receipts2.count()).isEqualTo(receiptsAfterFirstRun);
			assertThat(vouchers2.count()).isEqualTo(vouchersAfterFirstRun);

			BonsaiProduct reloaded = catalog2.findByProductCode(customCode).orElseThrow();
			assertThat(reloaded.getName()).isEqualTo("Phân bón kiểm thử bền vững");
			assertThat(reloaded.getPriceVnd()).isEqualTo(135_000L);
			assertThat(reloaded.getBusinessStatus()).isEqualTo(ProductStatus.INACTIVE);

			assertThat(inventory2.findByProductIdentifier(reloaded.getId()))
					.isPresent()
					.get()
					.satisfies(stock -> assertThat(stock.getQuantity()).isEqualTo(Quantity.of(12)));

			assertThat(receipts2.findByReceiptNumber(receiptNumber))
					.isPresent()
					.get()
					.satisfies(r -> {
						assertThat(r.getProductCode()).isEqualTo(customCode);
						assertThat(r.getQuantity()).isEqualTo(12);
						assertThat(r.getStockAfter()).isEqualTo(12);
					});
		}
	}

	private static ConfigurableApplicationContext startFileH2Context(String jdbcUrl) {
		return new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.NONE)
				.profiles("h2")
				.properties(
						"spring.datasource.url=" + jdbcUrl,
						"spring.h2.console.enabled=false",
						"spring.jpa.hibernate.ddl-auto=update",
						"spring.jpa.open-in-view=false",
						"spring.jpa.properties.hibernate.jdbc.time_zone=Asia/Ho_Chi_Minh")
				.run();
	}

}
