package com.oosd.bonsaicare.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.util.MultiValueMap;

import com.oosd.bonsaicare.dto.CartCheckoutForm;
import com.oosd.bonsaicare.integration.support.OrderAndPciAssertions;
import com.oosd.bonsaicare.integration.support.PaymentFormPayloadFactory;
import com.oosd.bonsaicare.integration.support.PaymentFormPayloadFactory.GuestInfo;
import com.oosd.bonsaicare.integration.support.PosFlowTestDriver;
import com.oosd.bonsaicare.integration.support.SalesIntegrationTestFixture;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;
import com.oosd.bonsaicare.repository.StockReceiptRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EndToEndSalesFlowIntegrationTest {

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
	}

	@AfterEach
	void tearDown() {
		fixture.cleanupAll();
	}

	static Stream<GuestInfo> guestInfoCombinations() {
		return Stream.of(GuestInfo.NONE, GuestInfo.NAME_ONLY, GuestInfo.PHONE_ONLY, GuestInfo.FULL);
	}

	@ParameterizedTest
	@MethodSource("guestInfoCombinations")
	void staffNineStepFlow_cashPayment_guestCombinationsAndPrgF5NoDuplicate(GuestInfo guest) throws Exception {
		fixture.ensureDefaultThresholdPolicy();
		BonsaiProduct product = fixture.createActiveToolProduct("E2E-CASH", "Kéo tỉa bonsai thép Nhật", 150_000L, 5);
		MockHttpSession session = new MockHttpSession();

		MvcResult catalogResult = posDriver.browseCatalog(session, "staff1", "STAFF");
		assertThat(catalogResult.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());
		assertThat(catalogResult.getResponse().getContentAsString()).contains(product.getProductCode());

		MvcResult addResult = posDriver.addItemToCart(session, product.getId(), 2, "staff1", "STAFF");
		assertThat(addResult.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());

		MvcResult cartResult = posDriver.openCart(session, "staff1", "STAFF");
		assertThat(cartResult.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());

		long completedBefore = fixture.countOrdersByStatus(OrderStatus.COMPLETED);
		MultiValueMap<String, String> cashParams = PaymentFormPayloadFactory.cashParams(500_000L, guest, true);
		MvcResult checkoutResult = posDriver.submitCheckout(session, cashParams, "staff1", "STAFF");

		OrderIdentifier orderId = posDriver.extractRedirectedOrderId(checkoutResult);
		fixture.trackOrder(orderId);

		orderAssertions.assertCompletedOrder(orderId, "staff1", PaymentMethodType.CASH, 300_000L, 0L, 300_000L);
		orderAssertions.assertNegativeChargeLinesWithoutZero(orderId, 0, 0L);

		BonsaiOrder savedOrder = orderManagement.get(orderId).orElseThrow();
		assertThat(savedOrder.getPaymentDetailsSnapshot()).contains("cashReceived=500000", "changeAmount=200000");
		assertThat(savedOrder.getCustomerName()).isEqualTo(guest.customerName());
		assertThat(savedOrder.getCustomerPhone()).isEqualTo(guest.customerPhone());
		assertThat(fixture.currentStockOf(product.getId())).isEqualTo(3);
		assertThat(posDriver.readSessionCart(session)).isEmpty();
		assertThat(posDriver.readSessionVoucherCode(session)).isEmpty();

		MvcResult firstView = posDriver.viewOrderDetail(session, orderId, "staff1", "STAFF");
		assertThat(firstView.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());
		String detailHtml = firstView.getResponse().getContentAsString();
		assertGuestDisplayInOrderDetail(detailHtml, guest);

		MvcResult reloadedView = posDriver.viewOrderDetail(session, orderId, "staff1", "STAFF");
		assertThat(reloadedView.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());
		assertThat(fixture.countOrdersByStatus(OrderStatus.COMPLETED)).isEqualTo(completedBefore + 1);
		assertThat(fixture.currentStockOf(product.getId())).isEqualTo(3);
	}

	@Test
	void staffAndOwnerNineStepFlow_creditCardAndBankTransferQrWithSessionRotation() throws Exception {
		fixture.ensureDefaultThresholdPolicy();
		BonsaiProduct cardProduct = fixture.createActiveToolProduct("E2E-CARD", "Chậu gốm Bát Tràng", 220_000L, 4);
		BonsaiProduct qrProduct = fixture.createActiveToolProduct("E2E-QR", "Bình tưới vòi đồng", 180_000L, 4);

		MockHttpSession staffSession = new MockHttpSession();
		assertThat(posDriver.addItemToCart(staffSession, cardProduct.getId(), 1, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		MultiValueMap<String, String> cardParams = PaymentFormPayloadFactory.validCreditCardParams(
				GuestInfo.FULL, true);
		OrderIdentifier cardOrderId = posDriver.extractRedirectedOrderId(
				posDriver.submitCheckout(staffSession, cardParams, "staff1", "STAFF"));
		fixture.trackOrder(cardOrderId);

		orderAssertions.assertCompletedOrder(
				cardOrderId, "staff1", PaymentMethodType.CREDIT_CARD, 220_000L, 0L, 220_000L);
		BonsaiOrder cardOrder = orderManagement.get(cardOrderId).orElseThrow();
		assertThat(cardOrder.getPaymentDetailsSnapshot()).contains(PaymentFormPayloadFactory.TEST_VALID_CARD_MASKED);
		assertThat(fixture.currentStockOf(cardProduct.getId())).isEqualTo(3);
		assertThat(posDriver.viewOrderDetail(staffSession, cardOrderId, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());

		MockHttpSession ownerSession = new MockHttpSession();
		assertThat(posDriver.browseCatalog(ownerSession, "owner", "MANAGER", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());
		assertThat(posDriver.addItemToCart(ownerSession, qrProduct.getId(), 2, "owner", "MANAGER", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		assertThat(posDriver.openCart(ownerSession, "owner", "MANAGER", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());

		String qrRefBefore = posDriver.readSessionQrReference(ownerSession);
		assertThat(qrRefBefore).isNotBlank();
		assertThat(UUID.fromString(qrRefBefore)).isNotNull();

		MultiValueMap<String, String> qrParams = PaymentFormPayloadFactory.qrParams(
				qrRefBefore, true, GuestInfo.NONE, true);
		OrderIdentifier qrOrderId = posDriver.extractRedirectedOrderId(
				posDriver.submitCheckout(ownerSession, qrParams, "owner", "MANAGER", "STAFF"));
		fixture.trackOrder(qrOrderId);

		orderAssertions.assertCompletedOrder(
				qrOrderId, "owner", PaymentMethodType.BANK_TRANSFER_QR, 360_000L, 0L, 360_000L);
		assertThat(fixture.currentStockOf(qrProduct.getId())).isEqualTo(2);

		String qrRefAfter = posDriver.readSessionQrReference(ownerSession);
		assertThat(qrRefAfter).isNotBlank().isNotEqualTo(qrRefBefore);
		assertThat(UUID.fromString(qrRefAfter)).isNotNull();

		MvcResult ordersList = posDriver.listOrders(ownerSession, "COMPLETED", null, "owner", "MANAGER", "STAFF");
		assertThat(ordersList.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());
		assertThat(ordersList.getResponse().getContentAsString())
				.contains(cardOrder.getOrderCode(), orderManagement.get(qrOrderId).orElseThrow().getOrderCode());
	}

	@Test
	void stackedPromotion_voucherBonsai10AndOrderThresholdPolicy_savesTwoNegativeChargeLines() throws Exception {
		fixture.ensureDefaultThresholdPolicy();
		BonsaiProduct product = fixture.createActiveToolProduct("E2E-STACK", "Bộ dụng cụ uốn cành", 300_000L, 5);
		MockHttpSession session = new MockHttpSession();

		assertThat(posDriver.addItemToCart(session, product.getId(), 2, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());

		MvcResult voucherResult = posDriver.applyVoucher(session, "  bonsai10  ", "staff1", "STAFF");
		assertThat(voucherResult.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		assertThat(posDriver.readSessionVoucherCode(session)).isEqualTo("BONSAI10");

		MultiValueMap<String, String> cashParams = PaymentFormPayloadFactory.cashParams(600_000L, GuestInfo.NONE, true);
		OrderIdentifier orderId = posDriver.extractRedirectedOrderId(
				posDriver.submitCheckout(session, cashParams, "staff1", "STAFF"));
		fixture.trackOrder(orderId);

		orderAssertions.assertCompletedOrder(orderId, "staff1", PaymentMethodType.CASH, 600_000L, 70_000L, 530_000L);
		orderAssertions.assertNegativeChargeLinesWithoutZero(orderId, 2, 70_000L);

		BonsaiOrder saved = orderManagement.get(orderId).orElseThrow();
		assertThat(saved.getAppliedVoucherCode()).isEqualTo("BONSAI10");
		assertThat(saved.getPaymentDetailsSnapshot()).contains("cashReceived=600000", "changeAmount=70000");
		assertThat(fixture.currentStockOf(product.getId())).isEqualTo(3);
	}

	@Test
	void fixedVoucherExceedingSubtotal_floorsPayableAtZeroAndSkipsZeroVndChargeLine() throws Exception {
		fixture.captureThresholdPolicy();
		OrderThresholdPolicy policy = thresholdPolicyRepository.findTopByOrderByIdAsc().orElseThrow();
		policy.updatePolicy(true, 50_000L, 20_000L, "Ưu đãi ngưỡng 50.000 VND", businessTime.getTime());
		thresholdPolicyRepository.save(policy);

		BonsaiProduct product = fixture.createActiveToolProduct("E2E-ZERO", "Dây nhôm uốn cành", 60_000L, 4);
		Voucher voucher100k = fixture.createVoucher(
				"TANG100", DiscountType.FIXED_AMOUNT, 100_000L, null, 0L, true);
		MockHttpSession session = new MockHttpSession();

		assertThat(posDriver.addItemToCart(session, product.getId(), 1, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		assertThat(posDriver.applyVoucher(session, voucher100k.getCode(), "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());

		MultiValueMap<String, String> cashParams = PaymentFormPayloadFactory.cashParams(0L, GuestInfo.NONE, true);
		OrderIdentifier orderId = posDriver.extractRedirectedOrderId(
				posDriver.submitCheckout(session, cashParams, "staff1", "STAFF"));
		fixture.trackOrder(orderId);

		orderAssertions.assertCompletedOrder(orderId, "staff1", PaymentMethodType.CASH, 60_000L, 60_000L, 0L);
		orderAssertions.assertNegativeChargeLinesWithoutZero(orderId, 1, 60_000L);
		assertThat(fixture.currentStockOf(product.getId())).isEqualTo(3);
	}

	@Test
	void pureManagerForbiddenOnCatalogCartAndCheckoutEndpoints() throws Exception {
		BonsaiProduct product = fixture.createActiveToolProduct("E2E-MGR", "Đá Pumice Nhật", 120_000L, 5);
		MockHttpSession session = new MockHttpSession();
		long ordersBefore = fixture.countOrdersByStatus(OrderStatus.COMPLETED)
				+ fixture.countOrdersByStatus(OrderStatus.CANCELED);

		assertThat(posDriver.browseCatalog(session, "manager", "MANAGER")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
		assertThat(posDriver.openCart(session, "manager", "MANAGER")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
		assertThat(posDriver.addItemToCart(session, product.getId(), 1, "manager", "MANAGER")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
		assertThat(posDriver.applyVoucher(session, "BONSAI10", "manager", "MANAGER")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
		assertThat(posDriver.submitCheckout(
				session,
				PaymentFormPayloadFactory.cashParams(120_000L, GuestInfo.NONE, true),
				"manager",
				"MANAGER").getResponse().getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());

		assertThat(fixture.currentStockOf(product.getId())).isEqualTo(5);
		assertThat(fixture.countOrdersByStatus(OrderStatus.COMPLETED)
				+ fixture.countOrdersByStatus(OrderStatus.CANCELED)).isEqualTo(ordersBefore);
	}

	@Test
	void invalidPaymentAndGuestInputs_return400BeforeLockingAndClearSensitiveCardFields() throws Exception {
		fixture.ensureDefaultThresholdPolicy();
		BonsaiProduct product = fixture.createActiveToolProduct("E2E-VAL", "Kìm cạp tròn", 300_000L, 5);
		MockHttpSession session = new MockHttpSession();

		assertThat(posDriver.addItemToCart(session, product.getId(), 1, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		assertThat(posDriver.openCart(session, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());
		String validQrRef = posDriver.readSessionQrReference(session);

		long ordersBefore = fixture.countOrdersByStatus(OrderStatus.COMPLETED)
				+ fixture.countOrdersByStatus(OrderStatus.CANCELED);

		List<MultiValueMap<String, String>> invalidPayloads = List.of(
				PaymentFormPayloadFactory.cashParams(200_000L, GuestInfo.NONE, true),
				PaymentFormPayloadFactory.cashParams(null, GuestInfo.NONE, true),
				PaymentFormPayloadFactory.creditCardParams(
						PaymentFormPayloadFactory.TEST_INVALID_LUHN_CARD_16,
						PaymentFormPayloadFactory.TEST_CARD_HOLDER,
						PaymentFormPayloadFactory.validCardExpiry(),
						PaymentFormPayloadFactory.TEST_VALID_CVV,
						GuestInfo.NONE,
						true),
				PaymentFormPayloadFactory.creditCardParams(
						PaymentFormPayloadFactory.TEST_VALID_CARD_16,
						PaymentFormPayloadFactory.TEST_CARD_HOLDER,
						PaymentFormPayloadFactory.expiredCardExpiry(),
						PaymentFormPayloadFactory.TEST_VALID_CVV,
						GuestInfo.NONE,
						true),
				PaymentFormPayloadFactory.creditCardParams(
						PaymentFormPayloadFactory.TEST_VALID_CARD_16,
						PaymentFormPayloadFactory.TEST_CARD_HOLDER,
						PaymentFormPayloadFactory.validCardExpiry(),
						"12",
						GuestInfo.NONE,
						true),
				PaymentFormPayloadFactory.qrParams(validQrRef, false, GuestInfo.NONE, true),
				PaymentFormPayloadFactory.qrParams("WRONG-QR-REF", true, GuestInfo.NONE, true),
				PaymentFormPayloadFactory.cashParams(300_000L, new GuestInfo("A".repeat(101), null), true),
				PaymentFormPayloadFactory.cashParams(300_000L, new GuestInfo(null, "12345"), true));

		for (MultiValueMap<String, String> payload : invalidPayloads) {
			MvcResult result = posDriver.submitCheckout(session, payload, "staff1", "STAFF");
			assertThat(result.getResponse().getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());

			CartCheckoutForm returnedForm = (CartCheckoutForm) result.getModelAndView().getModel()
					.get("paymentRequest");
			assertThat(returnedForm).isNotNull();
			assertThat(returnedForm.getCardNumber()).isNull();
			assertThat(returnedForm.getCardCvv()).isNull();
		}

		assertThat(fixture.currentStockOf(product.getId())).isEqualTo(5);
		assertThat(posDriver.readSessionCart(session)).isNotEmpty();
		assertThat(fixture.countOrdersByStatus(OrderStatus.COMPLETED)
				+ fixture.countOrdersByStatus(OrderStatus.CANCELED)).isEqualTo(ordersBefore);
	}

	@Test
	void invalidCartAndVoucherGuards_blockCheckoutWithoutSideEffects() throws Exception {
		fixture.ensureDefaultThresholdPolicy();
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct fertilizer = fixture.createActiveFertilizerProduct(
				"E2E-GRD", "Phân bón hữu cơ", 110_000L, 5, today.plusDays(15));
		MockHttpSession session = new MockHttpSession();

		MvcResult emptyCheckout = posDriver.submitCheckout(
				session,
				PaymentFormPayloadFactory.cashParams(100_000L, GuestInfo.NONE, true),
				"staff1",
				"STAFF");
		assertThat(emptyCheckout.getResponse().getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());

		assertThat(posDriver.addItemToCart(session, fertilizer.getId(), 2, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		assertThat(posDriver.applyVoucher(session, "BONSAI10", "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		assertThat(posDriver.applyVoucher(session, "GIAM30K", "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
		assertThat(posDriver.readSessionVoucherCode(session)).isEqualTo("BONSAI10");

		Cart cart = posDriver.readSessionCart(session);
		CartItem lineItem = cart.iterator().next();
		assertThat(posDriver.updateCartItemQuantity(session, lineItem.getId(), 1, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		assertThat(posDriver.submitCheckout(
				session,
				PaymentFormPayloadFactory.cashParams(110_000L, GuestInfo.NONE, true),
				"staff1",
				"STAFF").getResponse().getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());

		BonsaiProduct dbFertilizer = bonsaiCatalog.findById(fertilizer.getId()).orElseThrow();
		dbFertilizer.updateClassificationAndExpiry(
				dbFertilizer.getCategory(),
				dbFertilizer.getSaleUnit(),
				dbFertilizer.getPackagingSpec(),
				today.minusDays(1));
		bonsaiCatalog.save(dbFertilizer);

		MockHttpSession expiredSession = new MockHttpSession();
		assertThat(posDriver.addItemToCart(expiredSession, fertilizer.getId(), 1, "staff1", "STAFF")
				.getResponse().getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
		assertThat(fixture.currentStockOf(fertilizer.getId())).isEqualTo(5);
	}

	private static void assertGuestDisplayInOrderDetail(String detailHtml, GuestInfo guest) {
		if (guest.customerName() != null) {
			assertThat(detailHtml).contains(guest.customerName());
		} else {
			assertThat(detailHtml).doesNotContain("<dt>Người mua</dt>");
		}
		if (guest.customerPhone() != null) {
			assertThat(detailHtml).contains(guest.customerPhone());
		} else {
			assertThat(detailHtml).doesNotContain("<dt>Số điện thoại</dt>");
		}
	}

}
