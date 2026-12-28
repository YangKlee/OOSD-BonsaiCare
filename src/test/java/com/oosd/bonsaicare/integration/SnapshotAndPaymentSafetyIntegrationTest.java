package com.oosd.bonsaicare.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderCompletionFailure;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.util.MultiValueMap;

import com.oosd.bonsaicare.dto.OrderDetailView;
import com.oosd.bonsaicare.dto.ProductUpdateRequest;
import com.oosd.bonsaicare.dto.ThresholdPolicyRequest;
import com.oosd.bonsaicare.dto.VoucherRequest;
import com.oosd.bonsaicare.integration.support.ConcurrentBarrierRunner;
import com.oosd.bonsaicare.integration.support.OrderAndPciAssertions;
import com.oosd.bonsaicare.integration.support.PaymentFormPayloadFactory;
import com.oosd.bonsaicare.integration.support.PaymentFormPayloadFactory.GuestInfo;
import com.oosd.bonsaicare.integration.support.PosFlowTestDriver;
import com.oosd.bonsaicare.integration.support.SalesIntegrationTestFixture;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;
import com.oosd.bonsaicare.repository.StockReceiptRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;
import com.oosd.bonsaicare.service.OrderQueryService;
import com.oosd.bonsaicare.service.ProductService;
import com.oosd.bonsaicare.service.VoucherService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class SnapshotAndPaymentSafetyIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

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
	private ProductService productService;

	@Autowired
	private VoucherService voucherService;

	@Autowired
	private OrderQueryService orderQueryService;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private SalesIntegrationTestFixture fixture;
	private PosFlowTestDriver posDriver;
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
		posDriver = new PosFlowTestDriver(mockMvc);
		orderAssertions = new OrderAndPciAssertions(orderManagement, transactionManager, jdbcTemplate);
		fixture.ensureDefaultThresholdPolicy();
	}

	@AfterEach
	void tearDown() {
		fixture.cleanupAll();
	}

	@Test
	void simulatedPaymentFailure_savesCanceledOrderWithZeroNetStockKeepsCartAndRetrySucceeds() throws Exception {
		BonsaiProduct product = fixture.createActiveToolProduct("SNP-FAIL", "Chậu sứ tráng men", 250_000L, 5);
		MockHttpSession session = new MockHttpSession();

		assertThat(posDriver.addItemToCart(session, product.getId(), 1, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		assertThat(posDriver.applyVoucher(session, "BONSAI10", "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());

		MultiValueMap<String, String> failedParams = PaymentFormPayloadFactory.validCreditCardParams(
				GuestInfo.NONE, false);
		MvcResult failResult = posDriver.submitCheckout(session, failedParams, "staff1", "STAFF");
		assertThat(failResult.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());
		assertThat(failResult.getModelAndView().getViewName()).isEqualTo("cart/index");

		String failedOrderIdStr = (String) failResult.getModelAndView().getModel().get("failedOrderId");
		String failedOrderCode = (String) failResult.getModelAndView().getModel().get("failedOrderCode");
		assertThat(failedOrderIdStr).isNotBlank();
		assertThat(failedOrderCode).isNotBlank();

		OrderIdentifier canceledOrderId = OrderIdentifier.of(failedOrderIdStr);
		fixture.trackOrder(canceledOrderId);

		orderAssertions.assertCanceledFailedOrder(canceledOrderId, "staff1", PaymentMethodType.CREDIT_CARD);
		BonsaiOrder canceledOrder = orderManagement.get(canceledOrderId).orElseThrow();
		assertThat(canceledOrder.getAppliedVoucherCode()).isEqualTo("BONSAI10");
		assertThat(canceledOrder.getAppliedVoucherSnapshot()).isNotBlank();
		assertThat(fixture.currentStockOf(product.getId())).isEqualTo(5);
		assertThat(posDriver.readSessionCart(session)).isNotEmpty();
		assertThat(posDriver.readSessionVoucherCode(session)).isEqualTo("BONSAI10");

		MultiValueMap<String, String> retryParams = PaymentFormPayloadFactory.validCreditCardParams(
				GuestInfo.NONE, true);
		OrderIdentifier retryOrderId = posDriver.extractRedirectedOrderId(
				posDriver.submitCheckout(session, retryParams, "staff1", "STAFF"));
		fixture.trackOrder(retryOrderId);

		orderAssertions.assertCompletedOrder(
				retryOrderId, "staff1", PaymentMethodType.CREDIT_CARD, 250_000L, 25_000L, 225_000L);
		BonsaiOrder completedOrder = orderManagement.get(retryOrderId).orElseThrow();
		assertThat(completedOrder.getOrderCode()).isNotEqualTo(failedOrderCode);
		assertThat(fixture.currentStockOf(product.getId())).isEqualTo(4);
		assertThat(posDriver.readSessionCart(session)).isEmpty();
	}

	@Test
	void tamperedClientPricesIgnoredAndMidCheckoutDbPriceChangeReturns409AndUpdatesCart() throws Exception {
		BonsaiProduct product = fixture.createActiveToolProduct("SNP-PRC", "Đá nham thạch đỏ", 120_000L, 5);

		MockHttpSession tamperSession = new MockHttpSession();
		assertThat(posDriver.addItemToCart(tamperSession, product.getId(), 2, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		MultiValueMap<String, String> tamperedParams = PaymentFormPayloadFactory.withTamperedPriceFields(
				PaymentFormPayloadFactory.cashParams(240_000L, GuestInfo.NONE, true));
		OrderIdentifier tamperOrderId = posDriver.extractRedirectedOrderId(
				posDriver.submitCheckout(tamperSession, tamperedParams, "staff1", "STAFF"));
		fixture.trackOrder(tamperOrderId);

		orderAssertions.assertCompletedOrder(tamperOrderId, "staff1", PaymentMethodType.CASH, 240_000L, 0L, 240_000L);
		assertThat(fixture.currentStockOf(product.getId())).isEqualTo(3);

		MockHttpSession priceChangeSession = new MockHttpSession();
		assertThat(posDriver.addItemToCart(priceChangeSession, product.getId(), 2, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());

		ProductUpdateRequest priceUpdate = ProductUpdateRequest.fromEntity(
				bonsaiCatalog.findById(product.getId()).orElseThrow());
		priceUpdate.setPrice(150_000L);
		ConcurrentBarrierRunner.callAsAuthenticated(
				"manager",
				List.of("MANAGER"),
				() -> productService.updateProduct(product.getId(), priceUpdate));

		long completedBefore = fixture.countOrdersByStatus(OrderStatus.COMPLETED);
		MvcResult conflictResult = posDriver.submitCheckout(
				priceChangeSession,
				PaymentFormPayloadFactory.cashParams(300_000L, GuestInfo.NONE, true),
				"staff1",
				"STAFF");
		assertThat(conflictResult.getResponse().getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
		assertThat(fixture.countOrdersByStatus(OrderStatus.COMPLETED)).isEqualTo(completedBefore);
		assertThat(fixture.currentStockOf(product.getId())).isEqualTo(3);

		Cart refreshedCart = posDriver.readSessionCart(priceChangeSession);
		assertThat(BonsaiCurrencies.toVndLong(refreshedCart.getPrice())).isEqualTo(300_000L);

		OrderIdentifier confirmedOrderId = posDriver.extractRedirectedOrderId(
				posDriver.submitCheckout(
						priceChangeSession,
						PaymentFormPayloadFactory.cashParams(300_000L, GuestInfo.NONE, true),
						"staff1",
						"STAFF"));
		fixture.trackOrder(confirmedOrderId);

		orderAssertions.assertCompletedOrder(
				confirmedOrderId, "staff1", PaymentMethodType.CASH, 300_000L, 0L, 300_000L);
		assertThat(fixture.currentStockOf(product.getId())).isEqualTo(1);
	}

	@Test
	void completedOrderSnapshotsRemainImmutableAfterProductAndVoucherMutation() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct originalProduct = fixture.createActiveFertilizerProduct(
				"SNP-IMM", "Phân bón NPK gốc", 220_000L, 5, today.plusMonths(6));
		Voucher customVoucher = fixture.createVoucher(
				"IMM10", DiscountType.PERCENTAGE, 10L, 50_000L, 200_000L, true);

		MockHttpSession session = new MockHttpSession();
		assertThat(posDriver.addItemToCart(session, originalProduct.getId(), 1, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		assertThat(posDriver.applyVoucher(session, customVoucher.getCode(), "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		OrderIdentifier historicOrderId = posDriver.extractRedirectedOrderId(
				posDriver.submitCheckout(
						session,
						PaymentFormPayloadFactory.cashParams(200_000L, GuestInfo.NONE, true),
						"staff1",
						"STAFF"));
		fixture.trackOrder(historicOrderId);

		ConcurrentBarrierRunner.callAsAuthenticated("manager", List.of("MANAGER"), () -> {
			BonsaiProduct dbProduct = bonsaiCatalog.findById(originalProduct.getId()).orElseThrow();
			ProductUpdateRequest prodUpdate = ProductUpdateRequest.fromEntity(dbProduct);
			prodUpdate.setName("Phân bón NPK đã đổi tên");
			prodUpdate.setPrice(350_000L);
			productService.updateProduct(originalProduct.getId(), prodUpdate);
			productService.discontinueProduct(originalProduct.getId());

			Voucher dbVoucher = voucherRepository.findById(customVoucher.getId()).orElseThrow();
			VoucherRequest voucherUpdate = VoucherRequest.fromEntity(dbVoucher);
			voucherUpdate.setDiscountValue(25L);
			voucherUpdate.setActive(false);
			voucherService.updateVoucher(customVoucher.getId(), voucherUpdate);

			OrderThresholdPolicy dbPolicy = thresholdPolicyRepository.findTopByOrderByIdAsc().orElseThrow();
			ThresholdPolicyRequest policyUpdate = ThresholdPolicyRequest.fromEntity(dbPolicy);
			policyUpdate.setEnabled(true);
			policyUpdate.setMinOrderAmount(100_000L);
			policyUpdate.setDiscountAmount(15_000L);
			policyUpdate.setLabel("Ưu đãi mới từ 100.000 VND");
			voucherService.updateThresholdPolicy(policyUpdate);
			return null;
		});

		orderAssertions.assertCompletedOrder(
				historicOrderId, "staff1", PaymentMethodType.CASH, 220_000L, 22_000L, 198_000L);
		orderAssertions.assertNegativeChargeLinesWithoutZero(historicOrderId, 1, 22_000L);
		orderAssertions.assertItemSnapshot(
				historicOrderId, originalProduct.getProductCode(), "Phân bón NPK gốc", "Túi 1 kg", 220_000L, 1);

		UserAccount staff1 = fixture.requireAccount("staff1");
		OrderDetailView detailView = ConcurrentBarrierRunner.callAsAuthenticated(
				"staff1",
				List.of("STAFF"),
				() -> orderQueryService.getOrderDetail(historicOrderId.toString(), staff1));
		assertThat(detailView.items()).hasSize(1);
		assertThat(detailView.items().get(0).productName()).isEqualTo("Phân bón NPK gốc");
		assertThat(detailView.items().get(0).unitPriceAtSale()).isEqualTo(220_000L);
		assertThat(detailView.items().get(0).discontinued()).isTrue();
		assertThat(detailView.voucherChangedOrInactive()).isTrue();
		assertThat(detailView.payableTotal()).isEqualTo(198_000L);

		MvcResult detailResponse = posDriver.viewOrderDetail(session, historicOrderId, "staff1", "STAFF");
		assertThat(detailResponse.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());
		String html = detailResponse.getResponse().getContentAsString();
		assertThat(html).contains("Phân bón NPK gốc");
		assertThat(html).containsIgnoringCase("đã ngừng kinh doanh");
		assertThat(html).doesNotContain("Phân bón NPK đã đổi tên");

		BonsaiProduct newProduct = fixture.createActiveToolProduct("SNP-NEW", "Khay hứng nước", 150_000L, 3);
		MockHttpSession newSession = new MockHttpSession();
		assertThat(posDriver.addItemToCart(newSession, newProduct.getId(), 1, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		OrderIdentifier newOrderId = posDriver.extractRedirectedOrderId(
				posDriver.submitCheckout(
						newSession,
						PaymentFormPayloadFactory.cashParams(150_000L, GuestInfo.NONE, true),
						"staff1",
						"STAFF"));
		fixture.trackOrder(newOrderId);

		orderAssertions.assertCompletedOrder(newOrderId, "staff1", PaymentMethodType.CASH, 150_000L, 15_000L, 135_000L);
	}

	@Test
	void creditCardPciAndPiiSafety_noRawCardCvvOrGuestSecretsInDatabaseOrLogs(CapturedOutput output)
			throws Exception {
		BonsaiProduct product = fixture.createActiveToolProduct("SNP-PCI", "Bộ kéo thép không gỉ", 200_000L, 5);
		int logOffsetBeforeScenario = output.getAll().length();
		String auditCvvValid = "8479";
		String auditCvvInvalid = "9631";

		MockHttpSession okSession = new MockHttpSession();
		assertThat(posDriver.addItemToCart(okSession, product.getId(), 1, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		OrderIdentifier okOrderId = posDriver.extractRedirectedOrderId(
				posDriver.submitCheckout(
						okSession,
						PaymentFormPayloadFactory.creditCardParams(
								PaymentFormPayloadFactory.TEST_VALID_CARD_16,
								PaymentFormPayloadFactory.TEST_CARD_HOLDER,
								PaymentFormPayloadFactory.validCardExpiry(),
								auditCvvValid,
								GuestInfo.FULL,
								true),
						"staff1",
						"STAFF"));
		fixture.trackOrder(okOrderId);

		MockHttpSession failSession = new MockHttpSession();
		assertThat(posDriver.addItemToCart(failSession, product.getId(), 1, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		MvcResult failResult = posDriver.submitCheckout(
				failSession,
				PaymentFormPayloadFactory.creditCardParams(
						PaymentFormPayloadFactory.TEST_VALID_CARD_16,
						PaymentFormPayloadFactory.TEST_CARD_HOLDER,
						PaymentFormPayloadFactory.validCardExpiry(),
						auditCvvValid,
						GuestInfo.FULL,
						false),
				"staff1",
				"STAFF");
		String failedOrderId = (String) failResult.getModelAndView().getModel().get("failedOrderId");
		fixture.trackOrder(OrderIdentifier.of(failedOrderId));

		MvcResult invalidResult = posDriver.submitCheckout(
				failSession,
				PaymentFormPayloadFactory.creditCardParams(
						PaymentFormPayloadFactory.TEST_INVALID_LUHN_CARD_16,
						PaymentFormPayloadFactory.TEST_CARD_HOLDER,
						PaymentFormPayloadFactory.validCardExpiry(),
						auditCvvInvalid,
						GuestInfo.FULL,
						true),
				"staff1",
				"STAFF");
		assertThat(invalidResult.getResponse().getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());

		String scenarioLogs = output.getAll().substring(logOffsetBeforeScenario);
		assertThat(orderManagement.get(okOrderId).orElseThrow().getPaymentDetailsSnapshot())
				.contains(PaymentFormPayloadFactory.TEST_VALID_CARD_MASKED);
		orderAssertions.assertNoRawCardOrCvvInDatabase(
				PaymentFormPayloadFactory.TEST_VALID_CARD_16,
				auditCvvValid);
		orderAssertions.assertNoRawCardOrCvvInDatabase(
				PaymentFormPayloadFactory.TEST_INVALID_LUHN_CARD_16,
				auditCvvInvalid);
		orderAssertions.assertNoSensitiveDataInLogText(
				scenarioLogs,
				PaymentFormPayloadFactory.TEST_VALID_CARD_16,
				auditCvvValid,
				GuestInfo.FULL.customerName(),
				GuestInfo.FULL.customerPhone());
		orderAssertions.assertNoSensitiveDataInLogText(
				scenarioLogs,
				PaymentFormPayloadFactory.TEST_INVALID_LUHN_CARD_16,
				auditCvvInvalid,
				null,
				null);
	}

	@Test
	void illegalOrderStateTransitions_areRejectedBySalespointAndDomain() throws Exception {
		BonsaiProduct product = fixture.createActiveToolProduct("SNP-BR10", "Kéo cắt rễ", 130_000L, 4);
		UserAccount staff1 = fixture.requireAccount("staff1");

		BonsaiOrder openOrder = new BonsaiOrder(
				UUID.randomUUID().toString(),
				staff1.getId(),
				staff1.getUsername(),
				null,
				null,
				new BonsaiPaymentMethod(PaymentMethodType.CASH, "Tiền mặt", "Test OPEN"),
				PaymentStatus.PAID,
				UUID.randomUUID().toString(),
				"cashReceived=130000; changeAmount=0",
				130_000L,
				null,
				null,
				0L,
				null);
		openOrder.addOrderLine(product, Quantity.of(1));
		openOrder.addItemSnapshot(OrderItemSnapshot.fromProduct(product, 1));
		BonsaiOrder savedOpenOrder = orderManagement.save(openOrder);
		fixture.trackOrder(savedOpenOrder.getId());

		assertThatThrownBy(() -> orderManagement.completeOrder(savedOpenOrder))
				.isInstanceOf(OrderCompletionFailure.class);
		assertThat(orderManagement.get(savedOpenOrder.getId()).orElseThrow().getOrderStatus())
				.isEqualTo(OrderStatus.OPEN);

		MockHttpSession session = new MockHttpSession();
		assertThat(posDriver.addItemToCart(session, product.getId(), 1, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		OrderIdentifier completedOrderId = posDriver.extractRedirectedOrderId(
				posDriver.submitCheckout(
						session,
						PaymentFormPayloadFactory.cashParams(130_000L, GuestInfo.NONE, true),
						"staff1",
						"STAFF"));
		fixture.trackOrder(completedOrderId);

		BonsaiOrder completedOrder = orderManagement.get(completedOrderId).orElseThrow();
		assertThatThrownBy(() -> orderManagement.cancelOrder(completedOrder, "Cố gắng hủy đơn đã hoàn tất"))
				.isInstanceOf(RuntimeException.class);
		assertThat(orderManagement.get(completedOrderId).orElseThrow().getOrderStatus())
				.isEqualTo(OrderStatus.COMPLETED);
	}

}
