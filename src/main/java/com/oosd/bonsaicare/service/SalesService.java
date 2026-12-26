package com.oosd.bonsaicare.service;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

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
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.service.payment.PaymentExecutionResult;
import com.oosd.bonsaicare.service.payment.PaymentProcessor;
import com.oosd.bonsaicare.service.payment.PaymentRequest;
import com.oosd.bonsaicare.service.pricing.AppliedDiscount;
import com.oosd.bonsaicare.service.pricing.PriceBreakdown;
import com.oosd.bonsaicare.service.pricing.PriceCalculator;
import com.oosd.bonsaicare.service.pricing.PricingContext;
import com.oosd.bonsaicare.service.pricing.PricingPipelineFactory;

/**
 * Dịch vụ điều phối giao dịch chốt đơn bán hàng tại quầy nguyên tử trong một {@code @Transactional} duy nhất
 * ({@code US-12}, {@code TASK-64}, {@code UC-SAL-01}, {@code FR-09..11}, {@code D9}, {@code D10}, {@code D12},
 * {@code D18}, {@code ADR-07}, {@code ADR-08}).
 *
 * <p>Bảo toàn các bất biến trọng yếu:
 * <ul>
 *   <li>Xác thực vai trò {@code STAFF}, dữ liệu giỏ, giá DB, voucher, khách vãng lai và thanh toán
 *       <strong>trước khi</strong> khóa tồn kho ({@code PAY-BR04}, {@code D10}).</li>
 *   <li>Khóa bi quan {@code PESSIMISTIC_WRITE} theo {@code productId} tăng dần để chống deadlock
 *       và chống bán vượt đồng thời ({@code BR-06}, {@code D12}).</li>
 *   <li>Không sử dụng {@code Propagation.REQUIRES_NEW}: nhánh mô phỏng thanh toán thất bại gọi
 *       {@code orderManagement.cancelOrder(...)} trong cùng giao dịch để lưu đơn {@code CANCELED}
 *       với tồn kho ròng {@code = 0} ({@code D9}, {@code ADR-07}).</li>
 *   <li>Không ghi log số thẻ đầy đủ, {@code CVV}, tên hay số điện thoại người mua ({@code NFR-02}, {@code PAY-BR03}).</li>
 * </ul>
 */
@Service
@PreAuthorize("hasRole('STAFF')")
public class SalesService {

	private static final Logger LOG = LoggerFactory.getLogger(SalesService.class);
	private static final Role ROLE_STAFF = Role.of("STAFF");
	private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final Locale VI_LOCALE = Locale.forLanguageTag("vi-VN");
	private static final Pattern CUSTOMER_PHONE_PATTERN = Pattern.compile("^0[0-9]{9,10}$");
	private static final int MAX_CUSTOMER_NAME_LENGTH = 100;
	private static final int MAX_DISCOUNTS_SUMMARY_LENGTH = 500;

	private final BonsaiCatalog catalog;
	private final InventoryService inventoryService;
	private final VoucherService voucherService;
	private final PricingPipelineFactory pricingPipelineFactory;
	private final PaymentProcessor paymentProcessor;
	private final OrderManagement<BonsaiOrder> orderManagement;
	private final BusinessTime businessTime;

	/**
	 * Khởi tạo {@link SalesService} với đầy đủ thành phần điều phối qua constructor injection.
	 *
	 * @param catalog kho danh mục sản phẩm {@link BonsaiCatalog}
	 * @param inventoryService dịch vụ tồn kho cung cấp khóa {@code PESSIMISTIC_WRITE}
	 * @param voucherService dịch vụ xác thực mã voucher ({@code EX-05})
	 * @param pricingPipelineFactory factory dựng chuỗi Decorator tính giá ({@code D8})
	 * @param paymentProcessor bộ điều phối thanh toán Strategy ({@code D18})
	 * @param orderManagement quản lý đơn hàng trực tiếp của Salespoint ({@code D12})
	 * @param businessTime nguồn thời gian nghiệp vụ chuẩn {@code UTC+7} ({@code D13})
	 */
	public SalesService(
			BonsaiCatalog catalog,
			InventoryService inventoryService,
			VoucherService voucherService,
			PricingPipelineFactory pricingPipelineFactory,
			PaymentProcessor paymentProcessor,
			OrderManagement<BonsaiOrder> orderManagement,
			BusinessTime businessTime) {
		this.catalog = Objects.requireNonNull(catalog, "BonsaiCatalog không được để trống.");
		this.inventoryService = Objects.requireNonNull(inventoryService, "InventoryService không được để trống.");
		this.voucherService = Objects.requireNonNull(voucherService, "VoucherService không được để trống.");
		this.pricingPipelineFactory = Objects.requireNonNull(
				pricingPipelineFactory,
				"PricingPipelineFactory không được để trống.");
		this.paymentProcessor = Objects.requireNonNull(paymentProcessor, "PaymentProcessor không được để trống.");
		this.orderManagement = Objects.requireNonNull(orderManagement, "OrderManagement không được để trống.");
		this.businessTime = Objects.requireNonNull(businessTime, "BusinessTime không được để trống.");
	}

