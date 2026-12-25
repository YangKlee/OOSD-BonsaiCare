package com.oosd.bonsaicare.service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import org.hibernate.exception.ConstraintViolationException;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.dto.CatalogSearchCriteria;
import com.oosd.bonsaicare.dto.CatalogSearchResult;
import com.oosd.bonsaicare.dto.ProductCreateRequest;
import com.oosd.bonsaicare.dto.ProductDetailView;
import com.oosd.bonsaicare.dto.ProductUpdateRequest;
import com.oosd.bonsaicare.exception.DuplicateProductCodeException;
import com.oosd.bonsaicare.exception.InvalidExpiryDateException;
import com.oosd.bonsaicare.exception.InvalidProductException;
import com.oosd.bonsaicare.exception.ProductAlreadyInactiveException;
import com.oosd.bonsaicare.exception.ProductNotFoundException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;

import jakarta.persistence.PersistenceException;

/**
 * Quản lý sản phẩm (US-03) và tra cứu danh mục theo vai trò (US-05, EX-04).
 */
@Service
public class ProductService {

	private static final Pattern PRODUCT_CODE_PATTERN = Pattern.compile("^[A-Z0-9_-]{3,30}$");
	private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final Set<String> UNRELATED_UNIQUE_TABLES = Set.of(
			"unique_inventory_item",
			"stock_receipt",
			"voucher",
			"user_account");

	private final BonsaiCatalog catalog;
	private final UniqueInventory<UniqueInventoryItem> inventory;
	private final StockReceiptRepository stockReceiptRepository;
	private final BusinessTime businessTime;

	public ProductService(
			BonsaiCatalog catalog,
			UniqueInventory<UniqueInventoryItem> inventory,
			StockReceiptRepository stockReceiptRepository,
			BusinessTime businessTime) {
		this.catalog = Objects.requireNonNull(catalog, "BonsaiCatalog không được để trống");
		this.inventory = Objects.requireNonNull(inventory, "UniqueInventory không được để trống");
		this.stockReceiptRepository = Objects.requireNonNull(
				stockReceiptRepository,
				"StockReceiptRepository không được để trống");
		this.businessTime = Objects.requireNonNull(businessTime, "BusinessTime không được để trống");
	}

	/**
	 * Thêm mới sản phẩm ở trạng thái {@code ACTIVE} và khởi tạo {@link UniqueInventoryItem} tồn kho = 0
	 * trong cùng một giao dịch.
	 *
	 * @param request dữ liệu tạo sản phẩm từ biểu mẫu Quản lý
	 * @return thông tin chi tiết sản phẩm vừa tạo kèm tồn kho ban đầu = 0 và {@code fieldsLocked = false}
	 * @throws DuplicateProductCodeException nếu {@code productCode} sau chuẩn hóa đã tồn tại (kể cả {@code INACTIVE})
	 * @throws InvalidExpiryDateException nếu hạn sử dụng vi phạm quy tắc theo nhóm hàng (D3, BR-PRD-05, BR-PRD-06)
	 * @throws InvalidProductException nếu dữ liệu chung không hợp lệ hoặc chọn {@code GENERAL} kèm loại cây cụ thể (D6)
	 */
	@PreAuthorize("hasRole('MANAGER')")
	@Transactional
	public ProductDetailView createProduct(ProductCreateRequest request) {
		if (request == null) {
			throw new InvalidProductException("Dữ liệu tạo sản phẩm không được để trống");
		}

		String normalizedCode = normalizeAndValidateProductCode(request.getProductCode());
		if (catalog.existsByProductCode(normalizedCode)) {
			throw new DuplicateProductCodeException(duplicateProductCodeMessage(normalizedCode));
		}

		String normalizedName = validateName(request.getName());
		long priceVnd = validatePrice(request.getPrice());
		ProductCategory category = requireCategory(request.getCategory());
		SaleUnit saleUnit = requireSaleUnit(request.getSaleUnit());
		String normalizedPackagingSpec = validatePackagingSpec(request.getPackagingSpec());
		Set<PlantType> suitablePlantTypes = validateSuitablePlantTypes(request.getSuitablePlantTypes());
		Set<CarePurpose> carePurposes = validateCarePurposes(request.getCarePurposes());
		String normalizedDescription = validateAndNormalizeDescription(request.getDescription());

		LocalDate today = businessTime.getTime().toLocalDate();
		LocalDate effectiveExpiryDate = validateAndNormalizeExpiryDate(category, request.getExpiryDate(), today);

		BonsaiProduct newProduct = new BonsaiProduct(
				normalizedCode,
				normalizedName,
				BonsaiCurrencies.vnd(priceVnd),
				category,
				saleUnit,
				normalizedPackagingSpec,
				suitablePlantTypes,
				carePurposes,
				effectiveExpiryDate,
				normalizedDescription);

		BonsaiProduct savedProduct;
		try {
			savedProduct = catalog.save(newProduct);
			catalog.flush();
		} catch (DataIntegrityViolationException | PersistenceException ex) {
			if (isDuplicateProductCodeViolation(ex)) {
				throw new DuplicateProductCodeException(duplicateProductCodeMessage(normalizedCode), ex);
			}
			throw ex;
		}

		inventory.save(new UniqueInventoryItem(savedProduct, Quantity.of(0)));
		return ProductDetailView.from(savedProduct, 0, today, false);
	}

