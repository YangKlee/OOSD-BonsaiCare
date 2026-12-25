package com.oosd.bonsaicare.config;

import java.io.IOException;
import java.util.Set;

import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AccountExpiredException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer.FrameOptionsConfig;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutFilter;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.MissingCsrfTokenException;
import org.springframework.security.web.session.InvalidSessionStrategy;
import org.springframework.security.web.session.SimpleRedirectInvalidSessionStrategy;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Cấu hình Spring Security phân quyền 3 lớp tích hợp với Salespoint {@code UserAccountManagement}:
 * <ol>
 *   <li>Tầng URL rules theo ma trận BR-09 (D18: POS tại quầy với MANAGER và STAFF).</li>
 *   <li>Tầng Method Security qua {@code @EnableMethodSecurity} ({@code @PreAuthorize}).</li>
 *   <li>Tầng kiểm tra quyền sở hữu dữ liệu ở Service (A-07).</li>
 * </ol>
 */
@Configuration
@ConditionalOnWebApplication
@EnableMethodSecurity
public class SecurityConfig {

	private static final String LOGIN_ROUTE = "/login";
	private static final String LOGOUT_ROUTE = "/logout";
	private static final String LOGIN_EXPIRED_ROUTE = "/login?expired";
	private static final String ROLE_MANAGER = "ROLE_MANAGER";
	private static final String ROLE_STAFF = "ROLE_STAFF";

	@Value("${spring.h2.console.enabled:false}")
	private boolean h2ConsoleEnabled;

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

