package com.oosd.bonsaicare.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import org.salespointframework.catalog.Product;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.salespointframework.order.OrderCompletionFailure;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.dto.CheckoutResult;
import com.oosd.bonsaicare.exception.InsufficientStockException;
import com.oosd.bonsaicare.exception.InvalidCartOperationException;
import com.oosd.bonsaicare.exception.InvalidPaymentException;
import com.oosd.bonsaicare.exception.InvalidVoucherException;
import com.oosd.bonsaicare.exception.PriceChangedException;
import com.oosd.bonsaicare.exception.ProductNotSellableException;
import com.oosd.bonsaicare.exception.ResourceNotFoundException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.service.CheckoutOrderAssembler.ResolvedCartLine;
import com.oosd.bonsaicare.service.payment.PaymentExecutionResult;
import com.oosd.bonsaicare.service.payment.PaymentProcessor;
import com.oosd.bonsaicare.service.payment.PaymentRequest;
import com.oosd.bonsaicare.service.pricing.PriceBreakdown;
import com.oosd.bonsaicare.service.pricing.PriceCalculator;
import com.oosd.bonsaicare.service.pricing.PricingContext;
import com.oosd.bonsaicare.service.pricing.PricingPipelineFactory;

@Service
@PreAuthorize("hasRole('STAFF')")
public class SalesService {

	private static final Logger LOG = LoggerFactory.getLogger(SalesService.class);
	private static final Role ROLE_STAFF = Role.of("STAFF");

	private final BonsaiCatalog catalog;
	private final InventoryService inventoryService;
	private final VoucherService voucherService;
	private final PricingPipelineFactory pricingPipelineFactory;
	private final PaymentProcessor paymentProcessor;
	private final OrderManagement<BonsaiOrder> orderManagement;
	private final BusinessTime businessTime;
	private final CheckoutOrderAssembler orderAssembler;

	@Autowired
	public SalesService(
			BonsaiCatalog catalog,
			InventoryService inventoryService,
			VoucherService voucherService,
			PricingPipelineFactory pricingPipelineFactory,
			PaymentProcessor paymentProcessor,
			OrderManagement<BonsaiOrder> orderManagement,
			BusinessTime businessTime,
			CheckoutOrderAssembler orderAssembler) {
		this.catalog = Objects.requireNonNull(catalog, "BonsaiCatalog không được để trống.");
		this.inventoryService = Objects.requireNonNull(inventoryService, "InventoryService không được để trống.");
		this.voucherService = Objects.requireNonNull(voucherService, "VoucherService không được để trống.");
		this.pricingPipelineFactory = Objects.requireNonNull(
				pricingPipelineFactory,
				"PricingPipelineFactory không được để trống.");
		this.paymentProcessor = Objects.requireNonNull(paymentProcessor, "PaymentProcessor không được để trống.");
		this.orderManagement = Objects.requireNonNull(orderManagement, "OrderManagement không được để trống.");
		this.businessTime = Objects.requireNonNull(businessTime, "BusinessTime không được để trống.");
		this.orderAssembler = Objects.requireNonNull(orderAssembler, "CheckoutOrderAssembler không được để trống.");
	}

	SalesService(
			BonsaiCatalog catalog,
			InventoryService inventoryService,
			VoucherService voucherService,
			PricingPipelineFactory pricingPipelineFactory,
			PaymentProcessor paymentProcessor,
			OrderManagement<BonsaiOrder> orderManagement,
			BusinessTime businessTime) {
		this(
				catalog,
				inventoryService,
				voucherService,
				pricingPipelineFactory,
				paymentProcessor,
				orderManagement,
				businessTime,
				new CheckoutOrderAssembler());
	}

