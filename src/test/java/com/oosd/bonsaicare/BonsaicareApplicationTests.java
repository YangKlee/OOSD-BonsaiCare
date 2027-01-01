package com.oosd.bonsaicare;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import org.junit.jupiter.api.Test;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class BonsaicareApplicationTests {

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private BusinessTime businessTime;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoadsWithSalespoint() {
		assertThat(userAccountManagement).isNotNull();
		assertThat(businessTime).isNotNull();
	}

	@Test
	void publicViewsRenderSuccessfully() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(view().name("index"));

		mockMvc.perform(get("/login"))
				.andExpect(status().isOk())
				.andExpect(view().name("auth/login"));
	}

	@Test
	void legacyCustomerAccountCannotLogInAfterCustomerRoleWasRemoved() throws Exception {
		String username = "legacy-customer-login-test";
		var account = userAccountManagement.create(
				username,
				UnencryptedPassword.of("LegacyCustomerPass#1"),
				username + "@example.test",
				Role.of("CUSTOMER"));
		userAccountManagement.save(account);

		try {
			mockMvc.perform(post("/login")
					.param("username", username)
					.param("password", "LegacyCustomerPass#1")
					.with(SecurityMockMvcRequestPostProcessors.csrf()))
					.andExpect(redirectedUrl("/login?error"));
		} finally {
			userAccountManagement.delete(account);
		}
	}

}
