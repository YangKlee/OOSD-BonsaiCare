package com.oosd.bonsaicare.service.payment;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.money.MonetaryAmount;

import org.springframework.stereotype.Service;

import com.oosd.bonsaicare.exception.InvalidPaymentException;
import com.oosd.bonsaicare.model.PaymentMethodType;

/**
 * Bộ điều phối thanh toán mô phỏng tại quầy theo Strategy Pattern (TASK-55, PAY-BR01, D18).
 * Tự động ánh xạ danh sách {@link PaymentStrategy} được inject qua constructor theo {@link PaymentMethodType}.
 */
@Service
public class PaymentProcessor {

	private final Map<PaymentMethodType, PaymentStrategy> strategies;
	private final List<PaymentMethodType> supportedMethods;

	/**
	 * Khởi tạo bộ điều phối với danh sách các chiến lược thanh toán được đăng ký trong hệ thống.
	 *
	 * @param strategyList danh sách cài đặt {@link PaymentStrategy}
	 * @throws NullPointerException nếu danh sách hoặc phần tử chiến lược là {@code null}
	 * @throws IllegalStateException nếu trùng lặp chiến lược cho cùng một {@link PaymentMethodType}
	 */
	public PaymentProcessor(List<PaymentStrategy> strategyList) {
		Objects.requireNonNull(strategyList, "Danh sách PaymentStrategy không được để trống");
		Map<PaymentMethodType, PaymentStrategy> map = new EnumMap<>(PaymentMethodType.class);
		for (PaymentStrategy strategy : strategyList) {
			Objects.requireNonNull(strategy, "PaymentStrategy không được null");
			PaymentMethodType method = Objects.requireNonNull(
					strategy.getSupportedMethod(),
					"PaymentStrategy.getSupportedMethod() không được null");
			PaymentStrategy existing = map.putIfAbsent(method, strategy);
			if (existing != null) {
				throw new IllegalStateException("Trùng lặp PaymentStrategy cho phương thức thanh toán: " + method);
			}
		}
		this.supportedMethods = List.copyOf(map.keySet());
		this.strategies = Map.copyOf(map);
	}

	public List<PaymentMethodType> getSupportedMethods() {
		return supportedMethods;
	}

	public QrPaymentPreview generateQrPreview(MonetaryAmount totalAmount, String qrTransferReference) {
		PaymentStrategy strategy = resolve(PaymentMethodType.BANK_TRANSFER_QR);
		if (!(strategy instanceof BankTransferQrPaymentStrategy qrStrategy)) {
			throw new InvalidPaymentException(
					"methodType",
					"Chiến lược chuyển khoản QR không hỗ trợ tạo mã xem trước.");
		}
		return qrStrategy.generatePreview(totalAmount, qrTransferReference);
	}

	/**
	 * Tìm chiến lược tương ứng với phương thức thanh toán tại quầy.
	 *
	 * @param methodType loại phương thức thanh toán
	 * @return chiến lược xử lý tương ứng
	 * @throws InvalidPaymentException nếu thiếu phương thức hoặc phương thức không được hỗ trợ tại quầy
	 */
	public PaymentStrategy resolve(PaymentMethodType methodType) {
		if (methodType == null) {
			throw new InvalidPaymentException("methodType", "Vui lòng chọn phương thức thanh toán.");
		}
		PaymentStrategy strategy = strategies.get(methodType);
		if (strategy == null) {
			throw new InvalidPaymentException(
					"methodType",
					"Phương thức thanh toán không được hỗ trợ tại quầy: " + methodType.getDisplayName());
		}
		return strategy;
	}

	/**
	 * Xác thực thuần túy dữ liệu thanh toán trước khi khóa tồn kho hoặc tạo đơn hàng (PAY-BR04).
	 *
	 * @param request dữ liệu thanh toán cần kiểm tra
	 * @throws InvalidPaymentException nếu thiếu dữ liệu hoặc vi phạm quy tắc phương thức
	 */
	public void validate(PaymentRequest request) {
		if (request == null) {
			throw new InvalidPaymentException("Dữ liệu thanh toán không được để trống.");
		}
		resolve(request.methodType()).validate(request);
	}

	/**
	 * Xác thực và ủy quyền thực thi thanh toán cho đúng {@link PaymentStrategy}.
	 *
	 * @param request dữ liệu thanh toán
	 * @return kết quả thực thi thanh toán an toàn theo chuẩn PCI
	 * @throws InvalidPaymentException nếu dữ liệu thanh toán không hợp lệ hoặc phương thức không được hỗ trợ
	 */
	public PaymentExecutionResult process(PaymentRequest request) {
		if (request == null) {
			throw new InvalidPaymentException("Dữ liệu thanh toán không được để trống.");
		}
		return resolve(request.methodType()).process(request);
	}

}
