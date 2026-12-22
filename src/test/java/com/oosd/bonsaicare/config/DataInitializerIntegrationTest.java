package com.oosd.bonsaicare.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Metric;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.AuthenticationManagement;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import com.oosd.bonsaicare.BonsaicareApplication;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.ExpiryStatus;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;
import com.oosd.bonsaicare.repository.StockReceiptRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;

@SpringBootTest
class DataInitializerIntegrationTest {

	private static final Pattern BCRYPT_PATTERN =
			Pattern.compile("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");

	private static final List<String> EXPECTED_USERNAMES =
			List.of("manager", "staff1", "staff2", "owner", "customer1", "customer2");

	private static final List<String> EXPECTED_PRODUCT_CODES =
			List.of("PB-BS01", "PB-GN01", "DT-01", "DT-HC01", "BT-01", "BT-02", "DC-01", "DC-02");

	@Autowired
	private org.salespointframework.core.DataInitializer dataInitializer;

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private AuthenticationManagement authenticationManagement;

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

	@Autowired
	private BusinessTime businessTime;

	@Autowired
	private Environment environment;

	@Test
	void seedsSixActiveAccountsWithExpectedRolesAndBcryptHashes() {
		Map<String, UserAccount> accountsByUsername = EXPECTED_USERNAMES.stream()
				.collect(Collectors.toMap(
						username -> username,
						username -> userAccountManagement.findByUsername(username).orElseThrow()));

		assertThat(accountsByUsername.values())
				.hasSize(6)
				.allSatisfy(account -> {
					assertThat(account.isEnabled()).isTrue();
					assertThat(account.getFirstname()).isNotBlank();
					assertThat(account.getLastname()).isNotBlank();
					assertThat(account.getEmail()).isEqualTo(account.getUsername() + "@bonsaicare.local");

					String storedHash = account.getPassword().toString();
					String devFallback = account.getUsername() + "-dev-only";
					assertThat(storedHash).matches(BCRYPT_PATTERN);
					assertThat(storedHash).doesNotContain(devFallback);
					assertThat(authenticationManagement.matches(
							UnencryptedPassword.of(devFallback), account.getPassword())).isTrue();
					assertThat(authenticationManagement.matches(
							UnencryptedPassword.of("wrong-password-123"), account.getPassword())).isFalse();
				});

		assertThat(accountsByUsername.values().stream().map(UserAccount::getEmail).distinct().count())
				.isEqualTo(6);

		assertExactRoles(accountsByUsername.get("manager"), Role.of("MANAGER"));
		assertExactRoles(accountsByUsername.get("staff1"), Role.of("STAFF"));
		assertExactRoles(accountsByUsername.get("staff2"), Role.of("STAFF"));
		assertExactRoles(accountsByUsername.get("owner"), Role.of("MANAGER"), Role.of("STAFF"));
		assertExactRoles(accountsByUsername.get("customer1"), Role.of("CUSTOMER"));
		assertExactRoles(accountsByUsername.get("customer2"), Role.of("CUSTOMER"));
	}

