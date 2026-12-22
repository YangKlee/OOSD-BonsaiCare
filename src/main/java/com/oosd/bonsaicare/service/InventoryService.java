package com.oosd.bonsaicare.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Metric;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.UserAccount;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.dto.InventoryStockFilter;
import com.oosd.bonsaicare.dto.InventoryStockView;
import com.oosd.bonsaicare.exception.InventoryRestockException;
import com.oosd.bonsaicare.exception.ResourceNotFoundException;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@Service
public class InventoryService {

	private static final Logger LOG = LoggerFactory.getLogger(InventoryService.class);
	private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final int MAX_RECEIPT_NOTE_LENGTH = 255;

	private final BonsaiCatalog catalog;
	private final UniqueInventory<UniqueInventoryItem> inventory;
	private final StockReceiptRepository stockReceiptRepository;
	private final BusinessTime businessTime;
	private final EntityManager entityManager;

	public InventoryService(
			BonsaiCatalog catalog,
			UniqueInventory<UniqueInventoryItem> inventory,
			StockReceiptRepository stockReceiptRepository,
			BusinessTime businessTime,
			EntityManager entityManager) {
		this.catalog = Objects.requireNonNull(catalog, "BonsaiCatalog không được để trống");
		this.inventory = Objects.requireNonNull(inventory, "UniqueInventory không được để trống");
		this.stockReceiptRepository = Objects.requireNonNull(stockReceiptRepository,
				"StockReceiptRepository không được để trống");
		this.businessTime = Objects.requireNonNull(businessTime, "BusinessTime không được để trống");
		this.entityManager = Objects.requireNonNull(entityManager, "EntityManager không được để trống");
	}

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

