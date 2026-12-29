package com.oosd.bonsaicare.service.payment;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.money.MonetaryAmount;

import org.springframework.stereotype.Service;

import com.oosd.bonsaicare.exception.InvalidPaymentException;
import com.oosd.bonsaicare.model.PaymentMethodType;

@Service
public class PaymentProcessor {

	private final Map<PaymentMethodType, PaymentStrategy> strategies;
	private final List<PaymentMethodType> supportedMethods;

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
		if (!(strategy instanceof QrPreviewGenerator qrGenerator)) {
			throw new InvalidPaymentException(
					"methodType",
					"Chiến lược chuyển khoản QR không hỗ trợ tạo mã xem trước.");
		}
		return qrGenerator.generatePreview(totalAmount, qrTransferReference);
	}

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

	public void validate(PaymentRequest request) {
		if (request == null) {
			throw new InvalidPaymentException("Dữ liệu thanh toán không được để trống.");
		}
		resolve(request.methodType()).validate(request);
	}

	public PaymentExecutionResult process(PaymentRequest request) {
		if (request == null) {
			throw new InvalidPaymentException("Dữ liệu thanh toán không được để trống.");
		}
		return resolve(request.methodType()).process(request);
	}

}