	@PreAuthorize("hasRole('STAFF')")
	@Transactional(rollbackFor = OrderCompletionFailure.class)
	public CheckoutResult checkout(
			Cart cart,
			String appliedVoucherCode,
			PaymentRequest paymentReq,
			String expectedQrRef,
			UserAccount currentUser) {
		requireStaffActor(currentUser);
		requireNonEmptyCart(cart);

		LocalDateTime now = Objects.requireNonNull(businessTime.getTime(), "Thời gian nghiệp vụ không được để trống.");
		LocalDate today = now.toLocalDate();

		List<ResolvedCartLine> resolvedLines = resolveAndValidateCartLines(cart, today);
		rejectIfPricesChanged(cart, resolvedLines);

		long subtotal = computeSubtotal(resolvedLines);
		Voucher validatedVoucher = validateOptionalVoucher(appliedVoucherCode, subtotal, now);
		PriceBreakdown priceBreakdown = calculatePriceBreakdown(validatedVoucher, subtotal, now);

		PaymentRequest serverPaymentRequest = validateCustomerAndPaymentBeforeLock(
				paymentReq,
				expectedQrRef,
				priceBreakdown.payableTotal());

		lockAndVerifyFullOrderStock(resolvedLines);

		PaymentExecutionResult paymentResult = Objects.requireNonNull(
				paymentProcessor.process(serverPaymentRequest),
				"Kết quả thực thi thanh toán không được để trống.");

		BonsaiOrder order = orderAssembler.assembleOrder(
				resolvedLines,
				validatedVoucher,
				priceBreakdown,
				paymentResult,
				currentUser,
				serverPaymentRequest.customerName(),
				serverPaymentRequest.customerPhone());
		BonsaiOrder saved = orderManagement.save(order);
		BonsaiOrder persistedOrder = (saved != null) ? saved : order;

		if (!paymentResult.success()) {
			return cancelOrderInSameTransaction(persistedOrder, paymentResult.failureReason());
		}
		return completeOrder(persistedOrder, now);
	}

	private static void requireStaffActor(UserAccount currentUser) {
		if (currentUser == null
				|| !currentUser.hasRole(ROLE_STAFF)
				|| currentUser.getId() == null
				|| currentUser.getUsername() == null
				|| currentUser.getUsername().isBlank()) {
			throw new AccessDeniedException("Chỉ nhân viên bán hàng (STAFF) mới có quyền xác nhận thanh toán tại quầy.");
		}
	}

	private static void requireNonEmptyCart(Cart cart) {
		if (cart == null || cart.isEmpty()) {
			throw new InvalidCartOperationException("Giỏ hàng đang trống, vui lòng thêm sản phẩm trước khi thanh toán.");
		}
	}

	private List<ResolvedCartLine> resolveAndValidateCartLines(Cart cart, LocalDate today) {
		List<CartItem> snapshotItems = new ArrayList<>();
		for (CartItem item : cart) {
			snapshotItems.add(item);
		}
		if (snapshotItems.isEmpty()) {
			throw new InvalidCartOperationException("Giỏ hàng đang trống, vui lòng thêm sản phẩm trước khi thanh toán.");
		}

		List<ResolvedCartLine> resolvedLines = new ArrayList<>(snapshotItems.size());
		for (CartItem item : snapshotItems) {
			resolvedLines.add(resolveSingleCartLine(item, today));
		}
		return resolvedLines;
	}

	private ResolvedCartLine resolveSingleCartLine(CartItem item, LocalDate today) {
		if (item == null || item.getProduct() == null || item.getProduct().getId() == null) {
			throw new InvalidCartOperationException("Giỏ hàng chứa dòng sản phẩm không hợp lệ.");
		}
		int quantity = extractPositiveQuantity(item.getQuantity());
		Product rawProduct = item.getProduct();
		ProductIdentifier productId = rawProduct.getId();

		BonsaiProduct dbProduct = catalog.findById(productId)
				.orElseThrow(() -> new ProductNotSellableException("Sản phẩm trong giỏ không còn tồn tại trong hệ thống."));
		CartItemValidator.requireSellableForCheckout(dbProduct, today);

		long currentUnitPrice = extractPositiveUnitPrice(dbProduct);
		long expectedLineTotal = safeMultiplyPrice(currentUnitPrice, quantity, dbProduct);
		long cartLineTotal = BonsaiCurrencies.toVndLong(item.getPrice());
		long cartProductUnitPrice = BonsaiCurrencies.toVndLong(rawProduct.getPrice());

		boolean priceChanged = (cartLineTotal != expectedLineTotal) || (cartProductUnitPrice != currentUnitPrice);
		long oldUnitPrice = (cartLineTotal != expectedLineTotal)
				? (cartLineTotal / quantity)
				: cartProductUnitPrice;

		return new ResolvedCartLine(
				productId,
				dbProduct,
				item.getQuantity(),
				quantity,
				oldUnitPrice,
				currentUnitPrice,
				priceChanged);
	}

