package com.oosd.bonsaicare.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.salespointframework.order.OrderStatus;

import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;

/**
 * DTO bất biến đại diện toàn bộ chi tiết chỉ đọc của một đơn hàng (US-14 / FR-12.4).
 * Toàn bộ dữ liệu được ánh xạ hoàn chỉnh trong transaction service để tuân thủ {@code spring.jpa.open-in-view=false}.
 * Với đơn hàng lịch sử trước D18 ({@code COD}, {@code PAY_LATER}, {@code PENDING_COD}, {@code DEFERRED}),
 * {@code paymentMethodType} và {@code paymentStatus} có thể là {@code null} trong khi nhãn hiển thị vẫn đầy đủ.
 */
public record OrderDetailView(
		String orderId,
		String orderCode,
		OrderStatus status,
		String statusLabel,
		LocalDateTime createdAt,
		String createdAtFormatted,
		String creatorUsername,
		String creatorRoleLabel,
		String customerName,
		String customerPhone,
		String cancelReason,
		List<LineItem> items,
		PaymentMethodType paymentMethodType,
		String paymentMethodLabel,
		PaymentStatus paymentStatus,
		String paymentStatusLabel,
		String paymentReference,
		List<PaymentDetailRow> paymentRows,
		long subtotalAmount,
		List<DiscountLine> discountLines,
		long totalDiscountAmount,
		long payableTotal,
		String appliedVoucherCode,
		String appliedVoucherSnapshot,
		String promotionFootnote,
		boolean voucherChangedOrInactive,
		boolean managerView,
		boolean canReturnToCart) {

	public static final String DEFAULT_CANCEL_REASON =
			"Đơn đã hủy do thanh toán mô phỏng thất bại. Tồn kho không thay đổi.";

	public OrderDetailView {
		Objects.requireNonNull(orderId, "Mã định danh đơn hàng không được để trống");
		Objects.requireNonNull(orderCode, "Mã đơn hàng không được để trống");
		Objects.requireNonNull(status, "Trạng thái đơn hàng không được để trống");
		Objects.requireNonNull(statusLabel, "Nhãn trạng thái đơn hàng không được để trống");
		Objects.requireNonNull(creatorUsername, "Tên người lập đơn không được để trống");
		Objects.requireNonNull(paymentMethodLabel, "Nhãn phương thức thanh toán không được để trống");
		Objects.requireNonNull(paymentStatusLabel, "Nhãn trạng thái thanh toán không được để trống");
		items = items == null ? List.of() : List.copyOf(items);
		paymentRows = paymentRows == null ? List.of() : List.copyOf(paymentRows);
		discountLines = discountLines == null ? List.of() : List.copyOf(discountLines);
	}

	public boolean isCompleted() {
		return status == OrderStatus.COMPLETED;
	}

	public boolean isCanceled() {
		return status == OrderStatus.CANCELED;
	}

	public boolean hasDiscounts() {
		return totalDiscountAmount > 0 || !discountLines.isEmpty();
	}

	public String creatorDisplay() {
		if (creatorRoleLabel == null || creatorRoleLabel.isBlank()) {
			return creatorUsername;
		}
		return creatorUsername + " · " + creatorRoleLabel;
	}

	public String effectiveCancelReason() {
		if (cancelReason == null || cancelReason.isBlank()) {
			return DEFAULT_CANCEL_REASON;
		}
		return cancelReason;
	}

	/**
	 * Bản chụp bất biến của từng dòng hàng lúc bán (BR-08), kèm cờ đối chiếu chỉ đọc trạng thái ngừng kinh doanh.
	 */
	public record LineItem(
			String productCode,
			String productName,
			String packagingSpec,
			String saleUnitLabel,
			long unitPriceAtSale,
			int quantity,
			long lineTotal,
			boolean discontinued) {

		public String skuAndSpec() {
			if (packagingSpec == null || packagingSpec.isBlank()) {
				return productCode;
			}
			return productCode + " · " + packagingSpec;
		}

	}

	/**
	 * Dòng giảm giá âm lấy từ {@code ChargeLine} của Salespoint Order (EX05-BR07).
	 */
	public record DiscountLine(String label, long amount) {

		public long absoluteAmount() {
			return Math.abs(amount);
		}

	}

	/**
	 * Cặp nhãn và giá trị hiển thị an toàn trong khối Thông tin thanh toán (PAY-BR03, PAY-BR06).
	 */
	public record PaymentDetailRow(String label, String value) {
	}

}