	/**
	 * Điều phối toàn bộ quy trình chốt đơn tại quầy trong một giao dịch nguyên tử duy nhất.
	 *
	 * <p>Hợp đồng hậu điều kiện (DbC):
	 * <ul>
	 *   <li>Thành công ({@code simulateSuccess == true}): lưu đơn {@code COMPLETED} ({@code PAID}) kèm bản chụp
	 *       bất biến và trừ tồn đúng 1 lần; không tự xóa {@code cart} để tầng Controller chỉ dọn phiên sau khi
	 *       giao dịch commit thành công ({@code TASK-65}).</li>
	 *   <li>Mô phỏng thất bại ({@code simulateSuccess == false}): hủy đơn qua {@code cancelOrder} trong cùng
	 *       giao dịch để lưu {@code CANCELED} ({@code FAILED}) với tồn kho ròng {@code = 0} ({@code D9}).</li>
	 *   <li>Vi phạm điều kiện kiểm tra, đổi giá, thanh toán hoặc thiếu tồn: ném ngoại lệ nghiệp vụ để rollback
	 *       toàn bộ giao dịch ({@code 0} đơn lưu, {@code 0} trừ tồn).</li>
	 * </ul>
	 *
	 * @param cart giỏ hàng phiên làm việc hiện tại
	 * @param appliedVoucherCode mã voucher đang gắn trong phiên (có thể {@code null} hoặc rỗng)
	 * @param paymentReq dữ liệu thanh toán và thông tin khách vãng lai tùy chọn từ biểu mẫu
	 * @param expectedQrRef mã tham chiếu phiên QR do máy chủ giữ trong phiên làm việc (có thể {@code null})
	 * @param currentUser tài khoản nhân viên bán hàng đang đăng nhập ({@code @LoggedIn})
	 * @return {@link CheckoutResult} ở trạng thái hoàn tất hoặc thanh toán mô phỏng thất bại
	 * @throws AccessDeniedException nếu người dùng thiếu vai trò {@code STAFF} hoặc không hợp lệ
	 * @throws InvalidCartOperationException nếu giỏ trống hoặc dòng hàng có số lượng không nguyên dương
	 * @throws ProductNotSellableException nếu sản phẩm không tồn tại, ngừng kinh doanh, thiếu hạn hoặc hết hạn
	 * @throws PriceChangedException nếu giá DB đã đổi so với giá chụp trong giỏ ({@code 409}, đã cập nhật lại giỏ)
	 * @throws InvalidVoucherException nếu mã voucher không còn hợp lệ tại thời điểm chốt đơn ({@code 400})
	 * @throws InvalidPaymentException nếu thông tin khách vãng lai hoặc thanh toán không hợp lệ ({@code 400})
	 * @throws InsufficientStockException nếu bất kỳ mặt hàng nào thiếu tồn kho ({@code 409})
	 */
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

