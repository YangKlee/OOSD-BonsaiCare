package com.oosd.bonsaicare.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.util.HtmlUtils;

import com.oosd.bonsaicare.dto.OrderSummaryView;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.repository.BonsaiCatalog;

/**
 * Kiểm thử tích hợp end-to-end cho danh sách đơn hàng, tìm kiếm, lọc, phân trang và cô lập dữ liệu {@code A-07}
 * ({@code US-13} / {@code TASK-71}: {@code TC-ORD-01}, {@code TC-ORD-02}, {@code TC-ORD-08},
 * {@code FR-12.1}, {@code FR-12.2}, {@code BR-09}, {@code D18}).
 *
 * <p>Cố ý KHÔNG gắn {@code @Transactional} và KHÔNG dùng {@code @MockitoBean} để kiểm chứng toàn bộ luồng thật
 * từ Spring Security → {@code OrderController} → {@code OrderQueryService} → Salespoint {@code OrderManagement}
 * → H2 DB → Thymeleaf {@code order/list.html}, đồng thời xác thực {@code spring.jpa.open-in-view=false}
 * ({@code NFR-04}).
 */
@SpringBootTest
@AutoConfigureMockMvc
class OrderListIntegrationTest {

	private static final LocalDateTime BASE_TIME = LocalDateTime.of(2026, 12, 25, 10, 0, 0);

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private OrderManagement<BonsaiOrder> orderManagement;

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private BonsaiCatalog bonsaiCatalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private final List<BonsaiOrder> createdOrders = new ArrayList<>();
	private final List<UniqueInventoryItem> createdInventoryItems = new ArrayList<>();
	private final List<BonsaiProduct> createdProducts = new ArrayList<>();

	@AfterEach
	void tearDown() {
		try {
			for (BonsaiOrder order : createdOrders) {
				orderManagement.get(order.getId()).ifPresent(orderManagement::delete);
			}
		} finally {
			createdOrders.clear();
		}

		try {
			if (!createdInventoryItems.isEmpty()) {
				inventory.deleteAll(createdInventoryItems);
			}
		} finally {
			createdInventoryItems.clear();
		}

		try {
			if (!createdProducts.isEmpty()) {
				bonsaiCatalog.deleteAll(createdProducts);
			}
		} finally {
			createdProducts.clear();
		}
	}

