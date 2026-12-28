package com.oosd.bonsaicare.integration.support;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;
import com.oosd.bonsaicare.repository.StockReceiptRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;

public class SalesIntegrationTestFixture {

	private final BonsaiCatalog catalog;
	private final UniqueInventory<UniqueInventoryItem> inventory;
	private final OrderManagement<BonsaiOrder> orderManagement;
	private final StockReceiptRepository stockReceiptRepository;
	private final VoucherRepository voucherRepository;
	private final OrderThresholdPolicyRepository thresholdPolicyRepository;
	private final UserAccountManagement userAccountManagement;
	private final BusinessTime businessTime;

	private final List<OrderIdentifier> trackedOrderIds = new CopyOnWriteArrayList<>();
	private final List<Long> trackedReceiptIds = new CopyOnWriteArrayList<>();
	private final List<ProductIdentifier> trackedProductIds = new CopyOnWriteArrayList<>();
	private final List<Long> trackedVoucherIds = new CopyOnWriteArrayList<>();
	private ThresholdSnapshot originalThresholdSnapshot;

	public SalesIntegrationTestFixture(
			BonsaiCatalog catalog,
			UniqueInventory<UniqueInventoryItem> inventory,
			OrderManagement<BonsaiOrder> orderManagement,
			StockReceiptRepository stockReceiptRepository,
			VoucherRepository voucherRepository,
			OrderThresholdPolicyRepository thresholdPolicyRepository,
			UserAccountManagement userAccountManagement,
			BusinessTime businessTime) {
		this.catalog = Objects.requireNonNull(catalog, "BonsaiCatalog không được để trống.");
		this.inventory = Objects.requireNonNull(inventory, "UniqueInventory không được để trống.");
		this.orderManagement = Objects.requireNonNull(orderManagement, "OrderManagement không được để trống.");
		this.stockReceiptRepository = Objects.requireNonNull(
				stockReceiptRepository,
				"StockReceiptRepository không được để trống.");
		this.voucherRepository = Objects.requireNonNull(voucherRepository, "VoucherRepository không được để trống.");
		this.thresholdPolicyRepository = Objects.requireNonNull(
				thresholdPolicyRepository,
				"OrderThresholdPolicyRepository không được để trống.");
		this.userAccountManagement = Objects.requireNonNull(
				userAccountManagement,
				"UserAccountManagement không được để trống.");
		this.businessTime = Objects.requireNonNull(businessTime, "BusinessTime không được để trống.");
	}

	public BonsaiProduct createActiveToolProduct(String codePrefix, String name, long priceVnd, int initialStock) {
		return createProduct(
				codePrefix,
				name,
				priceVnd,
				ProductCategory.PRUNING_TOOL,
				SaleUnit.PIECE,
				"Chiếc tiêu chuẩn",
				null,
				initialStock);
	}

	public BonsaiProduct createActiveFertilizerProduct(
			String codePrefix,
			String name,
			long priceVnd,
			int initialStock,
			LocalDate expiryDate) {
		Objects.requireNonNull(expiryDate, "Hạn sử dụng phân bón không được để trống.");
		return createProduct(
				codePrefix,
				name,
				priceVnd,
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				expiryDate,
				initialStock);
	}