	private static int extractPositiveQuantity(Quantity rawQuantity) {
		if (rawQuantity == null || rawQuantity.getAmount() == null) {
			throw new InvalidCartOperationException("Số lượng sản phẩm trong giỏ phải là số nguyên lớn hơn 0.");
		}
		int quantity;
		try {
			quantity = rawQuantity.getAmount().intValueExact();
		} catch (ArithmeticException ex) {
			throw new InvalidCartOperationException("Số lượng sản phẩm trong giỏ phải là số nguyên lớn hơn 0.", ex);
		}
		if (quantity <= 0) {
			throw new InvalidCartOperationException("Số lượng sản phẩm trong giỏ phải là số nguyên lớn hơn 0.");
		}
		return quantity;
	}

	private static long extractPositiveUnitPrice(BonsaiProduct product) {
		long unitPrice;
		try {
			unitPrice = product.getPriceVnd();
		} catch (NullPointerException | IllegalArgumentException | ArithmeticException ex) {
			throw new ProductNotSellableException(
					"Sản phẩm " + CartItemValidator.formatLabel(product) + " có đơn giá bán không hợp lệ.",
					ex);
		}
		if (unitPrice <= 0L) {
			throw new ProductNotSellableException(
					"Sản phẩm " + CartItemValidator.formatLabel(product) + " có đơn giá bán không hợp lệ.");
		}
		return unitPrice;
	}

	private static long safeMultiplyPrice(long unitPrice, int quantity, BonsaiProduct product) {
		try {
			return Math.multiplyExact(unitPrice, quantity);
		} catch (ArithmeticException ex) {
			throw new InvalidCartOperationException(
					"Thành tiền của sản phẩm " + CartItemValidator.formatLabel(product) + " vượt quá giới hạn cho phép.",
					ex);
		}
	}

	private void rejectIfPricesChanged(Cart cart, List<ResolvedCartLine> resolvedLines) {
		List<String> changedDescriptions = new ArrayList<>();
		for (ResolvedCartLine line : resolvedLines) {
			if (line.priceChanged()) {
				changedDescriptions.add(CartItemValidator.formatLabel(line.product())
						+ " (" + BonsaiCurrencies.formatVnd(line.cartUnitPrice())
						+ " → " + BonsaiCurrencies.formatVnd(line.currentUnitPrice()) + ")");
			}
		}
		if (changedDescriptions.isEmpty()) {
			return;
		}

		cart.clear();
		for (ResolvedCartLine line : resolvedLines) {
			cart.addOrUpdateItem(line.product(), line.quantityObj());
		}

		String details = String.join("; ", changedDescriptions);
		LOG.warn("Phát hiện biến động giá khi chốt đơn, yêu cầu xác nhận lại: {}", details);
		throw new PriceChangedException(
				"Giá bán đã thay đổi cho các sản phẩm: " + details
						+ ". Giỏ hàng đã được cập nhật giá mới, vui lòng kiểm tra và xác nhận lại.");
	}

	private static long computeSubtotal(List<ResolvedCartLine> resolvedLines) {
		long subtotal = 0L;
		for (ResolvedCartLine line : resolvedLines) {
			long lineTotal = safeMultiplyPrice(line.currentUnitPrice(), line.quantity(), line.product());
			try {
				subtotal = Math.addExact(subtotal, lineTotal);
			} catch (ArithmeticException ex) {
				throw new InvalidCartOperationException("Tổng tạm tính đơn hàng vượt quá giới hạn cho phép.", ex);
			}
		}
		return subtotal;
	}

	private Voucher validateOptionalVoucher(String appliedVoucherCode, long subtotal, LocalDateTime now) {
		String normalizedCode = ServiceFormatters.normalizeOptionalText(appliedVoucherCode);
		if (normalizedCode == null) {
			return null;
		}
		return voucherService.validateAndGet(normalizedCode, subtotal, now);
	}

