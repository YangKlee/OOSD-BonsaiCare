package com.oosd.bonsaicare.dto;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.Voucher;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class VoucherRequest {

	@NotBlank(message = "Mã voucher không được để trống")
	@Size(min = 3, max = 30, message = "Mã voucher phải từ 3 đến 30 ký tự")
	@Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Mã voucher chỉ được chứa chữ cái, chữ số, dấu gạch dưới hoặc gạch ngang")
	private String code;

	@NotBlank(message = "Mô tả voucher không được để trống")
	@Size(min = 2, max = 200, message = "Mô tả voucher phải từ 2 đến 200 ký tự")
	private String description;

	@NotNull(message = "Vui lòng chọn loại giảm giá")
	private DiscountType discountType = DiscountType.PERCENTAGE;

	@NotNull(message = "Giá trị giảm không được để trống")
	@Min(value = 1, message = "Giá trị giảm phải lớn hơn 0")
	private Long discountValue;

	private Long maxDiscountAmount;

	@NotNull(message = "Giá trị đơn tối thiểu không được để trống")
	@Min(value = 0, message = "Giá trị đơn tối thiểu không được âm")
	private Long minOrderAmount = 0L;

	@NotNull(message = "Thời điểm bắt đầu hiệu lực không được để trống")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
	private LocalDateTime validFrom;

	@NotNull(message = "Thời điểm kết thúc hiệu lực không được để trống")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
	private LocalDateTime validTo;

	private boolean active = true;

	public VoucherRequest() {
	}

	public static VoucherRequest fromEntity(Voucher voucher) {
		VoucherRequest request = new VoucherRequest();
		request.setCode(voucher.getCode());
		request.setDescription(voucher.getDescription());
		request.setDiscountType(voucher.getDiscountType());
		request.setDiscountValue(voucher.getDiscountValue());
		request.setMaxDiscountAmount(voucher.getMaxDiscountAmount());
		request.setMinOrderAmount(voucher.getMinOrderAmount());
		request.setValidFrom(voucher.getValidFrom());
		request.setValidTo(voucher.getValidTo());
		request.setActive(voucher.isActive());
		return request;
	}

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code == null ? null : code.trim();
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description == null ? null : description.trim();
	}

	public DiscountType getDiscountType() {
		return discountType;
	}

	public void setDiscountType(DiscountType discountType) {
		this.discountType = discountType;
	}

	public Long getDiscountValue() {
		return discountValue;
	}

	public void setDiscountValue(Long discountValue) {
		this.discountValue = discountValue;
	}

	public Long getMaxDiscountAmount() {
		return maxDiscountAmount;
	}

	public void setMaxDiscountAmount(Long maxDiscountAmount) {
		this.maxDiscountAmount = maxDiscountAmount;
	}

	public Long getMinOrderAmount() {
		return minOrderAmount;
	}

	public void setMinOrderAmount(Long minOrderAmount) {
		this.minOrderAmount = minOrderAmount;
	}

	public LocalDateTime getValidFrom() {
		return validFrom;
	}

	public void setValidFrom(LocalDateTime validFrom) {
		this.validFrom = validFrom;
	}

	public LocalDateTime getValidTo() {
		return validTo;
	}

	public void setValidTo(LocalDateTime validTo) {
		this.validTo = validTo;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

}
