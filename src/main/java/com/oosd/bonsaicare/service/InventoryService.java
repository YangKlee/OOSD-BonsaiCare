package com.oosd.bonsaicare.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.time.BusinessTime;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.dto.InventoryStockFilter;
import com.oosd.bonsaicare.dto.InventoryStockView;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;

/**
 * Dịch vụ nghiệp vụ tồn kho và lịch sử phiếu nhập, kết hợp trực tiếp
 * {@link UniqueInventory}, {@link BonsaiCatalog} và {@link BusinessTime} của Salespoint Framework.
 */
@Service
public class InventoryService {

	private final BonsaiCatalog catalog;
	private final UniqueInventory<UniqueInventoryItem> inventory;
	private final StockReceiptRepository stockReceiptRepository;
	private final BusinessTime businessTime;

	public InventoryService(
			BonsaiCatalog catalog,
			UniqueInventory<UniqueInventoryItem> inventory,
			StockReceiptRepository stockReceiptRepository,
			BusinessTime businessTime) {
		this.catalog = Objects.requireNonNull(catalog, "BonsaiCatalog không được để trống");
		this.inventory = Objects.requireNonNull(inventory, "UniqueInventory không được để trống");
		this.stockReceiptRepository = Objects.requireNonNull(stockReceiptRepository, "StockReceiptRepository không được để trống");
		this.businessTime = Objects.requireNonNull(businessTime, "BusinessTime không được để trống");
	}

	/**
	 * Tra cứu và lọc danh sách tồn kho theo trạng thái hàng ({@code all}, {@code in_stock}, {@code out_of_stock})
	 * và từ khóa tìm kiếm trên mã hoặc tên sản phẩm.
	 */
	@PreAuthorize("hasRole('MANAGER')")
	@Transactional(readOnly = true)
	public List<InventoryStockView> listInventory(String filter, String keyword) {
		InventoryStockFilter stockFilter = InventoryStockFilter.fromParam(filter);
		String loweredKeyword = normalizeKeyword(keyword).toLowerCase(Locale.ROOT);
		LocalDate today = businessTime.getTime().toLocalDate();

		Map<ProductIdentifier, Integer> stockByProductId = new HashMap<>();
		for (UniqueInventoryItem item : inventory.findAll()) {
			if (item != null && item.getProduct() != null && item.getProduct().getId() != null) {
				stockByProductId.put(
						item.getProduct().getId(),
						item.getQuantity().getAmount().intValueExact());
			}
		}

		return catalog.findAll().stream()
				.map(product -> toStockView(product, stockByProductId.getOrDefault(product.getId(), 0), today))
				.filter(view -> matchesKeyword(view, loweredKeyword))
				.filter(stockFilter::matches)
				.sorted(Comparator.comparing(InventoryStockView::productCode, String.CASE_INSENSITIVE_ORDER))
				.toList();
	}

	/**
	 * Tra cứu lịch sử phiếu nhập kho bất biến theo thứ tự mới nhất trước ({@code receivedAt DESC}),
	 * hỗ trợ tìm kiếm theo mã hoặc tên sản phẩm tại thời điểm nhập.
	 */
	@PreAuthorize("hasRole('MANAGER')")
	@Transactional(readOnly = true)
	public List<StockReceipt> listReceipts(String keyword) {
		String trimmedKeyword = normalizeKeyword(keyword);
		if (trimmedKeyword.isEmpty()) {
			return stockReceiptRepository.findAllByOrderByReceivedAtDescIdDesc();
		}
		return stockReceiptRepository
				.findByProductCodeContainingIgnoreCaseOrProductNameContainingIgnoreCaseOrderByReceivedAtDescIdDesc(
						trimmedKeyword,
						trimmedKeyword);
	}

	public static String normalizeKeyword(String keyword) {
		return keyword == null ? "" : keyword.trim();
	}

	private static boolean matchesKeyword(InventoryStockView view, String loweredKeyword) {
		if (loweredKeyword.isEmpty()) {
			return true;
		}
		return view.productCode().toLowerCase(Locale.ROOT).contains(loweredKeyword)
				|| view.name().toLowerCase(Locale.ROOT).contains(loweredKeyword);
	}

	private static InventoryStockView toStockView(BonsaiProduct product, int stockQuantity, LocalDate today) {
		return new InventoryStockView(
				product.getId(),
				product.getProductCode(),
				product.getName(),
				product.getCategory(),
				product.getSaleUnit(),
				product.getPackagingSpec(),
				stockQuantity,
				product.getBusinessStatus(),
				product.getExpiryDate(),
				product.getExpiryStatus(today));
	}

}
