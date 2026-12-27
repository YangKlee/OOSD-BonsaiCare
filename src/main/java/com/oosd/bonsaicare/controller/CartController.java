package com.oosd.bonsaicare.controller;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.Cart;
import org.salespointframework.order.OrderCompletionFailure;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.web.LoggedIn;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.oosd.bonsaicare.dto.CartCheckoutForm;
import com.oosd.bonsaicare.dto.CartView;
import com.oosd.bonsaicare.dto.CheckoutResult;
import com.oosd.bonsaicare.exception.InsufficientStockException;
import com.oosd.bonsaicare.exception.InvalidCartOperationException;
import com.oosd.bonsaicare.exception.InvalidExpiryDateException;
import com.oosd.bonsaicare.exception.InvalidPaymentException;
import com.oosd.bonsaicare.exception.InvalidVoucherException;
import com.oosd.bonsaicare.exception.PriceChangedException;
import com.oosd.bonsaicare.exception.ProductNotFoundException;
import com.oosd.bonsaicare.exception.ProductNotSellableException;
import com.oosd.bonsaicare.service.CartService;
import com.oosd.bonsaicare.service.SalesService;
import com.oosd.bonsaicare.service.payment.PaymentProcessor;
import com.oosd.bonsaicare.service.payment.PaymentRequest;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

/**
 * Controller quản lý phiên giỏ hàng và gộp tuyến chốt đơn tại quầy ({@code D12}, {@code US-11}, {@code US-12}).
 * Khai báo đường dẫn đầy đủ trên từng handler để {@code @SessionAttributes} bao phủ cả {@code /cart/**}
 * lẫn {@code POST /sales/checkout}.
 */
