package com.oosd.bonsaicare.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import com.oosd.bonsaicare.BonsaicareApplication;
import com.oosd.bonsaicare.dto.CheckoutResult;
import com.oosd.bonsaicare.dto.OrderDetailView;
import com.oosd.bonsaicare.dto.ProductCreateRequest;
import com.oosd.bonsaicare.dto.ProductDetailView;
import com.oosd.bonsaicare.dto.VoucherRequest;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;
import com.oosd.bonsaicare.repository.StockReceiptRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;
import com.oosd.bonsaicare.service.InventoryService;
import com.oosd.bonsaicare.service.OrderQueryService;
import com.oosd.bonsaicare.service.ProductService;
import com.oosd.bonsaicare.service.SalesService;
import com.oosd.bonsaicare.service.VoucherService;
import com.oosd.bonsaicare.service.payment.PaymentRequest;

/**
 * Kiểm thử tích hợp tắt/khởi động lại hoàn chỉnh trên H2 file cục bộ ({@code ./data/bonsaicare.mv.db})
 * xuyên suốt đủ 04 nghiệp vụ: Tạo sản phẩm, Nhập kho, Tạo voucher và Đặt đơn ({@code COMPLETED} & {@code CANCELED})
 * ({@code TASK-77}, {@code TC-NFR-04}, {@code NFR-04}, {@code A-09}).
 */
class NfrPersistenceRestartIntegrationTest {

	private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

