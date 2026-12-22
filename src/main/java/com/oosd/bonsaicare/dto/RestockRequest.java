package com.oosd.bonsaicare.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class RestockRequest {

	@NotBlank(message = "Vui lòng chọn sản phẩm cần nhập hàng.")
	private String productId;

	@NotNull(message = "Số lượng phải là số nguyên lớn hơn 0.")
	@Min(value = 1, message = "Số lượng phải là số nguyên lớn hơn 0.")
	private Integer quantity;

	@Size(max = 255, message = "Ghi chú phiếu nhập tối đa 255 ký tự.")
	private String note;

	public RestockRequest() {
	}

	public RestockRequest(String productId) {
		setProductId(productId);
	}

	public String getProductId() {
		return productId;
	}

	public void setProductId(String productId) {
		this.productId = productId == null ? null : productId.trim();
	}

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}

}
