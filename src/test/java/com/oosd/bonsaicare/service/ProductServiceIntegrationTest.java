package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.support.TransactionTemplate;

import com.oosd.bonsaicare.dto.ProductCreateRequest;
import com.oosd.bonsaicare.dto.ProductDetailView;
import com.oosd.bonsaicare.dto.ProductUpdateRequest;
import com.oosd.bonsaicare.exception.DuplicateProductCodeException;
import com.oosd.bonsaicare.exception.InvalidProductException;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.ExpiryStatus;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.StockReceiptRepository;

/**
 * Kiểm thử tích hợp cho {@link ProductService} (không gắn {@code @Transactional} ở mức lớp
 * để kiểm chứng thực tế {@code open-in-view=false}, JPQL {@code existsInAnyOrder}, khóa 04 trường
 * và {@code @PreAuthorize("hasRole('MANAGER')")}).
 */
@SpringBootTest
class ProductServiceIntegrationTest {

	@Autowired
	private ProductService productService;

	@Autowired
	private BonsaiCatalog catalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private StockReceiptRepository stockReceiptRepository;

	@Autowired
	private OrderManagement<BonsaiOrder> orderManagement;

	@Autowired
	private UserAccountManagement userAccountManagement;

	@Autowired
	private BusinessTime businessTime;

	@Autowired
	private TransactionTemplate transactionTemplate;

