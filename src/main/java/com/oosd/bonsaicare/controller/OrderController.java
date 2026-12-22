package com.oosd.bonsaicare.controller;

import java.util.Optional;

import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.web.LoggedIn;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import com.oosd.bonsaicare.dto.OrderDetailView;
import com.oosd.bonsaicare.exception.OrderNotFoundException;
import com.oosd.bonsaicare.service.OrderQueryService;

/**
 * Controller tra cứu lịch sử và chi tiết đơn hàng chỉ đọc theo phân quyền vai trò (FR-12, UC-ORD-01, A-07).
 */
@Controller
@RequestMapping("/orders")
@PreAuthorize("hasAnyRole('MANAGER','STAFF','CUSTOMER')")
public class OrderController {

	private static final int MAX_ORDER_ID_LENGTH = 64;

	private final OrderQueryService orderQueryService;

	public OrderController(OrderQueryService orderQueryService) {
		this.orderQueryService = orderQueryService;
	}

	@GetMapping("/{orderId}")
	public String orderDetail(
			@PathVariable("orderId") String rawOrderId,
			@LoggedIn Optional<UserAccount> currentUser,
			Model model) {
		UserAccount user = currentUser
				.orElseThrow(() -> new AccessDeniedException("Phiên đăng nhập không hợp lệ."));
		OrderIdentifier orderId = parseOrderIdentifier(rawOrderId);
		OrderDetailView detail = orderQueryService.getOrderDetail(orderId, user);
		model.addAttribute("detail", detail);
		return "order/detail";
	}

	private static OrderIdentifier parseOrderIdentifier(String rawOrderId) {
		if (rawOrderId == null || rawOrderId.isBlank()) {
			throw new OrderNotFoundException("Không tìm thấy đơn hàng yêu cầu.");
		}
		String trimmed = rawOrderId.trim();
		if (trimmed.length() > MAX_ORDER_ID_LENGTH) {
			throw new OrderNotFoundException("Không tìm thấy đơn hàng yêu cầu.");
		}
		try {
			return OrderIdentifier.of(trimmed);
		} catch (IllegalArgumentException ex) {
			throw new OrderNotFoundException("Không tìm thấy đơn hàng yêu cầu.", ex);
		}
	}

}
