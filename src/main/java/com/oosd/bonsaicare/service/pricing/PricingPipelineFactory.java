package com.oosd.bonsaicare.service.pricing;

import java.util.Objects;

import org.springframework.stereotype.Component;

import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;

/**
 * Simple Factory lắp ráp chuỗi tính giá {@link PriceCalculator} thống nhất giữa các tầng nghiệp vụ.
 *
 * <p>Thứ tự bọc Decorator luôn cố định:
 * {@code BaseOrderPriceCalculator -> Voucher Decorator (nếu có) -> OrderThresholdDiscountDecorator (nếu đang bật)}.
 *
 * <p>Factory luôn đọc mới bản ghi singleton {@link OrderThresholdPolicy} từ
 * {@link OrderThresholdPolicyRepository#findTopByOrderByIdAsc()} ở mỗi lượt gọi (không lưu đệm
 * trong bộ nhớ) để mọi chỉnh sửa chính sách ngưỡng của quản lý có hiệu lực ngay lập tức mà không
 * cần khởi động lại ứng dụng ({@code D8}).
 *
 * <p>Tham số {@code nullableVoucher} được giả định là {@code null} hoặc đã được tầng nghiệp vụ
 * ({@code VoucherService}) xác thực tính hợp lệ trước đó; factory không kiểm tra lại thời hạn
 * hiệu lực hay ném ngoại lệ nghiệp vụ voucher.
 */
@Component
public class PricingPipelineFactory {

	private final OrderThresholdPolicyRepository thresholdPolicyRepository;

	public PricingPipelineFactory(OrderThresholdPolicyRepository thresholdPolicyRepository) {
		this.thresholdPolicyRepository = Objects.requireNonNull(
				thresholdPolicyRepository,
				"OrderThresholdPolicyRepository không được để trống.");
	}

	/**
	 * Dựng chuỗi {@link PriceCalculator} động theo voucher đã xác thực và chính sách ngưỡng hiện hành trong CSDL.
	 *
	 * @param nullableVoucher voucher đã được xác thực hợp lệ, hoặc {@code null} nếu không áp voucher
	 * @return bộ tính giá hoàn chỉnh dưới kiểu trừu tượng {@link PriceCalculator}
	 */
	public PriceCalculator buildCalculator(Voucher nullableVoucher) {
		PriceCalculator calculator = new BaseOrderPriceCalculator();
		if (nullableVoucher != null) {
			DiscountType discountType = Objects.requireNonNull(
					nullableVoucher.getDiscountType(),
					"Loại giảm giá của voucher không được để trống.");
			calculator = switch (discountType) {
				case PERCENTAGE -> new PercentageVoucherDecorator(calculator, nullableVoucher);
				case FIXED_AMOUNT -> new FixedAmountVoucherDecorator(calculator, nullableVoucher);
			};
		}

		OrderThresholdPolicy activePolicy = thresholdPolicyRepository.findTopByOrderByIdAsc()
				.filter(policy -> policy.isEnabled() && policy.getDiscountAmount() > 0L)
				.orElse(null);
		if (activePolicy != null) {
			calculator = new OrderThresholdDiscountDecorator(calculator, activePolicy);
		}

		return calculator;
	}

}