	@Test
	@SuppressWarnings("unchecked")
	void tcNfr04_fullBusinessLifecyclePersistsAcrossH2FileRestartsWithZeroDataLossOrDuplicateSeed(
			@TempDir Path tempDir) {
		String dbPath = tempDir.resolve("bonsaicare-nfr04-full").toString().replace("\\", "/");
		String jdbcUrl = "jdbc:h2:file:" + dbPath + ";DB_CLOSE_ON_EXIT=FALSE";

		String productCode = "NFR04-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		String voucherCode = "SAVE04" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
		String receiptNumber;
		String completedOrderId;
		String completedOrderCode;
		String canceledOrderId;
		String canceledOrderCode;

		long usersCount;
		long productsCount;
		long inventoryCount;
		long receiptsCount;
		long vouchersCount;
		long policiesCount;
		long ordersCount;

		// Chu kỳ 1: Khởi động ứng dụng lần 1 với profile h2 -> tạo SP, nhập kho, tạo voucher, đặt 2 đơn -> tắt ứng dụng
		try (ConfigurableApplicationContext ctx1 = startH2FileContext(jdbcUrl)) {
			assertThat(TimeZone.getDefault().toZoneId()).isEqualTo(VN_ZONE);

			ProductService productService = ctx1.getBean(ProductService.class);
			InventoryService inventoryService = ctx1.getBean(InventoryService.class);
			VoucherService voucherService = ctx1.getBean(VoucherService.class);
			SalesService salesService = ctx1.getBean(SalesService.class);
			UserAccountManagement userAccountManagement = ctx1.getBean(UserAccountManagement.class);
			BonsaiCatalog catalog = ctx1.getBean(BonsaiCatalog.class);
			UniqueInventory<UniqueInventoryItem> inventory = ctx1.getBean(UniqueInventory.class);
			StockReceiptRepository receiptRepo = ctx1.getBean(StockReceiptRepository.class);
			VoucherRepository voucherRepo = ctx1.getBean(VoucherRepository.class);
			OrderThresholdPolicyRepository policyRepo = ctx1.getBean(OrderThresholdPolicyRepository.class);
			OrderManagement<BonsaiOrder> orderManagement = ctx1.getBean(OrderManagement.class);
			BusinessTime businessTime = ctx1.getBean(BusinessTime.class);

			LocalDateTime now = businessTime.getTime();
			LocalDate today = now.toLocalDate();
			UserAccount manager = userAccountManagement.findByUsername("manager").orElseThrow();
			UserAccount staff1 = userAccountManagement.findByUsername("staff1").orElseThrow();

			// 1. Tạo sản phẩm + 2. Nhập kho 15 đơn vị + 3. Tạo voucher (dưới vai trò MANAGER)
			ProductDetailView createdProduct;
			StockReceipt savedReceipt;
			Voucher savedVoucher;
			try {
				authenticate("manager", "ROLE_MANAGER");

				ProductCreateRequest productReq = new ProductCreateRequest();
				productReq.setProductCode(productCode);
				productReq.setName("Phân hữu cơ kiểm thử bền vững NFR-04");
				productReq.setPrice(180_000L);
				productReq.setCategory(ProductCategory.FERTILIZER);
				productReq.setSaleUnit(SaleUnit.BAG);
				productReq.setPackagingSpec("Túi 1 kg");
				productReq.setSuitablePlantTypes(Set.of(PlantType.BONSAI));
				productReq.setCarePurposes(Set.of(CarePurpose.NUTRITION));
				productReq.setExpiryDate(today.plusMonths(8));
				productReq.setDescription("Kiểm thử tắt/khởi động lại H2 file");
				createdProduct = productService.createProduct(productReq);

				savedReceipt = inventoryService.restock(createdProduct.id(), 15, "Nhập lô kiểm thử NFR-04", manager);
				receiptNumber = savedReceipt.getReceiptNumber();
				assertThat(savedReceipt.getStockBefore()).isZero();
				assertThat(savedReceipt.getStockAfter()).isEqualTo(15);

				VoucherRequest voucherReq = new VoucherRequest();
				voucherReq.setCode(voucherCode);
				voucherReq.setDescription("Giảm 10% tối đa 50.000đ cho kiểm thử NFR-04");
				voucherReq.setDiscountType(DiscountType.PERCENTAGE);
				voucherReq.setDiscountValue(10L);
				voucherReq.setMaxDiscountAmount(50_000L);
				voucherReq.setMinOrderAmount(200_000L);
				voucherReq.setValidFrom(now.minusDays(1));
				voucherReq.setValidTo(now.plusMonths(3));
				voucherReq.setActive(true);
				savedVoucher = voucherService.createVoucher(voucherReq);
				assertThat(savedVoucher.getCode()).isEqualTo(voucherCode);
			} finally {
				SecurityContextHolder.clearContext();
			}

			// 4. Đặt 01 đơn COMPLETED (áp voucher + ngưỡng đơn, thẻ tín dụng) và 01 đơn CANCELED (QR thất bại)
			try {
				authenticate("staff1", "ROLE_STAFF");

				BonsaiProduct dbProduct = catalog.findById(createdProduct.id()).orElseThrow();
				Cart cart1 = new Cart();
				cart1.addOrUpdateItem(dbProduct, Quantity.of(3)); // 540.000 đ -> giảm voucher 50k + ngưỡng 20k = 470k
				PaymentRequest cardPayment = PaymentRequest.creditCard(
								null, "4532015112830366", "LE THI BEN VUNG", "12/30", "812", true)
						.withCustomer("Lê Thị Bền Vững", "0912345678");
				CheckoutResult completed = salesService.checkout(cart1, voucherCode, cardPayment, null, staff1);
				assertThat(completed.completed()).isTrue();
				completedOrderId = completed.orderIdValue();
				completedOrderCode = completed.orderCode();

				Cart cart2 = new Cart();
				cart2.addOrUpdateItem(dbProduct, Quantity.of(1));
				String qrSessionId = UUID.randomUUID().toString();
				PaymentRequest failedQr = PaymentRequest.bankTransferQr(null, qrSessionId, qrSessionId, true, false);
				CheckoutResult canceled = salesService.checkout(cart2, null, failedQr, qrSessionId, staff1);
				assertThat(canceled.completed()).isFalse();
				canceledOrderId = canceled.orderIdValue();
				canceledOrderCode = canceled.orderCode();
			} finally {
				SecurityContextHolder.clearContext();
			}

			usersCount = userAccountManagement.findAll().stream().count();
			productsCount = catalog.count();
			inventoryCount = inventory.findAll().stream().count();
			receiptsCount = receiptRepo.count();
			vouchersCount = voucherRepo.count();
			policiesCount = policyRepo.count();
			ordersCount = orderManagement.findBy(OrderStatus.COMPLETED).stream().count()
					+ orderManagement.findBy(OrderStatus.CANCELED).stream().count();

			assertThat(ordersCount).isGreaterThanOrEqualTo(2);
		}

		// Chu kỳ 2: Khởi động lại ứng dụng trên đúng tệp H2 file đó -> xác minh 0 mất dữ liệu, 0 trùng seed
		try (ConfigurableApplicationContext ctx2 = startH2FileContext(jdbcUrl)) {
			assertThat(TimeZone.getDefault().toZoneId()).isEqualTo(VN_ZONE);

			UserAccountManagement userAccountManagement = ctx2.getBean(UserAccountManagement.class);
			BonsaiCatalog catalog = ctx2.getBean(BonsaiCatalog.class);
			UniqueInventory<UniqueInventoryItem> inventory = ctx2.getBean(UniqueInventory.class);
			StockReceiptRepository receiptRepo = ctx2.getBean(StockReceiptRepository.class);
			VoucherRepository voucherRepo = ctx2.getBean(VoucherRepository.class);
			OrderThresholdPolicyRepository policyRepo = ctx2.getBean(OrderThresholdPolicyRepository.class);
			OrderManagement<BonsaiOrder> orderManagement = ctx2.getBean(OrderManagement.class);
			OrderQueryService orderQueryService = ctx2.getBean(OrderQueryService.class);

			// 0 trùng lặp seed & 0 mất bản ghi trên toàn bộ 7 bảng trọng yếu
			assertThat(userAccountManagement.findAll().stream().count()).isEqualTo(usersCount);
			assertThat(catalog.count()).isEqualTo(productsCount);
			assertThat(inventory.findAll().stream().count()).isEqualTo(inventoryCount);
			assertThat(receiptRepo.count()).isEqualTo(receiptsCount);
			assertThat(voucherRepo.count()).isEqualTo(vouchersCount);
			assertThat(policyRepo.count()).isEqualTo(policiesCount);
			long ordersCountAfterRestart = orderManagement.findBy(OrderStatus.COMPLETED).stream().count()
					+ orderManagement.findBy(OrderStatus.CANCELED).stream().count();
			assertThat(ordersCountAfterRestart).isEqualTo(ordersCount);

			// Xác minh sản phẩm, tồn kho sau bán (15 - 3 = 12, đơn CANCELED tồn ròng = 0) & phiếu nhập
			BonsaiProduct reloadedProduct = catalog.findByProductCode(productCode).orElseThrow();
			assertThat(reloadedProduct.getPriceVnd()).isEqualTo(180_000L);
			assertThat(inventory.findByProductIdentifier(reloadedProduct.getId()))
					.isPresent()
					.get()
					.satisfies(item -> assertThat(item.getQuantity()).isEqualTo(Quantity.of(12)));
			assertThat(receiptRepo.findByReceiptNumber(receiptNumber))
					.isPresent()
					.get()
					.satisfies(receipt -> {
						assertThat(receipt.getQuantity()).isEqualTo(15);
						assertThat(receipt.getStockBefore()).isZero();
						assertThat(receipt.getStockAfter()).isEqualTo(15);
					});

			// Xác minh voucher còn nguyên vẹn
			assertThat(voucherRepo.findByCode(voucherCode))
					.isPresent()
					.get()
					.satisfies(v -> {
						assertThat(v.isActive()).isTrue();
						assertThat(v.getDiscountValue()).isEqualTo(10L);
						assertThat(v.getMaxDiscountAmount()).isEqualTo(50_000L);
					});

			// Xác minh cả 2 đơn hàng qua OrderQueryService (open-in-view=false, bản chụp nguyên vẹn)
			UserAccount manager = userAccountManagement.findByUsername("manager").orElseThrow();
			try {
				authenticate("manager", "ROLE_MANAGER");

				OrderDetailView completedDetail = orderQueryService.getOrderDetail(completedOrderId, manager);
				assertThat(completedDetail.orderCode()).isEqualTo(completedOrderCode);
				assertThat(completedDetail.status()).isEqualTo(OrderStatus.COMPLETED);
				assertThat(completedDetail.paymentStatus()).isEqualTo(PaymentStatus.PAID);
				assertThat(completedDetail.subtotalAmount()).isEqualTo(540_000L);
				assertThat(completedDetail.totalDiscountAmount()).isEqualTo(70_000L);
				assertThat(completedDetail.payableTotal()).isEqualTo(470_000L);
				assertThat(completedDetail.appliedVoucherCode()).isEqualTo(voucherCode);
				assertThat(completedDetail.customerName()).isEqualTo("Lê Thị Bền Vững");
				assertThat(completedDetail.customerPhone()).isEqualTo("0912345678");
				assertThat(completedDetail.items()).hasSize(1);

				OrderDetailView canceledDetail = orderQueryService.getOrderDetail(canceledOrderId, manager);
				assertThat(canceledDetail.orderCode()).isEqualTo(canceledOrderCode);
				assertThat(canceledDetail.status()).isEqualTo(OrderStatus.CANCELED);
				assertThat(canceledDetail.paymentStatus()).isEqualTo(PaymentStatus.FAILED);
				assertThat(canceledDetail.cancelReason()).isNotBlank();
			} finally {
				SecurityContextHolder.clearContext();
			}
		}
	}

