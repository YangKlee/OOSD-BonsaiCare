package com.oosd.bonsaicare.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import javax.money.MonetaryAmount;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.salespointframework.order.Order;
import org.salespointframework.useraccount.UserAccount.UserAccountIdentifier;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;

/**
 * Thực thể đơn hàng kế thừa {@link Order} của Salespoint (chiến lược SINGLE_TABLE trên bảng {@code ORDERS}).
 */
@Entity
public class BonsaiOrder extends Order {

	@Column(name = "order_code", length = 36, unique = true, updatable = false)
	private String orderCode;

	@Column(name = "creator_username_snapshot", length = 30, updatable = false)
	private String creatorUsernameSnapshot;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "payment_method_type", length = 30)
	private PaymentMethodType paymentMethodType;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "payment_status", length = 20)
	private PaymentStatus paymentStatus;

	@Column(name = "payment_reference", length = 36)
	private String paymentReference;

	@Column(name = "payment_details_snapshot", length = 1000)
	private String paymentDetailsSnapshot;

	@Column(name = "payment_due_date")
	private LocalDate paymentDueDate;

	@Column(name = "subtotal_amount")
	private long subtotalAmount;

	@Column(name = "applied_voucher_code", length = 30)
	private String appliedVoucherCode;

	@Column(name = "applied_voucher_snapshot", length = 500)
	private String appliedVoucherSnapshot;

	@Column(name = "total_discount_amount")
	private long totalDiscountAmount;

	@Column(name = "applied_discounts_summary", length = 500)
	private String appliedDiscountsSummary;

	@Column(name = "completed_at")
	private LocalDateTime completedAt;

	@Column(name = "cancel_reason", length = 255)
	private String cancelReason;

	@ElementCollection(fetch = FetchType.LAZY)
	@CollectionTable(name = "order_item_snapshot", joinColumns = @JoinColumn(name = "order_id"))
	private List<OrderItemSnapshot> itemSnapshots = new ArrayList<>();

	@SuppressWarnings("deprecation")
	protected BonsaiOrder() {
		super();
	}

	public BonsaiOrder(
			String orderCode,
			UserAccountIdentifier userAccountIdentifier,
			String creatorUsernameSnapshot,
			BonsaiPaymentMethod paymentMethod,
			PaymentStatus paymentStatus,
			String paymentReference,
			String paymentDetailsSnapshot,
			LocalDate paymentDueDate,
			long subtotalAmount,
			String appliedVoucherCode,
			String appliedVoucherSnapshot,
			long totalDiscountAmount,
			String appliedDiscountsSummary) {
		super(
				Objects.requireNonNull(userAccountIdentifier, "ID chủ đơn không được để trống"),
				Objects.requireNonNull(paymentMethod, "Phương thức thanh toán không được để trống"));

		if (subtotalAmount < 0) {
			throw new IllegalArgumentException("Tổng tạm tính không được âm");
		}
		if (totalDiscountAmount < 0 || totalDiscountAmount > subtotalAmount) {
			throw new IllegalArgumentException("Tổng giảm giá phải nằm trong khoảng [0, subtotalAmount]");
		}
		if (paymentMethod.getMethodType() != PaymentMethodType.PAY_LATER && paymentDueDate != null) {
			throw new IllegalArgumentException("Chỉ đơn hàng PAY_LATER mới có ngày đến hạn thanh toán");
		}

		this.orderCode = (orderCode == null || orderCode.isBlank())
				? UUID.randomUUID().toString()
				: requireMaxLength(orderCode.trim(), "Mã đơn hàng", 36);
		this.creatorUsernameSnapshot = requireNonBlank(creatorUsernameSnapshot, "Tên người lập đơn", 30);
		this.paymentMethodType = paymentMethod.getMethodType();
		this.paymentStatus = Objects.requireNonNull(paymentStatus, "Trạng thái thanh toán không được để trống");
		this.paymentReference = requireNonBlank(paymentReference, "Mã tham chiếu thanh toán", 36);
		this.paymentDetailsSnapshot = requireNonBlank(paymentDetailsSnapshot, "Bản chụp thanh toán", 1000);
		this.paymentDueDate = paymentDueDate;
		this.subtotalAmount = subtotalAmount;
		this.appliedVoucherCode = normalizeOptional(appliedVoucherCode, "Mã voucher", 30);
		this.appliedVoucherSnapshot = normalizeOptional(appliedVoucherSnapshot, "Bản chụp voucher", 500);
		this.totalDiscountAmount = totalDiscountAmount;
		this.appliedDiscountsSummary = normalizeOptional(appliedDiscountsSummary, "Tóm tắt giảm giá", 500);
	}

	public void addItemSnapshot(OrderItemSnapshot snapshot) {
		this.itemSnapshots.add(Objects.requireNonNull(snapshot, "Bản chụp dòng hàng không được để trống"));
	}

	public List<OrderItemSnapshot> getItemSnapshots() {
		return Collections.unmodifiableList(itemSnapshots);
	}

	public long getPayableTotal() {
		return Math.max(0L, subtotalAmount - totalDiscountAmount);
	}

	/**
	 * Tránh lỗi lệch tiền tệ {@code VND/EUR} của Salespoint {@code Order.getTotal()} khi đơn không có dòng giảm giá
	 * ({@code ChargeLine} rỗng mặc định trả {@code 0 EUR}).
	 */
	@Override
	public MonetaryAmount getTotal() {
		if (getAllChargeLines().isEmpty()) {
			return getOrderLines().isEmpty() ? BonsaiCurrencies.vnd(0L) : getOrderLines().getTotal();
		}
		return super.getTotal();
	}

	public void markCompletedAt(LocalDateTime completedAt) {
		this.completedAt = Objects.requireNonNull(completedAt, "Thời điểm hoàn tất không được để trống");
	}

	public void recordCancelReason(String cancelReason) {
		this.cancelReason = normalizeOptional(cancelReason, "Lý do hủy đơn", 255);
	}

	public void updatePaymentStatus(PaymentStatus paymentStatus) {
		this.paymentStatus = Objects.requireNonNull(paymentStatus, "Trạng thái thanh toán không được để trống");
	}

	public String getOrderCode() {
		return orderCode;
	}

	public String getCreatorUsernameSnapshot() {
		return creatorUsernameSnapshot;
	}

	public PaymentMethodType getPaymentMethodType() {
		return paymentMethodType;
	}

	public PaymentStatus getPaymentStatus() {
		return paymentStatus;
	}

	public String getPaymentReference() {
		return paymentReference;
	}

	public String getPaymentDetailsSnapshot() {
		return paymentDetailsSnapshot;
	}

	public LocalDate getPaymentDueDate() {
		return paymentDueDate;
	}

	public long getSubtotalAmount() {
		return subtotalAmount;
	}

	public String getAppliedVoucherCode() {
		return appliedVoucherCode;
	}

	public String getAppliedVoucherSnapshot() {
		return appliedVoucherSnapshot;
	}

	public long getTotalDiscountAmount() {
		return totalDiscountAmount;
	}

	public String getAppliedDiscountsSummary() {
		return appliedDiscountsSummary;
	}

	public LocalDateTime getCompletedAt() {
		return completedAt;
	}

	public String getCancelReason() {
		return cancelReason;
	}

	private static String requireNonBlank(String value, String label, int maxLength) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(label + " không được để trống");
		}
		return requireMaxLength(value.trim(), label, maxLength);
	}

	private static String requireMaxLength(String value, String label, int maxLength) {
		if (value.length() > maxLength) {
			throw new IllegalArgumentException(label + " tối đa " + maxLength + " ký tự");
		}
		return value;
	}

	private static String normalizeOptional(String value, String label, int maxLength) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return requireMaxLength(value.trim(), label, maxLength);
	}

}
