package com.oosd.bonsaicare.controller;

import java.util.Locale;
import java.util.Map;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Validator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.oosd.bonsaicare.dto.ProductCreateRequest;
import com.oosd.bonsaicare.dto.ProductDetailView;
import com.oosd.bonsaicare.dto.ProductUpdateRequest;
import com.oosd.bonsaicare.exception.DuplicateProductCodeException;
import com.oosd.bonsaicare.exception.InvalidExpiryDateException;
import com.oosd.bonsaicare.exception.InvalidProductException;
import com.oosd.bonsaicare.exception.ProductNotFoundException;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.service.ProductService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

/**
 * Controller quản lý thêm mới và cập nhật sản phẩm chăm sóc cây cảnh (US-03, chỉ dành cho {@code MANAGER}).
 */
@ConditionalOnWebApplication
@Controller
@RequestMapping("/products")
@PreAuthorize("hasRole('MANAGER')")
public class ProductController {

	private static final String VIEW_FORM = "catalog/form";
	private static final String REDIRECT_PRODUCTS = "redirect:/products";

	private final ProductService productService;
	private final Validator validator;

	public ProductController(ProductService productService, @Qualifier("mvcValidator") Validator validator) {
		this.productService = productService;
		this.validator = validator;
	}

	@GetMapping("/new")
	public String showCreateForm(Model model) {
		model.addAttribute("form", new ProductCreateRequest());
		populateCreateModel(model);
		return VIEW_FORM;
	}

	@PostMapping
	public String createProduct(
			@Valid @ModelAttribute("form") ProductCreateRequest form,
			BindingResult bindingResult,
			Model model,
			HttpServletResponse response,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			populateCreateModel(model);
			return VIEW_FORM;
		}

