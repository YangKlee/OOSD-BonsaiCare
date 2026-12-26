package com.oosd.bonsaicare.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.salespointframework.quantity.Metric;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.UserAccount;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.dto.CartLineView;
import com.oosd.bonsaicare.dto.CartView;
import com.oosd.bonsaicare.exception.InsufficientStockException;
import com.oosd.bonsaicare.exception.InvalidCartOperationException;
import com.oosd.bonsaicare.exception.InvalidExpiryDateException;
import com.oosd.bonsaicare.exception.InvalidVoucherException;
import com.oosd.bonsaicare.exception.ProductNotFoundException;
import com.oosd.bonsaicare.exception.ProductNotSellableException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.service.CartPricingEvaluator.PricingEvaluation;
import com.oosd.bonsaicare.service.payment.PaymentProcessor;
import com.oosd.bonsaicare.service.payment.QrPaymentPreview;
import com.oosd.bonsaicare.service.pricing.PricingPipelineFactory;

@Service
@PreAuthorize("hasRole('STAFF')")
public class CartService {

	private final CartItemValidator itemValidator;
	private final CartPricingEvaluator pricingEvaluator;
	private final PaymentProcessor paymentProcessor;

	@Autowired
	public CartService(
			CartItemValidator itemValidator,
			CartPricingEvaluator pricingEvaluator,
			PaymentProcessor paymentProcessor) {
		this.itemValidator = Objects.requireNonNull(itemValidator, "CartItemValidator không được để trống.");
		this.pricingEvaluator = Objects.requireNonNull(pricingEvaluator, "CartPricingEvaluator không được để trống.");
		this.paymentProcessor = Objects.requireNonNull(paymentProcessor, "PaymentProcessor không được để trống.");
	}

	CartService(
			BonsaiCatalog catalog,
			UniqueInventory<UniqueInventoryItem> inventory,
			VoucherService voucherService,
			PricingPipelineFactory pricingPipelineFactory,
			PaymentProcessor paymentProcessor,
			BusinessTime businessTime) {
		this(
				new CartItemValidator(catalog, inventory, businessTime),
				new CartPricingEvaluator(voucherService, pricingPipelineFactory, businessTime),
				paymentProcessor);
	}

	public int parsePositiveQuantity(String rawQuantity) {
		return itemValidator.parsePositiveQuantity(rawQuantity);
	}

	@Transactional(readOnly = true)
	public void addItem(Cart cart, ProductIdentifier productId, int quantity) {
		Objects.requireNonNull(cart, "Giỏ hàng không được để trống.");
		itemValidator.requirePositiveQuantity(quantity);

		BonsaiProduct product = itemValidator.requireSellableProduct(productId);
		int currentStock = itemValidator.getAvailableStock(product);
		int existingQty = cart.getQuantity(productId).getAmount().intValueExact();
		int desiredQty = safeAddQuantity(existingQty, quantity, product);
		itemValidator.requireSufficientStock(product, desiredQty, currentStock);

		cart.addOrUpdateItem(product, Quantity.of(quantity, Metric.UNIT));
	}

	@Transactional(readOnly = true)
	public void updateItemQuantity(Cart cart, String cartItemId, int newQuantity) {
		Objects.requireNonNull(cart, "Giỏ hàng không được để trống.");
		CartItem existingItem = findCartItemOrThrow(cart, cartItemId);
		itemValidator.requirePositiveQuantity(newQuantity);

		BonsaiProduct latest = itemValidator.requireSellableProduct(existingItem.getProduct().getId());
		int currentStock = itemValidator.getAvailableStock(latest);
		itemValidator.requireSufficientStock(latest, newQuantity, currentStock);

		int currentQty = existingItem.getQuantity().getAmount().intValueExact();
		int delta = newQuantity - currentQty;
		if (delta != 0) {
			cart.addOrUpdateItem(existingItem.getProduct(), Quantity.of(delta, Metric.UNIT));
		}
	}

