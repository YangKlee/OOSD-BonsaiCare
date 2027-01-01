package com.oosd.bonsaicare.service.payment;

import com.oosd.bonsaicare.exception.InvalidPaymentException;
import com.oosd.bonsaicare.model.PaymentMethodType;

/**
 * Hợp đồng chiến lược thanh toán mô phỏng tại quầy theo Strategy Pattern (PAY-BR01..06, D18).
 */
public interface PaymentStrategy {

	/**
	 * Trả về loại phương thức thanh toán mà chiến lược này hỗ trợ.
	 *
	 * @return loại phương thức thanh toán tương ứng
	 */
	PaymentMethodType getSupportedMethod();

	/**
	 * Kiểm tra chiến lược hiện tại có hỗ trợ loại phương thức thanh toán truyền vào hay không.
	 *
	 * @param type loại phương thức cần kiểm tra
	 * @return {@code true} nếu hỗ trợ, ngược lại {@code false}
	 */
	default boolean supports(PaymentMethodType type) {
		return type != null && getSupportedMethod() == type;
	}

	/**
	 * Kiểm tra thuần túy dữ liệu đầu vào thanh toán (không tác dụng phụ, không khóa kho, không tạo đơn).
	 *
	 * @param request dữ liệu thanh toán cần kiểm tra
	 * @throws InvalidPaymentException nếu dữ liệu thanh toán không hợp lệ
	 */
	void validate(PaymentRequest request);

	/**
	 * Thực thi mô phỏng thanh toán sau khi xác minh đầy đủ tiền điều kiện.
	 *
	 * @param request dữ liệu thanh toán
	 * @return kết quả thực thi đã che toàn bộ thông tin thẻ nhạy cảm theo chuẩn PCI
	 * @throws InvalidPaymentException nếu dữ liệu thanh toán không hợp lệ
	 */
	PaymentExecutionResult process(PaymentRequest request);

}
