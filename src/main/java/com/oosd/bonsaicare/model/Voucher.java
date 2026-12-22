package com.oosd.bonsaicare.model;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Thực thể mã giảm giá (voucher) theo quy tắc D8.
 */
@Entity
@Table(
		name = "voucher",
		uniqueConstraints = @UniqueConstraint(name = "uk_voucher_code", columnNames = "code"))
public class Voucher {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "code", length = 30, nullable = false, updatable = false)
	private String code;

	@Column(name = "description", length = 200, nullable = false)
	private String description;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "discount_type", length = 20, nullable = false)
	private DiscountType discountType;

	@Column(name = "discount_value", nullable = false)
	private long discountValue;

	@Column(name = "max_discount_amount")
	private Long maxDiscountAmount;

	@Column(name = "min_order_amount", nullable = false)
	private long minOrderAmount;

	@Column(name = "valid_from", nullable = false)
	private LocalDateTime validFrom;

	@Column(name = "valid_to", nullable = false)
	private LocalDateTime validTo;

	@Column(name = "active", nullable = false)
	private boolean active = true;

	protected Voucher() {
	}

	public Voucher(
			String code,
			String description,
			DiscountType discountType,
			long discountValue,
			Long maxDiscountAmount,
			long minOrderAmount,
			LocalDateTime validFrom,
			LocalDateTime validTo,
			boolean active) {
		this.code = normalizeCode(code);
		updateDetails(description, discountType, discountValue, maxDiscountAmount, minOrderAmount, validFrom, validTo);
		this.active = active;
	}

	public void updateDetails(
			String description,
			DiscountType discountType,
			long discountValue,
			Long maxDiscountAmount,
			long minOrderAmount,
			LocalDateTime validFrom,
			LocalDateTime validTo) {
		if (description == null || description.isBlank()) {
			throw new IllegalArgumentException("Mô tả voucher không được để trống");
		}
		String trimmedDesc = description.trim();
		if (trimmedDesc.length() < 2 || trimmedDesc.length() > 200) {
			throw new IllegalArgumentException("Mô tả voucher phải từ 2 đến 200 ký tự");
		}
		Objects.requireNonNull(discountType, "Loại giảm giá không được để trống");
		Objects.requireNonNull(validFrom, "Thời điểm bắt đầu hiệu lực không được để trống");
		Objects.requireNonNull(validTo, "Thời điểm kết thúc hiệu lực không được để trống");
		if (!validTo.isAfter(validFrom)) {
			throw new IllegalArgumentException("Thời điểm kết thúc phải lớn hơn thời điểm bắt đầu hiệu lực");
		}
		if (minOrderAmount < 0) {
			throw new IllegalArgumentException("Giá trị đơn tối thiểu không được âm");
		}
		if (discountType == DiscountType.PERCENTAGE) {
			if (discountValue < 1 || discountValue > 99) {
				throw new IllegalArgumentException("Voucher phần trăm phải trong khoảng 1..99");
			}
			if (maxDiscountAmount != null && maxDiscountAmount <= 0) {
				throw new IllegalArgumentException("Trần giảm giá tối đa phải lớn hơn 0 VND");
			}
		} else {
			if (discountValue <= 0) {
				throw new IllegalArgumentException("Giá trị giảm cố định phải lớn hơn 0 VND");
			}
			if (maxDiscountAmount != null) {
				throw new IllegalArgumentException("Voucher giảm tiền cố định không được có trần giảm tối đa");
			}
		}

		this.description = trimmedDesc;
		this.discountType = discountType;
		this.discountValue = discountValue;
		this.maxDiscountAmount = maxDiscountAmount;
		this.minOrderAmount = minOrderAmount;
		this.validFrom = validFrom;
		this.validTo = validTo;
	}

	public boolean isApplicable(long subtotal, LocalDateTime now) {
		return active
				&& subtotal >= minOrderAmount
				&& now != null
				&& !now.isBefore(validFrom)
				&& !now.isAfter(validTo);
	}

	private static String normalizeCode(String code) {
		if (code == null || code.isBlank()) {
			throw new IllegalArgumentException("Mã voucher không được để trống");
		}
		String normalized = code.trim().toUpperCase(Locale.ROOT);
		if (normalized.length() > 30) {
			throw new IllegalArgumentException("Mã voucher tối đa 30 ký tự");
		}
		return normalized;
	}

	public Long getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public String getDescription() {
		return description;
	}

	public DiscountType getDiscountType() {
		return discountType;
	}

	public long getDiscountValue() {
		return discountValue;
	}

	public Long getMaxDiscountAmount() {
		return maxDiscountAmount;
	}

	public long getMinOrderAmount() {
		return minOrderAmount;
	}

	public LocalDateTime getValidFrom() {
		return validFrom;
	}

	public LocalDateTime getValidTo() {
		return validTo;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof Voucher that)) {
			return false;
		}
		return Objects.equals(code, that.code);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(code);
	}

}