	@Test
	void seedsCatalogProductsInventoryReceiptsVouchersAndThresholdPolicy() {
		assertThat(TimeZone.getDefault().getID()).isEqualTo("Asia/Ho_Chi_Minh");
		assertThat(environment.getProperty("spring.jpa.open-in-view")).isEqualTo("false");

		LocalDateTime now = businessTime.getTime();
		LocalDate today = now.toLocalDate();

		Map<String, BonsaiProduct> productsByCode = EXPECTED_PRODUCT_CODES.stream()
				.collect(Collectors.toMap(
						code -> code,
						code -> bonsaiCatalog.findByProductCode(code).orElseThrow()));

		assertThat(productsByCode.values())
				.hasSize(8)
				.allSatisfy(product -> {
					assertThat(product.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);
					assertThat(product.getPriceVnd()).isGreaterThan(0L);
					assertThat(product.isSellableOn(today)).isTrue();
				});

		assertThat(productsByCode.values().stream().map(BonsaiProduct::getCategory).collect(Collectors.toSet()))
				.containsExactlyInAnyOrder(
						ProductCategory.FERTILIZER,
						ProductCategory.SOIL,
						ProductCategory.WATERING_CAN,
						ProductCategory.PRUNING_TOOL);

		BonsaiProduct fertGeneral = productsByCode.get("PB-GN01");
		assertThat(fertGeneral.getExpiryDate()).isNotNull().isAfterOrEqualTo(today);
		assertThat(fertGeneral.getExpiryStatus(today)).isEqualTo(ExpiryStatus.VALID);
		assertThat(fertGeneral.getSuitablePlantTypes()).containsExactly(PlantType.GENERAL);

		BonsaiProduct fertBonsai = productsByCode.get("PB-BS01");
		assertThat(fertBonsai.getExpiryDate()).isNotNull().isAfterOrEqualTo(today);

		BonsaiProduct akadama = productsByCode.get("DT-01");
		assertThat(akadama.getCategory()).isEqualTo(ProductCategory.SOIL);
		assertThat(akadama.getExpiryDate()).isNull();
		assertThat(akadama.getExpiryStatus(today)).isEqualTo(ExpiryStatus.NOT_APPLICABLE);

		BonsaiProduct organicSoil = productsByCode.get("DT-HC01");
		assertThat(organicSoil.getCategory()).isEqualTo(ProductCategory.SOIL);
		assertThat(organicSoil.getExpiryDate()).isNotNull().isAfterOrEqualTo(today);
		assertThat(organicSoil.getExpiryStatus(today)).isEqualTo(ExpiryStatus.VALID);

		for (String durableCode : List.of("BT-01", "BT-02", "DC-01", "DC-02")) {
			assertThat(productsByCode.get(durableCode).getExpiryDate()).isNull();
			assertThat(productsByCode.get(durableCode).getExpiryStatus(today))
					.isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		}

		BonsaiProduct outOfStockProduct = productsByCode.get("BT-02");
		int outOfStockQty = inventory.findByProduct(outOfStockProduct)
				.orElseThrow()
				.getQuantity()
				.getAmount()
				.intValueExact();
		assertThat(outOfStockQty).isZero();
		assertThat(stockReceiptRepository.existsByProduct(outOfStockProduct)).isFalse();

		List<StockReceipt> receipts = stockReceiptRepository.findAllByOrderByReceivedAtDesc();
		assertThat(receipts)
				.hasSize(7)
				.allSatisfy(receipt -> {
					assertThat(UUID.fromString(receipt.getReceiptNumber())).isNotNull();
					assertThat(receipt.getStockBefore()).isZero();
					assertThat(receipt.getQuantity()).isPositive();
					assertThat(receipt.getStockAfter()).isEqualTo(receipt.getQuantity());
					assertThat(receipt.getPerformedBy()).isEqualTo("manager");
				});

		for (String code : EXPECTED_PRODUCT_CODES) {
			if (!"BT-02".equals(code)) {
				BonsaiProduct p = productsByCode.get(code);
				assertThat(inventory.findByProduct(p).orElseThrow().getQuantity().getAmount().intValueExact())
						.isPositive();
				assertThat(stockReceiptRepository.existsByProduct(p)).isTrue();
			}
		}

		Voucher bonsai10 = voucherRepository.findByCode("BONSAI10").orElseThrow();
		assertThat(bonsai10.getDiscountType()).isEqualTo(DiscountType.PERCENTAGE);
		assertThat(bonsai10.getDiscountValue()).isEqualTo(10L);
		assertThat(bonsai10.getMinOrderAmount()).isEqualTo(200_000L);
		assertThat(bonsai10.getMaxDiscountAmount()).isEqualTo(50_000L);
		assertThat(bonsai10.isApplicable(200_000L, now)).isTrue();

		Voucher giam30k = voucherRepository.findByCode("GIAM30K").orElseThrow();
		assertThat(giam30k.getDiscountType()).isEqualTo(DiscountType.FIXED_AMOUNT);
		assertThat(giam30k.getDiscountValue()).isEqualTo(30_000L);
		assertThat(giam30k.getMinOrderAmount()).isEqualTo(150_000L);
		assertThat(giam30k.getMaxDiscountAmount()).isNull();
		assertThat(giam30k.isApplicable(150_000L, now)).isTrue();

		Voucher old2025 = voucherRepository.findByCode("OLD2025").orElseThrow();
		assertThat(old2025.isApplicable(200_000L, now)).isFalse();

		Voucher off50k = voucherRepository.findByCode("OFF50K").orElseThrow();
		assertThat(off50k.isActive()).isFalse();
		assertThat(off50k.isApplicable(300_000L, now)).isFalse();

		List<OrderThresholdPolicy> policies = orderThresholdPolicyRepository.findAll();
		assertThat(policies).hasSize(1);
		OrderThresholdPolicy policy = policies.getFirst();
		assertThat(policy.isEnabled()).isTrue();
		assertThat(policy.getMinOrderAmount()).isEqualTo(500_000L);
		assertThat(policy.getDiscountAmount()).isEqualTo(20_000L);
		assertThat(policy.getLabel()).isEqualTo("Ưu đãi đơn từ 500.000 VND");
	}

