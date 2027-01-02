package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.quantity.Metric;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import com.oosd.bonsaicare.dto.CartView;
import com.oosd.bonsaicare.dto.CatalogSearchResult;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.VoucherRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CartIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BonsaiCatalog catalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private VoucherRepository voucherRepository;

	@Autowired
	private BusinessTime businessTime;

	private String uniqueCode(String prefix) {
		return prefix + "_" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
	}

	private BonsaiProduct createFertilizerWithStock(long priceVnd, LocalDate expiryDate, int stock, boolean active) {
		String code = uniqueCode("PB");
		BonsaiProduct product = new BonsaiProduct(
				code,
				"Phân bón " + code,
				BonsaiCurrencies.vnd(priceVnd),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 500g",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.NUTRITION),
				expiryDate,
				"Sản phẩm kiểm thử tích hợp giỏ hàng");
		if (!active) {
			product.discontinue();
		}
		BonsaiProduct saved = catalog.save(product);
		inventory.save(new UniqueInventoryItem(saved, Quantity.of(stock, Metric.UNIT)));
		return saved;
	}

	private Voucher createVoucher(
			String code,
			long discountValue,
			long minOrderAmount,
			LocalDateTime validFrom,
			LocalDateTime validTo,
			boolean active) {
		Voucher voucher = new Voucher(
				code,
				"Voucher test " + code,
				DiscountType.FIXED_AMOUNT,
				discountValue,
				null,
				minOrderAmount,
				validFrom,
				validTo,
				active);
		return voucherRepository.save(voucher);
	}

	private CartView fetchCartView(MockHttpSession session) throws Exception {
		MvcResult result = mockMvc.perform(get("/cart")
						.session(session)
						.with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(view().name("cart/index"))
				.andReturn();
		return (CartView) result.getModelAndView().getModel().get("cartView");
	}

	@Test
	void accessControl_allowsStaffAndOwnerAndForbidsPureManagerAndMissingCsrf() throws Exception {

		mockMvc.perform(get("/cart"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));

		mockMvc.perform(get("/cart").with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(view().name("cart/index"));
		mockMvc.perform(get("/cart").with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().isOk())
				.andExpect(view().name("cart/index"));

		mockMvc.perform(get("/cart").with(user("manager").roles("MANAGER")))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/cart/items").with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/cart/items/item-1").with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/cart/items/item-1/remove").with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/cart/clear").with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/cart/voucher").with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/cart/voucher/remove").with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/cart/items").with(user("staff1").roles("STAFF")))
				.andExpect(status().isForbidden());
	}

	@ParameterizedTest
	@ValueSource(strings = {"0", "-1", "1.5", "abc", ""})
	void tcSal02_invalidQuantitiesReturn400AndPreserveExistingQuantity(String badQuantity) throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct product = createFertilizerWithStock(100_000L, today.plusDays(30), 5, true);
		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", badQuantity))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"));
		assertThat(fetchCartView(session).isEmpty()).isTrue();

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", "2"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/cart"));

		String itemId = fetchCartView(session).lines().get(0).cartItemId();
		mockMvc.perform(post("/cart/items/{id}", itemId)
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("quantity", badQuantity))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"));
		assertThat(fetchCartView(session).lines().get(0).quantity()).isEqualTo(2);
	}

	@Test
	void tcSal03_inactiveProductRejectedWith400() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct inactive = createFertilizerWithStock(100_000L, today.plusDays(30), 5, false);
		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", inactive.getId().toString())
						.param("quantity", "1"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"))
				.andExpect(content().string(containsString("ngừng kinh doanh")));

		assertThat(fetchCartView(session).isEmpty()).isTrue();
	}

	@Test
	void tcSal04_expiredProductUnderUtc7RejectedWith400() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct expired = createFertilizerWithStock(100_000L, today.minusDays(1), 5, true);
		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", expired.getId().toString())
						.param("quantity", "1"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"))
				.andExpect(content().string(containsString("hết hạn sử dụng")));

		assertThat(fetchCartView(session).isEmpty()).isTrue();
	}

	@Test
	void tcSal05_hardStockCapAccumulationUpdateRemoveClearAndZeroReservationA10() throws Exception {
		LocalDateTime now = businessTime.getTime();
		LocalDate today = now.toLocalDate();
		BonsaiProduct productA = createFertilizerWithStock(120_000L, today.plusDays(30), 3, true);
		BonsaiProduct productB = createFertilizerWithStock(80_000L, today.plusDays(30), 5, true);
		Voucher voucher = createVoucher(uniqueCode("VC"), 10_000L, 100_000L, now.minusDays(1), now.plusDays(1), true);
		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", productA.getId().toString())
						.param("quantity", "5"))
				.andExpect(status().isConflict())
				.andExpect(view().name("cart/index"))
				.andExpect(content().string(containsString("chỉ còn 3")));

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", productA.getId().toString())
						.param("quantity", "1"))
				.andExpect(status().is3xxRedirection());
		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", productA.getId().toString())
						.param("quantity", "1"))
				.andExpect(status().is3xxRedirection());

		CartView afterAdd = fetchCartView(session);
		assertThat(afterAdd.lines()).hasSize(1);
		assertThat(afterAdd.lines().get(0).quantity()).isEqualTo(2);
		String itemAId = afterAdd.lines().get(0).cartItemId();

		mockMvc.perform(post("/cart/items/{id}", itemAId)
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("quantity", "3"))
				.andExpect(status().is3xxRedirection());
		mockMvc.perform(post("/cart/items/{id}", itemAId)
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("quantity", "4"))
				.andExpect(status().isConflict())
				.andExpect(view().name("cart/index"));
		assertThat(fetchCartView(session).lines().get(0).quantity()).isEqualTo(3);

		mockMvc.perform(post("/cart/voucher")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("voucherCode", voucher.getCode()))
				.andExpect(status().is3xxRedirection());

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", productB.getId().toString())
						.param("quantity", "1"))
				.andExpect(status().is3xxRedirection());
		String itemBId = fetchCartView(session).lines().stream()
				.filter(line -> line.productId().equals(productB.getId()))
				.findFirst().orElseThrow().cartItemId();

		mockMvc.perform(post("/cart/items/{id}/remove", itemBId)
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf()))
				.andExpect(status().is3xxRedirection());
		assertThat(fetchCartView(session).appliedVoucherCode()).isEqualTo(voucher.getCode());

		mockMvc.perform(post("/cart/items/{id}/remove", itemAId)
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf()))
				.andExpect(status().is3xxRedirection());
		CartView afterEmpty = fetchCartView(session);
		assertThat(afterEmpty.isEmpty()).isTrue();
		assertThat(afterEmpty.appliedVoucherCode()).isNull();

		int dbStockA = inventory.findByProduct(productA).orElseThrow().getQuantity().getAmount().intValueExact();
		assertThat(dbStockA).isEqualTo(3);

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", productA.getId().toString())
						.param("quantity", "1"))
				.andExpect(status().is3xxRedirection());
		mockMvc.perform(post("/cart/clear")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf()))
				.andExpect(status().is3xxRedirection());
		assertThat(fetchCartView(session).isEmpty()).isTrue();
	}

	@Test
	void serverSidePricing_ignoresTamperedParamsAndRendersPaymentUiAndGuestFields() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct product = createFertilizerWithStock(150_000L, today.plusDays(30), 10, true);
		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", "2")
						.param("price", "1")
						.param("unitPrice", "1")
						.param("total", "1")
						.param("discount", "999999"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/cart"));

		MvcResult result = mockMvc.perform(get("/cart")
						.session(session)
						.with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(view().name("cart/index"))
				.andExpect(content().string(allOf(
						containsString("300.000 ₫"),
						containsString("action=\"/sales/checkout\""),
						containsString("name=\"customerName\""),
						containsString("name=\"customerPhone\""),
						containsString("value=\"CASH\""),
						containsString("value=\"CREDIT_CARD\""),
						containsString("value=\"BANK_TRANSFER_QR\""),
						containsString("id=\"qrCodeSvg\""),
						containsString("name=\"simulateSuccess\""),
						not(containsString("http://api.qrserver")))))
				.andReturn();

		CartView view = (CartView) result.getModelAndView().getModel().get("cartView");
		String qrRef = (String) session.getAttribute("qrTransferReference");
		assertThat(view.priceBreakdown().subtotalAmount()).isEqualTo(300_000L);
		assertThat(view.qrPreview().qrSessionId()).isEqualTo(qrRef);
		assertThat(result.getResponse().getContentAsString()).contains(qrRef);

		assertThat(session.getAttribute("cardNumber")).isNull();
		assertThat(session.getAttribute("cardCvv")).isNull();
		assertThat(session.getAttribute("paymentRequest")).isNull();
	}

	@Test
	void tcVch06_invalidVouchersReturn400WithSpecificReasonAndDisableCheckout() throws Exception {
		LocalDateTime now = businessTime.getTime();
		LocalDate today = now.toLocalDate();
		BonsaiProduct product = createFertilizerWithStock(150_000L, today.plusDays(30), 10, true);
		Voucher inactive = createVoucher(uniqueCode("OFF"), 20_000L, 0L, now.minusDays(5), now.plusDays(5), false);
		Voucher future = createVoucher(uniqueCode("FUT"), 20_000L, 0L, now.plusDays(2), now.plusDays(10), true);
		Voucher expired = createVoucher(uniqueCode("EXP"), 20_000L, 0L, now.minusDays(10), now.minusDays(1), true);
		Voucher highMin = createVoucher(uniqueCode("MIN"), 20_000L, 500_000L, now.minusDays(5), now.plusDays(5), true);

		MockHttpSession session = new MockHttpSession();
		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", "1"))
				.andExpect(status().is3xxRedirection());

		assertVoucherRejected(session, uniqueCode("NOPE"), "không tồn tại");
		assertVoucherRejected(session, inactive.getCode(), "tạm ngừng");
		assertVoucherRejected(session, future.getCode(), "chưa đến thời gian hiệu lực");
		assertVoucherRejected(session, expired.getCode(), "hết hạn");
		assertVoucherRejected(session, highMin.getCode(), "giá trị tối thiểu");
	}

	@Test
	void tcVch07_secondVoucherAndMultipleCodesRejectedWith400() throws Exception {
		LocalDateTime now = businessTime.getTime();
		LocalDate today = now.toLocalDate();
		BonsaiProduct product = createFertilizerWithStock(250_000L, today.plusDays(30), 10, true);
		Voucher v1 = createVoucher(uniqueCode("ONE"), 20_000L, 100_000L, now.minusDays(1), now.plusDays(5), true);
		Voucher v2 = createVoucher(uniqueCode("TWO"), 30_000L, 100_000L, now.minusDays(1), now.plusDays(5), true);

		MockHttpSession session = new MockHttpSession();
		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", "1"))
				.andExpect(status().is3xxRedirection());

		assertVoucherRejected(session, v1.getCode() + ", " + v2.getCode(), "tối đa 01 mã voucher");

		mockMvc.perform(post("/cart/voucher")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("voucherCode", "  " + v1.getCode().toLowerCase() + "  "))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/cart"));
		assertThat(fetchCartView(session).appliedVoucherCode()).isEqualTo(v1.getCode());

		assertVoucherRejected(session, v2.getCode(), "tối đa 01 mã voucher");
		assertThat(fetchCartView(session).appliedVoucherCode()).isEqualTo(v1.getCode());
	}

	@Test
	void tcVch08_reducingQuantityBelowMinOrderBlocksCheckoutUntilVoucherRemoved() throws Exception {
		LocalDateTime now = businessTime.getTime();
		LocalDate today = now.toLocalDate();
		BonsaiProduct product = createFertilizerWithStock(110_000L, today.plusDays(30), 10, true);
		Voucher voucher = createVoucher(uniqueCode("V200"), 20_000L, 200_000L, now.minusDays(1), now.plusDays(5), true);
		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", "2"))
				.andExpect(status().is3xxRedirection());
		mockMvc.perform(post("/cart/voucher")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("voucherCode", voucher.getCode()))
				.andExpect(status().is3xxRedirection());

		CartView validView = fetchCartView(session);
		assertThat(validView.voucherValid()).isTrue();
		assertThat(validView.canCheckout()).isTrue();
		String itemId = validView.lines().get(0).cartItemId();

		mockMvc.perform(post("/cart/items/{id}", itemId)
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("quantity", "1"))
				.andExpect(status().is3xxRedirection());

		CartView degradedView = fetchCartView(session);
		assertThat(degradedView.appliedVoucherCode()).isEqualTo(voucher.getCode());
		assertThat(degradedView.voucherValid()).isFalse();
		assertThat(degradedView.voucherError()).contains("giá trị tối thiểu");
		assertThat(degradedView.canCheckout()).isFalse();

		mockMvc.perform(post("/cart/voucher/remove")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf()))
				.andExpect(status().is3xxRedirection());

		CartView recoveredView = fetchCartView(session);
		assertThat(recoveredView.appliedVoucherCode()).isNull();
		assertThat(recoveredView.voucherError()).isNull();
		assertThat(recoveredView.canCheckout()).isTrue();
	}

	@Test
	void sessionIsolation_logoutClearsCartVoucherAndQrBeforeNextStaffLogin() throws Exception {
		LocalDateTime now = businessTime.getTime();
		LocalDate today = now.toLocalDate();
		BonsaiProduct product = createFertilizerWithStock(200_000L, today.plusDays(30), 10, true);
		Voucher voucher = createVoucher(uniqueCode("ISO"), 20_000L, 100_000L, now.minusDays(1), now.plusDays(5), true);

		MvcResult staff1Login = mockMvc.perform(post("/login")
						.param("username", "staff1")
						.param("password", "staff1-dev-only")
						.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andReturn();
		MockHttpSession staff1Session = (MockHttpSession) staff1Login.getRequest().getSession(false);
		assertThat(staff1Session).isNotNull();

		mockMvc.perform(post("/cart/items")
						.session(staff1Session)
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", "1"))
				.andExpect(status().is3xxRedirection());
		mockMvc.perform(post("/cart/voucher")
						.session(staff1Session)
						.with(csrf())
						.param("voucherCode", voucher.getCode()))
				.andExpect(status().is3xxRedirection());

		String staff1QrRef = (String) staff1Session.getAttribute("qrTransferReference");
		Cart staff1Cart = (Cart) staff1Session.getAttribute("cart");
		assertThat(staff1Cart).isNotNull();
		assertThat(staff1Cart.isEmpty()).isFalse();
		assertThat(staff1QrRef).isNotBlank();

		mockMvc.perform(post("/logout")
						.session(staff1Session)
						.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?logout"));
		assertThat(staff1Session.isInvalid()).isTrue();

		MvcResult staff2Login = mockMvc.perform(post("/login")
						.param("username", "staff2")
						.param("password", "staff2-dev-only")
						.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andReturn();
		MockHttpSession staff2Session = (MockHttpSession) staff2Login.getRequest().getSession(false);
		assertThat(staff2Session).isNotNull();

		MvcResult staff2CartResult = mockMvc.perform(get("/cart").session(staff2Session))
				.andExpect(status().isOk())
				.andReturn();
		CartView staff2View = (CartView) staff2CartResult.getModelAndView().getModel().get("cartView");
		String staff2QrRef = (String) staff2Session.getAttribute("qrTransferReference");

		assertThat(staff2View.isEmpty()).isTrue();
		assertThat(staff2View.appliedVoucherCode()).isNull();
		assertThat(staff2QrRef).isNotBlank().isNotEqualTo(staff1QrRef);
	}

	@Test
	void addFromCatalog_withReturnUrl_staysOnCatalogUpdatesBadgeAndAccumulates() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct product = createFertilizerWithStock(100_000L, today.plusDays(30), 5, true);
		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", "1")
						.param("returnUrl", "/catalog"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/catalog"))
				.andExpect(flash().attribute("flashSuccess", "Đã thêm sản phẩm vào giỏ hàng."));

		mockMvc.perform(get("/catalog")
						.session(session)
						.with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/list"))
				.andExpect(content().string(allOf(
						containsString("Đã thêm sản phẩm vào giỏ hàng."),
						containsString("bonsai-cart-badge"),
						containsString(">1<"))));

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", "1")
						.param("returnUrl", "/catalog"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/catalog"));

		mockMvc.perform(get("/catalog")
						.session(session)
						.with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/list"))
				.andExpect(content().string(allOf(
						containsString("bonsai-cart-badge"),
						containsString(">2<"))));

		assertThat(fetchCartView(session).lines().get(0).quantity()).isEqualTo(2);
	}

	@Test
	void addFromFilteredCatalog_withVietnameseKeyword_preservesFiltersAndRestoresFlash() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		String code = uniqueCode("PBVN");
		BonsaiProduct product = catalog.save(new BonsaiProduct(
				code,
				"Phân bón (500g) " + code,
				BonsaiCurrencies.vnd(120_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 500g",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.NUTRITION),
				today.plusDays(30),
				"Kiểm thử giữ bộ lọc tiếng Việt"));
		inventory.save(new UniqueInventoryItem(product, Quantity.of(5, Metric.UNIT)));
		MockHttpSession session = new MockHttpSession();

		MvcResult catalogPage = mockMvc.perform(get("/catalog")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.param("keyword", "phân bón (500g)")
						.param("category", "FERTILIZER"))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/list"))
				.andReturn();

		String catalogHtml = HtmlUtils.htmlUnescape(
				catalogPage.getResponse().getContentAsString(StandardCharsets.UTF_8));
		Matcher matcher = Pattern.compile("name=\"returnUrl\" value=\"([^\"]+)\"").matcher(catalogHtml);
		assertThat(matcher.find()).as("Form thêm vào giỏ phải chứa input returnUrl").isTrue();
		String returnUrl = matcher.group(1);
		assertThat(returnUrl).startsWith("/catalog?keyword=").contains("&category=FERTILIZER");

		MvcResult postResult = mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", "1")
						.param("returnUrl", returnUrl))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl(returnUrl))
				.andReturn();

		String redirected = postResult.getResponse().getRedirectedUrl();
		MvcResult afterRedirect = mockMvc.perform(get(URI.create(redirected))
						.session(session)
						.with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/list"))
				.andExpect(content().string(allOf(
						containsString("Đã thêm sản phẩm vào giỏ hàng."),
						containsString("bonsai-cart-badge"),
						containsString(">1<"))))
				.andReturn();

		CatalogSearchResult searchResult = (CatalogSearchResult) afterRedirect.getModelAndView()
				.getModel().get("result");
		assertThat(searchResult.criteria().keyword()).isEqualTo("phân bón (500g)");
		assertThat(searchResult.criteria().category()).isEqualTo(ProductCategory.FERTILIZER);
	}

	@Test
	void addFromCatalogDetail_staysOnDetailAndUpdatesBadge() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct product = createFertilizerWithStock(100_000L, today.plusDays(30), 5, true);
		String detailUrl = "/catalog/" + product.getId();
		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", "2")
						.param("returnUrl", detailUrl))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl(detailUrl))
				.andExpect(flash().attribute("flashSuccess", "Đã thêm sản phẩm vào giỏ hàng."));

		mockMvc.perform(get(detailUrl)
						.session(session)
						.with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/detail"))
				.andExpect(content().string(allOf(
						containsString("Đã thêm sản phẩm vào giỏ hàng."),
						containsString("bonsai-cart-badge"),
						containsString(">2<"))));
	}

	@Test
	void addFromCatalog_exceedingStock_staysOnCatalogWithFlashError() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct product = createFertilizerWithStock(100_000L, today.plusDays(30), 2, true);
		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", "5")
						.param("returnUrl", "/catalog"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/catalog"))
				.andExpect(flash().attribute("flashError", containsString("chỉ còn")));

		mockMvc.perform(get("/catalog")
						.session(session)
						.with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/list"))
				.andExpect(content().string(containsString("chỉ còn")));

		assertThat(fetchCartView(session).isEmpty()).isTrue();
	}

	@Test
	void addFromCatalogDetail_inactiveProduct_redirectsToCatalogListWithFlashError() throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct inactive = createFertilizerWithStock(100_000L, today.plusDays(30), 5, false);
		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", inactive.getId().toString())
						.param("quantity", "1")
						.param("returnUrl", "/catalog/" + inactive.getId()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/catalog"))
				.andExpect(flash().attribute("flashError", containsString("ngừng kinh doanh")));

		mockMvc.perform(get("/catalog")
						.session(session)
						.with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/list"))
				.andExpect(content().string(containsString("ngừng kinh doanh")));
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"https://evil.com",
			"//evil.com/catalog",
			"/products",
			"/catalog/../products",
			"/catalog-evil",
			"/catalog?keyword={evil}",
			"/catalog\r\nSet-Cookie: a=b",
			"/catalog?keyword=%ZZ"
	})
	void addItem_maliciousReturnUrl_fallsBackToCartRedirect(String maliciousReturnUrl) throws Exception {
		LocalDate today = businessTime.getTime().toLocalDate();
		BonsaiProduct product = createFertilizerWithStock(100_000L, today.plusDays(30), 5, true);
		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/cart/items")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("productId", product.getId().toString())
						.param("quantity", "1")
						.param("returnUrl", maliciousReturnUrl))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/cart"));
	}

	private void assertVoucherRejected(MockHttpSession session, String code, String expectedMessagePart)
			throws Exception {
		MvcResult result = mockMvc.perform(post("/cart/voucher")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf())
						.param("voucherCode", code))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("cart/index"))
				.andExpect(content().string(containsString(expectedMessagePart)))
				.andReturn();
		assertThat(result.getModelAndView().getModel().get("checkoutAllowed")).isEqualTo(false);
	}

}