	/**
	 * Tạo {@link DaoAuthenticationProvider} cho tài khoản nội bộ với thứ tự kiểm tra an toàn (SDD §6.1):
	 * xác minh mật khẩu trước, chỉ ném {@link DisabledException} (redirect {@code /login?disabled})
	 * sau khi mật khẩu đã khớp để không làm lộ sự tồn tại hay trạng thái vô hiệu hóa của tài khoản.
	 */
	@Bean
	DaoAuthenticationProvider internalAuthenticationProvider(
			@Qualifier("internalUserDetailsService") UserDetailsService userDetailsService,
			PasswordEncoder passwordEncoder) {
		DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
		provider.setPasswordEncoder(passwordEncoder);
		provider.setPreAuthenticationChecks(user -> {
			if (!user.isAccountNonLocked()) {
				throw new LockedException("Tài khoản đã bị khóa.");
			}
			if (!user.isAccountNonExpired()) {
				throw new AccountExpiredException("Tài khoản đã hết hạn.");
			}
		});
		provider.setPostAuthenticationChecks(user -> {
			if (!user.isCredentialsNonExpired()) {
				throw new CredentialsExpiredException("Thông tin đăng nhập đã hết hạn.");
			}
			if (!user.isEnabled()) {
				throw new DisabledException("Tài khoản hiện đang bị vô hiệu hóa.");
			}
		});
		return provider;
	}

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			DaoAuthenticationProvider internalAuthenticationProvider) {
		return http
				.authenticationProvider(internalAuthenticationProvider)
				.headers(headers -> {
					if (h2ConsoleEnabled) {
						headers.frameOptions(FrameOptionsConfig::sameOrigin);
					} else {
						headers.frameOptions(FrameOptionsConfig::deny);
					}
				})
				.authorizeHttpRequests(auth -> {
					// Cho phép dispatch nội bộ ERROR/FORWARD để BasicErrorController render đúng trang lỗi 403/404/500
					auth.dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.FORWARD).permitAll();

					auth.requestMatchers("/", "/login", "/error", "/css/**", "/js/**", "/images/**", "/webjars/**")
							.permitAll();

					// Chỉ mở /h2-console/** khi spring.h2.console.enabled=true (profile h2/dev).
					// Khi tắt, để rơi xuống .anyRequest().authenticated() theo SDD §5.1 và T03 §4.1:
					// chưa đăng nhập -> 302 /login; đã đăng nhập -> 404 (servlet H2 không đăng ký).
					if (h2ConsoleEnabled) {
						auth.requestMatchers("/h2-console/**").permitAll();
					}

					// Ma trận phân quyền BR-09 (D18):
					// - STAFF (gồm cả MANAGER + STAFF) được bán tại quầy; MANAGER thuần nhận 403
					auth.requestMatchers("/catalog/**", "/cart/**", "/sales/checkout").hasRole("STAFF");

					// - Chỉ MANAGER được quản lý sản phẩm, tồn kho và khuyến mãi
					auth.requestMatchers("/products/**", "/inventory/**", "/vouchers/**").hasRole("MANAGER");

					// - Cả MANAGER và STAFF được tra cứu đơn hàng (phạm vi dữ liệu lọc ở Service A-07)
					auth.requestMatchers("/orders/**").hasAnyRole("MANAGER", "STAFF");

					// Chặn mặc định mọi route chưa khai báo
					auth.anyRequest().authenticated();
				})
				.csrf(csrf -> {
					if (h2ConsoleEnabled) {
						csrf.ignoringRequestMatchers("/h2-console/**");
					}
					// Ghi đè handler mặc định do invalidSessionUrl() gắn lên CsrfFilter:
					// chỉ chuyển hướng /login?expired khi session ID thực sự không hợp lệ;
					// các trường hợp thiếu/sai CSRF khi còn phiên hợp lệ luôn trả 403 (/error).
					csrf.addObjectPostProcessor(new ObjectPostProcessor<Filter>() {
						@Override
						public <O extends Filter> O postProcess(O filter) {
							if (filter instanceof CsrfFilter csrfFilter) {
								csrfFilter.setAccessDeniedHandler(csrfAccessDeniedHandler());
							}
							return filter;
						}
					});
				})
				.formLogin(login -> login
						.loginPage(LOGIN_ROUTE)
						.loginProcessingUrl(LOGIN_ROUTE)
						.successHandler(roleBasedAuthenticationSuccessHandler())
						.failureHandler(customAuthenticationFailureHandler())
						.permitAll())
				.logout(logout -> logout
						.logoutUrl(LOGOUT_ROUTE)
						.logoutSuccessUrl("/login?logout")
						.invalidateHttpSession(true)
						.clearAuthentication(true)
						.deleteCookies("JSESSIONID")
						.permitAll())
				// Spring Security chỉ khớp POST /logout khi bật CSRF; filter này trả 405 thay vì rơi xuống 404
				.addFilterBefore(rejectGetLogoutFilter(), LogoutFilter.class)
				.sessionManagement(session -> session
						.sessionFixation(fixation -> fixation.changeSessionId())
						.invalidSessionUrl(LOGIN_EXPIRED_ROUTE))
				.exceptionHandling(ex -> ex
						.accessDeniedHandler(accessDeniedHandler()))
				.build();
	}

	/**
	 * Chặn {@code GET /logout} bằng mã {@code 405 Method Not Allowed} kèm header {@code Allow: POST}
	 * để khớp đặc tả {@code FR-01} / {@code BR-09} thay vì để request rơi xuống {@code DispatcherServlet} trả {@code 404}.
	 */
	private static Filter rejectGetLogoutFilter() {
		return (request, response, chain) -> {
			if (request instanceof HttpServletRequest httpRequest
					&& response instanceof HttpServletResponse httpResponse
					&& HttpMethod.GET.matches(httpRequest.getMethod())
					&& LOGOUT_ROUTE.equals(resolveApplicationPath(httpRequest))) {
				httpResponse.setHeader(HttpHeaders.ALLOW, HttpMethod.POST.name());
				httpResponse.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED,
						"Chỉ hỗ trợ đăng xuất bằng phương thức POST kèm mã CSRF.");
				return;
			}
			chain.doFilter(request, response);
		};
	}

	private static String resolveApplicationPath(HttpServletRequest request) {
		String requestUri = request.getRequestURI();
		String contextPath = request.getContextPath();
		if (contextPath != null && !contextPath.isEmpty() && requestUri.startsWith(contextPath)) {
			return requestUri.substring(contextPath.length());
		}
		return requestUri;
	}

	/**
	 * Điều hướng sau đăng nhập thành công theo vai trò (D18):
	 * <ul>
	 *   <li>{@code MANAGER + STAFF} → {@code /}</li>
	 *   <li>{@code MANAGER} thuần → {@code /products}</li>
	 *   <li>{@code STAFF} thuần → {@code /catalog}</li>
	 * </ul>
	 * Ưu tiên quay lại {@code SavedRequest} hợp lệ nếu người dùng bị chuyển hướng từ một URL bảo vệ.
	 * Ghi đè {@code determineTargetUrl} thay vì {@code setDefaultTargetUrl} để an toàn khi đăng nhập đồng thời.
	 */
	@Bean
	AuthenticationSuccessHandler roleBasedAuthenticationSuccessHandler() {
		return new SavedRequestAwareAuthenticationSuccessHandler() {
			@Override
			protected String determineTargetUrl(HttpServletRequest request, HttpServletResponse response,
					Authentication authentication) {
				return resolveDefaultTargetUrl(authentication);
			}
		};
	}

	/**
	 * Xác định trang đích mặc định dựa trên tập quyền của người dùng.
	 */
	public static String resolveDefaultTargetUrl(Authentication authentication) {
		if (authentication == null) {
			return "/";
		}
		Set<String> authorities = AuthorityUtils.authorityListToSet(authentication.getAuthorities());
		boolean isManager = authorities.contains(ROLE_MANAGER);
		boolean isStaff = authorities.contains(ROLE_STAFF);

		if (isManager && isStaff) {
			return "/";
		}
		if (isManager) {
			return "/products";
		}
		if (isStaff) {
			return "/catalog";
		}
		return "/";
	}

	/**
	 * Phân tách lỗi tài khoản bị vô hiệu hóa ({@code /login?disabled}) với sai thông tin đăng nhập
	 * ({@code /login?error}), tránh lộ sự tồn tại của tài khoản.
	 */
	@Bean
	AuthenticationFailureHandler customAuthenticationFailureHandler() {
		return new AuthenticationFailureHandler() {
			@Override
			public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
					AuthenticationException exception) throws IOException {
				if (exception instanceof DisabledException || exception.getCause() instanceof DisabledException) {
					response.sendRedirect(request.getContextPath() + "/login?disabled");
				} else {
					response.sendRedirect(request.getContextPath() + "/login?error");
				}
			}
		};
	}

	/**
	 * Chuyển tiếp lỗi từ chối truy cập (HTTP 403) về trang {@code /error}.
	 *
	 * <p>Thiết lập tường minh {@link RequestDispatcher#ERROR_STATUS_CODE} = {@code 403} vì
	 * {@link AccessDeniedHandlerImpl} mặc định chỉ gọi {@code response.setStatus(403)} mà không gắn
	 * thuộc tính này, khiến {@code BasicErrorController} trên server thật mặc định hiểu nhầm là HTTP 500
	 * và render {@code error/500.html}.
	 */
	@Bean
	AccessDeniedHandler accessDeniedHandler() {
		AccessDeniedHandlerImpl delegate = new AccessDeniedHandlerImpl();
		delegate.setErrorPage("/error");
		return (request, response, accessDeniedException) -> {
			if (!response.isCommitted()) {
				request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, HttpServletResponse.SC_FORBIDDEN);
				request.setAttribute(RequestDispatcher.ERROR_REQUEST_URI, request.getRequestURI());
			}
			delegate.handle(request, response, accessDeniedException);
		};
	}

	/**
	 * Xử lý lỗi CSRF: chỉ chuyển hướng {@code /login?expired} khi request mang session ID đã hết hạn;
	 * mọi trường hợp thiếu hoặc sai token CSRF khác đều forward về {@code /error} với HTTP 403.
	 */
	private AccessDeniedHandler csrfAccessDeniedHandler() {
		AccessDeniedHandler defaultDenied = accessDeniedHandler();
		InvalidSessionStrategy invalidSessionStrategy = new SimpleRedirectInvalidSessionStrategy(LOGIN_EXPIRED_ROUTE);
		return (request, response, accessDeniedException) -> {
			if (accessDeniedException instanceof MissingCsrfTokenException
					&& request.getRequestedSessionId() != null
					&& !request.isRequestedSessionIdValid()) {
				invalidSessionStrategy.onInvalidSessionDetected(request, response);
				return;
			}
			defaultDenied.handle(request, response, accessDeniedException);
		};
	}
}
