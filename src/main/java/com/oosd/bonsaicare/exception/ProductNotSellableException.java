package com.oosd.bonsaicare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Ngoại lệ ném ra khi sản phẩm không ở trạng thái {@code ACTIVE} nên không được phép thêm vào giỏ
 * hoặc thanh toán tại quầy (BR-02, D6, SDD §6.3).
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class ProductNotSellableException extends BusinessRuleException {

	public static final String ERROR_CODE = "PRODUCT_NOT_SELLABLE";

	/**
	 * Tạo ngoại lệ với thông báo nghiệp vụ tiếng Việt.
	 *
	 * @param message thông báo lý do sản phẩm không thể bán
	 */
	public ProductNotSellableException(String message) {
		super(ERROR_CODE, message);
	}

	/**
	 * Tạo ngoại lệ kèm nguyên nhân gốc phục vụ ghi log nội bộ.
	 *
	 * @param message thông báo lý do sản phẩm không thể bán
	 * @param cause ngoại lệ gốc (không hiển thị ra giao diện)
	 */
	public ProductNotSellableException(String message, Throwable cause) {
		super(ERROR_CODE, message, cause);
	}

}
