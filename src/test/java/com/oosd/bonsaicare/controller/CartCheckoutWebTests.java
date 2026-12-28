package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderCompletionFailure;
import org.salespointframework.quantity.Metric;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccount.UserAccountIdentifier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.oosd.bonsaicare.dto.CartCheckoutForm;
import com.oosd.bonsaicare.dto.CartLineView;
import com.oosd.bonsaicare.dto.CartView;
import com.oosd.bonsaicare.dto.CheckoutResult;
import com.oosd.bonsaicare.exception.InsufficientStockException;
import com.oosd.bonsaicare.exception.InvalidCartOperationException;
import com.oosd.bonsaicare.exception.InvalidExpiryDateException;
import com.oosd.bonsaicare.exception.InvalidPaymentException;
import com.oosd.bonsaicare.exception.InvalidVoucherException;
import com.oosd.bonsaicare.exception.PriceChangedException;
import com.oosd.bonsaicare.exception.ProductNotSellableException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.ExpiryStatus;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.service.CartService;
import com.oosd.bonsaicare.service.SalesService;
import com.oosd.bonsaicare.service.payment.PaymentRequest;
import com.oosd.bonsaicare.service.payment.QrPaymentPreview;
import com.oosd.bonsaicare.service.pricing.PriceBreakdown;
import com.oosd.bonsaicare.support.SecretRedactionTestAssertions;

