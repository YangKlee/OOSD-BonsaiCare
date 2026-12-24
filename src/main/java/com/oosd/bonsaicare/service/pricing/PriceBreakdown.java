package com.oosd.bonsaicare.service.pricing;

import java.util.ArrayList;
import java.util.List;

/**
 * Value Object bất biến tích lũy kết quả tính giá qua từng tầng Decorator.
 * Dùng tên thành phần {@code discounts} theo hợp đồng {@code TASK-46} (ưu tiên hơn tên {@code appliedDiscounts}
 * trong bản vẽ sơ lược {@code t05_03}), đảm bảo danh sách bất biến và kẹp không âm
 * {@code payableTotal = Math.max(0L, subtotalAmount - totalDiscountAmount)}.
 *
 * @param subtotalAmount tạm tính gốc (số nguyên VND, không âm)
 * @param totalDiscountAmount tổng số tiền của các dòng giảm giá (số nguyên VND, không âm)
 * @param payableTotal tổng tiền phải thanh toán (số nguyên VND, không âm)
 * @param discounts danh sách bất biến các khoản giảm giá đã áp dụng theo đúng thứ tự
 */
public record PriceBreakdown(
		long subtotalAmount,
		long totalDiscountAmount,
		long payableTotal,
		List<AppliedDiscount> discounts) {

	/**
	 * Kiểm tra số tiền phải trả và đối chiếu tổng giảm với từng khoản giảm (EX05-BR05).
	 *
	 * @throws IllegalArgumentException nếu số tiền âm hoặc các tổng tiền không khớp
	 * @throws NullPointerException nếu danh sách chứa khoản giảm {@code null}
	 * @throws ArithmeticException nếu tổng các khoản giảm vượt phạm vi {@code long}
	 */
	public PriceBreakdown {
		if (subtotalAmount < 0L) {
			throw new IllegalArgumentException("Tạm tính đơn hàng không được nhỏ hơn 0 VND.");
		}
		if (totalDiscountAmount < 0L) {
			throw new IllegalArgumentException("Tổng tiền giảm giá không được nhỏ hơn 0 VND.");
		}
		if (payableTotal != Math.max(0L, subtotalAmount - totalDiscountAmount)) {
			throw new IllegalArgumentException("Số tiền phải thanh toán không khớp với tạm tính và tổng giảm giá.");
		}
		discounts = (discounts == null) ? List.of() : List.copyOf(discounts);
		long discountSum = 0L;
		for (AppliedDiscount discount : discounts) {
			discountSum = Math.addExact(discountSum, discount.amount());
		}
		if (discountSum != totalDiscountAmount) {
			throw new IllegalArgumentException("Tổng tiền giảm giá không khớp với các khoản giảm đã áp dụng.");
		}
	}

	/**
	 * Khởi tạo kết quả tính giá ban đầu khi chưa áp dụng bất kỳ khoản giảm giá nào.
	 *
	 * @param subtotalAmount tạm tính gốc (số nguyên VND, không âm)
	 * @return {@code PriceBreakdown} gốc với tổng giảm bằng {@code 0}
	 */
	public static PriceBreakdown ofBase(long subtotalAmount) {
		return new PriceBreakdown(subtotalAmount, 0L, subtotalAmount, List.of());
	}

	/**
	 * Trả về {@code PriceBreakdown} mới đã cộng dồn khoản giảm giá hợp lệ; bỏ qua (trả về {@code this})
	 * nếu {@code discount} là {@code null} hoặc có số tiền không dương.
	 *
	 * @param discount khoản giảm giá cần bổ sung
	 * @return bản chụp kết quả mới hoặc chính đối tượng hiện tại nếu bỏ qua
	 */
	public PriceBreakdown withDiscount(AppliedDiscount discount) {
		if (discount == null || discount.amount() <= 0L) {
			return this;
		}
		long nextTotalDiscount = Math.addExact(this.totalDiscountAmount, discount.amount());
		long nextPayableTotal = Math.max(0L, this.subtotalAmount - nextTotalDiscount);
		List<AppliedDiscount> nextDiscounts = new ArrayList<>(this.discounts.size() + 1);
		nextDiscounts.addAll(this.discounts);
		nextDiscounts.add(discount);
		return new PriceBreakdown(this.subtotalAmount, nextTotalDiscount, nextPayableTotal, nextDiscounts);
	}

}
