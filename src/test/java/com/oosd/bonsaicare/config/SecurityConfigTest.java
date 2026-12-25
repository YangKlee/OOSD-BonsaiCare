package com.oosd.bonsaicare.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Kiểm thử cấu hình bảo mật 3 lớp {@link SecurityConfig} (TASK-11, BR-09, D18).
 */
@SpringBootTest
@ActiveProfiles("test")
class SecurityConfigTest {

	@Autowired
	private WebApplicationContext context;

	@Autowired
	private UserAccountManagement userAccountManagement;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
				.apply(springSecurity())
				.build();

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
	void loginSuccess_redirectsByRole_andRotatesSessionId() throws Exception {
		// 1. MANAGER thuần -> /products và kiểm tra changeSessionId() trên đúng session ban đầu
		MockHttpSession initialSession = new MockHttpSession();
		String oldSessionId = initialSession.getId();

		MvcResult managerResult = mockMvc.perform(post("/login")
						.session(initialSession)
						.with(request -> {
							request.setRequestedSessionId(oldSessionId);
							request.setRequestedSessionIdValid(true);
							return request;
						})
						.param("username", "manager")
						.param("password", "manager-dev-only")
						.with(csrf()))
				.andExpect(authenticated().withUsername("manager"))
				.andExpect(redirectedUrl("/products"))
				.andReturn();
		assertThat(managerResult.getRequest().getSession(false)).isNotNull();
		assertThat(managerResult.getRequest().getSession(false).getId()).isNotEqualTo(oldSessionId);

		// 2. STAFF thuần -> /catalog
		mockMvc.perform(formLogin("/login")
						.user("staff1")
						.password("staff1-dev-only"))
				.andExpect(authenticated().withUsername("staff1"))
				.andExpect(redirectedUrl("/catalog"));

		// 3. MANAGER + STAFF (owner) -> /
		mockMvc.perform(formLogin("/login")
						.user("owner")
						.password("owner-dev-only"))
				.andExpect(authenticated().withUsername("owner"))
				.andExpect(redirectedUrl("/"));
	}

