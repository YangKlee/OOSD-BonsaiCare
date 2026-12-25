package com.oosd.bonsaicare.dto;

import java.util.Objects;

import org.salespointframework.catalog.Product.ProductIdentifier;

import com.oosd.bonsaicare.model.ExpiryStatus;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;

public record CartLineView(
		String cartItemId,
		ProductIdentifier productId,
		String productCode,
		String productName,
		String packagingSpec,
		SaleUnit saleUnit,
		int quantity,
		long unitPriceAtAdd,
		long currentUnitPrice,
		long lineTotal,
		int currentStock,
		ProductStatus businessStatus,
		ExpiryStatus expiryStatus,
		boolean sellable,
		boolean priceChanged,
		String lineError) {

	public CartLineView {
		cartItemId = requireNonBlank(cartItemId, "ID dòng giỏ hàng không được để trống.");
		Objects.requireNonNull(productId, "ID sản phẩm không được để trống.");
		productCode = requireNonBlank(productCode, "Mã sản phẩm không được để trống.");
		productName = requireNonBlank(productName, "Tên sản phẩm không được để trống.");
		packagingSpec = requireNonBlank(packagingSpec, "Quy cách đóng gói không được để trống.");
		Objects.requireNonNull(saleUnit, "Đơn vị bán không được để trống.");
		Objects.requireNonNull(businessStatus, "Trạng thái kinh doanh không được để trống.");
		Objects.requireNonNull(expiryStatus, "Trạng thái hạn sử dụng không được để trống.");

		if (quantity <= 0) {
			throw new IllegalArgumentException("Số lượng dòng giỏ hàng phải lớn hơn 0.");
		}
		if (unitPriceAtAdd <= 0L) {
			throw new IllegalArgumentException("Đơn giá lúc thêm vào giỏ phải lớn hơn 0 VND.");
		}
		if (currentUnitPrice <= 0L) {
			throw new IllegalArgumentException("Đơn giá hiện hành phải lớn hơn 0 VND.");
		}
		if (currentStock < 0) {
			throw new IllegalArgumentException("Số lượng tồn kho hiện tại không được âm.");
		}
		long expectedLineTotal = Math.multiplyExact(currentUnitPrice, quantity);
		if (lineTotal != expectedLineTotal) {
			throw new IllegalArgumentException("Thành tiền dòng hàng không khớp đơn giá hiện hành và số lượng.");
		}
		boolean expectedPriceChanged = unitPriceAtAdd != currentUnitPrice;
		if (priceChanged != expectedPriceChanged) {
			throw new IllegalArgumentException("Cờ thay đổi giá không khớp giữa đơn giá lúc thêm và đơn giá hiện hành.");
		}
		lineError = (lineError == null || lineError.isBlank()) ? null : lineError.trim();
	}

	public boolean hasStockIssue() {
		return quantity > currentStock;
	}

	public boolean hasError() {
		return lineError != null;
	}

	public boolean isCheckoutReady() {
		return sellable && !hasStockIssue() && !hasError();
	}

	private static String requireNonBlank(String value, String message) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(message);
		}
		return value.trim();
	}

}
