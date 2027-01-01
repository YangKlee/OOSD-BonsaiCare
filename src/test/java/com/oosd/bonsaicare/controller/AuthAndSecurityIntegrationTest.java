package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;

/**
 * Kiểm thử tích hợp MockMvc bao phủ đầy đủ kịch bản xác thực và phân quyền {@code TC-AUT-01..12}
 * (TASK-19, FR-01, FR-02, BR-09, D18, SDD §6.1–6.2).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndSecurityIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private BonsaiCatalog bonsaiCatalog;

	@Autowired
	private StockReceiptRepository stockReceiptRepository;

	@Autowired
	private VoucherRepository voucherRepository;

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

	@Test
	void tcAut01_managerLoginRedirectsToProductsAndShowsManagementMenu() throws Exception {
		mockMvc.perform(post("/login")
						.param("username", "manager")
						.param("password", "manager-dev-only")
						.with(csrf()))
				.andExpect(authenticated().withUsername("manager"))
				.andExpect(redirectedUrl("/products"));

		mockMvc.perform(get("/products").with(user("manager").roles("MANAGER")))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("href=\"/products\""),
						containsString("href=\"/inventory\""),
						containsString("href=\"/vouchers\""),
						containsString("href=\"/orders\""),
						not(containsString("href=\"/catalog\"")),
						not(containsString("href=\"/cart\"")))));
	}

	@Test
	void tcAut02_staffLoginRedirectsToCatalogAndShowsSalesMenu() throws Exception {
		mockMvc.perform(post("/login")
						.param("username", "staff1")
						.param("password", "staff1-dev-only")
						.with(csrf()))
				.andExpect(authenticated().withUsername("staff1"))
				.andExpect(redirectedUrl("/catalog"));

		mockMvc.perform(get("/catalog").with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("href=\"/catalog\""),
						containsString("href=\"/cart\""),
						containsString("href=\"/orders\""),
						not(containsString("href=\"/products\"")),
						not(containsString("href=\"/inventory\"")),
						not(containsString("href=\"/vouchers\"")))));
	}

	@Test
	void tcAut03_logoutRequiresPostWithCsrfAndRejectsGetWith405() throws Exception {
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

		mockMvc.perform(get("/login").param("logout", ""))
				.andExpect(status().isOk())
				.andExpect(view().name("auth/login"))
				.andExpect(content().string(allOf(
						containsString("alert-success"),
						containsString("Bạn đã đăng xuất khỏi hệ thống thành công."))));
	}

	@Test
	void tcAut04_authenticatedUserVisitingLoginRedirectsByRole_andHomeRendersWithoutLoop() throws Exception {
		mockMvc.perform(get("/login").with(user("manager").roles("MANAGER")))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/products"));

		mockMvc.perform(get("/login").with(user("staff1").roles("STAFF")))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/catalog"));

		mockMvc.perform(get("/login").with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/"));

		// Trang chủ trả 200 cho cả khách lẫn tài khoản kiêm nhiệm để không lặp redirect
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(view().name("index"))
				.andExpect(content().string(containsString("href=\"/login\"")));

		mockMvc.perform(get("/").with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().isOk())
				.andExpect(view().name("index"))
				.andExpect(content().string(containsString("Công việc tại cửa hàng")));
	}

	@Test
	void tcAut05_badCredentialsAndUnknownUsernameRedirectToGenericError() throws Exception {
		MvcResult badPassword = mockMvc.perform(post("/login")
						.param("username", "staff1")
						.param("password", "wrong-password")
						.with(csrf()))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"))
				.andReturn();
		assertThat(badPassword.getRequest().getSession(false)).isNull();

		mockMvc.perform(post("/login")
						.param("username", "unknown_user_999")
						.param("password", "any-password")
						.with(csrf()))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));

		mockMvc.perform(get("/login").param("error", ""))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("alert-danger"),
						containsString("Tên đăng nhập hoặc mật khẩu chưa đúng."),
						not(containsString("unknown_user_999")),
						not(containsString("/register")),
						not(containsString("Đăng ký")))));
	}

	@Test
	void tcAut06_disabledAndNonInternalAccountsAreRejected() throws Exception {
		// Mật khẩu sai trên tài khoản bị vô hiệu hóa không được lộ trạng thái disabled
		mockMvc.perform(post("/login")
						.param("username", "disabled_staff")
						.param("password", "wrong-password")
						.with(csrf()))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));

		// Mật khẩu đúng trên tài khoản bị vô hiệu hóa -> /login?disabled
		mockMvc.perform(post("/login")
						.param("username", "disabled_staff")
						.param("password", "disabled_staff-dev-only")
						.with(csrf()))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?disabled"));

		mockMvc.perform(get("/login").param("disabled", ""))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("alert-warning"),
						containsString("Tài khoản đã bị vô hiệu hóa."))));

		// Tài khoản có role lạ (không thuộc MANAGER/STAFF) bị từ chối đăng nhập
		String foreignUsername = "external-role-test";
		UserAccount externalAccount = userAccountManagement.create(
				foreignUsername,
				UnencryptedPassword.of("ExternalPass#1"),
				foreignUsername + "@example.test",
				Role.of("GUEST"));
		userAccountManagement.save(externalAccount);
		try {
			mockMvc.perform(post("/login")
							.param("username", foreignUsername)
							.param("password", "ExternalPass#1")
							.with(csrf()))
					.andExpect(unauthenticated())
					.andExpect(redirectedUrl("/login?error"));
		} finally {
			userAccountManagement.delete(externalAccount);
		}
	}

	@Test
	void tcAut07_blankCredentialsRedirectToErrorWithoutServerError() throws Exception {
		mockMvc.perform(post("/login")
						.param("username", "")
						.param("password", "some-password")
						.with(csrf()))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));

		mockMvc.perform(post("/login")
						.param("username", "staff1")
						.param("password", "")
						.with(csrf()))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));
	}

	@Test
	void tcAut08_unauthenticatedOrExpiredSessionRedirectsToLogin() throws Exception {
		mockMvc.perform(get("/orders"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));

		mockMvc.perform(get("/orders").with(request -> {
					request.setRequestedSessionId("expired-session-id");
					request.setRequestedSessionIdValid(false);
					return request;
				}))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?expired"));

		mockMvc.perform(get("/login").param("expired", ""))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("alert-info"),
						containsString("Phiên làm việc đã hết hạn."))));
	}

	@Test
	void tcAut09_staffCannotAccessManagementRoutesAndDataRemainsUnchanged() throws Exception {
		long productCount = bonsaiCatalog.count();
		long receiptCount = stockReceiptRepository.count();
		long voucherCount = voucherRepository.count();

		mockMvc.perform(get("/products/new").with(user("staff1").roles("STAFF")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(post("/products").with(user("staff1").roles("STAFF")).with(csrf()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(post("/inventory/restock").with(user("staff1").roles("STAFF")).with(csrf()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(post("/vouchers").with(user("staff1").roles("STAFF")).with(csrf()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));

		assertThat(bonsaiCatalog.count()).isEqualTo(productCount);
		assertThat(stockReceiptRepository.count()).isEqualTo(receiptCount);
		assertThat(voucherRepository.count()).isEqualTo(voucherCount);
	}

	@Test
	void tcAut10_pureManagerGets403OnCounterSalesRoutes() throws Exception {
		mockMvc.perform(get("/catalog").with(user("manager").roles("MANAGER")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(get("/cart").with(user("manager").roles("MANAGER")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(post("/cart/items").with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(post("/cart/voucher").with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(post("/sales/checkout").with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
	}

	@Test
	void tcAut11_dualRoleOwnerLogsInToHomeAndPassesUrlRulesForAllModules() throws Exception {
		mockMvc.perform(post("/login")
						.param("username", "owner")
						.param("password", "owner-dev-only")
						.with(csrf()))
				.andExpect(authenticated().withUsername("owner"))
				.andExpect(redirectedUrl("/"));

		mockMvc.perform(get("/products").with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/inventory").with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/vouchers").with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/catalog").with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().isOk());

		// Các endpoint chưa có handler GET/POST hoàn chỉnh vẫn phải vượt qua lớp SecurityFilterChain
		int cartStatus = mockMvc.perform(get("/cart").with(user("owner").roles("MANAGER", "STAFF")))
				.andReturn().getResponse().getStatus();
		int ordersStatus = mockMvc.perform(get("/orders").with(user("owner").roles("MANAGER", "STAFF")))
				.andReturn().getResponse().getStatus();
		assertThat(cartStatus).isNotIn(302, 403);
		assertThat(ordersStatus).isNotIn(302, 403);
	}

	@Test
	void tcAut12_postRequestsWithoutOrWithInvalidCsrfReturn403() throws Exception {
		long productCount = bonsaiCatalog.count();

		mockMvc.perform(post("/login")
						.param("username", "manager")
						.param("password", "manager-dev-only"))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));

		mockMvc.perform(post("/login")
						.param("username", "manager")
						.param("password", "manager-dev-only")
						.with(csrf().useInvalidToken()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));

		mockMvc.perform(post("/logout").with(user("staff1").roles("STAFF")))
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

		mockMvc.perform(post("/products")
						.with(user("manager").roles("MANAGER"))
						.with(csrf().useInvalidToken()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));

		assertThat(bonsaiCatalog.count()).isEqualTo(productCount);
	}

	@Test
	void loginPageUsesMasterLayoutOfflineAssetsAndIncludesCsrfField() throws Exception {
		mockMvc.perform(get("/login"))
				.andExpect(status().isOk())
				.andExpect(view().name("auth/login"))
				.andExpect(content().string(allOf(
						containsString("<title>Đăng nhập | BonsaiCare</title>"),
						containsString("/css/bootstrap.min.css"),
						containsString("/css/style.css"),
						containsString("/js/bootstrap.bundle.min.js"),
						containsString("action=\"/login\""),
						containsString("name=\"_csrf\""),
						containsString("name=\"username\""),
						containsString("name=\"password\""),
						not(containsString("/register")),
						not(containsString("Đăng ký")))));
	}

}
