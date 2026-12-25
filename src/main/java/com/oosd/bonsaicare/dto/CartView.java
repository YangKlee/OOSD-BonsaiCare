package com.oosd.bonsaicare.dto;

import java.util.List;
import java.util.Objects;

import com.oosd.bonsaicare.service.payment.QrPaymentPreview;
import com.oosd.bonsaicare.service.pricing.PriceBreakdown;

public record CartView(
		List<CartLineView> lines,
		int totalItemCount,
		PriceBreakdown priceBreakdown,
		String appliedVoucherCode,
		boolean voucherValid,
		String voucherError,
		QrPaymentPreview qrPreview,
		List<String> blockingErrors,
		boolean canCheckout) {

	public CartView {
		lines = (lines == null) ? List.of() : List.copyOf(lines);
		blockingErrors = (blockingErrors == null) ? List.of() : List.copyOf(blockingErrors);
		for (String error : blockingErrors) {
			if (error == null || error.isBlank()) {
				throw new IllegalArgumentException("Danh sách lỗi chặn checkout không được chứa chuỗi rỗng hoặc null.");
			}
		}
		Objects.requireNonNull(priceBreakdown, "Kết quả tính giá không được để trống.");

		appliedVoucherCode = normalizeOptionalText(appliedVoucherCode);
		voucherError = normalizeOptionalText(voucherError);

		int expectedTotalCount = 0;
		long expectedSubtotal = 0L;
		for (CartLineView line : lines) {
			expectedTotalCount = Math.addExact(expectedTotalCount, line.quantity());
			expectedSubtotal = Math.addExact(expectedSubtotal, line.lineTotal());
		}
		if (totalItemCount != expectedTotalCount) {
			throw new IllegalArgumentException("Tổng số lượng sản phẩm không khớp với các dòng giỏ hàng.");
		}
		if (priceBreakdown.subtotalAmount() != expectedSubtotal) {
			throw new IllegalArgumentException("Tạm tính trong PriceBreakdown không khớp tổng thành tiền dòng hàng.");
		}
		if (appliedVoucherCode == null && voucherValid) {
			throw new IllegalArgumentException("Không thể đánh dấu voucher hợp lệ khi chưa có mã voucher áp dụng.");
		}
		if (voucherError != null && voucherValid) {
			throw new IllegalArgumentException("Không thể đánh dấu voucher hợp lệ khi vẫn còn thông báo lỗi voucher.");
		}

		boolean expectedCanCheckout = !lines.isEmpty()
				&& lines.stream().allMatch(CartLineView::isCheckoutReady)
				&& voucherError == null
				&& blockingErrors.isEmpty();
		if (canCheckout != expectedCanCheckout) {
			throw new IllegalArgumentException("Cờ canCheckout không khớp với trạng thái hợp lệ của giỏ hàng.");
		}
	}

	public static CartView empty() {
		return new CartView(
				List.of(),
				0,
				PriceBreakdown.ofBase(0L),
				null,
				false,
				null,
				null,
				List.of(),
				false);
	}

	public boolean isEmpty() {
		return lines.isEmpty();
	}

	public boolean hasAppliedVoucher() {
		return appliedVoucherCode != null;
	}

	public boolean hasVoucherError() {
		return voucherError != null;
	}

	public boolean hasDiscounts() {
		return !priceBreakdown.discounts().isEmpty();
	}

	public boolean hasPriceChanges() {
		return lines.stream().anyMatch(CartLineView::priceChanged);
	}

	private static String normalizeOptionalText(String value) {
		return (value == null || value.isBlank()) ? null : value.trim();
	}

}