	/**
	 * Cập nhật thông tin sản phẩm hiện có theo quy tắc bất biến mã sản phẩm ({@code BR-PRD-01})
	 * và khóa 04 trường đặc thù khi đã có tồn kho hoặc giao dịch ({@code D4}, {@code BR-PRD-07}).
	 *
	 * <p>Cơ chế khóa 04 trường:
	 * <ul>
	 *   <li>{@code productCode} luôn bị khóa bất biến trong mọi trường hợp; nếu request gửi mã khác
	 *       (kể cả rỗng) so với mã đang lưu sẽ ném {@link InvalidProductException}.</li>
	 *   <li>Nếu {@link #isFieldsLocked(BonsaiProduct)} trả {@code true} ({@code stock > 0}, đã có
	 *       {@code StockReceipt} hoặc đã xuất hiện trong {@code BonsaiOrder}), 04 trường
	 *       {@code category}, {@code saleUnit}, {@code packagingSpec}, {@code expiryDate} bắt buộc phải
	 *       khớp tuyệt đối giá trị hiện tại trong CSDL (kiểm tra trước khi chuẩn hóa để chặn cả hành vi
	 *       gửi ngày giả cho dụng cụ bền đang bị khóa). Đồng thời bỏ qua kiểm tra {@code expiryDate >= today}
	 *       để Quản lý vẫn sửa được tên, giá hoặc mô tả của lô phân bón đã quá hạn đang giữ kiểm kê.</li>
	 *   <li>Nếu chưa bị khóa ({@code fieldsLocked == false}), 04 trường đặc thù được phép cập nhật
	 *       nhưng vẫn phải tuân thủ đầy đủ quy tắc hạn sử dụng theo nhóm hàng ({@code D3}, {@code BR-PRD-05},
	 *       {@code BR-PRD-06}), luôn ép {@code expiryDate = null} cho dụng cụ bền.</li>
	 *   <li>Thao tác cập nhật tuyệt đối không thay đổi số lượng tồn kho và không làm biến đổi
	 *       {@code OrderItemSnapshot} của các đơn hàng cũ ({@code BR-08}).</li>
	 * </ul>
	 *
	 * @param id định danh sản phẩm cần cập nhật
	 * @param request dữ liệu cập nhật từ biểu mẫu Quản lý
	 * @return thông tin chi tiết sản phẩm sau cập nhật kèm cờ {@code fieldsLocked}
	 * @throws ProductNotFoundException nếu không tìm thấy sản phẩm theo {@code id}
	 * @throws InvalidExpiryDateException nếu chưa bị khóa và hạn sử dụng vi phạm quy tắc D3/BR-PRD-05..06
	 * @throws InvalidProductException nếu dữ liệu không hợp lệ, cố sửa {@code productCode} hoặc cố sửa
	 *         bất kỳ trường nào trong 04 trường đang bị khóa
	 */
	@PreAuthorize("hasRole('MANAGER')")
	@Transactional
	public ProductDetailView updateProduct(ProductIdentifier id, ProductUpdateRequest request) {
		Objects.requireNonNull(id, "ID sản phẩm không được để trống");
		if (request == null) {
			throw new InvalidProductException("Dữ liệu cập nhật sản phẩm không được để trống");
		}

		// Lấy khóa ghi PESSIMISTIC_WRITE trước mọi thao tác đọc không khóa để đồng bộ với luồng nhập kho/bán hàng (D4, D12).
		Optional<UniqueInventoryItem> lockedItem = catalog.findInventoryItemForUpdate(id);

		BonsaiProduct existing = catalog.findById(id)
				.orElseThrow(() -> new ProductNotFoundException("Không tìm thấy sản phẩm với ID: " + id));

		rejectProductCodeModification(existing, request.getProductCode());

		String normalizedName = validateName(request.getName());
		long priceVnd = validatePrice(request.getPrice());
		Set<PlantType> suitablePlantTypes = validateSuitablePlantTypes(request.getSuitablePlantTypes());
		Set<CarePurpose> carePurposes = validateCarePurposes(request.getCarePurposes());
		String normalizedDescription = validateAndNormalizeDescription(request.getDescription());

		int currentStock = lockedItem
				.map(item -> item.getQuantity().getAmount().intValueExact())
				.orElse(0);
		boolean fieldsLocked = isFieldsLocked(existing, currentStock);
		LocalDate today = businessTime.getTime().toLocalDate();

		if (fieldsLocked) {
			enforceLockedFieldsUnchanged(existing, request);
		} else {
			ProductCategory category = requireCategory(request.getCategory());
			SaleUnit saleUnit = requireSaleUnit(request.getSaleUnit());
			String normalizedPackagingSpec = validatePackagingSpec(request.getPackagingSpec());
			LocalDate effectiveExpiryDate = validateAndNormalizeExpiryDate(category, request.getExpiryDate(), today);
			existing.updateClassificationAndExpiry(category, saleUnit, normalizedPackagingSpec, effectiveExpiryDate);
		}

		existing.setName(normalizedName);
		existing.setPrice(BonsaiCurrencies.vnd(priceVnd));
		existing.setSuitablePlantTypes(suitablePlantTypes);
		existing.setCarePurposes(carePurposes);
		existing.setDescription(normalizedDescription);

		BonsaiProduct savedProduct = catalog.save(existing);
		return ProductDetailView.from(savedProduct, currentStock, today, fieldsLocked);
	}

