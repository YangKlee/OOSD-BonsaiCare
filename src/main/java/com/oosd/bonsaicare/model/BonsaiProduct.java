package com.oosd.bonsaicare.model;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import javax.money.MonetaryAmount;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.salespointframework.catalog.Product;
import org.salespointframework.quantity.Metric;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;

/**
 * Thực thể sản phẩm chăm sóc cây cảnh kế thừa {@link Product} của Salespoint (chiến lược SINGLE_TABLE).
 */
@Entity
public class BonsaiProduct extends Product {

	@Column(name = "product_code", length = 30, unique = true, updatable = false)
	private String productCode;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "category", length = 30)
	private ProductCategory category;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "sale_unit", length = 20)
	private SaleUnit saleUnit;

	@Column(name = "packaging_spec", length = 100)
	private String packagingSpec;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "product_plant_type", joinColumns = @JoinColumn(name = "product_id"))
	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "plant_type", length = 40, nullable = false)
	private Set<PlantType> suitablePlantTypes = new LinkedHashSet<>();

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "product_care_purpose", joinColumns = @JoinColumn(name = "product_id"))
	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "care_purpose", length = 40, nullable = false)
	private Set<CarePurpose> carePurposes = new LinkedHashSet<>();

	@Column(name = "expiry_date")
	private LocalDate expiryDate;

	@Column(name = "description", length = 500)
	private String description;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "business_status", length = 20)
	private ProductStatus businessStatus = ProductStatus.ACTIVE;

	@SuppressWarnings("deprecation")
	protected BonsaiProduct() {
		super();
	}

	public BonsaiProduct(
			String productCode,
			String name,
			MonetaryAmount price,
			ProductCategory category,
			SaleUnit saleUnit,
			String packagingSpec,
			Set<PlantType> suitablePlantTypes,
			Set<CarePurpose> carePurposes,
			LocalDate expiryDate,
			String description) {
		super(validateName(name), validatePositiveVndPrice(price), Metric.UNIT);
		this.productCode = normalizeAndValidateProductCode(productCode);
		this.category = Objects.requireNonNull(category, "Nhóm hàng không được để trống");
		this.saleUnit = Objects.requireNonNull(saleUnit, "Đơn vị bán không được để trống");
		this.packagingSpec = validatePackagingSpec(packagingSpec);
		validateExpiryDateForCategory(category, expiryDate);
		this.expiryDate = expiryDate;
		setSuitablePlantTypes(suitablePlantTypes);
		setCarePurposes(carePurposes);
		setDescription(description);
		this.businessStatus = ProductStatus.ACTIVE;
		addCategory(category.name());
	}

	public void updateClassificationAndExpiry(
			ProductCategory category,
			SaleUnit saleUnit,
			String packagingSpec,
			LocalDate expiryDate) {
		ProductCategory newCategory = Objects.requireNonNull(category, "Nhóm hàng không được để trống");
		SaleUnit newSaleUnit = Objects.requireNonNull(saleUnit, "Đơn vị bán không được để trống");
		String newPackagingSpec = validatePackagingSpec(packagingSpec);
		validateExpiryDateForCategory(newCategory, expiryDate);

		if (this.category != newCategory) {
			if (this.category != null) {
				removeCategory(this.category.name());
			}
			addCategory(newCategory.name());
			this.category = newCategory;
		}
		this.saleUnit = newSaleUnit;
		this.packagingSpec = newPackagingSpec;
		this.expiryDate = expiryDate;
	}

	public void discontinue() {
		this.businessStatus = ProductStatus.INACTIVE;
	}

	public void reactivate(LocalDate today) {
		Objects.requireNonNull(today, "Ngày hiện tại không được để trống");
		if (category.requiresExpiryDate() && expiryDate == null) {
			throw new IllegalStateException("Sản phẩm phân bón bắt buộc có hạn sử dụng trước khi mở bán lại");
		}
		if (expiryDate != null && expiryDate.isBefore(today)) {
			throw new IllegalStateException("Sản phẩm đã hết hạn sử dụng (" + expiryDate + "), không thể mở bán lại");
		}
		this.businessStatus = ProductStatus.ACTIVE;
	}

	public ExpiryStatus getExpiryStatus(LocalDate today) {
		Objects.requireNonNull(today, "Ngày hiện tại không được để trống");
		if (expiryDate == null) {
			return ExpiryStatus.NOT_APPLICABLE;
		}
		return today.isAfter(expiryDate) ? ExpiryStatus.EXPIRED : ExpiryStatus.VALID;
	}

	public boolean isExpiredOn(LocalDate today) {
		return getExpiryStatus(today) == ExpiryStatus.EXPIRED;
	}

	public boolean isSellableOn(LocalDate today) {
		Objects.requireNonNull(today, "Ngày hiện tại không được để trống");
		return businessStatus == ProductStatus.ACTIVE
				&& (!category.requiresExpiryDate() || expiryDate != null)
				&& !isExpiredOn(today);
	}

	public long getPriceVnd() {
		return BonsaiCurrencies.toVndLong(getPrice());
	}

	public String getProductCode() {
		return productCode;
	}

	public ProductCategory getCategory() {
		return category;
	}

	public void setCategory(ProductCategory category) {
		updateClassificationAndExpiry(category, this.saleUnit, this.packagingSpec, this.expiryDate);
	}

	public SaleUnit getSaleUnit() {
		return saleUnit;
	}

	public String getPackagingSpec() {
		return packagingSpec;
	}

	public Set<PlantType> getSuitablePlantTypes() {
		return Collections.unmodifiableSet(suitablePlantTypes);
	}

	public void setSuitablePlantTypes(Set<PlantType> suitablePlantTypes) {
		if (suitablePlantTypes == null || suitablePlantTypes.isEmpty()) {
			throw new IllegalArgumentException("Phải chọn ít nhất 01 loại cây phù hợp");
		}
		for (PlantType type : suitablePlantTypes) {
			if (type == null) {
				throw new IllegalArgumentException("Loại cây phù hợp không được chứa giá trị null");
			}
		}
		if (suitablePlantTypes.contains(PlantType.GENERAL) && suitablePlantTypes.size() > 1) {
			throw new IllegalArgumentException("Loại cây 'Dùng chung' không được chọn kèm loại cây cụ thể khác");
		}
		this.suitablePlantTypes = new LinkedHashSet<>(suitablePlantTypes);
	}

	public Set<CarePurpose> getCarePurposes() {
		return Collections.unmodifiableSet(carePurposes);
	}

	public void setCarePurposes(Set<CarePurpose> carePurposes) {
		if (carePurposes == null || carePurposes.isEmpty()) {
			throw new IllegalArgumentException("Phải chọn ít nhất 01 mục đích chăm sóc");
		}
		for (CarePurpose purpose : carePurposes) {
			if (purpose == null) {
				throw new IllegalArgumentException("Mục đích chăm sóc không được chứa giá trị null");
			}
		}
		this.carePurposes = new LinkedHashSet<>(carePurposes);
	}

	public LocalDate getExpiryDate() {
		return expiryDate;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		if (description == null || description.isBlank()) {
			this.description = null;
			return;
		}
		String trimmed = description.trim();
		if (trimmed.length() > 500) {
			throw new IllegalArgumentException("Mô tả sản phẩm tối đa 500 ký tự");
		}
		this.description = trimmed;
	}

	public ProductStatus getBusinessStatus() {
		return businessStatus;
	}

	private static String normalizeAndValidateProductCode(String productCode) {
		if (productCode == null || productCode.isBlank()) {
			throw new IllegalArgumentException("Mã sản phẩm không được để trống");
		}
		String normalized = productCode.trim().toUpperCase(Locale.ROOT);
		if (normalized.length() > 30) {
			throw new IllegalArgumentException("Mã sản phẩm tối đa 30 ký tự");
		}
		return normalized;
	}

	private static String validateName(String name) {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("Tên sản phẩm không được để trống");
		}
		String trimmed = name.trim();
		if (trimmed.length() > 150) {
			throw new IllegalArgumentException("Tên sản phẩm tối đa 150 ký tự");
		}
		return trimmed;
	}

	private static MonetaryAmount validatePositiveVndPrice(MonetaryAmount price) {
		long vnd = BonsaiCurrencies.toVndLong(price);
		if (vnd <= 0) {
			throw new IllegalArgumentException("Giá bán phải lớn hơn 0 VND");
		}
		return price;
	}

	private static String validatePackagingSpec(String packagingSpec) {
		if (packagingSpec == null || packagingSpec.isBlank()) {
			throw new IllegalArgumentException("Quy cách đóng gói không được để trống");
		}
		String trimmed = packagingSpec.trim();
		if (trimmed.length() > 100) {
			throw new IllegalArgumentException("Quy cách đóng gói tối đa 100 ký tự");
		}
		return trimmed;
	}

	private static void validateExpiryDateForCategory(ProductCategory category, LocalDate expiryDate) {
		if (category.requiresExpiryDate() && expiryDate == null) {
			throw new IllegalArgumentException("Sản phẩm thuộc nhóm Phân bón bắt buộc phải có hạn sử dụng");
		}
		if (!category.supportsExpiryDate() && expiryDate != null) {
			throw new IllegalArgumentException("Sản phẩm nhóm " + category.getDisplayName() + " không áp dụng hạn sử dụng");
		}
	}

}
