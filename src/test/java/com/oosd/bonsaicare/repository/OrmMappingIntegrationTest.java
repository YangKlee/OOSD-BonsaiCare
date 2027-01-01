package com.oosd.bonsaicare.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.ExpiryStatus;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.model.Voucher;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@SpringBootTest
@Transactional
class OrmMappingIntegrationTest {

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private Environment environment;

	@Autowired
	private BonsaiCatalog bonsaiCatalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private StockReceiptRepository stockReceiptRepository;

	@Autowired
	private OrderManagement<BonsaiOrder> orderManagement;

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private VoucherRepository voucherRepository;

	@Autowired
	private OrderThresholdPolicyRepository thresholdPolicyRepository;

	@Test
	void timezoneAndJpaDefaultsConfigured() {
		assertThat(TimeZone.getDefault().getID()).isEqualTo("Asia/Ho_Chi_Minh");
		assertThat(environment.getProperty("spring.jpa.open-in-view")).isEqualTo("false");
	}

	@Test
	void bonsaiProductMappingAndDomainRules() {
		LocalDate today = LocalDate.now();
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();

		BonsaiProduct fertilizer = bonsaiCatalog.save(new BonsaiProduct(
				"  pb-" + suffix.toLowerCase() + "  ",
				"Phân hữu cơ vi sinh Nhật Bản",
				BonsaiCurrencies.vnd(120_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				Set.of(PlantType.BONSAI, PlantType.ORCHID),
				Set.of(CarePurpose.NUTRITION, CarePurpose.ROOT_FLOWER_BOOST),
				today.plusMonths(6),
				"Phân bón hữu cơ tan chậm"));

		BonsaiProduct soil = bonsaiCatalog.save(new BonsaiProduct(
				"DT-" + suffix,
				"Đất Akadama hạt trung",
				BonsaiCurrencies.vnd(250_000L),
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				Set.of(PlantType.BONSAI, PlantType.SUCCULENT_CACTUS),
				Set.of(CarePurpose.REPOTTING_SOIL),
				null,
				"Giá thể vô cơ Nhật Bản"));

		BonsaiProduct tool = bonsaiCatalog.save(new BonsaiProduct(
				"DC-" + suffix,
				"Kéo tỉa cành đa năng",
				BonsaiCurrencies.vnd(180_000L),
				ProductCategory.PRUNING_TOOL,
				SaleUnit.PIECE,
				"Cái 20 cm",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.PRUNING_SHAPING),
				null,
				null));

		entityManager.flush();
		entityManager.clear();

		String fertCode = "PB-" + suffix;
		assertThat(bonsaiCatalog.existsByProductCode(fertCode)).isTrue();
		assertThat(bonsaiCatalog.findByBusinessStatus(ProductStatus.ACTIVE))
				.extracting(BonsaiProduct::getProductCode)
				.contains(fertCode, "DT-" + suffix, "DC-" + suffix);

		BonsaiProduct reloadedFert = bonsaiCatalog.findByProductCode(fertCode).orElseThrow();
		assertThat(reloadedFert.getPriceVnd()).isEqualTo(120_000L);
		assertThat(reloadedFert.getSuitablePlantTypes()).containsExactlyInAnyOrder(PlantType.BONSAI, PlantType.ORCHID);
		assertThat(reloadedFert.getCarePurposes()).containsExactlyInAnyOrder(CarePurpose.NUTRITION, CarePurpose.ROOT_FLOWER_BOOST);
		assertThat(reloadedFert.getExpiryStatus(today)).isEqualTo(ExpiryStatus.VALID);
		assertThat(reloadedFert.isSellableOn(today)).isTrue();
		assertThat(reloadedFert.getExpiryStatus(today.plusMonths(7))).isEqualTo(ExpiryStatus.EXPIRED);

		reloadedFert.discontinue();
		assertThat(reloadedFert.getBusinessStatus()).isEqualTo(ProductStatus.INACTIVE);
		assertThat(reloadedFert.isSellableOn(today)).isFalse();
		reloadedFert.reactivate(today);
		assertThat(reloadedFert.getBusinessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(reloadedFert.isSellableOn(today)).isTrue();

		BonsaiProduct reloadedSoil = bonsaiCatalog.findById(soil.getId()).orElseThrow();
		assertThat(reloadedSoil.getExpiryDate()).isNull();
		assertThat(reloadedSoil.getExpiryStatus(today)).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		assertThat(reloadedSoil.isSellableOn(today)).isTrue();

		BonsaiProduct reloadedTool = bonsaiCatalog.findById(tool.getId()).orElseThrow();
		assertThat(reloadedTool.getSuitablePlantTypes()).containsExactly(PlantType.GENERAL);
		assertThat(reloadedTool.getExpiryStatus(today)).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		assertThat(reloadedTool.isSellableOn(today)).isTrue();
		assertThat(fertilizer.getId()).isEqualTo(reloadedFert.getId());
	}

	@Test
	void inventoryPessimisticLockAndStockReceiptMapping() {
		LocalDate today = LocalDate.now();
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
		String productCode = "PB-INV-" + suffix;

		BonsaiProduct product = bonsaiCatalog.save(new BonsaiProduct(
				productCode,
				"Phân bón NPK tan chậm",
				BonsaiCurrencies.vnd(95_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BOX,
				"Hộp 500 g",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				today.plusYears(1),
				"Nhập thử nghiệm ORM"));

		inventory.save(new UniqueInventoryItem(product, Quantity.of(10)));
		entityManager.flush();
		entityManager.clear();

		UniqueInventoryItem lockedItem = entityManager.createQuery(
				"SELECT i FROM UniqueInventoryItem i WHERE i.product.id = :productId",
				UniqueInventoryItem.class)
				.setParameter("productId", product.getId())
				.setLockMode(LockModeType.PESSIMISTIC_WRITE)
				.getSingleResult();

		int stockBefore = lockedItem.getQuantity().getAmount().intValueExact();
		assertThat(stockBefore).isEqualTo(10);

		lockedItem.increaseQuantity(Quantity.of(5));
		inventory.save(lockedItem);

		BonsaiProduct refProduct = bonsaiCatalog.findById(product.getId()).orElseThrow();
		StockReceipt savedReceipt = stockReceiptRepository.save(new StockReceipt(
				refProduct,
				5,
				stockBefore,
				"manager",
				LocalDateTime.now(),
				"Phiếu nhập kiểm thử ORM"));

		entityManager.flush();
		entityManager.clear();

		assertThat(stockReceiptRepository.existsByProduct(refProduct)).isTrue();

		StockReceipt reloaded = stockReceiptRepository.findByReceiptNumber(savedReceipt.getReceiptNumber()).orElseThrow();
		assertThat(reloaded.getStockBefore()).isEqualTo(10);
		assertThat(reloaded.getStockAfter()).isEqualTo(15);
		assertThat(reloaded.getQuantity()).isEqualTo(5);
		assertThat(reloaded.getProductCode()).isEqualTo(productCode);
		assertThat(reloaded.getPerformedBy()).isEqualTo("manager");

		List<StockReceipt> byKeyword = stockReceiptRepository
				.findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(suffix.toLowerCase());
		assertThat(byKeyword).extracting(StockReceipt::getReceiptNumber).contains(savedReceipt.getReceiptNumber());
		assertThat(stockReceiptRepository.findAllByOrderByReceivedAtDesc())
				.extracting(StockReceipt::getReceiptNumber)
				.contains(savedReceipt.getReceiptNumber());
	}

	@Test
	void bonsaiOrderSnapshotsLobPaymentAndSalespointLifecycle() {
		LocalDate today = LocalDate.now();
		String suffix = UUID.randomUUID().toString().substring(0, 6).toLowerCase();

		UserAccount account = userAccountManagement.create(
				"staff_" + suffix,
				UnencryptedPassword.of("Secret@12345"),
				"staff_" + suffix + "@bonsaicare.local",
				Role.of("STAFF"));

		BonsaiProduct product = bonsaiCatalog.save(new BonsaiProduct(
				"PB-ORD-" + suffix.toUpperCase(),
				"Phân bón kích rễ N3M",
				BonsaiCurrencies.vnd(200_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BOX,
				"Hộp 500 g",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.ROOT_FLOWER_BOOST),
				today.plusMonths(8),
				"Dùng cho kiểm thử đơn hàng"));

		inventory.save(new UniqueInventoryItem(product, Quantity.of(10)));

		Cart cart = new Cart();
		cart.addOrUpdateItem(product, Quantity.of(2));

		BonsaiPaymentMethod paymentMethod = new BonsaiPaymentMethod(
				PaymentMethodType.CREDIT_CARD,
				"Thẻ tín dụng / ghi nợ",
				"**** **** **** 4242 | NGUYEN VAN A | 12/29");

		BonsaiOrder order = new BonsaiOrder(
				null,
				account.getId(),
				account.getUsername(),
				"Nguyễn Minh An",
				"0901234567",
				paymentMethod,
				PaymentStatus.PAID,
				UUID.randomUUID().toString(),
				"method=CREDIT_CARD;card=**** **** **** 4242;holder=NGUYEN VAN A;exp=12/29",
				400_000L,
				"BONSAI20K",
				"BONSAI20K|FIXED_AMOUNT|20000",
				20_000L,
				"Voucher BONSAI20K: -20.000 VND");

		cart.addItemsTo(order);
		order.addChargeLine(BonsaiCurrencies.vnd(-20_000L), "Voucher BONSAI20K (-20.000 VND)");
		order.addItemSnapshot(OrderItemSnapshot.fromProduct(product, 2));

		order = orderManagement.save(order);
		assertThat(orderManagement.payOrder(order)).isTrue();
		orderManagement.completeOrder(order);
		order.markCompletedAt(LocalDateTime.now());
		order = orderManagement.save(order);

		entityManager.flush();
		entityManager.clear();

		BonsaiOrder reloaded = orderManagement.get(order.getId()).orElseThrow();
		assertThat(reloaded.getOrderStatus()).isEqualTo(OrderStatus.COMPLETED);
		assertThat(reloaded.getCreatorUsernameSnapshot()).isEqualTo(account.getUsername());
		assertThat(reloaded.getCustomerName()).isEqualTo("Nguyễn Minh An");
		assertThat(reloaded.getCustomerPhone()).isEqualTo("0901234567");
		assertThat(reloaded.getPaymentMethod()).isInstanceOf(BonsaiPaymentMethod.class);
		BonsaiPaymentMethod reloadedMethod = (BonsaiPaymentMethod) reloaded.getPaymentMethod();
		assertThat(reloadedMethod.getMethodType()).isEqualTo(PaymentMethodType.CREDIT_CARD);
		assertThat(reloadedMethod.getDescription()).isEqualTo("Thẻ tín dụng / ghi nợ");
		assertThat(reloadedMethod.getMaskedSummary()).isEqualTo("**** **** **** 4242 | NGUYEN VAN A | 12/29");
		assertThat(reloaded.getPaymentMethodType()).isEqualTo(PaymentMethodType.CREDIT_CARD);
		assertThat(reloaded.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
		assertThat(reloaded.getPayableTotal()).isEqualTo(380_000L);
		assertThat(BonsaiCurrencies.toVndLong(reloaded.getTotal())).isEqualTo(380_000L);
		assertThat(reloaded.getAppliedVoucherCode()).isEqualTo("BONSAI20K");
		assertThat(reloaded.getCompletedAt()).isNotNull();
		assertThat(reloaded.getItemSnapshots()).hasSize(1);
		OrderItemSnapshot snapshot = reloaded.getItemSnapshots().getFirst();
		assertThat(snapshot.getUnitPriceAtSale()).isEqualTo(200_000L);
		assertThat(snapshot.getQuantity()).isEqualTo(2);
		assertThat(snapshot.getLineTotal()).isEqualTo(400_000L);
		assertThat(snapshot.getProductCode()).isEqualTo(product.getProductCode());

		UniqueInventoryItem afterSale = inventory.findByProduct(product).orElseThrow();
		assertThat(afterSale.getQuantity().getAmount().intValueExact()).isEqualTo(8);
	}

	@Test
	void voucherAndThresholdPolicyMapping() {
		LocalDateTime from = LocalDateTime.of(2026, 12, 1, 0, 0, 0);
		LocalDateTime to = LocalDateTime.of(2026, 12, 31, 23, 59, 59);
		String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();

		String pctCode = "pct-" + suffix.toLowerCase();
		String fixCode = "FIX-" + suffix;

		voucherRepository.save(new Voucher(
				pctCode,
				"Giảm 10% tối đa 50.000 VND",
				DiscountType.PERCENTAGE,
				10L,
				50_000L,
				200_000L,
				from,
				to,
				true));

		voucherRepository.save(new Voucher(
				fixCode,
				"Giảm 30.000 VND cho đơn từ 300.000 VND",
				DiscountType.FIXED_AMOUNT,
				30_000L,
				null,
				300_000L,
				from,
				to,
				true));

		OrderThresholdPolicy savedPolicy = thresholdPolicyRepository.save(
				OrderThresholdPolicy.defaultPolicy(LocalDateTime.now()));

		entityManager.flush();
		entityManager.clear();

		String normalizedPctCode = "PCT-" + suffix;
		assertThat(voucherRepository.existsByCode(normalizedPctCode)).isTrue();
		Voucher pct = voucherRepository.findByCode(normalizedPctCode).orElseThrow();
		assertThat(pct.isApplicable(200_000L, from)).isTrue();
		assertThat(pct.isApplicable(200_000L, to)).isTrue();
		assertThat(pct.isApplicable(199_999L, from)).isFalse();
		assertThat(pct.isApplicable(200_000L, from.minusSeconds(1))).isFalse();
		assertThat(pct.isApplicable(200_000L, to.plusSeconds(1))).isFalse();

		Voucher fix = voucherRepository.findByCode(fixCode).orElseThrow();
		assertThat(fix.getDiscountType()).isEqualTo(DiscountType.FIXED_AMOUNT);
		assertThat(fix.getMaxDiscountAmount()).isNull();
		assertThat(voucherRepository.findAllByOrderByCodeAsc())
				.extracting(Voucher::getCode)
				.contains(fixCode, normalizedPctCode);

		OrderThresholdPolicy reloadedPolicy = thresholdPolicyRepository.findTopByOrderByIdAsc().orElseThrow();
		assertThat(reloadedPolicy.getId()).isNotNull();
		assertThat(savedPolicy.getId()).isNotNull();
		assertThat(reloadedPolicy.isEligible(500_000L)).isTrue();
		assertThat(reloadedPolicy.isEligible(499_999L)).isFalse();
	}

}
