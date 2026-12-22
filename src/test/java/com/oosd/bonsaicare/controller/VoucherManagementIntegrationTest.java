package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.VoucherRepository;
import com.oosd.bonsaicare.service.VoucherService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class VoucherManagementIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private VoucherRepository voucherRepository;

	@Autowired
	private VoucherService voucherService;

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcVch09ManagerCompletesAllSevenEndpointsAndChangesTakeEffectImmediately() throws Exception {
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		String rawCode = "xanh_" + suffix.toLowerCase();
		String normalizedCode = "XANH_" + suffix;

		mockMvc.perform(get("/vouchers"))
				.andExpect(status().isOk())
				.andExpect(view().name("voucher/list"));

		mockMvc.perform(get("/vouchers/new"))
				.andExpect(status().isOk())
				.andExpect(view().name("voucher/form"));

		// Tạo mới voucher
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

		Voucher saved = voucherRepository.findByCode(normalizedCode).orElseThrow();
		assertThat(saved.getDiscountValue()).isEqualTo(15L);
		assertThat(saved.isActive()).isTrue();

		// Mở form sửa (code khóa readonly)
		mockMvc.perform(get("/vouchers/{id}/edit", saved.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("voucher/form"))
				.andExpect(content().string(containsString("readonly")));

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

		// Đảo trạng thái active (bật -> tắt) có hiệu lực ngay
		mockMvc.perform(post("/vouchers/{id}/toggle", saved.getId()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/vouchers"));

		assertThat(voucherRepository.findById(saved.getId()).orElseThrow().isActive()).isFalse();

		// Cập nhật chính sách ưu đãi ngưỡng động có hiệu lực ngay
		mockMvc.perform(post("/vouchers/threshold")
				.with(csrf())
				.param("enabled", "true")
				.param("minOrderAmount", "600000")
				.param("discountAmount", "35000")
				.param("label", "Ưu đãi đơn từ 600.000 VND"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/vouchers"));

		OrderThresholdPolicy policy = voucherService.getThresholdPolicy();
		assertThat(policy.isEnabled()).isTrue();
		assertThat(policy.getMinOrderAmount()).isEqualTo(600_000L);
		assertThat(policy.getDiscountAmount()).isEqualTo(35_000L);
		assertThat(policy.getLabel()).isEqualTo("Ưu đãi đơn từ 600.000 VND");

		// 404 khi ID không tồn tại
		mockMvc.perform(get("/vouchers/999999/edit")).andExpect(status().isNotFound());
		mockMvc.perform(post("/vouchers/999999/toggle").with(csrf())).andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void tcVch10BoundaryViolationsDuplicateAndCodeMutationReturn400() throws Exception {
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

		// Trùng mã -> 400
		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", code.toLowerCase())
				.param("description", "Trùng mã")
				.param("discountType", "FIXED_AMOUNT")
				.param("discountValue", "20000")
				.param("minOrderAmount", "100000")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59")
				.param("active", "true"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("voucher/form"));

		// Cố đổi code khi sửa -> 400
		mockMvc.perform(post("/vouchers/{id}", existing.getId())
				.with(csrf())
				.param("code", "MUTATED_" + suffix)
				.param("description", "Đổi mã")
				.param("discountType", "FIXED_AMOUNT")
				.param("discountValue", "30000")
				.param("minOrderAmount", "150000")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59")
				.param("active", "true"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("voucher/form"));

		assertThat(voucherRepository.findById(existing.getId()).orElseThrow().getCode()).isEqualTo(code);

		// PERCENTAGE = 100% -> 400
		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", "P100_" + suffix)
				.param("description", "Sai 100%")
				.param("discountType", "PERCENTAGE")
				.param("discountValue", "100")
				.param("minOrderAmount", "0")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59")
				.param("active", "true"))
				.andExpect(status().isBadRequest());

		// PERCENTAGE = 0% -> 400
		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", "P0_" + suffix)
				.param("description", "Sai 0%")
				.param("discountType", "PERCENTAGE")
				.param("discountValue", "0")
				.param("minOrderAmount", "0")
				.param("validFrom", "2026-12-01T00:00:00")
				.param("validTo", "2026-12-31T23:59:59")
				.param("active", "true"))
				.andExpect(status().isBadRequest());

		// validTo <= validFrom -> 400
		mockMvc.perform(post("/vouchers")
				.with(csrf())
				.param("code", "DATE_" + suffix)
				.param("description", "Sai ngày")
				.param("discountType", "PERCENTAGE")
				.param("discountValue", "10")
				.param("minOrderAmount", "0")
				.param("validFrom", "2026-12-31T00:00:00")
				.param("validTo", "2026-12-01T00:00:00")
				.param("active", "true"))
				.andExpect(status().isBadRequest());

		// Threshold bật với discountAmount <= 0 -> 400
		mockMvc.perform(post("/vouchers/threshold")
				.with(csrf())
				.param("enabled", "true")
				.param("minOrderAmount", "500000")
				.param("discountAmount", "0")
				.param("label", "Ưu đãi sai biên"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("voucher/list"));
	}

	@Test
	@WithMockUser(username = "staff", roles = "STAFF")
	void tcVch10StaffReceivesForbiddenOnVoucherManagement() throws Exception {
		mockMvc.perform(get("/vouchers")).andExpect(status().isForbidden());
		mockMvc.perform(get("/vouchers/new")).andExpect(status().isForbidden());
		mockMvc.perform(post("/vouchers").with(csrf())).andExpect(status().isForbidden());
		mockMvc.perform(post("/vouchers/threshold").with(csrf())).andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "customer", roles = "CUSTOMER")
	void tcVch10CustomerReceivesForbiddenOnVoucherManagement() throws Exception {
		mockMvc.perform(get("/vouchers")).andExpect(status().isForbidden());
		mockMvc.perform(get("/vouchers/new")).andExpect(status().isForbidden());
		mockMvc.perform(post("/vouchers").with(csrf())).andExpect(status().isForbidden());
		mockMvc.perform(post("/vouchers/threshold").with(csrf())).andExpect(status().isForbidden());
	}

}
