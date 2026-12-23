package com.oosd.bonsaicare.controller;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.VoucherRepository;

/**
 * Kiểm thử tích hợp MockMvc cho US-14 / TASK-72 (TC-ORD-03..07, D18).
 * Cố ý KHÔNG gắn {@code @Transactional} trên lớp test để kiểm chứng thực tế {@code spring.jpa.open-in-view=false}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OrderDetailIntegrationTest {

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
	private VoucherRepository voucherRepository;

	private final List<BonsaiOrder> createdOrders = new ArrayList<>();
	private final List<UniqueInventoryItem> createdInventoryItems = new ArrayList<>();
	private final List<BonsaiProduct> createdProducts = new ArrayList<>();
	private final List<Voucher> createdVouchers = new ArrayList<>();

	@AfterEach
	void tearDown() {
		for (BonsaiOrder order : createdOrders) {
			orderManagement.get(order.getId()).ifPresent(orderManagement::delete);
		}
		createdOrders.clear();

		if (!createdInventoryItems.isEmpty()) {
			inventory.deleteAll(createdInventoryItems);
			createdInventoryItems.clear();
		}
		if (!createdProducts.isEmpty()) {
			bonsaiCatalog.deleteAll(createdProducts);
			createdProducts.clear();
		}
		if (!createdVouchers.isEmpty()) {
			voucherRepository.deleteAll(createdVouchers);
			createdVouchers.clear();
		}
	}

	@Test
	void unauthenticatedUserRedirectedToLogin() throws Exception {
		BonsaiProduct product = createProductWithStock("Đất Akadama test auth", 90_000L, 10);
		BonsaiOrder order = createCompletedOrder(
				findSeededUser("staff1"), product, 1, PaymentMethodType.CASH,
				"cashReceived=100000;changeAmount=10000", null, null);

		mockMvc.perform(get("/orders/{orderId}", order.getId()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	@Test
	@WithMockUser(username = "staff1", roles = {})
	void tcOrd03AuthenticatedUserWithoutInternalRoleCannotAccessOrders() throws Exception {
		mockMvc.perform(get("/orders/{orderId}", UUID.randomUUID()))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "staff1", roles = "STAFF")
	void tcOrd03StaffCannotViewAnotherStaffOrderOrGuestDetails() throws Exception {
		BonsaiProduct product = createProductWithStock("Kéo tỉa bí mật staff2", 160_000L, 10);
		BonsaiOrder staff2Order = createCompletedOrder(
				findSeededUser("staff2"), product, 1, PaymentMethodType.CASH,
				"cashReceived=200000;changeAmount=40000", "Nguyễn Bình", "0912345678");

		mockMvc.perform(get("/orders/{orderId}", staff2Order.getId()))
				.andExpect(status().isForbidden())
				.andExpect(view().name("error/403"))
				.andExpect(content().string(allOf(
						containsString("Bạn không có quyền truy cập"),
						not(containsString(staff2Order.getOrderCode())),
						not(containsString(staff2Order.getPaymentReference())),
						not(containsString("Nguyễn Bình")),
						not(containsString("0912345678")),
						not(containsString("Kéo tỉa bí mật staff2")))));
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcOrd04ManagerViewsStaffCashAndCardOrdersReadOnly() throws Exception {
		BonsaiProduct product = createProductWithStock("Đất Akadama hạt trung", 250_000L, 20);
		BonsaiOrder staff1CashOrder = createCompletedOrder(
				findSeededUser("staff1"), product, 2, PaymentMethodType.CASH,
				"cashReceived=550000;changeAmount=50000", "An <em>Đào</em>", "0901234567");
		BonsaiOrder staff2CardOrder = createCompletedOrder(
				findSeededUser("staff2"), product, 1, PaymentMethodType.CREDIT_CARD,
				"method=CREDIT_CARD;card=**** **** **** 4242;holder=NGUYEN MINH AN;exp=08/29", null, null);

		mockMvc.perform(get("/orders/{orderId}", staff1CashOrder.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("order/detail"))
				.andExpect(content().string(allOf(
						anyOf(containsString("Tất cả đơn hàng"), containsString("Về trang chủ")),
						containsString("Hoàn tất"),
						containsString(staff1CashOrder.getOrderCode()),
						containsString(staff1CashOrder.getId().toString()),
						containsString("staff1 · Nhân viên"),
						containsString("An &lt;em&gt;Đào&lt;/em&gt;"),
						not(containsString("<em>Đào</em>")),
						containsString("0901234567"),
						containsString("Tiền mặt tại quầy"),
						containsString("Tiền khách đưa"),
						containsString(">550.000 đ<"),
						containsString("Tiền thối lại"),
						containsString(">50.000 đ<"),
						not(containsString("Quay lại giỏ hàng")))));

		mockMvc.perform(get("/orders/{orderId}", staff2CardOrder.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("order/detail"))
				.andExpect(content().string(allOf(
						containsString("staff2 · Nhân viên"),
						not(containsString("Người mua")),
						not(containsString("Số điện thoại")),
						containsString("Thẻ tín dụng"),
						containsString("**** **** **** 4242"),
						not(containsString("NGUYEN MINH AN")),
						not(containsString("08/29")),
						not(containsString("CVV")))));
	}

	@Test
	@WithMockUser(username = "owner", roles = { "MANAGER", "STAFF" })
	void tcOrd04ManagerStaffViewsAnotherStaffQrOrderWithOnlyGuestPhone() throws Exception {
		BonsaiProduct product = createProductWithStock("Kéo tỉa dăm cao cấp", 300_000L, 10);
		BonsaiOrder qrOrder = createCompletedOrder(
				findSeededUser("staff2"), product, 1, PaymentMethodType.BANK_TRANSFER_QR,
				"txCode=TX-QR-001;transferContent=BONSAI-TX-QR-001", null, "0901234567");

		mockMvc.perform(get("/orders/{orderId}", qrOrder.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("order/detail"))
				.andExpect(content().string(allOf(
						anyOf(containsString("Tất cả đơn hàng"), containsString("Về trang chủ")),
						containsString("staff2 · Nhân viên"),
						containsString("Chuyển khoản QR"),
						containsString("Đã thanh toán"),
						containsString("Mã giao dịch"),
						containsString("BONSAI-TX-QR-001"),
						not(containsString("Người mua")),
						containsString("0901234567"))));
	}

	@Test
	@WithMockUser(username = "staff1", roles = "STAFF")
	void staffOwnCanceledOrderShowsCancelReasonAndOnlyWorkingReturnLinks() throws Exception {
		BonsaiProduct product = createProductWithStock("Bình tưới đồng mini", 220_000L, 10);
		BonsaiOrder canceledOrder = createCanceledOrder(
				findSeededUser("staff1"),
				product,
				1,
				PaymentMethodType.BANK_TRANSFER_QR,
				"txCode=TX-QR-002;transferContent=BONSAI-TX-QR-002",
				"Đơn đã hủy do thanh toán mô phỏng thất bại. Tồn kho không thay đổi.");

		String html = mockMvc.perform(get("/orders/{orderId}", canceledOrder.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("order/detail"))
				.andExpect(content().string(allOf(
						anyOf(containsString("Đơn hàng của tôi"), containsString("Về trang chủ")),
						containsString("Đã hủy"),
						containsString("Thất bại"),
						containsString("Đơn đã hủy do thanh toán mô phỏng thất bại. Tồn kho không thay đổi."))))
				.andReturn().getResponse().getContentAsString();
		for (String path : List.of("/orders", "/cart")) {
			if (html.contains("href=\"" + path + "\"")) {
				mockMvc.perform(get(path)).andExpect(status().isOk());
			}
		}
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcOrd05NonExistentAndMalformedOrderIdReturn404() throws Exception {
		mockMvc.perform(get("/orders/{orderId}", UUID.randomUUID().toString()))
				.andExpect(status().isNotFound())
				.andExpect(view().name("error/404"));

		mockMvc.perform(get("/orders/abc-invalid-id"))
				.andExpect(status().isNotFound())
				.andExpect(view().name("error/404"))
				.andExpect(content().string(containsString("Không tìm thấy nội dung")));
	}

	@Test
	@WithMockUser(username = "staff1", roles = "STAFF")
	void tcOrd06DiscontinuedAndMutatedProductPreservesOrderItemSnapshot() throws Exception {
		BonsaiProduct product = createProductWithStock("Đất Akadama bản chụp cũ", 90_000L, 10);
		BonsaiOrder order = createCompletedOrder(
				findSeededUser("staff1"), product, 2, PaymentMethodType.CASH,
				"cashReceived=200000;changeAmount=20000", "Nguyễn Minh An", null);

		BonsaiProduct reloaded = bonsaiCatalog.findById(product.getId()).orElseThrow();
		reloaded.setName("Đất Akadama tên mới sau bán");
		reloaded.setPrice(BonsaiCurrencies.vnd(150_000L));
		reloaded.discontinue();
		bonsaiCatalog.save(reloaded);

		mockMvc.perform(get("/orders/{orderId}", order.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("order/detail"))
				.andExpect(content().string(allOf(
						containsString("Nguyễn Minh An"),
						not(containsString("Số điện thoại")),
						containsString("Đất Akadama bản chụp cũ"),
						containsString("90.000 đ"),
						containsString("180.000 đ"),
						containsString("Sản phẩm hiện đã ngừng kinh doanh"),
						not(containsString("Đất Akadama tên mới sau bán")),
						not(containsString("150.000 đ")))));
	}

	@Test
	@WithMockUser(username = "staff1", roles = "STAFF")
	void tcOrd07DeactivatedOrModifiedVoucherPreservesDiscountsAndShowsNotice() throws Exception {
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		String voucherCode = "VCH" + suffix;
		LocalDateTime now = LocalDateTime.now();

		Voucher voucher = voucherRepository.save(new Voucher(
				voucherCode,
				"Giảm 10% tối đa 50.000 đ",
				DiscountType.PERCENTAGE,
				10L,
				50_000L,
				200_000L,
				now.minusDays(5),
				now.plusDays(30),
				true));
		createdVouchers.add(voucher);

		BonsaiProduct product = createProductWithStock("Bộ dụng cụ tạo dáng", 250_000L, 10);
		BonsaiOrder order = createCompletedOrder(
				findSeededUser("staff1"),
				product,
				2,
				PaymentMethodType.CASH,
				"cashReceived=500000;changeAmount=50000",
				null,
				null,
				voucherCode,
				voucherCode + "|PERCENTAGE|10|50000|200000",
				50_000L,
				"Voucher " + voucherCode + ": -50.000 đ");

		Voucher reloadedVoucher = voucherRepository.findByCode(voucherCode).orElseThrow();
		reloadedVoucher.setActive(false);
		reloadedVoucher.updateDetails(
				"Giảm 25% đã chỉnh sửa",
				DiscountType.PERCENTAGE,
				25L,
				100_000L,
				200_000L,
				now.minusDays(5),
				now.plusDays(30));
		voucherRepository.save(reloadedVoucher);

		mockMvc.perform(get("/orders/{orderId}", order.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("order/detail"))
				.andExpect(content().string(allOf(
						containsString("Voucher " + voucherCode),
						containsString("-50.000 đ"),
						containsString("450.000 đ"),
						containsString("Voucher hiện đã thay đổi hoặc ngừng áp dụng. Giá trị đơn hàng cũ vẫn được bảo toàn."))));
	}

	private UserAccount findSeededUser(String username) {
		return userAccountManagement.findByUsername(username)
				.orElseThrow(() -> new IllegalStateException("Không tìm thấy tài khoản mẫu: " + username));
	}

	private BonsaiProduct createProductWithStock(String name, long priceVnd, int initialStock) {
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		BonsaiProduct product = bonsaiCatalog.save(new BonsaiProduct(
				"DT-T72-" + suffix,
				name,
				BonsaiCurrencies.vnd(priceVnd),
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.REPOTTING_SOIL),
				null,
				"Sản phẩm kiểm thử US-14"));
		createdProducts.add(product);

		UniqueInventoryItem item = inventory.save(new UniqueInventoryItem(product, Quantity.of(initialStock)));
		createdInventoryItems.add(item);
		return product;
	}

	private BonsaiOrder createCompletedOrder(
			UserAccount owner,
			BonsaiProduct product,
			int quantity,
			PaymentMethodType methodType,
			String paymentDetailsSnapshot,
			String customerName,
			String customerPhone) {
		return createCompletedOrder(owner, product, quantity, methodType, paymentDetailsSnapshot,
				customerName, customerPhone, null, null, 0L, null);
	}

	private BonsaiOrder createCompletedOrder(
			UserAccount owner,
			BonsaiProduct product,
			int quantity,
			PaymentMethodType methodType,
			String paymentDetailsSnapshot,
			String customerName,
			String customerPhone,
			String voucherCode,
			String voucherSnapshot,
			long totalDiscountAmount,
			String discountsSummary) {
		long subtotal = product.getPriceVnd() * quantity;
		BonsaiOrder order = new BonsaiOrder(
				null,
				owner.getId(),
				owner.getUsername(),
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
		if (totalDiscountAmount > 0 && voucherCode != null) {
			order.addChargeLine(BonsaiCurrencies.vnd(-totalDiscountAmount), "Voucher " + voucherCode);
		}
		order.addItemSnapshot(OrderItemSnapshot.fromProduct(product, quantity));

		order = orderManagement.save(order);
		orderManagement.payOrder(order);
		orderManagement.completeOrder(order);
		order.markCompletedAt(LocalDateTime.now());
		order = orderManagement.save(order);
		createdOrders.add(order);
		return order;
	}

	private BonsaiOrder createCanceledOrder(
			UserAccount owner,
			BonsaiProduct product,
			int quantity,
			PaymentMethodType methodType,
			String paymentDetailsSnapshot,
			String cancelReason) {
		long subtotal = product.getPriceVnd() * quantity;
		BonsaiOrder order = new BonsaiOrder(
				null,
				owner.getId(),
				owner.getUsername(),
				null,
				null,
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
		orderManagement.cancelOrder(order, cancelReason);
		order.recordCancelReason(cancelReason);
		order = orderManagement.save(order);
		createdOrders.add(order);
		return order;
	}

}
