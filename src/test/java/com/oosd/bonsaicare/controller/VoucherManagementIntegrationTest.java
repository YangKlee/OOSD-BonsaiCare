package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.exception.InvalidVoucherException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;
import com.oosd.bonsaicare.service.VoucherService;

import jakarta.persistence.EntityManager;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class VoucherManagementIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private VoucherRepository voucherRepository;

	@Autowired
	private OrderThresholdPolicyRepository thresholdPolicyRepository;

	@Autowired
	private VoucherService voucherService;

	@Autowired
	private BonsaiCatalog bonsaiCatalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private OrderManagement<BonsaiOrder> orderManagement;

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private EntityManager entityManager;

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcVch09ManagerCompletesAllEndpointsChangesTakeEffectImmediatelyAndOldOrdersStayImmutable() throws Exception {
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		String rawCode = "xanh_" + suffix.toLowerCase();
		String normalizedCode = "XANH_" + suffix;
		String fixedCode = "FIX_" + suffix;

		mockMvc.perform(get("/vouchers"))
				.andExpect(status().isOk())
				.andExpect(view().name("voucher/list"))
				.andExpect(content().string(not(containsString("step=\"1000\""))));

		mockMvc.perform(get("/vouchers/new"))
				.andExpect(status().isOk())
				.andExpect(view().name("voucher/form"))
				.andExpect(content().string(allOf(
						containsString("step=\"1\""),
						not(containsString("step=\"1000\"")),
						containsString("Giờ Việt Nam (UTC+7)"))));

		// Tạo voucher PERCENTAGE và FIXED_AMOUNT
		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", rawCode)
				.param("description", "Giảm 15% tối đa 75.000 VND")
				.param("discountType", "PERCENTAGE")
				.param("discountValue", "15")
				.param("maxDiscountAmount", "75000")
				.param("minOrderAmount", "300000")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59")
				.param("active", "true"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/vouchers"));

		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", fixedCode)
				.param("description", "Giảm cố định 30.000 VND")
				.param("discountType", "FIXED_AMOUNT")
				.param("discountValue", "30000")
				.param("minOrderAmount", "150500")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59")
				.param("active", "true"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/vouchers"));

		// Kiểm tra BUG-49-04: FIXED_AMOUNT hiển thị dấu gạch dài — thay vì Không giới hạn
		mockMvc.perform(get("/vouchers"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString(normalizedCode),
						containsString(fixedCode),
						containsString("&mdash;"))));

		Voucher saved = voucherRepository.findByCode(normalizedCode).orElseThrow();
		assertThat(saved.getDiscountValue()).isEqualTo(15L);
		assertThat(saved.isActive()).isTrue();

		// Tạo một đơn hàng cũ đã chốt có snapshot voucher XANH_... (EX05-BR07 / TC-VCH-09)
		BonsaiOrder completedOrder = persistCompletedOrderWithVoucherSnapshot(suffix, normalizedCode);

		// Mở form sửa (code khóa readonly + nền xám)
		mockMvc.perform(get("/vouchers/{id}/edit", saved.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("voucher/form"))
				.andExpect(content().string(allOf(
						containsString("readonly"),
						containsString("bg-light"))));

		// Sửa tỷ lệ giảm từ 15% -> 20%
		mockMvc.perform(post("/vouchers/{id}", saved.getId())
				.with(csrf())
				.param("code", normalizedCode)
				.param("description", "Giảm 20% tối đa 80.000 VND")
				.param("discountType", "PERCENTAGE")
				.param("discountValue", "20")
				.param("maxDiscountAmount", "80000")
				.param("minOrderAmount", "250000")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59")
				.param("active", "true"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/vouchers"));

		Voucher updated = voucherRepository.findById(saved.getId()).orElseThrow();
		assertThat(updated.getDiscountValue()).isEqualTo(20L);
		assertThat(updated.getMaxDiscountAmount()).isEqualTo(80_000L);

		// Đảo trạng thái active (bật -> tắt) và xác minh validateAndGet từ chối ngay lập tức
		mockMvc.perform(post("/vouchers/{id}/toggle", saved.getId()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/vouchers"));

		assertThat(voucherRepository.findById(saved.getId()).orElseThrow().isActive()).isFalse();
		assertThatThrownBy(() -> voucherService.validateAndGet(
				normalizedCode, 500_000L, LocalDateTime.of(2026, 12, 22, 12, 0, 0)))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("tạm ngừng");

		// Cập nhật chính sách ưu đãi ngưỡng động và xác minh singleton count == 1
		mockMvc.perform(post("/vouchers/threshold")
				.with(csrf())
				.param("enabled", "true")
				.param("minOrderAmount", "600000")
				.param("discountAmount", "35500")
				.param("label", "Ưu đãi đơn từ 600.000 VND"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/vouchers"));

		OrderThresholdPolicy policy = voucherService.getThresholdPolicy();
		assertThat(thresholdPolicyRepository.count()).isEqualTo(1L);
		assertThat(policy.isEnabled()).isTrue();
		assertThat(policy.getMinOrderAmount()).isEqualTo(600_000L);
		assertThat(policy.getDiscountAmount()).isEqualTo(35_500L);
		assertThat(policy.getLabel()).isEqualTo("Ưu đãi đơn từ 600.000 VND");

		// Tắt ưu đãi ngưỡng với discountAmount = 0 hợp lệ -> 302
		mockMvc.perform(post("/vouchers/threshold")
				.with(csrf())
				.param("enabled", "false")
				.param("minOrderAmount", "600000")
				.param("discountAmount", "0")
				.param("label", "Tạm tắt ưu đãi ngưỡng"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/vouchers"));

		assertThat(thresholdPolicyRepository.count()).isEqualTo(1L);
		assertThat(voucherService.getThresholdPolicy().isEnabled()).isFalse();

		// Kiểm chứng EX05-BR07: đơn hàng cũ giữ nguyên bản chụp voucher và số tiền sau khi sửa/tắt voucher & đổi ngưỡng
		entityManager.flush();
		entityManager.clear();
		BonsaiOrder reloadedOrder = orderManagement.get(completedOrder.getId()).orElseThrow();
		assertThat(reloadedOrder.getAppliedVoucherCode()).isEqualTo(normalizedCode);
		assertThat(reloadedOrder.getAppliedVoucherSnapshot()).isEqualTo(normalizedCode + "|PERCENTAGE|15|75000");
		assertThat(reloadedOrder.getTotalDiscountAmount()).isEqualTo(80_000L);
		assertThat(reloadedOrder.getPayableTotal()).isEqualTo(420_000L);

		// 404 khi ID không tồn tại (cả GET edit, POST update, POST toggle)
		mockMvc.perform(get("/vouchers/999999/edit")).andExpect(status().isNotFound());
		mockMvc.perform(post("/vouchers/999999")
				.with(csrf())
				.param("code", "NOPE99")
				.param("description", "Không tồn tại")
				.param("discountType", "FIXED_AMOUNT")
				.param("discountValue", "10000")
				.param("minOrderAmount", "0")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59"))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/vouchers/999999/toggle").with(csrf())).andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcVch10BoundaryViolationsCodeResetFieldErrorsAndVietnameseTypeMismatch() throws Exception {
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		String code = "VCH_" + suffix;

		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", code)
				.param("description", "Voucher gốc")
				.param("discountType", DiscountType.FIXED_AMOUNT.name())
				.param("discountValue", "30000")
				.param("minOrderAmount", "150000")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59")
				.param("active", "true"))
				.andExpect(status().is3xxRedirection());

		Voucher existing = voucherRepository.findByCode(code).orElseThrow();

		// Trùng mã -> 400 + giữ lại dữ liệu hợp lệ + is-invalid trên trường code
		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", code.toLowerCase())
				.param("description", "KeepDescValid")
				.param("discountType", "FIXED_AMOUNT")
				.param("discountValue", "20000")
				.param("minOrderAmount", "100000")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59")
				.param("active", "true"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("voucher/form"))
				.andExpect(content().string(allOf(
						containsString("value=\"KeepDescValid\""),
						containsString("value=\"20000\""),
						containsString("is-invalid"),
						containsString("đã tồn tại"))));

		// BUG-49-02: Cố đổi code khi sửa -> 400 nhưng ô #voucherCode PHẢI khôi phục về mã gốc bất biến
		mockMvc.perform(post("/vouchers/{id}", existing.getId())
				.with(csrf())
				.param("code", "MUTATED_" + suffix)
				.param("description", "UpdatedDescValid")
				.param("discountType", "FIXED_AMOUNT")
				.param("discountValue", "30000")
				.param("minOrderAmount", "150000")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59")
				.param("active", "true"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("voucher/form"))
				.andExpect(content().string(allOf(
						containsString("value=\"" + code + "\""),
						not(containsString("value=\"MUTATED_" + suffix + "\"")),
						containsString("value=\"UpdatedDescValid\""),
						containsString("bất biến"))));

		assertThat(voucherRepository.findById(existing.getId()).orElseThrow().getCode()).isEqualTo(code);

		// PERCENTAGE = 100%, 0%, maxDiscountAmount = 0 -> 400
		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", "P100_" + suffix)
				.param("description", "Sai 100%")
				.param("discountType", "PERCENTAGE")
				.param("discountValue", "100")
				.param("minOrderAmount", "0")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59"))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", "P0_" + suffix)
				.param("description", "Sai 0%")
				.param("discountType", "PERCENTAGE")
				.param("discountValue", "0")
				.param("minOrderAmount", "0")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59"))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", "CAP0_" + suffix)
				.param("description", "Trần bằng 0")
				.param("discountType", "PERCENTAGE")
				.param("discountValue", "10")
				.param("maxDiscountAmount", "0")
				.param("minOrderAmount", "0")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59"))
				.andExpect(status().isBadRequest());

		// FIXED_AMOUNT kèm maxDiscountAmount -> 400
		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", "FIXCAP_" + suffix)
				.param("description", "Cố định có trần")
				.param("discountType", "FIXED_AMOUNT")
				.param("discountValue", "20000")
				.param("maxDiscountAmount", "50000")
				.param("minOrderAmount", "0")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59"))
				.andExpect(status().isBadRequest());

		// validTo < validFrom và validTo == validFrom -> 400 + is-invalid trên validTo
		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", "DATE_" + suffix)
				.param("description", "Sai ngày")
				.param("discountType", "PERCENTAGE")
				.param("discountValue", "10")
				.param("minOrderAmount", "0")
				.param("validFrom", "2026-12-31T00:00:00")
				.param("validTo", "2026-12-01T00:00:00"))
				.andExpect(status().isBadRequest())
				.andExpect(content().string(containsString("is-invalid")));

		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", "EQDATE_" + suffix)
				.param("description", "Ngày trùng nhau")
				.param("discountType", "PERCENTAGE")
				.param("discountValue", "10")
				.param("minOrderAmount", "0")
				.param("validFrom", "2026-12-15T00:00:00")
				.param("validTo", "2026-12-15T00:00:00"))
				.andExpect(status().isBadRequest());

		// BUG-49-05: typeMismatch phải trả tiếng Việt, không lộ java.lang.Long / java.time.LocalDateTime
		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", "TYPE_" + suffix)
				.param("description", "Kiểm tra kiểu dữ liệu")
				.param("discountType", "PERCENTAGE")
				.param("discountValue", "abc")
				.param("minOrderAmount", "0")
				.param("validFrom", "bad-date")
				.param("validTo", "2026-12-31T23:59:59"))
				.andExpect(status().isBadRequest())
				.andExpect(content().string(allOf(
						containsString("số nguyên hợp lệ"),
						containsString("định dạng ngày giờ"),
						not(containsString("java.lang.Long")),
						not(containsString("java.time.LocalDateTime")))));

		// Threshold bật với discountAmount <= 0 -> 400 + is-invalid
		mockMvc.perform(post("/vouchers/threshold")
				.with(csrf())
				.param("enabled", "true")
				.param("minOrderAmount", "500000")
				.param("discountAmount", "0")
				.param("label", "Ưu đãi sai biên"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("voucher/list"))
				.andExpect(content().string(containsString("is-invalid")));

		// Thiếu CSRF token -> 403
		mockMvc.perform(post("/vouchers")).andExpect(status().isForbidden());
		mockMvc.perform(post("/vouchers/{id}", existing.getId())).andExpect(status().isForbidden());
		mockMvc.perform(post("/vouchers/{id}/toggle", existing.getId())).andExpect(status().isForbidden());
		mockMvc.perform(post("/vouchers/threshold")).andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "dual_manager", roles = { "MANAGER", "STAFF" })
	void dualRoleManagerAndStaffCanAccessVoucherManagement() throws Exception {
		mockMvc.perform(get("/vouchers")).andExpect(status().isOk());
		mockMvc.perform(get("/vouchers/new")).andExpect(status().isOk());
	}

	@Test
	void anonymousUserIsRedirectedToLoginOnVoucherRoutes() throws Exception {
		mockMvc.perform(get("/vouchers"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

	@Test
	@WithMockUser(username = "staff", roles = "STAFF")
	void tcVch10StaffReceives403OnAllSevenVoucherEndpointsAndInvalidSubroutes() throws Exception {
		assertForbiddenForAllVoucherRoutes();
	}

	@Test
	@WithMockUser(username = "customer", roles = "CUSTOMER")
	void tcVch10CustomerReceives403OnAllSevenVoucherEndpointsAndInvalidSubroutes() throws Exception {
		assertForbiddenForAllVoucherRoutes();
	}

	private void assertForbiddenForAllVoucherRoutes() throws Exception {
		mockMvc.perform(get("/vouchers")).andExpect(status().isForbidden());
		mockMvc.perform(get("/vouchers/new")).andExpect(status().isForbidden());
		mockMvc.perform(post("/vouchers").with(csrf())).andExpect(status().isForbidden());
		mockMvc.perform(get("/vouchers/1/edit")).andExpect(status().isForbidden());
		mockMvc.perform(post("/vouchers/1").with(csrf())).andExpect(status().isForbidden());
		mockMvc.perform(post("/vouchers/1/toggle").with(csrf())).andExpect(status().isForbidden());
		mockMvc.perform(post("/vouchers/threshold").with(csrf())).andExpect(status().isForbidden());

		// Kiểm chứng BUG-49-03: Lớp 1 SecurityConfig chặn ngay cả URL sai kiểu/sai method/không tồn tại
		mockMvc.perform(get("/vouchers/abc/edit")).andExpect(status().isForbidden());
		mockMvc.perform(get("/vouchers/1/toggle")).andExpect(status().isForbidden());
		mockMvc.perform(get("/vouchers/unknown")).andExpect(status().isForbidden());
	}

	private BonsaiOrder persistCompletedOrderWithVoucherSnapshot(String suffix, String voucherCode) {
		UserAccount customer = userAccountManagement.create(
				"vch_cust_" + suffix.toLowerCase(),
				UnencryptedPassword.of("Secret@12345"),
				"vch_cust_" + suffix.toLowerCase() + "@bonsaicare.local",
				Role.of("CUSTOMER"));

		BonsaiProduct product = bonsaiCatalog.save(new BonsaiProduct(
				"PB-VCH-" + suffix,
				"Phân bón kiểm thử đơn cũ",
				BonsaiCurrencies.vnd(250_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				LocalDate.now().plusMonths(6),
				"Kiểm chứng EX05-BR07"));
		inventory.save(new UniqueInventoryItem(product, Quantity.of(10)));

		Cart cart = new Cart();
		cart.addOrUpdateItem(product, Quantity.of(2));

		BonsaiPaymentMethod paymentMethod = new BonsaiPaymentMethod(
				PaymentMethodType.CASH,
				"Tiền mặt tại quầy",
				"Tiền mặt | Nhận: 420.000 VND");

		BonsaiOrder order = new BonsaiOrder(
				null,
				customer.getId(),
				customer.getUsername(),
				paymentMethod,
				PaymentStatus.PAID,
				UUID.randomUUID().toString(),
				"method=CASH;received=420000",
				null,
				500_000L,
				voucherCode,
				voucherCode + "|PERCENTAGE|15|75000",
				80_000L,
				"Voucher " + voucherCode + ": -60.000 VND; Ngưỡng: -20.000 VND");

		cart.addItemsTo(order);
		order.addChargeLine(BonsaiCurrencies.vnd(-60_000L), "Voucher " + voucherCode);
		order.addChargeLine(BonsaiCurrencies.vnd(-20_000L), "Ưu đãi ngưỡng");
		order.addItemSnapshot(OrderItemSnapshot.fromProduct(product, 2));

		order = orderManagement.save(order);
		orderManagement.payOrder(order);
		orderManagement.completeOrder(order);
		order.markCompletedAt(LocalDateTime.now());
		return orderManagement.save(order);
	}

}