	@Test
	void loginSuccess_prefersSavedRequestOverRoleDefaultUrl() throws Exception {
		MvcResult unauthorizedResult = mockMvc.perform(get("/orders"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"))
				.andReturn();

		MockHttpSession sessionWithSavedRequest = (MockHttpSession) unauthorizedResult.getRequest().getSession(false);
		assertThat(sessionWithSavedRequest).isNotNull();

		mockMvc.perform(post("/login")
						.session(sessionWithSavedRequest)
						.param("username", "staff1")
						.param("password", "staff1-dev-only")
						.with(csrf()))
				.andExpect(authenticated().withUsername("staff1"))
				.andExpect(redirectedUrl("http://localhost/orders?continue"));
	}

	@Test
	void loginFailure_separatesDisabledAndBadCredentials() throws Exception {
		// Sai mật khẩu với tài khoản hoạt động -> /login?error
		mockMvc.perform(formLogin("/login")
						.user("staff1")
						.password("wrong-password"))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));

		// Username không tồn tại -> /login?error (không lộ username)
		mockMvc.perform(formLogin("/login")
						.user("nonexistent_user")
						.password("any-password"))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));

		// Tài khoản vô hiệu hóa với mật khẩu sai -> /login?error (không lộ trạng thái disabled)
		mockMvc.perform(formLogin("/login")
						.user("disabled_staff")
						.password("wrong-password"))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));

		// Tài khoản vô hiệu hóa với mật khẩu đúng -> /login?disabled
		mockMvc.perform(formLogin("/login")
						.user("disabled_staff")
						.password("disabled_staff-dev-only"))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?disabled"));
	}

	@Test
	void logout_requiresPostWithCsrf_rejectsGetWith405_andInvalidatesSession() throws Exception {
		// GET /logout (đã đăng nhập và ẩn danh) bị từ chối 405 kèm Allow: POST
		mockMvc.perform(get("/logout").with(user("staff1").roles("STAFF")))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(header().string("Allow", "POST"));

		mockMvc.perform(get("/logout"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(header().string("Allow", "POST"));

		// POST /logout thiếu CSRF bị chặn 403
		mockMvc.perform(post("/logout").with(user("staff1").roles("STAFF")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));

		// POST /logout hợp lệ -> /login?logout, hủy session và xóa cookie JSESSIONID
		MockHttpSession activeSession = new MockHttpSession();
		mockMvc.perform(post("/logout")
						.session(activeSession)
						.with(user("staff1").roles("STAFF"))
						.with(csrf()))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?logout"))
				.andExpect(cookie().maxAge("JSESSIONID", 0));
		assertThat(activeSession.isInvalid()).isTrue();
	}

	@Test
	void invalidSession_redirectsToLoginExpired() throws Exception {
		mockMvc.perform(get("/orders").with(request -> {
					request.setRequestedSessionId("expired-session-id");
					request.setRequestedSessionIdValid(false);
					return request;
				}))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?expired"));
	}

	@Test
	void urlAuthorizationMatrix_enforcesBr09_andBlocksH2ConsoleWhenDisabled() throws Exception {
		// Tài nguyên công khai và X-Frame-Options: DENY khi H2 console tắt
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Frame-Options", "DENY"));
		mockMvc.perform(get("/login")).andExpect(status().isOk());

		// H2 console tắt trong profile test -> rơi xuống .anyRequest().authenticated():
		// ẩn danh -> 302 /login; đã đăng nhập -> 404 Not Found (servlet H2 không đăng ký) theo SDD §5.1 & T03 §4.1
		mockMvc.perform(get("/h2-console"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/h2-console").with(user("manager").roles("MANAGER")))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/h2-console/login.do").with(user("staff1").roles("STAFF")))
				.andExpect(status().isNotFound());

		// Route bảo vệ chưa đăng nhập -> 302 /login (deny-by-default)
		mockMvc.perform(get("/catalog"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/products"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
		mockMvc.perform(get("/unmapped-protected-route"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));

		// MANAGER thuần bị chặn 403 (forward /error) tại /catalog, /cart và /sales/checkout
		mockMvc.perform(get("/catalog").with(user("manager").roles("MANAGER")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(get("/cart").with(user("manager").roles("MANAGER")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(post("/sales/checkout").with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));

		// STAFF thuần bị chặn 403 tại /products, /inventory, /vouchers
		mockMvc.perform(get("/products").with(user("staff1").roles("STAFF")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(get("/inventory").with(user("staff1").roles("STAFF")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mockMvc.perform(get("/vouchers").with(user("staff1").roles("STAFF")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));

		// Quyền hợp lệ theo BR-09 (D18)
		mockMvc.perform(get("/catalog").with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/products").with(user("manager").roles("MANAGER")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/inventory").with(user("manager").roles("MANAGER")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/vouchers").with(user("manager").roles("MANAGER")))
				.andExpect(status().isOk());

		// MANAGER + STAFF (owner) truy cập được cả màn hình bán hàng lẫn quản trị
		mockMvc.perform(get("/catalog").with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/products").with(user("owner").roles("MANAGER", "STAFF")))
				.andExpect(status().isOk());

		// POST thiếu CSRF bị chặn 403 (forward /error)
		mockMvc.perform(post("/products").with(user("manager").roles("MANAGER")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
	}

	@Test
	void ordersRoute_allowsAllInternalRoles_andRedirectsAnonymous() throws Exception {
		// Ẩn danh truy cập /orders -> 302 /login
		mockMvc.perform(get("/orders"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));

		// Cả 3 tài khoản nội bộ (staff1, manager, owner) đều vượt qua URL rule /orders/** (không bị 302/403).
		// Lưu ý: trên nhánh feat/task-11-security-config, OrderController mới đăng ký GET /orders/{orderId}
		// (chưa có handler GET /orders của story danh sách đơn), nên trạng thái thực tế là 404 thay vì 200.
		for (RequestPostProcessor account : new RequestPostProcessor[] {
				user("staff1").roles("STAFF"),
				user("manager").roles("MANAGER"),
				user("owner").roles("MANAGER", "STAFF")
		}) {
			int statusCode = mockMvc.perform(get("/orders").with(account))
					.andReturn().getResponse().getStatus();
			assertThat(statusCode).isNotIn(302, 403);
		}
	}

	@Test
	void csrfAccessDeniedHandler_redirectsToExpiredOnlyWhenSessionInvalid() throws Exception {
		// 1. Session hết hạn + POST /products thiếu CSRF -> 302 /login?expired
		mockMvc.perform(post("/products")
						.with(user("manager").roles("MANAGER"))
						.with(request -> {
							request.setRequestedSessionId("expired-csrf-session");
							request.setRequestedSessionIdValid(false);
							return request;
						}))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?expired"));

		// 2. Session hết hạn + POST /login thiếu CSRF -> 302 /login?expired
		mockMvc.perform(post("/login")
						.param("username", "manager")
						.param("password", "manager-dev-only")
						.with(request -> {
							request.setRequestedSessionId("expired-login-session");
							request.setRequestedSessionIdValid(false);
							return request;
						}))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?expired"));

		// 3. Session còn hợp lệ nhưng thiếu CSRF -> 403 Forbidden (forward /error)
		MockHttpSession validSession = new MockHttpSession();
		mockMvc.perform(post("/products")
						.session(validSession)
						.with(user("manager").roles("MANAGER"))
						.with(request -> {
							request.setRequestedSessionId(validSession.getId());
							request.setRequestedSessionIdValid(true);
							return request;
						}))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
	}

	@Nested
	@SpringBootTest
	@ActiveProfiles("test")
	@TestPropertySource(properties = "spring.h2.console.enabled=true")
	class H2ConsoleEnabledTests {

		@Autowired
		private WebApplicationContext h2Context;

		private MockMvc h2MockMvc;

		@BeforeEach
		void setUpH2() {
			this.h2MockMvc = MockMvcBuilders.webAppContextSetup(h2Context)
					.apply(springSecurity())
					.build();
		}

		@Test
		void whenH2ConsoleEnabled_permitsH2Console_setsSameOrigin_andIgnoresCsrfOnlyForH2() throws Exception {
			// X-Frame-Options chuyển sang SAMEORIGIN khi bật H2 console
			h2MockMvc.perform(get("/"))
					.andExpect(status().isOk())
					.andExpect(header().string("X-Frame-Options", "SAMEORIGIN"));

			// /h2-console/** không bị chặn bởi SecurityFilterChain (403 hoặc 302 /login)
			int getStatus = h2MockMvc.perform(get("/h2-console"))
					.andReturn().getResponse().getStatus();
			assertThat(getStatus).isNotIn(403, 302);

			// CSRF được bỏ qua riêng cho /h2-console/**
			int postH2Status = h2MockMvc.perform(post("/h2-console/test"))
					.andReturn().getResponse().getStatus();
			assertThat(postH2Status).isNotEqualTo(403);

			// Các endpoint khác vẫn bắt buộc CSRF
			h2MockMvc.perform(post("/products").with(user("manager").roles("MANAGER")))
					.andExpect(status().isForbidden())
					.andExpect(forwardedUrl("/error"));
		}
	}
}
