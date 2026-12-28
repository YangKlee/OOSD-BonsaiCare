package com.oosd.bonsaicare.service;

import java.sql.SQLException;
import java.util.Locale;
import java.util.Set;

import org.hibernate.exception.ConstraintViolationException;

/**
 * Bộ chuyển đổi ngoại lệ ràng buộc duy nhất CSDL cho mã sản phẩm ({@code product_code}) trên cả H2 và MySQL
 * (SRP cho {@link ProductService}, {@code TC-PRD-03}).
 */
final class ProductConstraintTranslator {

	private static final Set<String> UNRELATED_UNIQUE_TABLES = Set.of(
			"unique_inventory_item",
			"stock_receipt",
			"voucher",
			"user_account");

	private ProductConstraintTranslator() {
	}

	/**
	 * Chuẩn hóa chuỗi thông báo lỗi trùng mã sản phẩm ({@code TC-PRD-03}).
	 */
	static String duplicateProductCodeMessage(String normalizedCode) {
		return "Mã sản phẩm '" + normalizedCode
				+ "' đã tồn tại, vui lòng nhập mã khác hoặc tạo mã riêng cho quy cách/lô mới";
	}

	/**
	 * Nhận diện ngoại lệ vi phạm ràng buộc duy nhất trên cột {@code product_code} (H2, MySQL hoặc constraint name).
	 */
	static boolean isDuplicateProductCodeViolation(Throwable ex) {
		for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
			if (cause instanceof ConstraintViolationException cve) {
				if (mentionsProductCode(cve.getConstraintName())) {
					return true;
				}
				if (isProductCodeUniqueSqlException(cve.getSQLException())) {
					return true;
				}
			}
			if (cause instanceof SQLException sqlEx && isProductCodeUniqueSqlException(sqlEx)) {
				return true;
			}
			if (mentionsProductCode(cause.getMessage())) {
				return true;
			}
		}
		return false;
	}

	private static boolean isProductCodeUniqueSqlException(SQLException sqlEx) {
		if (sqlEx == null) {
			return false;
		}
		String sqlState = sqlEx.getSQLState();
		boolean isUniqueViolation = "23505".equals(sqlState)
				|| ("23000".equals(sqlState) && sqlEx.getErrorCode() == 1062);
		if (!isUniqueViolation) {
			return false;
		}
		String message = sqlEx.getMessage();
		if (message == null) {
			return true;
		}
		String lowered = message.toLowerCase(Locale.ROOT);
		for (String table : UNRELATED_UNIQUE_TABLES) {
			if (lowered.contains(table)) {
				return false;
			}
		}
		return true;
	}

	private static boolean mentionsProductCode(String text) {
		if (text == null || text.isBlank()) {
			return false;
		}
		String lowered = text.toLowerCase(Locale.ROOT);
		return lowered.contains("product_code") || lowered.contains("uk_product_code");
	}

}
