package com.oosd.bonsaicare.controller;

import java.util.Optional;
import java.util.UUID;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.Cart;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.web.LoggedIn;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.oosd.bonsaicare.dto.CartCheckoutForm;
import com.oosd.bonsaicare.dto.CartView;
import com.oosd.bonsaicare.exception.InsufficientStockException;
import com.oosd.bonsaicare.exception.InvalidCartOperationException;
import com.oosd.bonsaicare.exception.InvalidExpiryDateException;
import com.oosd.bonsaicare.exception.InvalidVoucherException;
import com.oosd.bonsaicare.exception.ProductNotFoundException;
import com.oosd.bonsaicare.exception.ProductNotSellableException;
import com.oosd.bonsaicare.service.CartService;
import com.oosd.bonsaicare.service.payment.PaymentProcessor;

import jakarta.servlet.http.HttpServletResponse;

@Controller
@RequestMapping("/cart")
@PreAuthorize("hasRole('STAFF')")
@SessionAttributes({
		CartController.ATTR_CART,
		CartController.ATTR_APPLIED_VOUCHER,
		CartController.ATTR_QR_REFERENCE
})
public class CartController {

	static final String ATTR_CART = "cart";
	static final String ATTR_APPLIED_VOUCHER = "appliedVoucherCode";
	static final String ATTR_QR_REFERENCE = "qrTransferReference";

	private static final String VIEW_CART = "cart/index";
	private static final String REDIRECT_CART = "redirect:/cart";

	private final CartService cartService;
	private final PaymentProcessor paymentProcessor;

	public CartController(CartService cartService, PaymentProcessor paymentProcessor) {
		this.cartService = cartService;
		this.paymentProcessor = paymentProcessor;
	}

	@ModelAttribute(ATTR_CART)
	Cart initializeCart() {
		return new Cart();
	}

	@ModelAttribute(ATTR_APPLIED_VOUCHER)
	String initializeAppliedVoucherCode() {
		return "";
	}

	@ModelAttribute(ATTR_QR_REFERENCE)
	String initializeQrTransferReference() {
		return UUID.randomUUID().toString();
	}

	@GetMapping
	public String viewCart(
			@ModelAttribute(ATTR_CART) Cart cart,
			@ModelAttribute(ATTR_APPLIED_VOUCHER) String appliedVoucherCode,
			@ModelAttribute(ATTR_QR_REFERENCE) String qrTransferReference,
			@LoggedIn Optional<UserAccount> currentUser,
			Model model) {
		populateCartModel(
				model,
				cart,
				appliedVoucherCode,
				currentUser.orElse(null),
				qrTransferReference,
				null,
				null);
		return VIEW_CART;
	}

