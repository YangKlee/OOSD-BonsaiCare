package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.UserAccount;

import com.oosd.bonsaicare.exception.InventoryRestockException;
import com.oosd.bonsaicare.exception.ResourceNotFoundException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;

/**
 * Kiểm thử đơn vị thuần (JUnit 5 + Mockito) cho {@link InventoryService#acquirePessimisticLock},
 * {@link InventoryService#restock} và các bất biến của {@link StockReceipt} (TASK-87 / US-07).
 */
@ExtendWith(MockitoExtension.class)
class InventoryRestockUnitTest {

	private static final LocalDateTime FIXED_NOW = LocalDateTime.of(2026, 12, 22, 14, 30, 15);
	private static final LocalDate TODAY = FIXED_NOW.toLocalDate();

	@Mock
	private BonsaiCatalog catalog;

	@Mock
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Mock
	private StockReceiptRepository stockReceiptRepository;

	@Mock
	private BusinessTime businessTime;

	@Mock
	private EntityManager entityManager;

	@Mock
	private TypedQuery<UniqueInventoryItem> lockQuery;

	private InventoryService inventoryService;
	private BonsaiProduct activeFertilizer;
	private BonsaiProduct inorganicSoil;
	private BonsaiProduct expiredFertilizer;
	private BonsaiProduct inactiveTool;

