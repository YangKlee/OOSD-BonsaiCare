package com.oosd.bonsaicare.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Ngoại lệ ném ra khi quản lý yêu cầu ngừng kinh doanh một sản phẩm đã ở trạng thái {@code INACTIVE}
 * (BR-PRD-04, SDD §6.3).
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class ProductAlreadyInactiveException extends BusinessRuleException {

	public static final String ERROR_CODE = "PRODUCT_ALREADY_INACTIVE";

	/**
	 * Tạo ngoại lệ với thông báo nghiệp vụ tiếng Việt.
	 *
	 * @param message thông báo mô tả sản phẩm đã ngừng kinh doanh
	 */
	public ProductAlreadyInactiveException(String message) {
		super(ERROR_CODE, message);
	}

}
