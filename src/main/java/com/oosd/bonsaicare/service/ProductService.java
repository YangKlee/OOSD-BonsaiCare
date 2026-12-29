package com.oosd.bonsaicare.service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.springframework.beans.factory.annotation.Autowired;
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

@Service
public class ProductService {

	private final BonsaiCatalog catalog;
	private final UniqueInventory<UniqueInventoryItem> inventory;
	private final StockReceiptRepository stockReceiptRepository;
	private final BusinessTime businessTime;
	private final ProductFieldValidator fieldValidator;

	@Autowired
	public ProductService(
			BonsaiCatalog catalog,
			UniqueInventory<UniqueInventoryItem> inventory,
			StockReceiptRepository stockReceiptRepository,
			BusinessTime businessTime,
			ProductFieldValidator fieldValidator) {
		this.catalog = Objects.requireNonNull(catalog, "BonsaiCatalog không được để trống");
		this.inventory = Objects.requireNonNull(inventory, "UniqueInventory không được để trống");
		this.stockReceiptRepository = Objects.requireNonNull(
				stockReceiptRepository,
				"StockReceiptRepository không được để trống");
		this.businessTime = Objects.requireNonNull(businessTime, "BusinessTime không được để trống");
		this.fieldValidator = Objects.requireNonNullElseGet(fieldValidator, ProductFieldValidator::new);
	}

	ProductService(
			BonsaiCatalog catalog,
			UniqueInventory<UniqueInventoryItem> inventory,
			StockReceiptRepository stockReceiptRepository,
			BusinessTime businessTime) {
		this(catalog, inventory, stockReceiptRepository, businessTime, new ProductFieldValidator());
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional
	public ProductDetailView createProduct(ProductCreateRequest request) {
		if (request == null) {
			throw new InvalidProductException("Dữ liệu tạo sản phẩm không được để trống");
		}

		String normalizedCode = fieldValidator.normalizeAndValidateProductCode(request.getProductCode());
		if (catalog.existsByProductCode(normalizedCode)) {
			throw new DuplicateProductCodeException(duplicateProductCodeMessage(normalizedCode));
		}

		String normalizedName = fieldValidator.validateName(request.getName());
		long priceVnd = fieldValidator.validatePrice(request.getPrice());
		ProductCategory category = fieldValidator.requireCategory(request.getCategory());
		SaleUnit saleUnit = fieldValidator.requireSaleUnit(request.getSaleUnit());
		String normalizedPackagingSpec = fieldValidator.validatePackagingSpec(request.getPackagingSpec());
		Set<PlantType> suitablePlantTypes = fieldValidator.validateSuitablePlantTypes(request.getSuitablePlantTypes());
		Set<CarePurpose> carePurposes = fieldValidator.validateCarePurposes(request.getCarePurposes());
		String normalizedDescription = fieldValidator.validateAndNormalizeDescription(request.getDescription());

		LocalDate today = businessTime.getTime().toLocalDate();
		LocalDate effectiveExpiryDate = fieldValidator.validateAndNormalizeExpiryDate(
				category,
				request.getExpiryDate(),
				today);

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

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional
	public ProductDetailView updateProduct(ProductIdentifier id, ProductUpdateRequest request) {
		Objects.requireNonNull(id, "ID sản phẩm không được để trống");
		if (request == null) {
			throw new InvalidProductException("Dữ liệu cập nhật sản phẩm không được để trống");
		}

		Optional<UniqueInventoryItem> lockedItem = catalog.findInventoryItemForUpdate(id);

		BonsaiProduct existing = catalog.findById(id)
				.orElseThrow(() -> new ProductNotFoundException("Không tìm thấy sản phẩm với ID: " + id));

		fieldValidator.rejectProductCodeModification(existing, request.getProductCode());

		String normalizedName = fieldValidator.validateName(request.getName());
		long priceVnd = fieldValidator.validatePrice(request.getPrice());
		Set<PlantType> suitablePlantTypes = fieldValidator.validateSuitablePlantTypes(request.getSuitablePlantTypes());
		Set<CarePurpose> carePurposes = fieldValidator.validateCarePurposes(request.getCarePurposes());
		String normalizedDescription = fieldValidator.validateAndNormalizeDescription(request.getDescription());

		int currentStock = lockedItem
				.map(item -> item.getQuantity().getAmount().intValueExact())
				.orElse(0);
		boolean fieldsLocked = isFieldsLocked(existing, currentStock);
		LocalDate today = businessTime.getTime().toLocalDate();

		if (fieldsLocked) {
			fieldValidator.enforceLockedFieldsUnchanged(existing, request);
		} else {
			ProductCategory category = fieldValidator.requireCategory(request.getCategory());
			SaleUnit saleUnit = fieldValidator.requireSaleUnit(request.getSaleUnit());
			String normalizedPackagingSpec = fieldValidator.validatePackagingSpec(request.getPackagingSpec());
			LocalDate effectiveExpiryDate = fieldValidator.validateAndNormalizeExpiryDate(
					category,
					request.getExpiryDate(),
					today);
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
		fieldValidator.validateReactivationExpiry(product, today);

		product.reactivate(today);
		BonsaiProduct savedProduct = catalog.save(product);
		return toDetailView(savedProduct, lockedItem);
	}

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

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional(readOnly = true)
	public boolean isFieldsLocked(BonsaiProduct product) {
		Objects.requireNonNull(product, "Sản phẩm không được để trống");
		if (product.getId() == null) {
			return false;
		}
		return isFieldsLocked(product, getCurrentStockQuantity(product));
	}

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

	public static String duplicateProductCodeMessage(String normalizedCode) {
		return ProductConstraintTranslator.duplicateProductCodeMessage(normalizedCode);
	}

	public static boolean isDuplicateProductCodeViolation(Throwable ex) {
		return ProductConstraintTranslator.isDuplicateProductCodeViolation(ex);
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

}
