package com.oosd.bonsaicare.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer.FrameOptionsConfig;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Cấu hình Spring Security tích hợp với Salespoint {@code UserAccountManagement}.
 */
@Configuration
@ConditionalOnWebApplication
@EnableMethodSecurity
public class SecurityConfig {

	private static final String LOGIN_ROUTE = "/login";

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, UserDetailsService userDetailsService) {
		return http
				.userDetailsService(userDetailsService)
				.headers(headers -> headers.frameOptions(FrameOptionsConfig::sameOrigin))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/", "/login", "/error", "/css/**", "/js/**", "/images/**", "/h2-console/**").permitAll()
						.requestMatchers("/products/**").hasRole("MANAGER")
						.requestMatchers("/inventory/**").hasRole("MANAGER")
						.requestMatchers("/vouchers/**").hasRole("MANAGER")
						.requestMatchers("/orders/**").hasAnyRole("MANAGER", "STAFF", "CUSTOMER")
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
