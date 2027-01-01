package com.oosd.bonsaicare.dto;

import com.oosd.bonsaicare.model.OrderThresholdPolicy;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Form DTO cấu hình chính sách ưu đãi tự động theo ngưỡng đơn hàng (D8).
 */
public class ThresholdPolicyRequest {

	private boolean enabled = true;

	@NotNull(message = "Ngưỡng đơn tối thiểu không được để trống")
	@Min(value = 0, message = "Ngưỡng đơn tối thiểu không được âm")
	private Long minOrderAmount = 500_000L;

	@NotNull(message = "Số tiền giảm không được để trống")
	@Min(value = 0, message = "Số tiền giảm không được âm")
	private Long discountAmount = 20_000L;

	@NotBlank(message = "Nhãn hiển thị ưu đãi không được để trống")
	@Size(min = 2, max = 150, message = "Nhãn hiển thị ưu đãi phải từ 2 đến 150 ký tự")
	private String label = "Ưu đãi đơn từ 500.000 VND";

	public ThresholdPolicyRequest() {
	}

	public static ThresholdPolicyRequest fromEntity(OrderThresholdPolicy policy) {
		ThresholdPolicyRequest request = new ThresholdPolicyRequest();
		request.setEnabled(policy.isEnabled());
		request.setMinOrderAmount(policy.getMinOrderAmount());
		request.setDiscountAmount(policy.getDiscountAmount());
		request.setLabel(policy.getLabel());
		return request;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public Long getMinOrderAmount() {
		return minOrderAmount;
	}

	public void setMinOrderAmount(Long minOrderAmount) {
		this.minOrderAmount = minOrderAmount;
	}

	public Long getDiscountAmount() {
		return discountAmount;
	}

	public void setDiscountAmount(Long discountAmount) {
		this.discountAmount = discountAmount;
	}

	public String getLabel() {
		return label;
	}

	public void setLabel(String label) {
		this.label = label == null ? null : label.trim();
	}

}
