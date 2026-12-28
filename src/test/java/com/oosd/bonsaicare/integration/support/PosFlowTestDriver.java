package com.oosd.bonsaicare.integration.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.Objects;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.Cart;
import org.salespointframework.order.Order.OrderIdentifier;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.util.MultiValueMap;

public class PosFlowTestDriver {

	private static final String ORDER_DETAIL_PREFIX = "/orders/";
	private static final String ATTR_CART = "cart";
	private static final String ATTR_APPLIED_VOUCHER = "appliedVoucherCode";
	private static final String ATTR_QR_REFERENCE = "qrTransferReference";

	private final MockMvc mockMvc;

	public PosFlowTestDriver(MockMvc mockMvc) {
		this.mockMvc = Objects.requireNonNull(mockMvc, "MockMvc không được để trống.");
	}

	public MvcResult browseCatalog(MockHttpSession session, String username, String... roles) throws Exception {
		return mockMvc.perform(get("/catalog")
				.session(session)
				.with(user(username).roles(roles)))
				.andReturn();
	}

	public MvcResult addItemToCart(
			MockHttpSession session,
			ProductIdentifier productId,
			int quantity,
			String username,
			String... roles) throws Exception {
		Objects.requireNonNull(productId, "ProductIdentifier không được để trống.");
		return mockMvc.perform(post("/cart/items")
				.session(session)
				.with(user(username).roles(roles))
				.with(csrf())
				.param("productId", productId.toString())
				.param("quantity", String.valueOf(quantity)))
				.andReturn();
	}

	public MvcResult updateCartItemQuantity(
			MockHttpSession session,
			String cartItemId,
			int quantity,
			String username,
			String... roles) throws Exception {
		Objects.requireNonNull(cartItemId, "CartItemId không được để trống.");
		return mockMvc.perform(post("/cart/items/{id}", cartItemId)
				.session(session)
				.with(user(username).roles(roles))
				.with(csrf())
				.param("quantity", String.valueOf(quantity)))
				.andReturn();
	}

	public MvcResult applyVoucher(
			MockHttpSession session,
			String rawVoucherCode,
			String username,
			String... roles) throws Exception {
		return mockMvc.perform(post("/cart/voucher")
				.session(session)
				.with(user(username).roles(roles))
				.with(csrf())
				.param("voucherCode", rawVoucherCode == null ? "" : rawVoucherCode))
				.andReturn();
	}

	public MvcResult openCart(MockHttpSession session, String username, String... roles) throws Exception {
		return mockMvc.perform(get("/cart")
				.session(session)
				.with(user(username).roles(roles)))
				.andReturn();
	}

	public MvcResult submitCheckout(
			MockHttpSession session,
			MultiValueMap<String, String> params,
			String username,
			String... roles) throws Exception {
		Objects.requireNonNull(params, "Tham số thanh toán không được để trống.");
		return mockMvc.perform(post("/sales/checkout")
				.session(session)
				.with(user(username).roles(roles))
				.with(csrf())
				.params(params))
				.andReturn();
	}

	public MvcResult viewOrderDetail(
			MockHttpSession session,
			OrderIdentifier orderId,
			String username,
			String... roles) throws Exception {
		Objects.requireNonNull(orderId, "OrderIdentifier không được để trống.");
		return mockMvc.perform(get("/orders/{id}", orderId.toString())
				.session(session)
				.with(user(username).roles(roles)))
				.andReturn();
	}

	public MvcResult listOrders(
			MockHttpSession session,
			String status,
			String keyword,
			String username,
			String... roles) throws Exception {
		MockHttpServletRequestBuilder request = get("/orders")
				.session(session)
				.with(user(username).roles(roles));
		if (status != null) {
			request.param("status", status);
		}
		if (keyword != null) {
			request.param("keyword", keyword);
		}
		return mockMvc.perform(request).andReturn();
	}

	public OrderIdentifier extractRedirectedOrderId(MvcResult checkoutResult) {
		Objects.requireNonNull(checkoutResult, "MvcResult không được để trống.");
		assertThat(checkoutResult.getResponse().getStatus()).isEqualTo(HttpStatus.FOUND.value());
		String location = checkoutResult.getResponse().getRedirectedUrl();
		assertThat(location)
				.as("Header Location phải chuyển hướng PRG tới /orders/{orderId}")
				.isNotBlank()
				.startsWith(ORDER_DETAIL_PREFIX);
		String rawOrderId = location.substring(ORDER_DETAIL_PREFIX.length());
		return OrderIdentifier.of(rawOrderId);
	}

	public Cart readSessionCart(MockHttpSession session) {
		Object attribute = session.getAttribute(ATTR_CART);
		return (attribute instanceof Cart cart) ? cart : null;
	}

	public String readSessionVoucherCode(MockHttpSession session) {
		Object attribute = session.getAttribute(ATTR_APPLIED_VOUCHER);
		return (attribute instanceof String code) ? code : null;
	}

	public String readSessionQrReference(MockHttpSession session) {
		Object attribute = session.getAttribute(ATTR_QR_REFERENCE);
		return (attribute instanceof String ref) ? ref : null;
	}

}
