package com.oosd.bonsaicare.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.quantity.Quantity;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.repository.BonsaiCatalog;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.core.read.ListAppender;

/**
 * Kiểm thử tích hợp bảo mật tài khoản, phiên, an toàn PCI và chính sách ẩn dữ liệu nhạy cảm trên
 * CSDL, {@code HttpSession}, HTML phản hồi và log SLF4J ({@code TASK-77}, {@code TC-NFR-02},
 * {@code NFR-02}, {@code PAY-BR03}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NfrSecurityPciIntegrationTest {

	private static final Pattern BCRYPT_HASH_PATTERN = Pattern.compile("^\\$2[aby]\\$\\d{2}\\$.{53}$");
	private static final String TEST_FULL_PAN = "4532015112830366";
	private static final String TEST_FORMATTED_PAN = "4532 0151 1283 0366";
	private static final String TEST_LAST4 = "0366";
	private static final String TEST_CVV = "947";
	private static final String TEST_CARD_HOLDER = "TRAN VAN BAO MAT";
	private static final String TEST_CUSTOMER_NAME = "Trần Văn Bảo Mật";
	private static final String TEST_CUSTOMER_PHONE = "0987654321";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private BonsaiCatalog bonsaiCatalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private OrderManagement<BonsaiOrder> orderManagement;

	private final List<BonsaiOrder> createdOrders = new ArrayList<>();
	private final List<UniqueInventoryItem> createdInventoryItems = new ArrayList<>();
	private final List<BonsaiProduct> createdProducts = new ArrayList<>();

	@AfterEach
	void tearDown() {
		for (BonsaiOrder order : createdOrders) {
			orderManagement.get(order.getId()).ifPresent(orderManagement::delete);
		}
		createdOrders.clear();

		if (!createdInventoryItems.isEmpty()) {
			inventory.deleteAll(createdInventoryItems);
			createdInventoryItems.clear();
		}
		if (!createdProducts.isEmpty()) {
			bonsaiCatalog.deleteAll(createdProducts);
			createdProducts.clear();
		}
	}

	@Test
	void tcNfr02_allStoredUserPasswordsAreBcryptHashedWithoutPlaintext() {
		List<Map<String, Object>> rows = jdbcTemplate.queryForList(
				"SELECT username, \"value\" AS password_hash FROM user_account");

		assertThat(rows).hasSizeGreaterThanOrEqualTo(4);
		for (Map<String, Object> row : rows) {
			String username = String.valueOf(row.get("USERNAME"));
			String hash = String.valueOf(row.get("PASSWORD_HASH"));
			assertThat(hash)
					.as("Mật khẩu tài khoản '%s' phải được băm bằng BCrypt", username)
					.matches(BCRYPT_HASH_PATTERN)
					.doesNotContain("-dev-only");
		}
	}

	@Test
	void tcNfr02_creditCardFlowsNeverLeakFullPanCvvOrCustomerPiiToDbSessionHtmlOrLogs() throws Exception {
		BonsaiProduct product = createSellableProduct();
		Logger appLogger = (Logger) LoggerFactory.getLogger("com.oosd.bonsaicare");
		ListAppender<ILoggingEvent> logAppender = new ListAppender<>();
		logAppender.start();
		appLogger.addAppender(logAppender);

		try {
			MockHttpSession session = new MockHttpSession();

			// Thêm sản phẩm vào giỏ
			mockMvc.perform(post("/cart/items")
							.session(session)
							.with(user("staff1").roles("STAFF"))
							.with(csrf())
							.param("productId", product.getId().toString())
							.param("quantity", "1"))
					.andExpect(status().is3xxRedirection());

			// 1. Nhánh lỗi đầu vào thẻ (HTTP 400 - thẻ hết hạn 01/20): không rò rỉ PAN/CVV ra HTML/session/log
			MvcResult invalidCardResult = mockMvc.perform(post("/sales/checkout")
							.session(session)
							.with(user("staff1").roles("STAFF"))
							.with(csrf())
							.param("methodType", "CREDIT_CARD")
							.param("customerName", TEST_CUSTOMER_NAME)
							.param("customerPhone", TEST_CUSTOMER_PHONE)
							.param("cardNumber", TEST_FORMATTED_PAN)
							.param("cardHolderName", TEST_CARD_HOLDER)
							.param("cardExpiry", "01/20")
							.param("cardCvv", TEST_CVV)
							.param("simulateSuccess", "true"))
					.andExpect(status().isBadRequest())
					.andReturn();

			String invalidCardHtml = invalidCardResult.getResponse().getContentAsString();
			assertNoCardSecretsInText("HTML 400 invalid card", invalidCardHtml);
			assertNoCardSecretsInSession(session);

			// 2. Nhánh mô phỏng thất bại (CANCELED): lưu đơn CANCELED với thẻ đã che, 0 PAN/CVV
			MvcResult failedResult = mockMvc.perform(post("/sales/checkout")
							.session(session)
							.with(user("staff1").roles("STAFF"))
							.with(csrf())
							.param("methodType", "CREDIT_CARD")
							.param("customerName", TEST_CUSTOMER_NAME)
							.param("customerPhone", TEST_CUSTOMER_PHONE)
							.param("cardNumber", TEST_FORMATTED_PAN)
							.param("cardHolderName", TEST_CARD_HOLDER)
							.param("cardExpiry", "12/30")
							.param("cardCvv", TEST_CVV)
							.param("simulateSuccess", "false"))
					.andExpect(status().isOk())
					.andReturn();

			String failedCartHtml = failedResult.getResponse().getContentAsString();
			assertNoCardSecretsInText("HTML cart payment failed", failedCartHtml);
			assertNoCardSecretsInSession(session);

			String failedOrderId = String.valueOf(failedResult.getModelAndView().getModel().get("failedOrderId"));
			trackCreatedOrder(failedOrderId);

			MvcResult failedDetailResult = mockMvc.perform(get("/orders/{id}", failedOrderId)
							.with(user("staff1").roles("STAFF")))
					.andExpect(status().isOk())
					.andReturn();
			String failedDetailHtml = failedDetailResult.getResponse().getContentAsString();
			assertThat(failedDetailHtml).contains(TEST_LAST4);
			assertNoCardSecretsInText("HTML order detail CANCELED", failedDetailHtml);

			// 3. Nhánh thành công (COMPLETED): lưu đơn PAID + COMPLETED, 0 PAN/CVV trong DB/HTML/session/log
			MvcResult successResult = mockMvc.perform(post("/sales/checkout")
							.session(session)
							.with(user("staff1").roles("STAFF"))
							.with(csrf())
							.param("methodType", "CREDIT_CARD")
							.param("customerName", TEST_CUSTOMER_NAME)
							.param("customerPhone", TEST_CUSTOMER_PHONE)
							.param("cardNumber", TEST_FULL_PAN)
							.param("cardHolderName", TEST_CARD_HOLDER)
							.param("cardExpiry", "12/30")
							.param("cardCvv", TEST_CVV)
							.param("simulateSuccess", "true"))
					.andExpect(status().is3xxRedirection())
					.andReturn();

			assertNoCardSecretsInSession(session);
			String redirectedUrl = successResult.getResponse().getRedirectedUrl();
			assertThat(redirectedUrl).startsWith("/orders/");
			String completedOrderId = redirectedUrl.substring("/orders/".length());
			trackCreatedOrder(completedOrderId);

			MvcResult completedDetailResult = mockMvc.perform(get(redirectedUrl)
							.with(user("staff1").roles("STAFF")))
					.andExpect(status().isOk())
					.andReturn();
			String completedDetailHtml = completedDetailResult.getResponse().getContentAsString();
			assertThat(completedDetailHtml).contains(TEST_LAST4);
			assertNoCardSecretsInText("HTML order detail COMPLETED", completedDetailHtml);

			// 4. Kiểm tra trực tiếp dữ liệu thô trong bảng ORDERS (kể cả snapshot & BLOB payment_method)
			assertDbOrdersRedactCardSecrets(List.of(failedOrderId, completedOrderId));

			// 5. Kiểm tra 100% log SLF4J không chứa PAN, CVV, tên/SĐT khách hay mật khẩu seed
			assertLogsRedactSensitiveData(logAppender.list);
		} finally {
			appLogger.detachAppender(logAppender);
			logAppender.stop();
		}
	}

	@Test
	void tcNfr02_sessionConfigUsesHttpOnly30mTimeoutAndRotatesSessionIdOnLogin() throws Exception {
		String mainYaml = Files.readString(Path.of("src/main/resources/application.yaml"), StandardCharsets.UTF_8);
		assertThat(mainYaml)
				.contains("timeout: 30m")
				.contains("http-only: true");

		MockHttpSession preLoginSession = new MockHttpSession();
		String sessionIdBeforeLogin = preLoginSession.getId();

		MvcResult loginResult = mockMvc.perform(post("/login")
						.session(preLoginSession)
						.with(request -> {
							request.setRequestedSessionId(sessionIdBeforeLogin);
							request.setRequestedSessionIdValid(true);
							return request;
						})
						.with(csrf())
						.param("username", "staff1")
						.param("password", "staff1-dev-only"))
				.andExpect(status().is3xxRedirection())
				.andReturn();

		String sessionIdAfterLogin = loginResult.getRequest().getSession(false).getId();
		assertThat(sessionIdAfterLogin)
				.as("Session ID phải được tái sinh (changeSessionId) sau khi đăng nhập để chống Session Fixation")
				.isNotEqualTo(sessionIdBeforeLogin);
	}

	private BonsaiProduct createSellableProduct() {
		BonsaiProduct product = bonsaiCatalog.save(new BonsaiProduct(
				"PCI-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(),
				"Phân bón kiểm thử PCI",
				BonsaiCurrencies.vnd(150_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				LocalDate.now().plusMonths(6),
				"Dùng cho kiểm thử TC-NFR-02"));
		createdProducts.add(product);
		createdInventoryItems.add(inventory.save(new UniqueInventoryItem(product, Quantity.of(10))));
		return product;
	}

	private void trackCreatedOrder(String orderId) {
		orderManagement.get(org.salespointframework.order.Order.OrderIdentifier.of(orderId))
				.ifPresent(createdOrders::add);
	}

	private void assertDbOrdersRedactCardSecrets(List<String> orderIds) {
		for (String orderId : orderIds) {
			Map<String, Object> row = jdbcTemplate.queryForMap(
					"SELECT payment_details_snapshot, payment_reference, cancel_reason, payment_method "
							+ "FROM orders WHERE order_id = ?",
					orderId);

			String snapshot = String.valueOf(row.get("PAYMENT_DETAILS_SNAPSHOT"));
			String paymentRef = String.valueOf(row.get("PAYMENT_REFERENCE"));
			String cancelReason = String.valueOf(row.get("CANCEL_REASON"));
			byte[] paymentMethodBlob = (byte[]) row.get("PAYMENT_METHOD");
			String paymentMethodText = (paymentMethodBlob == null)
					? ""
					: new String(paymentMethodBlob, StandardCharsets.ISO_8859_1);

			assertThat(snapshot).contains(TEST_LAST4);
			assertNoCardSecretsInText("DB payment_details_snapshot", snapshot);
			assertNoCardSecretsInText("DB payment_reference", paymentRef);
			assertNoCardSecretsInText("DB cancel_reason", cancelReason);
			assertNoCardSecretsInText("DB payment_method BLOB", paymentMethodText);
		}
	}

	private static void assertNoCardSecretsInSession(MockHttpSession session) {
		Enumeration<String> names = session.getAttributeNames();
		while (names.hasMoreElements()) {
			String name = names.nextElement();
			Object value = session.getAttribute(name);
			String serialized = String.valueOf(value);
			assertNoCardSecretsInText("HttpSession attribute " + name, serialized);
		}
	}

	private static void assertNoCardSecretsInText(String context, String content) {
		assertThat(content)
				.as("%s tuyệt đối không được chứa số thẻ đầy đủ hoặc mã CVV", context)
				.doesNotContain(TEST_FULL_PAN)
				.doesNotContain(TEST_FORMATTED_PAN)
				.doesNotContain("453201511283")
				.doesNotContain("cvv=" + TEST_CVV)
				.doesNotContain(">" + TEST_CVV + "<")
				.doesNotContain("value=\"" + TEST_CVV + "\"");
	}

	private static void assertLogsRedactSensitiveData(List<ILoggingEvent> events) {
		assertThat(events).isNotEmpty();
		for (ILoggingEvent event : events) {
			StringBuilder combined = new StringBuilder(event.getFormattedMessage());
			IThrowableProxy throwable = event.getThrowableProxy();
			while (throwable != null) {
				if (throwable.getMessage() != null) {
					combined.append(' ').append(throwable.getMessage());
				}
				throwable = throwable.getCause();
			}
			String logLine = combined.toString();
			assertThat(logLine)
					.as("Log SLF4J tuyệt đối không được ghi PAN đầy đủ, CVV, thông tin khách hàng hay mật khẩu")
					.doesNotContain(TEST_FULL_PAN)
					.doesNotContain(TEST_FORMATTED_PAN)
					.doesNotContain(TEST_CVV)
					.doesNotContain(TEST_CUSTOMER_NAME)
					.doesNotContain(TEST_CUSTOMER_PHONE)
					.doesNotContain("staff1-dev-only")
					.doesNotContain("manager-dev-only")
					.doesNotContain("JSESSIONID");
		}
	}

}
