package com.oosd.bonsaicare.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;

import com.oosd.bonsaicare.dto.CheckoutResult;
import com.oosd.bonsaicare.exception.InsufficientStockException;
import com.oosd.bonsaicare.integration.support.ConcurrentBarrierRunner;
import com.oosd.bonsaicare.integration.support.ConcurrentBarrierRunner.NamedTask;
import com.oosd.bonsaicare.integration.support.ConcurrentBarrierRunner.WorkerOutcome;
import com.oosd.bonsaicare.integration.support.OrderAndPciAssertions;
import com.oosd.bonsaicare.integration.support.PaymentFormPayloadFactory;
import com.oosd.bonsaicare.integration.support.SalesIntegrationTestFixture;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;
import com.oosd.bonsaicare.repository.StockReceiptRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;
import com.oosd.bonsaicare.service.InventoryService;
import com.oosd.bonsaicare.service.SalesService;

@SpringBootTest
@ActiveProfiles("test")
class ConcurrencyCheckoutRestockIntegrationTest {

	private static final Duration CONCURRENCY_TIMEOUT = Duration.ofSeconds(15);

	@Autowired
	private SalesService salesService;

	@Autowired
	private InventoryService inventoryService;

	@Autowired
	private BonsaiCatalog bonsaiCatalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private OrderManagement<BonsaiOrder> orderManagement;

	@Autowired
	private StockReceiptRepository stockReceiptRepository;

	@Autowired
	private VoucherRepository voucherRepository;

	@Autowired
	private OrderThresholdPolicyRepository thresholdPolicyRepository;

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private BusinessTime businessTime;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private SalesIntegrationTestFixture fixture;
	private OrderAndPciAssertions orderAssertions;

	@BeforeEach
	void setUp() {
		fixture = new SalesIntegrationTestFixture(
				bonsaiCatalog,
				inventory,
				orderManagement,
				stockReceiptRepository,
				voucherRepository,
				thresholdPolicyRepository,
				userAccountManagement,
				businessTime);
		orderAssertions = new OrderAndPciAssertions(orderManagement, transactionManager, jdbcTemplate);
		fixture.ensureDefaultThresholdPolicy();
	}

	@AfterEach
	void tearDown() {
		fixture.cleanupAll();
	}

	@Test
	void twoStaffCheckoutLastUnitConcurrently_exactlyOneSucceedsAndStockNeverNegative() throws Exception {
		BonsaiProduct lastUnitProduct = fixture.createActiveToolProduct(
				"CC-LAST", "Kéo tỉa mini đơn vị cuối", 150_000L, 1);
		UserAccount staff1 = fixture.requireAccount("staff1");
		UserAccount staff2 = fixture.requireAccount("staff2");

		Cart staff1Cart = cartWith(lastUnitProduct, 1);
		Cart staff2Cart = cartWith(lastUnitProduct, 1);
		long completedBefore = fixture.countOrdersByStatus(OrderStatus.COMPLETED);

		List<WorkerOutcome<CheckoutResult>> outcomes = ConcurrentBarrierRunner.runConcurrently(
				List.of(
						new NamedTask<>(
								"staff1-checkout",
								"staff1",
								List.of("STAFF"),
								() -> salesService.checkout(
										staff1Cart,
										null,
										PaymentFormPayloadFactory.cashPaymentRequest(150_000L, 200_000L),
										null,
										staff1)),
						new NamedTask<>(
								"staff2-checkout",
								"staff2",
								List.of("STAFF"),
								() -> salesService.checkout(
										staff2Cart,
										null,
										PaymentFormPayloadFactory.cashPaymentRequest(150_000L, 200_000L),
										null,
										staff2))),
				CONCURRENCY_TIMEOUT);

		List<WorkerOutcome<CheckoutResult>> successes = outcomes.stream()
				.filter(WorkerOutcome::isSuccess)
				.toList();
		List<WorkerOutcome<CheckoutResult>> failures = outcomes.stream()
				.filter(WorkerOutcome::isFailure)
				.toList();

		for (WorkerOutcome<CheckoutResult> success : successes) {
			fixture.trackOrder(success.value().orderId());
		}

		assertThat(successes).hasSize(1);
		assertThat(failures).hasSize(1);
		assertThat(failures.get(0).failure()).isInstanceOf(InsufficientStockException.class);

		CheckoutResult winner = successes.get(0).value();
		String winnerUsername = successes.get(0).workerName().startsWith("staff1") ? "staff1" : "staff2";
		Cart loserCart = winnerUsername.equals("staff1") ? staff2Cart : staff1Cart;

		assertThat(winner.completed()).isTrue();
		orderAssertions.assertCompletedOrder(
				winner.orderId(), winnerUsername, PaymentMethodType.CASH, 150_000L, 0L, 150_000L);
		assertThat(loserCart).isNotEmpty();
		assertThat(fixture.currentStockOf(lastUnitProduct.getId())).isZero();
		assertThat(fixture.countOrdersByStatus(OrderStatus.COMPLETED)).isEqualTo(completedBefore + 1);
	}

