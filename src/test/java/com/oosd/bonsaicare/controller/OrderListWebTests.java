package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.useraccount.UserAccount;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.util.HtmlUtils;

import com.oosd.bonsaicare.dto.OrderSummaryView;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.service.OrderQueryService;

/**
 * Kiểm thử lớp web MockMvc cho route {@code GET /orders} và template {@code order/list.html}
 * (TASK-70, FR-12.1, FR-12.2, UC-ORD-01, A-07, D18).
 * Sử dụng {@link MockitoBean} cho {@link OrderQueryService} để kiểm chứng độc lập tầng Controller + Security
 * + Thymeleaf mà không trùng lặp với kiểm thử tích hợp DB của TASK-71.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OrderListWebTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OrderQueryService orderQueryService;

	@BeforeEach
	void setUp() {
		reset(orderQueryService);
	}

	@Test
	void anonymousUserRedirectedToLogin() throws Exception {
		mockMvc.perform(get("/orders"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));

		verifyNoInteractions(orderQueryService);
	}

	@Test
	@WithMockUser(username = "staff1", roles = {})
	void authenticatedUserWithoutInternalRoleIsForbidden() throws Exception {
		mockMvc.perform(get("/orders"))
				.andExpect(status().isForbidden());

		verifyNoInteractions(orderQueryService);
	}

	@Test
	@WithMockUser(username = "staff1", roles = "CUSTOMER")
	void legacyCustomerRoleIsForbidden() throws Exception {
		mockMvc.perform(get("/orders"))
				.andExpect(status().isForbidden());

		verifyNoInteractions(orderQueryService);
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void managerSeesAllStoreViewWithCreatorColumnStatusesCancelReasonDiscountAndLegacyNullPayment()
			throws Exception {
		String completedId = UUID.randomUUID().toString();
		String canceledId = UUID.randomUUID().toString();
		String legacyId = UUID.randomUUID().toString();

		OrderSummaryView completed = new OrderSummaryView(
				completedId,
				completedId,
				LocalDateTime.of(2026, 12, 20, 16, 34, 18),
				"staff1",
				OrderStatus.COMPLETED,
				PaymentMethodType.CASH,
				PaymentStatus.PAID,
				430_000L,
				50_000L,
				null);
		OrderSummaryView canceled = new OrderSummaryView(
				canceledId,
				canceledId,
				LocalDateTime.of(2026, 12, 19, 16, 32, 10),
				"staff2",
				OrderStatus.CANCELED,
				PaymentMethodType.BANK_TRANSFER_QR,
				PaymentStatus.FAILED,
				220_000L,
				0L,
				"Thanh toán mô phỏng thất bại");
		OrderSummaryView legacy = new OrderSummaryView(
				legacyId,
				legacyId,
				null,
				"legacy_user",
				OrderStatus.COMPLETED,
				null,
				null,
				150_000L,
				0L,
				null);

		Page<OrderSummaryView> page = new PageImpl<>(
				List.of(completed, canceled, legacy),
				PageRequest.of(0, 20),
				3L);
		when(orderQueryService.findOrders(any(UserAccount.class), eq(""), eq(""), any(Pageable.class)))
				.thenReturn(page);

		MvcResult result = mockMvc.perform(get("/orders"))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andExpect(model().attribute("isManagerView", true))
				.andExpect(model().attribute("status", ""))
				.andExpect(model().attribute("keyword", ""))
				.andExpect(model().attribute("size", 20))
				.andExpect(model().attribute("currentPath", "/orders"))
				.andExpect(model().attribute("orderListAvailable", true))
				.andReturn();

		String html = unescapedBody(result);
		assertThat(html).contains(
				"Đơn hàng toàn cửa hàng",
				"Người lập",
				"Tìm theo mã đơn hoặc tên đăng nhập người lập...",
				"href=\"/orders\"",
				"staff1",
				"staff2",
				"legacy_user",
				"20/12/2026 16:34:18",
				"19/12/2026 16:32:10",
				"Tiền mặt tại quầy",
				"Chuyển khoản ngân hàng (QR)",
				"Đã thanh toán",
				"Thanh toán thất bại",
				"Hoàn tất",
				"Đã hủy",
				"Thanh toán mô phỏng thất bại",
				"430.000 đ",
				"Giảm 50.000 đ",
				"Chưa ghi nhận",
				"href=\"/orders/" + completedId + "\"",
				"href=\"/orders/" + canceledId + "\"",
				"href=\"/orders/" + legacyId + "\"");
	}

	@Test
	@WithMockUser(username = "owner", roles = { "MANAGER", "STAFF" })
	void dualRoleOwnerSeesManagerViewWithCreatorColumn() throws Exception {
		when(orderQueryService.findOrders(any(UserAccount.class), eq(""), eq(""), any(Pageable.class)))
				.thenReturn(Page.empty(PageRequest.of(0, 20)));

		mockMvc.perform(get("/orders"))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andExpect(model().attribute("isManagerView", true))
				.andExpect(content().string(allOf(
						containsString("Đơn hàng toàn cửa hàng"),
						containsString("Tìm theo mã đơn hoặc tên đăng nhập người lập..."))));

		String orderId = UUID.randomUUID().toString();
		OrderSummaryView order = new OrderSummaryView(
				orderId,
				orderId,
				LocalDateTime.of(2026, 12, 21, 9, 15, 0),
				"staff1",
				OrderStatus.COMPLETED,
				PaymentMethodType.CREDIT_CARD,
				PaymentStatus.PAID,
				300_000L,
				0L,
				null);
		when(orderQueryService.findOrders(any(UserAccount.class), eq(""), eq(""), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(order), PageRequest.of(0, 20), 1L));

		mockMvc.perform(get("/orders"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("Người lập"),
						containsString("staff1"))));
	}

	@Test
	@WithMockUser(username = "staff1", roles = "STAFF")
	void pureStaffSeesOwnOrdersViewWithoutCreatorColumn() throws Exception {
		String orderId = UUID.randomUUID().toString();
		OrderSummaryView order = new OrderSummaryView(
				orderId,
				orderId,
				LocalDateTime.of(2026, 12, 21, 10, 0, 0),
				"staff1",
				OrderStatus.COMPLETED,
				PaymentMethodType.CASH,
				PaymentStatus.PAID,
				180_000L,
				0L,
				null);
		when(orderQueryService.findOrders(any(UserAccount.class), eq(""), eq(""), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(order), PageRequest.of(0, 20), 1L));

		MvcResult result = mockMvc.perform(get("/orders"))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andExpect(model().attribute("isManagerView", false))
				.andReturn();

		String html = unescapedBody(result);
		assertThat(html).contains("Đơn hàng của tôi", "Tìm theo mã đơn hàng...", "href=\"/orders/" + orderId + "\"")
				.doesNotContain("Người lập", "tên đăng nhập người lập");
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void paginationPreservesStatusKeywordAndSizeAcrossPageLinks() throws Exception {
		List<OrderSummaryView> pageItems = IntStream.range(0, 20)
				.mapToObj(i -> {
					String id = UUID.randomUUID().toString();
					return new OrderSummaryView(
							id,
							"ORD-99-" + i,
							LocalDateTime.of(2026, 12, 20, 10, i, 0),
							"staff1",
							OrderStatus.CANCELED,
							PaymentMethodType.CASH,
							PaymentStatus.FAILED,
							100_000L,
							0L,
							"Hủy thử nghiệm");
				})
				.toList();
		Page<OrderSummaryView> page = new PageImpl<>(pageItems, PageRequest.of(1, 20), 45L);
		when(orderQueryService.findOrders(any(UserAccount.class), eq("CANCELED"), eq("ORD-99"), any(Pageable.class)))
				.thenReturn(page);

		MvcResult result = mockMvc.perform(get("/orders")
				.param("page", "1")
				.param("size", "20")
				.param("status", "canceled")
				.param("keyword", " ORD-99 "))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andExpect(model().attribute("status", "CANCELED"))
				.andExpect(model().attribute("keyword", "ORD-99"))
				.andExpect(model().attribute("size", 20))
				.andExpect(model().attribute("displayFrom", 21L))
				.andExpect(model().attribute("displayTo", 40L))
				.andReturn();

		ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
		verify(orderQueryService).findOrders(any(UserAccount.class), eq("CANCELED"), eq("ORD-99"),
				pageableCaptor.capture());
		assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(1);
		assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(20);

		String html = unescapedBody(result);
		assertThat(html).contains(
				"page=0&size=20&status=CANCELED&keyword=ORD-99",
				"page=2&size=20&status=CANCELED&keyword=ORD-99",
				"aria-current=\"page\"",
				"20 đơn mỗi trang");
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void invalidStatusNegativePageAndInvalidSizeAreSafelyNormalizedWithout500() throws Exception {
		when(orderQueryService.findOrders(any(UserAccount.class), eq(""), eq(""), any(Pageable.class)))
				.thenAnswer(invocation -> {
					Pageable requested = invocation.getArgument(3);
					return Page.empty(requested);
				});

		// status=INVALID, page=-1, size=0 -> status="", page=0, size=20
		mockMvc.perform(get("/orders")
				.param("status", "INVALID")
				.param("page", "-1")
				.param("size", "0"))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andExpect(model().attribute("status", ""))
				.andExpect(model().attribute("size", 20));

		// page=abc, size=xyz -> page=0, size=20
		mockMvc.perform(get("/orders")
				.param("page", "abc")
				.param("size", "xyz"))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andExpect(model().attribute("size", 20));

		// size=999 -> clamped to 100
		mockMvc.perform(get("/orders")
				.param("size", "999"))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andExpect(model().attribute("size", 100));

		ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
		verify(orderQueryService, times(3))
				.findOrders(any(UserAccount.class), eq(""), eq(""), pageableCaptor.capture());

		List<Pageable> captured = pageableCaptor.getAllValues();
		assertThat(captured.get(0)).isEqualTo(PageRequest.of(0, 20));
		assertThat(captured.get(1)).isEqualTo(PageRequest.of(0, 20));
		assertThat(captured.get(2)).isEqualTo(PageRequest.of(0, 100));
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void filteredEmptyStateRetainsFilterValues() throws Exception {
		when(orderQueryService.findOrders(any(UserAccount.class), eq("CANCELED"), eq("KHONGCO"), any(Pageable.class)))
				.thenReturn(Page.empty(PageRequest.of(0, 20)));

		MvcResult result = mockMvc.perform(get("/orders")
				.param("status", "CANCELED")
				.param("keyword", "KHONGCO"))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andReturn();

		String html = unescapedBody(result);
		assertThat(html).contains(
				"Không tìm thấy đơn hàng nào phù hợp với bộ lọc hiện tại.",
				"Xóa bộ lọc",
				"value=\"KHONGCO\"")
				.containsPattern("<option[^>]*value=\"CANCELED\"[^>]*selected");
	}

	@Test
	@WithMockUser(username = "staff1", roles = "STAFF")
	void unfilteredEmptyStateForStaffShowsOwnOrdersMessage() throws Exception {
		when(orderQueryService.findOrders(any(UserAccount.class), eq(""), eq(""), any(Pageable.class)))
				.thenReturn(Page.empty(PageRequest.of(0, 20)));

		mockMvc.perform(get("/orders"))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andExpect(content().string(allOf(
						containsString("Bạn chưa lập đơn hàng nào."),
						not(containsString("Xóa bộ lọc")))));
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void outOfRangePageShowsReturnToFirstPageLink() throws Exception {
		when(orderQueryService.findOrders(any(UserAccount.class), eq(""), eq(""), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(), PageRequest.of(5, 20), 10L));

		mockMvc.perform(get("/orders").param("page", "5"))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andExpect(content().string(allOf(
						containsString("Không có đơn hàng nào trên trang này."),
						containsString("Về trang đầu"),
						containsString("page=0"))));
	}

	@Test
	void styleSheetExposesOrderListAndPaginationStyles() throws Exception {
		mockMvc.perform(get("/css/style.css"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString(".bonsai-orders-table"),
						containsString(".bonsai-pagination"))));
	}

	private static String unescapedBody(MvcResult result) throws Exception {
		return HtmlUtils.htmlUnescape(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
	}

}