	@PostMapping("/items")
	public String addItem(
			@RequestParam(name = "productId", required = false) String rawProductId,
			@RequestParam(name = "quantity", required = false) String rawQuantity,
			@ModelAttribute(ATTR_CART) Cart cart,
			@ModelAttribute(ATTR_APPLIED_VOUCHER) String appliedVoucherCode,
			@ModelAttribute(ATTR_QR_REFERENCE) String qrTransferReference,
			@LoggedIn Optional<UserAccount> currentUser,
			Model model,
			HttpServletResponse response,
			RedirectAttributes redirectAttributes) {
		ProductIdentifier productId = parseProductIdentifier(rawProductId);
		try {
			int quantity = cartService.parsePositiveQuantity(rawQuantity);
			cartService.addItem(cart, productId, quantity);
			redirectAttributes.addFlashAttribute("flashSuccess", "Đã thêm sản phẩm vào giỏ hàng.");
			return REDIRECT_CART;
		} catch (InvalidCartOperationException | ProductNotSellableException | InvalidExpiryDateException ex) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			populateCartModel(
					model, cart, appliedVoucherCode, currentUser.orElse(null),
					qrTransferReference, ex.getMessage(), null);
			return VIEW_CART;
		} catch (InsufficientStockException ex) {
			response.setStatus(HttpStatus.CONFLICT.value());
			populateCartModel(
					model, cart, appliedVoucherCode, currentUser.orElse(null),
					qrTransferReference, ex.getMessage(), null);
			return VIEW_CART;
		}
	}

	@PostMapping("/items/{id}")
	public String updateItemQuantity(
			@PathVariable("id") String cartItemId,
			@RequestParam(name = "quantity", required = false) String rawQuantity,
			@ModelAttribute(ATTR_CART) Cart cart,
			@ModelAttribute(ATTR_APPLIED_VOUCHER) String appliedVoucherCode,
			@ModelAttribute(ATTR_QR_REFERENCE) String qrTransferReference,
			@LoggedIn Optional<UserAccount> currentUser,
			Model model,
			HttpServletResponse response,
			RedirectAttributes redirectAttributes) {
		try {
			int quantity = cartService.parsePositiveQuantity(rawQuantity);
			cartService.updateItemQuantity(cart, cartItemId, quantity);
			redirectAttributes.addFlashAttribute("flashSuccess", "Đã cập nhật số lượng sản phẩm.");
			return REDIRECT_CART;
		} catch (InvalidCartOperationException | ProductNotSellableException | InvalidExpiryDateException ex) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			populateCartModel(
					model, cart, appliedVoucherCode, currentUser.orElse(null),
					qrTransferReference, ex.getMessage(), null);
			return VIEW_CART;
		} catch (InsufficientStockException ex) {
			response.setStatus(HttpStatus.CONFLICT.value());
			populateCartModel(
					model, cart, appliedVoucherCode, currentUser.orElse(null),
					qrTransferReference, ex.getMessage(), null);
			return VIEW_CART;
		}
	}

	@PostMapping("/items/{id}/remove")
	public String removeItem(
			@PathVariable("id") String cartItemId,
			@ModelAttribute(ATTR_CART) Cart cart,
			@ModelAttribute(ATTR_APPLIED_VOUCHER) String appliedVoucherCode,
			Model model,
			RedirectAttributes redirectAttributes) {
		String remainingVoucher = cartService.removeItem(cart, cartItemId, appliedVoucherCode);
		model.addAttribute(ATTR_APPLIED_VOUCHER, toSessionString(remainingVoucher));
		redirectAttributes.addFlashAttribute("flashSuccess", "Đã xóa sản phẩm khỏi giỏ hàng.");
		return REDIRECT_CART;
	}

	@PostMapping("/clear")
	public String clearCart(
			@ModelAttribute(ATTR_CART) Cart cart,
			Model model,
			RedirectAttributes redirectAttributes) {
		String remainingVoucher = cartService.clearCart(cart);
		model.addAttribute(ATTR_APPLIED_VOUCHER, toSessionString(remainingVoucher));
		redirectAttributes.addFlashAttribute("flashSuccess", "Đã làm trống giỏ hàng.");
		return REDIRECT_CART;
	}

	@PostMapping("/voucher")
	public String applyVoucher(
			@RequestParam(name = "voucherCode", required = false) String rawVoucherCode,
			@ModelAttribute(ATTR_CART) Cart cart,
			@ModelAttribute(ATTR_APPLIED_VOUCHER) String appliedVoucherCode,
			@ModelAttribute(ATTR_QR_REFERENCE) String qrTransferReference,
			@LoggedIn Optional<UserAccount> currentUser,
			Model model,
			HttpServletResponse response,
			RedirectAttributes redirectAttributes) {
		try {
			String normalizedCode = cartService.applyVoucher(cart, appliedVoucherCode, rawVoucherCode);
			model.addAttribute(ATTR_APPLIED_VOUCHER, normalizedCode);
			redirectAttributes.addFlashAttribute(
					"flashSuccess",
					"Đã áp dụng mã voucher " + normalizedCode + ".");
			return REDIRECT_CART;
		} catch (InvalidVoucherException ex) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			model.addAttribute("voucherInput", (rawVoucherCode == null) ? "" : rawVoucherCode.trim());
			populateCartModel(
					model, cart, appliedVoucherCode, currentUser.orElse(null),
					qrTransferReference, null, ex.getMessage());
			return VIEW_CART;
		}
	}

	@PostMapping("/voucher/remove")
	public String removeVoucher(Model model, RedirectAttributes redirectAttributes) {
		model.addAttribute(ATTR_APPLIED_VOUCHER, "");
		redirectAttributes.addFlashAttribute("flashSuccess", "Đã gỡ mã voucher khỏi giỏ hàng.");
		return REDIRECT_CART;
	}

	private void populateCartModel(
			Model model,
			Cart cart,
			String appliedVoucherCode,
			UserAccount currentUser,
			String qrTransferReference,
			String cartError,
			String voucherInputError) {
		CartView cartView = cartService.buildCartView(cart, appliedVoucherCode, currentUser, qrTransferReference);
		CartCheckoutForm checkoutForm = CartCheckoutForm.defaultForm(qrTransferReference);
		if (!cartView.isEmpty()) {
			checkoutForm.setCashReceived(cartView.priceBreakdown().payableTotal());
		}
		boolean checkoutAllowed = cartView.canCheckout() && voucherInputError == null;

		model.addAttribute("cartView", cartView);
		model.addAttribute("paymentMethods", paymentProcessor.getSupportedMethods());
		model.addAttribute("qrPreview", cartView.qrPreview());
		model.addAttribute("paymentRequest", checkoutForm);
		model.addAttribute("cartError", cartError);
		model.addAttribute("voucherInputError", voucherInputError);
		model.addAttribute("checkoutAllowed", checkoutAllowed);
	}

	private static ProductIdentifier parseProductIdentifier(String rawProductId) {
		if (rawProductId == null || rawProductId.isBlank()) {
			throw new ProductNotFoundException("Không tìm thấy sản phẩm được chọn.");
		}
		try {
			return ProductIdentifier.of(rawProductId.trim());
		} catch (IllegalArgumentException ex) {
			throw new ProductNotFoundException("Không tìm thấy sản phẩm được chọn.");
		}
	}

	private static String toSessionString(String value) {
		return (value == null || value.isBlank()) ? "" : value.trim();
	}

}
