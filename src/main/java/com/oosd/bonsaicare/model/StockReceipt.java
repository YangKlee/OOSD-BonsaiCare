package com.oosd.bonsaicare.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Chứng từ nhập kho bất biến (append-only).
 */
@Entity
@Table(
		name = "stock_receipt",
		uniqueConstraints = @UniqueConstraint(name = "uk_stock_receipt_number", columnNames = "receipt_number"),
		indexes = @Index(name = "idx_stock_receipt_product_received_at", columnList = "product_id, received_at"))
public class StockReceipt {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "receipt_number", length = 36, nullable = false, updatable = false)
	private String receiptNumber;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "product_id", nullable = false, updatable = false)
	private BonsaiProduct product;

	@Column(name = "product_code", length = 30, nullable = false, updatable = false)
	private String productCode;

	@Column(name = "product_name", length = 150, nullable = false, updatable = false)
	private String productName;

	@Column(name = "quantity", nullable = false, updatable = false)
	private int quantity;

	@Column(name = "stock_before", nullable = false, updatable = false)
	private int stockBefore;

	@Column(name = "stock_after", nullable = false, updatable = false)
	private int stockAfter;

	@Column(name = "performed_by", length = 30, nullable = false, updatable = false)
	private String performedBy;

	@Column(name = "received_at", nullable = false, updatable = false)
	private LocalDateTime receivedAt;

	@Column(name = "receipt_note", length = 255, updatable = false)
	private String receiptNote;

	protected StockReceipt() {
	}

	public StockReceipt(
			BonsaiProduct product,
			int quantity,
			int stockBefore,
			String performedBy,
			LocalDateTime receivedAt,
			String receiptNote) {
		this.product = Objects.requireNonNull(product, "Sản phẩm nhập kho không được để trống");
		if (quantity <= 0) {
			throw new IllegalArgumentException("Số lượng nhập kho phải lớn hơn 0");
		}
		if (stockBefore < 0) {
			throw new IllegalArgumentException("Tồn kho trước khi nhập không được âm");
		}
		if (performedBy == null || performedBy.isBlank()) {
			throw new IllegalArgumentException("Người thực hiện nhập kho không được để trống");
		}
		String trimmedPerformer = performedBy.trim();
		if (trimmedPerformer.length() > 30) {
			throw new IllegalArgumentException("Tên người thực hiện tối đa 30 ký tự");
		}
		String normalizedNote = normalizeNote(receiptNote);

		this.receiptNumber = UUID.randomUUID().toString();
		this.productCode = product.getProductCode();
		this.productName = product.getName();
		this.quantity = quantity;
		this.stockBefore = stockBefore;
		this.stockAfter = Math.addExact(stockBefore, quantity);
		this.performedBy = trimmedPerformer;
		this.receivedAt = Objects.requireNonNull(receivedAt, "Thời điểm nhập kho không được để trống");
		this.receiptNote = normalizedNote;
	}

	private static String normalizeNote(String receiptNote) {
		if (receiptNote == null || receiptNote.isBlank()) {
			return null;
		}
		String trimmed = receiptNote.trim();
		if (trimmed.length() > 255) {
			throw new IllegalArgumentException("Ghi chú phiếu nhập tối đa 255 ký tự");
		}
		return trimmed;
	}

	public Long getId() {
		return id;
	}

	public String getReceiptNumber() {
		return receiptNumber;
	}

	public BonsaiProduct getProduct() {
		return product;
	}

	public String getProductCode() {
		return productCode;
	}

	public String getProductName() {
		return productName;
	}

	public int getQuantity() {
		return quantity;
	}

	public int getStockBefore() {
		return stockBefore;
	}

	public int getStockAfter() {
		return stockAfter;
	}

	public String getPerformedBy() {
		return performedBy;
	}

	public LocalDateTime getReceivedAt() {
		return receivedAt;
	}

	public String getReceiptNote() {
		return receiptNote;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof StockReceipt that)) {
			return false;
		}
		return Objects.equals(receiptNumber, that.receiptNumber);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(receiptNumber);
	}

}