	@BeforeEach
	void setUp() {
		inventoryService = new InventoryService(catalog, inventory, stockReceiptRepository, businessTime, entityManager);

		activeFertilizer = new BonsaiProduct(
				"PB-BS01",
				"Phân bón hữu cơ Nhật",
				BonsaiCurrencies.vnd(120_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				TODAY.plusMonths(6),
				"Phân bón còn hạn");

		inorganicSoil = new BonsaiProduct(
				"DT-01",
				"Đất Akadama hạt trung",
				BonsaiCurrencies.vnd(250_000L),
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.REPOTTING_SOIL),
				null,
				"Giá thể vô cơ không hạn dùng");

		expiredFertilizer = new BonsaiProduct(
				"PB-EXP",
				"Phân bón kích rễ cũ",
				BonsaiCurrencies.vnd(95_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BOX,
				"Hộp 250 g",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.ROOT_FLOWER_BOOST),
				TODAY.minusDays(1),
				"Đã quá hạn");

		inactiveTool = new BonsaiProduct(
				"DC-OLD",
				"Kéo tỉa lá ngừng bán",
				BonsaiCurrencies.vnd(180_000L),
				ProductCategory.PRUNING_TOOL,
				SaleUnit.PIECE,
				"Cái 18 cm",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.PRUNING_SHAPING),
				null,
				"Đã ngừng kinh doanh");
		inactiveTool.discontinue();
	}

	@Test
	void acquirePessimisticLockUsesPessimisticWriteAndThrows404WhenMissing() {
		UniqueInventoryItem item = new UniqueInventoryItem(activeFertilizer, Quantity.of(10));
		stubLockQuery(activeFertilizer.getId(), List.of(item));

		UniqueInventoryItem locked = inventoryService.acquirePessimisticLock(activeFertilizer.getId());

		assertThat(locked).isSameAs(item);
		verify(lockQuery).setParameter("productId", activeFertilizer.getId());
		verify(lockQuery).setLockMode(LockModeType.PESSIMISTIC_WRITE);
		verify(entityManager).refresh(item, LockModeType.PESSIMISTIC_WRITE);

		stubLockQuery(inorganicSoil.getId(), List.of());
		assertThatThrownBy(() -> inventoryService.acquirePessimisticLock(inorganicSoil.getId()))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> inventoryService.acquirePessimisticLock(null))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void restockActiveProductAndNoExpirySoilIncreasesStockAndSavesImmutableGuidReceipt() {
		UserAccount manager = mock(UserAccount.class);
		when(manager.getUsername()).thenReturn("manager");
		when(businessTime.getTime()).thenReturn(FIXED_NOW);
		when(stockReceiptRepository.save(any(StockReceipt.class))).thenAnswer(inv -> inv.getArgument(0));

		// Case 1: FERTILIZER còn hạn
		UniqueInventoryItem fertilizerItem = new UniqueInventoryItem(activeFertilizer, Quantity.of(10));
		when(catalog.findById(activeFertilizer.getId())).thenReturn(Optional.of(activeFertilizer));
		stubLockQuery(activeFertilizer.getId(), List.of(fertilizerItem));

		StockReceipt receipt = inventoryService.restock(activeFertilizer.getId(), 50, "  Nhập lô mới  ", manager);

		assertThat(fertilizerItem.getQuantity().getAmount().intValueExact()).isEqualTo(60);
		assertThat(receipt.getStockBefore()).isEqualTo(10);
		assertThat(receipt.getQuantity()).isEqualTo(50);
		assertThat(receipt.getStockAfter()).isEqualTo(60);
		assertThat(receipt.getPerformedBy()).isEqualTo("manager");
		assertThat(receipt.getReceivedAt()).isEqualTo(FIXED_NOW);
		assertThat(receipt.getReceiptNote()).isEqualTo("Nhập lô mới");
		assertThat(receipt.getReceiptNumber()).hasSize(36);
		assertThat(UUID.fromString(receipt.getReceiptNumber())).isNotNull();
		verify(inventory).save(fertilizerItem);
		verify(lockQuery).setLockMode(LockModeType.PESSIMISTIC_WRITE);
		InOrder order = inOrder(entityManager, lockQuery, catalog, inventory, stockReceiptRepository);
		order.verify(entityManager).createQuery(anyString(), eq(UniqueInventoryItem.class));
		order.verify(lockQuery).setLockMode(LockModeType.PESSIMISTIC_WRITE);
		order.verify(lockQuery).getResultList();
		order.verify(entityManager).refresh(fertilizerItem, LockModeType.PESSIMISTIC_WRITE);
		order.verify(catalog).findById(activeFertilizer.getId());
		order.verify(entityManager).refresh(activeFertilizer);
		order.verify(inventory).save(fertilizerItem);
		order.verify(stockReceiptRepository).save(any(StockReceipt.class));

		// Case 2: SOIL không hạn dùng (D5)
		UniqueInventoryItem soilItem = new UniqueInventoryItem(inorganicSoil, Quantity.of(28));
		when(catalog.findById(inorganicSoil.getId())).thenReturn(Optional.of(inorganicSoil));
		stubLockQuery(inorganicSoil.getId(), List.of(soilItem));

		StockReceipt soilReceipt = inventoryService.restock(inorganicSoil.getId(), 20, "   ", manager);

		assertThat(soilItem.getQuantity().getAmount().intValueExact()).isEqualTo(48);
		assertThat(soilReceipt.getStockBefore()).isEqualTo(28);
		assertThat(soilReceipt.getStockAfter()).isEqualTo(48);
		assertThat(soilReceipt.getReceiptNote()).isNull();
	}

	@Test
	void restockLocksBeforeCheckingProductAndRejectsInactiveOrExpiredWithoutSaving() {
		when(businessTime.getTime()).thenReturn(FIXED_NOW);

		UniqueInventoryItem inactiveItem = new UniqueInventoryItem(inactiveTool, Quantity.of(5));
		stubLockQuery(inactiveTool.getId(), List.of(inactiveItem));
		when(catalog.findById(inactiveTool.getId())).thenReturn(Optional.of(inactiveTool));

		assertThatThrownBy(() -> inventoryService.restock(inactiveTool.getId(), 10, "Ghi chú", "manager"))
				.isInstanceOf(InventoryRestockException.class)
				.hasMessageContaining("đã ngừng kinh doanh")
				.satisfies(ex -> assertThat(((InventoryRestockException) ex).getErrorCode())
						.isEqualTo(InventoryRestockException.CODE_PRODUCT_NOT_SELLABLE));

		InOrder inactiveOrder = inOrder(entityManager, catalog);
		inactiveOrder.verify(entityManager).refresh(inactiveItem, LockModeType.PESSIMISTIC_WRITE);
		inactiveOrder.verify(catalog).findById(inactiveTool.getId());
		inactiveOrder.verify(entityManager).refresh(inactiveTool);

		UniqueInventoryItem expiredItem = new UniqueInventoryItem(expiredFertilizer, Quantity.of(3));
		stubLockQuery(expiredFertilizer.getId(), List.of(expiredItem));
		when(catalog.findById(expiredFertilizer.getId())).thenReturn(Optional.of(expiredFertilizer));

		assertThatThrownBy(() -> inventoryService.restock(expiredFertilizer.getId(), 10, "Ghi chú", "manager"))
				.isInstanceOf(InventoryRestockException.class)
				.hasMessageContaining("đã hết hạn sử dụng")
				.hasMessageContaining("A-05");

		verify(entityManager).refresh(expiredItem, LockModeType.PESSIMISTIC_WRITE);
		verify(entityManager).refresh(expiredFertilizer);
		verifyNoInteractions(inventory, stockReceiptRepository);
	}

	@Test
	void restockRejectsBoundaryViolationsOverflowAndMissingProductOrPerformer() {
		assertThatThrownBy(() -> inventoryService.restock(activeFertilizer.getId(), 0, null, "manager"))
				.isInstanceOf(InventoryRestockException.class)
				.satisfies(ex -> {
					InventoryRestockException ire = (InventoryRestockException) ex;
					assertThat(ire.getErrorCode()).isEqualTo(InventoryRestockException.CODE_INVALID_QUANTITY);
					assertThat(ire.getField()).isEqualTo("quantity");
				});

		assertThatThrownBy(() -> inventoryService.restock(activeFertilizer.getId(), -5, null, "manager"))
				.isInstanceOf(InventoryRestockException.class);

		String note256 = "A".repeat(256);
		assertThatThrownBy(() -> inventoryService.restock(activeFertilizer.getId(), 5, note256, "manager"))
				.isInstanceOf(InventoryRestockException.class)
				.satisfies(ex -> {
					InventoryRestockException ire = (InventoryRestockException) ex;
					assertThat(ire.getErrorCode()).isEqualTo(InventoryRestockException.CODE_INVALID_NOTE);
					assertThat(ire.getField()).isEqualTo("note");
				});

		// Tràn số int (stockBefore + quantity > Integer.MAX_VALUE)
		when(businessTime.getTime()).thenReturn(FIXED_NOW);
		when(catalog.findById(activeFertilizer.getId())).thenReturn(Optional.of(activeFertilizer));
		UniqueInventoryItem nearMaxItem = new UniqueInventoryItem(activeFertilizer, Quantity.of(Integer.MAX_VALUE - 5));
		stubLockQuery(activeFertilizer.getId(), List.of(nearMaxItem));
		assertThatThrownBy(() -> inventoryService.restock(activeFertilizer.getId(), 10, null, "manager"))
				.isInstanceOf(InventoryRestockException.class)
				.satisfies(ex -> assertThat(((InventoryRestockException) ex).getErrorCode())
						.isEqualTo(InventoryRestockException.CODE_STOCK_OVERFLOW));

		// Product không tồn tại -> 404
		ProductIdentifier missingId = ProductIdentifier.of("missing-product-id");
		stubLockQuery(missingId, List.of());
		assertThatThrownBy(() -> inventoryService.restock(missingId, 5, null, "manager"))
				.isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> inventoryService.restock(null, 5, null, "manager"))
				.isInstanceOf(ResourceNotFoundException.class);

		// Performer thiếu
		assertThatThrownBy(() -> inventoryService.restock(activeFertilizer.getId(), 5, null, (UserAccount) null))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void stockReceiptEnforcesAllDomainInvariants() {
		assertThatThrownBy(() -> new StockReceipt(activeFertilizer, 0, 10, "manager", FIXED_NOW, null))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new StockReceipt(activeFertilizer, 5, -1, "manager", FIXED_NOW, null))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new StockReceipt(activeFertilizer, 5, 10, "   ", FIXED_NOW, null))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new StockReceipt(activeFertilizer, 5, 10, "a".repeat(31), FIXED_NOW, null))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new StockReceipt(activeFertilizer, 5, 10, "manager", FIXED_NOW, "x".repeat(256)))
				.isInstanceOf(IllegalArgumentException.class);

		StockReceipt valid = new StockReceipt(activeFertilizer, 15, 5, " manager ", FIXED_NOW, "  ");
		assertThat(valid.getReceiptNumber()).hasSize(36);
		assertThat(valid.getProductCode()).isEqualTo("PB-BS01");
		assertThat(valid.getProductName()).isEqualTo("Phân bón hữu cơ Nhật");
		assertThat(valid.getStockBefore()).isEqualTo(5);
		assertThat(valid.getStockAfter()).isEqualTo(20);
		assertThat(valid.getPerformedBy()).isEqualTo("manager");
		assertThat(valid.getReceiptNote()).isNull();
	}

	private void stubLockQuery(ProductIdentifier productId, List<UniqueInventoryItem> result) {
		when(entityManager.createQuery(anyString(), eq(UniqueInventoryItem.class))).thenReturn(lockQuery);
		when(lockQuery.setParameter("productId", productId)).thenReturn(lockQuery);
		when(lockQuery.setLockMode(LockModeType.PESSIMISTIC_WRITE)).thenReturn(lockQuery);
		when(lockQuery.getResultList()).thenReturn(result);
	}

}