	public String removeItem(Cart cart, String cartItemId, String appliedVoucherCode) {
		Objects.requireNonNull(cart, "Giỏ hàng không được để trống.");
		if (cartItemId != null && !cartItemId.isBlank()) {
			cart.removeItem(cartItemId.trim());
		}
		return cart.isEmpty() ? null : normalizeOptionalText(appliedVoucherCode);
	}

	public String clearCart(Cart cart) {
		Objects.requireNonNull(cart, "Giỏ hàng không được để trống.");
		cart.clear();
		return null;
	}

	@Transactional(readOnly = true)
	public String applyVoucher(Cart cart, String currentAppliedCode, String rawNewCode) {
		Objects.requireNonNull(cart, "Giỏ hàng không được để trống.");
		if (cart.isEmpty()) {
			throw new InvalidVoucherException("Giỏ hàng đang trống, vui lòng thêm sản phẩm trước khi áp dụng mã voucher.");
		}
		String existingCode = normalizeOptionalText(currentAppliedCode);
		if (existingCode != null) {
			throw new InvalidVoucherException(
					"Mỗi đơn hàng chỉ được áp dụng tối đa 01 mã voucher. Vui lòng gỡ mã '"
							+ existingCode + "' trước khi áp mã mới.");
		}
		long subtotal = itemValidator.calculateCurrentSubtotal(cart);
		Voucher voucher = pricingEvaluator.validateVoucherForApply(rawNewCode, subtotal);
		return voucher.getCode();
	}

	@Transactional(readOnly = true)
	public CartView buildCartView(
			Cart cart,
			String appliedVoucherCode,
			UserAccount currentUser,
			String qrTransferReference) {
		Objects.requireNonNull(cart, "Giỏ hàng không được để trống.");
		if (cart.isEmpty()) {
			return CartView.empty();
		}

		LocalDate today = itemValidator.currentBusinessDate();
		List<CartLineView> lines = new ArrayList<>();
		int totalItemCount = 0;
		long subtotal = 0L;

		for (CartItem item : cart) {
			CartLineView line = itemValidator.inspectLine(item, today);
			lines.add(line);
			totalItemCount = Math.addExact(totalItemCount, line.quantity());
			subtotal = Math.addExact(subtotal, line.lineTotal());
		}

		PricingEvaluation evaluation = pricingEvaluator.evaluate(subtotal, appliedVoucherCode);
		String effectiveQrRef = resolveQrReference(qrTransferReference);
		QrPaymentPreview qrPreview = paymentProcessor.generateQrPreview(
				BonsaiCurrencies.vnd(evaluation.priceBreakdown().payableTotal()),
				effectiveQrRef);

		boolean allLinesReady = lines.stream().allMatch(CartLineView::isCheckoutReady);
		boolean canCheckout = allLinesReady && evaluation.voucherError() == null;

		return new CartView(
				lines,
				totalItemCount,
				evaluation.priceBreakdown(),
				evaluation.normalizedVoucherCode(),
				evaluation.voucherValid(),
				evaluation.voucherError(),
				qrPreview,
				List.of(),
				canCheckout);
	}

	private static CartItem findCartItemOrThrow(Cart cart, String cartItemId) {
		if (cartItemId == null || cartItemId.isBlank()) {
			throw new InvalidCartOperationException("Không xác định được dòng hàng cần cập nhật.");
		}
		return cart.getItem(cartItemId.trim())
				.orElseThrow(() -> new InvalidCartOperationException("Không tìm thấy dòng hàng trong giỏ."));
	}

	private static int safeAddQuantity(int existingQty, int addedQty, BonsaiProduct product) {
		try {
			return Math.addExact(existingQty, addedQty);
		} catch (ArithmeticException ex) {
			throw new InsufficientStockException(
					"Sản phẩm " + CartItemValidator.formatLabel(product) + " vượt quá giới hạn số lượng cho phép.",
					ex);
		}
	}

	private static String resolveQrReference(String qrTransferReference) {
		String normalized = normalizeOptionalText(qrTransferReference);
		return (normalized != null) ? normalized : UUID.randomUUID().toString();
	}

	private static String normalizeOptionalText(String value) {
		return (value == null || value.isBlank()) ? null : value.trim();
	}

}
