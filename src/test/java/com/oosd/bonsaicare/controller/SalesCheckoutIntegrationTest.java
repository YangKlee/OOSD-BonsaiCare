package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderCompletionFailure;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.quantity.Metric;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

import com.oosd.bonsaicare.dto.CheckoutResult;
import com.oosd.bonsaicare.exception.InsufficientStockException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;
import com.oosd.bonsaicare.support.SecretRedactionTestAssertions;
import com.oosd.bonsaicare.service.InventoryService;
import com.oosd.bonsaicare.service.SalesService;
import com.oosd.bonsaicare.service.payment.PaymentRequest;

import jakarta.persistence.EntityManager;

/**
 * Kiểm thử tích hợp đầu-cuối cho luồng chốt đơn bán hàng tại quầy nguyên tử ({@code TASK-66}, {@code US-12},
 * {@code D9}, {@code D10}, {@code D11}, {@code D12}, {@code D18}):
 * {@code TC-SAL-01..10}, {@code TC-VCH-09}, {@code TC-VCH-11}, {@code TC-PAY-01..06}.
 *
 * <p>Cố ý không gắn {@code @Transactional} ở mức lớp để kiểm chứng commit/rollback thật,
 * {@code spring.jpa.open-in-view=false} và khóa bi quan {@code PESSIMISTIC_WRITE} đồng thời.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class SalesCheckoutIntegrationTest {

	private static final String VALID_VISA_PAN = "4111111111111111";
	private static final String VALID_VISA_FORMATTED = "4111 1111-1111 1111";
	private static final String INVALID_LUHN_PAN = "4111111111111112";
	private static final String VALID_CVV = "789";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BonsaiCatalog catalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private OrderManagement<BonsaiOrder> orderManagement;

	@Autowired
	private VoucherRepository voucherRepository;

	@Autowired
	private StockReceiptRepository stockReceiptRepository;

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private BusinessTime businessTime;

	@Autowired
	private SalesService salesService;

	@Autowired
	private InventoryService inventoryService;

	@Autowired
	private TransactionTemplate transactionTemplate;

	@Autowired
	private EntityManager entityManager;

	private final List<OrderIdentifier> createdOrderIds = Collections.synchronizedList(new ArrayList<>());
	private final List<String> createdProductCodes = Collections.synchronizedList(new ArrayList<>());
	private final List<BonsaiProduct> createdProducts = Collections.synchronizedList(new ArrayList<>());
	private final List<Voucher> createdVouchers = Collections.synchronizedList(new ArrayList<>());

	@AfterEach
	void tearDown() {
		for (OrderIdentifier orderId : new ArrayList<>(createdOrderIds)) {
			orderManagement.get(orderId).ifPresent(orderManagement::delete);
		}
		createdOrderIds.clear();

		for (String code : new ArrayList<>(createdProductCodes)) {
			List<StockReceipt> receipts = stockReceiptRepository
					.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(code);
			if (!receipts.isEmpty()) {
				stockReceiptRepository.deleteAll(receipts);
			}
		}
		createdProductCodes.clear();

		for (BonsaiProduct product : new ArrayList<>(createdProducts)) {
			inventory.findByProduct(product).ifPresent(inventory::delete);
		}
		if (!createdProducts.isEmpty()) {
			catalog.deleteAll(new ArrayList<>(createdProducts));
			createdProducts.clear();
		}

		if (!createdVouchers.isEmpty()) {
			voucherRepository.deleteAll(new ArrayList<>(createdVouchers));
			createdVouchers.clear();
		}
	}

	private String uniqueSuffix() {
		return UUID.randomUUID().toString().substring(0, 6).toUpperCase();
	}

	private BonsaiProduct createFertilizer(long priceVnd, LocalDate expiryDate, int stock) {
		String code = "PB-SC-" + uniqueSuffix();
		BonsaiProduct product = new BonsaiProduct(
				code,
				"Phân bón kiểm thử " + code,
				BonsaiCurrencies.vnd(priceVnd),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 500g",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.NUTRITION),
				expiryDate,
				"Sản phẩm kiểm thử tích hợp checkout");
		BonsaiProduct saved = catalog.save(product);
		inventory.save(new UniqueInventoryItem(saved, Quantity.of(stock, Metric.UNIT)));
		createdProductCodes.add(saved.getProductCode());
		createdProducts.add(saved);
		return saved;
	}

	private Voucher createVoucher(
			String codePrefix,
			DiscountType type,
			long value,
			Long maxDiscount,
			long minOrder) {
		LocalDateTime now = businessTime.getTime();
		Voucher voucher = new Voucher(
				codePrefix + uniqueSuffix(),
				"Voucher kiểm thử " + codePrefix,
				type,
				value,
				maxDiscount,
				minOrder,
				now.minusDays(1),
				now.plusDays(7),
				true);
		Voucher saved = voucherRepository.save(voucher);
		createdVouchers.add(saved);
		return saved;
	}

	private UserAccount findSeededUser(String username) {
		return userAccountManagement.findByUsername(username).orElseThrow();
	}

	private int getStock(BonsaiProduct product) {
		return inventory.findByProduct(product)
				.orElseThrow()
				.getQuantity()
				.getAmount()
				.intValueExact();
	}

	private long countAllOrders() {
		return entityManager.createQuery("SELECT COUNT(o) FROM BonsaiOrder o", Long.class).getSingleResult();
	}

	private String readRawPaymentDetailsSnapshot(OrderIdentifier orderId) {
		Object value = entityManager.createNativeQuery(
				"SELECT payment_details_snapshot FROM orders WHERE order_id = :id")
				.setParameter("id", orderId.toString())
				.getSingleResult();
		return value == null ? null : value.toString();
	}

	private <T> T reloadOrderInTx(OrderIdentifier orderId, Function<BonsaiOrder, T> extractor) {
		return transactionTemplate.execute(status -> {
			BonsaiOrder order = orderManagement.get(orderId).orElseThrow();
			return extractor.apply(order);
		});
	}

	private void addItemToCart(
			MockHttpSession session,
			String username,
			String[] roles,
			BonsaiProduct product,
			int quantity) throws Exception {
		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user(username).roles(roles))
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", String.valueOf(quantity)))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/cart"));
	}

	private String openCartAndReadQrRef(MockHttpSession session, String username, String... roles) throws Exception {
		mockMvc.perform(get("/cart")
						.session(session)
						.with(user(username).roles(roles)))
				.andExpect(status().isOk())
				.andExpect(view().name("cart/index"));
		String qrRef = (String) session.getAttribute(CartController.ATTR_QR_REFERENCE);
		assertThat(qrRef).isNotBlank();
		return qrRef;
	}

	private OrderIdentifier extractOrderIdFromRedirect(MvcResult result) {
		String redirectedUrl = result.getResponse().getRedirectedUrl();
		assertThat(redirectedUrl).isNotNull().startsWith("/orders/");
		String rawId = redirectedUrl.substring("/orders/".length());
		OrderIdentifier orderId = OrderIdentifier.of(UUID.fromString(rawId).toString());
		createdOrderIds.add(orderId);
		return orderId;
	}

	private static void setSecurityContext(String username, String... roles) {
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		List<SimpleGrantedAuthority> authorities = new ArrayList<>();
		for (String role : roles) {
			authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
		}
		context.setAuthentication(new UsernamePasswordAuthenticationToken(username, "N/A", authorities));
		SecurityContextHolder.setContext(context);
	}

	private static boolean hasCause(Throwable throwable, Class<? extends Throwable> expectedType) {
		Throwable current = throwable;
		while (current != null) {
			if (expectedType.isInstance(current)) {
				return true;
			}
			current = current.getCause();
		}
		return false;
	}

	@Test
	void tcSal01_standardNineStepFlow_guestCombinationsAndPrgF5NoDuplicateOrders() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		List<GuestCase> cases = List.of(
				new GuestCase("staff1", new String[]{"STAFF"}, null, null),
				new GuestCase("staff1", new String[]{"STAFF"}, "Nguyễn Minh An", null),
				new GuestCase("owner", new String[]{"MANAGER", "STAFF"}, null, "0901234567"),
				new GuestCase("owner", new String[]{"MANAGER", "STAFF"}, "Trần Bình", "0912345678"));

		for (GuestCase testCase : cases) {
			BonsaiProduct product = createFertilizer(120_000L, today.plusMonths(6), 5);
			MockHttpSession session = new MockHttpSession();
			long ordersBefore = countAllOrders();

			mockMvc.perform(get("/catalog").session(session).with(user(testCase.username()).roles(testCase.roles())))
					.andExpect(status().isOk());
			addItemToCart(session, testCase.username(), testCase.roles(), product, 2);
			String initialQrRef = openCartAndReadQrRef(session, testCase.username(), testCase.roles());

			var checkoutReq = post("/sales/checkout")
					.session(session)
					.with(user(testCase.username()).roles(testCase.roles()))
					.with(csrf())
					.param("methodType", "CASH")
					.param("cashReceived", "240000")
					.param("simulateSuccess", "true");
			if (testCase.customerName() != null) {
				checkoutReq.param("customerName", testCase.customerName());
			}
			if (testCase.customerPhone() != null) {
				checkoutReq.param("customerPhone", testCase.customerPhone());
			}

			MvcResult checkoutResult = mockMvc.perform(checkoutReq)
					.andExpect(status().is3xxRedirection())
					.andExpect(redirectedUrlPattern("/orders/*"))
					.andReturn();
			OrderIdentifier orderId = extractOrderIdFromRedirect(checkoutResult);

			assertThat(countAllOrders()).isEqualTo(ordersBefore + 1);
			assertThat(getStock(product)).isEqualTo(3);

			Cart cart = (Cart) session.getAttribute(CartController.ATTR_CART);
			String voucher = (String) session.getAttribute(CartController.ATTR_APPLIED_VOUCHER);
			String rotatedQrRef = (String) session.getAttribute(CartController.ATTR_QR_REFERENCE);
			assertThat(cart.isEmpty()).isTrue();
			assertThat(voucher).isEmpty();
			assertThat(rotatedQrRef).isNotBlank().isNotEqualTo(initialQrRef);
			assertThat(UUID.fromString(rotatedQrRef)).isNotNull();

			OrderSnapshotSummary summary = reloadOrderInTx(orderId, order -> new OrderSnapshotSummary(
					order.getOrderStatus(),
					order.getPaymentStatus(),
					order.getCompletedAt(),
					order.getCreatorUsernameSnapshot(),
					order.getCustomerName(),
					order.getCustomerPhone(),
					order.getSubtotalAmount(),
					order.getTotalDiscountAmount(),
					order.getPayableTotal()));
			assertThat(summary.status()).isEqualTo(OrderStatus.COMPLETED);
			assertThat(summary.paymentStatus()).isEqualTo(PaymentStatus.PAID);
			assertThat(summary.completedAt()).isNotNull();
			assertThat(summary.creatorUsername()).isEqualTo(testCase.username());
			assertThat(summary.customerName()).isEqualTo(testCase.customerName());
			assertThat(summary.customerPhone()).isEqualTo(testCase.customerPhone());
			assertThat(summary.subtotal()).isEqualTo(240_000L);
			assertThat(summary.totalDiscount()).isZero();
			assertThat(summary.payableTotal()).isEqualTo(240_000L);

			// Mô phỏng tải lại trang chi tiết (F5) hai lần: không phát sinh đơn trùng
			String detailHtml = mockMvc.perform(get("/orders/{id}", orderId)
							.with(user(testCase.username()).roles(testCase.roles())))
					.andExpect(status().isOk())
					.andExpect(view().name("order/detail"))
					.andReturn().getResponse().getContentAsString();
			mockMvc.perform(get("/orders/{id}", orderId)
							.with(user(testCase.username()).roles(testCase.roles())))
					.andExpect(status().isOk());
			assertThat(countAllOrders()).isEqualTo(ordersBefore + 1);

			if (testCase.customerName() != null) {
				assertThat(detailHtml).contains(testCase.customerName());
			} else {
				assertThat(detailHtml).doesNotContain("Người mua");
			}
			if (testCase.customerPhone() != null) {
				assertThat(detailHtml).contains(testCase.customerPhone());
			} else {
				assertThat(detailHtml).doesNotContain("Số điện thoại");
			}
		}
	}

	@Test
	void tcSal02_03_04_05_emptyCartAndMidCheckoutInactiveExpiredOrReducedStockRollbackAtomically()
			throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		long initialOrderCount = countAllOrders();

		// TC-SAL-02: Thanh toán giỏ rỗng -> 400
		MockHttpSession emptySession = new MockHttpSession();
		mockMvc.perform(post("/sales/checkout")
						.session(emptySession)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "100000")
						.param("simulateSuccess", "true"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"))
				.andExpect(content().string(containsString("Giỏ hàng đang trống")));
		assertThat(countAllOrders()).isEqualTo(initialOrderCount);

		// TC-SAL-03: Sản phẩm thứ 2 bị chuyển INACTIVE giữa chừng -> rollback toàn bộ (400), giữ giỏ
		BonsaiProduct active1 = createFertilizer(100_000L, today.plusMonths(3), 5);
		BonsaiProduct soonInactive = createFertilizer(100_000L, today.plusMonths(3), 5);
		MockHttpSession inactiveSession = new MockHttpSession();
		addItemToCart(inactiveSession, "staff1", new String[]{"STAFF"}, active1, 2);
		addItemToCart(inactiveSession, "staff1", new String[]{"STAFF"}, soonInactive, 1);

		BonsaiProduct toDiscontinue = catalog.findById(soonInactive.getId()).orElseThrow();
		toDiscontinue.discontinue();
		catalog.save(toDiscontinue);

		mockMvc.perform(post("/sales/checkout")
						.session(inactiveSession)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "300000")
						.param("simulateSuccess", "true"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"))
				.andExpect(content().string(containsString("đã ngừng kinh doanh")));
		assertThat(countAllOrders()).isEqualTo(initialOrderCount);
		assertThat(getStock(active1)).isEqualTo(5);
		assertThat(getStock(soonInactive)).isEqualTo(5);
		assertThat(((Cart) inactiveSession.getAttribute(CartController.ATTR_CART)).size()).isEqualTo(2);

		// TC-SAL-04: Sản phẩm vừa quá hạn sử dụng theo UTC+7 -> rollback toàn bộ (400), giữ giỏ
		BonsaiProduct soonExpired = createFertilizer(90_000L, today.plusDays(1), 5);
		BonsaiProduct active2 = createFertilizer(80_000L, today.plusMonths(3), 5);
		MockHttpSession expiredSession = new MockHttpSession();
		addItemToCart(expiredSession, "staff1", new String[]{"STAFF"}, soonExpired, 1);
		addItemToCart(expiredSession, "staff1", new String[]{"STAFF"}, active2, 1);

		BonsaiProduct toExpire = catalog.findById(soonExpired.getId()).orElseThrow();
		toExpire.updateClassificationAndExpiry(
				toExpire.getCategory(),
				toExpire.getSaleUnit(),
				toExpire.getPackagingSpec(),
				today.minusDays(1));
		catalog.save(toExpire);

		mockMvc.perform(post("/sales/checkout")
						.session(expiredSession)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "200000")
						.param("simulateSuccess", "true"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"))
				.andExpect(content().string(containsString("đã hết hạn sử dụng")));
		assertThat(countAllOrders()).isEqualTo(initialOrderCount);
		assertThat(getStock(soonExpired)).isEqualTo(5);
		assertThat(getStock(active2)).isEqualTo(5);
		assertThat(((Cart) expiredSession.getAttribute(CartController.ATTR_CART)).size()).isEqualTo(2);

		// TC-SAL-05: Dòng thứ 2 thiếu tồn giữa chừng -> rollback nguyên tử toàn đơn (409), dòng 1 vẫn nguyên 5
		BonsaiProduct stockOk = createFertilizer(100_000L, today.plusMonths(3), 5);
		BonsaiProduct stockDrop = createFertilizer(100_000L, today.plusMonths(3), 5);
		MockHttpSession stockSession = new MockHttpSession();
		addItemToCart(stockSession, "staff1", new String[]{"STAFF"}, stockOk, 2);
		addItemToCart(stockSession, "staff1", new String[]{"STAFF"}, stockDrop, 3);

		transactionTemplate.executeWithoutResult(status -> {
			UniqueInventoryItem item = inventory.findByProduct(stockDrop).orElseThrow();
			item.decreaseQuantity(Quantity.of(4, Metric.UNIT));
			inventory.save(item);
		});
		assertThat(getStock(stockDrop)).isEqualTo(1);

		mockMvc.perform(post("/sales/checkout")
						.session(stockSession)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "500000")
						.param("simulateSuccess", "true"))
				.andExpect(status().isConflict())
				.andExpect(view().name("cart/index"))
				.andExpect(content().string(containsString("hiện còn 1 / đặt 3")));
		assertThat(countAllOrders()).isEqualTo(initialOrderCount);
		assertThat(getStock(stockOk)).isEqualTo(5);
		assertThat(getStock(stockDrop)).isEqualTo(1);
		assertThat(((Cart) stockSession.getAttribute(CartController.ATTR_CART)).size()).isEqualTo(2);
	}

	@Test
	void tcSal06_tcVch11_tcPay04_simulatedFailureSavesCanceledZeroNetStockKeepsCartAndRetryCreatesNewOrder()
			throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct product = createFertilizer(250_000L, today.plusMonths(6), 5);
		Voucher voucher = createVoucher("VFAIL", DiscountType.PERCENTAGE, 10L, 50_000L, 200_000L);

		MockHttpSession session = new MockHttpSession();
		addItemToCart(session, "staff1", new String[]{"STAFF"}, product, 1);
		mockMvc.perform(post("/cart/voucher")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("voucherCode", voucher.getCode()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/cart"));

		MvcResult failedResult = mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CREDIT_CARD")
						.param("cardNumber", VALID_VISA_PAN)
						.param("cardHolderName", "NGUYEN VAN A")
						.param("cardExpiry", "12/28")
						.param("cardCvv", VALID_CVV)
						.param("simulateSuccess", "false"))
				.andExpect(status().isOk())
				.andExpect(view().name("cart/index"))
				.andExpect(content().string(allOf(
						containsString("CANCELED"),
						containsString("Xem đơn đã hủy"))))
				.andReturn();
		SecretRedactionTestAssertions.assertHtmlRedactsCardSecrets(
				failedResult.getResponse().getContentAsString(StandardCharsets.UTF_8),
				VALID_CVV,
				VALID_VISA_PAN);

		String failedIdRaw = (String) failedResult.getModelAndView().getModel().get("failedOrderId");
		String failedOrderCode = (String) failedResult.getModelAndView().getModel().get("failedOrderCode");
		OrderIdentifier failedOrderId = OrderIdentifier.of(failedIdRaw);
		createdOrderIds.add(failedOrderId);

		// Xác nhận tồn kho ròng = 0 và bản chụp voucher/thanh toán đã lưu đầy đủ, an toàn PCI
		assertThat(getStock(product)).isEqualTo(5);
		String rawSnapshot = readRawPaymentDetailsSnapshot(failedOrderId);
		assertThat(rawSnapshot)
				.contains("XXXX-XXXX-XXXX-1111")
				.doesNotContain(VALID_VISA_PAN, VALID_CVV);

		FailedOrderCheck failedCheck = reloadOrderInTx(failedOrderId, order -> new FailedOrderCheck(
				order.getOrderStatus(),
				order.getPaymentStatus(),
				order.getCancelReason(),
				order.getAppliedVoucherCode(),
				order.getAppliedVoucherSnapshot(),
				order.getTotalDiscountAmount(),
				order.getPayableTotal(),
				order.getChargeLines().stream()
						.map(line -> BonsaiCurrencies.toVndLong(line.getPrice()))
						.toList()));
		assertThat(failedCheck.status()).isEqualTo(OrderStatus.CANCELED);
		assertThat(failedCheck.paymentStatus()).isEqualTo(PaymentStatus.FAILED);
		assertThat(failedCheck.cancelReason()).isNotBlank();
		assertThat(failedCheck.voucherCode()).isEqualTo(voucher.getCode());
		assertThat(failedCheck.voucherSnapshot()).isEqualTo(voucher.getCode() + "|PERCENTAGE|10|50000|200000");
		assertThat(failedCheck.totalDiscount()).isEqualTo(25_000L);
		assertThat(failedCheck.payableTotal()).isEqualTo(225_000L);
		assertThat(failedCheck.chargeAmounts()).containsExactly(-25_000L);

		mockMvc.perform(get("/orders/{id}", failedOrderId).with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("Đã hủy"),
						containsString("Thất bại"))));

		// Giỏ và voucher vẫn còn; thử lại thành công tạo đơn MỚI có mã khác
		assertThat(((Cart) session.getAttribute(CartController.ATTR_CART)).isEmpty()).isFalse();
		assertThat(session.getAttribute(CartController.ATTR_APPLIED_VOUCHER)).isEqualTo(voucher.getCode());

		MvcResult retryResult = mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "225000")
						.param("simulateSuccess", "true"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("/orders/*"))
				.andReturn();
		OrderIdentifier retryOrderId = extractOrderIdFromRedirect(retryResult);
		assertThat(retryOrderId).isNotEqualTo(failedOrderId);

		OrderSnapshotSummary retrySummary = reloadOrderInTx(retryOrderId, order -> new OrderSnapshotSummary(
				order.getOrderStatus(),
				order.getPaymentStatus(),
				order.getCompletedAt(),
				order.getCreatorUsernameSnapshot(),
				order.getCustomerName(),
				order.getCustomerPhone(),
				order.getSubtotalAmount(),
				order.getTotalDiscountAmount(),
				order.getPayableTotal()));
		String retryOrderCode = reloadOrderInTx(retryOrderId, BonsaiOrder::getOrderCode);
		assertThat(retryOrderCode).isNotEqualTo(failedOrderCode);
		assertThat(retrySummary.status()).isEqualTo(OrderStatus.COMPLETED);
		assertThat(retrySummary.paymentStatus()).isEqualTo(PaymentStatus.PAID);
		assertThat(retrySummary.payableTotal()).isEqualTo(225_000L);
		assertThat(getStock(product)).isEqualTo(4);
		assertThat(((Cart) session.getAttribute(CartController.ATTR_CART)).isEmpty()).isTrue();
		assertThat(session.getAttribute(CartController.ATTR_APPLIED_VOUCHER)).isEqualTo("");
	}

	@Test
	void tcSal07_concurrentLastUnitCheckoutAndConcurrentRestockPreserveStockConsistency() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();

		// Tình huống A: Hai nhân viên cùng bán 1 đơn vị cuối cùng
		BonsaiProduct lastUnit = createFertilizer(120_000L, today.plusMonths(6), 1);
		UserAccount staff1 = findSeededUser("staff1");
		UserAccount staff2 = findSeededUser("staff2");
		long ordersBeforeRace = countAllOrders();

		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			CountDownLatch readyA = new CountDownLatch(2);
			CountDownLatch startA = new CountDownLatch(1);

			Callable<Object> task1 = () -> {
				Cart cart = new Cart();
				cart.addOrUpdateItem(lastUnit, Quantity.of(1, Metric.UNIT));
				PaymentRequest req = PaymentRequest.cash(null, 120_000L, true);
				setSecurityContext("staff1", "STAFF");
				try {
					readyA.countDown();
					startA.await(5, TimeUnit.SECONDS);
					CheckoutResult res = salesService.checkout(cart, null, req, null, staff1);
					createdOrderIds.add(res.orderId());
					return res;
				} catch (InsufficientStockException ex) {
					return ex;
				} finally {
					SecurityContextHolder.clearContext();
				}
			};

			Callable<Object> task2 = () -> {
				Cart cart = new Cart();
				cart.addOrUpdateItem(lastUnit, Quantity.of(1, Metric.UNIT));
				PaymentRequest req = PaymentRequest.cash(null, 120_000L, true);
				setSecurityContext("staff2", "STAFF");
				try {
					readyA.countDown();
					startA.await(5, TimeUnit.SECONDS);
					CheckoutResult res = salesService.checkout(cart, null, req, null, staff2);
					createdOrderIds.add(res.orderId());
					return res;
				} catch (InsufficientStockException ex) {
					return ex;
				} finally {
					SecurityContextHolder.clearContext();
				}
			};

			Future<Object> f1 = executor.submit(task1);
			Future<Object> f2 = executor.submit(task2);
			assertThat(readyA.await(5, TimeUnit.SECONDS)).isTrue();
			startA.countDown();

			Object r1 = f1.get(15, TimeUnit.SECONDS);
			Object r2 = f2.get(15, TimeUnit.SECONDS);
			List<Object> outcomes = List.of(r1, r2);

			long completedCount = outcomes.stream()
					.filter(o -> o instanceof CheckoutResult cr && cr.completed())
					.count();
			long shortageCount = outcomes.stream()
					.filter(InsufficientStockException.class::isInstance)
					.count();

			assertThat(completedCount).isEqualTo(1L);
			assertThat(shortageCount).isEqualTo(1L);
			assertThat(getStock(lastUnit)).isZero();
			assertThat(countAllOrders()).isEqualTo(ordersBeforeRace + 1);

			// Tình huống B: Quản lý nhập thêm 10 đơn vị đồng thời với nhân viên bán 3 đơn vị (tồn đầu = 5)
			BonsaiProduct sharedProduct = createFertilizer(100_000L, today.plusMonths(6), 5);
			CountDownLatch readyB = new CountDownLatch(2);
			CountDownLatch startB = new CountDownLatch(1);

			Future<StockReceipt> restockFuture = executor.submit(() -> {
				setSecurityContext("manager", "MANAGER");
				try {
					readyB.countDown();
					startB.await(5, TimeUnit.SECONDS);
					return inventoryService.restock(sharedProduct.getId(), 10, "Nhập đồng thời", "manager");
				} finally {
					SecurityContextHolder.clearContext();
				}
			});

			Future<CheckoutResult> saleFuture = executor.submit(() -> {
				Cart cart = new Cart();
				cart.addOrUpdateItem(sharedProduct, Quantity.of(3, Metric.UNIT));
				PaymentRequest req = PaymentRequest.cash(null, 300_000L, true);
				setSecurityContext("staff1", "STAFF");
				try {
					readyB.countDown();
					startB.await(5, TimeUnit.SECONDS);
					CheckoutResult res = salesService.checkout(cart, null, req, null, staff1);
					createdOrderIds.add(res.orderId());
					return res;
				} finally {
					SecurityContextHolder.clearContext();
				}
			});

			assertThat(readyB.await(5, TimeUnit.SECONDS)).isTrue();
			startB.countDown();

			StockReceipt receipt = restockFuture.get(15, TimeUnit.SECONDS);
			CheckoutResult saleResult = saleFuture.get(15, TimeUnit.SECONDS);

			assertThat(saleResult.completed()).isTrue();
			assertThat(getStock(sharedProduct)).isEqualTo(12);
			assertThat(receipt.getQuantity()).isEqualTo(10);
			assertThat(receipt.getStockAfter()).isEqualTo(receipt.getStockBefore() + 10);
			assertThat(receipt.getStockBefore()).isIn(2, 5);
		} finally {
			executor.shutdownNow();
		}
	}

	@Test
	void tcSal08_tamperedClientPricesIgnoredAndMidCheckoutDbPriceChangeReturns409AndUpdatesCart()
			throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();

		// Giả mạo total / totalAmount / unitPrice từ client đều bị bỏ qua
		BonsaiProduct p1 = createFertilizer(120_000L, today.plusMonths(6), 5);
		MockHttpSession tamperSession = new MockHttpSession();
		addItemToCart(tamperSession, "staff1", new String[]{"STAFF"}, p1, 2);

		MvcResult tamperResult = mockMvc.perform(post("/sales/checkout")
						.session(tamperSession)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "250000")
						.param("total", "1")
						.param("totalAmount", "1")
						.param("unitPrice", "1")
						.param("simulateSuccess", "true"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("/orders/*"))
				.andReturn();
		OrderIdentifier tamperOrderId = extractOrderIdFromRedirect(tamperResult);

		OrderSnapshotSummary tamperSummary = reloadOrderInTx(tamperOrderId, order -> new OrderSnapshotSummary(
				order.getOrderStatus(),
				order.getPaymentStatus(),
				order.getCompletedAt(),
				order.getCreatorUsernameSnapshot(),
				order.getCustomerName(),
				order.getCustomerPhone(),
				order.getSubtotalAmount(),
				order.getTotalDiscountAmount(),
				order.getPayableTotal()));
		assertThat(tamperSummary.subtotal()).isEqualTo(240_000L);
		assertThat(tamperSummary.payableTotal()).isEqualTo(240_000L);
		assertThat(readRawPaymentDetailsSnapshot(tamperOrderId))
				.contains("cashReceived=250000", "changeAmount=10000");

		// Đổi giá DB giữa chừng -> 409, cập nhật giá mới vào giỏ, xác nhận lại thành công với giá mới
		BonsaiProduct p2 = createFertilizer(100_000L, today.plusMonths(6), 5);
		MockHttpSession driftSession = new MockHttpSession();
		addItemToCart(driftSession, "staff1", new String[]{"STAFF"}, p2, 2);

		BonsaiProduct reloadedP2 = catalog.findById(p2.getId()).orElseThrow();
		reloadedP2.setPrice(BonsaiCurrencies.vnd(130_000L));
		catalog.save(reloadedP2);

		long ordersBeforeDrift = countAllOrders();
		mockMvc.perform(post("/sales/checkout")
						.session(driftSession)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "260000")
						.param("simulateSuccess", "true"))
				.andExpect(status().isConflict())
				.andExpect(view().name("cart/index"))
				.andExpect(content().string(containsString("100.000 đ → 130.000 đ")));
		assertThat(countAllOrders()).isEqualTo(ordersBeforeDrift);
		assertThat(getStock(p2)).isEqualTo(5);

		Cart refreshedCart = (Cart) driftSession.getAttribute(CartController.ATTR_CART);
		assertThat(BonsaiCurrencies.toVndLong(refreshedCart.iterator().next().getPrice())).isEqualTo(260_000L);

		// Xác nhận lại với giá mới -> 302 COMPLETED
		MvcResult confirmedResult = mockMvc.perform(post("/sales/checkout")
						.session(driftSession)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "260000")
						.param("simulateSuccess", "true"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("/orders/*"))
				.andReturn();
		OrderIdentifier confirmedOrderId = extractOrderIdFromRedirect(confirmedResult);

		long saleUnitPrice = reloadOrderInTx(
				confirmedOrderId,
				order -> order.getItemSnapshots().get(0).getUnitPriceAtSale());
		long saleSubtotal = reloadOrderInTx(confirmedOrderId, BonsaiOrder::getSubtotalAmount);
		assertThat(saleUnitPrice).isEqualTo(130_000L);
		assertThat(saleSubtotal).isEqualTo(260_000L);
		assertThat(getStock(p2)).isEqualTo(3);
	}

	@Test
	void tcSal09_tcVch09_completedOrderSnapshotsRemainImmutableAfterProductAndVoucherMutation()
			throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct product = createFertilizer(110_000L, today.plusMonths(6), 5);
		String originalName = product.getName();
		Voucher voucher = createVoucher("VSNAP", DiscountType.PERCENTAGE, 10L, 50_000L, 200_000L);

		MockHttpSession session = new MockHttpSession();
		addItemToCart(session, "staff1", new String[]{"STAFF"}, product, 2);
		mockMvc.perform(post("/cart/voucher")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("voucherCode", voucher.getCode()))
				.andExpect(status().is3xxRedirection());

		MvcResult checkoutResult = mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "200000")
						.param("simulateSuccess", "true"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("/orders/*"))
				.andReturn();
		OrderIdentifier orderId = extractOrderIdFromRedirect(checkoutResult);

		// Đổi tên, đổi giá, ngừng bán sản phẩm và sửa + tắt voucher sau khi đơn đã COMPLETED
		BonsaiProduct mutatedProduct = catalog.findById(product.getId()).orElseThrow();
		mutatedProduct.setName("Tên mới sau khi đã bán");
		mutatedProduct.setPrice(BonsaiCurrencies.vnd(190_000L));
		mutatedProduct.discontinue();
		catalog.save(mutatedProduct);

		Voucher mutatedVoucher = voucherRepository.findById(voucher.getId()).orElseThrow();
		mutatedVoucher.updateDetails(
				"Voucher đã sửa đổi",
				DiscountType.PERCENTAGE,
				25L,
				100_000L,
				200_000L,
				mutatedVoucher.getValidFrom(),
				mutatedVoucher.getValidTo());
		mutatedVoucher.setActive(false);
		voucherRepository.save(mutatedVoucher);

		OrderItemSnapshot snapshot = reloadOrderInTx(orderId, order -> order.getItemSnapshots().get(0));
		assertThat(snapshot.getProductName()).isEqualTo(originalName);
		assertThat(snapshot.getUnitPriceAtSale()).isEqualTo(110_000L);
		assertThat(snapshot.getLineTotal()).isEqualTo(220_000L);

		FailedOrderCheck orderState = reloadOrderInTx(orderId, order -> new FailedOrderCheck(
				order.getOrderStatus(),
				order.getPaymentStatus(),
				order.getCancelReason(),
				order.getAppliedVoucherCode(),
				order.getAppliedVoucherSnapshot(),
				order.getTotalDiscountAmount(),
				order.getPayableTotal(),
				List.of()));
		assertThat(orderState.voucherCode()).isEqualTo(voucher.getCode());
		assertThat(orderState.voucherSnapshot()).isEqualTo(voucher.getCode() + "|PERCENTAGE|10|50000|200000");
		assertThat(orderState.totalDiscount()).isEqualTo(22_000L);
		assertThat(orderState.payableTotal()).isEqualTo(198_000L);

		mockMvc.perform(get("/orders/{id}", orderId).with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString(originalName),
						containsString("110.000 đ"),
						containsString("220.000 đ"),
						containsString("198.000 đ"),
						containsString("Sản phẩm hiện đã ngừng kinh doanh"),
						not(containsString("Tên mới sau khi đã bán")),
						not(containsString("190.000 đ")))));
	}

	@Test
	void tcSal10_invalidOrderStateTransitionsAreRejected() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct product = createFertilizer(100_000L, today.plusMonths(6), 5);
		UserAccount staff1 = findSeededUser("staff1");

		// OPEN -> COMPLETED bị từ chối khi chưa gọi payOrder
		BonsaiOrder openOrder = transactionTemplate.execute(status -> {
			BonsaiPaymentMethod method = new BonsaiPaymentMethod(
					PaymentMethodType.CASH,
					PaymentMethodType.CASH.getDisplayName(),
					"Khách đưa 100.000 đ | Thối lại 0 đ");
			BonsaiOrder order = new BonsaiOrder(
					UUID.randomUUID().toString(),
					staff1.getId(),
					staff1.getUsername(),
					null,
					null,
					method,
					PaymentStatus.PAID,
					UUID.randomUUID().toString(),
					"cashReceived=100000; changeAmount=0",
					100_000L,
					null,
					null,
					0L,
					null);
			order.addOrderLine(product, Quantity.of(1, Metric.UNIT));
			order.addItemSnapshot(OrderItemSnapshot.fromProduct(product, 1));
			BonsaiOrder saved = orderManagement.save(order);
			createdOrderIds.add(saved.getId());
			return saved;
		});

		assertThatThrownBy(() -> orderManagement.completeOrder(openOrder))
				.isInstanceOf(OrderCompletionFailure.class);
		assertThat(reloadOrderInTx(openOrder.getId(), BonsaiOrder::getOrderStatus)).isEqualTo(OrderStatus.OPEN);

		// Tạo đơn COMPLETED thật qua HTTP
		MockHttpSession completedSession = new MockHttpSession();
		addItemToCart(completedSession, "staff1", new String[]{"STAFF"}, product, 1);
		MvcResult completedResult = mockMvc.perform(post("/sales/checkout")
						.session(completedSession)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "100000")
						.param("simulateSuccess", "true"))
				.andExpect(status().is3xxRedirection())
				.andReturn();
		OrderIdentifier completedOrderId = extractOrderIdFromRedirect(completedResult);
		assertThat(getStock(product)).isEqualTo(4);

		// COMPLETED -> CANCELED bị chặn bởi @PreUpdate và rollback sạch
		assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
			BonsaiOrder managed = orderManagement.get(completedOrderId).orElseThrow();
			orderManagement.cancelOrder(managed, "Hủy trái phép");
			entityManager.flush();
		})).satisfies(ex -> assertThat(hasCause(ex, IllegalStateException.class)).isTrue());

		assertThat(reloadOrderInTx(completedOrderId, BonsaiOrder::getOrderStatus)).isEqualTo(OrderStatus.COMPLETED);
		assertThat(getStock(product)).isEqualTo(4);

		// COMPLETED -> PAID trả về false, recordCancelReason ném IllegalStateException
		boolean paidAgain = reloadOrderInTx(completedOrderId, order -> {
			assertThatThrownBy(() -> order.recordCancelReason("Lý do không hợp lệ"))
					.isInstanceOf(IllegalStateException.class);
			return orderManagement.payOrder(order);
		});
		assertThat(paidAgain).isFalse();
		assertThat(reloadOrderInTx(completedOrderId, BonsaiOrder::getOrderStatus)).isEqualTo(OrderStatus.COMPLETED);

		// Tạo đơn CANCELED thật qua HTTP
		MockHttpSession canceledSession = new MockHttpSession();
		addItemToCart(canceledSession, "staff1", new String[]{"STAFF"}, product, 1);
		MvcResult canceledResult = mockMvc.perform(post("/sales/checkout")
						.session(canceledSession)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "100000")
						.param("simulateSuccess", "false"))
				.andExpect(status().isOk())
				.andReturn();
		OrderIdentifier canceledOrderId = OrderIdentifier.of(
				(String) canceledResult.getModelAndView().getModel().get("failedOrderId"));
		createdOrderIds.add(canceledOrderId);

		// CANCELED -> PAID, CANCELED -> CANCELED đều trả về false; markCompletedAt ném IllegalStateException
		Boolean[] canceledResults = reloadOrderInTx(canceledOrderId, order -> {
			assertThatThrownBy(() -> order.markCompletedAt(businessTime.getTime()))
					.isInstanceOf(IllegalStateException.class);
			return new Boolean[]{
					orderManagement.payOrder(order),
					orderManagement.cancelOrder(order, "Hủy lặp lại")
			};
		});
		assertThat(canceledResults[0]).isFalse();
		assertThat(canceledResults[1]).isFalse();
		assertThat(reloadOrderInTx(canceledOrderId, BonsaiOrder::getOrderStatus)).isEqualTo(OrderStatus.CANCELED);
	}

	@Test
	void tcPay01_02_creditCardValidAndInvalidEndToEndWithDbAndLogPciAudit(CapturedOutput output) throws Exception {
		// TC-NFR-02: Kiểm tra lưu trữ và log không chứa PAN đầy đủ hoặc CVV.
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct product = createFertilizer(180_000L, today.plusMonths(6), 5);
		MockHttpSession session = new MockHttpSession();
		addItemToCart(session, "staff1", new String[]{"STAFF"}, product, 1);
		long ordersBefore = countAllOrders();

		// TC-PAY-02: Luhn sai, tên chủ thẻ 1 ký tự, hết hạn, CVV sai -> 400
		List<String[]> invalidCards = List.of(
				new String[]{INVALID_LUHN_PAN, "NGUYEN VAN A", "12/28", VALID_CVV},
				new String[]{VALID_VISA_PAN, "A", "12/28", VALID_CVV},
				new String[]{VALID_VISA_PAN, "NGUYEN VAN A", "11/26", VALID_CVV},
				new String[]{VALID_VISA_PAN, "NGUYEN VAN A", "12/28", "12"});
		for (String[] card : invalidCards) {
			MvcResult invalidCardResult = mockMvc.perform(post("/sales/checkout")
							.session(session)
							.with(user("staff1").roles("STAFF"))
							.with(csrf())
							.param("methodType", "CREDIT_CARD")
							.param("cardNumber", card[0])
							.param("cardHolderName", card[1])
							.param("cardExpiry", card[2])
							.param("cardCvv", card[3])
							.param("simulateSuccess", "true"))
					.andExpect(status().isBadRequest())
					.andExpect(view().name("cart/index"))
					.andReturn();
			SecretRedactionTestAssertions.assertHtmlRedactsCardSecrets(
					invalidCardResult.getResponse().getContentAsString(StandardCharsets.UTF_8),
					VALID_CVV,
					VALID_VISA_PAN,
					INVALID_LUHN_PAN);
		}
		assertThat(countAllOrders()).isEqualTo(ordersBefore);
		assertThat(getStock(product)).isEqualTo(5);

		// TC-PAY-01: Thẻ hợp lệ -> 302 COMPLETED, PAID, chỉ lưu 4 số cuối trong DB và ẩn PII khỏi log
		MvcResult result = mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CREDIT_CARD")
						.param("cardNumber", VALID_VISA_FORMATTED)
						.param("cardHolderName", "NGUYEN VAN A")
						.param("cardExpiry", "12/28")
						.param("cardCvv", VALID_CVV)
						.param("customerName", "Nguyễn Văn Thẻ")
						.param("customerPhone", "0912345678")
						.param("simulateSuccess", "true"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("/orders/*"))
				.andReturn();
		OrderIdentifier orderId = extractOrderIdFromRedirect(result);

		assertThat(getStock(product)).isEqualTo(4);
		String paymentRef = reloadOrderInTx(orderId, BonsaiOrder::getPaymentReference);
		assertThat(UUID.fromString(paymentRef)).isNotNull();

		String rawSnapshot = readRawPaymentDetailsSnapshot(orderId);
		assertThat(rawSnapshot)
				.contains("XXXX-XXXX-XXXX-1111", "NGUYEN VAN A", "12/28")
				.doesNotContain(VALID_VISA_PAN, VALID_VISA_FORMATTED, VALID_CVV);

		MvcResult detailResult = mockMvc.perform(get("/orders/{id}", orderId).with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("**** **** **** 1111")))
				.andReturn();
		SecretRedactionTestAssertions.assertHtmlRedactsCardSecrets(
				detailResult.getResponse().getContentAsString(StandardCharsets.UTF_8),
				VALID_CVV,
				VALID_VISA_PAN,
				VALID_VISA_FORMATTED);

		SecretRedactionTestAssertions.assertLogRedactsSensitiveData(
				output.getAll(),
				VALID_CVV,
				VALID_VISA_PAN,
				VALID_VISA_FORMATTED,
				"Nguyễn Văn Thẻ",
				"0912345678");
	}

	@Test
	void tcPay03_04_bankTransferQrValidationFailureAndSuccessEndToEnd() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct product = createFertilizer(200_000L, today.plusMonths(6), 5);
		MockHttpSession session = new MockHttpSession();
		addItemToCart(session, "staff1", new String[]{"STAFF"}, product, 1);
		String qrRef = openCartAndReadQrRef(session, "staff1", "STAFF");
		long ordersBefore = countAllOrders();

		// Chưa xác nhận đã chuyển khoản -> 400
		mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "BANK_TRANSFER_QR")
						.param("qrTransferReference", qrRef)
						.param("qrTransferConfirmed", "false")
						.param("simulateSuccess", "true"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"));

		// Sai mã tham chiếu phiên QR -> 400
		mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "BANK_TRANSFER_QR")
						.param("qrTransferReference", "WRONG-REF")
						.param("qrTransferConfirmed", "true")
						.param("simulateSuccess", "true"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"));
		assertThat(countAllOrders()).isEqualTo(ordersBefore);
		assertThat(getStock(product)).isEqualTo(5);

		// TC-PAY-04: Hợp lệ nhưng giả lập thất bại -> 200 CANCELED, tồn ròng = 5, giữ giỏ
		MvcResult failResult = mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "BANK_TRANSFER_QR")
						.param("qrTransferReference", qrRef)
						.param("qrTransferConfirmed", "true")
						.param("simulateSuccess", "false"))
				.andExpect(status().isOk())
				.andExpect(view().name("cart/index"))
				.andExpect(content().string(containsString("CANCELED")))
				.andReturn();
		OrderIdentifier failedOrderId = OrderIdentifier.of(
				(String) failResult.getModelAndView().getModel().get("failedOrderId"));
		createdOrderIds.add(failedOrderId);
		assertThat(getStock(product)).isEqualTo(5);
		assertThat(reloadOrderInTx(failedOrderId, BonsaiOrder::getPaymentStatus)).isEqualTo(PaymentStatus.FAILED);
		assertThat(((Cart) session.getAttribute(CartController.ATTR_CART)).isEmpty()).isFalse();

		// Hợp lệ + thành công -> 302 COMPLETED, PAID, xoay QR ref mới, tồn 5 -> 4
		MvcResult successResult = mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "BANK_TRANSFER_QR")
						.param("qrTransferReference", qrRef)
						.param("qrTransferConfirmed", "true")
						.param("simulateSuccess", "true"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("/orders/*"))
				.andReturn();
		OrderIdentifier successOrderId = extractOrderIdFromRedirect(successResult);

		assertThat(getStock(product)).isEqualTo(4);
		assertThat(reloadOrderInTx(successOrderId, BonsaiOrder::getOrderStatus)).isEqualTo(OrderStatus.COMPLETED);
		assertThat(reloadOrderInTx(successOrderId, BonsaiOrder::getPaymentStatus)).isEqualTo(PaymentStatus.PAID);
		String paymentRef = reloadOrderInTx(successOrderId, BonsaiOrder::getPaymentReference);
		assertThat(UUID.fromString(paymentRef)).isNotNull();
		assertThat(readRawPaymentDetailsSnapshot(successOrderId))
				.contains("txCode=" + qrRef, "BONSAICARE");

		String rotatedQrRef = (String) session.getAttribute(CartController.ATTR_QR_REFERENCE);
		assertThat(rotatedQrRef).isNotBlank().isNotEqualTo(qrRef);
		assertThat(UUID.fromString(rotatedQrRef)).isNotNull();
	}

	@Test
	void tcPay05_06_cashValidationOverpaidChangeGuestValidationAndPureManagerForbidden() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct product = createFertilizer(150_000L, today.plusMonths(6), 5);
		long ordersBefore = countAllOrders();

		// TC-PAY-05: MANAGER thuần nhận 403 Forbidden
		mockMvc.perform(post("/sales/checkout")
						.with(user("manager").roles("MANAGER"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "300000")
						.param("simulateSuccess", "true"))
				.andExpect(status().isForbidden());
		assertThat(countAllOrders()).isEqualTo(ordersBefore);
		assertThat(getStock(product)).isEqualTo(5);

		// TC-PAY-06: Lỗi tiền mặt và thông tin khách vãng lai đều trả 400 trước khi khóa kho
		MockHttpSession session = new MockHttpSession();
		addItemToCart(session, "staff1", new String[]{"STAFF"}, product, 2);

		mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "200000")
						.param("simulateSuccess", "true"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"));

		mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "")
						.param("simulateSuccess", "true"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"));

		mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "300000")
						.param("customerPhone", "12345")
						.param("simulateSuccess", "true"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"));

		mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "300000")
						.param("customerName", "A".repeat(101))
						.param("simulateSuccess", "true"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"));

		assertThat(countAllOrders()).isEqualTo(ordersBefore);
		assertThat(getStock(product)).isEqualTo(5);

		// Tiền mặt đưa dư 500k cho đơn 300k -> thối 200k
		MvcResult cashResult = mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CASH")
						.param("cashReceived", "500000")
						.param("simulateSuccess", "true"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("/orders/*"))
				.andReturn();
		OrderIdentifier cashOrderId = extractOrderIdFromRedirect(cashResult);

		assertThat(getStock(product)).isEqualTo(3);
		String paymentRef = reloadOrderInTx(cashOrderId, BonsaiOrder::getPaymentReference);
		assertThat(UUID.fromString(paymentRef)).isNotNull();
		assertThat(readRawPaymentDetailsSnapshot(cashOrderId))
				.contains("cashReceived=500000", "changeAmount=200000");

		mockMvc.perform(get("/orders/{id}", cashOrderId).with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("500.000 đ"),
						containsString("200.000 đ"))));
	}

	private record GuestCase(String username, String[] roles, String customerName, String customerPhone) {
	}

	private record OrderSnapshotSummary(
			OrderStatus status,
			PaymentStatus paymentStatus,
			LocalDateTime completedAt,
			String creatorUsername,
			String customerName,
			String customerPhone,
			long subtotal,
			long totalDiscount,
			long payableTotal) {
	}

	private record FailedOrderCheck(
			OrderStatus status,
			PaymentStatus paymentStatus,
			String cancelReason,
			String voucherCode,
			String voucherSnapshot,
			long totalDiscount,
			long payableTotal,
			List<Long> chargeAmounts) {
	}

}
