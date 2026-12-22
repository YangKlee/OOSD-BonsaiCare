package com.oosd.bonsaicare.dto;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import org.springframework.format.annotation.DateTimeFormat;

import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Form DTO cho thao tác cập nhật sản phẩm chăm sóc cây cảnh ({@code POST /products/{id}}).
 */
public class ProductUpdateRequest {

	/**
	 * Mã sản phẩm chỉ dùng để hiển thị ở chế độ chỉ đọc và phát hiện hành vi cố tình gửi mã khác
	 * ({@code BR-PRD-01}, {@code EF-6}). Trường này không bắt buộc khi gửi request và tuyệt đối
	 * không được cập nhật vào {@link BonsaiProduct}.
	 */
	private String productCode;

	@NotBlank(message = "Tên sản phẩm không được để trống")
	@Size(min = 2, max = 150, message = "Tên sản phẩm phải từ 2 đến 150 ký tự")
	private String name;

	@NotNull(message = "Giá bán không được để trống")
	@Min(value = 1, message = "Giá bán phải là số nguyên dương lớn hơn 0 VND")
	private Long price;

	@NotNull(message = "Vui lòng chọn nhóm hàng")
	private ProductCategory category;

	@NotNull(message = "Vui lòng chọn đơn vị bán")
	private SaleUnit saleUnit;

	@NotBlank(message = "Quy cách đóng gói không được để trống")
	@Size(min = 2, max = 100, message = "Quy cách đóng gói phải từ 2 đến 100 ký tự")
	private String packagingSpec;

	@NotEmpty(message = "Phải chọn ít nhất 01 loại cây phù hợp")
	private Set<PlantType> suitablePlantTypes = new LinkedHashSet<>();

	@NotEmpty(message = "Phải chọn ít nhất 01 mục đích chăm sóc")
	private Set<CarePurpose> carePurposes = new LinkedHashSet<>();

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate expiryDate;

	@Size(max = 500, message = "Mô tả sản phẩm tối đa 500 ký tự")
	private String description;

	public ProductUpdateRequest() {
	}

	/**
	 * Khởi tạo DTO chỉnh sửa từ thực thể {@link BonsaiProduct} hiện có.
	 */
	public static ProductUpdateRequest fromEntity(BonsaiProduct product) {
		Objects.requireNonNull(product, "Sản phẩm không được để trống");
		ProductUpdateRequest request = new ProductUpdateRequest();
		request.setProductCode(product.getProductCode());
		request.setName(product.getName());
		request.setPrice(product.getPriceVnd());
		request.setCategory(product.getCategory());
		request.setSaleUnit(product.getSaleUnit());
		request.setPackagingSpec(product.getPackagingSpec());
		request.setSuitablePlantTypes(product.getSuitablePlantTypes());
		request.setCarePurposes(product.getCarePurposes());
		request.setExpiryDate(product.getExpiryDate());
		request.setDescription(product.getDescription());
		return request;
	}

	/**
	 * Khởi tạo DTO chỉnh sửa từ {@link ProductDetailView} (phục vụ Controller khi {@code open-in-view=false}).
	 */
	public static ProductUpdateRequest fromDetailView(ProductDetailView detail) {
		Objects.requireNonNull(detail, "Chi tiết sản phẩm không được để trống");
		ProductUpdateRequest request = new ProductUpdateRequest();
		request.setProductCode(detail.productCode());
		request.setName(detail.name());
		request.setPrice(detail.priceVnd());
		request.setCategory(detail.category());
		request.setSaleUnit(detail.saleUnit());
		request.setPackagingSpec(detail.packagingSpec());
		request.setSuitablePlantTypes(detail.suitablePlantTypes());
		request.setCarePurposes(detail.carePurposes());
		request.setExpiryDate(detail.expiryDate());
		request.setDescription(detail.description());
		return request;
	}

	public String getProductCode() {
		return productCode;
	}

	public void setProductCode(String productCode) {
		this.productCode = productCode == null ? null : productCode.trim();
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = normalizeBlankToNull(name);
	}

	public Long getPrice() {
		return price;
	}

	public void setPrice(Long price) {
		this.price = price;
	}

	public ProductCategory getCategory() {
		return category;
	}

	public void setCategory(ProductCategory category) {
		this.category = category;
	}

	public SaleUnit getSaleUnit() {
		return saleUnit;
	}

	public void setSaleUnit(SaleUnit saleUnit) {
		this.saleUnit = saleUnit;
	}

	public String getPackagingSpec() {
		return packagingSpec;
	}

	public void setPackagingSpec(String packagingSpec) {
		this.packagingSpec = normalizeBlankToNull(packagingSpec);
	}

	public Set<PlantType> getSuitablePlantTypes() {
		return suitablePlantTypes;
	}

	public void setSuitablePlantTypes(Set<PlantType> suitablePlantTypes) {
		this.suitablePlantTypes = suitablePlantTypes == null
				? new LinkedHashSet<>()
				: new LinkedHashSet<>(suitablePlantTypes);
	}

	public Set<CarePurpose> getCarePurposes() {
		return carePurposes;
	}

	public void setCarePurposes(Set<CarePurpose> carePurposes) {
		this.carePurposes = carePurposes == null
				? new LinkedHashSet<>()
				: new LinkedHashSet<>(carePurposes);
	}

	public LocalDate getExpiryDate() {
		return expiryDate;
	}

	public void setExpiryDate(LocalDate expiryDate) {
		this.expiryDate = expiryDate;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = normalizeBlankToNull(description);
	}

	private static String normalizeBlankToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

}
