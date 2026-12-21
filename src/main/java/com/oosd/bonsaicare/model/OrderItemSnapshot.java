package com.oosd.bonsaicare.model;

import java.util.Objects;

import org.salespointframework.catalog.Product.ProductIdentifier;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

/**
 * Bản chụp bất biến của từng dòng hàng tại thời điểm chốt đơn (BR-08).
 */
@Embeddable
public class OrderItemSnapshot {

	@Embedded
	@AttributeOverride(name = "productId", column = @Column(name = "product_id", length = 36, nullable = false))
	private ProductIdentifier productId;

	@Column(name = "product_code", length = 30, nullable = false)
	private String productCode;

	@Column(name = "product_name", length = 150, nullable = false)
	private String productName;

	@Column(name = "packaging_spec", length = 100, nullable = false)
	private String packagingSpec;

	@Column(name = "sale_unit", length = 20, nullable = false)
	private String saleUnit;

	@Column(name = "unit_price_at_sale", nullable = false)
	private long unitPriceAtSale;

	@Column(name = "quantity", nullable = false)
	private int quantity;

	@Column(name = "line_total", nullable = false)
	private long lineTotal;

	protected OrderItemSnapshot() {
	}

	public OrderItemSnapshot(
			ProductIdentifier productId,
			String productCode,
			String productName,
			String packagingSpec,
			String saleUnit,
			long unitPriceAtSale,
			int quantity) {
		this.productId = Objects.requireNonNull(productId, "ID sản phẩm không được để trống");
		this.productCode = requireText(productCode, "Mã sản phẩm", 30);
		this.productName = requireText(productName, "Tên sản phẩm", 150);
		this.packagingSpec = requireText(packagingSpec, "Quy cách đóng gói", 100);
		this.saleUnit = requireText(saleUnit, "Đơn vị bán", 20);
		if (unitPriceAtSale <= 0) {
			throw new IllegalArgumentException("Đơn giá tại thời điểm bán phải lớn hơn 0 VND");
		}
		if (quantity <= 0) {
			throw new IllegalArgumentException("Số lượng dòng hàng phải lớn hơn 0");
		}
		this.unitPriceAtSale = unitPriceAtSale;
		this.quantity = quantity;
		this.lineTotal = Math.multiplyExact(unitPriceAtSale, quantity);
	}

	public static OrderItemSnapshot fromProduct(BonsaiProduct product, int quantity) {
		Objects.requireNonNull(product, "Sản phẩm không được để trống");
		return new OrderItemSnapshot(
				product.getId(),
				product.getProductCode(),
				product.getName(),
				product.getPackagingSpec(),
				product.getSaleUnit().name(),
				product.getPriceVnd(),
				quantity);
	}

	private static String requireText(String value, String label, int maxLength) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(label + " không được để trống");
		}
		String trimmed = value.trim();
		if (trimmed.length() > maxLength) {
			throw new IllegalArgumentException(label + " tối đa " + maxLength + " ký tự");
		}
		return trimmed;
	}

	public ProductIdentifier getProductId() {
		return productId;
	}

	public String getProductCode() {
		return productCode;
	}

	public String getProductName() {
		return productName;
	}

	public String getPackagingSpec() {
		return packagingSpec;
	}

	public String getSaleUnit() {
		return saleUnit;
	}

	public long getUnitPriceAtSale() {
		return unitPriceAtSale;
	}

	public int getQuantity() {
		return quantity;
	}

	public long getLineTotal() {
		return lineTotal;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof OrderItemSnapshot that)) {
			return false;
		}
		return unitPriceAtSale == that.unitPriceAtSale
				&& quantity == that.quantity
				&& lineTotal == that.lineTotal
				&& Objects.equals(productId, that.productId)
				&& Objects.equals(productCode, that.productCode)
				&& Objects.equals(productName, that.productName)
				&& Objects.equals(packagingSpec, that.packagingSpec)
				&& Objects.equals(saleUnit, that.saleUnit);
	}

	@Override
	public int hashCode() {
		return Objects.hash(
				productId, productCode, productName, packagingSpec, saleUnit, unitPriceAtSale, quantity, lineTotal);
	}

}