	public BonsaiProduct createProduct(
			String codePrefix,
			String name,
			long priceVnd,
			ProductCategory category,
			SaleUnit saleUnit,
			String packagingSpec,
			LocalDate expiryDate,
			int initialStock) {
		if (initialStock < 0) {
			throw new IllegalArgumentException("Tồn kho khởi tạo không được âm.");
		}
		String uniqueCode = buildUniqueCode(codePrefix);
		BonsaiProduct savedProduct = catalog.save(new BonsaiProduct(
				uniqueCode,
				name,
				BonsaiCurrencies.vnd(priceVnd),
				category,
				saleUnit,
				packagingSpec,
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.NUTRITION),
				expiryDate,
				"Sản phẩm kiểm thử tích hợp US-16"));
		trackedProductIds.add(savedProduct.getId());
		inventory.save(new UniqueInventoryItem(savedProduct, Quantity.of(initialStock)));
		return savedProduct;
	}

	public Voucher createVoucher(
			String codePrefix,
			DiscountType type,
			long discountValue,
			Long maxDiscount,
			long minOrder,
			boolean active) {
		LocalDateTime now = businessTime.getTime();
		Voucher saved = voucherRepository.save(new Voucher(
				buildUniqueCode(codePrefix),
				"Voucher kiểm thử tích hợp US-16",
				type,
				discountValue,
				maxDiscount,
				minOrder,
				now.minusDays(5),
				now.plusDays(30),
				active));
		trackedVoucherIds.add(saved.getId());
		return saved;
	}

	public void captureThresholdPolicy() {
		if (originalThresholdSnapshot != null) {
			return;
		}
		thresholdPolicyRepository.findTopByOrderByIdAsc().ifPresent(policy -> originalThresholdSnapshot =
				new ThresholdSnapshot(
						policy.isEnabled(),
						policy.getMinOrderAmount(),
						policy.getDiscountAmount(),
						policy.getLabel()));
	}

	public void ensureDefaultThresholdPolicy() {
		captureThresholdPolicy();
		LocalDateTime now = businessTime.getTime();
		OrderThresholdPolicy policy = thresholdPolicyRepository.findTopByOrderByIdAsc()
				.orElseGet(() -> OrderThresholdPolicy.defaultPolicy(now));
		policy.updatePolicy(true, 500_000L, 20_000L, "Ưu đãi đơn từ 500.000 VND", now);
		thresholdPolicyRepository.save(policy);
	}

	public UserAccount requireAccount(String username) {
		Objects.requireNonNull(username, "Username không được để trống.");
		return userAccountManagement.findByUsername(username)
				.orElseThrow(() -> new IllegalStateException("Không tìm thấy tài khoản seed: " + username));
	}

	public int currentStockOf(ProductIdentifier productId) {
		Objects.requireNonNull(productId, "ProductIdentifier không được để trống.");
		return inventory.findByProductIdentifier(productId)
				.map(item -> item.getQuantity().getAmount().intValueExact())
				.orElse(0);
	}

	public long countOrdersByStatus(OrderStatus status) {
		Objects.requireNonNull(status, "OrderStatus không được để trống.");
		return orderManagement.findBy(status).stream().count();
	}

	public void trackOrder(OrderIdentifier orderId) {
		if (orderId != null && !trackedOrderIds.contains(orderId)) {
			trackedOrderIds.add(orderId);
		}
	}

	public void trackReceipt(Long receiptId) {
		if (receiptId != null && !trackedReceiptIds.contains(receiptId)) {
			trackedReceiptIds.add(receiptId);
		}
	}

	public void cleanupAll() {
		for (OrderIdentifier orderId : trackedOrderIds) {
			orderManagement.get(orderId).ifPresent(orderManagement::delete);
		}
		trackedOrderIds.clear();

		for (Long receiptId : trackedReceiptIds) {
			stockReceiptRepository.deleteById(receiptId);
		}
		trackedReceiptIds.clear();

		for (ProductIdentifier productId : trackedProductIds) {
			catalog.findById(productId).ifPresent(product -> {
				List<StockReceipt> relatedReceipts = stockReceiptRepository
						.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(product.getProductCode());
				if (!relatedReceipts.isEmpty()) {
					stockReceiptRepository.deleteAll(relatedReceipts);
				}
				inventory.findByProduct(product).ifPresent(inventory::delete);
				catalog.delete(product);
			});
		}
		trackedProductIds.clear();

		for (Long voucherId : trackedVoucherIds) {
			voucherRepository.deleteById(voucherId);
		}
		trackedVoucherIds.clear();

		if (originalThresholdSnapshot != null) {
			ThresholdSnapshot snapshot = originalThresholdSnapshot;
			originalThresholdSnapshot = null;
			thresholdPolicyRepository.findTopByOrderByIdAsc().ifPresent(policy -> {
				policy.updatePolicy(
						snapshot.enabled(),
						snapshot.minOrderAmount(),
						snapshot.discountAmount(),
						snapshot.label(),
						businessTime.getTime());
				thresholdPolicyRepository.save(policy);
			});
		}
	}

	private static String buildUniqueCode(String prefix) {
		String sanitized = (prefix == null || prefix.isBlank()) ? "T95" : prefix.trim().toUpperCase();
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
		String candidate = sanitized + "-" + suffix;
		return (candidate.length() > 30) ? candidate.substring(0, 30) : candidate;
	}

	private record ThresholdSnapshot(
			boolean enabled,
			long minOrderAmount,
			long discountAmount,
			String label) {
	}

}