	/**
	 * Ngừng kinh doanh sản phẩm (xóa mềm về trạng thái {@code INACTIVE}) sau khi lấy khóa
	 * {@code PESSIMISTIC_WRITE} đồng bộ với luồng nhập kho và bán hàng (BR-PRD-04, BR-02, BR-08).
	 *
	 * <p>Không xóa vật lý, không thay đổi tồn kho hiện có và giữ nguyên toàn bộ lịch sử đơn hàng cũ.
	 *
	 * @param id định danh sản phẩm cần ngừng kinh doanh
	 * @return thông tin chi tiết sản phẩm sau khi chuyển sang {@code INACTIVE}
	 * @throws ProductNotFoundException nếu không tìm thấy sản phẩm theo {@code id}
	 * @throws ProductAlreadyInactiveException nếu sản phẩm đã ở trạng thái {@code INACTIVE}
	 */
	@PreAuthorize("hasRole('MANAGER')")
	@Transactional
	public ProductDetailView discontinueProduct(ProductIdentifier id) {
		Objects.requireNonNull(id, "ID sản phẩm không được để trống");
		Optional<UniqueInventoryItem> lockedItem = catalog.findInventoryItemForUpdate(id);
		BonsaiProduct product = catalog.findById(id)
				.orElseThrow(() -> new ProductNotFoundException("Không tìm thấy sản phẩm với ID: " + id));
		if (product.getBusinessStatus() == ProductStatus.INACTIVE) {
			throw new ProductAlreadyInactiveException(
					"Sản phẩm " + product.getProductCode() + " – " + product.getName()
							+ " đã ngừng kinh doanh trước đó.");
		}

		product.discontinue();
		BonsaiProduct savedProduct = catalog.save(product);
		return toDetailView(savedProduct, lockedItem);
	}

