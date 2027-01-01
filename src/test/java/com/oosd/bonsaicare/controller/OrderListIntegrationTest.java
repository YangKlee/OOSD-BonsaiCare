package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.util.HtmlUtils;

import com.oosd.bonsaicare.dto.OrderSummaryView;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.repository.BonsaiCatalog;

/**
 * Kiểm thử tích hợp end-to-end cho danh sách đơn hàng, tìm kiếm, lọc, phân trang và cô lập dữ liệu {@code A-07}
 * ({@code US-13} / {@code TASK-71}: {@code TC-ORD-01}, {@code TC-ORD-02}, {@code TC-ORD-08},
 * {@code FR-12.1}, {@code FR-12.2}, {@code BR-09}, {@code D18}).
 *
 * <p>Cố ý KHÔNG gắn {@code @Transactional} và KHÔNG dùng {@code @MockitoBean} để kiểm chứng toàn bộ luồng thật
 * từ Spring Security → {@code OrderController} → {@code OrderQueryService} → Salespoint {@code OrderManagement}
 * → H2 DB → Thymeleaf {@code order/list.html}, đồng thời xác thực {@code spring.jpa.open-in-view=false}
 * ({@code NFR-04}).
 */
@SpringBootTest
@AutoConfigureMockMvc
class OrderListIntegrationTest {

	private static final LocalDateTime BASE_TIME = LocalDateTime.of(2026, 12, 25, 10, 0, 0);

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private OrderManagement<BonsaiOrder> orderManagement;

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private BonsaiCatalog bonsaiCatalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private final List<BonsaiOrder> createdOrders = new ArrayList<>();
	private final List<UniqueInventoryItem> createdInventoryItems = new ArrayList<>();
	private final List<BonsaiProduct> createdProducts = new ArrayList<>();

	@AfterEach
	void tearDown() {
		try {
			for (BonsaiOrder order : createdOrders) {
				orderManagement.get(order.getId()).ifPresent(orderManagement::delete);
			}
		} finally {
			createdOrders.clear();
		}

		try {
			if (!createdInventoryItems.isEmpty()) {
				inventory.deleteAll(createdInventoryItems);
			}
		} finally {
			createdInventoryItems.clear();
		}

		try {
			if (!createdProducts.isEmpty()) {
				bonsaiCatalog.deleteAll(createdProducts);
			}
		} finally {
			createdProducts.clear();
		}
	}

