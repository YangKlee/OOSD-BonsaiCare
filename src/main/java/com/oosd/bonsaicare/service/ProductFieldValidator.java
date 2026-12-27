package com.oosd.bonsaicare.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import com.oosd.bonsaicare.dto.ProductUpdateRequest;
import com.oosd.bonsaicare.exception.InvalidExpiryDateException;
import com.oosd.bonsaicare.exception.InvalidProductException;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;

/**
 * Thành phần chuyên trách kiểm tra, chuẩn hóa thuộc tính sản phẩm và cưỡng chế khóa bất biến
 * (SRP cho {@link ProductService}, {@code BR-PRD-01..07}, {@code D3}, {@code D4}, {@code D6}).
 */
final class ProductFieldValidator {

	private static final Pattern PRODUCT_CODE_PATTERN = Pattern.compile("^[A-Z0-9_-]{3,30}$");
	private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	String normalizeAndValidateProductCode(String rawCode) {
		if (rawCode == null || rawCode.isBlank()) {
			throw new InvalidProductException("productCode", "Mã sản phẩm không được để trống");
		}
		String normalized = rawCode.trim().toUpperCase(Locale.ROOT);
		if (!PRODUCT_CODE_PATTERN.matcher(normalized).matches()) {
			throw new InvalidProductException(
					"productCode",
					"Mã sản phẩm phải từ 3 đến 30 ký tự và chỉ chứa chữ cái, chữ số, dấu gạch dưới (_) hoặc gạch ngang (-)");
		}
		return normalized;
	}

	String validateName(String rawName) {
		if (rawName == null || rawName.isBlank()) {
			throw new InvalidProductException("name", "Tên sản phẩm không được để trống");
		}
		String trimmed = rawName.trim();
		if (trimmed.length() < 2 || trimmed.length() > 150) {
			throw new InvalidProductException("name", "Tên sản phẩm phải từ 2 đến 150 ký tự");
		}
		return trimmed;
	}

	long validatePrice(Long price) {
		if (price == null || price <= 0L) {
			throw new InvalidProductException("price", "Giá bán phải là số nguyên dương lớn hơn 0 VND");
		}
		return price;
	}

	ProductCategory requireCategory(ProductCategory category) {
		if (category == null) {
			throw new InvalidProductException("category", "Vui lòng chọn nhóm hàng");
		}
		return category;
	}

	SaleUnit requireSaleUnit(SaleUnit saleUnit) {
		if (saleUnit == null) {
			throw new InvalidProductException("saleUnit", "Vui lòng chọn đơn vị bán");
		}
		return saleUnit;
	}

	String validatePackagingSpec(String rawPackagingSpec) {
		if (rawPackagingSpec == null || rawPackagingSpec.isBlank()) {
			throw new InvalidProductException("packagingSpec", "Quy cách đóng gói không được để trống");
		}
		String trimmed = rawPackagingSpec.trim();
		if (trimmed.length() < 2 || trimmed.length() > 100) {
			throw new InvalidProductException("packagingSpec", "Quy cách đóng gói phải từ 2 đến 100 ký tự");
		}
		return trimmed;
	}

	Set<PlantType> validateSuitablePlantTypes(Set<PlantType> suitablePlantTypes) {
		if (suitablePlantTypes == null || suitablePlantTypes.isEmpty()) {
			throw new InvalidProductException("suitablePlantTypes", "Phải chọn ít nhất 01 loại cây phù hợp");
		}
		for (PlantType plantType : suitablePlantTypes) {
			if (plantType == null) {
				throw new InvalidProductException("suitablePlantTypes", "Loại cây phù hợp không được chứa giá trị rỗng");
			}
		}
		if (suitablePlantTypes.contains(PlantType.GENERAL) && suitablePlantTypes.size() > 1) {
			throw new InvalidProductException(
					"suitablePlantTypes",
					"Loại cây 'Dùng chung' không được chọn kèm loại cây cụ thể khác");
		}
		return new LinkedHashSet<>(suitablePlantTypes);
	}

	Set<CarePurpose> validateCarePurposes(Set<CarePurpose> carePurposes) {
		if (carePurposes == null || carePurposes.isEmpty()) {
			throw new InvalidProductException("carePurposes", "Phải chọn ít nhất 01 mục đích chăm sóc");
		}
		for (CarePurpose carePurpose : carePurposes) {
			if (carePurpose == null) {
				throw new InvalidProductException("carePurposes", "Mục đích chăm sóc không được chứa giá trị rỗng");
			}
		}
		return new LinkedHashSet<>(carePurposes);
	}