	@Test
	@SuppressWarnings("unchecked")
	void tcNfr04_mysqlCompatibilityModePersistsAndAvoidsDuplicateSeedAcrossRestarts(@TempDir Path tempDir) {
		String dbPath = tempDir.resolve("bonsaicare-nfr04-mysql-mode").toString().replace("\\", "/");
		String mysqlModeJdbcUrl = "jdbc:h2:file:" + dbPath + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_ON_EXIT=FALSE";

		long usersCount;
		long productsCount;
		long receiptsCount;
		long vouchersCount;
		long policiesCount;

		try (ConfigurableApplicationContext ctx1 = startMysqlCompatibleContext(mysqlModeJdbcUrl)) {
			UserAccountManagement userAccountManagement = ctx1.getBean(UserAccountManagement.class);
			BonsaiCatalog catalog = ctx1.getBean(BonsaiCatalog.class);
			StockReceiptRepository receiptRepo = ctx1.getBean(StockReceiptRepository.class);
			VoucherRepository voucherRepo = ctx1.getBean(VoucherRepository.class);
			OrderThresholdPolicyRepository policyRepo = ctx1.getBean(OrderThresholdPolicyRepository.class);

			usersCount = userAccountManagement.findAll().stream().count();
			productsCount = catalog.count();
			receiptsCount = receiptRepo.count();
			vouchersCount = voucherRepo.count();
			policiesCount = policyRepo.count();

			assertThat(usersCount).isGreaterThanOrEqualTo(4);
			assertThat(productsCount).isGreaterThanOrEqualTo(8);
			assertThat(receiptsCount).isGreaterThanOrEqualTo(7);
			assertThat(vouchersCount).isGreaterThanOrEqualTo(4);
			assertThat(policiesCount).isEqualTo(1);
		}

		try (ConfigurableApplicationContext ctx2 = startMysqlCompatibleContext(mysqlModeJdbcUrl)) {
			UserAccountManagement userAccountManagement = ctx2.getBean(UserAccountManagement.class);
			BonsaiCatalog catalog = ctx2.getBean(BonsaiCatalog.class);
			StockReceiptRepository receiptRepo = ctx2.getBean(StockReceiptRepository.class);
			VoucherRepository voucherRepo = ctx2.getBean(VoucherRepository.class);
			OrderThresholdPolicyRepository policyRepo = ctx2.getBean(OrderThresholdPolicyRepository.class);

			assertThat(userAccountManagement.findAll().stream().count()).isEqualTo(usersCount);
			assertThat(catalog.count()).isEqualTo(productsCount);
			assertThat(receiptRepo.count()).isEqualTo(receiptsCount);
			assertThat(voucherRepo.count()).isEqualTo(vouchersCount);
			assertThat(policyRepo.count()).isEqualTo(policiesCount);
		}
	}

