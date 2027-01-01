package com.oosd.bonsaicare.controller;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.web.LoggedIn;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.oosd.bonsaicare.dto.InventoryStockFilter;
import com.oosd.bonsaicare.dto.InventoryStockView;
import com.oosd.bonsaicare.dto.RestockRequest;
import com.oosd.bonsaicare.exception.InventoryRestockException;
import com.oosd.bonsaicare.exception.ResourceNotFoundException;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.service.InventoryService;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/inventory")
@PreAuthorize("hasRole('MANAGER')")
public class InventoryController {

	private final InventoryService inventoryService;

	public InventoryController(InventoryService inventoryService) {
		this.inventoryService = inventoryService;
	}

	@GetMapping
	public String listInventory(
			@RequestParam(name = "filter", required = false, defaultValue = "all") String filter,
			@RequestParam(name = "keyword", required = false) String keyword,
			Model model) {
		String normalizedFilter = InventoryStockFilter.fromParam(filter).paramValue();
		String normalizedKeyword = InventoryService.normalizeKeyword(keyword);

		List<InventoryStockView> items = inventoryService.listInventory(normalizedFilter, normalizedKeyword);
		model.addAttribute("items", items);
		model.addAttribute("filter", normalizedFilter);
		model.addAttribute("keyword", normalizedKeyword);
		return "inventory/list";
	}

	@GetMapping("/receipts")
	public String receiptHistory(
			@RequestParam(name = "keyword", required = false) String keyword,
			Model model) {
		String normalizedKeyword = InventoryService.normalizeKeyword(keyword);

		List<StockReceipt> receipts = inventoryService.listReceipts(normalizedKeyword);
		model.addAttribute("receipts", receipts);
		model.addAttribute("keyword", normalizedKeyword);
		return "inventory/receipts";
	}

	@GetMapping("/restock")
	public String showRestockForm(
			@RequestParam(name = "productId", required = false) String rawProductId,
			Model model) {
		if (rawProductId != null && !rawProductId.isBlank()) {
			ProductIdentifier productId = parseProductIdentifier(rawProductId);
			InventoryStockView selectedProduct = inventoryService.getRestockTarget(productId);
			model.addAttribute("selectedProduct", selectedProduct);
			model.addAttribute("form", new RestockRequest(selectedProduct.productId().toString()));
			return "inventory/restock";
		}

		model.addAttribute("products", inventoryService.listRestockableProducts());
		model.addAttribute("form", new RestockRequest());
		return "inventory/restock";
	}

	@PostMapping("/restock")
	public String processRestock(
			@Valid @ModelAttribute("form") RestockRequest form,
			BindingResult bindingResult,
			@LoggedIn Optional<UserAccount> currentUser,
			Authentication authentication,
			Model model,
			HttpServletResponse response,
			RedirectAttributes redirectAttributes) {
		ProductIdentifier productId = resolveOptionalProductId(form.getProductId());
		InventoryStockView selectedProduct = (productId != null) ? inventoryService.getRestockTarget(productId) : null;
		OptionalInt parsedQuantity = parseAndValidateQuantity(form, bindingResult);

		if (bindingResult.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			populateRestockModel(model, selectedProduct);
			return "inventory/restock";
		}

		try {
			StockReceipt receipt = executeRestock(
					productId,
					parsedQuantity.getAsInt(),
					form.getNote(),
					currentUser,
					authentication);
			redirectAttributes.addFlashAttribute("flashSuccess", buildRestockSuccessMessage(receipt, selectedProduct));
			return "redirect:/inventory";
		} catch (InventoryRestockException ex) {
			return renderRestockError(model, response, bindingResult, productId, selectedProduct, ex);
		}
	}

	private static ProductIdentifier resolveOptionalProductId(String rawProductId) {
		return (rawProductId != null && !rawProductId.isBlank()) ? parseProductIdentifier(rawProductId) : null;
	}

	private static OptionalInt parseAndValidateQuantity(RestockRequest form, BindingResult bindingResult) {
		if (bindingResult.hasFieldErrors("quantity")) {
			return OptionalInt.empty();
		}
		OptionalInt parsedQuantity = form.parseQuantity();
		if (parsedQuantity.isEmpty()) {
			bindingResult.rejectValue(
					"quantity",
					InventoryRestockException.CODE_STOCK_OVERFLOW,
					"Số lượng nhập vượt quá giới hạn tồn kho cho phép.");
		}
		return parsedQuantity;
	}

	private static String buildRestockSuccessMessage(StockReceipt receipt, InventoryStockView selectedProduct) {
		String unitName = selectedProduct.saleUnit().getDisplayName().toLowerCase(Locale.ROOT);
		return "Đã nhập thêm " + receipt.getQuantity() + " " + unitName
				+ " cho sản phẩm " + receipt.getProductCode()
				+ ". Tồn mới: " + receipt.getStockAfter() + " " + unitName
				+ ". Mã phiếu nhập: " + receipt.getReceiptNumber();
	}

	private String renderRestockError(
			Model model,
			HttpServletResponse response,
			BindingResult bindingResult,
			ProductIdentifier productId,
			InventoryStockView selectedProduct,
			InventoryRestockException ex) {
		response.setStatus(HttpStatus.BAD_REQUEST.value());
		if (ex.getField() != null && !ex.getField().isBlank()) {
			bindingResult.rejectValue(ex.getField(), ex.getErrorCode(), ex.getMessage());
		} else {
			model.addAttribute("errorMessage", ex.getMessage());
		}
		InventoryStockView latestProduct = (productId != null)
				? inventoryService.getRestockTarget(productId)
				: selectedProduct;
		populateRestockModel(model, latestProduct);
		return "inventory/restock";
	}

	private StockReceipt executeRestock(
			ProductIdentifier productId,
			int quantity,
			String note,
			Optional<UserAccount> currentUser,
			Authentication authentication) {
		if (currentUser != null && currentUser.isPresent()) {
			return inventoryService.restock(productId, quantity, note, currentUser.get());
		}
		String performedBy = authentication != null ? authentication.getName() : null;
		return inventoryService.restock(productId, quantity, note, performedBy);
	}

	private void populateRestockModel(Model model, InventoryStockView selectedProduct) {
		if (selectedProduct != null) {
			model.addAttribute("selectedProduct", selectedProduct);
		} else {
			model.addAttribute("products", inventoryService.listRestockableProducts());
		}
	}

	private static ProductIdentifier parseProductIdentifier(String rawProductId) {
		try {
			return ProductIdentifier.of(rawProductId.trim());
		} catch (IllegalArgumentException ex) {
			throw new ResourceNotFoundException("Không tìm thấy sản phẩm cần nhập hàng.");
		}
	}

}