	String validateAndNormalizeDescription(String rawDescription) {
		if (rawDescription == null || rawDescription.isBlank()) {
			return null;
		}
		String trimmed = rawDescription.trim();
		if (trimmed.length() > 500) {
			throw new InvalidProductException("description", "Mô tả sản phẩm tối đa 500 ký tự");
		}
		return trimmed;
	}

	LocalDate validateAndNormalizeExpiryDate(
			ProductCategory category,
			LocalDate expiryDate,
			LocalDate today) {
		Objects.requireNonNull(category, "Nhóm hàng không được để trống");
		Objects.requireNonNull(today, "Ngày hiện tại không được để trống");
		if (!category.supportsExpiryDate()) {
			return null;
		}
		if (category.requiresExpiryDate() && expiryDate == null) {
			throw new InvalidExpiryDateException("Sản phẩm nhóm Phân bón bắt buộc phải nhập hạn sử dụng");
		}
		if (expiryDate != null && expiryDate.isBefore(today)) {
			throw new InvalidExpiryDateException(
					"Hạn sử dụng phải lớn hơn hoặc bằng ngày hiện tại (" + today.format(DATE_FORMATTER) + ")");
		}
		return expiryDate;
	}

	void validateReactivationExpiry(BonsaiProduct product, LocalDate today) {
		Objects.requireNonNull(product, "Sản phẩm không được để trống");
		Objects.requireNonNull(today, "Ngày hiện tại không được để trống");
		LocalDate expiryDate = product.getExpiryDate();
		if (product.getCategory().requiresExpiryDate() && expiryDate == null) {
			throw new InvalidExpiryDateException(
					"Sản phẩm phân bón bắt buộc có hạn sử dụng trước khi mở bán lại. Hãy tạo mã mới cho lô hàng mới.");
		}
		if (expiryDate != null && expiryDate.isBefore(today)) {
			throw new InvalidExpiryDateException(
					"Sản phẩm đã hết hạn sử dụng (" + expiryDate.format(DATE_FORMATTER)
							+ "), không thể mở bán lại. Hãy tạo mã mới cho lô hàng mới.");
		}
	}

	void rejectProductCodeModification(BonsaiProduct existing, String incomingProductCode) {
		if (incomingProductCode == null) {
			return;
		}
		String normalizedIncoming = incomingProductCode.trim().toUpperCase(Locale.ROOT);
		if (!existing.getProductCode().equals(normalizedIncoming)) {
			throw new InvalidProductException(
					"productCode",
					"Mã sản phẩm là bất biến và không được phép chỉnh sửa sau khi tạo");
		}
	}

	void enforceLockedFieldsUnchanged(BonsaiProduct existing, ProductUpdateRequest request) {
		if (!Objects.equals(existing.getCategory(), request.getCategory())) {
			throw new InvalidProductException(
					"category",
					"Sản phẩm đã có tồn kho hoặc giao dịch, không được sửa nhóm hàng; vui lòng tạo mã sản phẩm mới");
		}
		if (!Objects.equals(existing.getSaleUnit(), request.getSaleUnit())) {
			throw new InvalidProductException(
					"saleUnit",
					"Sản phẩm đã có tồn kho hoặc giao dịch, không được sửa đơn vị bán; vui lòng tạo mã sản phẩm mới");
		}
		String incomingSpec = request.getPackagingSpec() == null ? null : request.getPackagingSpec().trim();
		if (!Objects.equals(existing.getPackagingSpec(), incomingSpec)) {
			throw new InvalidProductException(
					"packagingSpec",
					"Sản phẩm đã có tồn kho hoặc giao dịch, không được sửa quy cách đóng gói; vui lòng tạo mã sản phẩm mới");
		}
		if (!Objects.equals(existing.getExpiryDate(), request.getExpiryDate())) {
			throw new InvalidProductException(
					"expiryDate",
					"Sản phẩm đã có tồn kho hoặc giao dịch, không được sửa hạn sử dụng; vui lòng ngừng bán mã cũ và tạo mã mới cho lô mới");
		}
	}

}
