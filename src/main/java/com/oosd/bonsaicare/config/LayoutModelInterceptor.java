package com.oosd.bonsaicare.config;

import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.stream.Collectors;

import org.salespointframework.order.Cart;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.Role;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Interceptor cung cấp thuộc tính ngữ cảnh dùng chung cho Master Layout ({@code fragments/layout.html})
 * trên mọi view — bao gồm cả {@code ViewController}, {@code @Controller} và trang lỗi —
 * tận dụng trực tiếp {@link BusinessTime}, {@link Role} và {@link Cart} của Salespoint Framework.
 */
@Component
public class LayoutModelInterceptor implements HandlerInterceptor {

	private static final DateTimeFormatter VIETNAMESE_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final String CART_SESSION_ATTRIBUTE = "cart";

	private static final String AUTHORITY_MANAGER = toSpringAuthority(Role.of("MANAGER"));
	private static final String AUTHORITY_STAFF = toSpringAuthority(Role.of("STAFF"));
	private static final String AUTHORITY_CUSTOMER = toSpringAuthority(Role.of("CUSTOMER"));

	private final BusinessTime businessTime;

	public LayoutModelInterceptor(BusinessTime businessTime) {
		this.businessTime = businessTime;
	}

	@Override
	public void postHandle(
			HttpServletRequest request,
			HttpServletResponse response,
			Object handler,
			ModelAndView modelAndView) {
		if (modelAndView == null) {
			return;
		}
		String viewName = modelAndView.getViewName();
		if (viewName != null && (viewName.startsWith("redirect:") || viewName.startsWith("forward:"))) {
			return;
		}

		var businessDate = businessTime.getTime().toLocalDate();
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

		modelAndView.addObject("businessDate", businessDate);
		modelAndView.addObject("businessYear", businessDate.getYear());
		modelAndView.addObject("businessDateFormatted", businessDate.format(VIETNAMESE_DATE_FORMAT));
		modelAndView.addObject("currentPath", request.getRequestURI());
		modelAndView.addObject("currentRoleLabel", resolveRoleLabel(authentication));
		modelAndView.addObject("cartItemCount", resolveCartItemCount(request, authentication));
	}

	private static String resolveRoleLabel(Authentication authentication) {
		if (!isAuthenticated(authentication)) {
			return "";
		}
		Set<String> authorities = authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.collect(Collectors.toSet());

		boolean isManager = authorities.contains(AUTHORITY_MANAGER);
		boolean isStaff = authorities.contains(AUTHORITY_STAFF);
		boolean isCustomer = authorities.contains(AUTHORITY_CUSTOMER);

		if (isManager && isStaff) {
			return "Quản lý kiêm bán hàng";
		}
		if (isManager) {
			return "Quản lý";
		}
		if (isStaff) {
			return "Nhân viên bán hàng";
		}
		if (isCustomer) {
			return "Khách hàng";
		}
		return "";
	}

	private static int resolveCartItemCount(HttpServletRequest request, Authentication authentication) {
		if (!isAuthenticated(authentication)) {
			return 0;
		}
		HttpSession session = request.getSession(false);
		if (session == null) {
			return 0;
		}
		Object cartAttribute = session.getAttribute(CART_SESSION_ATTRIBUTE);
		if (!(cartAttribute instanceof Cart cart) || cart.isEmpty()) {
			return 0;
		}
		return cart.stream()
				.mapToInt(item -> item.getQuantity().getAmount().intValue())
				.sum();
	}

	private static boolean isAuthenticated(Authentication authentication) {
		return authentication != null
				&& authentication.isAuthenticated()
				&& !(authentication instanceof AnonymousAuthenticationToken);
	}

	private static String toSpringAuthority(Role role) {
		String name = role.getName();
		return name.startsWith("ROLE_") ? name : "ROLE_" + name;
	}

}
