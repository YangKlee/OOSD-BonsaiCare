package com.oosd.bonsaicare.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.web.LoggedIn;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.oosd.bonsaicare.dto.OrderDetailView;
import com.oosd.bonsaicare.dto.OrderSummaryView;
import com.oosd.bonsaicare.exception.OrderNotFoundException;
import com.oosd.bonsaicare.service.OrderQueryService;

/**
 * Controller tra cứu lịch sử và chi tiết đơn hàng chỉ đọc theo phân quyền vai trò (FR-12, UC-ORD-01, A-07).
 */
@Controller
@ConditionalOnWebApplication
@RequestMapping("/orders")
@PreAuthorize("hasAnyRole('MANAGER','STAFF')")
public class OrderController {

	private static final Role ROLE_MANAGER = Role.of("MANAGER");
	private static final int DEFAULT_PAGE = 0;
	private static final int DEFAULT_PAGE_SIZE = 20;
	private static final int MAX_PAGE_SIZE = 100;
	private static final int PAGE_WINDOW_SIZE = 5;
	private static final String ORDERS_PATH = "/orders";
	private static final String CART_PATH = "/cart";
	private static final String STATUS_COMPLETED = "COMPLETED";
	private static final String STATUS_CANCELED = "CANCELED";

	private final OrderQueryService orderQueryService;
	private final RequestMappingHandlerMapping handlerMapping;

	public OrderController(
			OrderQueryService orderQueryService,
			@Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping) {
		this.orderQueryService = Objects.requireNonNull(orderQueryService, "OrderQueryService không được để trống.");
		this.handlerMapping = Objects.requireNonNull(handlerMapping, "RequestMappingHandlerMapping không được để trống.");
	}

	/**
	 * Hiển thị danh sách lịch sử đơn hàng phân trang theo phạm vi vai trò
	 * (FR-12.1, FR-12.2, UC-ORD-01, A-07, D11, D18).
	 *
	 * @param status chuỗi trạng thái lọc tùy chọn ({@code COMPLETED} hoặc {@code CANCELED})
	 * @param keyword từ khóa tìm kiếm theo mã đơn (hoặc thêm username người lập với {@code MANAGER})
	 * @param rawPage chỉ số trang 0-based truyền qua query string; giá trị không hợp lệ quy về {@code 0}
	 * @param rawSize kích thước trang truyền qua query string; mặc định {@code 20}, giới hạn {@code 1..100}
	 * @param currentUser tài khoản nội bộ đang đăng nhập
	 * @param model model truyền dữ liệu sang view {@code order/list}
	 * @return tên view {@code order/list}
	 * @throws AccessDeniedException khi phiên đăng nhập không hợp lệ
	 */
	@GetMapping
	public String listOrders(
			@RequestParam(name = "status", required = false) String status,
			@RequestParam(name = "keyword", required = false) String keyword,
			@RequestParam(name = "page", required = false) String rawPage,
			@RequestParam(name = "size", required = false) String rawSize,
			@LoggedIn Optional<UserAccount> currentUser,
			Model model) {
		UserAccount actor = currentUser
				.orElseThrow(() -> new AccessDeniedException("Phiên đăng nhập không hợp lệ."));

		int safePage = parsePage(rawPage);
		int safeSize = parseSize(rawSize);
		String normalizedStatus = normalizeStatusParam(status);
		String trimmedKeyword = keyword != null ? keyword.trim() : "";

		Page<OrderSummaryView> orders = orderQueryService.findOrders(
				actor,
				normalizedStatus,
				trimmedKeyword,
				PageRequest.of(safePage, safeSize));
		boolean isManagerView = actor.hasRole(ROLE_MANAGER);
		int effectiveSize = orders.getSize() > 0 ? orders.getSize() : safeSize;
		long displayFrom = orders.isEmpty() ? 0L : (long) orders.getNumber() * effectiveSize + 1L;
		long displayTo = orders.isEmpty() ? 0L : displayFrom + orders.getNumberOfElements() - 1L;
		List<Integer> pageNumbers = buildPageWindow(orders.getNumber(), orders.getTotalPages());

		model.addAttribute("orders", orders);
		model.addAttribute("isManagerView", isManagerView);
		model.addAttribute("status", normalizedStatus);
		model.addAttribute("keyword", trimmedKeyword);
		model.addAttribute("size", effectiveSize);
		model.addAttribute("currentPath", ORDERS_PATH);
		model.addAttribute("displayFrom", displayFrom);
		model.addAttribute("displayTo", displayTo);
		model.addAttribute("pageNumbers", pageNumbers);
		addNavigation(model);
		return "order/list";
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

	// Route GET /orders được chính controller này phục vụ; kiểm tra /cart theo thời điểm request.
	private void addNavigation(Model model) {
		model.addAttribute("orderListAvailable", true);
		model.addAttribute("cartAvailable", hasGetMapping(handlerMapping, CART_PATH));
	}

	private static int parsePage(String rawPage) {
		if (rawPage == null || rawPage.isBlank()) {
			return DEFAULT_PAGE;
		}
		try {
			int parsed = Integer.parseInt(rawPage.trim());
			return Math.max(parsed, DEFAULT_PAGE);
		} catch (NumberFormatException ex) {
			return DEFAULT_PAGE;
		}
	}

	private static int parseSize(String rawSize) {
		if (rawSize == null || rawSize.isBlank()) {
			return DEFAULT_PAGE_SIZE;
		}
		try {
			int parsed = Integer.parseInt(rawSize.trim());
			if (parsed <= 0) {
				return DEFAULT_PAGE_SIZE;
			}
			return Math.min(parsed, MAX_PAGE_SIZE);
		} catch (NumberFormatException ex) {
			return DEFAULT_PAGE_SIZE;
		}
	}

	private static String normalizeStatusParam(String rawStatus) {
		if (rawStatus == null || rawStatus.isBlank()) {
			return "";
		}
		String normalized = rawStatus.trim().toUpperCase(Locale.ROOT);
		if (STATUS_COMPLETED.equals(normalized) || STATUS_CANCELED.equals(normalized)) {
			return normalized;
		}
		return "";
	}

	private static List<Integer> buildPageWindow(int currentPage, int totalPages) {
		if (totalPages <= 0) {
			return List.of();
		}
		int start = Math.max(0, Math.min(currentPage - PAGE_WINDOW_SIZE / 2, totalPages - PAGE_WINDOW_SIZE));
		int end = Math.min(totalPages - 1, start + PAGE_WINDOW_SIZE - 1);
		List<Integer> pages = new ArrayList<>(end - start + 1);
		for (int i = start; i <= end; i++) {
			pages.add(i);
		}
		return List.copyOf(pages);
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
