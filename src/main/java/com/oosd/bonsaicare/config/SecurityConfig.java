package com.oosd.bonsaicare.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer.FrameOptionsConfig;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Cấu hình Spring Security tích hợp với Salespoint {@code UserAccountManagement}.
 */
@Configuration
@ConditionalOnWebApplication
@EnableMethodSecurity
public class SecurityConfig {

	private static final String LOGIN_ROUTE = "/login";

	@Bean("internalUserDetailsService")
	@Primary
	UserDetailsService internalUserDetailsService(UserAccountManagement userAccountManagement) {
		return username -> {
			UserAccount account = userAccountManagement.findByUsername(username)
					.filter(SecurityConfig::hasInternalRole)
					.orElseThrow(() -> new UsernameNotFoundException("User account is not an internal user: " + username));

			return org.springframework.security.core.userdetails.User.withUsername(account.getUsername())
					.password(account.getPassword().toString())
					.disabled(!account.isEnabled())
					.authorities(account.getRoles().stream()
							.map(Role::getName)
							.map(role -> new SimpleGrantedAuthority("ROLE_" + role))
							.toList())
					.build();
		};
	}

	private static boolean hasInternalRole(UserAccount account) {
		return account.hasRole(Role.of("MANAGER")) || account.hasRole(Role.of("STAFF"));
	}

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			@Qualifier("internalUserDetailsService") UserDetailsService userDetailsService) {
		return http
				.userDetailsService(userDetailsService)
				.headers(headers -> headers.frameOptions(FrameOptionsConfig::sameOrigin))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/", "/login", "/error", "/css/**", "/js/**", "/images/**", "/h2-console/**").permitAll()
						.requestMatchers("/catalog/**").hasRole("STAFF")
						.requestMatchers("/products/**").hasRole("MANAGER")
						.requestMatchers("/inventory/**").hasRole("MANAGER")
						.requestMatchers("/vouchers/**").hasRole("MANAGER")
						.requestMatchers("/orders/**").hasAnyRole("MANAGER", "STAFF")
						.anyRequest().authenticated())
				.csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
				.formLogin(login -> login
						.loginPage(LOGIN_ROUTE)
						.loginProcessingUrl(LOGIN_ROUTE)
						.defaultSuccessUrl("/", true)
						.permitAll())
				.logout(logout -> logout
						.logoutUrl("/logout")
						.logoutSuccessUrl("/")
						.permitAll())
				.build();
	}

}
