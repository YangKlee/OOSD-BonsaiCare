package com.oosd.bonsaicare.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.ChargeLine;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.dto.OrderDetailView;
import com.oosd.bonsaicare.dto.OrderDetailView.DiscountLine;
import com.oosd.bonsaicare.dto.OrderDetailView.LineItem;
import com.oosd.bonsaicare.dto.OrderDetailView.PaymentDetailRow;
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
@Transactional(readOnly = true)
public class OrderQueryService {

	private static final Role ROLE_MANAGER = Role.of("MANAGER");
	private static final Role ROLE_STAFF = Role.of("STAFF");
	private static final Role ROLE_LEGACY_CUSTOMER = Role.of("CUSTOMER");
	private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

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
