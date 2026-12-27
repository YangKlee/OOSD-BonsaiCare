package com.oosd.bonsaicare.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.Optional;

import org.salespointframework.catalog.Product;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.salespointframework.time.BusinessTime;
import org.springframework.stereotype.Component;

import com.oosd.bonsaicare.dto.CartLineView;
import com.oosd.bonsaicare.exception.InsufficientStockException;
import com.oosd.bonsaicare.exception.InvalidCartOperationException;
import com.oosd.bonsaicare.exception.InvalidExpiryDateException;
import com.oosd.bonsaicare.exception.ProductNotFoundException;
import com.oosd.bonsaicare.exception.ProductNotSellableException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.ExpiryStatus;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.repository.BonsaiCatalog;

@Component
class CartItemValidator {

	private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final String INVALID_QUANTITY_MESSAGE = "Số lượng phải là số nguyên lớn hơn 0.";

	private final BonsaiCatalog catalog;
	private final UniqueInventory<UniqueInventoryItem> inventory;
	private final BusinessTime businessTime;

	CartItemValidator(
			BonsaiCatalog catalog,
			UniqueInventory<UniqueInventoryItem> inventory,
			BusinessTime businessTime) {
		this.catalog = Objects.requireNonNull(catalog, "BonsaiCatalog không được để trống.");
		this.inventory = Objects.requireNonNull(inventory, "UniqueInventory không được để trống.");
		this.businessTime = Objects.requireNonNull(businessTime, "BusinessTime không được để trống.");
	}

	LocalDate currentBusinessDate() {
		return businessTime.getTime().toLocalDate();
	}

	int parsePositiveQuantity(String rawQuantity) {
		if (rawQuantity == null || rawQuantity.isBlank()) {
			throw new InvalidCartOperationException(INVALID_QUANTITY_MESSAGE);
		}
		int parsed;
		try {
			parsed = Integer.parseInt(rawQuantity.trim());
		} catch (NumberFormatException ex) {
			throw new InvalidCartOperationException(INVALID_QUANTITY_MESSAGE, ex);
		}
		requirePositiveQuantity(parsed);
		return parsed;
	}

	void requirePositiveQuantity(int quantity) {
		if (quantity <= 0) {
			throw new InvalidCartOperationException(INVALID_QUANTITY_MESSAGE);
		}
	}

	BonsaiProduct requireSellableProduct(ProductIdentifier productId) {
		if (productId == null) {
			throw new ProductNotFoundException("Không tìm thấy sản phẩm được chọn.");
		}
		BonsaiProduct product = catalog.findById(productId)
				.orElseThrow(() -> new ProductNotFoundException("Không tìm thấy sản phẩm được chọn."));

		if (product.getBusinessStatus() != ProductStatus.ACTIVE) {
			throw new ProductNotSellableException(
					"Sản phẩm " + formatLabel(product) + " đã ngừng kinh doanh, không thể thêm vào giỏ.");
		}
		validateExpiryDate(product, currentBusinessDate());
		return product;
	}

	int getAvailableStock(BonsaiProduct product) {
		Objects.requireNonNull(product, "Sản phẩm không được để trống.");
		return inventory.findByProduct(product)
				.map(item -> item.getQuantity().getAmount().intValueExact())
				.orElse(0);
	}

	void requireSufficientStock(BonsaiProduct product, int desiredQty, int currentStock) {
		Objects.requireNonNull(product, "Sản phẩm không được để trống.");
		if (currentStock <= 0) {
			throw new InsufficientStockException(
					"Sản phẩm " + formatLabel(product) + " hiện đã hết hàng.");
		}
		if (desiredQty > currentStock) {
			throw new InsufficientStockException(
					"Sản phẩm " + formatLabel(product) + " chỉ còn " + currentStock
							+ " trong kho, không thể thêm vượt tồn.");
		}
	}

