package com.oosd.bonsaicare.dto;

import java.util.Objects;

import org.salespointframework.order.Order.OrderIdentifier;

import com.oosd.bonsaicare.model.BonsaiOrder;

/**
 * DTO bất biến biểu diễn kết quả điều phối chốt đơn tại quầy của {@code SalesService.checkout}
 * ({@code US-12}, {@code TASK-64}, {@code D9}, {@code ADR-07}, {@code ADR-08}).
 *
 * <p>Bất biến hợp đồng (DbC): kết quả luôn rơi vào đúng một trong hai trạng thái loại trừ nhau —
 * hoàn tất ({@code COMPLETED}, {@code failureReason == null}) hoặc thanh toán mô phỏng thất bại
 * ({@code CANCELED}, bắt buộc có {@code failureReason}).
 *
 * @param completed {@code true} khi đơn đã hoàn tất ({@code COMPLETED}) và trừ tồn kho đúng 1 lần
 * @param paymentFailed {@code true} khi thanh toán mô phỏng thất bại và đơn đã hủy ({@code CANCELED}, tồn ròng {@code = 0})
 * @param orderId định danh {@link OrderIdentifier} của đơn hàng đã lưu
 * @param orderCode mã nghiệp vụ {@code GUID} của đơn hàng đã lưu
 * @param failureReason lý do thất bại khi {@code paymentFailed == true}; {@code null} khi {@code completed == true}
 */
public record CheckoutResult(
		boolean completed,
		boolean paymentFailed,
		OrderIdentifier orderId,
		String orderCode,
		String failureReason) {

	/**
	 * Kiểm tra toàn bộ bất biến của kết quả chốt đơn tại thời điểm khởi tạo.
	 *
	 * @throws NullPointerException nếu {@code orderId} là {@code null}
	 * @throws IllegalArgumentException nếu cặp cờ trạng thái, {@code orderCode} hoặc {@code failureReason} không hợp lệ
	 */
	public CheckoutResult {
		if (completed == paymentFailed) {
			throw new IllegalArgumentException(
					"Kết quả chốt đơn phải là một trong hai trạng thái hoàn tất hoặc thanh toán thất bại.");
		}
		Objects.requireNonNull(orderId, "Mã định danh đơn hàng không được để trống.");
		if (orderCode == null || orderCode.isBlank()) {
			throw new IllegalArgumentException("Mã đơn hàng không được để trống.");
		}
		orderCode = orderCode.trim();

		String normalizedReason = (failureReason == null || failureReason.isBlank()) ? null : failureReason.trim();
		if (completed && normalizedReason != null) {
			throw new IllegalArgumentException("Đơn hàng hoàn tất không được chứa lý do thất bại.");
		}
		if (paymentFailed && normalizedReason == null) {
			throw new IllegalArgumentException("Kết quả thanh toán thất bại bắt buộc phải có lý do rõ ràng.");
		}
		failureReason = normalizedReason;
	}

	/**
	 * Tạo kết quả chốt đơn hoàn tất từ thực thể {@link BonsaiOrder} đã lưu.
	 *
	 * @param order đơn hàng đã hoàn tất ({@code COMPLETED})
	 * @return {@link CheckoutResult} ở trạng thái hoàn tất
	 * @throws NullPointerException nếu {@code order} hoặc {@code order.getId()} là {@code null}
	 * @throws IllegalArgumentException nếu {@code order.getOrderCode()} rỗng
	 */
	public static CheckoutResult completed(BonsaiOrder order) {
		Objects.requireNonNull(order, "Đơn hàng không được để trống.");
		return completed(order.getId(), order.getOrderCode());
	}

	/**
	 * Tạo kết quả chốt đơn hoàn tất từ định danh và mã nghiệp vụ đơn hàng.
	 *
	 * @param orderId định danh đơn hàng đã lưu
	 * @param orderCode mã nghiệp vụ {@code GUID} của đơn hàng
	 * @return {@link CheckoutResult} ở trạng thái hoàn tất
	 */
	public static CheckoutResult completed(OrderIdentifier orderId, String orderCode) {
		return new CheckoutResult(true, false, orderId, orderCode, null);
	}

	/**
	 * Tạo kết quả thanh toán mô phỏng thất bại từ thực thể {@link BonsaiOrder} đã hủy ({@code D9}).
	 *
	 * @param order đơn hàng đã lưu ở trạng thái {@code CANCELED}
	 * @param failureReason lý do thất bại trả về cho nhân viên
	 * @return {@link CheckoutResult} ở trạng thái thanh toán thất bại
	 * @throws NullPointerException nếu {@code order} hoặc {@code order.getId()} là {@code null}
	 * @throws IllegalArgumentException nếu {@code order.getOrderCode()} hoặc {@code failureReason} rỗng
	 */
	public static CheckoutResult paymentFailed(BonsaiOrder order, String failureReason) {
		Objects.requireNonNull(order, "Đơn hàng không được để trống.");
		return paymentFailed(order.getId(), order.getOrderCode(), failureReason);
	}

	/**
	 * Tạo kết quả thanh toán mô phỏng thất bại từ định danh, mã nghiệp vụ và lý do hủy ({@code D9}).
	 *
	 * @param orderId định danh đơn hàng đã lưu
	 * @param orderCode mã nghiệp vụ {@code GUID} của đơn hàng
	 * @param failureReason lý do thanh toán thất bại
	 * @return {@link CheckoutResult} ở trạng thái thanh toán thất bại
	 */
	public static CheckoutResult paymentFailed(OrderIdentifier orderId, String orderCode, String failureReason) {
		return new CheckoutResult(false, true, orderId, orderCode, failureReason);
	}

	/**
	 * Trả về giá trị chuỗi của {@link #orderId()} phục vụ điều hướng PRG {@code /orders/{orderId}}.
	 *
	 * @return chuỗi định danh đơn hàng
	 */
	public String orderIdValue() {
		return orderId.toString();
	}

}
