package com.oosd.bonsaicare.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.ChargeLine;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.util.Streamable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.dto.OrderDetailView;
import com.oosd.bonsaicare.dto.OrderDetailView.DiscountLine;
import com.oosd.bonsaicare.dto.OrderDetailView.LineItem;
import com.oosd.bonsaicare.dto.OrderDetailView.PaymentDetailRow;
import com.oosd.bonsaicare.dto.OrderSummaryView;
import com.oosd.bonsaicare.exception.OrderNotFoundException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.VoucherRepository;

/**
 * Dịch vụ truy vấn chỉ đọc lịch sử và chi tiết đơn hàng (FR-12, UC-ORD-01, A-07).
 * Tận dụng trực tiếp {@link OrderManagement} của Salespoint 11.0.0 và ánh xạ toàn bộ dữ liệu sang DTO bất biến
 * trong giao dịch {@code readOnly} để tuân thủ {@code spring.jpa.open-in-view=false}.
 */
@Service
@PreAuthorize("hasAnyRole('MANAGER','STAFF')")
@Transactional(readOnly = true)
public class OrderQueryService {

	private static final Role ROLE_MANAGER = Role.of("MANAGER");
	private static final Role ROLE_STAFF = Role.of("STAFF");
	private static final Role ROLE_LEGACY_CUSTOMER = Role.of("CUSTOMER");
	private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
	private static final int DEFAULT_PAGE_SIZE = 20;
	private static final String SORT_PROPERTY_DATE_CREATED = "dateCreated";
	private static final String SORT_PROPERTY_CREATED_AT = "createdAt";
	private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, SORT_PROPERTY_DATE_CREATED);
	private static final Comparator<BonsaiOrder> ORDER_LIST_COMPARATOR = Comparator
			.comparing(OrderQueryService::resolveCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
			.thenComparing(BonsaiOrder::getOrderCode, Comparator.nullsLast(Comparator.reverseOrder()))
			.thenComparing(
					order -> order.getId() != null ? order.getId().toString() : null,
					Comparator.nullsLast(Comparator.reverseOrder()));

	private final OrderManagement<BonsaiOrder> orderManagement;
	private final BonsaiCatalog bonsaiCatalog;
	private final VoucherRepository voucherRepository;
	private final UserAccountManagement userAccountManagement;

	public OrderQueryService(
			OrderManagement<BonsaiOrder> orderManagement,
			BonsaiCatalog bonsaiCatalog,
			VoucherRepository voucherRepository,
			UserAccountManagement userAccountManagement) {
		this.orderManagement = orderManagement;
		this.bonsaiCatalog = bonsaiCatalog;
		this.voucherRepository = voucherRepository;
		this.userAccountManagement = userAccountManagement;
	}

	/**
	 * Tra cứu, tìm kiếm, lọc và phân trang danh sách lịch sử đơn hàng theo phạm vi vai trò
	 * (US-13, FR-12.1, FR-12.2, A-07, GAP-03, D12).
	 * Sử dụng trực tiếp {@link OrderManagement} của Salespoint và ánh xạ sang {@link OrderSummaryView}
	 * chỉ với cột scalar trên bảng {@code ORDERS} để an toàn khi {@code open-in-view=false}.
	 *
	 * @param currentUser tài khoản đang đăng nhập
	 * @param status chuỗi trạng thái lọc tùy chọn ({@code COMPLETED} hoặc {@code CANCELED}; giá trị khác được bỏ qua)
	 * @param keyword từ khóa tìm kiếm tùy chọn ({@code orderCode}; {@code MANAGER} tìm thêm
	 *     {@code creatorUsernameSnapshot})
	 * @param pageable thông tin phân trang và sắp xếp (mặc định trang 0, cỡ 20, {@code dateCreated DESC})
	 * @return trang {@link OrderSummaryView} trong đúng phạm vi quyền của {@code currentUser}
	 * @throws AccessDeniedException nếu {@code currentUser} là {@code null} hoặc không có vai trò nội bộ
	 */
	public Page<OrderSummaryView> findOrders(
			UserAccount currentUser,
			String status,
			String keyword,
			Pageable pageable) {
		if (currentUser == null) {
			throw new AccessDeniedException("Bạn cần đăng nhập để xem lịch sử đơn hàng.");
		}
		boolean isManager = currentUser.hasRole(ROLE_MANAGER);
		boolean isStaff = currentUser.hasRole(ROLE_STAFF);
		if (!isManager && !isStaff) {
			throw new AccessDeniedException("Bạn không có quyền xem lịch sử đơn hàng.");
		}

		OrderStatus parsedStatus = parseOrderStatus(status);
		String normalizedKeyword = normalizeKeyword(keyword);
		Pageable effectivePageable = normalizePageable(pageable);

		if (isManager) {
			return findOrdersForManager(parsedStatus, normalizedKeyword, effectivePageable);
		}
		return findOrdersForStaff(currentUser, parsedStatus, normalizedKeyword, effectivePageable);
	}

	/**
	 * Tra cứu chi tiết đơn hàng theo quyền sở hữu (A-07, D18).
	 * {@code MANAGER} (gồm {@code MANAGER + STAFF}) xem mọi đơn. {@code STAFF} thuần
	 * chỉ xem đơn do chính mình lập (khác chủ ném {@link AccessDeniedException} 403, không tồn tại ném
	 * {@link OrderNotFoundException} 404).
	 */
	public OrderDetailView getOrderDetail(String rawOrderId, UserAccount currentUser) {
		if (currentUser == null) {
			throw new AccessDeniedException("Bạn cần đăng nhập để xem chi tiết đơn hàng.");
		}
		OrderIdentifier orderId = parseOrderIdentifier(rawOrderId);
		BonsaiOrder order = orderManagement.get(orderId)
				.orElseThrow(() -> new OrderNotFoundException("Không tìm thấy đơn hàng yêu cầu."));

		boolean isManager = currentUser.hasRole(ROLE_MANAGER);
		boolean isStaffOwner = currentUser.hasRole(ROLE_STAFF)
				&& currentUser.getId() != null
				&& currentUser.getId().equals(order.getUserAccountIdentifier());

		if (!isManager && !isStaffOwner) {
			throw new AccessDeniedException("Bạn không có quyền xem đơn hàng này.");
		}

		List<LineItem> lineItems = mapLineItems(order);
		List<DiscountLine> discountLines = mapDiscountLines(order);
		List<PaymentDetailRow> paymentRows = OrderPaymentSnapshotFormatter.formatPaymentRows(order);

		boolean voucherChangedOrInactive = evaluateVoucherChange(order);
		String promotionFootnote = OrderVoucherSnapshotEvaluator.buildPromotionFootnote(
				order.getAppliedVoucherCode(),
				order.getAppliedVoucherSnapshot(),
				order.getAppliedDiscountsSummary());

		LocalDateTime createdAt = order.getDateCreated() != null ? order.getDateCreated() : order.getCompletedAt();
		String createdAtFormatted = createdAt != null ? createdAt.format(DATE_TIME_FORMAT) : "";

		OrderStatus status = order.getOrderStatus();
		boolean canReturnToCart = status == OrderStatus.CANCELED && isStaffOwner;

		return new OrderDetailView(
				orderId.toString(),
				order.getOrderCode(),
				status,
				resolveOrderStatusLabel(status),
				createdAt,
				createdAtFormatted,
				order.getCreatorUsernameSnapshot(),
				resolveCreatorRoleLabel(order),
				order.getCustomerName(),
				order.getCustomerPhone(),
				order.getCancelReason(),
				lineItems,
				order.getPaymentMethodType(),
				OrderPaymentSnapshotFormatter.paymentMethodLabel(order),
				order.getPaymentStatus(),
				OrderPaymentSnapshotFormatter.paymentStatusLabel(order.getPaymentStatusCode()),
				order.getPaymentReference(),
				paymentRows,
				order.getSubtotalAmount(),
				discountLines,
				order.getTotalDiscountAmount(),
				order.getPayableTotal(),
				order.getAppliedVoucherCode(),
				order.getAppliedVoucherSnapshot(),
				promotionFootnote,
				voucherChangedOrInactive,
				isManager,
				canReturnToCart);
	}

	private Page<OrderSummaryView> findOrdersForManager(
			OrderStatus parsedStatus,
			String normalizedKeyword,
			Pageable effectivePageable) {
		if (parsedStatus == null && normalizedKeyword == null) {
			Page<BonsaiOrder> orders = orderManagement.findAll(effectivePageable);
			return orders == null ? Page.empty(effectivePageable) : orders.map(this::toSummaryView);
		}

		if (parsedStatus != null) {
			List<BonsaiOrder> matched = streamOf(orderManagement.findBy(parsedStatus))
					.filter(order -> order.getOrderStatus() == parsedStatus)
					.filter(order -> matchesKeyword(order, normalizedKeyword, true))
					.toList();
			return toPage(matched, effectivePageable);
		}

		// Tránh lọc keyword trên từng trang lẻ của findAll vì sẽ bỏ sót kết quả ở trang sau và làm sai totalElements.
		List<BonsaiOrder> candidates = new ArrayList<>();
		Set<OrderIdentifier> seenIds = new HashSet<>();
		appendOrdersByStatus(candidates, seenIds, orderManagement.findBy(OrderStatus.COMPLETED), OrderStatus.COMPLETED);
		appendOrdersByStatus(candidates, seenIds, orderManagement.findBy(OrderStatus.CANCELED), OrderStatus.CANCELED);
		List<BonsaiOrder> matched = candidates.stream()
				.filter(order -> matchesKeyword(order, normalizedKeyword, true))
				.toList();
		return toPage(matched, effectivePageable);
	}

	private Page<OrderSummaryView> findOrdersForStaff(
			UserAccount currentUser,
			OrderStatus parsedStatus,
			String normalizedKeyword,
			Pageable effectivePageable) {
		// Luôn giới hạn truy vấn theo currentUser (A-07) để cô lập hoàn toàn dữ liệu và totalElements của STAFF thuần.
		List<BonsaiOrder> matched = streamOf(orderManagement.findBy(currentUser))
				.filter(order -> matchesVisibleStatus(order.getOrderStatus(), parsedStatus))
				.filter(order -> matchesKeyword(order, normalizedKeyword, false))
				.toList();
		return toPage(matched, effectivePageable);
	}

	private static OrderStatus parseOrderStatus(String rawStatus) {
		if (rawStatus == null || rawStatus.isBlank()) {
			return null;
		}
		String normalized = rawStatus.trim().toUpperCase(Locale.ROOT);
		if ("COMPLETED".equals(normalized)) {
			return OrderStatus.COMPLETED;
		}
		if ("CANCELED".equals(normalized)) {
			return OrderStatus.CANCELED;
		}
		return null;
	}

	private static String normalizeKeyword(String rawKeyword) {
		if (rawKeyword == null || rawKeyword.isBlank()) {
			return null;
		}
		return rawKeyword.trim().toLowerCase(Locale.ROOT);
	}

	private static Pageable normalizePageable(Pageable pageable) {
		if (pageable == null || pageable.isUnpaged()) {
			return PageRequest.of(0, DEFAULT_PAGE_SIZE, DEFAULT_SORT);
		}
		int pageNumber = Math.max(0, pageable.getPageNumber());
		int pageSize = pageable.getPageSize() > 0 ? pageable.getPageSize() : DEFAULT_PAGE_SIZE;
		Sort sort = normalizeSort(pageable.getSort());
		return PageRequest.of(pageNumber, pageSize, sort);
	}

	private static Sort normalizeSort(Sort sort) {
		if (sort == null || sort.isUnsorted()) {
			return DEFAULT_SORT;
		}
		// Thực thể Order của Salespoint dùng thuộc tính JPA "dateCreated", quy đổi từ "createdAt" nếu caller truyền vào.
		List<Sort.Order> orders = sort.stream()
				.map(sortOrder -> SORT_PROPERTY_CREATED_AT.equalsIgnoreCase(sortOrder.getProperty())
						? sortOrder.withProperty(SORT_PROPERTY_DATE_CREATED)
						: sortOrder)
				.toList();
		return orders.isEmpty() ? DEFAULT_SORT : Sort.by(orders);
	}

	private static boolean matchesVisibleStatus(OrderStatus actualStatus, OrderStatus requestedStatus) {
		if (requestedStatus != null) {
			return actualStatus == requestedStatus;
		}
		return actualStatus == OrderStatus.COMPLETED || actualStatus == OrderStatus.CANCELED;
	}

	private static boolean matchesKeyword(BonsaiOrder order, String normalizedKeyword, boolean allowCreatorMatch) {
		if (normalizedKeyword == null) {
			return true;
		}
		if (containsIgnoreCase(order.getOrderCode(), normalizedKeyword)) {
			return true;
		}
		return allowCreatorMatch && containsIgnoreCase(order.getCreatorUsernameSnapshot(), normalizedKeyword);
	}

	private static boolean containsIgnoreCase(String value, String loweredKeyword) {
		return value != null && value.toLowerCase(Locale.ROOT).contains(loweredKeyword);
	}

	private static Stream<BonsaiOrder> streamOf(Streamable<BonsaiOrder> orders) {
		return orders == null ? Stream.empty() : orders.stream().filter(Objects::nonNull);
	}

	private static void appendOrdersByStatus(
			List<BonsaiOrder> target,
			Set<OrderIdentifier> seenIds,
			Streamable<BonsaiOrder> source,
			OrderStatus expectedStatus) {
		streamOf(source)
				.filter(order -> order.getOrderStatus() == expectedStatus)
				.filter(order -> order.getId() == null || seenIds.add(order.getId()))
				.forEach(target::add);
	}

	private static LocalDateTime resolveCreatedAt(BonsaiOrder order) {
		return order.getDateCreated() != null ? order.getDateCreated() : order.getCompletedAt();
	}

	private OrderSummaryView toSummaryView(BonsaiOrder order) {
		String orderId = Objects.requireNonNull(order.getId(), "Mã định danh đơn hàng không được để trống").toString();
		// Chỉ đọc cột scalar trên bảng ORDERS; không gọi getItemSnapshots(), getOrderLines(), getChargeLines(), getTotal().
		return new OrderSummaryView(
				orderId,
				order.getOrderCode(),
				resolveCreatedAt(order),
				order.getCreatorUsernameSnapshot(),
				order.getOrderStatus(),
				order.getPaymentMethodType(),
				order.getPaymentStatus(),
				order.getPayableTotal(),
				order.getTotalDiscountAmount(),
				order.getCancelReason());
	}

	private Page<OrderSummaryView> toPage(List<BonsaiOrder> matchedOrders, Pageable pageable) {
		List<BonsaiOrder> sorted = new ArrayList<>(matchedOrders);
		sorted.sort(ORDER_LIST_COMPARATOR);

		int total = sorted.size();
		long offset = pageable.getOffset();
		if (offset >= total) {
			return new PageImpl<>(List.of(), pageable, total);
		}
		int start = (int) offset;
		int end = (int) Math.min(offset + (long) pageable.getPageSize(), (long) total);
		List<OrderSummaryView> content = sorted.subList(start, end).stream()
				.map(this::toSummaryView)
				.toList();
		return new PageImpl<>(content, pageable, total);
	}

	private static OrderIdentifier parseOrderIdentifier(String rawOrderId) {
		if (rawOrderId == null || rawOrderId.length() != 36) {
			throw new OrderNotFoundException("Không tìm thấy đơn hàng yêu cầu.");
		}
		try {
			String canonical = UUID.fromString(rawOrderId).toString();
			if (!canonical.equalsIgnoreCase(rawOrderId)) {
				throw new OrderNotFoundException("Không tìm thấy đơn hàng yêu cầu.");
			}
			return OrderIdentifier.of(canonical);
		} catch (IllegalArgumentException ex) {
			throw new OrderNotFoundException("Không tìm thấy đơn hàng yêu cầu.", ex);
		}
	}

	private List<LineItem> mapLineItems(BonsaiOrder order) {
		List<OrderItemSnapshot> snapshots = order.getItemSnapshots();
		List<LineItem> result = new ArrayList<>(snapshots.size());
		Map<ProductIdentifier, Boolean> discontinuedCache = new HashMap<>();

		for (OrderItemSnapshot snapshot : snapshots) {
			boolean discontinued = discontinuedCache.computeIfAbsent(
					snapshot.getProductId(),
					productId -> bonsaiCatalog.findById(productId)
							.map(product -> product.getBusinessStatus() == ProductStatus.INACTIVE)
							.orElse(true));

			result.add(new LineItem(
					snapshot.getProductCode(),
					snapshot.getProductName(),
					snapshot.getPackagingSpec(),
					resolveSaleUnitLabel(snapshot.getSaleUnit()),
					snapshot.getUnitPriceAtSale(),
					snapshot.getQuantity(),
					snapshot.getLineTotal(),
					discontinued));
		}
		return result;
	}

	private List<DiscountLine> mapDiscountLines(BonsaiOrder order) {
		List<DiscountLine> lines = new ArrayList<>();
		for (ChargeLine chargeLine : order.getChargeLines()) {
			long amountVnd = BonsaiCurrencies.toVndLong(chargeLine.getPrice());
			if (amountVnd < 0) {
				String description = chargeLine.getDescription();
				String label = (description == null || description.isBlank()) ? "Giảm giá áp dụng" : description.trim();
				lines.add(new DiscountLine(label, amountVnd));
			}
		}

		if (lines.isEmpty() && order.getTotalDiscountAmount() > 0) {
			String fallbackLabel = (order.getAppliedVoucherCode() != null && !order.getAppliedVoucherCode().isBlank())
					? "Voucher " + order.getAppliedVoucherCode()
					: "Giảm giá áp dụng";
			lines.add(new DiscountLine(fallbackLabel, -order.getTotalDiscountAmount()));
		}
		return lines;
	}

	private boolean evaluateVoucherChange(BonsaiOrder order) {
		String code = order.getAppliedVoucherCode();
		if (code == null || code.isBlank()) {
			return false;
		}
		Optional<Voucher> currentVoucher = voucherRepository.findByCode(code);
		return OrderVoucherSnapshotEvaluator.isVoucherChangedOrInactive(
				code,
				order.getAppliedVoucherSnapshot(),
				currentVoucher);
	}

	private String resolveCreatorRoleLabel(BonsaiOrder order) {
		if (order.getUserAccountIdentifier() != null) {
			Optional<UserAccount> creator = userAccountManagement.get(order.getUserAccountIdentifier());
			if (creator.isPresent()) {
				UserAccount account = creator.get();
				boolean hasManager = account.hasRole(ROLE_MANAGER);
				boolean hasStaff = account.hasRole(ROLE_STAFF);
				if (hasManager && hasStaff) {
					return "Quản lý kiêm bán hàng";
				}
				if (hasManager) {
					return "Quản lý";
				}
				if (hasStaff) {
					return "Nhân viên";
				}
				if (account.hasRole(ROLE_LEGACY_CUSTOMER)) {
					return "Khách hàng";
				}
			}
		}
		return inferRoleFromPaymentMethod(order.getPaymentMethodTypeCode());
	}

	private static String inferRoleFromPaymentMethod(String methodTypeCode) {
		if (methodTypeCode == null || methodTypeCode.isBlank()) {
			return null;
		}
		String normalized = methodTypeCode.trim().toUpperCase(Locale.ROOT);
		if ("CASH".equals(normalized)) {
			return "Nhân viên";
		}
		if ("COD".equals(normalized) || "PAY_LATER".equals(normalized)) {
			return "Khách hàng";
		}
		return null;
	}

	private static String resolveOrderStatusLabel(OrderStatus status) {
		if (status == OrderStatus.COMPLETED) {
			return "Hoàn tất";
		}
		if (status == OrderStatus.CANCELED) {
			return "Đã hủy";
		}
		if (status == OrderStatus.PAID) {
			return "Đã thanh toán";
		}
		return "Đang mở";
	}

	private static String resolveSaleUnitLabel(String rawUnit) {
		if (rawUnit == null || rawUnit.isBlank()) {
			return "";
		}
		try {
			return SaleUnit.valueOf(rawUnit.trim()).getDisplayName();
		} catch (IllegalArgumentException ex) {
			return rawUnit.trim();
		}
	}

}