	private static ConfigurableApplicationContext startMysqlCompatibleContext(String jdbcUrl) {
		return new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.NONE)
				.profiles("mysql")
				.run(
						"--spring.datasource.url=" + jdbcUrl,
						"--spring.datasource.driver-class-name=org.h2.Driver",
						"--spring.datasource.username=sa",
						"--spring.datasource.password=",
						"--spring.h2.console.enabled=false",
						"--spring.jpa.hibernate.ddl-auto=update",
						"--spring.jpa.open-in-view=false",
						"--spring.jpa.properties.hibernate.jdbc.time_zone=Asia/Ho_Chi_Minh",
						"--BONSAICARE_SEED_MANAGER_PASSWORD=mysql-test-manager-pass",
						"--BONSAICARE_SEED_STAFF1_PASSWORD=mysql-test-staff1-pass",
						"--BONSAICARE_SEED_STAFF2_PASSWORD=mysql-test-staff2-pass",
						"--BONSAICARE_SEED_OWNER_PASSWORD=mysql-test-owner-pass");
	}

	private static ConfigurableApplicationContext startH2FileContext(String jdbcUrl) {
		return new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.NONE)
				.profiles("h2")
				.run(
						"--spring.datasource.url=" + jdbcUrl,
						"--spring.h2.console.enabled=false",
						"--spring.jpa.hibernate.ddl-auto=update",
						"--spring.jpa.open-in-view=false",
						"--spring.jpa.properties.hibernate.jdbc.time_zone=Asia/Ho_Chi_Minh");
	}

	private static void authenticate(String username, String... roles) {
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken(
						username,
						"N/A",
						AuthorityUtils.createAuthorityList(roles)));
	}

}
