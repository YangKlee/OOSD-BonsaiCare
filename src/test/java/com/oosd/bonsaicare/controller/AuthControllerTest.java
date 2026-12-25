package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import com.oosd.bonsaicare.config.SecurityConfig;

/**
 * Kiểm thử đơn vị cho {@link AuthController} và {@link SecurityConfig#resolveDefaultTargetUrl(Authentication)}
 * (TASK-79, FR-01, UC-AUT-01, D18).
 */
class AuthControllerTest {

	private final AuthController controller = new AuthController();

	@Test
	void homeReturnsIndexView() {
		assertThat(controller.home()).isEqualTo("index");
	}

	@Test
	void loginReturnsLoginViewWithAllBannerFlagsFalseWhenAnonymousOrNull() {
		Model nullAuthModel = new ExtendedModelMap();
		String nullAuthView = controller.login(null, null, null, null, null, nullAuthModel);

		assertThat(nullAuthView).isEqualTo("auth/login");
		assertThat(nullAuthModel.getAttribute("loginError")).isEqualTo(false);
		assertThat(nullAuthModel.getAttribute("loginDisabled")).isEqualTo(false);
		assertThat(nullAuthModel.getAttribute("loginLogout")).isEqualTo(false);
		assertThat(nullAuthModel.getAttribute("loginExpired")).isEqualTo(false);

		Authentication anonymous = new AnonymousAuthenticationToken(
				"key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")));
		Model anonModel = new ExtendedModelMap();
		String anonView = controller.login(null, null, null, null, anonymous, anonModel);

		assertThat(anonView).isEqualTo("auth/login");
		assertThat(anonModel.getAttribute("loginError")).isEqualTo(false);
		assertThat(anonModel.getAttribute("loginDisabled")).isEqualTo(false);
		assertThat(anonModel.getAttribute("loginLogout")).isEqualTo(false);
		assertThat(anonModel.getAttribute("loginExpired")).isEqualTo(false);
	}

	@Test
	void loginSetsBannerFlagsForEachQueryParameter() {
		Model errorModel = new ExtendedModelMap();
		assertThat(controller.login("", null, null, null, null, errorModel)).isEqualTo("auth/login");
		assertThat(errorModel.getAttribute("loginError")).isEqualTo(true);
		assertThat(errorModel.getAttribute("loginDisabled")).isEqualTo(false);
		assertThat(errorModel.getAttribute("loginLogout")).isEqualTo(false);
		assertThat(errorModel.getAttribute("loginExpired")).isEqualTo(false);

		Model disabledModel = new ExtendedModelMap();
		assertThat(controller.login(null, "true", null, null, null, disabledModel)).isEqualTo("auth/login");
		assertThat(disabledModel.getAttribute("loginError")).isEqualTo(false);
		assertThat(disabledModel.getAttribute("loginDisabled")).isEqualTo(true);
		assertThat(disabledModel.getAttribute("loginLogout")).isEqualTo(false);
		assertThat(disabledModel.getAttribute("loginExpired")).isEqualTo(false);

		Model logoutModel = new ExtendedModelMap();
		assertThat(controller.login(null, null, "", null, null, logoutModel)).isEqualTo("auth/login");
		assertThat(logoutModel.getAttribute("loginError")).isEqualTo(false);
		assertThat(logoutModel.getAttribute("loginDisabled")).isEqualTo(false);
		assertThat(logoutModel.getAttribute("loginLogout")).isEqualTo(true);
		assertThat(logoutModel.getAttribute("loginExpired")).isEqualTo(false);

		Model expiredModel = new ExtendedModelMap();
		assertThat(controller.login(null, null, null, "1", null, expiredModel)).isEqualTo("auth/login");
		assertThat(expiredModel.getAttribute("loginError")).isEqualTo(false);
		assertThat(expiredModel.getAttribute("loginDisabled")).isEqualTo(false);
		assertThat(expiredModel.getAttribute("loginLogout")).isEqualTo(false);
		assertThat(expiredModel.getAttribute("loginExpired")).isEqualTo(true);
	}

	@Test
	void loginRedirectsAuthenticatedUsersByRole() {
		Authentication manager = authenticated("manager", "ROLE_MANAGER");
		Authentication staff = authenticated("staff1", "ROLE_STAFF");
		Authentication dualRole = authenticated("owner", "ROLE_MANAGER", "ROLE_STAFF");

		assertThat(controller.login(null, null, null, null, manager, new ExtendedModelMap()))
				.isEqualTo("redirect:/products");
		assertThat(controller.login(null, null, null, null, staff, new ExtendedModelMap()))
				.isEqualTo("redirect:/catalog");
		assertThat(controller.login(null, null, null, null, dualRole, new ExtendedModelMap()))
				.isEqualTo("redirect:/");
	}

	@Test
	void resolveDefaultTargetUrlHandlesAllRoleCombinationsAndNull() {
		assertThat(SecurityConfig.resolveDefaultTargetUrl(null)).isEqualTo("/");
		assertThat(SecurityConfig.resolveDefaultTargetUrl(authenticated("manager", "ROLE_MANAGER")))
				.isEqualTo("/products");
		assertThat(SecurityConfig.resolveDefaultTargetUrl(authenticated("staff1", "ROLE_STAFF")))
				.isEqualTo("/catalog");
		assertThat(SecurityConfig.resolveDefaultTargetUrl(authenticated("owner", "ROLE_MANAGER", "ROLE_STAFF")))
				.isEqualTo("/");
		assertThat(SecurityConfig.resolveDefaultTargetUrl(authenticated("other", "ROLE_OTHER")))
				.isEqualTo("/");
	}

	private static Authentication authenticated(String username, String... roles) {
		List<SimpleGrantedAuthority> authorities = java.util.Arrays.stream(roles)
				.map(SimpleGrantedAuthority::new)
				.toList();
		return UsernamePasswordAuthenticationToken.authenticated(username, "N/A", authorities);
	}

}
