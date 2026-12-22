package com.oosd.bonsaicare.model;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Cấu hình ưu đãi tự động theo ngưỡng đơn hàng (singleton row — D8).
 */
@Entity
@Table(name = "order_threshold_policy")
public class OrderThresholdPolicy {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "enabled", nullable = false)
	private boolean enabled = true;

	@Column(name = "min_order_amount", nullable = false)
	private long minOrderAmount = 500_000L;

	@Column(name = "discount_amount", nullable = false)
	private long discountAmount = 20_000L;

	@Column(name = "label", length = 150, nullable = false)
	private String label = "Ưu đãi đơn từ 500.000 VND";

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	protected OrderThresholdPolicy() {
	}

	public OrderThresholdPolicy(
			boolean enabled,
			long minOrderAmount,
			long discountAmount,
			String label,
			LocalDateTime updatedAt) {
		updatePolicy(enabled, minOrderAmount, discountAmount, label, updatedAt);
	}

	public static OrderThresholdPolicy defaultPolicy(LocalDateTime updatedAt) {
		return new OrderThresholdPolicy(
				true,
				500_000L,
				20_000L,
				"Ưu đãi đơn từ 500.000 VND",
				updatedAt);
	}

	public boolean isEligible(long subtotal) {
		return enabled && discountAmount > 0 && subtotal >= minOrderAmount;
	}

	public void updatePolicy(
			boolean enabled,
			long minOrderAmount,
			long discountAmount,
			String label,
			LocalDateTime updatedAt) {
		if (minOrderAmount < 0) {
			throw new IllegalArgumentException("Ngưỡng đơn tối thiểu không được âm");
		}
		if (discountAmount < 0) {
			throw new IllegalArgumentException("Số tiền giảm theo ngưỡng không được âm");
		}
		if (enabled && discountAmount <= 0) {
			throw new IllegalArgumentException("Khi bật chính sách ưu đãi ngưỡng, số tiền giảm phải lớn hơn 0 VND");
		}
		if (label == null || label.isBlank()) {
			throw new IllegalArgumentException("Nhãn hiển thị ưu đãi ngưỡng không được để trống");
		}
		String trimmedLabel = label.trim();
		if (trimmedLabel.length() < 2 || trimmedLabel.length() > 150) {
			throw new IllegalArgumentException("Nhãn hiển thị ưu đãi ngưỡng phải từ 2 đến 150 ký tự");
		}
		this.enabled = enabled;
		this.minOrderAmount = minOrderAmount;
		this.discountAmount = discountAmount;
		this.label = trimmedLabel;
		this.updatedAt = Objects.requireNonNull(updatedAt, "Thời điểm cập nhật không được để trống");
	}

	public Long getId() {
		return id;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public long getMinOrderAmount() {
		return minOrderAmount;
	}

	public long getDiscountAmount() {
		return discountAmount;
	}

	public String getLabel() {
		return label;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof OrderThresholdPolicy that)) {
			return false;
		}
		return id != null && Objects.equals(id, that.id);
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}

}