	@Test
	void callingInitializeTwiceIsIdempotent() {
		long accountsBefore = EXPECTED_USERNAMES.stream()
				.filter(u -> userAccountManagement.findByUsername(u).isPresent())
				.count();
		Map<String, String> hashesBefore = EXPECTED_USERNAMES.stream()
				.collect(Collectors.toMap(
						u -> u,
						u -> userAccountManagement.findByUsername(u).orElseThrow().getPassword().toString()));
		long productsBefore = EXPECTED_PRODUCT_CODES.stream()
				.filter(code -> bonsaiCatalog.findByProductCode(code).isPresent())
				.count();
		long inventoryBefore = inventory.count();
		long receiptsBefore = stockReceiptRepository.count();
		long vouchersBefore = voucherRepository.count();
		long policiesBefore = orderThresholdPolicyRepository.count();

		dataInitializer.initialize();
		dataInitializer.initialize();

		assertThat(accountsBefore).isEqualTo(6);
		assertThat(productsBefore).isEqualTo(8);
		assertThat(EXPECTED_USERNAMES.stream()
				.filter(u -> userAccountManagement.findByUsername(u).isPresent())
				.count()).isEqualTo(accountsBefore);
		for (String username : EXPECTED_USERNAMES) {
			String hashAfter = userAccountManagement.findByUsername(username).orElseThrow().getPassword().toString();
			assertThat(hashAfter).isEqualTo(hashesBefore.get(username));
		}
		assertThat(EXPECTED_PRODUCT_CODES.stream()
				.filter(code -> bonsaiCatalog.findByProductCode(code).isPresent())
				.count()).isEqualTo(productsBefore);
		assertThat(inventory.count()).isEqualTo(inventoryBefore);
		assertThat(stockReceiptRepository.count()).isEqualTo(receiptsBefore);
		assertThat(voucherRepository.count()).isEqualTo(vouchersBefore);
		assertThat(orderThresholdPolicyRepository.count()).isEqualTo(policiesBefore);
	}

	@Test
	void restartingTwiceOnH2FileDatabaseIsIdempotentAndRespectsEnvPasswords(@TempDir Path tempDir) {
		String dbPath = tempDir.resolve("bonsaicare-it").toAbsolutePath().toString().replace('\\', '/');
		String jdbcUrl = "jdbc:h2:file:" + dbPath + ";AUTO_SERVER=FALSE";

		String[] commonArgs = {
				"--spring.profiles.active=h2",
				"--spring.datasource.url=" + jdbcUrl,
				"--spring.h2.console.enabled=false",
				"--spring.jpa.hibernate.ddl-auto=update",
				"--" + DataInitializer.ENV_MANAGER_PASSWORD + "=ItManagerPass#1",
				"--" + DataInitializer.ENV_STAFF1_PASSWORD + "=ItStaff1Pass#2",
				"--" + DataInitializer.ENV_STAFF2_PASSWORD + "=ItStaff2Pass#3",
				"--" + DataInitializer.ENV_OWNER_PASSWORD + "=ItOwnerPass#4",
				"--" + DataInitializer.ENV_CUSTOMER1_PASSWORD + "=ItCustomer1Pass#5",
				"--" + DataInitializer.ENV_CUSTOMER2_PASSWORD + "=ItCustomer2Pass#6"
		};

		try (ConfigurableApplicationContext firstBoot = new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.NONE)
				.run(commonArgs)) {
			UserAccountManagement firstAccounts = firstBoot.getBean(UserAccountManagement.class);
			AuthenticationManagement firstAuth = firstBoot.getBean(AuthenticationManagement.class);
			BonsaiCatalog firstCatalog = firstBoot.getBean(BonsaiCatalog.class);
			@SuppressWarnings("unchecked")
			UniqueInventory<UniqueInventoryItem> firstInventory = firstBoot.getBean(UniqueInventory.class);
			StockReceiptRepository firstReceipts = firstBoot.getBean(StockReceiptRepository.class);
			VoucherRepository firstVouchers = firstBoot.getBean(VoucherRepository.class);
			OrderThresholdPolicyRepository firstPolicies = firstBoot.getBean(OrderThresholdPolicyRepository.class);

			assertThat(firstAccounts.findAll().stream().count()).isEqualTo(6);
			UserAccount owner = firstAccounts.findByUsername("owner").orElseThrow();
			assertThat(firstAuth.matches(UnencryptedPassword.of("ItOwnerPass#4"), owner.getPassword())).isTrue();

			assertThat(firstCatalog.count()).isEqualTo(8);
			assertThat(firstInventory.count()).isEqualTo(8);
			assertThat(firstReceipts.count()).isEqualTo(7);
			assertThat(firstVouchers.count()).isEqualTo(4);
			assertThat(firstPolicies.count()).isEqualTo(1);

			BonsaiProduct pbBs01 = firstCatalog.findByProductCode("PB-BS01").orElseThrow();
			UniqueInventoryItem item = firstInventory.findByProduct(pbBs01).orElseThrow();
			assertThat(item.getQuantity().getAmount().intValueExact()).isEqualTo(25);
			item.decreaseQuantity(Quantity.of(3));
			firstInventory.save(item);
		}