	@Test
	@WithMockUser(roles = "MANAGER")
	void createProductPersistsActiveAndZeroInventoryAtomicallyAndReadsOutsideTx() {
		LocalDate today = businessTime.getTime().toLocalDate();
		String code = uniqueCode("PB");

		ProductCreateRequest request = fertilizerRequest("  " + code.toLowerCase() + "  ", today.plusMonths(6));
		ProductDetailView created = productService.createProduct(request);

		assertThat(created.productCode()).isEqualTo(code);
		assertThat(created.businessStatus()).isEqualTo(ProductStatus.ACTIVE);
		assertThat(created.stockQuantity()).isZero();
		assertThat(created.fieldsLocked()).isFalse();
		assertThat(created.expiryStatus()).isEqualTo(ExpiryStatus.VALID);

		ProductDetailView reloaded = productService.getProductDetail(created.id());
		assertThat(reloaded.suitablePlantTypes()).containsExactly(PlantType.BONSAI);
		assertThat(reloaded.carePurposes()).containsExactly(CarePurpose.NUTRITION);
		assertThat(reloaded.stockQuantity()).isZero();
		assertThat(catalog.existsInAnyOrder(created.id())).isFalse();
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void createProductRejectsDuplicateCodeOfInactiveProduct() {
		LocalDate today = businessTime.getTime().toLocalDate();
		String code = uniqueCode("DC");

		ProductCreateRequest request = durableRequest(code, ProductCategory.WATERING_CAN);
		ProductDetailView created = productService.createProduct(request);

		transactionTemplate.executeWithoutResult(status -> {
			BonsaiProduct product = catalog.findById(created.id()).orElseThrow();
			product.discontinue();
			catalog.save(product);
		});

		ProductCreateRequest duplicateRequest = durableRequest("  " + code.toLowerCase() + "  ", ProductCategory.WATERING_CAN);
		assertThatThrownBy(() -> productService.createProduct(duplicateRequest))
				.isInstanceOf(DuplicateProductCodeException.class)
				.hasMessageContaining(code);
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void fieldsLockTriggersOnStockPositiveAndOnStockReceiptWhenStockIsZero() {
		LocalDate today = businessTime.getTime().toLocalDate();
		String code = uniqueCode("DT");

		ProductCreateRequest request = new ProductCreateRequest();
		request.setProductCode(code);
		request.setName("Đất Akadama Nhật Bản");
		request.setPrice(250_000L);
		request.setCategory(ProductCategory.SOIL);
		request.setSaleUnit(SaleUnit.SACK);
		request.setPackagingSpec("Bao 5 lít");
		request.setSuitablePlantTypes(Set.of(PlantType.BONSAI));
		request.setCarePurposes(Set.of(CarePurpose.REPOTTING_SOIL));
		request.setExpiryDate(null);

		ProductDetailView created = productService.createProduct(request);
		assertThat(productService.getProductDetail(created.id()).fieldsLocked()).isFalse();

		// Nhánh 1: stock > 0
		transactionTemplate.executeWithoutResult(status -> {
			UniqueInventoryItem item = inventory.findByProductIdentifier(created.id()).orElseThrow();
			item.increaseQuantity(Quantity.of(4));
			inventory.save(item);
		});
		assertThat(productService.getProductDetail(created.id()).fieldsLocked()).isTrue();

		// Nhánh 2: stock về lại 0 nhưng vẫn tồn tại StockReceipt
		transactionTemplate.executeWithoutResult(status -> {
			BonsaiProduct product = catalog.findById(created.id()).orElseThrow();
			stockReceiptRepository.save(new StockReceipt(
					product, 4, 0, "manager", LocalDateTime.now(), "Nhập kiểm thử khóa 04 trường"));
			UniqueInventoryItem item = inventory.findByProductIdentifier(created.id()).orElseThrow();
			item.decreaseQuantity(Quantity.of(4));
			inventory.save(item);
		});

		ProductDetailView detailAfterReceipt = productService.getProductDetail(created.id());
		assertThat(detailAfterReceipt.stockQuantity()).isZero();
		assertThat(detailAfterReceipt.fieldsLocked()).isTrue();

		ProductUpdateRequest changeSpec = ProductUpdateRequest.fromEntity(catalog.findById(created.id()).orElseThrow());
		changeSpec.setPackagingSpec("Bao 10 lít");
		assertThatThrownBy(() -> productService.updateProduct(created.id(), changeSpec))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("packagingSpec");

		// Biên ngày hợp lệ cho SOIL có hạn (không bị ảnh hưởng bởi test trên)
		assertThat(detailAfterReceipt.expiryDate()).isNull();
		assertThat(detailAfterReceipt.expiryStatus()).isEqualTo(ExpiryStatus.NOT_APPLICABLE);
		assertThat(today).isNotNull();
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void updateAfterOrderLocksFourFieldsPreservesStockAndOrderItemSnapshot() {
		LocalDate today = businessTime.getTime().toLocalDate();
		String code = uniqueCode("PBORD");
		String username = "cust_" + UUID.randomUUID().toString().substring(0, 6).toLowerCase();

		ProductDetailView created = productService.createProduct(fertilizerRequest(code, today.plusMonths(8)));

		BonsaiOrder savedOrder = transactionTemplate.execute(status -> {
			BonsaiProduct product = catalog.findById(created.id()).orElseThrow();
			UniqueInventoryItem item = inventory.findByProductIdentifier(created.id()).orElseThrow();
			item.increaseQuantity(Quantity.of(5));
			inventory.save(item);

			UserAccount account = userAccountManagement.create(
					username,
					UnencryptedPassword.of("Secret@12345"),
					username + "@bonsaicare.local",
					Role.of("CUSTOMER"));

			Cart cart = new Cart();
			cart.addOrUpdateItem(product, Quantity.of(5));

			BonsaiPaymentMethod method = new BonsaiPaymentMethod(
					PaymentMethodType.CASH,
					"Tiền mặt tại quầy",
					"CASH");

			BonsaiOrder order = new BonsaiOrder(
					null,
					account.getId(),
					account.getUsername(),
					method,
					PaymentStatus.PAID,
					UUID.randomUUID().toString(),
					"method=CASH;received=600000",
					null,
					600_000L,
					"TEST20K",
					"TEST20K|FIXED_AMOUNT|20000",
					20_000L,
					"Voucher TEST20K: -20.000 VND");
			cart.addItemsTo(order);
			// Salespoint 11.0.0 Order.getTotal() trả 0 EUR khi danh sách ChargeLine rỗng; thêm ChargeLine VND giống OrmMappingIntegrationTest.
			order.addChargeLine(com.oosd.bonsaicare.model.BonsaiCurrencies.vnd(-20_000L), "Voucher TEST20K (-20.000 VND)");
			order.addItemSnapshot(OrderItemSnapshot.fromProduct(product, 5));
			order = orderManagement.save(order);
			orderManagement.payOrder(order);
			orderManagement.completeOrder(order);
			return order;
		});

		// Sau khi bán hết 5 sản phẩm: stock == 0, không có StockReceipt nhưng đã xuất hiện trong BonsaiOrder
		assertThat(catalog.existsInAnyOrder(created.id())).isTrue();
		ProductDetailView afterOrder = productService.getProductDetail(created.id());
		assertThat(afterOrder.stockQuantity()).isZero();
		assertThat(afterOrder.fieldsLocked()).isTrue();

		// Cố sửa nhóm hàng -> bị chặn 400 (InvalidProductException)
		ProductUpdateRequest changeCategory = transactionTemplate.execute(
				status -> ProductUpdateRequest.fromEntity(catalog.findById(created.id()).orElseThrow()));
		changeCategory.setCategory(ProductCategory.SOIL);
		assertThatThrownBy(() -> productService.updateProduct(created.id(), changeCategory))
				.isInstanceOf(InvalidProductException.class)
				.extracting("field")
				.isEqualTo("category");

		// Cập nhật tên và giá hợp lệ -> giữ nguyên tồn kho và không đổi snapshot đơn cũ (BR-08)
		ProductUpdateRequest updateNameAndPrice = transactionTemplate.execute(
				status -> ProductUpdateRequest.fromEntity(catalog.findById(created.id()).orElseThrow()));
		updateNameAndPrice.setName("Phân hữu cơ vi sinh (phiên bản tên mới)");
		updateNameAndPrice.setPrice(199_000L);
		ProductDetailView updated = productService.updateProduct(created.id(), updateNameAndPrice);

		assertThat(updated.name()).isEqualTo("Phân hữu cơ vi sinh (phiên bản tên mới)");
		assertThat(updated.priceVnd()).isEqualTo(199_000L);
		assertThat(updated.stockQuantity()).isZero();
		assertThat(updated.fieldsLocked()).isTrue();

		transactionTemplate.executeWithoutResult(status -> {
			BonsaiOrder reloadedOrder = orderManagement.get(savedOrder.getId()).orElseThrow();
			assertThat(reloadedOrder.getItemSnapshots()).hasSize(1);
			OrderItemSnapshot snapshot = reloadedOrder.getItemSnapshots().getFirst();
			assertThat(snapshot.getProductName()).isEqualTo("Phân hữu cơ vi sinh Nhật Bản");
			assertThat(snapshot.getUnitPriceAtSale()).isEqualTo(120_000L);
			assertThat(snapshot.getQuantity()).isEqualTo(5);
			assertThat(snapshot.getLineTotal()).isEqualTo(600_000L);
		});
	}

	@Test
	@WithMockUser(roles = { "MANAGER", "STAFF" })
	void managerPlusStaffCanCreateAndUpdateProduct() {
		String code = uniqueCode("BT");
		ProductDetailView created = productService.createProduct(durableRequest(code, ProductCategory.PRUNING_TOOL));
		assertThat(created.productCode()).isEqualTo(code);
		assertThat(created.expiryDate()).isNull();

		ProductUpdateRequest update = transactionTemplate.execute(
				status -> ProductUpdateRequest.fromEntity(catalog.findById(created.id()).orElseThrow()));
		update.setName("Kéo tỉa bonsai thép Nhật Bản");
		ProductDetailView updated = productService.updateProduct(created.id(), update);
		assertThat(updated.name()).isEqualTo("Kéo tỉa bonsai thép Nhật Bản");
	}

	@Test
	@WithMockUser(roles = "STAFF")
	void pureStaffCannotCreateOrUpdateProducts() {
		String code = uniqueCode("STF");
		ProductCreateRequest request = durableRequest(code, ProductCategory.WATERING_CAN);

		assertThatThrownBy(() -> productService.createProduct(request))
				.isInstanceOf(AccessDeniedException.class);
		assertThat(catalog.existsByProductCode(code)).isFalse();

		BonsaiProduct existing = transactionTemplate.execute(status -> {
			BonsaiProduct p = catalog.save(new BonsaiProduct(
					code,
					"Bình tưới kiểm thử quyền",
					com.oosd.bonsaicare.model.BonsaiCurrencies.vnd(90_000L),
					ProductCategory.WATERING_CAN,
					SaleUnit.PIECE,
					"Cái 1 lít",
					Set.of(PlantType.GENERAL),
					Set.of(CarePurpose.WATERING_MISTING),
					null,
					null));
			return p;
		});

		ProductUpdateRequest update = ProductUpdateRequest.fromEntity(existing);
		update.setName("Sửa trái phép");
		assertThatThrownBy(() -> productService.updateProduct(existing.getId(), update))
				.isInstanceOf(AccessDeniedException.class);
		assertThatThrownBy(() -> productService.isFieldsLocked(existing))
				.isInstanceOf(AccessDeniedException.class);
		assertThat(catalog.findById(existing.getId()).orElseThrow().getName()).isEqualTo("Bình tưới kiểm thử quyền");
	}

	@Test
	@WithMockUser(roles = "CUSTOMER")
	void customerCannotCreateOrUpdateProducts() {
		String code = uniqueCode("CST");
		ProductCreateRequest request = durableRequest(code, ProductCategory.PRUNING_TOOL);

		assertThatThrownBy(() -> productService.createProduct(request))
				.isInstanceOf(AccessDeniedException.class);
		assertThat(catalog.existsByProductCode(code)).isFalse();
	}

	private static String uniqueCode(String prefix) {
		return prefix + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
	}

	private static ProductCreateRequest fertilizerRequest(String code, LocalDate expiryDate) {
		ProductCreateRequest request = new ProductCreateRequest();
		request.setProductCode(code);
		request.setName("Phân hữu cơ vi sinh Nhật Bản");
		request.setPrice(120_000L);
		request.setCategory(ProductCategory.FERTILIZER);
		request.setSaleUnit(SaleUnit.BAG);
		request.setPackagingSpec("Túi 1 kg");
		request.setSuitablePlantTypes(Set.of(PlantType.BONSAI));
		request.setCarePurposes(Set.of(CarePurpose.NUTRITION));
		request.setExpiryDate(expiryDate);
		request.setDescription("Phân bón hữu cơ cho bonsai");
		return request;
	}

	private static ProductCreateRequest durableRequest(String code, ProductCategory category) {
		ProductCreateRequest request = new ProductCreateRequest();
		request.setProductCode(code);
		request.setName("Dụng cụ chăm sóc bonsai");
		request.setPrice(160_000L);
		request.setCategory(category);
		request.setSaleUnit(SaleUnit.PIECE);
		request.setPackagingSpec("Cái 20 cm");
		request.setSuitablePlantTypes(Set.of(PlantType.GENERAL));
		request.setCarePurposes(Set.of(CarePurpose.PRUNING_SHAPING));
		request.setExpiryDate(LocalDate.of(2099, 12, 31));
		return request;
	}

}