	@Test
	void managerRestockAndStaffCheckoutConcurrently_preserveExactStockAndReceiptInvariants() throws Exception {
		int initialStock = 5;
		int restockQuantity = 10;
		int soldPerStaff = 2;
		BonsaiProduct product = fixture.createActiveToolProduct(
				"CC-RSTK", "Đất trồng Akadama đồng thời", 100_000L, initialStock);
		UserAccount manager = fixture.requireAccount("manager");
		UserAccount staff1 = fixture.requireAccount("staff1");
		UserAccount staff2 = fixture.requireAccount("staff2");

		Cart staff1Cart = cartWith(product, soldPerStaff);
		Cart staff2Cart = cartWith(product, soldPerStaff);

		List<WorkerOutcome<Object>> outcomes = ConcurrentBarrierRunner.runConcurrently(
				List.of(
						new NamedTask<>(
								"manager-restock",
								"manager",
								List.of("MANAGER"),
								() -> inventoryService.restock(
										product.getId(),
										restockQuantity,
										"Nhập kho song song với checkout TC-SAL-07",
										manager)),
						new NamedTask<>(
								"staff1-checkout",
								"staff1",
								List.of("STAFF"),
								() -> salesService.checkout(
										staff1Cart,
										null,
										PaymentFormPayloadFactory.cashPaymentRequest(200_000L, 200_000L),
										null,
										staff1)),
						new NamedTask<>(
								"staff2-checkout",
								"staff2",
								List.of("STAFF"),
								() -> salesService.checkout(
										staff2Cart,
										null,
										PaymentFormPayloadFactory.cashPaymentRequest(200_000L, 200_000L),
										null,
										staff2))),
				CONCURRENCY_TIMEOUT);

		StockReceipt receipt = null;
		int completedSalesCount = 0;
		for (WorkerOutcome<Object> outcome : outcomes) {
			assertThat(outcome.failure())
					.as("Worker %s không được lỗi hoặc deadlock", outcome.workerName())
					.isNull();
			if (outcome.value() instanceof StockReceipt savedReceipt) {
				receipt = savedReceipt;
				fixture.trackReceipt(savedReceipt.getId());
			} else if (outcome.value() instanceof CheckoutResult result) {
				fixture.trackOrder(result.orderId());
				assertThat(result.completed()).isTrue();
				completedSalesCount++;
			}
		}

		assertThat(receipt).isNotNull();
		assertThat(completedSalesCount).isEqualTo(2);
		assertThat(receipt.getQuantity()).isEqualTo(restockQuantity);
		assertThat(receipt.getStockAfter()).isEqualTo(receipt.getStockBefore() + restockQuantity);
		assertThat(receipt.getStockBefore()).isIn(
				initialStock,
				initialStock - soldPerStaff,
				initialStock - (2 * soldPerStaff));

		int expectedFinalStock = initialStock + restockQuantity - (2 * soldPerStaff);
		assertThat(fixture.currentStockOf(product.getId())).isEqualTo(expectedFinalStock);
	}

	@Test
	void oppositeOrderMultiSkuCheckout_avoidsDeadlockViaAscendingProductIdLocking() throws Exception {
		int rounds = 5;
		int initialStockPerSku = rounds * 2;
		BonsaiProduct first = fixture.createActiveToolProduct("CC-DL-A", "Chậu bonsai mã A", 100_000L,
				initialStockPerSku);
		BonsaiProduct second = fixture.createActiveToolProduct("CC-DL-B", "Chậu bonsai mã B", 120_000L,
				initialStockPerSku);

		boolean firstLower = first.getId().toString().compareTo(second.getId().toString()) <= 0;
		BonsaiProduct lowerIdProduct = firstLower ? first : second;
		BonsaiProduct higherIdProduct = firstLower ? second : first;

		UserAccount staff1 = fixture.requireAccount("staff1");
		UserAccount staff2 = fixture.requireAccount("staff2");
		long orderSubtotal = lowerIdProduct.getPriceVnd() + higherIdProduct.getPriceVnd();

		for (int round = 1; round <= rounds; round++) {
			Cart ascendingCart = cartWithTwo(lowerIdProduct, higherIdProduct);
			Cart descendingCart = cartWithTwo(higherIdProduct, lowerIdProduct);

			List<WorkerOutcome<CheckoutResult>> outcomes = ConcurrentBarrierRunner.runConcurrently(
					List.of(
							new NamedTask<>(
									"staff1-round-" + round,
									"staff1",
									List.of("STAFF"),
									() -> salesService.checkout(
											ascendingCart,
											null,
											PaymentFormPayloadFactory.cashPaymentRequest(orderSubtotal, orderSubtotal),
											null,
											staff1)),
							new NamedTask<>(
									"staff2-round-" + round,
									"staff2",
									List.of("STAFF"),
									() -> salesService.checkout(
											descendingCart,
											null,
											PaymentFormPayloadFactory.cashPaymentRequest(orderSubtotal, orderSubtotal),
											null,
											staff2))),
					CONCURRENCY_TIMEOUT);

			for (WorkerOutcome<CheckoutResult> outcome : outcomes) {
				assertThat(outcome.failure())
						.as("Vòng %d (%s) không được phát sinh deadlock hoặc lỗi khóa", round, outcome.workerName())
						.isNull();
				CheckoutResult result = outcome.value();
				fixture.trackOrder(result.orderId());
				assertThat(result.completed()).isTrue();
			}
		}

		assertThat(fixture.currentStockOf(lowerIdProduct.getId())).isZero();
		assertThat(fixture.currentStockOf(higherIdProduct.getId())).isZero();
	}

	private static Cart cartWith(BonsaiProduct product, int quantity) {
		Cart cart = new Cart();
		cart.addOrUpdateItem(product, Quantity.of(quantity));
		return cart;
	}

	private static Cart cartWithTwo(BonsaiProduct firstProduct, BonsaiProduct secondProduct) {
		Cart cart = new Cart();
		cart.addOrUpdateItem(firstProduct, Quantity.of(1));
		cart.addOrUpdateItem(secondProduct, Quantity.of(1));
		return cart;
	}

}