		try {
			ProductDetailView created = productService.createProduct(form);
			redirectAttributes.addFlashAttribute(
					"flashSuccess",
					"Đã thêm sản phẩm " + created.productCode() + " – " + created.name()
							+ " (tồn kho ban đầu: 0). Bạn có thể nhập hàng để bắt đầu bán.");
			return REDIRECT_PRODUCTS;
		} catch (DuplicateProductCodeException ex) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			bindingResult.rejectValue("productCode", "businessRule", ex.getMessage());
			model.addAttribute("errorMessage", ex.getMessage());
			populateCreateModel(model);
			return VIEW_FORM;
		} catch (InvalidExpiryDateException ex) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			bindingResult.rejectValue("expiryDate", "businessRule", ex.getMessage());
			model.addAttribute("errorMessage", ex.getMessage());
			populateCreateModel(model);
			return VIEW_FORM;
		} catch (InvalidProductException ex) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			bindInvalidProductError(bindingResult, model, ex);
			populateCreateModel(model);
			return VIEW_FORM;
		}
	}

	@GetMapping("/{id}/edit")
	public String showEditForm(@PathVariable("id") String rawId, Model model) {
		ProductDetailView detail = findProductOr404(rawId);
		model.addAttribute("form", ProductUpdateRequest.fromDetailView(detail));
		populateEditModel(model, detail);
		return VIEW_FORM;
	}

	@PostMapping("/{id}")
	public String updateProduct(
			@PathVariable("id") String rawId,
			@ModelAttribute("form") ProductUpdateRequest form,
			BindingResult bindingResult,
			HttpServletRequest httpRequest,
			Model model,
			HttpServletResponse response,
			RedirectAttributes redirectAttributes) {
		ProductDetailView existing = findProductOr404(rawId);

		if (existing.fieldsLocked()) {
			fillMissingDisabledLockedFields(form, existing, httpRequest.getParameterMap());
		}

		validator.validate(form, bindingResult);
		if (bindingResult.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			restoreLockedDisplayValues(form, existing);
			populateEditModel(model, existing);
			return VIEW_FORM;
		}

		try {
			ProductDetailView updated = productService.updateProduct(existing.id(), form);
			redirectAttributes.addFlashAttribute(
					"flashSuccess",
					"Đã cập nhật sản phẩm " + updated.productCode() + " – " + updated.name() + " thành công.");
			return REDIRECT_PRODUCTS + "/" + existing.id();
		} catch (ProductNotFoundException ex) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
		} catch (InvalidExpiryDateException ex) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			bindingResult.rejectValue("expiryDate", "businessRule", ex.getMessage());
			model.addAttribute("errorMessage", ex.getMessage());
			restoreLockedDisplayValues(form, existing);
			populateEditModel(model, existing);
			return VIEW_FORM;
		} catch (InvalidProductException ex) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			bindInvalidProductError(bindingResult, model, ex);
			restoreLockedDisplayValues(form, existing);
			populateEditModel(model, existing);
			return VIEW_FORM;
		}
	}

	/**
	 * Với sản phẩm đã bị khóa 04 trường đặc thù, trình duyệt không gửi giá trị của input {@code disabled}.
	 * Server chỉ điền lại giá trị cũ từ DB cho những trường thực sự vắng mặt trong HTTP request;
	 * nếu client cố tình gửi tham số (kể cả rỗng hoặc khác giá trị), giữ nguyên để tầng Service từ chối HTTP 400.
	 */
	private static void fillMissingDisabledLockedFields(
			ProductUpdateRequest form,
			ProductDetailView existing,
			Map<String, String[]> params) {
		if (!params.containsKey("category")) {
			form.setCategory(existing.category());
		}
		if (!params.containsKey("saleUnit")) {
			form.setSaleUnit(existing.saleUnit());
		}
		if (!params.containsKey("packagingSpec")) {
			form.setPackagingSpec(existing.packagingSpec());
		}
		if (!params.containsKey("expiryDate")) {
			form.setExpiryDate(existing.expiryDate());
		}
	}

	private static void restoreLockedDisplayValues(ProductUpdateRequest form, ProductDetailView existing) {
		form.setProductCode(existing.productCode());
		if (existing.fieldsLocked()) {
			form.setCategory(existing.category());
			form.setSaleUnit(existing.saleUnit());
			form.setPackagingSpec(existing.packagingSpec());
			form.setExpiryDate(existing.expiryDate());
		}
	}

	private ProductDetailView findProductOr404(String rawId) {
		ProductIdentifier productId = parseProductIdOr404(rawId);
		try {
			return productService.getProductDetail(productId);
		} catch (ProductNotFoundException ex) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
		}
	}

	private static ProductIdentifier parseProductIdOr404(String rawId) {
		if (rawId == null || rawId.isBlank()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm");
		}
		return ProductIdentifier.of(rawId.trim());
	}

	private static void bindInvalidProductError(
			BindingResult bindingResult,
			Model model,
			InvalidProductException ex) {
		if (ex.getField() != null && !ex.getField().isBlank()) {
			bindingResult.rejectValue(ex.getField(), "businessRule", ex.getMessage());
		}
		model.addAttribute("errorMessage", ex.getMessage());
	}

	private void populateCreateModel(Model model) {
		model.addAttribute("isEdit", false);
		model.addAttribute("productId", null);
		model.addAttribute("fieldsLocked", false);
		model.addAttribute("stockQuantity", 0);
		model.addAttribute("stockDisplayText", "0");
		populateEnums(model);
	}

	private void populateEditModel(Model model, ProductDetailView detail) {
		model.addAttribute("isEdit", true);
		model.addAttribute("productId", detail.id().toString());
		model.addAttribute("fieldsLocked", detail.fieldsLocked());
		model.addAttribute("stockQuantity", detail.stockQuantity());
		model.addAttribute(
				"stockDisplayText",
				detail.stockQuantity() + " " + detail.saleUnit().getDisplayName().toLowerCase(Locale.ROOT));
		model.addAttribute("lockedProductCode", detail.productCode());
		model.addAttribute("lockedCategory", detail.category());
		model.addAttribute("lockedSaleUnit", detail.saleUnit());
		model.addAttribute("lockedPackagingSpec", detail.packagingSpec());
		model.addAttribute("lockedExpiryDate", detail.expiryDate());
		populateEnums(model);
	}

	private static void populateEnums(Model model) {
		model.addAttribute("categories", ProductCategory.values());
		model.addAttribute("saleUnits", SaleUnit.values());
		model.addAttribute("plantTypes", PlantType.values());
		model.addAttribute("carePurposes", CarePurpose.values());
	}

}
