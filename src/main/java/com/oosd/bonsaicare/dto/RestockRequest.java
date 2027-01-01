package com.oosd.bonsaicare.dto;

import java.util.OptionalInt;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RestockRequest {

	private static final String POSITIVE_INTEGER_REGEX = "^[1-9]\\d*$";
	private static final java.util.regex.Pattern POSITIVE_INTEGER_PATTERN =
			java.util.regex.Pattern.compile(POSITIVE_INTEGER_REGEX);

	@NotBlank(message = "Vui lòng chọn sản phẩm cần nhập hàng.")
	private String productId;

	@NotNull(message = "Số lượng phải là số nguyên lớn hơn 0.")
	@Pattern(regexp = POSITIVE_INTEGER_REGEX, message = "Số lượng phải là số nguyên lớn hơn 0.")
	private String quantity;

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

	public String getQuantity() {
		return quantity;
	}

	public void setQuantity(String quantity) {
		this.quantity = quantity == null ? null : quantity.trim();
	}

	public OptionalInt parseQuantity() {
		if (quantity == null || !POSITIVE_INTEGER_PATTERN.matcher(quantity).matches()) {
			return OptionalInt.empty();
		}
		try {
			return OptionalInt.of(Integer.parseInt(quantity));
		} catch (NumberFormatException ex) {
			return OptionalInt.empty();
		}
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}

}