	@Transactional
	public UniqueInventoryItem acquirePessimisticLock(ProductIdentifier productId) {
		if (productId == null) {
			throw new ResourceNotFoundException("Không tìm thấy bản ghi tồn kho cho sản phẩm.");
		}
		List<UniqueInventoryItem> lockedItems = entityManager.createQuery(
				"SELECT i FROM UniqueInventoryItem i WHERE i.product.id = :productId",
				UniqueInventoryItem.class)
				.setParameter("productId", productId)
				.setLockMode(LockModeType.PESSIMISTIC_WRITE)
				.getResultList();
		if (lockedItems.isEmpty()) {
			throw new ResourceNotFoundException("Không tìm thấy bản ghi tồn kho cho sản phẩm đã chọn.");
		}
		UniqueInventoryItem lockedItem = lockedItems.get(0);
		entityManager.refresh(lockedItem, LockModeType.PESSIMISTIC_WRITE);
		return lockedItem;
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional(readOnly = true)
	public InventoryStockView getRestockTarget(ProductIdentifier productId) {
		BonsaiProduct product = findProductOrThrow(productId);
		int currentStock = inventory.findByProduct(product)
				.map(item -> item.getQuantity().getAmount().intValueExact())
				.orElse(0);
		LocalDate today = businessTime.getTime().toLocalDate();
		return toStockView(product, currentStock, today);
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional(readOnly = true)
	public List<InventoryStockView> listRestockableProducts() {
		return listInventory("all", null).stream()
				.filter(InventoryStockView::isRestockAllowed)
				.toList();
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional
	public StockReceipt restock(
			ProductIdentifier productId,
			int quantity,
			String note,
			UserAccount performer) {
		if (performer == null || performer.getUsername() == null || performer.getUsername().isBlank()) {
			throw new IllegalArgumentException("Không xác định được tài khoản người thực hiện nhập hàng.");
		}
		return restock(productId, quantity, note, performer.getUsername());
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional
	public StockReceipt restock(
			ProductIdentifier productId,
			int quantity,
			String note,
			String performedBy) {
		if (performedBy == null || performedBy.isBlank()) {
			throw new IllegalArgumentException("Không xác định được tài khoản người thực hiện nhập hàng.");
		}
		if (productId == null) {
			throw new ResourceNotFoundException("Không tìm thấy sản phẩm cần nhập hàng.");
		}
		validateRestockInputs(quantity, note);

		// Lấy khóa ghi PESSIMISTIC_WRITE trên tồn kho trước khi đọc trạng thái và hạn sử dụng
		// sản phẩm để đồng bộ thứ tự khóa với ProductService (D4, D12) và tránh đọc dữ liệu cũ.
		UniqueInventoryItem lockedItem = acquirePessimisticLock(productId);
		BonsaiProduct product = findProductOrThrow(productId);
		entityManager.refresh(product);

		LocalDateTime now = businessTime.getTime();
		validateProductRestockable(product, now.toLocalDate());

		int stockBefore = lockedItem.getQuantity().getAmount().intValueExact();
		validateNoStockOverflow(stockBefore, quantity);

		lockedItem.increaseQuantity(Quantity.of(quantity, Metric.UNIT));
		inventory.save(lockedItem);

		StockReceipt receipt = new StockReceipt(
				product,
				quantity,
				stockBefore,
				performedBy,
				now,
				note);
		StockReceipt savedReceipt = stockReceiptRepository.save(receipt);
		LOG.info(
				"Nhập hàng thành công: receiptNumber={}, productCode={}, quantity={}, performedBy={}",
				savedReceipt.getReceiptNumber(),
				savedReceipt.getProductCode(),
				savedReceipt.getQuantity(),
				savedReceipt.getPerformedBy());
		return savedReceipt;
	}

	private BonsaiProduct findProductOrThrow(ProductIdentifier productId) {
		if (productId == null) {
			throw new ResourceNotFoundException("Không tìm thấy sản phẩm cần nhập hàng.");
		}
		return catalog.findById(productId)
				.orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm cần nhập hàng."));
	}

	private static void validateRestockInputs(int quantity, String note) {
		if (quantity <= 0) {
			throw new InventoryRestockException(
					InventoryRestockException.CODE_INVALID_QUANTITY,
					"quantity",
					"Số lượng phải là số nguyên lớn hơn 0.");
		}
		if (note != null && note.length() > MAX_RECEIPT_NOTE_LENGTH) {
			throw new InventoryRestockException(
					InventoryRestockException.CODE_INVALID_NOTE,
					"note",
					"Ghi chú phiếu nhập tối đa 255 ký tự.");
		}
	}

	private static void validateProductRestockable(BonsaiProduct product, LocalDate today) {
		if (product.getBusinessStatus() == ProductStatus.INACTIVE) {
			throw new InventoryRestockException(
					InventoryRestockException.CODE_PRODUCT_NOT_SELLABLE,
					"Sản phẩm " + product.getProductCode() + " (" + product.getName()
							+ ") đã ngừng kinh doanh. Vui lòng mở bán lại sản phẩm (đáp ứng điều kiện hạn sử dụng) trước khi nhập thêm hàng.");
		}
		if (product.getCategory().requiresExpiryDate() && product.getExpiryDate() == null) {
			throw new InventoryRestockException(
					InventoryRestockException.CODE_PRODUCT_NOT_SELLABLE,
					"Sản phẩm " + product.getProductCode() + " (" + product.getName()
							+ ") thuộc nhóm phân bón nhưng chưa có hạn sử dụng hợp lệ.");
		}
		if (product.getExpiryDate() != null && product.getExpiryDate().isBefore(today)) {
			throw new InventoryRestockException(
					InventoryRestockException.CODE_PRODUCT_NOT_SELLABLE,
					"Sản phẩm " + product.getProductCode() + " (" + product.getName()
							+ ") đã hết hạn sử dụng (" + product.getExpiryDate().format(DATE_FORMATTER)
							+ "). Vui lòng chuyển ngừng kinh doanh mã này và tạo mã sản phẩm mới cho lô hạn mới theo quy tắc A-05.");
		}
	}

	private static void validateNoStockOverflow(int stockBefore, int quantity) {
		try {
			Math.addExact(stockBefore, quantity);
		} catch (ArithmeticException ex) {
			throw new InventoryRestockException(
					InventoryRestockException.CODE_STOCK_OVERFLOW,
					"quantity",
					"Số lượng nhập vượt quá giới hạn tồn kho cho phép.");
		}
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
