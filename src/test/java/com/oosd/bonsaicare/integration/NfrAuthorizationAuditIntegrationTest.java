package com.oosd.bonsaicare.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.oosd.bonsaicare.config.SecurityConfig;
import com.oosd.bonsaicare.controller.CartController;
import com.oosd.bonsaicare.controller.InventoryController;
import com.oosd.bonsaicare.controller.OrderController;
import com.oosd.bonsaicare.controller.ProductController;
import com.oosd.bonsaicare.controller.VoucherController;
import com.oosd.bonsaicare.dto.CatalogSearchCriteria;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.VoucherRepository;
import com.oosd.bonsaicare.service.CartService;
import com.oosd.bonsaicare.service.InventoryService;
import com.oosd.bonsaicare.service.OrderQueryService;
import com.oosd.bonsaicare.service.ProductService;
import com.oosd.bonsaicare.service.SalesService;
import com.oosd.bonsaicare.service.VoucherService;
import com.oosd.bonsaicare.service.payment.PaymentRequest;

/**
 * Kiểm thử kiểm toán toàn diện phòng thủ phân quyền 03 lớp theo từng dòng ma trận {@code BR-09}
 * ({@code TASK-77}, {@code TC-NFR-03}, {@code NFR-03}, {@code A-07}, {@code D1}, {@code D18}, {@code GAP-04}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NfrAuthorizationAuditIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BonsaiCatalog bonsaiCatalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private VoucherRepository voucherRepository;

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private ProductService productService;

	@Autowired
	private InventoryService inventoryService;

	@Autowired
	private VoucherService voucherService;

	@Autowired
	private CartService cartService;

	@Autowired
	private SalesService salesService;

	@Autowired
	private OrderQueryService orderQueryService;

	@Test
	void tcNfr03_securityConfigAndAllBusinessControllersServicesEnforceMethodSecurity() throws Exception {
		// Lớp 2 bật @EnableMethodSecurity trên SecurityConfig
		assertThat(SecurityConfig.class.isAnnotationPresent(EnableMethodSecurity.class)).isTrue();

		// Toàn bộ 05 Controller nghiệp vụ có @PreAuthorize khớp BR-09
		assertThat(ProductController.class.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasRole('MANAGER')");
		assertThat(InventoryController.class.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasRole('MANAGER')");
		assertThat(VoucherController.class.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasRole('MANAGER')");
		assertThat(CartController.class.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasRole('STAFF')");
		assertThat(OrderController.class.getAnnotation(PreAuthorize.class).value())
				.isEqualTo("hasAnyRole('MANAGER','STAFF')");

		// Hai tuyến bán tại quầy trên ProductController ghi đè đúng hasRole('STAFF')
		Method listCatalog = ProductController.class.getDeclaredMethod("listCatalog", java.util.Map.class,
				org.springframework.ui.Model.class);
		Method showCatalogDetail = ProductController.class.getDeclaredMethod("showCatalogDetail", String.class,
				org.springframework.ui.Model.class);
		assertThat(listCatalog.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasRole('STAFF')");
		assertThat(showCatalogDetail.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasRole('STAFF')");

		// Toàn bộ 06 Service nghiệp vụ có @PreAuthorize (ở cấp lớp hoặc từng phương thức nghiệp vụ)
		assertThat(CartService.class.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasRole('STAFF')");
		assertThat(SalesService.class.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasRole('STAFF')");
		assertThat(OrderQueryService.class.getAnnotation(PreAuthorize.class).value())
				.isEqualTo("hasAnyRole('MANAGER','STAFF')");

		assertAllPublicInstanceMethodsSecured(ProductService.class, Set.of());
		assertAllPublicInstanceMethodsSecured(InventoryService.class, Set.of());
		assertAllPublicInstanceMethodsSecured(
				VoucherService.class,
				Set.of("getThresholdPolicy", "validateAndGet", "currentBusinessTime"));
	}

	@Test
	void tcNfr03_exhaustiveBr09RouteMatrixForStaffPureManagerPureOwnerAndH2Console() throws Exception {
		BonsaiProduct existingProduct = bonsaiCatalog.findAll().stream().findFirst().orElseThrow();
		String productId = existingProduct.getId().toString();
		Voucher existingVoucher = voucherRepository.findAll().stream().findFirst().orElseThrow();
		Long voucherId = existingVoucher.getId();

		long productsBefore = bonsaiCatalog.count();
		long vouchersBefore = voucherRepository.count();

		// 1. STAFF thuần bị 403 trên 100% route quản trị (/products/**, /inventory/**, /vouchers/**)
		List<String> managerGetRoutes = List.of(
				"/products",
				"/products/new",
				"/products/" + productId,
				"/products/" + productId + "/edit",
				"/inventory",
				"/inventory/restock",
				"/inventory/receipts",
				"/vouchers",
				"/vouchers/new",
				"/vouchers/" + voucherId + "/edit");
		for (String route : managerGetRoutes) {
			mockMvc.perform(get(route).with(user("staff1").roles("STAFF")))
					.andExpect(status().isForbidden())
					.andExpect(forwardedUrl("/error"));
		}

		List<String> managerPostRoutes = List.of(
				"/products",
				"/products/" + productId,
				"/products/" + productId + "/deactivate",
				"/products/" + productId + "/activate",
				"/inventory/restock",
				"/vouchers",
				"/vouchers/" + voucherId,
				"/vouchers/" + voucherId + "/toggle",
				"/vouchers/threshold");
		for (String route : managerPostRoutes) {
			mockMvc.perform(post(route).with(user("staff1").roles("STAFF")).with(csrf()))
					.andExpect(status().isForbidden())
					.andExpect(forwardedUrl("/error"));
		}

		assertThat(bonsaiCatalog.count()).isEqualTo(productsBefore);
		assertThat(voucherRepository.count()).isEqualTo(vouchersBefore);

		// 2. MANAGER thuần bị 403 trên 100% route bán tại quầy (/catalog/**, /cart/**, /sales/checkout)
		List<String> staffGetRoutes = List.of(
				"/catalog",
				"/catalog/" + productId,
				"/cart");
		for (String route : staffGetRoutes) {
			mockMvc.perform(get(route).with(user("manager").roles("MANAGER")))
					.andExpect(status().isForbidden())
					.andExpect(forwardedUrl("/error"));
		}

		List<String> staffPostRoutes = List.of(
				"/cart/items",
				"/cart/items/line-1",
				"/cart/items/line-1/remove",
				"/cart/clear",
				"/cart/voucher",
				"/cart/voucher/remove",
				"/sales/checkout");
		for (String route : staffPostRoutes) {
			mockMvc.perform(post(route).with(user("manager").roles("MANAGER")).with(csrf()))
					.andExpect(status().isForbidden())
					.andExpect(forwardedUrl("/error"));
		}

		// 3. MANAGER + STAFF (owner) truy cập hợp lệ cả 2 khu vực quản trị, bán tại quầy và lịch sử đơn
		for (String route : List.of("/products", "/inventory", "/inventory/restock", "/inventory/receipts",
				"/vouchers", "/catalog", "/cart", "/orders")) {
			mockMvc.perform(get(route).with(user("owner").roles("MANAGER", "STAFF")))
					.andExpect(status().isOk());
		}

		// 4. GAP-04: /h2-console/** bị chặn khi spring.h2.console.enabled=false
		mockMvc.perform(get("/h2-console"))
				.andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/h2-console").with(user("manager").roles("MANAGER")))
				.andExpect(status().isNotFound());
	}

	@Test
	void tcNfr03_layer2ServicePreAuthorizeBlocksDirectUnauthorizedInvocations() {
		UserAccount staff1 = userAccountManagement.findByUsername("staff1").orElseThrow();
		ProductIdentifier existingId = bonsaiCatalog.findAll().stream().findFirst().orElseThrow().getId();

		// Chưa đăng nhập -> bị chặn ở tầng proxy Service
		SecurityContextHolder.clearContext();
		assertDenied(() -> orderQueryService.findOrders(staff1, null, null, null));
		assertDenied(() -> productService.searchManagedProducts(new CatalogSearchCriteria()));
		assertDenied(() -> inventoryService.listInventory("all", null));
		assertDenied(() -> inventoryService.acquirePessimisticLock(existingId));
		assertDenied(() -> voucherService.listVouchers());
		assertDenied(() -> cartService.clearCart(new Cart()));
		assertDenied(() -> salesService.checkout(
				new Cart(), null, PaymentRequest.cash(null, 100_000L, true), null, staff1));

		// Vai trò CUSTOMER cũ (không phải vai trò nội bộ) -> bị chặn 100%
		runAs("legacy_customer", "ROLE_CUSTOMER", () -> {
			assertDenied(() -> orderQueryService.findOrders(staff1, null, null, null));
			assertDenied(() -> productService.searchActiveCatalog(new CatalogSearchCriteria()));
			assertDenied(() -> inventoryService.acquirePessimisticLock(existingId));
		});

		// STAFF thuần gọi trực tiếp Service quản trị -> AccessDeniedException
		runAs("staff1", "ROLE_STAFF", () -> {
			assertThatThrownBy(() -> productService.searchManagedProducts(new CatalogSearchCriteria()))
					.isInstanceOf(AccessDeniedException.class);
			assertThatThrownBy(() -> inventoryService.listInventory("all", null))
					.isInstanceOf(AccessDeniedException.class);
			assertThatThrownBy(() -> voucherService.listVouchers())
					.isInstanceOf(AccessDeniedException.class);
		});

		// MANAGER thuần gọi trực tiếp Service bán tại quầy -> AccessDeniedException
		runAs("manager", "ROLE_MANAGER", () -> {
			assertThatThrownBy(() -> productService.searchActiveCatalog(new CatalogSearchCriteria()))
					.isInstanceOf(AccessDeniedException.class);
			assertThatThrownBy(() -> cartService.clearCart(new Cart()))
					.isInstanceOf(AccessDeniedException.class);
			assertThatThrownBy(() -> salesService.checkout(
					new Cart(), null, PaymentRequest.cash(null, 100_000L, true), null, staff1))
					.isInstanceOf(AccessDeniedException.class);
		});
	}

	@Test
	void tcNfr03_layer3InactiveProductIsHiddenWith404OnStaffCatalogButVisibleToManager() throws Exception {
		BonsaiProduct inactive = new BonsaiProduct(
				"NFR-INA-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(),
				"Dụng cụ ngừng bán kiểm thử D6",
				BonsaiCurrencies.vnd(110_000L),
				ProductCategory.PRUNING_TOOL,
				SaleUnit.PIECE,
				"Cái 20 cm",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.PRUNING_SHAPING),
				null,
				"Sản phẩm ngừng kinh doanh");
		inactive.discontinue();
		BonsaiProduct saved = bonsaiCatalog.save(inactive);
		UniqueInventoryItem stock = inventory.save(new UniqueInventoryItem(saved, Quantity.of(0)));

		try {
			mockMvc.perform(get("/catalog/{id}", saved.getId()).with(user("staff1").roles("STAFF")))
					.andExpect(status().isNotFound());
			mockMvc.perform(get("/products/{id}", saved.getId()).with(user("manager").roles("MANAGER")))
					.andExpect(status().isOk());
		} finally {
			inventory.delete(stock);
			bonsaiCatalog.delete(saved);
		}
	}

	private static void assertAllPublicInstanceMethodsSecured(Class<?> serviceType, Set<String> excludedMethods) {
		for (Method method : serviceType.getDeclaredMethods()) {
			int modifiers = method.getModifiers();
			if (!Modifier.isPublic(modifiers) || Modifier.isStatic(modifiers) || method.isSynthetic()) {
				continue;
			}
			if (excludedMethods.contains(method.getName())) {
				continue;
			}
			boolean secured = method.isAnnotationPresent(PreAuthorize.class)
					|| serviceType.isAnnotationPresent(PreAuthorize.class);
			assertThat(secured)
					.as("Phương thức công khai %s.%s phải được bảo vệ bằng @PreAuthorize",
							serviceType.getSimpleName(), method.getName())
					.isTrue();
		}
	}

	private static void assertDenied(Runnable action) {
		assertThatThrownBy(action::run)
				.satisfies(ex -> assertThat(
						ex instanceof AccessDeniedException || ex instanceof AuthenticationException)
						.as("Kỳ vọng AccessDeniedException hoặc AuthenticationException nhưng nhận %s", ex.getClass())
						.isTrue());
	}

	private static void runAs(String username, String role, Runnable action) {
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken(
						username,
						"N/A",
						AuthorityUtils.createAuthorityList(role)));
		try {
			action.run();
		} finally {
			SecurityContextHolder.clearContext();
		}
	}

}