		try (ConfigurableApplicationContext secondBoot = new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.NONE)
				.run(commonArgs)) {
			UserAccountManagement secondAccounts = secondBoot.getBean(UserAccountManagement.class);
			BonsaiCatalog secondCatalog = secondBoot.getBean(BonsaiCatalog.class);
			@SuppressWarnings("unchecked")
			UniqueInventory<UniqueInventoryItem> secondInventory = secondBoot.getBean(UniqueInventory.class);
			StockReceiptRepository secondReceipts = secondBoot.getBean(StockReceiptRepository.class);
			VoucherRepository secondVouchers = secondBoot.getBean(VoucherRepository.class);
			OrderThresholdPolicyRepository secondPolicies = secondBoot.getBean(OrderThresholdPolicyRepository.class);

			assertThat(secondAccounts.findAll().stream().count()).isEqualTo(6);
			assertThat(secondCatalog.count()).isEqualTo(8);
			assertThat(secondInventory.count()).isEqualTo(8);
			assertThat(secondReceipts.count()).isEqualTo(7);
			assertThat(secondVouchers.count()).isEqualTo(4);
			assertThat(secondPolicies.count()).isEqualTo(1);

			BonsaiProduct pbBs01 = secondCatalog.findByProductCode("PB-BS01").orElseThrow();
			int stockAfterRestart = secondInventory.findByProduct(pbBs01)
					.orElseThrow()
					.getQuantity()
					.getAmount()
					.intValueExact();
			assertThat(stockAfterRestart).isEqualTo(22);
		}
	}

	@Test
	void seedDataSqlScriptMatchesDataInitializerAndIsIdempotent(@TempDir Path tempDir) {
		String dbPath = tempDir.resolve("bonsaicare-sql-it").toAbsolutePath().toString().replace('\\', '/');
		String jdbcUrl = "jdbc:h2:file:" + dbPath + ";AUTO_SERVER=FALSE";

		String[] args = {
				"--spring.profiles.active=h2",
				"--spring.datasource.url=" + jdbcUrl,
				"--spring.h2.console.enabled=false",
				"--spring.jpa.hibernate.ddl-auto=update"
		};

		try (ConfigurableApplicationContext context = new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.NONE)
				.run(args)) {
			DataSource dataSource = context.getBean(DataSource.class);
			JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

			// Xóa sạch 10 bảng seed theo thứ tự khóa ngoại để mô phỏng DB trống sau Hibernate DDL
			clearSeedTables(jdbcTemplate);

			ResourceDatabasePopulator populator = new ResourceDatabasePopulator(
					new FileSystemResource(Path.of("seed-data.sql")));
			populator.setSqlScriptEncoding("UTF-8");

			// Chạy seed-data.sql 2 lần liên tiếp để kiểm chứng tính lũy đẳng nội tại
			populator.execute(dataSource);
			populator.execute(dataSource);

			UserAccountManagement accounts = context.getBean(UserAccountManagement.class);
			AuthenticationManagement auth = context.getBean(AuthenticationManagement.class);
			BonsaiCatalog catalog = context.getBean(BonsaiCatalog.class);
			@SuppressWarnings("unchecked")
			UniqueInventory<UniqueInventoryItem> inv = context.getBean(UniqueInventory.class);
			StockReceiptRepository receipts = context.getBean(StockReceiptRepository.class);
			VoucherRepository vouchers = context.getBean(VoucherRepository.class);
			OrderThresholdPolicyRepository policies = context.getBean(OrderThresholdPolicyRepository.class);
			BusinessTime time = context.getBean(BusinessTime.class);
			org.salespointframework.core.DataInitializer initializer =
					context.getBean("dataInitializer", org.salespointframework.core.DataInitializer.class);

			// 06 tài khoản hoạt động + vai trò + BCrypt hash khớp <username>-dev-only
			assertThat(accounts.findAll().stream().count()).isEqualTo(6);
			for (String username : EXPECTED_USERNAMES) {
				UserAccount account = accounts.findByUsername(username).orElseThrow();
				assertThat(account.isEnabled()).isTrue();
				assertThat(account.getEmail()).isEqualTo(username + "@bonsaicare.local");
				assertThat(account.getFirstname()).isNotBlank();
				assertThat(account.getLastname()).isNotBlank();
				assertThat(account.getPassword().toString()).matches(BCRYPT_PATTERN);
				assertThat(auth.matches(UnencryptedPassword.of(username + "-dev-only"), account.getPassword())).isTrue();
			}
			assertExactRoles(accounts.findByUsername("manager").orElseThrow(), Role.of("MANAGER"));
			assertExactRoles(accounts.findByUsername("staff1").orElseThrow(), Role.of("STAFF"));
			assertExactRoles(accounts.findByUsername("staff2").orElseThrow(), Role.of("STAFF"));
			assertExactRoles(accounts.findByUsername("owner").orElseThrow(), Role.of("MANAGER"), Role.of("STAFF"));
			assertExactRoles(accounts.findByUsername("customer1").orElseThrow(), Role.of("CUSTOMER"));
			assertExactRoles(accounts.findByUsername("customer2").orElseThrow(), Role.of("CUSTOMER"));

			// 08 sản phẩm + product_categories + tồn kho Metric.UNIT + 07 phiếu nhập
			assertThat(catalog.count()).isEqualTo(8);
			assertThat(catalog.findByCategory("FERTILIZER").stream().count()).isEqualTo(2);
			assertThat(catalog.findByCategory("SOIL").stream().count()).isEqualTo(2);
			assertThat(catalog.findByCategory("WATERING_CAN").stream().count()).isEqualTo(2);
			assertThat(catalog.findByCategory("PRUNING_TOOL").stream().count()).isEqualTo(2);

			Map<String, Integer> expectedStock = Map.of(
					"PB-BS01", 25,
					"PB-GN01", 18,
					"DT-01", 15,
					"DT-HC01", 20,
					"BT-01", 12,
					"BT-02", 0,
					"DC-01", 10,
					"DC-02", 8);

			Map<String, Long> expectedPrices = Map.of(
					"PB-BS01", 80_000L,
					"PB-GN01", 95_000L,
					"DT-01", 250_000L,
					"DT-HC01", 90_000L,
					"BT-01", 60_000L,
					"BT-02", 145_000L,
					"DC-01", 220_000L,
					"DC-02", 320_000L);

			assertThat(inv.count()).isEqualTo(8);
			for (String code : EXPECTED_PRODUCT_CODES) {
				BonsaiProduct product = catalog.findByProductCode(code).orElseThrow();
				assertThat(product.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);
				assertThat(product.getPriceVnd()).isEqualTo(expectedPrices.get(code));
				assertThat(product.getSuitablePlantTypes()).isNotEmpty();
				assertThat(product.getCarePurposes()).isNotEmpty();

				UniqueInventoryItem item = inv.findByProduct(product).orElseThrow();
				assertThat(item.getQuantity().getMetric()).isEqualTo(Metric.UNIT);
				assertThat(item.getQuantity().getAmount().intValueExact()).isEqualTo(expectedStock.get(code));
			}

			assertThat(catalog.findByProductCode("PB-GN01").orElseThrow().getSuitablePlantTypes())
					.containsExactly(PlantType.GENERAL);
			assertThat(catalog.findByProductCode("DT-01").orElseThrow().getExpiryDate()).isNull();
			assertThat(catalog.findByProductCode("DT-HC01").orElseThrow().getExpiryDate()).isNotNull();
			assertThat(receipts.existsByProduct(catalog.findByProductCode("BT-02").orElseThrow())).isFalse();
			assertThat(receipts.findAllByOrderByReceivedAtDesc())
					.hasSize(7)
					.allSatisfy(receipt -> {
						assertThat(UUID.fromString(receipt.getReceiptNumber())).isNotNull();
						assertThat(receipt.getStockBefore()).isZero();
						assertThat(receipt.getStockAfter()).isEqualTo(receipt.getQuantity());
						assertThat(receipt.getPerformedBy()).isEqualTo("manager");
					});

			// 04 voucher + singleton OrderThresholdPolicy (kiểm tra cả khoảng hiệu lực tương đối)
			LocalDateTime now = time.getTime();
			LocalDate today = now.toLocalDate();
			for (String datedCode : List.of("PB-BS01", "PB-GN01", "DT-HC01")) {
				assertThat(catalog.findByProductCode(datedCode).orElseThrow().getExpiryDate()).isAfter(today);
			}

			assertThat(vouchers.count()).isEqualTo(4);
			Voucher bonsai10 = vouchers.findByCode("BONSAI10").orElseThrow();
			assertThat(bonsai10.getValidFrom()).isBefore(now);
			assertThat(bonsai10.getValidTo()).isAfter(now.plusMonths(5));
			assertThat(bonsai10.isApplicable(200_000L, now)).isTrue();

			Voucher giam30k = vouchers.findByCode("GIAM30K").orElseThrow();
			assertThat(giam30k.getValidFrom()).isBefore(now);
			assertThat(giam30k.getValidTo()).isAfter(now.plusMonths(5));
			assertThat(giam30k.isApplicable(150_000L, now)).isTrue();

			Voucher old2025 = vouchers.findByCode("OLD2025").orElseThrow();
			assertThat(old2025.getValidTo()).isBefore(now);
			assertThat(old2025.isApplicable(200_000L, now)).isFalse();

			assertThat(vouchers.findByCode("OFF50K").orElseThrow().isApplicable(300_000L, now)).isFalse();

			assertThat(policies.count()).isEqualTo(1);
			OrderThresholdPolicy policy = policies.findTopByOrderByIdAsc().orElseThrow();
			assertThat(policy.isEnabled()).isTrue();
			assertThat(policy.getMinOrderAmount()).isEqualTo(500_000L);
			assertThat(policy.getDiscountAmount()).isEqualTo(20_000L);
			assertThat(policy.getLabel()).isEqualTo("Ưu đãi đơn từ 500.000 VND");

			// Kiểm chứng lũy đẳng 2 chiều: gọi tiếp DataInitializer rồi chạy lại seed-data.sql lần 3
			initializer.initialize();
			populator.execute(dataSource);

			assertThat(accounts.findAll().stream().count()).isEqualTo(6);
			assertThat(catalog.count()).isEqualTo(8);
			assertThat(inv.count()).isEqualTo(8);
			assertThat(receipts.count()).isEqualTo(7);
			assertThat(vouchers.count()).isEqualTo(4);
			assertThat(policies.count()).isEqualTo(1);
		}
	}

	@Test
	void seedDataSqlPreservesEditedRolesTagsAndExistingZeroStockProducts(@TempDir Path tempDir) {
		String dbPath = tempDir.resolve("bonsaicare-sql-preserve-it").toAbsolutePath().toString().replace('\\', '/');
		String jdbcUrl = "jdbc:h2:file:" + dbPath + ";AUTO_SERVER=FALSE";

		String[] args = {
				"--spring.profiles.active=h2",
				"--spring.datasource.url=" + jdbcUrl,
				"--spring.h2.console.enabled=false",
				"--spring.jpa.hibernate.ddl-auto=update"
		};

		try (ConfigurableApplicationContext context = new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.NONE)
				.run(args)) {
			DataSource dataSource = context.getBean(DataSource.class);
			JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
			UserAccountManagement accounts = context.getBean(UserAccountManagement.class);
			BonsaiCatalog catalog = context.getBean(BonsaiCatalog.class);
			@SuppressWarnings("unchecked")
			UniqueInventory<UniqueInventoryItem> inv = context.getBean(UniqueInventory.class);
			StockReceiptRepository receipts = context.getBean(StockReceiptRepository.class);
			BusinessTime time = context.getBean(BusinessTime.class);

			ResourceDatabasePopulator populator = new ResourceDatabasePopulator(
					new FileSystemResource(Path.of("seed-data.sql")));
			populator.setSqlScriptEncoding("UTF-8");

			// Trường hợp 1: Đã seed rồi chỉnh sửa quyền owner & tag PB-GN01, chạy lại SQL phải giữ nguyên
			clearSeedTables(jdbcTemplate);
			populator.execute(dataSource);

			UserAccount owner = accounts.findByUsername("owner").orElseThrow();
			assertThat(owner.remove(Role.of("MANAGER"))).isTrue();
			accounts.save(owner);
			assertExactRoles(accounts.findByUsername("owner").orElseThrow(), Role.of("STAFF"));

			BonsaiProduct pbGn01 = catalog.findByProductCode("PB-GN01").orElseThrow();
			pbGn01.setSuitablePlantTypes(Set.of(PlantType.BONSAI));
			pbGn01.setCarePurposes(Set.of(CarePurpose.ROOT_FLOWER_BOOST));
			catalog.save(pbGn01);

			populator.execute(dataSource);

			assertExactRoles(accounts.findByUsername("owner").orElseThrow(), Role.of("STAFF"));
			BonsaiProduct pbGn01After = catalog.findByProductCode("PB-GN01").orElseThrow();
			assertThat(pbGn01After.getSuitablePlantTypes()).containsExactly(PlantType.BONSAI);
			assertThat(pbGn01After.getCarePurposes()).containsExactly(CarePurpose.ROOT_FLOWER_BOOST);

			// Trường hợp 2: Tài khoản owner (UUID khác, chỉ STAFF) và PB-BS01 (tồn 0, không phiếu nhập) đã tồn tại trước khi chạy SQL
			clearSeedTables(jdbcTemplate);

			accounts.create(
					"owner",
					UnencryptedPassword.of("CustomOwner#1"),
					"owner@bonsaicare.local",
					Role.of("STAFF"));

			BonsaiProduct preExistingPbBs01 = catalog.save(new BonsaiProduct(
					"PB-BS01",
					"Phân hữu cơ vi sinh hiện có",
					BonsaiCurrencies.vnd(80_000L),
					ProductCategory.FERTILIZER,
					SaleUnit.BAG,
					"Túi 1 kg",
					Set.of(PlantType.BONSAI),
					Set.of(CarePurpose.NUTRITION),
					time.getTime().toLocalDate().plusMonths(12),
					"Sản phẩm đã tồn tại với tồn bằng 0"));
			inv.save(new UniqueInventoryItem(preExistingPbBs01, Quantity.of(0)));

			populator.execute(dataSource);

			assertThat(accounts.findAll().stream().count()).isEqualTo(6);
			assertExactRoles(accounts.findByUsername("owner").orElseThrow(), Role.of("STAFF"));

			assertThat(catalog.count()).isEqualTo(8);
			assertThat(inv.count()).isEqualTo(8);

			BonsaiProduct reloadedPbBs01 = catalog.findByProductCode("PB-BS01").orElseThrow();
			assertThat(inv.findByProduct(reloadedPbBs01).orElseThrow().getQuantity().getAmount().intValueExact())
					.isZero();
			assertThat(receipts.existsByProduct(reloadedPbBs01)).isFalse();

			BonsaiProduct bt02 = catalog.findByProductCode("BT-02").orElseThrow();
			assertThat(inv.findByProduct(bt02).orElseThrow().getQuantity().getAmount().intValueExact()).isZero();
			assertThat(receipts.existsByProduct(bt02)).isFalse();

			Map<String, Integer> newlySeededStock = Map.of(
					"PB-GN01", 18,
					"DT-01", 15,
					"DT-HC01", 20,
					"BT-01", 12,
					"DC-01", 10,
					"DC-02", 8);
			for (Map.Entry<String, Integer> entry : newlySeededStock.entrySet()) {
				BonsaiProduct product = catalog.findByProductCode(entry.getKey()).orElseThrow();
				assertThat(inv.findByProduct(product).orElseThrow().getQuantity().getAmount().intValueExact())
						.isEqualTo(entry.getValue());
				assertThat(receipts.existsByProduct(product)).isTrue();
			}
			assertThat(receipts.findAllByOrderByReceivedAtDesc()).hasSize(6);
		}
	}

	@Test
	void mysqlProfileRequiresEnvPasswordsUnlessDemoModeExplicitlyEnabled(@TempDir Path tempDir) throws Exception {
		String dbPath = tempDir.resolve("bonsaicare-mysql-profile-it").toAbsolutePath().toString().replace('\\', '/');
		String jdbcUrl = "jdbc:h2:file:" + dbPath + ";AUTO_SERVER=FALSE";

		String[] missingConfigArgs = {
				"--spring.profiles.active=mysql",
				"--spring.datasource.url=" + jdbcUrl,
				"--spring.datasource.driver-class-name=org.h2.Driver",
				"--spring.datasource.username=sa",
				"--spring.datasource.password=",
				"--spring.h2.console.enabled=false",
				"--spring.jpa.hibernate.ddl-auto=update",
				"--" + DataInitializer.ENV_MANAGER_PASSWORD + "=",
				"--" + DataInitializer.ENV_STAFF1_PASSWORD + "=",
				"--" + DataInitializer.ENV_STAFF2_PASSWORD + "=",
				"--" + DataInitializer.ENV_OWNER_PASSWORD + "=",
				"--" + DataInitializer.ENV_MANAGER_STAFF_PASSWORD + "=",
				"--" + DataInitializer.ENV_CUSTOMER1_PASSWORD + "=",
				"--" + DataInitializer.ENV_CUSTOMER2_PASSWORD + "=",
				"--" + DataInitializer.ENV_ALLOW_DEMO_PASSWORDS + "=",
				"--" + DataInitializer.PROP_ALLOW_DEMO_PASSWORDS + "="
		};

		assertThatThrownBy(() -> new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.NONE)
				.run(missingConfigArgs))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining(DataInitializer.ENV_MANAGER_PASSWORD)
				.hasMessageContaining(DataInitializer.PROP_ALLOW_DEMO_PASSWORDS);

		try (Connection connection = DriverManager.getConnection(jdbcUrl, "sa", "");
				Statement statement = connection.createStatement();
				ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM user_account")) {
			assertThat(rs.next()).isTrue();
			assertThat(rs.getInt(1)).isZero();
		}

		String[] demoEnabledArgs = {
				"--spring.profiles.active=mysql",
				"--spring.datasource.url=" + jdbcUrl,
				"--spring.datasource.driver-class-name=org.h2.Driver",
				"--spring.datasource.username=sa",
				"--spring.datasource.password=",
				"--spring.h2.console.enabled=false",
				"--spring.jpa.hibernate.ddl-auto=update",
				"--" + DataInitializer.ENV_MANAGER_PASSWORD + "=",
				"--" + DataInitializer.ENV_STAFF1_PASSWORD + "=",
				"--" + DataInitializer.ENV_STAFF2_PASSWORD + "=",
				"--" + DataInitializer.ENV_OWNER_PASSWORD + "=",
				"--" + DataInitializer.ENV_MANAGER_STAFF_PASSWORD + "=",
				"--" + DataInitializer.ENV_CUSTOMER1_PASSWORD + "=",
				"--" + DataInitializer.ENV_CUSTOMER2_PASSWORD + "=",
				"--" + DataInitializer.ENV_ALLOW_DEMO_PASSWORDS + "=",
				"--" + DataInitializer.PROP_ALLOW_DEMO_PASSWORDS + "=true"
		};

		try (ConfigurableApplicationContext context = new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.NONE)
				.run(demoEnabledArgs)) {
			UserAccountManagement accounts = context.getBean(UserAccountManagement.class);
			AuthenticationManagement auth = context.getBean(AuthenticationManagement.class);

			assertThat(accounts.findAll().stream().count()).isEqualTo(6);
			UserAccount manager = accounts.findByUsername("manager").orElseThrow();
			assertThat(auth.matches(UnencryptedPassword.of("manager-dev-only"), manager.getPassword())).isTrue();
		}
	}

	@Test
	void restartingWithRenamedUsernameAndDuplicateEmailPreservesExistingAccount(@TempDir Path tempDir) {
		String dbPath = tempDir.resolve("bonsaicare-dup-email-it").toAbsolutePath().toString().replace('\\', '/');
		String jdbcUrl = "jdbc:h2:file:" + dbPath + ";AUTO_SERVER=FALSE";

		String[] args = {
				"--spring.profiles.active=h2",
				"--spring.datasource.url=" + jdbcUrl,
				"--spring.h2.console.enabled=false",
				"--spring.jpa.hibernate.ddl-auto=update"
		};

		String originalHash;
		try (ConfigurableApplicationContext firstBoot = new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.NONE)
				.run(args)) {
			UserAccountManagement firstAccounts = firstBoot.getBean(UserAccountManagement.class);
			UserAccount customer1 = firstAccounts.findByUsername("customer1").orElseThrow();
			originalHash = customer1.getPassword().toString();
			customer1.setUsername("customer1_renamed");
			firstAccounts.save(customer1);

			assertThat(firstAccounts.findByUsername("customer1")).isEmpty();
			assertThat(firstAccounts.findByUsername("customer1_renamed"))
					.isPresent()
					.get()
					.extracting(UserAccount::getEmail)
					.isEqualTo("customer1@bonsaicare.local");
		}

		try (ConfigurableApplicationContext secondBoot = new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.NONE)
				.run(args)) {
			UserAccountManagement secondAccounts = secondBoot.getBean(UserAccountManagement.class);
			org.salespointframework.core.DataInitializer secondInitializer =
					secondBoot.getBean("dataInitializer", org.salespointframework.core.DataInitializer.class);

			secondInitializer.initialize();

			assertThat(secondAccounts.findAll().stream().count()).isEqualTo(6);
			assertThat(secondAccounts.findByUsername("customer1")).isEmpty();

			UserAccount renamed = secondAccounts.findByUsername("customer1_renamed").orElseThrow();
			assertThat(renamed.getEmail()).isEqualTo("customer1@bonsaicare.local");
			assertThat(renamed.getPassword().toString()).isEqualTo(originalHash);
			assertExactRoles(renamed, Role.of("CUSTOMER"));
		}
	}

	private static void clearSeedTables(JdbcTemplate jdbcTemplate) {
		for (String table : List.of(
				"stock_receipt",
				"unique_inventory_item",
				"product_categories",
				"product_plant_type",
				"product_care_purpose",
				"product",
				"user_account_roles",
				"user_account",
				"voucher",
				"order_threshold_policy")) {
			jdbcTemplate.update("DELETE FROM " + table);
		}
	}

	private static void assertExactRoles(UserAccount account, Role... expectedRoles) {
		assertThat(account.getRoles().toList()).containsExactlyInAnyOrder(expectedRoles);
	}

}
