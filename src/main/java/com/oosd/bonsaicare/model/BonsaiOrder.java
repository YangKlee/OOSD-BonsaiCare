package com.oosd.bonsaicare.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import javax.money.MonetaryAmount;

import org.salespointframework.order.Order;
import org.salespointframework.useraccount.UserAccount.UserAccountIdentifier;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PreUpdate;

/**
 * Thực thể đơn hàng kế thừa {@link Order} của Salespoint (chiến lược SINGLE_TABLE trên bảng {@code ORDERS}).
 */
@Entity
public class BonsaiOrder extends Order {

	@Column(name = "order_code", length = 36, unique = true, updatable = false)
	private String orderCode;

	@Column(name = "creator_username_snapshot", length = 30, updatable = false)
	private String creatorUsernameSnapshot;

	@Column(name = "customer_name", length = 100, updatable = false)
	private String customerName;

	@Column(name = "customer_phone", length = 15, updatable = false)
	private String customerPhone;

	@Column(name = "payment_method_type", length = 30)
	private String paymentMethodTypeCode;

	@Column(name = "payment_status", length = 20)
	private String paymentStatusCode;

	@Column(name = "payment_reference", length = 36)
	private String paymentReference;

	@Column(name = "payment_details_snapshot", length = 1000)
	private String paymentDetailsSnapshot;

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
			String customerName,
			String customerPhone,
			BonsaiPaymentMethod paymentMethod,
			PaymentStatus paymentStatus,
			String paymentReference,
			String paymentDetailsSnapshot,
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

		this.orderCode = (orderCode == null || orderCode.isBlank())
				? UUID.randomUUID().toString()
				: requireMaxLength(orderCode.trim(), "Mã đơn hàng", 36);
		this.creatorUsernameSnapshot = requireNonBlank(creatorUsernameSnapshot, "Tên người lập đơn", 30);
		this.customerName = normalizeOptional(customerName, "Tên người mua", 100);
		this.customerPhone = normalizeCustomerPhone(customerPhone);
		this.paymentMethodTypeCode = paymentMethod.getMethodType().name();
		this.paymentStatusCode = Objects.requireNonNull(paymentStatus, "Trạng thái thanh toán không được để trống").name();
		this.paymentReference = requireNonBlank(paymentReference, "Mã tham chiếu thanh toán", 36);
		this.paymentDetailsSnapshot = requireNonBlank(paymentDetailsSnapshot, "Bản chụp thanh toán", 1000);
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
		if (isCanceled()) {
			throw new IllegalStateException("Đơn hàng đã hủy không thể đánh dấu hoàn tất.");
		}
		this.completedAt = Objects.requireNonNull(completedAt, "Thời điểm hoàn tất không được để trống");
	}

	public void recordCancelReason(String cancelReason) {
		if (isCompleted()) {
			throw new IllegalStateException("Đơn hàng đã hoàn tất không thể ghi lý do hủy.");
		}
		this.cancelReason = normalizeOptional(cancelReason, "Lý do hủy đơn", 255);
	}

	/**
	 * Cưỡng chế bất biến vòng đời đơn hàng theo {@code BR-10}: đơn đã hoàn tất
	 * ({@code completedAt != null}) là chứng từ bất biến, không được phép chuyển sang {@code CANCELED}.
	 *
	 * @throws IllegalStateException nếu cố gắng hủy đơn hàng đã hoàn tất
	 */
	@PreUpdate
	void verifyStateTransitionInvariants() {
		if (completedAt != null && isCanceled()) {
			throw new IllegalStateException("Đơn hàng đã hoàn tất là bất biến, không được phép hủy.");
		}
	}

	public void updatePaymentStatus(PaymentStatus paymentStatus) {
		this.paymentStatusCode = Objects.requireNonNull(paymentStatus, "Trạng thái thanh toán không được để trống").name();
	}

	public String getOrderCode() {
		return orderCode;
	}

	public String getCreatorUsernameSnapshot() {
		return creatorUsernameSnapshot;
	}

	public String getCustomerName() {
		return customerName;
	}

	public String getCustomerPhone() {
		return customerPhone;
	}

	public PaymentMethodType getPaymentMethodType() {
		String code = getPaymentMethodTypeCode();
		if (code == null) {
			return null;
		}
		try {
			return PaymentMethodType.valueOf(code.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException ex) {
			return null;
		}
	}

	public String getPaymentMethodTypeCode() {
		if (paymentMethodTypeCode != null && !paymentMethodTypeCode.isBlank()) {
			return paymentMethodTypeCode.trim();
		}
		if (getPaymentMethod() instanceof LegacyPaymentMethod legacy) {
			return legacy.getLegacyMethodCode();
		}
		if (getPaymentMethod() instanceof BonsaiPaymentMethod bpm) {
			return bpm.getMethodType().name();
		}
		return null;
	}

	public PaymentStatus getPaymentStatus() {
		String code = getPaymentStatusCode();
		if (code == null) {
			return null;
		}
		try {
			return PaymentStatus.valueOf(code.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException ex) {
			return null;
		}
	}

	public String getPaymentStatusCode() {
		if (paymentStatusCode == null || paymentStatusCode.isBlank()) {
			return null;
		}
		return paymentStatusCode.trim();
	}

	public String getPaymentReference() {
		return paymentReference;
	}

	public String getPaymentDetailsSnapshot() {
		return paymentDetailsSnapshot;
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

	private static String normalizeCustomerPhone(String value) {
		String phone = normalizeOptional(value, "Số điện thoại người mua", 15);
		if (phone != null && !phone.matches("0[0-9]{9,10}")) {
			throw new IllegalArgumentException("Số điện thoại người mua phải có 10 hoặc 11 chữ số và bắt đầu bằng 0");
		}
		return phone;
	}

	private static String normalizeOptional(String value, String label, int maxLength) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return requireMaxLength(value.trim(), label, maxLength);
	}

}
