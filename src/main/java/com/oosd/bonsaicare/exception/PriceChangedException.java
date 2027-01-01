package com.oosd.bonsaicare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Ngoại lệ ném ra khi giá sản phẩm trong cơ sở dữ liệu đã thay đổi so với giá chụp trong giỏ hàng
 * lúc xác nhận thanh toán (D10, SDD §6.3).
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class PriceChangedException extends BusinessRuleException {

	public static final String ERROR_CODE = "PRICE_CHANGED";

	/**
	 * Tạo ngoại lệ với thông báo tiếng Việt yêu cầu nhân viên kiểm tra và xác nhận lại giá mới.
	 *
	 * @param message thông báo mô tả chênh lệch giá cũ và giá mới
	 */
	public PriceChangedException(String message) {
		super(ERROR_CODE, message);
	}

}
