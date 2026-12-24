package com.oosd.bonsaicare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Ngoại lệ ném ra khi số lượng tồn kho không đủ để đáp ứng đơn hàng khi kiểm tra hoặc thanh toán
 * (BR-05, BR-06, D9, SDD §6.3).
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class InsufficientStockException extends BusinessRuleException {

	public static final String ERROR_CODE = "INSUFFICIENT_STOCK";

	/**
	 * Tạo ngoại lệ với thông báo tiếng Việt nêu rõ mặt hàng và số lượng thiếu.
	 *
	 * @param message thông báo chi tiết tình trạng thiếu tồn kho
	 */
	public InsufficientStockException(String message) {
		super(ERROR_CODE, message);
	}

	/**
	 * Tạo ngoại lệ kèm nguyên nhân gốc từ tầng kho/Salespoint.
	 *
	 * @param message thông báo chi tiết tình trạng thiếu tồn kho
	 * @param cause ngoại lệ gốc (chỉ ghi log máy chủ)
	 */
	public InsufficientStockException(String message, Throwable cause) {
		super(ERROR_CODE, message, cause);
	}

}