	CartLineView inspectLine(CartItem item, LocalDate today) {
		Objects.requireNonNull(item, "Dòng giỏ hàng không được để trống.");
		Objects.requireNonNull(today, "Ngày kiểm tra không được để trống.");

		Product rawProduct = item.getProduct();
		ProductIdentifier productId = rawProduct.getId();
		int quantity = item.getQuantity().getAmount().intValueExact();
		long unitPriceAtAdd = BonsaiCurrencies.toVndLong(rawProduct.getPrice());

		Optional<BonsaiProduct> latestOpt = catalog.findById(productId);
		if (latestOpt.isEmpty()) {
			if (rawProduct instanceof BonsaiProduct snapshot) {
				long fallbackPrice = snapshot.getPriceVnd();
				return new CartLineView(
						item.getId(),
						productId,
						snapshot.getProductCode(),
						snapshot.getName(),
						snapshot.getPackagingSpec(),
						snapshot.getSaleUnit(),
						quantity,
						unitPriceAtAdd,
						fallbackPrice,
						Math.multiplyExact(fallbackPrice, quantity),
						0,
						snapshot.getBusinessStatus(),
						snapshot.getExpiryStatus(today),
						false,
						unitPriceAtAdd != fallbackPrice,
						"Sản phẩm không còn tồn tại trong hệ thống.");
			}
			throw new ProductNotFoundException("Không tìm thấy sản phẩm trong giỏ hàng.");
		}

		BonsaiProduct latest = latestOpt.get();
		int currentStock = getAvailableStock(latest);
		long currentUnitPrice = latest.getPriceVnd();
		long lineTotal = Math.multiplyExact(currentUnitPrice, quantity);
		ExpiryStatus expiryStatus = latest.getExpiryStatus(today);
		boolean sellable = latest.isSellableOn(today);
		boolean priceChanged = unitPriceAtAdd != currentUnitPrice;
		String lineError = resolveLineError(latest, quantity, currentStock, today);

		return new CartLineView(
				item.getId(),
				productId,
				latest.getProductCode(),
				latest.getName(),
				latest.getPackagingSpec(),
				latest.getSaleUnit(),
				quantity,
				unitPriceAtAdd,
				currentUnitPrice,
				lineTotal,
				currentStock,
				latest.getBusinessStatus(),
				expiryStatus,
				sellable,
				priceChanged,
				lineError);
	}

	long calculateCurrentSubtotal(Cart cart) {
		Objects.requireNonNull(cart, "Giỏ hàng không được để trống.");
		long subtotal = 0L;
		for (CartItem item : cart) {
			int quantity = item.getQuantity().getAmount().intValueExact();
			long currentPrice = catalog.findById(item.getProduct().getId())
					.map(BonsaiProduct::getPriceVnd)
					.orElseGet(() -> BonsaiCurrencies.toVndLong(item.getProduct().getPrice()));
			subtotal = Math.addExact(subtotal, Math.multiplyExact(currentPrice, quantity));
		}
		return subtotal;
	}

	static String formatLabel(BonsaiProduct product) {
		return "[" + product.getProductCode() + " – " + product.getName() + "]";
	}

	/**
	 * Xác minh sản phẩm đủ điều kiện thanh toán tại thời điểm chốt đơn (trạng thái {@code ACTIVE}
	 * và còn hạn sử dụng theo ngày nghiệp vụ {@code UTC+7}). Dùng chung nguồn quy tắc với giỏ hàng (DRY).
	 */
	static void requireSellableForCheckout(BonsaiProduct product, LocalDate today) {
		Objects.requireNonNull(product, "Sản phẩm không được để trống.");
		Objects.requireNonNull(today, "Ngày kiểm tra không được để trống.");
		if (product.getBusinessStatus() != ProductStatus.ACTIVE) {
			throw new ProductNotSellableException(
					"Sản phẩm " + formatLabel(product) + " đã ngừng kinh doanh, không thể thanh toán.");
		}
		if (product.getCategory().requiresExpiryDate() && product.getExpiryDate() == null) {
			throw new ProductNotSellableException(
					"Sản phẩm " + formatLabel(product) + " thiếu hạn sử dụng hợp lệ.");
		}
		if (product.isExpiredOn(today)) {
			throw new ProductNotSellableException(
					"Sản phẩm " + formatLabel(product) + " đã hết hạn sử dụng ("
							+ product.getExpiryDate().format(DATE_FORMATTER) + "), không thể thanh toán.");
		}
	}

	private static void validateExpiryDate(BonsaiProduct product, LocalDate today) {
		if (product.getCategory().requiresExpiryDate() && product.getExpiryDate() == null) {
			throw new InvalidExpiryDateException(
					"Sản phẩm " + formatLabel(product) + " thiếu hạn sử dụng hợp lệ.");
		}
		if (product.isExpiredOn(today)) {
			throw new InvalidExpiryDateException(
					"Sản phẩm " + formatLabel(product) + " đã hết hạn sử dụng ("
							+ product.getExpiryDate().format(DATE_FORMATTER) + ").");
		}
	}

	private static String resolveLineError(
			BonsaiProduct product,
			int quantity,
			int currentStock,
			LocalDate today) {
		if (product.getBusinessStatus() != ProductStatus.ACTIVE) {
			return "Sản phẩm " + formatLabel(product) + " đã ngừng kinh doanh. Vui lòng xóa khỏi giỏ hàng.";
		}
		if (product.getCategory().requiresExpiryDate() && product.getExpiryDate() == null) {
			return "Sản phẩm " + formatLabel(product) + " thiếu hạn sử dụng hợp lệ.";
		}
		if (product.isExpiredOn(today)) {
			return "Sản phẩm " + formatLabel(product) + " đã hết hạn sử dụng ("
					+ product.getExpiryDate().format(DATE_FORMATTER) + ").";
		}
		if (currentStock <= 0) {
			return "Sản phẩm " + formatLabel(product) + " hiện đã hết hàng.";
		}
		if (quantity > currentStock) {
			return "Sản phẩm " + formatLabel(product) + " chỉ còn " + currentStock
					+ " trong kho, vui lòng giảm số lượng.";
		}
		return null;
	}

}