	/**
	 * Mở bán lại sản phẩm từ trạng thái {@code INACTIVE} về {@code ACTIVE} sau khi kiểm tra đầy đủ
	 * quy tắc hạn sử dụng hiện hành theo múi giờ {@code UTC+7} ({@code BR-PRD-04}, {@code BR-PRD-06}).
	 *
	 * @param id định danh sản phẩm cần mở bán lại
	 * @return thông tin chi tiết sản phẩm sau khi chuyển về {@code ACTIVE}
	 * @throws ProductNotFoundException nếu không tìm thấy sản phẩm theo {@code id}
	 * @throws InvalidProductException nếu sản phẩm đang ở trạng thái {@code ACTIVE}
	 * @throws InvalidExpiryDateException nếu sản phẩm phân bón thiếu hạn sử dụng hoặc đã quá hạn so với ngày hiện tại
	 */
	@PreAuthorize("hasRole('MANAGER')")
	@Transactional
	public ProductDetailView reactivateProduct(ProductIdentifier id) {
		Objects.requireNonNull(id, "ID sản phẩm không được để trống");
		Optional<UniqueInventoryItem> lockedItem = catalog.findInventoryItemForUpdate(id);
		BonsaiProduct product = catalog.findById(id)
				.orElseThrow(() -> new ProductNotFoundException("Không tìm thấy sản phẩm với ID: " + id));
		if (product.getBusinessStatus() == ProductStatus.ACTIVE) {
			throw new InvalidProductException(
					"Sản phẩm " + product.getProductCode() + " – " + product.getName()
							+ " đang ở trạng thái kinh doanh.");
		}

		LocalDate today = businessTime.getTime().toLocalDate();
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

		product.reactivate(today);
		BonsaiProduct savedProduct = catalog.save(product);
		return toDetailView(savedProduct, lockedItem);
	}

	/**
	 * Đổi trạng thái kinh doanh thông qua {@link #discontinueProduct(ProductIdentifier)} hoặc
	 * {@link #reactivateProduct(ProductIdentifier)} để giữ tương thích ngược và dùng chung một luồng kiểm soát.
	 */
	@PreAuthorize("hasRole('MANAGER')")
	@Transactional
	public void changeStatus(ProductIdentifier id, ProductStatus status) {
		Objects.requireNonNull(status, "Thiếu trạng thái kinh doanh");
		if (status == ProductStatus.INACTIVE) {
			discontinueProduct(id);
		} else {
			reactivateProduct(id);
		}
	}

	private ProductDetailView toDetailView(BonsaiProduct product, Optional<UniqueInventoryItem> lockedItem) {
		int currentStock = lockedItem
				.map(item -> item.getQuantity().getAmount().intValueExact())
				.orElse(0);
		boolean fieldsLocked = isFieldsLocked(product, currentStock);
		LocalDate today = businessTime.getTime().toLocalDate();
		return ProductDetailView.from(product, currentStock, today, fieldsLocked);
	}

	/**
	 * Xác định 04 trường đặc thù ({@code category}, {@code saleUnit}, {@code packagingSpec},
	 * {@code expiryDate}) của sản phẩm có phải khóa bất biến hay không (D4, BR-PRD-07, A-03, A-05).
	 *
	 * <p>Trả {@code true} khi sản phẩm thỏa tối thiểu một trong ba điều kiện sau (đánh giá ngắn mạch):
	 * <ol>
	 *   <li>Số lượng tồn kho hiện tại {@code > 0} trong {@link UniqueInventory}, HOẶC</li>
	 *   <li>Đã có ít nhất 01 phiếu nhập kho {@code StockReceipt} tham chiếu tới sản phẩm, HOẶC</li>
	 *   <li>Đã từng xuất hiện trong ít nhất 01 đơn hàng {@code BonsaiOrder} (kiểm tra cả
	 *       {@code ORDER_ITEM_SNAPSHOT} và {@code ORDER_LINE}).</li>
	 * </ol>
	 *
	 * <p>Mục đích nghiệp vụ: ngăn chặn việc sửa hạn sử dụng trên mã sản phẩm cũ làm trộn lẫn hàng
	 * hết hạn với lô mới và giữ toàn vẹn quy cách SKU đối với dữ liệu tồn kho/chứng từ đã phát sinh.
	 * Khi cần nhập lô hàng có hạn sử dụng hoặc quy cách khác, Quản lý bắt buộc ngừng kinh doanh mã cũ
	 * và tạo một mã sản phẩm mới.
	 *
	 * @param product thực thể sản phẩm cần kiểm tra
	 * @return {@code true} nếu 04 trường đặc thù bị khóa bất biến, ngược lại {@code false}
	 */
	@PreAuthorize("hasRole('MANAGER')")
	@Transactional(readOnly = true)
	public boolean isFieldsLocked(BonsaiProduct product) {
		Objects.requireNonNull(product, "Sản phẩm không được để trống");
		if (product.getId() == null) {
			return false;
		}
		return isFieldsLocked(product, getCurrentStockQuantity(product));
	}