/**
 * Kiểm thử lớp Web MockMvc cho endpoint {@code POST /sales/checkout} trong {@link CartController}
 * ({@code TASK-65}, {@code SDD §5.1.4}, {@code SDD §6.3}, {@code D9}, {@code D11}, {@code D12}, {@code D18}).
 * Bao phủ đầy đủ 05 nhánh phản hồi: {@code 302 PRG}, {@code 200 CANCELED}, {@code 400}, {@code 409} và {@code 403}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CartCheckoutWebTests {

	private static final String INITIAL_QR_REF = "11111111-2222-3333-4444-555555555555";
	private static final String APPLIED_VOUCHER = "BONSAI10";
	private static final String VALID_PAN = "4111111111111111";
	private static final String VALID_CVV = "789";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private SalesService salesService;

	@MockitoBean
	private CartService cartService;

	@BeforeEach
	void setUp() {
		reset(salesService, cartService);
	}

	private static BonsaiProduct sampleProduct() {
		return new BonsaiProduct(
				"PB-01",
				"Phân bón NPK bonsai",
				BonsaiCurrencies.vnd(125_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 500g",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.NUTRITION),
				LocalDate.of(2027, 6, 30),
				"Sản phẩm kiểm thử controller checkout");
	}

	private static MockHttpSession sessionWithCart(BonsaiProduct product, int quantity) {
		Cart cart = new Cart();
		cart.addOrUpdateItem(product, Quantity.of(quantity, Metric.UNIT));
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(CartController.ATTR_CART, cart);
		session.setAttribute(CartController.ATTR_APPLIED_VOUCHER, APPLIED_VOUCHER);
		session.setAttribute(CartController.ATTR_QR_REFERENCE, INITIAL_QR_REF);
		return session;
	}

	private static CartView sampleCartView(Cart cart, String voucherCode, String qrRef) {
		CartItem item = cart.iterator().next();
		BonsaiProduct product = (BonsaiProduct) item.getProduct();
		int quantity = item.getQuantity().getAmount().intValueExact();
		long unitPrice = product.getPriceVnd();
		long lineTotal = unitPrice * quantity;
		CartLineView line = new CartLineView(
				item.getId(),
				product.getId(),
				product.getProductCode(),
				product.getName(),
				product.getPackagingSpec(),
				product.getSaleUnit(),
				quantity,
				unitPrice,
				unitPrice,
				lineTotal,
				10,
				ProductStatus.ACTIVE,
				ExpiryStatus.VALID,
				true,
				false,
				null);
		QrPaymentPreview qrPreview = new QrPaymentPreview(
				qrRef,
				lineTotal,
				"BONSAICARE 11111111",
				LocalDateTime.of(2026, 12, 26, 20, 30, 0));
		return new CartView(
				List.of(line),
				quantity,
				PriceBreakdown.ofBase(lineTotal),
				voucherCode,
				voucherCode != null && !voucherCode.isBlank(),
				null,
				qrPreview,
				List.of(),
				true);
	}

	private void stubCartView(Cart cart) {
		when(cartService.buildCartView(any(Cart.class), anyString(), any(), anyString()))
				.thenReturn(sampleCartView(cart, APPLIED_VOUCHER, INITIAL_QR_REF));
	}

	private static BonsaiOrder dummyOrder(String orderCode) {
		BonsaiPaymentMethod method = new BonsaiPaymentMethod(
				PaymentMethodType.CASH,
				PaymentMethodType.CASH.getDisplayName(),
				"Khách đưa 250.000 đ | Thối lại 0 đ");
		return new BonsaiOrder(
				orderCode,
				UserAccountIdentifier.of(UUID.randomUUID().toString()),
				"staff1",
				null,
				null,
				method,
				PaymentStatus.PAID,
				UUID.randomUUID().toString(),
				"cashReceived=250000; changeAmount=0",
				250_000L,
				null,
				null,
				0L,
				null);
	}

	@Test
	void checkout_success_clearsCartVoucherRotatesQrAndRedirectsPrg302() throws Exception {
		List<ActorCase> actors = List.of(
				new ActorCase("staff1", new String[]{"STAFF"}),
				new ActorCase("owner", new String[]{"MANAGER", "STAFF"}));

		for (ActorCase actor : actors) {
			reset(salesService, cartService);
			BonsaiProduct product = sampleProduct();
			MockHttpSession session = sessionWithCart(product, 2);
			OrderIdentifier orderId = OrderIdentifier.of(UUID.randomUUID().toString());
			String orderCode = UUID.randomUUID().toString();

			when(salesService.checkout(
					any(Cart.class),
					eq(APPLIED_VOUCHER),
					any(PaymentRequest.class),
					eq(INITIAL_QR_REF),
					any(UserAccount.class)))
					.thenReturn(CheckoutResult.completed(orderId, orderCode));

			mockMvc.perform(post("/sales/checkout")
							.session(session)
							.with(user(actor.username()).roles(actor.roles()))
							.with(csrf())
							.param("methodType", "CASH")
							.param("cashReceived", "250000")
							.param("customerName", "Nguyễn Văn Khách")
							.param("customerPhone", "0912345678")
							.param("simulateSuccess", "true")
							.param("total", "1")
							.param("totalAmount", "1")
							.param("unitPrice", "1"))
					.andExpect(status().is3xxRedirection())
					.andExpect(redirectedUrl("/orders/" + orderId))
					.andExpect(flash().attributeExists("flashSuccess"))
					.andExpect(flash().attribute("flashSuccess", containsString(orderCode)));

			ArgumentCaptor<PaymentRequest> requestCaptor = ArgumentCaptor.forClass(PaymentRequest.class);
			ArgumentCaptor<UserAccount> userCaptor = ArgumentCaptor.forClass(UserAccount.class);
			verify(salesService).checkout(
					any(Cart.class),
					eq(APPLIED_VOUCHER),
					requestCaptor.capture(),
					eq(INITIAL_QR_REF),
					userCaptor.capture());

			PaymentRequest capturedRequest = requestCaptor.getValue();
			assertThat(capturedRequest.totalAmount()).isNull();
			assertThat(capturedRequest.methodType()).isEqualTo(PaymentMethodType.CASH);
			assertThat(capturedRequest.cashTendered()).isEqualTo(250_000L);
			assertThat(capturedRequest.customerName()).isEqualTo("Nguyễn Văn Khách");
			assertThat(capturedRequest.customerPhone()).isEqualTo("0912345678");
			assertThat(capturedRequest.qrSessionId()).isEqualTo(INITIAL_QR_REF);
			assertThat(capturedRequest.simulateSuccess()).isTrue();
			assertThat(userCaptor.getValue().getUsername()).isEqualTo(actor.username());

			Cart updatedCart = (Cart) session.getAttribute(CartController.ATTR_CART);
			String updatedVoucher = (String) session.getAttribute(CartController.ATTR_APPLIED_VOUCHER);
			String rotatedQrRef = (String) session.getAttribute(CartController.ATTR_QR_REFERENCE);
			assertThat(updatedCart.isEmpty()).isTrue();
			assertThat(updatedVoucher).isEmpty();
			assertThat(rotatedQrRef).isNotBlank().isNotEqualTo(INITIAL_QR_REF);
			assertThat(UUID.fromString(rotatedQrRef)).isNotNull();
			assertThat(session.getAttribute("paymentRequest")).isNull();
		}
	}

	@Test
	void checkout_simulatedPaymentFailed_returns200WithCanceledOrderLinkRetainsCartAndClearsCardFields()
			throws Exception {
		BonsaiProduct product = sampleProduct();
		MockHttpSession session = sessionWithCart(product, 2);
		Cart cart = (Cart) session.getAttribute(CartController.ATTR_CART);
		stubCartView(cart);

		OrderIdentifier orderId = OrderIdentifier.of(UUID.randomUUID().toString());
		String orderCode = UUID.randomUUID().toString();
		String failureReason = "Ngân hàng từ chối giao dịch thẻ mô phỏng.";

		when(salesService.checkout(
				any(Cart.class),
				eq(APPLIED_VOUCHER),
				any(PaymentRequest.class),
				eq(INITIAL_QR_REF),
				any(UserAccount.class)))
				.thenReturn(CheckoutResult.paymentFailed(orderId, orderCode, failureReason));

		MvcResult result = mockMvc.perform(post("/sales/checkout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("methodType", "CREDIT_CARD")
						.param("cardNumber", VALID_PAN)
						.param("cardHolderName", "NGUYEN VAN A")
						.param("cardExpiry", "12/28")
						.param("cardCvv", VALID_CVV)
						.param("customerName", "Trần Thị B")
						.param("customerPhone", "0987654321")
						.param("simulateSuccess", "false"))
				.andExpect(status().isOk())
				.andExpect(view().name("cart/index"))
				.andExpect(content().string(allOf(
						containsString(failureReason),
						containsString("CANCELED"),
						containsString(orderCode),
						containsString("/orders/" + orderId),
						containsString("Xem đơn đã hủy"))))
				.andReturn();
		SecretRedactionTestAssertions.assertHtmlRedactsCardSecrets(
				result.getResponse().getContentAsString(StandardCharsets.UTF_8),
				VALID_CVV,
				VALID_PAN);

		CartCheckoutForm returnedForm = (CartCheckoutForm) result.getModelAndView().getModel().get("paymentRequest");
		assertThat(returnedForm.getCardNumber()).isNull();
		assertThat(returnedForm.getCardCvv()).isNull();
		assertThat(returnedForm.getMethodType()).isEqualTo(PaymentMethodType.CREDIT_CARD);
		assertThat(returnedForm.getCardHolderName()).isEqualTo("NGUYEN VAN A");
		assertThat(returnedForm.getCardExpiry()).isEqualTo("12/28");
		assertThat(returnedForm.getCustomerName()).isEqualTo("Trần Thị B");
		assertThat(returnedForm.getCustomerPhone()).isEqualTo("0987654321");
		assertThat(returnedForm.isSimulateSuccess()).isFalse();

		assertThat(((Cart) session.getAttribute(CartController.ATTR_CART)).isEmpty()).isFalse();
		assertThat(session.getAttribute(CartController.ATTR_APPLIED_VOUCHER)).isEqualTo(APPLIED_VOUCHER);
		assertThat(session.getAttribute(CartController.ATTR_QR_REFERENCE)).isEqualTo(INITIAL_QR_REF);
		assertThat(session.getAttribute("paymentRequest")).isNull();
	}

	@Test
	void checkout_businessInputErrors_return400RetainCartAndClearSensitiveCardFields() throws Exception {
		List<RuntimeException> errors = List.of(
				new InvalidPaymentException("Số tiền khách đưa chưa đủ."),
				new InvalidVoucherException("Mã voucher đã hết hạn."),
				new ProductNotSellableException("Sản phẩm đã ngừng kinh doanh."),
				new InvalidExpiryDateException("Sản phẩm đã hết hạn sử dụng."),
				new InvalidCartOperationException("Giỏ hàng đang trống."));

		for (RuntimeException error : errors) {
			reset(salesService, cartService);
			BonsaiProduct product = sampleProduct();
			MockHttpSession session = sessionWithCart(product, 2);
			Cart cart = (Cart) session.getAttribute(CartController.ATTR_CART);
			stubCartView(cart);

			when(salesService.checkout(
					any(Cart.class),
					eq(APPLIED_VOUCHER),
					any(PaymentRequest.class),
					eq(INITIAL_QR_REF),
					any(UserAccount.class)))
					.thenThrow(error);

			MvcResult result = mockMvc.perform(post("/sales/checkout")
							.session(session)
							.with(user("staff1").roles("STAFF"))
							.with(csrf())
							.param("methodType", "CREDIT_CARD")
							.param("cardNumber", VALID_PAN)
							.param("cardHolderName", "NGUYEN VAN A")
							.param("cardExpiry", "12/28")
							.param("cardCvv", VALID_CVV)
							.param("customerName", "Khách hàng giữ lại")
							.param("customerPhone", "0901234567"))
					.andExpect(status().isBadRequest())
					.andExpect(view().name("cart/index"))
					.andExpect(content().string(containsString(error.getMessage())))
					.andReturn();
			SecretRedactionTestAssertions.assertHtmlRedactsCardSecrets(
					result.getResponse().getContentAsString(StandardCharsets.UTF_8),
					VALID_CVV,
					VALID_PAN);

			CartCheckoutForm returnedForm = (CartCheckoutForm) result.getModelAndView().getModel().get("paymentRequest");
			assertThat(returnedForm.getCardNumber()).isNull();
			assertThat(returnedForm.getCardCvv()).isNull();
			assertThat(returnedForm.getCardHolderName()).isEqualTo("NGUYEN VAN A");
			assertThat(returnedForm.getCardExpiry()).isEqualTo("12/28");
			assertThat(returnedForm.getCustomerName()).isEqualTo("Khách hàng giữ lại");
			assertThat(returnedForm.getCustomerPhone()).isEqualTo("0901234567");
			assertThat(((Cart) session.getAttribute(CartController.ATTR_CART)).isEmpty()).isFalse();
			assertThat(session.getAttribute(CartController.ATTR_APPLIED_VOUCHER)).isEqualTo(APPLIED_VOUCHER);
		}
	}

	@Test
	void checkout_formValidationAndTypeMismatchErrors_return400WithoutCallingSalesService() throws Exception {
		List<ValidationCase> cases = List.of(
				new ValidationCase("customerPhone", "12345", "Số điện thoại"),
				new ValidationCase("customerName", "A".repeat(101), "tối đa 100 ký tự"),
				new ValidationCase("methodType", "COD", "không được hỗ trợ tại quầy"),
				new ValidationCase("cashReceived", "abc", "số nguyên VND hợp lệ"));

		for (ValidationCase testCase : cases) {
			reset(salesService, cartService);
			BonsaiProduct product = sampleProduct();
			MockHttpSession session = sessionWithCart(product, 2);
			Cart cart = (Cart) session.getAttribute(CartController.ATTR_CART);
			stubCartView(cart);

			var requestBuilder = post("/sales/checkout")
					.session(session)
					.with(user("staff1").roles("STAFF"))
					.with(csrf())
					.param("cardNumber", VALID_PAN)
					.param("cardHolderName", "NGUYEN VAN A")
					.param("cardExpiry", "12/28")
					.param("cardCvv", VALID_CVV);

			if (!"methodType".equals(testCase.paramName())) {
				requestBuilder.param("methodType", "CREDIT_CARD");
			}
			requestBuilder.param(testCase.paramName(), testCase.invalidValue());

			MvcResult result = mockMvc.perform(requestBuilder)
					.andExpect(status().isBadRequest())
					.andExpect(view().name("cart/index"))
					.andExpect(content().string(containsString(testCase.expectedSnippet())))
					.andReturn();
			SecretRedactionTestAssertions.assertHtmlRedactsCardSecrets(
					result.getResponse().getContentAsString(StandardCharsets.UTF_8),
					VALID_CVV,
					VALID_PAN);

			verifyNoInteractions(salesService);
			CartCheckoutForm returnedForm = (CartCheckoutForm) result.getModelAndView().getModel().get("paymentRequest");
			assertThat(returnedForm.getCardNumber()).isNull();
			assertThat(returnedForm.getCardCvv()).isNull();
			assertThat(((Cart) session.getAttribute(CartController.ATTR_CART)).isEmpty()).isFalse();
			assertThat(session.getAttribute(CartController.ATTR_APPLIED_VOUCHER)).isEqualTo(APPLIED_VOUCHER);
		}
	}

	@Test
	void checkout_conflicts_return409AndRebuildCartView() throws Exception {
		BonsaiOrder order = dummyOrder(UUID.randomUUID().toString());
		List<ConflictCase> cases = List.of(
				new ConflictCase(
						new PriceChangedException("Giá bán đã thay đổi từ 125.000 đ → 150.000 đ."),
						"125.000 đ → 150.000 đ"),
				new ConflictCase(
						new InsufficientStockException("Tồn kho không đủ: hiện còn 1 / đặt 2."),
						"hiện còn 1 / đặt 2"),
				new ConflictCase(
						new OrderCompletionFailure(order, "Stock changed concurrently"),
						"Tồn kho đã thay đổi trong lúc hoàn tất đơn hàng."));

		for (ConflictCase testCase : cases) {
			reset(salesService, cartService);
			BonsaiProduct product = sampleProduct();
			MockHttpSession session = sessionWithCart(product, 2);
			Cart cart = (Cart) session.getAttribute(CartController.ATTR_CART);
			stubCartView(cart);

			when(salesService.checkout(
					any(Cart.class),
					eq(APPLIED_VOUCHER),
					any(PaymentRequest.class),
					eq(INITIAL_QR_REF),
					any(UserAccount.class)))
					.thenThrow(testCase.exception());

			MvcResult result = mockMvc.perform(post("/sales/checkout")
							.session(session)
							.with(user("staff1").roles("STAFF"))
							.with(csrf())
							.param("methodType", "CREDIT_CARD")
							.param("cardNumber", VALID_PAN)
							.param("cardHolderName", "NGUYEN VAN A")
							.param("cardExpiry", "12/28")
							.param("cardCvv", VALID_CVV))
					.andExpect(status().isConflict())
					.andExpect(view().name("cart/index"))
					.andExpect(content().string(containsString(testCase.expectedSnippet())))
					.andReturn();
			SecretRedactionTestAssertions.assertHtmlRedactsCardSecrets(
					result.getResponse().getContentAsString(StandardCharsets.UTF_8),
					VALID_CVV,
					VALID_PAN);

			verify(cartService).buildCartView(
					any(Cart.class),
					eq(APPLIED_VOUCHER),
					any(UserAccount.class),
					eq(INITIAL_QR_REF));
			CartCheckoutForm returnedForm = (CartCheckoutForm) result.getModelAndView().getModel().get("paymentRequest");
			assertThat(returnedForm.getCardNumber()).isNull();
			assertThat(returnedForm.getCardCvv()).isNull();
			assertThat(((Cart) session.getAttribute(CartController.ATTR_CART)).isEmpty()).isFalse();
			assertThat(session.getAttribute(CartController.ATTR_APPLIED_VOUCHER)).isEqualTo(APPLIED_VOUCHER);
		}
	}

	@Test
	void checkout_accessControlAndCsrf_blocksAnonymousPureManagerAndMissingCsrf() throws Exception {
		mockMvc.perform(post("/sales/checkout").with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));

		mockMvc.perform(post("/sales/checkout")
						.with(user("manager").roles("MANAGER"))
						.with(csrf()))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/sales/checkout")
						.with(user("staff1").roles("STAFF")))
				.andExpect(status().isForbidden());

		verifyNoInteractions(salesService);
	}

	private record ActorCase(String username, String[] roles) {
	}

	private record ValidationCase(String paramName, String invalidValue, String expectedSnippet) {
	}

	private record ConflictCase(RuntimeException exception, String expectedSnippet) {
	}

}