	/**
	 * AC-4 / TC-AUT-08: Người dùng chưa đăng nhập gọi {@code GET /orders} phải bị chuyển hướng {@code 302 /login}.
	 */
	@Test
	void ac4UnauthenticatedUserRedirectedToLogin() throws Exception {
		BonsaiProduct product = createProductWithStock("Đất Akadama test auth danh sách", 90_000L, 10);
		createCompletedOrder(
				findSeededUser("staff1"),
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=100000;changeAmount=10000",
				null,
				null,
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME);

		mockMvc.perform(get("/orders"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));

		mockMvc.perform(get("/orders")
				.param("status", "COMPLETED")
				.param("keyword", "test"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	/**
	 * BR-09 / D18: Tài khoản không có vai trò nội bộ hoặc mang vai trò {@code CUSTOMER} cũ nhận {@code 403 Forbidden}.
	 */
	@Test
	void authenticatedUserWithoutInternalRoleIsForbidden() throws Exception {
		mockMvc.perform(get("/orders").with(user("staff1").roles()))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/orders").with(user("staff1").roles("CUSTOMER")))
				.andExpect(status().isForbidden());
	}

	/**
	 * TC-ORD-01 / FR-12.1 / BR-09 / D18: {@code MANAGER} thuần và {@code MANAGER + STAFF} đều xem được đầy đủ
	 * đơn hàng do {@code staff1}, {@code staff2} và {@code owner} lập ở chế độ chỉ đọc, có cột {@code Người lập}
	 * và sắp xếp mới nhất trước.
	 */
	@Test
	void tcOrd01ManagerAndDualRoleOwnerViewAllStoreOrdersReadOnlyNewestFirst() throws Exception {
		BonsaiProduct product = createProductWithStock("Đất Akadama TC-ORD-01", 250_000L, 20);
		UserAccount staff1 = findSeededUser("staff1");
		UserAccount staff2 = findSeededUser("staff2");
		UserAccount owner = findSeededUser("owner");

		BonsaiOrder staff1CashOrder = createCompletedOrder(
				staff1,
				product,
				2,
				PaymentMethodType.CASH,
				"cashReceived=500000;changeAmount=50000",
				"Khách vãng lai Ẩn",
				"0901111111",
				null,
				50_000L,
				"BONSAI10",
				"BONSAI10|PERCENTAGE|10|50000|200000",
				"Voucher BONSAI10: -50.000 đ",
				BASE_TIME.minusMinutes(3));
		BonsaiOrder staff2CardOrder = createCompletedOrder(
				staff2,
				product,
				1,
				PaymentMethodType.CREDIT_CARD,
				"method=CREDIT_CARD;card=**** **** **** 4242;holder=NGUYEN AN;exp=08/29",
				null,
				null,
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME.minusMinutes(2));
		BonsaiOrder ownerCanceledQrOrder = createCanceledOrder(
				owner,
				product,
				1,
				PaymentMethodType.BANK_TRANSFER_QR,
				"txCode=TX-T71-QR01;transferContent=BONSAI-TX-T71-QR01",
				null,
				null,
				null,
				"Thanh toán QR mô phỏng thất bại tại quầy",
				BASE_TIME.minusMinutes(1));
		BonsaiOrder ownerCompletedCashOrder = createCompletedOrder(
				owner,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=250000;changeAmount=0",
				null,
				null,
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME);

		List<UserRequestPostProcessor> managerActors = List.of(
				user("manager").roles("MANAGER"),
				user("owner").roles("MANAGER", "STAFF"));

		for (UserRequestPostProcessor actor : managerActors) {
			MvcResult result = mockMvc.perform(get("/orders").with(actor))
					.andExpect(status().isOk())
					.andExpect(view().name("order/list"))
					.andExpect(model().attribute("isManagerView", true))
					.andExpect(model().attribute("status", ""))
					.andExpect(model().attribute("keyword", ""))
					.andExpect(model().attribute("size", 20))
					.andReturn();

			Page<OrderSummaryView> page = extractOrdersPage(result);
			assertThat(page.getTotalElements()).isEqualTo(4L);
			assertThat(page.getContent())
					.extracting(OrderSummaryView::orderId)
					.containsExactly(
							ownerCompletedCashOrder.getId().toString(),
							ownerCanceledQrOrder.getId().toString(),
							staff2CardOrder.getId().toString(),
							staff1CashOrder.getId().toString());
			assertThat(page.getContent())
					.extracting(OrderSummaryView::creatorUsername)
					.containsExactly("owner", "owner", "staff2", "staff1");

			OrderSummaryView discountedSummary = page.getContent().get(3);
			assertThat(discountedSummary.orderStatus()).isEqualTo(OrderStatus.COMPLETED);
			assertThat(discountedSummary.paymentMethodType()).isEqualTo(PaymentMethodType.CASH);
			assertThat(discountedSummary.paymentStatus()).isEqualTo(PaymentStatus.PAID);
			assertThat(discountedSummary.payableTotal()).isEqualTo(450_000L);
			assertThat(discountedSummary.totalDiscount()).isEqualTo(50_000L);

			OrderSummaryView canceledSummary = page.getContent().get(1);
			assertThat(canceledSummary.orderStatus()).isEqualTo(OrderStatus.CANCELED);
			assertThat(canceledSummary.paymentMethodType()).isEqualTo(PaymentMethodType.BANK_TRANSFER_QR);
			assertThat(canceledSummary.paymentStatus()).isEqualTo(PaymentStatus.FAILED);
			assertThat(canceledSummary.cancelReason()).isEqualTo("Thanh toán QR mô phỏng thất bại tại quầy");

			String html = unescapedBody(result);
			assertThat(html).contains(
					"Đơn hàng toàn cửa hàng",
					"Xem toàn bộ giao dịch trong cửa hàng ở chế độ chỉ đọc.",
					"Người lập",
					"Tìm theo mã đơn hoặc tên đăng nhập người lập...",
					staff1CashOrder.getOrderCode(),
					staff2CardOrder.getOrderCode(),
					ownerCanceledQrOrder.getOrderCode(),
					ownerCompletedCashOrder.getOrderCode(),
					"href=\"/orders/" + staff1CashOrder.getId() + "\"",
					"href=\"/orders/" + staff2CardOrder.getId() + "\"",
					"href=\"/orders/" + ownerCanceledQrOrder.getId() + "\"",
					"href=\"/orders/" + ownerCompletedCashOrder.getId() + "\"",
					"staff1",
					"staff2",
					"owner",
					"Tiền mặt tại quầy",
					"Thẻ tín dụng / ghi nợ",
					"Chuyển khoản ngân hàng (QR)",
					"Đã thanh toán",
					"Thanh toán thất bại",
					"Hoàn tất",
					"Đã hủy",
					"Thanh toán QR mô phỏng thất bại tại quầy",
					"450.000 đ",
					"Giảm 50.000 đ",
					"Xem chi tiết");
			// Danh sách chỉ đọc: không lộ PII khách vãng lai và không có form sửa/xóa đơn trong nội dung.
			assertThat(html).doesNotContain(
					"Khách vãng lai Ẩn",
					"0901111111",
					"action=\"/orders/");
		}
	}

	/**
	 * TC-ORD-02 / A-07 / BR-09 / D18: {@code STAFF} thuần chỉ xem được đơn do chính mình lập (theo
	 * {@code userAccountIdentifier}, không theo tên/SĐT khách vãng lai); lọc, tìm kiếm và phân trang không bao giờ
	 * làm rò rỉ bản ghi hay {@code totalElements} của người khác.
	 */
	@Test
	void tcOrd02PureStaffSeesOnlyOwnOrdersAndCannotLeakOthersViaFilterSearchOrPaging() throws Exception {
		BonsaiProduct product = createProductWithStock("Kéo tỉa TC-ORD-02", 180_000L, 20);
		UserAccount staff1 = findSeededUser("staff1");
		UserAccount staff2 = findSeededUser("staff2");
		UserAccount owner = findSeededUser("owner");

		BonsaiOrder staff1CompletedOld = createCompletedOrder(
				staff1,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=200000;changeAmount=20000",
				"Nguyễn Văn Chung",
				"0912345678",
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME.minusMinutes(5));
		BonsaiOrder staff2CompletedSameGuest = createCompletedOrder(
				staff2,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=200000;changeAmount=20000",
				"Nguyễn Văn Chung",
				"0912345678",
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME.minusMinutes(4));
		BonsaiOrder staff1Canceled = createCanceledOrder(
				staff1,
				product,
				1,
				PaymentMethodType.BANK_TRANSFER_QR,
				"txCode=TX-T71-S1C;transferContent=BONSAI-TX-T71-S1C",
				null,
				null,
				null,
				"Hủy đơn staff1",
				BASE_TIME.minusMinutes(3));
		BonsaiOrder staff2Canceled = createCanceledOrder(
				staff2,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=180000;changeAmount=0",
				null,
				null,
				null,
				"Hủy đơn staff2 bí mật",
				BASE_TIME.minusMinutes(2));
		BonsaiOrder staff1CompletedNew = createCompletedOrder(
				staff1,
				product,
				1,
				PaymentMethodType.CREDIT_CARD,
				"method=CREDIT_CARD;card=**** **** **** 1111;holder=STAFF ONE;exp=09/29",
				null,
				null,
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME.minusMinutes(1));
		BonsaiOrder ownerCompleted = createCompletedOrder(
				owner,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=180000;changeAmount=0",
				null,
				null,
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME);

		UserRequestPostProcessor staff1Actor = user("staff1").roles("STAFF");

		// 1. Danh sách mặc định: chỉ chứa 3 đơn của staff1 và ẩn cột Người lập.
		MvcResult defaultResult = mockMvc.perform(get("/orders").with(staff1Actor))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andExpect(model().attribute("isManagerView", false))
				.andReturn();

		Page<OrderSummaryView> defaultPage = extractOrdersPage(defaultResult);
		assertThat(defaultPage.getTotalElements()).isEqualTo(3L);
		assertThat(defaultPage.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly(
						staff1CompletedNew.getOrderCode(),
						staff1Canceled.getOrderCode(),
						staff1CompletedOld.getOrderCode());
		assertThat(defaultPage.getContent())
				.extracting(OrderSummaryView::creatorUsername)
				.containsOnly("staff1");

		String defaultHtml = unescapedBody(defaultResult);
		assertThat(defaultHtml).contains(
				"Đơn hàng của tôi",
				"Chỉ hiển thị các đơn hàng do bạn lập.",
				"Tìm theo mã đơn hàng...",
				staff1CompletedNew.getOrderCode(),
				staff1Canceled.getOrderCode(),
				staff1CompletedOld.getOrderCode());
		assertThat(defaultHtml).doesNotContain(
				"Người lập",
				"tên đăng nhập người lập",
				staff2CompletedSameGuest.getOrderCode(),
				staff2Canceled.getOrderCode(),
				ownerCompleted.getOrderCode(),
				"Hủy đơn staff2 bí mật",
				"Nguyễn Văn Chung",
				"0912345678");

		// 2. Tìm trực tiếp bằng full orderCode hoặc GUID prefix của đơn staff2 -> rỗng, không lộ totalElements.
		String staff2GuidPrefix = staff2CompletedSameGuest.getOrderCode().substring(0, 13);
		for (String targetKeyword : List.of(staff2CompletedSameGuest.getOrderCode(), staff2GuidPrefix)) {
			MvcResult searchResult = mockMvc.perform(get("/orders")
					.with(staff1Actor)
					.param("keyword", targetKeyword))
					.andExpect(status().isOk())
					.andExpect(view().name("order/list"))
					.andReturn();

			Page<OrderSummaryView> searchPage = extractOrdersPage(searchResult);
			assertThat(searchPage.isEmpty()).isTrue();
			assertThat(searchPage.getTotalElements()).isZero();

			String searchHtml = unescapedBody(searchResult);
			assertThat(searchHtml).contains(
					"Không tìm thấy đơn hàng nào phù hợp với bộ lọc hiện tại.",
					"value=\"" + targetKeyword + "\"");
		}

		// 3. Tìm bằng username của người lập khác -> không trả về đơn của staff2.
		MvcResult usernameSearchResult = mockMvc.perform(get("/orders")
				.with(staff1Actor)
				.param("keyword", "staff2"))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andReturn();
		Page<OrderSummaryView> usernameSearchPage = extractOrdersPage(usernameSearchResult);
		assertThat(usernameSearchPage.isEmpty()).isTrue();
		assertThat(usernameSearchPage.getTotalElements()).isZero();

		// 4. Lọc theo status COMPLETED / CANCELED -> totalElements và kết quả cô lập tuyệt đối cho staff1.
		MvcResult completedResult = mockMvc.perform(get("/orders")
				.with(staff1Actor)
				.param("status", "COMPLETED"))
				.andExpect(status().isOk())
				.andReturn();
		Page<OrderSummaryView> completedPage = extractOrdersPage(completedResult);
		assertThat(completedPage.getTotalElements()).isEqualTo(2L);
		assertThat(completedPage.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly(staff1CompletedNew.getOrderCode(), staff1CompletedOld.getOrderCode());

		MvcResult canceledResult = mockMvc.perform(get("/orders")
				.with(staff1Actor)
				.param("status", "CANCELED"))
				.andExpect(status().isOk())
				.andReturn();
		Page<OrderSummaryView> canceledPage = extractOrdersPage(canceledResult);
		assertThat(canceledPage.getTotalElements()).isEqualTo(1L);
		assertThat(canceledPage.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly(staff1Canceled.getOrderCode());

		// 5. Phân trang với size=2 -> chỉ phân trang trong 3 đơn của staff1.
		MvcResult firstPageResult = mockMvc.perform(get("/orders")
				.with(staff1Actor)
				.param("page", "0")
				.param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(model().attribute("displayFrom", 1L))
				.andExpect(model().attribute("displayTo", 2L))
				.andReturn();
		Page<OrderSummaryView> firstPage = extractOrdersPage(firstPageResult);
		assertThat(firstPage.getTotalElements()).isEqualTo(3L);
		assertThat(firstPage.getTotalPages()).isEqualTo(2);
		assertThat(firstPage.getNumber()).isZero();
		assertThat(firstPage.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly(staff1CompletedNew.getOrderCode(), staff1Canceled.getOrderCode());

		MvcResult secondPageResult = mockMvc.perform(get("/orders")
				.with(staff1Actor)
				.param("page", "1")
				.param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(model().attribute("displayFrom", 3L))
				.andExpect(model().attribute("displayTo", 3L))
				.andReturn();
		Page<OrderSummaryView> secondPage = extractOrdersPage(secondPageResult);
		assertThat(secondPage.getTotalElements()).isEqualTo(3L);
		assertThat(secondPage.getTotalPages()).isEqualTo(2);
		assertThat(secondPage.getNumber()).isEqualTo(1);
		assertThat(secondPage.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly(staff1CompletedOld.getOrderCode());

		List<String> combinedIds = new ArrayList<>();
		firstPage.getContent().forEach(order -> combinedIds.add(order.orderId()));
		secondPage.getContent().forEach(order -> combinedIds.add(order.orderId()));
		assertThat(combinedIds).doesNotContain(
				staff2CompletedSameGuest.getId().toString(),
				staff2Canceled.getId().toString(),
				ownerCompleted.getId().toString());
	}

	/**
	 * TC-ORD-08 / FR-12.2 / D9 / D11 / D18: Lọc kết hợp {@code status=CANCELED&keyword=<GUID_prefix>} trả đúng đơn
	 * {@code CANCELED} trong phạm vi vai trò, hiển thị rõ {@code Thanh toán thất bại} và {@code cancelReason},
	 * đồng thời cô lập {@code A-07} khi {@code staff1} tìm GUID prefix đơn hủy của {@code staff2}.
	 */
	@Test
	void tcOrd08CombinedCanceledStatusAndGuidPrefixFilterAcrossRoles() throws Exception {
		BonsaiProduct product = createProductWithStock("Bình tưới đồng TC-ORD-08", 220_000L, 20);
		UserAccount staff1 = findSeededUser("staff1");
		UserAccount staff2 = findSeededUser("staff2");
		UserAccount owner = findSeededUser("owner");

		BonsaiOrder staff1Canceled = createCanceledOrder(
				staff1,
				product,
				1,
				PaymentMethodType.BANK_TRANSFER_QR,
				"txCode=TX-T71-QR81;transferContent=BONSAI-TX-T71-QR81",
				null,
				null,
				null,
				"Hủy mô phỏng QR của staff1",
				BASE_TIME.minusMinutes(3));
		createCompletedOrder(
				staff1,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=220000;changeAmount=0",
				null,
				null,
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME.minusMinutes(2));
		BonsaiOrder staff2Canceled = createCanceledOrder(
				staff2,
				product,
				1,
				PaymentMethodType.CREDIT_CARD,
				"method=CREDIT_CARD;card=**** **** **** 5555;holder=STAFF TWO;exp=10/29",
				null,
				null,
				null,
				"Hủy mô phỏng thẻ của staff2",
				BASE_TIME.minusMinutes(1));
		BonsaiOrder ownerCanceled = createCanceledOrder(
				owner,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=220000;changeAmount=0",
				null,
				null,
				null,
				"Hủy mô phỏng tiền mặt của owner",
				BASE_TIME);

		String staff1CanceledPrefix = staff1Canceled.getOrderCode().substring(0, 13);
		String staff2CanceledPrefix = staff2Canceled.getOrderCode().substring(0, 13);
		String ownerCanceledPrefix = ownerCanceled.getOrderCode().substring(0, 13);
		assertThat(Set.of(staff1CanceledPrefix, staff2CanceledPrefix, ownerCanceledPrefix)).hasSize(3);

		String upperStaff1Prefix = staff1CanceledPrefix.toUpperCase(Locale.ROOT);
		MvcResult staff1OwnResult = mockMvc.perform(get("/orders")
				.with(user("staff1").roles("STAFF"))
				.param("status", "CANCELED")
				.param("keyword", upperStaff1Prefix))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andExpect(model().attribute("status", "CANCELED"))
				.andExpect(model().attribute("keyword", upperStaff1Prefix))
				.andReturn();
		Page<OrderSummaryView> staff1OwnPage = extractOrdersPage(staff1OwnResult);
		assertThat(staff1OwnPage.getTotalElements()).isEqualTo(1L);
		OrderSummaryView staff1Summary = staff1OwnPage.getContent().getFirst();
		assertThat(staff1Summary.orderId()).isEqualTo(staff1Canceled.getId().toString());
		assertThat(staff1Summary.orderStatus()).isEqualTo(OrderStatus.CANCELED);
		assertThat(staff1Summary.paymentStatus()).isEqualTo(PaymentStatus.FAILED);
		assertThat(staff1Summary.cancelReason()).isEqualTo("Hủy mô phỏng QR của staff1");
		String staff1OwnHtml = unescapedBody(staff1OwnResult);
		assertThat(staff1OwnHtml)
				.contains(
						"Đã hủy",
						"Thanh toán thất bại",
						"Hủy mô phỏng QR của staff1",
						"value=\"" + upperStaff1Prefix + "\"")
				.containsPattern("<option[^>]*value=\"CANCELED\"[^>]*selected");

		// A-07: staff1 dùng tiền tố GUID của đơn CANCELED thuộc staff2 phải nhận danh sách rỗng.
		MvcResult staff1LeakAttemptResult = mockMvc.perform(get("/orders")
				.with(user("staff1").roles("STAFF"))
				.param("status", "CANCELED")
				.param("keyword", staff2CanceledPrefix))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andReturn();
		Page<OrderSummaryView> staff1LeakAttemptPage = extractOrdersPage(staff1LeakAttemptResult);
		assertThat(staff1LeakAttemptPage.isEmpty()).isTrue();
		assertThat(staff1LeakAttemptPage.getTotalElements()).isZero();
		assertThat(unescapedBody(staff1LeakAttemptResult)).doesNotContain(
				staff2Canceled.getOrderCode(),
				"Hủy mô phỏng thẻ của staff2");

		// MANAGER tìm đơn hủy của staff2 bằng tiền tố GUID.
		MvcResult managerResult = mockMvc.perform(get("/orders")
				.with(user("manager").roles("MANAGER"))
				.param("status", "CANCELED")
				.param("keyword", staff2CanceledPrefix))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andReturn();
		Page<OrderSummaryView> managerPage = extractOrdersPage(managerResult);
		assertThat(managerPage.getTotalElements()).isEqualTo(1L);
		assertThat(managerPage.getContent().getFirst().orderId()).isEqualTo(staff2Canceled.getId().toString());
		assertThat(unescapedBody(managerResult)).contains(
				"staff2",
				"Đã hủy",
				"Thanh toán thất bại",
				"Hủy mô phỏng thẻ của staff2");

		// owner (MANAGER + STAFF) tìm đơn hủy của staff1 bằng tiền tố GUID.
		MvcResult ownerResult = mockMvc.perform(get("/orders")
				.with(user("owner").roles("MANAGER", "STAFF"))
				.param("status", "CANCELED")
				.param("keyword", staff1CanceledPrefix))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andReturn();
		Page<OrderSummaryView> ownerPage = extractOrdersPage(ownerResult);
		assertThat(ownerPage.getTotalElements()).isEqualTo(1L);
		assertThat(ownerPage.getContent().getFirst().orderId()).isEqualTo(staff1Canceled.getId().toString());
		assertThat(unescapedBody(ownerResult)).contains(
				"staff1",
				"Đã hủy",
				"Thanh toán thất bại",
				"Hủy mô phỏng QR của staff1");
	}

	/**
	 * TC-ORD-08 / FR-12.2 / D18: {@code MANAGER} và {@code MANAGER + STAFF} tìm kiếm theo
	 * {@code creatorUsernameSnapshot} không phân biệt hoa thường và kết hợp lọc trạng thái chính xác.
	 */
	@Test
	void tcOrd08ManagerAndOwnerCanSearchByCreatorUsernameCaseInsensitive() throws Exception {
		BonsaiProduct product = createProductWithStock("Chậu đất nung TC-ORD-08", 150_000L, 20);
		UserAccount staff1 = findSeededUser("staff1");
		UserAccount staff2 = findSeededUser("staff2");
		UserAccount owner = findSeededUser("owner");

		BonsaiOrder staff1Order = createCompletedOrder(
				staff1,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=150000;changeAmount=0",
				null,
				null,
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME.minusMinutes(3));
		BonsaiOrder staff2Completed = createCompletedOrder(
				staff2,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=150000;changeAmount=0",
				null,
				null,
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME.minusMinutes(2));
		BonsaiOrder staff2Canceled = createCanceledOrder(
				staff2,
				product,
				1,
				PaymentMethodType.BANK_TRANSFER_QR,
				"txCode=TX-T71-S2C;transferContent=BONSAI-TX-T71-S2C",
				null,
				null,
				null,
				"Hủy đơn staff2 kiểm thử username",
				BASE_TIME.minusMinutes(1));
		BonsaiOrder ownerOrder = createCompletedOrder(
				owner,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=150000;changeAmount=0",
				null,
				null,
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME);

		for (String keyword : List.of("staff2", "STAFF2")) {
			MvcResult result = mockMvc.perform(get("/orders")
					.with(user("manager").roles("MANAGER"))
					.param("keyword", keyword))
					.andExpect(status().isOk())
					.andExpect(view().name("order/list"))
					.andReturn();
			Page<OrderSummaryView> page = extractOrdersPage(result);
			assertThat(page.getTotalElements()).isEqualTo(2L);
			assertThat(page.getContent())
					.extracting(OrderSummaryView::orderCode)
					.containsExactly(staff2Canceled.getOrderCode(), staff2Completed.getOrderCode());
			assertThat(page.getContent())
					.extracting(OrderSummaryView::orderCode)
					.doesNotContain(staff1Order.getOrderCode(), ownerOrder.getOrderCode());
		}

		MvcResult ownerFilteredResult = mockMvc.perform(get("/orders")
				.with(user("owner").roles("MANAGER", "STAFF"))
				.param("status", "COMPLETED")
				.param("keyword", "StAfF2"))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andReturn();
		Page<OrderSummaryView> ownerFilteredPage = extractOrdersPage(ownerFilteredResult);
		assertThat(ownerFilteredPage.getTotalElements()).isEqualTo(1L);
		assertThat(ownerFilteredPage.getContent().getFirst().orderCode()).isEqualTo(staff2Completed.getOrderCode());
	}

	/**
	 * TC-ORD-08 / NFR-01: Tham số lọc/phân trang không hợp lệ ({@code status=INVALID}, {@code page=-1}, {@code size=0},
	 * {@code page=abc}, {@code size=xyz}) và trạng thái danh sách rỗng trả {@code 200 OK}, không gây {@code 500}
	 * và giữ nguyên tiêu chí lọc trên form.
	 */
	@Test
	void tcOrd08InvalidParamsAndEmptyFilterStatesReturn200Without500() throws Exception {
		BonsaiProduct product = createProductWithStock("Đất nung biên lỗi TC-ORD-08", 120_000L, 10);
		UserAccount staff1 = findSeededUser("staff1");

		BonsaiOrder completed = createCompletedOrder(
				staff1,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=120000;changeAmount=0",
				null,
				null,
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME.minusMinutes(1));
		BonsaiOrder canceled = createCanceledOrder(
				staff1,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=120000;changeAmount=0",
				null,
				null,
				null,
				"Hủy kiểm thử status=INVALID",
				BASE_TIME);
		String canceledPrefix = canceled.getOrderCode().substring(0, 13);

		UserRequestPostProcessor managerActor = user("manager").roles("MANAGER");
		UserRequestPostProcessor staff1Actor = user("staff1").roles("STAFF");

		for (UserRequestPostProcessor actor : List.of(managerActor, staff1Actor)) {
			MvcResult invalidStatusResult = mockMvc.perform(get("/orders")
					.with(actor)
					.param("status", "INVALID"))
					.andExpect(status().isOk())
					.andExpect(view().name("order/list"))
					.andExpect(model().attribute("status", ""))
					.andReturn();
			assertThat(extractOrdersPage(invalidStatusResult).getContent())
					.extracting(OrderSummaryView::orderId)
					.containsExactly(canceled.getId().toString(), completed.getId().toString());
		}

		MvcResult invalidStatusWithKeywordResult = mockMvc.perform(get("/orders")
				.with(staff1Actor)
				.param("status", "INVALID")
				.param("keyword", canceledPrefix))
				.andExpect(status().isOk())
				.andExpect(model().attribute("status", ""))
				.andExpect(model().attribute("keyword", canceledPrefix))
				.andReturn();
		Page<OrderSummaryView> invalidStatusWithKeywordPage = extractOrdersPage(invalidStatusWithKeywordResult);
		assertThat(invalidStatusWithKeywordPage.getTotalElements()).isEqualTo(1L);
		assertThat(invalidStatusWithKeywordPage.getContent().getFirst().orderId())
				.isEqualTo(canceled.getId().toString());

		for (String[] badPaging : List.of(new String[] { "-1", "0" }, new String[] { "abc", "xyz" })) {
			MvcResult badPagingResult = mockMvc.perform(get("/orders")
					.with(managerActor)
					.param("page", badPaging[0])
					.param("size", badPaging[1]))
					.andExpect(status().isOk())
					.andExpect(view().name("order/list"))
					.andExpect(model().attribute("size", 20))
					.andReturn();
			assertThat(extractOrdersPage(badPagingResult).getNumber()).isZero();
		}

		for (UserRequestPostProcessor actor : List.of(staff1Actor, managerActor)) {
			MvcResult emptyFilterResult = mockMvc.perform(get("/orders")
					.with(actor)
					.param("status", "CANCELED")
					.param("keyword", "KHONG-TON-TAI-999"))
					.andExpect(status().isOk())
					.andExpect(view().name("order/list"))
					.andExpect(model().attribute("status", "CANCELED"))
					.andExpect(model().attribute("keyword", "KHONG-TON-TAI-999"))
					.andReturn();
			Page<OrderSummaryView> emptyPage = extractOrdersPage(emptyFilterResult);
			assertThat(emptyPage.isEmpty()).isTrue();
			assertThat(emptyPage.getTotalElements()).isZero();
			assertThat(unescapedBody(emptyFilterResult))
					.contains(
							"Không tìm thấy đơn hàng nào phù hợp với bộ lọc hiện tại.",
							"Xóa bộ lọc",
							"value=\"KHONG-TON-TAI-999\"")
					.containsPattern("<option[^>]*value=\"CANCELED\"[^>]*selected");
		}

		MvcResult outOfRangeResult = mockMvc.perform(get("/orders")
				.with(staff1Actor)
				.param("page", "99")
				.param("size", "20"))
				.andExpect(status().isOk())
				.andExpect(view().name("order/list"))
				.andReturn();
		Page<OrderSummaryView> outOfRangePage = extractOrdersPage(outOfRangeResult);
		assertThat(outOfRangePage.isEmpty()).isTrue();
		assertThat(outOfRangePage.getTotalElements()).isEqualTo(2L);
		assertThat(unescapedBody(outOfRangeResult)).contains(
				"Không có đơn hàng nào trên trang này.",
				"Về trang đầu");
	}

	/**
	 * AC-3 / NFR-01 / NFR-04: Phân trang thực tế trên H2 khi vượt ngưỡng mặc định {@code 20} đơn/trang
	 * ({@code 23} đơn của {@code staff1} + {@code 2} đơn của {@code staff2}) tách trang chính xác, không trùng bản ghi
	 * và bảo toàn tiêu chí lọc trên liên kết phân trang.
	 */
	@Test
	void ac3PaginationOverTwentyOrdersSplitsPagesAndPreservesFilters() throws Exception {
		BonsaiProduct product = createProductWithStock("Phân trang TC-ORD-08", 100_000L, 50);
		UserAccount staff1 = findSeededUser("staff1");
		UserAccount staff2 = findSeededUser("staff2");
		String runPrefix = "71" + UUID.randomUUID().toString().replace("-", "").substring(0, 6);

		List<String> staff1OrderCodes = new ArrayList<>();
		for (int i = 1; i <= 23; i++) {
			String orderCode = String.format("%s-%04d-4000-8000-0000000000%02d", runPrefix, i, i);
			staff1OrderCodes.add(orderCode);
			createCompletedOrder(
					staff1,
					product,
					1,
					PaymentMethodType.CASH,
					"cashReceived=100000;changeAmount=0",
					null,
					null,
					orderCode,
					0L,
					null,
					null,
					null,
					BASE_TIME.plusMinutes(i));
		}

		BonsaiOrder staff2Order24 = createCompletedOrder(
				staff2,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=100000;changeAmount=0",
				null,
				null,
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME.plusMinutes(24));
		BonsaiOrder staff2Order25 = createCompletedOrder(
				staff2,
				product,
				1,
				PaymentMethodType.CASH,
				"cashReceived=100000;changeAmount=0",
				null,
				null,
				null,
				0L,
				null,
				null,
				null,
				BASE_TIME.plusMinutes(25));

		UserRequestPostProcessor staff1Actor = user("staff1").roles("STAFF");
		MvcResult staff1Page0Result = mockMvc.perform(get("/orders")
				.with(staff1Actor)
				.param("page", "0")
				.param("size", "20"))
				.andExpect(status().isOk())
				.andExpect(model().attribute("displayFrom", 1L))
				.andExpect(model().attribute("displayTo", 20L))
				.andReturn();
		Page<OrderSummaryView> staff1Page0 = extractOrdersPage(staff1Page0Result);
		assertThat(staff1Page0.getTotalElements()).isEqualTo(23L);
		assertThat(staff1Page0.getTotalPages()).isEqualTo(2);
		assertThat(staff1Page0.getNumber()).isZero();
		assertThat(staff1Page0.getNumberOfElements()).isEqualTo(20);
		assertThat(staff1Page0.getContent().getFirst().orderCode()).isEqualTo(staff1OrderCodes.get(22));
		assertThat(staff1Page0.getContent().getLast().orderCode()).isEqualTo(staff1OrderCodes.get(3));

		MvcResult staff1Page1Result = mockMvc.perform(get("/orders")
				.with(staff1Actor)
				.param("page", "1")
				.param("size", "20"))
				.andExpect(status().isOk())
				.andExpect(model().attribute("displayFrom", 21L))
				.andExpect(model().attribute("displayTo", 23L))
				.andReturn();
		Page<OrderSummaryView> staff1Page1 = extractOrdersPage(staff1Page1Result);
		assertThat(staff1Page1.getTotalElements()).isEqualTo(23L);
		assertThat(staff1Page1.getTotalPages()).isEqualTo(2);
		assertThat(staff1Page1.getNumber()).isEqualTo(1);
		assertThat(staff1Page1.getNumberOfElements()).isEqualTo(3);
		assertThat(staff1Page1.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly(
						staff1OrderCodes.get(2),
						staff1OrderCodes.get(1),
						staff1OrderCodes.get(0));

		Set<String> uniqueStaff1Ids = new HashSet<>();
		staff1Page0.getContent().forEach(order -> uniqueStaff1Ids.add(order.orderId()));
		staff1Page1.getContent().forEach(order -> uniqueStaff1Ids.add(order.orderId()));
		assertThat(uniqueStaff1Ids).hasSize(23);

		MvcResult filteredPage0Result = mockMvc.perform(get("/orders")
				.with(staff1Actor)
				.param("page", "0")
				.param("size", "20")
				.param("status", "COMPLETED")
				.param("keyword", runPrefix))
				.andExpect(status().isOk())
				.andReturn();
		Page<OrderSummaryView> filteredPage0 = extractOrdersPage(filteredPage0Result);
		assertThat(filteredPage0.getTotalElements()).isEqualTo(23L);
		assertThat(filteredPage0.getTotalPages()).isEqualTo(2);
		assertThat(unescapedBody(filteredPage0Result)).contains(
				"page=1&size=20&status=COMPLETED&keyword=" + runPrefix,
				"20 đơn mỗi trang");

		UserRequestPostProcessor managerActor = user("manager").roles("MANAGER");
		MvcResult managerPage0Result = mockMvc.perform(get("/orders")
				.with(managerActor)
				.param("page", "0")
				.param("size", "20"))
				.andExpect(status().isOk())
				.andReturn();
		Page<OrderSummaryView> managerPage0 = extractOrdersPage(managerPage0Result);
		assertThat(managerPage0.getTotalElements()).isGreaterThanOrEqualTo(25L);
		assertThat(managerPage0.getTotalPages()).isGreaterThanOrEqualTo(2);
		assertThat(managerPage0.getNumberOfElements()).isEqualTo(20);
		assertThat(managerPage0.getContent())
				.extracting(OrderSummaryView::orderId)
				.startsWith(staff2Order25.getId().toString(), staff2Order24.getId().toString());

		MvcResult managerPage1Result = mockMvc.perform(get("/orders")
				.with(managerActor)
				.param("page", "1")
				.param("size", "20"))
				.andExpect(status().isOk())
				.andReturn();
		Page<OrderSummaryView> managerPage1 = extractOrdersPage(managerPage1Result);
		assertThat(managerPage1.getNumberOfElements()).isGreaterThanOrEqualTo(5);
		assertThat(managerPage1.getContent())
				.extracting(OrderSummaryView::orderCode)
				.contains(staff1OrderCodes.get(2), staff1OrderCodes.get(1), staff1OrderCodes.get(0));
	}

	private UserAccount findSeededUser(String username) {
		return userAccountManagement.findByUsername(username)
				.orElseThrow(() -> new IllegalStateException("Không tìm thấy tài khoản mẫu: " + username));
	}

	private BonsaiProduct createProductWithStock(String name, long priceVnd, int initialStock) {
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		BonsaiProduct product = bonsaiCatalog.save(new BonsaiProduct(
				"DT-T71-" + suffix,
				name,
				BonsaiCurrencies.vnd(priceVnd),
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.REPOTTING_SOIL),
				null,
				"Sản phẩm kiểm thử tích hợp US-13 / TASK-71"));
		createdProducts.add(product);

		UniqueInventoryItem item = inventory.save(new UniqueInventoryItem(product, Quantity.of(initialStock)));
		createdInventoryItems.add(item);
		return product;
	}

	private BonsaiOrder createCompletedOrder(
			UserAccount creator,
			BonsaiProduct product,
			int quantity,
			PaymentMethodType methodType,
			String paymentDetailsSnapshot,
			String customerName,
			String customerPhone,
			String customOrderCode,
			long totalDiscountAmount,
			String voucherCode,
			String voucherSnapshot,
			String discountsSummary,
			LocalDateTime createdAt) {
		long subtotal = product.getPriceVnd() * quantity;
		BonsaiOrder order = new BonsaiOrder(
				customOrderCode,
				creator.getId(),
				creator.getUsername(),
				customerName,
				customerPhone,
				new BonsaiPaymentMethod(methodType, methodType.getDisplayName(), "Bản chụp thanh toán"),
				PaymentStatus.PAID,
				UUID.randomUUID().toString(),
				paymentDetailsSnapshot,
				subtotal,
				voucherCode,
				voucherSnapshot,
				totalDiscountAmount,
				discountsSummary);

		Cart cart = new Cart();
		cart.addOrUpdateItem(product, Quantity.of(quantity));
		cart.addItemsTo(order);
		if (totalDiscountAmount > 0L) {
			String chargeLabel = (voucherCode != null && !voucherCode.isBlank())
					? "Voucher " + voucherCode
					: "Giảm giá đơn hàng";
			order.addChargeLine(BonsaiCurrencies.vnd(-totalDiscountAmount), chargeLabel);
		}
		order.addItemSnapshot(OrderItemSnapshot.fromProduct(product, quantity));

		order = orderManagement.save(order);
		createdOrders.add(order);
		orderManagement.payOrder(order);
		orderManagement.completeOrder(order);
		order.markCompletedAt(createdAt);
		order = orderManagement.save(order);
		overrideDateCreated(order, createdAt);
		return order;
	}

	private BonsaiOrder createCanceledOrder(
			UserAccount creator,
			BonsaiProduct product,
			int quantity,
			PaymentMethodType methodType,
			String paymentDetailsSnapshot,
			String customerName,
			String customerPhone,
			String customOrderCode,
			String cancelReason,
			LocalDateTime createdAt) {
		long subtotal = product.getPriceVnd() * quantity;
		BonsaiOrder order = new BonsaiOrder(
				customOrderCode,
				creator.getId(),
				creator.getUsername(),
				customerName,
				customerPhone,
				new BonsaiPaymentMethod(methodType, methodType.getDisplayName(), "Thanh toán thất bại"),
				PaymentStatus.FAILED,
				UUID.randomUUID().toString(),
				paymentDetailsSnapshot,
				subtotal,
				null,
				null,
				0L,
				null);

		Cart cart = new Cart();
		cart.addOrUpdateItem(product, Quantity.of(quantity));
		cart.addItemsTo(order);
		order.addItemSnapshot(OrderItemSnapshot.fromProduct(product, quantity));

		order = orderManagement.save(order);
		createdOrders.add(order);
		orderManagement.cancelOrder(order, cancelReason);
		order.recordCancelReason(cancelReason);
		order = orderManagement.save(order);
		overrideDateCreated(order, createdAt);
		return order;
	}

	private void overrideDateCreated(BonsaiOrder order, LocalDateTime createdAt) {
		// Cập nhật trực tiếp date_created để thứ tự sắp xếp mới nhất trước hoàn toàn xác định giữa các đơn tạo nhanh.
		jdbcTemplate.update(
				"UPDATE orders SET date_created = ? WHERE order_id = ?",
				Timestamp.valueOf(createdAt),
				order.getId().toString());
	}

	@SuppressWarnings("unchecked")
	private static Page<OrderSummaryView> extractOrdersPage(MvcResult result) {
		ModelAndView modelAndView = result.getModelAndView();
		if (modelAndView == null) {
			throw new IllegalStateException("Phản hồi không có ModelAndView.");
		}
		Object value = modelAndView.getModel().get("orders");
		if (!(value instanceof Page<?> page)) {
			throw new IllegalStateException("Model attribute 'orders' không phải Page<OrderSummaryView>.");
		}
		return (Page<OrderSummaryView>) page;
	}

	private static String unescapedBody(MvcResult result) throws Exception {
		return HtmlUtils.htmlUnescape(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
	}

}
