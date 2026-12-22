package com.oosd.bonsaicare.controller;

import java.util.Optional;

import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.web.LoggedIn;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.oosd.bonsaicare.dto.OrderDetailView;
import com.oosd.bonsaicare.exception.OrderNotFoundException;
import com.oosd.bonsaicare.service.OrderQueryService;

/**
 * Controller tra cứu lịch sử và chi tiết đơn hàng chỉ đọc theo phân quyền vai trò (FR-12, UC-ORD-01, A-07).
 */
@Controller
@ConditionalOnWebApplication
@RequestMapping("/orders")
@PreAuthorize("hasAnyRole('MANAGER','STAFF','CUSTOMER')")
public class OrderController {

	private final OrderQueryService orderQueryService;
	private final boolean orderListAvailable;
	private final boolean cartAvailable;

	public OrderController(OrderQueryService orderQueryService,
			@Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping) {
		this.orderQueryService = orderQueryService;
		this.orderListAvailable = hasGetMapping(handlerMapping, "/orders");
		this.cartAvailable = hasGetMapping(handlerMapping, "/cart");
	}

	@GetMapping("/{orderId}")
	public String orderDetail(
			@PathVariable("orderId") String rawOrderId,
			@LoggedIn Optional<UserAccount> currentUser,
			Model model) {
		UserAccount user = currentUser
				.orElseThrow(() -> new AccessDeniedException("Phiên đăng nhập không hợp lệ."));
		OrderDetailView detail = orderQueryService.getOrderDetail(rawOrderId, user);
		model.addAttribute("detail", detail);
		addNavigation(model);
		return "order/detail";
	}

	// Chỉ hiển thị liên kết khi phân hệ tương ứng đã đăng ký route GET.
	private void addNavigation(Model model) {
		model.addAttribute("orderListAvailable", orderListAvailable);
		model.addAttribute("cartAvailable", cartAvailable);
	}

	private static boolean hasGetMapping(RequestMappingHandlerMapping handlerMapping, String path) {
		return handlerMapping.getHandlerMethods().keySet().stream()
				.filter(mapping -> mapping.getPatternValues().contains(path))
				.map(mapping -> mapping.getMethodsCondition().getMethods())
				.anyMatch(methods -> methods.isEmpty() || methods.contains(RequestMethod.GET));
	}

	@ExceptionHandler(AccessDeniedException.class)
	@ResponseStatus(HttpStatus.FORBIDDEN)
	public String forbidden(Model model) {
		addNavigation(model);
		return "error/403";
	}

	@ExceptionHandler(OrderNotFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public String notFound(Model model) {
		addNavigation(model);
		return "error/404";
	}

}