		BonsaiOrder order = buildBonsaiOrder(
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
		validateSellableProduct(dbProduct, today);

		long currentUnitPrice = extractPositiveUnitPrice(dbProduct);
		long expectedLineTotal = safeMultiplyPrice(currentUnitPrice, quantity, dbProduct);
		long cartLineTotal = BonsaiCurrencies.toVndLong(item.getPrice());
		long cartProductUnitPrice = BonsaiCurrencies.toVndLong(rawProduct.getPrice());

		// So sánh cả tổng tiền bất biến trên CartItem lẫn đơn giá trên tham chiếu Product để bắt đúng đổi giá
		// ngay cả khi thực thể Product bị cập nhật tại chỗ trong cùng bộ nhớ.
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

	private static void validateSellableProduct(BonsaiProduct product, LocalDate today) {
		if (product.getBusinessStatus() != ProductStatus.ACTIVE) {
			throw new ProductNotSellableException(
					"Sản phẩm " + formatProductLabel(product) + " đã ngừng kinh doanh, không thể thanh toán.");
		}
		if (product.getCategory().requiresExpiryDate() && product.getExpiryDate() == null) {
			throw new ProductNotSellableException(
					"Sản phẩm " + formatProductLabel(product) + " thiếu hạn sử dụng hợp lệ.");
		}
		if (product.isExpiredOn(today)) {
			throw new ProductNotSellableException(
					"Sản phẩm " + formatProductLabel(product) + " đã hết hạn sử dụng ("
							+ product.getExpiryDate().format(DATE_FORMATTER) + "), không thể thanh toán.");
		}
	}

	private static long extractPositiveUnitPrice(BonsaiProduct product) {
		long unitPrice;
		try {
			unitPrice = product.getPriceVnd();
		} catch (NullPointerException | IllegalArgumentException | ArithmeticException ex) {
			throw new ProductNotSellableException(
					"Sản phẩm " + formatProductLabel(product) + " có đơn giá bán không hợp lệ.",
					ex);
		}
		if (unitPrice <= 0L) {
			throw new ProductNotSellableException(
					"Sản phẩm " + formatProductLabel(product) + " có đơn giá bán không hợp lệ.");
		}
		return unitPrice;
	}

	private static long safeMultiplyPrice(long unitPrice, int quantity, BonsaiProduct product) {
		try {
			return Math.multiplyExact(unitPrice, quantity);
		} catch (ArithmeticException ex) {
			throw new InvalidCartOperationException(
					"Thành tiền của sản phẩm " + formatProductLabel(product) + " vượt quá giới hạn cho phép.",
					ex);
		}
	}

	private void rejectIfPricesChanged(Cart cart, List<ResolvedCartLine> resolvedLines) {
		List<String> changedDescriptions = new ArrayList<>();
		for (ResolvedCartLine line : resolvedLines) {
			if (line.priceChanged()) {
				changedDescriptions.add(formatProductLabel(line.product())
						+ " (" + formatVnd(line.cartUnitPrice())
						+ " → " + formatVnd(line.currentUnitPrice()) + ")");
			}
		}
		if (changedDescriptions.isEmpty()) {
			return;
		}

		// Phải xóa và nạp lại toàn bộ giỏ bằng thực thể DB mới vì CartItem.add(...) của Salespoint
		// giữ nguyên tham chiếu Product và đơn giá cũ khi cộng dồn.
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
		String normalizedCode = normalizeOptionalText(appliedVoucherCode);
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
		if (paymentReq == null) {
			throw new InvalidPaymentException("Dữ liệu thanh toán không được để trống.");
		}
		String normalizedCustomerName = normalizeAndValidateCustomerName(paymentReq.customerName());
		String normalizedCustomerPhone = normalizeAndValidateCustomerPhone(paymentReq.customerPhone());
		String normalizedExpectedQrRef = normalizeOptionalText(expectedQrRef);

		if (paymentReq.methodType() == PaymentMethodType.BANK_TRANSFER_QR && normalizedExpectedQrRef == null) {
			throw new InvalidPaymentException(
					"transferReference",
					"Phiên thanh toán chuyển khoản QR không hợp lệ. Vui lòng tải lại giỏ hàng.");
		}

		// Ghi đè tổng tiền và mã phiên QR bằng giá trị nguồn trên máy chủ trước khi kiểm tra/thực thi (BR-04, PAY-BR02).
		PaymentRequest serverPaymentRequest = paymentReq.withServerContext(
				BonsaiCurrencies.vnd(payableTotal),
				normalizedExpectedQrRef,
				normalizedCustomerName,
				normalizedCustomerPhone);
		paymentProcessor.validate(serverPaymentRequest);
		return serverPaymentRequest;
	}

	private static String normalizeAndValidateCustomerName(String rawName) {
		String normalized = normalizeOptionalText(rawName);
		if (normalized != null && normalized.length() > MAX_CUSTOMER_NAME_LENGTH) {
			throw new InvalidPaymentException("customerName", "Tên khách hàng tối đa 100 ký tự.");
		}
		return normalized;
	}

	private static String normalizeAndValidateCustomerPhone(String rawPhone) {
		String normalized = normalizeOptionalText(rawPhone);
		if (normalized != null && !CUSTOMER_PHONE_PATTERN.matcher(normalized).matches()) {
			throw new InvalidPaymentException(
					"customerPhone",
					"Số điện thoại khách hàng phải gồm 10 hoặc 11 chữ số và bắt đầu bằng 0.");
		}
		return normalized;
	}

	private void lockAndVerifyFullOrderStock(List<ResolvedCartLine> resolvedLines) {
		// Sắp xếp cố định theo productId tăng dần để phá điều kiện chờ vòng tròn giữa các giao dịch đồng thời (D12).
		List<ResolvedCartLine> sortedLines = new ArrayList<>(resolvedLines);
		sortedLines.sort(Comparator.comparing(line -> line.productId().toString()));

		List<String> shortages = new ArrayList<>();
		for (ResolvedCartLine line : sortedLines) {
			int availableStock = acquireAvailableStock(line.productId());
			if (availableStock < line.quantity()) {
				shortages.add(formatProductLabel(line.product())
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

	private static BonsaiOrder buildBonsaiOrder(
			List<ResolvedCartLine> resolvedLines,
			Voucher validatedVoucher,
			PriceBreakdown priceBreakdown,
			PaymentExecutionResult paymentResult,
			UserAccount currentUser,
			String normalizedCustomerName,
			String normalizedCustomerPhone) {
		String orderCode = UUID.randomUUID().toString();
		String appliedVoucherCodeValue = (validatedVoucher != null) ? validatedVoucher.getCode() : null;
		String appliedVoucherSnapshot = (validatedVoucher != null) ? formatVoucherSnapshot(validatedVoucher) : null;
		String appliedDiscountsSummary = formatDiscountsSummary(priceBreakdown.discounts());

		BonsaiOrder order = new BonsaiOrder(
				orderCode,
				currentUser.getId(),
				currentUser.getUsername(),
				normalizedCustomerName,
				normalizedCustomerPhone,
				paymentResult.paymentMethod(),
				paymentResult.paymentStatus(),
				paymentResult.paymentReference(),
				paymentResult.paymentDetailsSnapshot(),
				priceBreakdown.subtotalAmount(),
				appliedVoucherCodeValue,
				appliedVoucherSnapshot,
				priceBreakdown.totalDiscountAmount(),
				appliedDiscountsSummary);

		for (ResolvedCartLine line : resolvedLines) {
			order.addOrderLine(line.product(), line.quantityObj());
			order.addItemSnapshot(OrderItemSnapshot.fromProduct(line.product(), line.quantity()));
		}

		// Bỏ qua mọi dòng giảm giá <= 0 VND theo quy tắc D8.
		for (AppliedDiscount discount : priceBreakdown.discounts()) {
			if (discount.amount() > 0L) {
				order.addChargeLine(BonsaiCurrencies.vnd(-discount.amount()), discount.label());
			}
		}
		return order;
	}

	private CheckoutResult cancelOrderInSameTransaction(BonsaiOrder persistedOrder, String failureReason) {
		// Giữ nguyên trong cùng transaction (cấm REQUIRES_NEW để tránh self-deadlock với khóa PESSIMISTIC_WRITE):
		// Salespoint 11.0.0 phát OrderCompleted rồi OrderCanceled ngay lập tức nên tồn kho ròng = 0 (D9).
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

	private static String formatVoucherSnapshot(Voucher voucher) {
		// Định dạng pipe tương thích trực tiếp với OrderVoucherSnapshotEvaluator:
		// code|DISCOUNT_TYPE|discountValue|maxDiscountAmountOrEmpty|minOrderAmount
		String maxDiscount = (voucher.getMaxDiscountAmount() != null)
				? String.valueOf(voucher.getMaxDiscountAmount())
				: "";
		return voucher.getCode()
				+ "|" + voucher.getDiscountType().name()
				+ "|" + voucher.getDiscountValue()
				+ "|" + maxDiscount
				+ "|" + voucher.getMinOrderAmount();
	}

	private static String formatDiscountsSummary(List<AppliedDiscount> discounts) {
		if (discounts == null || discounts.isEmpty()) {
			return null;
		}
		List<String> parts = new ArrayList<>(discounts.size());
		for (AppliedDiscount discount : discounts) {
			if (discount.amount() > 0L) {
				parts.add(discount.label() + ": -" + formatVnd(discount.amount()));
			}
		}
		if (parts.isEmpty()) {
			return null;
		}
		String summary = String.join("; ", parts);
		if (summary.length() > MAX_DISCOUNTS_SUMMARY_LENGTH) {
			return summary.substring(0, MAX_DISCOUNTS_SUMMARY_LENGTH - 3) + "...";
		}
		return summary;
	}

	private static String formatProductLabel(BonsaiProduct product) {
		return "[" + product.getProductCode() + " – " + product.getName() + "]";
	}

	private static String formatVnd(long amount) {
		NumberFormat formatter = NumberFormat.getIntegerInstance(VI_LOCALE);
		formatter.setGroupingUsed(true);
		return formatter.format(amount) + " đ";
	}

	private static String normalizeOptionalText(String value) {
		return (value == null || value.isBlank()) ? null : value.trim();
	}

	private record ResolvedCartLine(
			ProductIdentifier productId,
			BonsaiProduct product,
			Quantity quantityObj,
			int quantity,
			long cartUnitPrice,
			long currentUnitPrice,
			boolean priceChanged) {
	}

}