@Controller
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
	private static final String REDIRECT_ORDER_DETAIL_PREFIX = "redirect:/orders/";
	private static final String DEFAULT_STOCK_CHANGED_MESSAGE =
			"Tồn kho đã thay đổi trong lúc hoàn tất đơn hàng. Vui lòng kiểm tra lại giỏ hàng.";
	private static final String DEFAULT_PAYMENT_VALIDATION_MESSAGE =
			"Dữ liệu thanh toán không hợp lệ. Vui lòng kiểm tra lại.";

	private final CartService cartService;
	private final SalesService salesService;
	private final PaymentProcessor paymentProcessor;

	/**
	 * Khởi tạo {@link CartController} với dịch vụ giỏ hàng, dịch vụ chốt đơn và bộ điều phối thanh toán.
	 *
	 * @param cartService dịch vụ quản lý giỏ hàng phiên làm việc
	 * @param salesService dịch vụ chốt đơn bán hàng tại quầy nguyên tử ({@code TASK-64})
	 * @param paymentProcessor bộ điều phối thanh toán mô phỏng theo Strategy Pattern
	 */
	public CartController(CartService cartService, SalesService salesService, PaymentProcessor paymentProcessor) {
		this.cartService = Objects.requireNonNull(cartService, "CartService không được để trống.");
		this.salesService = Objects.requireNonNull(salesService, "SalesService không được để trống.");
		this.paymentProcessor = Objects.requireNonNull(paymentProcessor, "PaymentProcessor không được để trống.");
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

	@GetMapping("/cart")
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

	@PostMapping("/cart/items")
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

	@PostMapping("/cart/items/{id}")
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

	@PostMapping("/cart/items/{id}/remove")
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

	@PostMapping("/cart/clear")
	public String clearCart(
			@ModelAttribute(ATTR_CART) Cart cart,
			Model model,
			RedirectAttributes redirectAttributes) {
		String remainingVoucher = cartService.clearCart(cart);
		model.addAttribute(ATTR_APPLIED_VOUCHER, toSessionString(remainingVoucher));
		redirectAttributes.addFlashAttribute("flashSuccess", "Đã làm trống giỏ hàng.");
		return REDIRECT_CART;
	}

	@PostMapping("/cart/voucher")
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

	@PostMapping("/cart/voucher/remove")
	public String removeVoucher(Model model, RedirectAttributes redirectAttributes) {
		model.addAttribute(ATTR_APPLIED_VOUCHER, "");
		redirectAttributes.addFlashAttribute("flashSuccess", "Đã gỡ mã voucher khỏi giỏ hàng.");
		return REDIRECT_CART;
	}

	/**
	 * Xác nhận chốt đơn bán hàng tại quầy qua {@link SalesService#checkout} và xử lý đầy đủ 5 nhánh phản hồi HTTP
	 * ({@code TASK-65}, {@code SDD §5.1.4}, {@code SDD §6.3}, {@code D9}, {@code D11}, {@code D12}, {@code D18}).
	 *
	 * @param form biểu mẫu thanh toán và thông tin khách vãng lai tùy chọn
	 * @param bindingResult kết quả kiểm tra định dạng biểu mẫu phía Web MVC
	 * @param cart giỏ hàng phiên làm việc
	 * @param appliedVoucherCode mã voucher đang gắn trong phiên làm việc
	 * @param qrTransferReference mã tham chiếu phiên QR do máy chủ giữ
	 * @param currentUser tài khoản nhân viên đang đăng nhập ({@code @LoggedIn})
	 * @param model model truyền dữ liệu xuống view {@code cart/index}
	 * @param response response để gắn mã trạng thái HTTP {@code 400}/{@code 409}
	 * @param redirectAttributes flash attributes cho chuyển hướng PRG {@code 302}
	 * @return tên view {@code cart/index} hoặc {@code redirect:/orders/{orderId}}
	 * @throws AccessDeniedException khi phiên đăng nhập không hợp lệ
	 */
	@PostMapping("/sales/checkout")
	public String checkout(
			@Valid @ModelAttribute("paymentRequest") CartCheckoutForm form,
			BindingResult bindingResult,
			@ModelAttribute(ATTR_CART) Cart cart,
			@ModelAttribute(ATTR_APPLIED_VOUCHER) String appliedVoucherCode,
			@ModelAttribute(ATTR_QR_REFERENCE) String qrTransferReference,
			@LoggedIn Optional<UserAccount> currentUser,
			Model model,
			HttpServletResponse response,
			RedirectAttributes redirectAttributes) {
		UserAccount actor = currentUser
				.orElseThrow(() -> new AccessDeniedException("Phiên đăng nhập không hợp lệ."));

		if (bindingResult.hasErrors()) {
			form.clearSensitiveCardFields();
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			populateCartModel(
					model,
					cart,
					appliedVoucherCode,
					actor,
					qrTransferReference,
					resolveBindingErrorMessage(bindingResult),
					null,
					form);
			return VIEW_CART;
		}

		PaymentRequest paymentRequest = form.toPaymentRequest(qrTransferReference);
		try {
			CheckoutResult result = salesService.checkout(
					cart,
					appliedVoucherCode,
					paymentRequest,
					qrTransferReference,
					actor);
			if (result.completed()) {
				cart.clear();
				model.addAttribute(ATTR_APPLIED_VOUCHER, "");
				model.addAttribute(ATTR_QR_REFERENCE, UUID.randomUUID().toString());
				redirectAttributes.addFlashAttribute(
						"flashSuccess",
						"Chốt đơn hàng thành công (Mã đơn: " + result.orderCode() + ").");
				return REDIRECT_ORDER_DETAIL_PREFIX + result.orderIdValue();
			}

			form.clearSensitiveCardFields();
			model.addAttribute("failedOrderId", result.orderIdValue());
			model.addAttribute("failedOrderCode", result.orderCode());
			model.addAttribute("paymentFailureMessage", result.failureReason());
			populateCartModel(model, cart, appliedVoucherCode, actor, qrTransferReference, null, null, form);
			return VIEW_CART;
		} catch (InvalidPaymentException
				| InvalidVoucherException
				| ProductNotSellableException
				| InvalidExpiryDateException
				| InvalidCartOperationException ex) {
			form.clearSensitiveCardFields();
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			populateCartModel(
					model, cart, appliedVoucherCode, actor, qrTransferReference, ex.getMessage(), null, form);
			return VIEW_CART;
		} catch (PriceChangedException | InsufficientStockException ex) {
			form.clearSensitiveCardFields();
			response.setStatus(HttpStatus.CONFLICT.value());
			populateCartModel(
					model, cart, appliedVoucherCode, actor, qrTransferReference, ex.getMessage(), null, form);
			return VIEW_CART;
		} catch (OrderCompletionFailure ex) {
			form.clearSensitiveCardFields();
			response.setStatus(HttpStatus.CONFLICT.value());
			populateCartModel(
					model,
					cart,
					appliedVoucherCode,
					actor,
					qrTransferReference,
					DEFAULT_STOCK_CHANGED_MESSAGE,
					null,
					form);
			return VIEW_CART;
		}
	}

	private void populateCartModel(
			Model model,
			Cart cart,
			String appliedVoucherCode,
			UserAccount currentUser,
			String qrTransferReference,
			String cartError,
			String voucherInputError) {
		populateCartModel(
				model,
				cart,
				appliedVoucherCode,
				currentUser,
				qrTransferReference,
				cartError,
				voucherInputError,
				null);
	}

	private void populateCartModel(
			Model model,
			Cart cart,
			String appliedVoucherCode,
			UserAccount currentUser,
			String qrTransferReference,
			String cartError,
			String voucherInputError,
			CartCheckoutForm submittedForm) {
		CartView cartView = cartService.buildCartView(cart, appliedVoucherCode, currentUser, qrTransferReference);
		CartCheckoutForm checkoutForm;
		if (submittedForm == null) {
			checkoutForm = CartCheckoutForm.defaultForm(qrTransferReference);
			if (!cartView.isEmpty()) {
				checkoutForm.setCashReceived(cartView.priceBreakdown().payableTotal());
			}
		} else {
			submittedForm.clearSensitiveCardFields();
			submittedForm.setQrTransferReference(qrTransferReference);
			checkoutForm = submittedForm;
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

	private static String resolveBindingErrorMessage(BindingResult bindingResult) {
		if (bindingResult.hasFieldErrors("methodType")) {
			return "Phương thức thanh toán không được hỗ trợ tại quầy.";
		}
		if (bindingResult.hasFieldErrors("cashReceived")) {
			return "Số tiền khách đưa phải là số nguyên VND hợp lệ.";
		}
		FieldError fieldError = bindingResult.getFieldError();
		if (fieldError != null && fieldError.getDefaultMessage() != null && !fieldError.getDefaultMessage().isBlank()) {
			return fieldError.getDefaultMessage();
		}
		ObjectError globalError = bindingResult.getGlobalError();
		if (globalError != null
				&& globalError.getDefaultMessage() != null
				&& !globalError.getDefaultMessage().isBlank()) {
			return globalError.getDefaultMessage();
		}
		return DEFAULT_PAYMENT_VALIDATION_MESSAGE;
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
