package com.oosd.bonsaicare.dto;

import java.time.LocalDateTime;
import java.util.Objects;

import org.salespointframework.order.OrderStatus;

import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;

/**
 * DTO bất biến tóm tắt đơn hàng phục vụ danh sách lịch sử phân trang (US-13, FR-12.1, FR-12.2, GAP-03).
 * Chỉ chứa các cột scalar trên bảng {@code ORDERS} để an toàn với {@code spring.jpa.open-in-view=false}
 * và không để lộ dữ liệu khách vãng lai ({@code customerName}, {@code customerPhone}) ra màn hình danh sách.
 * Với đơn hàng lịch sử trước D18 ({@code COD}, {@code PAY_LATER}, {@code PENDING_COD}, {@code DEFERRED}),
 * {@code paymentMethodType} và {@code paymentStatus} có thể là {@code null}.
 */
public record OrderSummaryView(
		String orderId,
		String orderCode,
		LocalDateTime createdAt,
		String creatorUsername,
		OrderStatus orderStatus,
		PaymentMethodType paymentMethodType,
		PaymentStatus paymentStatus,
		long payableTotal,
		long totalDiscount,
		String cancelReason) {

	public OrderSummaryView {
		Objects.requireNonNull(orderId, "Mã định danh đơn hàng không được để trống");
		Objects.requireNonNull(orderCode, "Mã đơn hàng không được để trống");
		Objects.requireNonNull(creatorUsername, "Tên người lập đơn không được để trống");
		Objects.requireNonNull(orderStatus, "Trạng thái đơn hàng không được để trống");
		if (payableTotal < 0L) {
			throw new IllegalArgumentException("Tổng thanh toán không được âm");
		}
		if (totalDiscount < 0L) {
			throw new IllegalArgumentException("Tổng giảm giá không được âm");
		}
	}

	/**
	 * Kiểm tra đơn hàng đã hoàn tất hay chưa.
	 *
	 * @return {@code true} nếu {@code orderStatus == OrderStatus.COMPLETED}
	 */
	public boolean isCompleted() {
		return orderStatus == OrderStatus.COMPLETED;
	}

	/**
	 * Kiểm tra đơn hàng đã bị hủy hay chưa.
	 *
	 * @return {@code true} nếu {@code orderStatus == OrderStatus.CANCELED}
	 */
	public boolean isCanceled() {
		return orderStatus == OrderStatus.CANCELED;
	}

	/**
	 * Kiểm tra đơn hàng có áp dụng khoản giảm giá hay không.
	 *
	 * @return {@code true} nếu {@code totalDiscount > 0}
	 */
	public boolean hasDiscount() {
		return totalDiscount > 0L;
	}

}
