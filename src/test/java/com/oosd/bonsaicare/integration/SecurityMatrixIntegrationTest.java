package com.oosd.bonsaicare.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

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
import com.oosd.bonsaicare.service.OrderQueryService;

/**
 * Kiểm thử tích hợp xuyên tầng (Web MockMvc + Security + Service) cho ma trận phân quyền 3 lớp
 * {@code BR-09} (D18), xác thực {@code TC-AUT-01..12} và quyền sở hữu đơn hàng {@code TC-ORD-03}
 * ({@code A-07}) (TASK-81, US-15).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityMatrixIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private OrderManagement<BonsaiOrder> orderManagement;

	@Autowired
	private OrderQueryService orderQueryService;

	@Autowired
	private BonsaiCatalog bonsaiCatalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	private final List<BonsaiOrder> createdOrders = new ArrayList<>();
	private final List<UniqueInventoryItem> createdInventoryItems = new ArrayList<>();
	private final List<BonsaiProduct> createdProducts = new ArrayList<>();

	@BeforeEach
	void ensureDisabledStaffExists() {
		UserAccount disabledAccount = userAccountManagement.findByUsername("disabled_staff")
				.orElseGet(() -> userAccountManagement.create(
						"disabled_staff",
						UnencryptedPassword.of("disabled_staff-dev-only"),
						"disabled_staff@bonsaicare.local",
						Role.of("STAFF")));
		disabledAccount.setEnabled(false);
		userAccountManagement.save(disabledAccount);
	}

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
	void tcAut01To08_authenticationLifecycleAndSessionProtection() throws Exception {
		// Ẩn danh truy cập route bảo vệ -> redirect /login
		mockMvc.perform(get("/products")).andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/catalog")).andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/orders")).andExpect(redirectedUrl("/login"));

		// TC-AUT-01, 02, 11: Đăng nhập 3 tổ hợp vai trò và điều hướng đúng trang đích
		mockMvc.perform(post("/login")
						.param("username", "manager")
						.param("password", "manager-dev-only")
						.with(csrf()))
				.andExpect(authenticated().withUsername("manager"))
				.andExpect(redirectedUrl("/products"));

		mockMvc.perform(post("/login")
						.param("username", "staff1")
						.param("password", "staff1-dev-only")
						.with(csrf()))
				.andExpect(authenticated().withUsername("staff1"))
				.andExpect(redirectedUrl("/catalog"));

		mockMvc.perform(post("/login")
						.param("username", "owner")
						.param("password", "owner-dev-only")
						.with(csrf()))
				.andExpect(authenticated().withUsername("owner"))
				.andExpect(redirectedUrl("/"));

		// TC-AUT-04: Truy cập /login khi đã đăng nhập tự động chuyển hướng
		mockMvc.perform(get("/login").with(user("manager").roles("MANAGER")))
				.andExpect(redirectedUrl("/products"));
		mockMvc.perform(get("/login").with(user("staff1").roles("STAFF")))
				.andExpect(redirectedUrl("/catalog"));

		// TC-AUT-05 & 07: Sai mật khẩu, username lạ hoặc rỗng -> /login?error
		mockMvc.perform(post("/login")
						.param("username", "staff1")
						.param("password", "wrong-pass")
						.with(csrf()))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));
		mockMvc.perform(post("/login")
						.param("username", "ghost_account")
						.param("password", "any-pass")
						.with(csrf()))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));
		mockMvc.perform(post("/login")
						.param("username", "")
						.param("password", "any-pass")
						.with(csrf()))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));

		// TC-AUT-06: Tài khoản bị vô hiệu hóa (mật khẩu đúng -> /login?disabled, sai -> /login?error)
		mockMvc.perform(post("/login")
						.param("username", "disabled_staff")
						.param("password", "wrong-pass")
						.with(csrf()))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));
		mockMvc.perform(post("/login")
						.param("username", "disabled_staff")
						.param("password", "disabled_staff-dev-only")
						.with(csrf()))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?disabled"));

		// TC-AUT-08: Phiên hết hạn -> /login?expired
		mockMvc.perform(get("/orders").with(request -> {
					request.setRequestedSessionId("expired-id-matrix");
					request.setRequestedSessionIdValid(false);
					return request;
				}))
				.andExpect(redirectedUrl("/login?expired"));

		// TC-AUT-03: GET /logout trả 405; POST /logout hủy session và xóa cookie JSESSIONID
		mockMvc.perform(get("/logout").with(user("staff1").roles("STAFF")))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(header().string("Allow", "POST"));

		MockHttpSession session = new MockHttpSession();
		mockMvc.perform(post("/logout")
						.session(session)
						.with(user("staff1").roles("STAFF"))
						.with(csrf()))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?logout"))
				.andExpect(cookie().maxAge("JSESSIONID", 0));
		assertThat(session.isInvalid()).isTrue();
	}

	@Test
	void tcAut09To12_threeLayerRoleMatrixAndCsrfProtection() throws Exception {
		// TC-NFR-03: MockMvc kiểm tra phân quyền ở biên HTTP cùng ma trận BR-09.
		// TC-AUT-09: STAFF thuần bị chặn 403 trên mọi route quản trị
		mockMvc.perform(get("/products").with(user("staff1").roles("STAFF")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(get("/inventory").with(user("staff1").roles("STAFF")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(get("/vouchers").with(user("staff1").roles("STAFF")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(post("/products").with(user("staff1").roles("STAFF")).with(csrf()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));

		// TC-AUT-10: MANAGER thuần bị chặn 403 trên toàn bộ route bán tại quầy
		mockMvc.perform(get("/catalog").with(user("manager").roles("MANAGER")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(get("/cart").with(user("manager").roles("MANAGER")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(post("/sales/checkout").with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));

		// TC-AUT-11: Tài khoản kiêm nhiệm (MANAGER + STAFF) truy cập hợp lệ cả 2 khu vực
		mockMvc.perform(get("/products").with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/inventory").with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/vouchers").with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/catalog").with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().isOk());

		// TC-AUT-12: POST thiếu hoặc sai token CSRF đều trả 403
		mockMvc.perform(post("/login")
						.param("username", "manager")
						.param("password", "manager-dev-only"))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(post("/logout")
						.with(user("staff1").roles("STAFF"))
						.with(csrf().useInvalidToken()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(post("/products").with(user("manager").roles("MANAGER")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
	}

	@Test
	void tcOrd03_staffOnlyViewsOwnOrdersWhileManagerViewsAllOrders() throws Exception {
		UserAccount staff1 = userAccountManagement.findByUsername("staff1").orElseThrow();
		UserAccount staff2 = userAccountManagement.findByUsername("staff2").orElseThrow();
		UserAccount manager = userAccountManagement.findByUsername("manager").orElseThrow();
		UserAccount owner = userAccountManagement.findByUsername("owner").orElseThrow();

		String productCode = "ORD-SEC-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		BonsaiProduct product = bonsaiCatalog.save(new BonsaiProduct(
				productCode,
				"Phân bón kiểm thử A-07",
				BonsaiCurrencies.vnd(90_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				LocalDate.now().plusMonths(6),
				"Dùng cho kiểm thử phân quyền A-07"));
		createdProducts.add(product);
		createdInventoryItems.add(inventory.save(new UniqueInventoryItem(product, Quantity.of(10))));

		BonsaiOrder staff2Order = createCompletedOrder(
				staff2, product, "Nguyễn Thị Khách Riêng", "0912345678");
		String orderId = staff2Order.getId().toString();

		// Tầng Web: staff1 truy cập đơn của staff2 -> 403 và tuyệt đối không lộ tên/SĐT khách
		mockMvc.perform(get("/orders/{orderId}", orderId).with(user("staff1").roles("STAFF")))
				.andExpect(status().isForbidden())
				.andExpect(content().string(not(containsString("Nguyễn Thị Khách Riêng"))))
				.andExpect(content().string(not(containsString("0912345678"))));

		// Tầng Service: OrderQueryService cưỡng chế đồng thời lớp 2 (@PreAuthorize) và lớp 3 (quy tắc sở hữu A-07)
		runAs("staff1", "ROLE_STAFF", () -> assertThatThrownBy(() -> orderQueryService.getOrderDetail(orderId, staff1))
				.isInstanceOf(AccessDeniedException.class));

		// Chủ đơn (staff2), manager và owner đều xem được chi tiết đơn (200)
		mockMvc.perform(get("/orders/{orderId}", orderId).with(user("staff2").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(staff2Order.getOrderCode())));
		mockMvc.perform(get("/orders/{orderId}", orderId).with(user("manager").roles("MANAGER")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(staff2Order.getOrderCode())));
		mockMvc.perform(get("/orders/{orderId}", orderId).with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(staff2Order.getOrderCode())));

		runAs("staff2", "ROLE_STAFF", () -> assertThat(orderQueryService.getOrderDetail(orderId, staff2).orderCode())
				.isEqualTo(staff2Order.getOrderCode()));
		runAs("manager", "ROLE_MANAGER", () -> assertThat(orderQueryService.getOrderDetail(orderId, manager).orderCode())
				.isEqualTo(staff2Order.getOrderCode()));
		runAs("owner", new String[]{"ROLE_MANAGER", "ROLE_STAFF"},
				() -> assertThat(orderQueryService.getOrderDetail(orderId, owner).orderCode())
						.isEqualTo(staff2Order.getOrderCode()));
	}

	private static void runAs(String username, String role, Runnable action) {
		runAs(username, new String[]{role}, action);
	}

	private static void runAs(String username, String[] roles, Runnable action) {
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken(
						username,
						"N/A",
						AuthorityUtils.createAuthorityList(roles)));
		try {
			action.run();
		} finally {
			SecurityContextHolder.clearContext();
		}
	}

	private BonsaiOrder createCompletedOrder(
			UserAccount creator,
			BonsaiProduct product,
			String customerName,
			String customerPhone) {
		long subtotal = product.getPriceVnd();
		BonsaiOrder order = new BonsaiOrder(
				null,
				creator.getId(),
				creator.getUsername(),
				customerName,
				customerPhone,
				new BonsaiPaymentMethod(PaymentMethodType.CASH, "Tiền mặt tại quầy", "Khách đưa 90.000 đ"),
				PaymentStatus.PAID,
				UUID.randomUUID().toString(),
				"cashReceived=90000; changeAmount=0",
				subtotal,
				null,
				null,
				0L,
				null);

		Cart cart = new Cart();
		cart.addOrUpdateItem(product, Quantity.of(1));
		cart.addItemsTo(order);
		order.addItemSnapshot(OrderItemSnapshot.fromProduct(product, 1));

		order = orderManagement.save(order);
		orderManagement.payOrder(order);
		orderManagement.completeOrder(order);
		order.markCompletedAt(LocalDateTime.now());
		order = orderManagement.save(order);
		createdOrders.add(order);
		return order;
	}

}