	/**
	 * Lấy chi tiết sản phẩm dưới dạng DTO bất biến cho màn hình Quản lý (tuân thủ {@code open-in-view=false}).
	 */
	@PreAuthorize("hasRole('MANAGER')")
	@Transactional(readOnly = true)
	public ProductDetailView getProductDetail(ProductIdentifier id) {
		return getManagedProductDetail(id);
	}

	@PreAuthorize("hasRole('STAFF')")
	@Transactional(readOnly = true)
	public ProductDetailView getActiveProductDetail(ProductIdentifier id) {
		return readProductDetail(id, true);
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional(readOnly = true)
	public ProductDetailView getManagedProductDetail(ProductIdentifier id) {
		return readProductDetail(id, false);
	}

	private ProductDetailView readProductDetail(ProductIdentifier id, boolean activeOnly) {
		BonsaiProduct product = Optional.ofNullable(id)
				.flatMap(catalog::findById)
				.filter(p -> !activeOnly || p.getBusinessStatus() == ProductStatus.ACTIVE)
				.orElseThrow(() -> new ProductNotFoundException("Không tìm thấy sản phẩm với ID: " + id));
		int currentStock = getCurrentStockQuantity(product);
		boolean fieldsLocked = isFieldsLocked(product, currentStock);
		LocalDate today = businessTime.getTime().toLocalDate();
		return ProductDetailView.from(product, currentStock, today, fieldsLocked);
	}

	/**
	 * Tra cứu và lọc danh sách sản phẩm cho màn hình Quản lý (bao gồm cả {@code ACTIVE} và {@code INACTIVE})
	 * theo quy tắc giao {@code AND} và khớp loại cây {@code GENERAL} ({@code EX04-BR01..05}).
	 */
	@PreAuthorize("hasRole('MANAGER')")
	@Transactional(readOnly = true)
	public List<ProductDetailView> searchProductsForManager(
			String keyword,
			ProductCategory category,
			PlantType plantType,
			CarePurpose carePurpose,
			ProductStatus status) {
		return searchManagedProducts(new CatalogSearchCriteria(keyword, category, plantType, carePurpose, status))
				.products();
	}

	@PreAuthorize("hasRole('STAFF')")
	@Transactional(readOnly = true)
	public CatalogSearchResult searchActiveCatalog(CatalogSearchCriteria criteria) {
		return search(Objects.requireNonNullElseGet(criteria, CatalogSearchCriteria::new).activeOnly());
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional(readOnly = true)
	public CatalogSearchResult searchManagedProducts(CatalogSearchCriteria criteria) {
		return search(Objects.requireNonNullElseGet(criteria, CatalogSearchCriteria::new));
	}

	private CatalogSearchResult search(CatalogSearchCriteria criteria) {
		String loweredKeyword = criteria.keyword().toLowerCase(Locale.ROOT);
		List<BonsaiProduct> products = catalog.findByBusinessStatus(criteria.status()).stream()
				.filter(p -> criteria.category() == null || p.getCategory() == criteria.category())
				.filter(p -> matchesPlantType(p, criteria.plantType()))
				.filter(p -> criteria.carePurpose() == null || p.getCarePurposes().contains(criteria.carePurpose()))
				.filter(p -> matchesKeyword(p, loweredKeyword))
				.toList();
		return new CatalogSearchResult(toCatalogViews(products), criteria);
	}

	private List<ProductDetailView> toCatalogViews(List<BonsaiProduct> products) {
		if (products.isEmpty()) {
			return List.of();
		}
		LocalDate today = businessTime.getTime().toLocalDate();
		List<ProductIdentifier> ids = products.stream().map(BonsaiProduct::getId).toList();
		Map<ProductIdentifier, Integer> stockById = new HashMap<>();
		for (UniqueInventoryItem item : catalog.findInventoryItems(ids)) {
			stockById.put(item.getProduct().getId(), item.getQuantity().getAmount().intValueExact());
		}

		List<ProductIdentifier> withoutStock = ids.stream()
				.filter(id -> stockById.getOrDefault(id, 0) <= 0)
				.toList();
		Set<ProductIdentifier> withHistory = withoutStock.isEmpty()
				? Set.of() : catalog.findProductIdsWithHistory(withoutStock);
		return products.stream().map(product -> {
			int stock = stockById.getOrDefault(product.getId(), 0);
			boolean locked = stock > 0 || withHistory.contains(product.getId());
			return ProductDetailView.from(product, stock, today, locked);
		}).toList();
	}

	/**
	 * Chuẩn hóa chuỗi thông báo lỗi trùng mã sản phẩm ({@code TC-PRD-03}).
	 */
	public static String duplicateProductCodeMessage(String normalizedCode) {
		return "Mã sản phẩm '" + normalizedCode
				+ "' đã tồn tại, vui lòng nhập mã khác hoặc tạo mã riêng cho quy cách/lô mới";
	}

	/**
	 * Nhận diện ngoại lệ vi phạm ràng buộc duy nhất trên cột {@code product_code} (H2, MySQL hoặc constraint name).
	 */
	public static boolean isDuplicateProductCodeViolation(Throwable ex) {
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

	private static boolean matchesKeyword(BonsaiProduct product, String loweredKeyword) {
		if (loweredKeyword.isEmpty()) {
			return true;
		}
		return product.getProductCode().toLowerCase(Locale.ROOT).contains(loweredKeyword)
				|| product.getName().toLowerCase(Locale.ROOT).contains(loweredKeyword);
	}

	private static boolean matchesPlantType(BonsaiProduct product, PlantType plantType) {
		if (plantType == null) {
			return true;
		}
		Set<PlantType> suitable = product.getSuitablePlantTypes();
		return suitable.contains(plantType) || suitable.contains(PlantType.GENERAL);
	}

	private boolean isFieldsLocked(BonsaiProduct product, int currentStock) {
		return currentStock > 0
				|| stockReceiptRepository.existsByProduct(product)
				|| catalog.existsInAnyOrder(product.getId());
	}

	private int getCurrentStockQuantity(BonsaiProduct product) {
		return inventory.findByProductIdentifier(product.getId())
				.map(item -> item.getQuantity().getAmount().intValueExact())
				.orElse(0);
	}

	private static void rejectProductCodeModification(BonsaiProduct existing, String incomingProductCode) {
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

	private static void enforceLockedFieldsUnchanged(BonsaiProduct existing, ProductUpdateRequest request) {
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

	private static String normalizeAndValidateProductCode(String rawCode) {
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

	private static String validateName(String rawName) {
		if (rawName == null || rawName.isBlank()) {
			throw new InvalidProductException("name", "Tên sản phẩm không được để trống");
		}
		String trimmed = rawName.trim();
		if (trimmed.length() < 2 || trimmed.length() > 150) {
			throw new InvalidProductException("name", "Tên sản phẩm phải từ 2 đến 150 ký tự");
		}
		return trimmed;
	}

	private static long validatePrice(Long price) {
		if (price == null || price <= 0L) {
			throw new InvalidProductException("price", "Giá bán phải là số nguyên dương lớn hơn 0 VND");
		}
		return price;
	}

	private static ProductCategory requireCategory(ProductCategory category) {
		if (category == null) {
			throw new InvalidProductException("category", "Vui lòng chọn nhóm hàng");
		}
		return category;
	}

	private static SaleUnit requireSaleUnit(SaleUnit saleUnit) {
		if (saleUnit == null) {
			throw new InvalidProductException("saleUnit", "Vui lòng chọn đơn vị bán");
		}
		return saleUnit;
	}

	private static String validatePackagingSpec(String rawPackagingSpec) {
		if (rawPackagingSpec == null || rawPackagingSpec.isBlank()) {
			throw new InvalidProductException("packagingSpec", "Quy cách đóng gói không được để trống");
		}
		String trimmed = rawPackagingSpec.trim();
		if (trimmed.length() < 2 || trimmed.length() > 100) {
			throw new InvalidProductException("packagingSpec", "Quy cách đóng gói phải từ 2 đến 100 ký tự");
		}
		return trimmed;
	}

	private static Set<PlantType> validateSuitablePlantTypes(Set<PlantType> suitablePlantTypes) {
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

	private static Set<CarePurpose> validateCarePurposes(Set<CarePurpose> carePurposes) {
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

	private static String validateAndNormalizeDescription(String rawDescription) {
		if (rawDescription == null || rawDescription.isBlank()) {
			return null;
		}
		String trimmed = rawDescription.trim();
		if (trimmed.length() > 500) {
			throw new InvalidProductException("description", "Mô tả sản phẩm tối đa 500 ký tự");
		}
		return trimmed;
	}

	private static LocalDate validateAndNormalizeExpiryDate(
			ProductCategory category,
			LocalDate expiryDate,
			LocalDate today) {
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

}
