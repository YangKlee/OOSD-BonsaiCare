package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.springframework.data.util.Streamable;

import com.oosd.bonsaicare.dto.InventoryStockView;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.ExpiryStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;

import jakarta.persistence.EntityManager;

@ExtendWith(MockitoExtension.class)
class InventoryQueryUnitTest {

	private static final LocalDateTime FIXED_NOW = LocalDateTime.of(2026, 12, 22, 10, 0, 0);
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

	private InventoryService inventoryService;

	private BonsaiProduct soilProduct;
	private BonsaiProduct wateringCanProduct;
	private BonsaiProduct expiredFertilizer;

	@BeforeEach
	void setUp() {
		inventoryService = new InventoryService(catalog, inventory, stockReceiptRepository, businessTime, entityManager);

		soilProduct = new BonsaiProduct(
				"DT-01",
				"Đất Akadama hạt trung",
				BonsaiCurrencies.vnd(250_000L),
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.REPOTTING_SOIL),
				null,
				"Đất Nhật Bản");

		wateringCanProduct = new BonsaiProduct(
				"BT-01",
				"Bình tưới vòi dài",
				BonsaiCurrencies.vnd(140_000L),
				ProductCategory.WATERING_CAN,
				SaleUnit.PIECE,
				"Bình 1 lít",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.WATERING_MISTING),
				null,
				"Bình tưới inox");

		expiredFertilizer = new BonsaiProduct(
				"PB-02",
				"Phân bón kích rễ",
				BonsaiCurrencies.vnd(95_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BOX,
				"Hộp 250 g",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.ROOT_FLOWER_BOOST),
				LocalDate.of(2026, 11, 30),
				"Phân bón đã quá hạn");
	}

	@Test
	void listInventoryMapsStockBusinessStatusAndExpiryStatusFromBusinessTime() {
		when(businessTime.getTime()).thenReturn(FIXED_NOW);
		when(catalog.findAll()).thenReturn(Streamable.of(soilProduct, wateringCanProduct, expiredFertilizer));
		when(inventory.findAll()).thenReturn(Streamable.of(
				new UniqueInventoryItem(soilProduct, Quantity.of(28)),
				new UniqueInventoryItem(expiredFertilizer, Quantity.of(5))));

		List<InventoryStockView> result = inventoryService.listInventory("all", null);

		assertThat(result).extracting(InventoryStockView::productCode)
				.containsExactly("BT-01", "DT-01", "PB-02");

		InventoryStockView wateringView = result.get(0);
		assertThat(wateringView.stockQuantity()).isZero();
		assertThat(wateringView.isOutOfStock()).isTrue();
		assertThat(wateringView.expiryStatus()).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		assertThat(wateringView.isRestockAllowed()).isTrue();

		InventoryStockView soilView = result.get(1);
		assertThat(soilView.stockQuantity()).isEqualTo(28);
		assertThat(soilView.businessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(soilView.expiryStatus()).isEqualTo(ExpiryStatus.NOT_APPLICABLE);

		InventoryStockView expiredView = result.get(2);
		assertThat(expiredView.stockQuantity()).isEqualTo(5);
		assertThat(expiredView.expiryDate()).isEqualTo(LocalDate.of(2026, 11, 30));
		assertThat(expiredView.expiryStatus()).isEqualTo(ExpiryStatus.EXPIRED);
		assertThat(expiredView.isRestockAllowed()).isFalse();
	}

	@Test
	void listInventoryEvaluatesInactiveProductAndExactExpiryDateBoundaries() {
		BonsaiProduct inactiveTool = new BonsaiProduct(
				"DC-OLD",
				"Kéo tỉa lá đời cũ",
				BonsaiCurrencies.vnd(120_000L),
				ProductCategory.PRUNING_TOOL,
				SaleUnit.PIECE,
				"Kéo 15 cm",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.PRUNING_SHAPING),
				null,
				"Đã ngừng kinh doanh");
		inactiveTool.discontinue();

		BonsaiProduct expiresToday = new BonsaiProduct(
				"PB-TODAY",
				"Phân bón hết hạn hôm nay",
				BonsaiCurrencies.vnd(80_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 500 g",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				TODAY,
				"Biên hợp lệ expiryDate == today");

		BonsaiProduct expiredYesterday = new BonsaiProduct(
				"PB-YEST",
				"Phân bón hết hạn hôm qua",
				BonsaiCurrencies.vnd(80_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 500 g",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				TODAY.minusDays(1),
				"Biên hết hạn expiryDate == today - 1");

		when(businessTime.getTime()).thenReturn(FIXED_NOW);
		when(catalog.findAll()).thenReturn(Streamable.of(inactiveTool, expiresToday, expiredYesterday));
		when(inventory.findAll()).thenReturn(Streamable.of(
				new UniqueInventoryItem(inactiveTool, Quantity.of(6)),
				new UniqueInventoryItem(expiresToday, Quantity.of(4)),
				new UniqueInventoryItem(expiredYesterday, Quantity.of(3))));

		List<InventoryStockView> result = inventoryService.listInventory("all", null);

		assertThat(result).extracting(InventoryStockView::productCode)
				.containsExactly("DC-OLD", "PB-TODAY", "PB-YEST");

		InventoryStockView inactiveView = result.get(0);
		assertThat(inactiveView.businessStatus()).isEqualTo(ProductStatus.INACTIVE);
		assertThat(inactiveView.isRestockAllowed()).isFalse();

		InventoryStockView todayView = result.get(1);
		assertThat(todayView.expiryStatus()).isEqualTo(ExpiryStatus.VALID);
		assertThat(todayView.isRestockAllowed()).isTrue();

		InventoryStockView yesterdayView = result.get(2);
		assertThat(yesterdayView.expiryStatus()).isEqualTo(ExpiryStatus.EXPIRED);
		assertThat(yesterdayView.isRestockAllowed()).isFalse();
	}

	@Test
	void listInventoryFiltersByInStockOutOfStockAndFallsBackToAll() {
		when(businessTime.getTime()).thenReturn(FIXED_NOW);
		when(catalog.findAll()).thenReturn(Streamable.of(soilProduct, wateringCanProduct, expiredFertilizer));
		when(inventory.findAll()).thenReturn(Streamable.of(
				new UniqueInventoryItem(soilProduct, Quantity.of(28)),
				new UniqueInventoryItem(wateringCanProduct, Quantity.of(0)),
				new UniqueInventoryItem(expiredFertilizer, Quantity.of(5))));

		assertThat(inventoryService.listInventory("in_stock", ""))
				.extracting(InventoryStockView::productCode)
				.containsExactly("DT-01", "PB-02");

		assertThat(inventoryService.listInventory("out_of_stock", ""))
				.extracting(InventoryStockView::productCode)
				.containsExactly("BT-01");

		assertThat(inventoryService.listInventory("invalid_value", null))
				.extracting(InventoryStockView::productCode)
				.containsExactly("BT-01", "DT-01", "PB-02");
	}

	@Test
	void listInventoryFiltersByTrimmedIgnoreCaseKeywordOnCodeAndName() {
		when(businessTime.getTime()).thenReturn(FIXED_NOW);
		when(catalog.findAll()).thenReturn(Streamable.of(soilProduct, wateringCanProduct, expiredFertilizer));
		when(inventory.findAll()).thenReturn(Streamable.of(
				new UniqueInventoryItem(soilProduct, Quantity.of(28)),
				new UniqueInventoryItem(wateringCanProduct, Quantity.of(0)),
				new UniqueInventoryItem(expiredFertilizer, Quantity.of(5))));

		assertThat(inventoryService.listInventory("all", "  dt-01  "))
				.extracting(InventoryStockView::productCode)
				.containsExactly("DT-01");

		assertThat(inventoryService.listInventory("in_stock", "  kích rễ "))
				.extracting(InventoryStockView::productCode)
				.containsExactly("PB-02");

		assertThat(inventoryService.listInventory("out_of_stock", "dt-01"))
				.isEmpty();
	}

	@Test
	void listReceiptsReturnsAllOrderedNewestFirstWithIdTieBreakerWhenKeywordIsBlank() {
		StockReceipt newer = new StockReceipt(soilProduct, 20, 8, "manager", FIXED_NOW, "Đợt 2");
		StockReceipt older = new StockReceipt(wateringCanProduct, 10, 0, "manager", FIXED_NOW.minusHours(2), "Đợt 1");
		when(stockReceiptRepository.findAllByOrderByReceivedAtDescIdDesc()).thenReturn(List.of(newer, older));

		List<StockReceipt> receipts = inventoryService.listReceipts("   ");

		assertThat(receipts).containsExactly(newer, older);
		verify(stockReceiptRepository).findAllByOrderByReceivedAtDescIdDesc();
		verifyNoMoreInteractions(stockReceiptRepository);
	}

	@Test
	void listReceiptsTrimsKeywordAndSearchesByProductCodeOrNameWithIdTieBreaker() {
		StockReceipt match = new StockReceipt(soilProduct, 15, 13, "manager", FIXED_NOW, "Nhập bổ sung");
		when(stockReceiptRepository
				.findByProductCodeContainingIgnoreCaseOrProductNameContainingIgnoreCaseOrderByReceivedAtDescIdDesc(
						"Akadama", "Akadama"))
				.thenReturn(List.of(match));

		List<StockReceipt> receipts = inventoryService.listReceipts("  Akadama  ");

		assertThat(receipts).containsExactly(match);
		verify(stockReceiptRepository)
				.findByProductCodeContainingIgnoreCaseOrProductNameContainingIgnoreCaseOrderByReceivedAtDescIdDesc(
						"Akadama", "Akadama");
	}

}