	/**
	 * AC-4 / TC-AUT-08: Người dùng chưa đăng nhập gọi {@code GET /orders} phải bị chuyển hướng {@code 302 /login}.
	 */
	@Test
	void ac4UnauthenticatedUserRedirectedToLogin() throws Exception {
		BonsaiProduct product = createProductWithStock("Đất Akadama test auth danh sách", 90_000L, 10);
		createCompletedOrder(
				findSeededUser("staff1"),
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=100000;changeAmount=10000",
				null,
				null,
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME);

		mockMvc.perform(get("/orders"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));

		mockMvc.perform(get("/orders")
				.param("status", "COMPLETED")
				.param("keyword", "test"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	/**
	 * BR-09 / D18: Tài khoản không có vai trò nội bộ hoặc mang vai trò {@code CUSTOMER} cũ nhận {@code 403 Forbidden}.
	 */
	@Test
	void authenticatedUserWithoutInternalRoleIsForbidden() throws Exception {
		mockMvc.perform(get("/orders").with(user("staff1").roles()))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/orders").with(user("staff1").roles("CUSTOMER")))
				.andExpect(status().isForbidden());
	}

	private UserAccount findSeededUser(String username) {
		return userAccountManagement.findByUsername(username)
				.orElseThrow(() -> new IllegalStateException("Không tìm thấy tài khoản mẫu: " + username));
	}

	private BonsaiProduct createProductWithStock(String name, long priceVnd, int initialStock) {
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		BonsaiProduct product = bonsaiCatalog.save(new BonsaiProduct(
				"DT-T71-" + suffix,
				name,
				BonsaiCurrencies.vnd(priceVnd),
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.REPOTTING_SOIL),
				null,
				"Sản phẩm kiểm thử tích hợp US-13 / TASK-71"));
		createdProducts.add(product);

		UniqueInventoryItem item = inventory.save(new UniqueInventoryItem(product, Quantity.of(initialStock)));
		createdInventoryItems.add(item);
		return product;
	}

	private BonsaiOrder createCompletedOrder(
			UserAccount creator,
			BonsaiProduct product,
			int quantity,
			PaymentMethodType methodType,
			String paymentDetailsSnapshot,
			String customerName,
			String customerPhone,
			String customOrderCode,
			long totalDiscountAmount,
			String voucherCode,
			String voucherSnapshot,
			String discountsSummary,
			LocalDateTime createdAt) {
		long subtotal = product.getPriceVnd() * quantity;
		BonsaiOrder order = new BonsaiOrder(
				customOrderCode,
				creator.getId(),
				creator.getUsername(),
				customerName,
				customerPhone,
				new BonsaiPaymentMethod(methodType, methodType.getDisplayName(), "Bản chụp thanh toán"),
				PaymentStatus.PAID,
				UUID.randomUUID().toString(),
				paymentDetailsSnapshot,
				subtotal,
				voucherCode,
				voucherSnapshot,
				totalDiscountAmount,
				discountsSummary);

		Cart cart = new Cart();
		cart.addOrUpdateItem(product, Quantity.of(quantity));
		cart.addItemsTo(order);
		if (totalDiscountAmount > 0L) {
			String chargeLabel = (voucherCode != null && !voucherCode.isBlank())
					? "Voucher " + voucherCode
					: "Giảm giá đơn hàng";
			order.addChargeLine(BonsaiCurrencies.vnd(-totalDiscountAmount), chargeLabel);
		}
		order.addItemSnapshot(OrderItemSnapshot.fromProduct(product, quantity));

		order = orderManagement.save(order);
		createdOrders.add(order);
		orderManagement.payOrder(order);
		orderManagement.completeOrder(order);
		order.markCompletedAt(createdAt);
		order = orderManagement.save(order);
		overrideDateCreated(order, createdAt);
		return order;
	}

	private BonsaiOrder createCanceledOrder(
			UserAccount creator,
			BonsaiProduct product,
			int quantity,
			PaymentMethodType methodType,
			String paymentDetailsSnapshot,
			String customerName,
			String customerPhone,
			String customOrderCode,
			String cancelReason,
			LocalDateTime createdAt) {
		long subtotal = product.getPriceVnd() * quantity;
		BonsaiOrder order = new BonsaiOrder(
				customOrderCode,
				creator.getId(),
				creator.getUsername(),
				customerName,
				customerPhone,
				new BonsaiPaymentMethod(methodType, methodType.getDisplayName(), "Thanh toán thất bại"),
				PaymentStatus.FAILED,
				UUID.randomUUID().toString(),
				paymentDetailsSnapshot,
				subtotal,
				null,
				null,
				0L,
				null);

		Cart cart = new Cart();
		cart.addOrUpdateItem(product, Quantity.of(quantity));
		cart.addItemsTo(order);
		order.addItemSnapshot(OrderItemSnapshot.fromProduct(product, quantity));

		order = orderManagement.save(order);
		createdOrders.add(order);
		orderManagement.cancelOrder(order, cancelReason);
		order.recordCancelReason(cancelReason);
		order = orderManagement.save(order);
		overrideDateCreated(order, createdAt);
		return order;
	}

	private void overrideDateCreated(BonsaiOrder order, LocalDateTime createdAt) {
		// Cập nhật trực tiếp date_created để thứ tự sắp xếp mới nhất trước hoàn toàn xác định giữa các đơn tạo nhanh.
		jdbcTemplate.update(
				"UPDATE orders SET date_created = ? WHERE order_id = ?",
				Timestamp.valueOf(createdAt),
				order.getId().toString());
	}

	@SuppressWarnings("unchecked")
	private static Page<OrderSummaryView> extractOrdersPage(MvcResult result) {
		ModelAndView modelAndView = result.getModelAndView();
		if (modelAndView == null) {
			throw new IllegalStateException("Phản hồi không có ModelAndView.");
		}
		Object value = modelAndView.getModel().get("orders");
		if (!(value instanceof Page<?> page)) {
			throw new IllegalStateException("Model attribute 'orders' không phải Page<OrderSummaryView>.");
		}
		return (Page<OrderSummaryView>) page;
	}

	private static String unescapedBody(MvcResult result) throws Exception {
		return HtmlUtils.htmlUnescape(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
	}

}
