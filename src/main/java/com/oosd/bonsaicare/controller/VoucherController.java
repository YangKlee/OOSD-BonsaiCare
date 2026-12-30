package com.oosd.bonsaicare.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.oosd.bonsaicare.dto.ThresholdPolicyRequest;
import com.oosd.bonsaicare.dto.VoucherRequest;
import com.oosd.bonsaicare.exception.InvalidVoucherException;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.service.VoucherService;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/vouchers")
@PreAuthorize("hasRole('MANAGER')")
public class VoucherController {

	private static final String REDIRECT_VOUCHERS = "redirect:/vouchers";

	private final VoucherService voucherService;

	public VoucherController(VoucherService voucherService) {
		this.voucherService = voucherService;
	}

	@GetMapping
	public String listVouchers(Model model) {
		OrderThresholdPolicy policy = voucherService.getThresholdPolicy();
		populateListModel(model, policy, ThresholdPolicyRequest.fromEntity(policy));
		return "voucher/list";
	}

	@GetMapping("/new")
	public String showCreateForm(Model model) {
		model.addAttribute("form", new VoucherRequest());
		populateFormModel(model, false, null);
		return "voucher/form";
	}

	@PostMapping
	public String createVoucher(
			@Valid @ModelAttribute("form") VoucherRequest form,
			BindingResult bindingResult,
			Model model,
			HttpServletResponse response,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			populateFormModel(model, false, null);
			return "voucher/form";
		}

		try {
			Voucher created = voucherService.createVoucher(form);
			redirectAttributes.addFlashAttribute(
					"flashSuccess",
					"Đã tạo mã voucher " + created.getCode() + " thành công.");
			return REDIRECT_VOUCHERS;
		} catch (InvalidVoucherException ex) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			bindBusinessError(bindingResult, model, "errorMessage", ex);
			populateFormModel(model, false, null);
			return "voucher/form";
		}
	}

	@GetMapping("/{id}/edit")
	public String showEditForm(@PathVariable("id") Long id, Model model) {
		Voucher voucher = voucherService.getVoucher(id);
		model.addAttribute("form", VoucherRequest.fromEntity(voucher));
		populateFormModel(model, true, id);
		return "voucher/form";
	}

	@PostMapping("/{id}")
	public String updateVoucher(
			@PathVariable("id") Long id,
			@Valid @ModelAttribute("form") VoucherRequest form,
			BindingResult bindingResult,
			Model model,
			HttpServletResponse response,
			RedirectAttributes redirectAttributes) {
		Voucher existing = voucherService.getVoucher(id);
		if (bindingResult.hasErrors()) {
			form.setCode(existing.getCode());
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			populateFormModel(model, true, id);
			return "voucher/form";
		}

		try {
			Voucher updated = voucherService.updateVoucher(id, form);
			redirectAttributes.addFlashAttribute(
					"flashSuccess",
					"Đã cập nhật mã voucher " + updated.getCode() + " thành công.");
			return REDIRECT_VOUCHERS;
		} catch (InvalidVoucherException ex) {
			form.setCode(existing.getCode());
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			bindBusinessError(bindingResult, model, "errorMessage", ex);
			populateFormModel(model, true, id);
			return "voucher/form";
		}
	}

	@PostMapping("/{id}/toggle")
	public String toggleVoucher(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
		Voucher toggled = voucherService.toggleActive(id);
		String statusText = toggled.isActive() ? "bật áp dụng" : "tạm tắt";
		redirectAttributes.addFlashAttribute(
				"flashSuccess",
				"Đã " + statusText + " mã voucher " + toggled.getCode() + ".");
		return REDIRECT_VOUCHERS;
	}

	@PostMapping("/threshold")
	public String updateThresholdPolicy(
			@Valid @ModelAttribute("thresholdForm") ThresholdPolicyRequest thresholdForm,
			BindingResult bindingResult,
			Model model,
			HttpServletResponse response,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			populateListModel(model, voucherService.getThresholdPolicy(), thresholdForm);
			return "voucher/list";
		}

		try {
			voucherService.updateThresholdPolicy(thresholdForm);
			redirectAttributes.addFlashAttribute(
					"flashSuccess",
					"Đã cập nhật chính sách ưu đãi theo ngưỡng đơn hàng.");
			return REDIRECT_VOUCHERS;
		} catch (InvalidVoucherException ex) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			bindBusinessError(bindingResult, model, "thresholdError", ex);
			populateListModel(model, voucherService.getThresholdPolicy(), thresholdForm);
			return "voucher/list";
		}
	}

	private void populateFormModel(Model model, boolean isEdit, Long voucherId) {
		model.addAttribute("isEdit", isEdit);
		model.addAttribute("voucherId", voucherId);
		model.addAttribute("discountTypes", DiscountType.values());
	}

	private void populateListModel(
			Model model,
			OrderThresholdPolicy policy,
			ThresholdPolicyRequest thresholdForm) {
		model.addAttribute("vouchers", voucherService.listVouchers());
		model.addAttribute("thresholdPolicy", policy);
		model.addAttribute("thresholdForm", thresholdForm);
		model.addAttribute("now", voucherService.currentBusinessTime());
	}

	private static void bindBusinessError(
			BindingResult bindingResult,
			Model model,
			String errorAttribute,
			InvalidVoucherException ex) {
		if (ex.getField() != null && !ex.getField().isBlank()) {
			bindingResult.rejectValue(ex.getField(), ex.getErrorCode(), ex.getMessage());
		}
		model.addAttribute(errorAttribute, ex.getMessage());
	}

}