	private PriceBreakdown calculatePriceBreakdown(Voucher validatedVoucher, long subtotal, LocalDateTime now) {
		PriceCalculator calculator = pricingPipelineFactory.buildCalculator(validatedVoucher);
		return Objects.requireNonNull(
				calculator.calculate(new PricingContext(subtotal, now)),
				"Kết quả tính giá không được để trống.");
	}

	private PaymentRequest validateCustomerAndPaymentBeforeLock(
			PaymentRequest paymentReq,
			String expectedQrRef,
			long payableTotal) {
		PaymentRequest serverPaymentRequest = orderAssembler.prepareServerPaymentRequest(
				paymentReq,
				expectedQrRef,
				payableTotal);
		paymentProcessor.validate(serverPaymentRequest);
		return serverPaymentRequest;
	}

	private void lockAndVerifyFullOrderStock(List<ResolvedCartLine> resolvedLines) {
		List<ResolvedCartLine> sortedLines = new ArrayList<>(resolvedLines);
		sortedLines.sort(Comparator.comparing(line -> line.productId().toString()));

		List<String> shortages = new ArrayList<>();
		for (ResolvedCartLine line : sortedLines) {
			int availableStock = acquireAvailableStock(line.productId());
			if (availableStock < line.quantity()) {
				shortages.add(CartItemValidator.formatLabel(line.product())
						+ " (hiện còn " + availableStock + " / đặt " + line.quantity() + ")");
			}
		}

		if (!shortages.isEmpty()) {
			String shortageDetails = String.join("; ", shortages);
			LOG.warn("Thiếu tồn kho khi chốt đơn: {}", shortageDetails);
			throw new InsufficientStockException(
					"Tồn kho không đủ cho các sản phẩm: " + shortageDetails
							+ ". Vui lòng điều chỉnh lại giỏ hàng.");
		}
	}

	private int acquireAvailableStock(ProductIdentifier productId) {
		UniqueInventoryItem lockedItem;
		try {
			lockedItem = inventoryService.acquirePessimisticLock(productId);
		} catch (ResourceNotFoundException ex) {
			return 0;
		}
		if (lockedItem == null || lockedItem.getQuantity() == null || lockedItem.getQuantity().getAmount() == null) {
			return 0;
		}
		return lockedItem.getQuantity().getAmount().intValueExact();
	}

	private CheckoutResult cancelOrderInSameTransaction(BonsaiOrder persistedOrder, String failureReason) {
		persistedOrder.recordCancelReason(failureReason);
		orderManagement.cancelOrder(persistedOrder, failureReason);
		LOG.info(
				"Đơn hàng mô phỏng thanh toán thất bại (CANCELED): orderCode={}, paymentMethodType={}, "
						+ "paymentStatus={}, payableTotal={}",
				persistedOrder.getOrderCode(),
				persistedOrder.getPaymentMethodTypeCode(),
				persistedOrder.getPaymentStatusCode(),
				persistedOrder.getPayableTotal());
		return CheckoutResult.paymentFailed(persistedOrder, failureReason);
	}

	private CheckoutResult completeOrder(BonsaiOrder persistedOrder, LocalDateTime now) {
		orderManagement.payOrder(persistedOrder);
		persistedOrder.markCompletedAt(now);
		try {
			orderManagement.completeOrder(persistedOrder);
		} catch (OrderCompletionFailure ex) {
			LOG.warn("Thiếu tồn kho khi hoàn tất đơn hàng: orderCode={}", persistedOrder.getOrderCode());
			throw new InsufficientStockException(
					"Tồn kho đã thay đổi trong lúc hoàn tất đơn hàng. Vui lòng kiểm tra lại giỏ hàng.",
					ex);
		}
		LOG.info(
				"Chốt đơn hàng thành công (COMPLETED): orderCode={}, paymentMethodType={}, "
						+ "paymentStatus={}, payableTotal={}",
				persistedOrder.getOrderCode(),
				persistedOrder.getPaymentMethodTypeCode(),
				persistedOrder.getPaymentStatusCode(),
				persistedOrder.getPayableTotal());
		return CheckoutResult.completed(persistedOrder);
	}

}
