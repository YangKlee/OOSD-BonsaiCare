package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.OrderCompletionFailure;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.quantity.Metric;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccount.UserAccountIdentifier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.dto.CheckoutResult;
import com.oosd.bonsaicare.exception.InsufficientStockException;
import com.oosd.bonsaicare.exception.InvalidCartOperationException;
import com.oosd.bonsaicare.exception.InvalidPaymentException;
import com.oosd.bonsaicare.exception.InvalidVoucherException;
import com.oosd.bonsaicare.exception.PriceChangedException;
import com.oosd.bonsaicare.exception.ProductNotSellableException;
import com.oosd.bonsaicare.exception.ResourceNotFoundException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.service.payment.PaymentExecutionResult;
import com.oosd.bonsaicare.service.payment.PaymentProcessor;
import com.oosd.bonsaicare.service.payment.PaymentRequest;
import com.oosd.bonsaicare.service.pricing.AppliedDiscount;
import com.oosd.bonsaicare.service.pricing.PriceBreakdown;
import com.oosd.bonsaicare.service.pricing.PriceCalculator;
import com.oosd.bonsaicare.service.pricing.PricingPipelineFactory;

/**
 * Kiểm thử đơn vị thuần (JUnit 5 + Mockito {@link InOrder}) cho {@link SalesService#checkout}
 * ({@code TASK-90}, {@code US-12}, {@code D9}, {@code D10}, {@code D12}, {@code D18}, {@code ADR-07}, {@code ADR-08}).
 */
@ExtendWith(MockitoExtension.class)
class SalesServiceCheckoutUnitTest {

	private static final Role ROLE_STAFF = Role.of("STAFF");
	private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 26, 14, 30, 0);
	private static final LocalDate TODAY = NOW.toLocalDate();
	private static final UserAccountIdentifier STAFF_ID = UserAccountIdentifier.of(UUID.randomUUID().toString());
	private static final String VALID_QR_REF = "11111111-2222-3333-4444-555555555555";

	@Mock
	private BonsaiCatalog catalog;

	@Mock
	private InventoryService inventoryService;

	@Mock
	private VoucherService voucherService;

	@Mock
	private PricingPipelineFactory pricingPipelineFactory;

	@Mock
	private PaymentProcessor paymentProcessor;

	@Mock
	private OrderManagement<BonsaiOrder> orderManagement;

	@Mock
	private BusinessTime businessTime;

	private SalesService salesService;

	@BeforeEach
	void setUp() {
		salesService = new SalesService(
				catalog,
				inventoryService,
				voucherService,
				pricingPipelineFactory,
				paymentProcessor,
				orderManagement,
				businessTime);
	}

	private static UserAccount mockStaffUser() {
		UserAccount user = mock(UserAccount.class);
		when(user.hasRole(ROLE_STAFF)).thenReturn(true);
		when(user.getId()).thenReturn(STAFF_ID);
		when(user.getUsername()).thenReturn("staff1");
		return user;
	}

	private static BonsaiProduct fertilizer(String code, long priceVnd, LocalDate expiryDate) {
		return new BonsaiProduct(
				code,
				"Phân bón " + code,
				BonsaiCurrencies.vnd(priceVnd),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 500g",
				Set.of(PlantType.GENERAL),
				Set.of(CarePurpose.NUTRITION),
				expiryDate,
				"Sản phẩm kiểm thử đơn vị");
	}

	private static BonsaiProduct inorganicSoil(String code, long priceVnd) {
		return new BonsaiProduct(
				code,
				"Đất trồng " + code,
				BonsaiCurrencies.vnd(priceVnd),
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.REPOTTING_SOIL),
				null,
				"Giá thể vô cơ không hạn dùng");
	}

	private static UniqueInventoryItem stockItem(BonsaiProduct product, int quantity) {
		return new UniqueInventoryItem(product, Quantity.of(quantity, Metric.UNIT));
	}

	private static PaymentExecutionResult paidCashResult(long cashTendered, long changeAmount) {
		BonsaiPaymentMethod method = new BonsaiPaymentMethod(
				PaymentMethodType.CASH,
				PaymentMethodType.CASH.getDisplayName(),
				"Khách đưa " + cashTendered + " đ | Thối lại " + changeAmount + " đ");
		return PaymentExecutionResult.paid(
				method,
				UUID.randomUUID().toString(),
				"cashReceived=" + cashTendered + "; changeAmount=" + changeAmount,
				cashTendered,
				changeAmount);
	}

	private static BonsaiProduct[] sortByProductIdAscending(BonsaiProduct first, BonsaiProduct second) {
		if (first.getId().toString().compareTo(second.getId().toString()) <= 0) {
			return new BonsaiProduct[]{first, second};
		}
		return new BonsaiProduct[]{second, first};
	}

	private static Cart cartWith(BonsaiProduct product, int qty) {
		Cart cart = new Cart();
		cart.addOrUpdateItem(product, Quantity.of(qty, Metric.UNIT));
		return cart;
	}

	@Test
	void constructor_rejectsNullDependencies() {
		assertThatThrownBy(() -> new SalesService(
				null, inventoryService, voucherService, pricingPipelineFactory,
				paymentProcessor, orderManagement, businessTime))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new SalesService(
				catalog, null, voucherService, pricingPipelineFactory,
				paymentProcessor, orderManagement, businessTime))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new SalesService(
				catalog, inventoryService, null, pricingPipelineFactory,
				paymentProcessor, orderManagement, businessTime))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new SalesService(
				catalog, inventoryService, voucherService, null,
				paymentProcessor, orderManagement, businessTime))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new SalesService(
				catalog, inventoryService, voucherService, pricingPipelineFactory,
				null, orderManagement, businessTime))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new SalesService(
				catalog, inventoryService, voucherService, pricingPipelineFactory,
				paymentProcessor, null, businessTime))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new SalesService(
				catalog, inventoryService, voucherService, pricingPipelineFactory,
				paymentProcessor, orderManagement, null))
				.isInstanceOf(NullPointerException.class);
	}

	@Test
	void checkout_rejectsNullOrNonStaffUserBeforeTouchingDependencies() {
		Cart cart = cartWith(fertilizer("PB-01", 100_000L, TODAY.plusMonths(6)), 1);
		PaymentRequest req = PaymentRequest.cash(null, 100_000L, true);

		assertThatThrownBy(() -> salesService.checkout(cart, null, req, null, null))
				.isInstanceOf(AccessDeniedException.class);

		UserAccount pureManager = mock(UserAccount.class);
		when(pureManager.hasRole(ROLE_STAFF)).thenReturn(false);
		assertThatThrownBy(() -> salesService.checkout(cart, null, req, null, pureManager))
				.isInstanceOf(AccessDeniedException.class);

		UserAccount missingId = mock(UserAccount.class);
		when(missingId.hasRole(ROLE_STAFF)).thenReturn(true);
		when(missingId.getId()).thenReturn(null);
		assertThatThrownBy(() -> salesService.checkout(cart, null, req, null, missingId))
				.isInstanceOf(AccessDeniedException.class);

		UserAccount blankUsername = mock(UserAccount.class);
		when(blankUsername.hasRole(ROLE_STAFF)).thenReturn(true);
		when(blankUsername.getId()).thenReturn(STAFF_ID);
		when(blankUsername.getUsername()).thenReturn("   ");
		assertThatThrownBy(() -> salesService.checkout(cart, null, req, null, blankUsername))
				.isInstanceOf(AccessDeniedException.class);

		verifyNoInteractions(catalog, inventoryService, voucherService, pricingPipelineFactory,
				paymentProcessor, orderManagement, businessTime);
	}

	@Test
	void checkout_rejectsNullOrEmptyCartBeforeLocking() {
		UserAccount staff = mockStaffUser();
		PaymentRequest req = PaymentRequest.cash(null, 100_000L, true);

		assertThatThrownBy(() -> salesService.checkout(null, null, req, null, staff))
				.isInstanceOf(InvalidCartOperationException.class);
		assertThatThrownBy(() -> salesService.checkout(new Cart(), null, req, null, staff))
				.isInstanceOf(InvalidCartOperationException.class);

		verifyNoInteractions(catalog, inventoryService, voucherService, pricingPipelineFactory,
				paymentProcessor, orderManagement, businessTime);
	}

	@Test
	void checkout_rejectsMissingInactiveOrExpiredProductsBeforeLocking() {
		UserAccount staff = mockStaffUser();
		PaymentRequest req = PaymentRequest.cash(null, 100_000L, true);
		when(businessTime.getTime()).thenReturn(NOW);

		// Không tồn tại trong catalog
		BonsaiProduct missing = fertilizer("PB-MISS", 100_000L, TODAY.plusDays(30));
		when(catalog.findById(missing.getId())).thenReturn(Optional.empty());
		assertThatThrownBy(() -> salesService.checkout(cartWith(missing, 1), null, req, null, staff))
				.isInstanceOf(ProductNotSellableException.class);

		// INACTIVE
		BonsaiProduct inactive = fertilizer("PB-INACT", 100_000L, TODAY.plusDays(30));
		inactive.discontinue();
		when(catalog.findById(inactive.getId())).thenReturn(Optional.of(inactive));
		assertThatThrownBy(() -> salesService.checkout(cartWith(inactive, 1), null, req, null, staff))
				.isInstanceOf(ProductNotSellableException.class)
				.hasMessageContaining("ngừng kinh doanh");

		// Quá hạn sử dụng theo UTC+7
		BonsaiProduct expired = fertilizer("PB-EXP", 100_000L, TODAY.minusDays(1));
		when(catalog.findById(expired.getId())).thenReturn(Optional.of(expired));
		assertThatThrownBy(() -> salesService.checkout(cartWith(expired, 1), null, req, null, staff))
				.isInstanceOf(ProductNotSellableException.class)
				.hasMessageContaining("hết hạn sử dụng");

		verifyNoInteractions(voucherService, pricingPipelineFactory, paymentProcessor,
				inventoryService, orderManagement);
	}

	@Test
	void checkout_allowsInorganicSoilWithoutExpiryAndProductExpiringToday() {
		UserAccount staff = mockStaffUser();
		BonsaiProduct soil = inorganicSoil("DT-01", 150_000L);
		BonsaiProduct expiresToday = fertilizer("PB-TODAY", 100_000L, TODAY);
		Cart cart = new Cart();
		cart.addOrUpdateItem(soil, Quantity.of(1, Metric.UNIT));
		cart.addOrUpdateItem(expiresToday, Quantity.of(1, Metric.UNIT));

		when(businessTime.getTime()).thenReturn(NOW);
		when(catalog.findById(soil.getId())).thenReturn(Optional.of(soil));
		when(catalog.findById(expiresToday.getId())).thenReturn(Optional.of(expiresToday));
		PriceCalculator calculator = ctx -> PriceBreakdown.ofBase(ctx.subtotalAmount());
		when(pricingPipelineFactory.buildCalculator(null)).thenReturn(calculator);
		when(inventoryService.acquirePessimisticLock(soil.getId())).thenReturn(stockItem(soil, 5));
		when(inventoryService.acquirePessimisticLock(expiresToday.getId())).thenReturn(stockItem(expiresToday, 5));
		when(paymentProcessor.process(any(PaymentRequest.class))).thenReturn(paidCashResult(250_000L, 0L));
		when(orderManagement.save(any(BonsaiOrder.class))).thenAnswer(inv -> inv.getArgument(0));

		CheckoutResult result = salesService.checkout(
				cart, null, PaymentRequest.cash(null, 250_000L, true), null, staff);

		assertThat(result.completed()).isTrue();
		assertThat(result.paymentFailed()).isFalse();
	}

	@Test
	void checkout_detectsDbPriceChange_updatesCartAndThrows409WithoutLockOrSave() {
		UserAccount staff = mockStaffUser();
		PaymentRequest req = PaymentRequest.cash(null, 300_000L, true);
		when(businessTime.getTime()).thenReturn(NOW);

		// Nhánh A: bản ghi DB tách rời (clone khác tham chiếu cùng ID) có giá mới 130.000 đ
		BonsaiProduct cartProduct = fertilizer("PB-DRIFT", 100_000L, TODAY.plusDays(30));
		BonsaiProduct otherProduct = fertilizer("PB-KEEP", 50_000L, TODAY.plusDays(30));
		BonsaiProduct updatedDbProduct = fertilizer("PB-DRIFT", 130_000L, TODAY.plusDays(30));
		ReflectionTestUtils.setField(updatedDbProduct, "id", cartProduct.getId());

		Cart detachedCart = new Cart();
		detachedCart.addOrUpdateItem(cartProduct, Quantity.of(2, Metric.UNIT));
		detachedCart.addOrUpdateItem(otherProduct, Quantity.of(1, Metric.UNIT));

		when(catalog.findById(cartProduct.getId())).thenReturn(Optional.of(updatedDbProduct));
		when(catalog.findById(otherProduct.getId())).thenReturn(Optional.of(otherProduct));

		assertThatThrownBy(() -> salesService.checkout(detachedCart, "BONSAI10", req, null, staff))
				.isInstanceOf(PriceChangedException.class)
				.hasMessageContaining("100.000 đ → 130.000 đ");

		List<BonsaiProduct> refreshedProducts = detachedCart.stream()
				.map(item -> (BonsaiProduct) item.getProduct())
				.toList();
		assertThat(refreshedProducts)
				.extracting(BonsaiProduct::getProductCode, BonsaiProduct::getPriceVnd)
				.containsExactly(
						org.assertj.core.groups.Tuple.tuple("PB-DRIFT", 130_000L),
						org.assertj.core.groups.Tuple.tuple("PB-KEEP", 50_000L));
		assertThat(detachedCart.getQuantity(cartProduct.getId()).getAmount().intValueExact()).isEqualTo(2);

		// Nhánh B: thực thể Product bị sửa giá tại chỗ trong cùng bộ nhớ
		BonsaiProduct inPlaceProduct = fertilizer("PB-INPLACE", 100_000L, TODAY.plusDays(30));
		Cart inPlaceCart = cartWith(inPlaceProduct, 2);
		inPlaceProduct.setPrice(BonsaiCurrencies.vnd(130_000L));
		when(catalog.findById(inPlaceProduct.getId())).thenReturn(Optional.of(inPlaceProduct));

		assertThatThrownBy(() -> salesService.checkout(inPlaceCart, null, req, null, staff))
				.isInstanceOf(PriceChangedException.class)
				.hasMessageContaining("100.000 đ → 130.000 đ");
		assertThat(BonsaiCurrencies.toVndLong(inPlaceCart.iterator().next().getPrice())).isEqualTo(260_000L);

		verifyNoInteractions(voucherService, pricingPipelineFactory, paymentProcessor,
				inventoryService, orderManagement);
	}

	@Test
	void checkout_rejectsInvalidVoucherBeforePaymentAndLock() {
		UserAccount staff = mockStaffUser();
		BonsaiProduct product = fertilizer("PB-VCH", 150_000L, TODAY.plusDays(30));
		Cart cart = cartWith(product, 1);

		when(businessTime.getTime()).thenReturn(NOW);
		when(catalog.findById(product.getId())).thenReturn(Optional.of(product));
		when(voucherService.validateAndGet("BADCODE", 150_000L, NOW))
				.thenThrow(new InvalidVoucherException("Mã voucher không tồn tại."));

		assertThatThrownBy(() -> salesService.checkout(
				cart, "BADCODE", PaymentRequest.cash(null, 150_000L, true), null, staff))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("không tồn tại");

		verifyNoInteractions(pricingPipelineFactory, paymentProcessor, inventoryService, orderManagement);
	}

	@Test
	void checkout_rejectsInvalidGuestInfoOrPaymentDataBeforeAcquiringLock() {
		UserAccount staff = mockStaffUser();
		BonsaiProduct product = fertilizer("PB-PAY", 200_000L, TODAY.plusDays(30));
		Cart cart = cartWith(product, 1);

		when(businessTime.getTime()).thenReturn(NOW);
		when(catalog.findById(product.getId())).thenReturn(Optional.of(product));
		when(pricingPipelineFactory.buildCalculator(null))
				.thenReturn(ctx -> PriceBreakdown.ofBase(ctx.subtotalAmount()));

		// PaymentRequest null
		assertThatThrownBy(() -> salesService.checkout(cart, null, null, null, staff))
				.isInstanceOf(InvalidPaymentException.class);

		// Tên khách > 100 ký tự
		PaymentRequest longName = PaymentRequest.cash(null, 200_000L, true)
				.withCustomer("A".repeat(101), "0912345678");
		assertThatThrownBy(() -> salesService.checkout(cart, null, longName, null, staff))
				.isInstanceOf(InvalidPaymentException.class)
				.hasMessageContaining("100 ký tự");

		// SĐT khách sai định dạng
		PaymentRequest shortPhone = PaymentRequest.cash(null, 200_000L, true)
				.withCustomer("Khách A", "12345");
		PaymentRequest nonZeroPhone = PaymentRequest.cash(null, 200_000L, true)
				.withCustomer("Khách A", "1912345678");
		assertThatThrownBy(() -> salesService.checkout(cart, null, shortPhone, null, staff))
				.isInstanceOf(InvalidPaymentException.class);
		assertThatThrownBy(() -> salesService.checkout(cart, null, nonZeroPhone, null, staff))
				.isInstanceOf(InvalidPaymentException.class);

		// QR thiếu mã phiên do máy chủ giữ
		PaymentRequest qrReq = PaymentRequest.bankTransferQr(null, "client-qr", VALID_QR_REF, true, true);
		assertThatThrownBy(() -> salesService.checkout(cart, null, qrReq, "   ", staff))
				.isInstanceOf(InvalidPaymentException.class)
				.hasMessageContaining("Phiên thanh toán chuyển khoản QR");

		// PaymentProcessor.validate từ chối dữ liệu thanh toán
		PaymentRequest shortCash = PaymentRequest.cash(null, 50_000L, true);
		doThrow(new InvalidPaymentException("cashTendered", "Số tiền khách đưa chưa đủ."))
				.when(paymentProcessor).validate(any(PaymentRequest.class));
		assertThatThrownBy(() -> salesService.checkout(cart, null, shortCash, null, staff))
				.isInstanceOf(InvalidPaymentException.class)
				.hasMessageContaining("chưa đủ");

		verify(paymentProcessor, never()).process(any());
		verifyNoInteractions(inventoryService, orderManagement);
	}

	@Test
	void checkout_verifiesStrictInOrder_validateBeforeAscendingProductIdLocksAndCompletedOrder() {
		UserAccount staff = mockStaffUser();
		BonsaiProduct[] ordered = sortByProductIdAscending(
				fertilizer("PB-A", 200_000L, TODAY.plusMonths(6)),
				fertilizer("PB-B", 200_000L, TODAY.plusMonths(6)));
		BonsaiProduct lowerIdProduct = ordered[0];
		BonsaiProduct higherIdProduct = ordered[1];

		// Cố ý thêm higherId trước, lowerId sau để kiểm chứng sắp xếp khóa tăng dần chống deadlock
		Cart cart = new Cart();
		cart.addOrUpdateItem(higherIdProduct, Quantity.of(2, Metric.UNIT));
		cart.addOrUpdateItem(lowerIdProduct, Quantity.of(1, Metric.UNIT));

		Voucher voucher = new Voucher(
				"BONSAI10",
				"Giảm 10% tối đa 50.000 VND",
				DiscountType.PERCENTAGE,
				10L,
				50_000L,
				200_000L,
				NOW.minusDays(1),
				NOW.plusDays(7),
				true);
		PriceBreakdown breakdown = new PriceBreakdown(
				600_000L,
				70_000L,
				530_000L,
				List.of(
						new AppliedDiscount(AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE, "BONSAI10", "Voucher BONSAI10", 50_000L),
						new AppliedDiscount(AppliedDiscount.SOURCE_ORDER_THRESHOLD, null, "Ưu đãi đơn từ 500.000 VND", 20_000L)));

		when(businessTime.getTime()).thenReturn(NOW);
		when(catalog.findById(higherIdProduct.getId())).thenReturn(Optional.of(higherIdProduct));
		when(catalog.findById(lowerIdProduct.getId())).thenReturn(Optional.of(lowerIdProduct));
		when(voucherService.validateAndGet("BONSAI10", 600_000L, NOW)).thenReturn(voucher);
		when(pricingPipelineFactory.buildCalculator(voucher)).thenReturn(ctx -> breakdown);
		when(inventoryService.acquirePessimisticLock(lowerIdProduct.getId())).thenReturn(stockItem(lowerIdProduct, 5));
		when(inventoryService.acquirePessimisticLock(higherIdProduct.getId())).thenReturn(stockItem(higherIdProduct, 5));
		when(paymentProcessor.process(any(PaymentRequest.class))).thenReturn(paidCashResult(600_000L, 70_000L));
		when(orderManagement.save(any(BonsaiOrder.class))).thenAnswer(inv -> inv.getArgument(0));

		PaymentRequest tamperedInput = PaymentRequest.cash(BonsaiCurrencies.vnd(1L), 600_000L, true)
				.withCustomer("  Nguyễn Văn A  ", "  0912345678  ");

		CheckoutResult result = salesService.checkout(cart, "  BONSAI10  ", tamperedInput, null, staff);

		// Xác minh thứ tự gọi nghiêm ngặt: validate -> lock(lower) -> lock(higher) -> process -> save -> pay -> complete
		InOrder order = inOrder(paymentProcessor, inventoryService, orderManagement);
		ArgumentCaptor<PaymentRequest> validateCaptor = ArgumentCaptor.forClass(PaymentRequest.class);
		ArgumentCaptor<PaymentRequest> processCaptor = ArgumentCaptor.forClass(PaymentRequest.class);
		ArgumentCaptor<BonsaiOrder> savedOrderCaptor = ArgumentCaptor.forClass(BonsaiOrder.class);

		order.verify(paymentProcessor).validate(validateCaptor.capture());
		order.verify(inventoryService).acquirePessimisticLock(lowerIdProduct.getId());
		order.verify(inventoryService).acquirePessimisticLock(higherIdProduct.getId());
		order.verify(paymentProcessor).process(processCaptor.capture());
		order.verify(orderManagement).save(savedOrderCaptor.capture());
		order.verify(orderManagement).payOrder(any(BonsaiOrder.class));
		order.verify(orderManagement).completeOrder(any(BonsaiOrder.class));
		verify(orderManagement, never()).cancelOrder(any(), any());

		// Máy chủ ghi đè tổng tiền giả mạo 1 VND bằng payableTotal = 530.000 VND và chuẩn hóa thông tin khách
		assertThat(validateCaptor.getValue().totalAmountVnd()).isEqualTo(530_000L);
		assertThat(processCaptor.getValue().totalAmountVnd()).isEqualTo(530_000L);
		assertThat(validateCaptor.getValue().customerName()).isEqualTo("Nguyễn Văn A");
		assertThat(validateCaptor.getValue().customerPhone()).isEqualTo("0912345678");

		BonsaiOrder savedOrder = savedOrderCaptor.getValue();
		assertThat(UUID.fromString(savedOrder.getOrderCode())).isNotNull();
		assertThat(savedOrder.getCreatorUsernameSnapshot()).isEqualTo("staff1");
		assertThat(savedOrder.getCustomerName()).isEqualTo("Nguyễn Văn A");
		assertThat(savedOrder.getCustomerPhone()).isEqualTo("0912345678");
		assertThat(savedOrder.getSubtotalAmount()).isEqualTo(600_000L);
		assertThat(savedOrder.getTotalDiscountAmount()).isEqualTo(70_000L);
		assertThat(savedOrder.getPayableTotal()).isEqualTo(530_000L);
		assertThat(savedOrder.getAppliedVoucherCode()).isEqualTo("BONSAI10");
		assertThat(savedOrder.getAppliedVoucherSnapshot()).isEqualTo("BONSAI10|PERCENTAGE|10|50000|200000");
		assertThat(savedOrder.getAppliedDiscountsSummary()).contains("Voucher BONSAI10", "50.000 đ", "20.000 đ");
		assertThat(savedOrder.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
		assertThat(savedOrder.getPaymentDetailsSnapshot()).contains("cashReceived=600000", "changeAmount=70000");
		assertThat(savedOrder.getCompletedAt()).isEqualTo(NOW);
		assertThat(savedOrder.getCancelReason()).isNull();

		// Dòng hàng giữ nguyên thứ tự hiển thị ban đầu trong giỏ
		assertThat(savedOrder.getItemSnapshots())
				.extracting(OrderItemSnapshot::getProductCode, OrderItemSnapshot::getQuantity)
				.containsExactly(
						org.assertj.core.groups.Tuple.tuple(higherIdProduct.getProductCode(), 2),
						org.assertj.core.groups.Tuple.tuple(lowerIdProduct.getProductCode(), 1));
		assertThat(savedOrder.getChargeLines().stream()
				.map(line -> BonsaiCurrencies.toVndLong(line.getPrice()))
				.toList())
				.containsExactly(-50_000L, -20_000L);

		assertThat(result.completed()).isTrue();
		assertThat(result.orderId()).isEqualTo(savedOrder.getId());
		assertThat(result.orderCode()).isEqualTo(savedOrder.getOrderCode());
		assertThat(result.failureReason()).isNull();
		// SalesService không tự xóa cart để tầng controller chỉ dọn phiên sau khi commit
		assertThat(cart.isEmpty()).isFalse();
	}

	@Test
	void checkout_blankGuestFieldsNormalizeToNull_creditCardSnapshotRedactedAndZeroVndClamped() {
		UserAccount staff = mockStaffUser();
		BonsaiProduct product = fertilizer("PB-CLAMP", 60_000L, TODAY.plusDays(30));
		Cart cart = cartWith(product, 1);

		Voucher voucher = new Voucher(
				"TANG100K",
				"Tặng 100.000 VND",
				DiscountType.FIXED_AMOUNT,
				100_000L,
				null,
				0L,
				NOW.minusDays(1),
				NOW.plusDays(7),
				true);
		PriceBreakdown clampedBreakdown = new PriceBreakdown(
				60_000L,
				60_000L,
				0L,
				List.of(new AppliedDiscount(AppliedDiscount.SOURCE_VOUCHER_FIXED, "TANG100K", "Voucher TANG100K", 60_000L)));
		BonsaiPaymentMethod cardMethod = new BonsaiPaymentMethod(
				PaymentMethodType.CREDIT_CARD,
				PaymentMethodType.CREDIT_CARD.getDisplayName(),
				"XXXX-XXXX-XXXX-1111 | NGUYEN VAN A | 12/28");
		PaymentExecutionResult maskedCardResult = PaymentExecutionResult.paid(
				cardMethod,
				UUID.randomUUID().toString(),
				"maskedCard=XXXX-XXXX-XXXX-1111; cardHolder=NGUYEN VAN A; expiry=12/28",
				null,
				null);

		when(businessTime.getTime()).thenReturn(NOW);
		when(catalog.findById(product.getId())).thenReturn(Optional.of(product));
		when(voucherService.validateAndGet("TANG100K", 60_000L, NOW)).thenReturn(voucher);
		when(pricingPipelineFactory.buildCalculator(voucher)).thenReturn(ctx -> clampedBreakdown);
		when(inventoryService.acquirePessimisticLock(product.getId())).thenReturn(stockItem(product, 5));
		when(paymentProcessor.process(any(PaymentRequest.class))).thenReturn(maskedCardResult);
		when(orderManagement.save(any(BonsaiOrder.class))).thenAnswer(inv -> inv.getArgument(0));

		PaymentRequest cardRequest = PaymentRequest.creditCard(
				null, "4111111111111111", "NGUYEN VAN A", "12/28", "789", true)
				.withCustomer("   ", "");

		salesService.checkout(cart, "TANG100K", cardRequest, null, staff);

		ArgumentCaptor<BonsaiOrder> savedOrderCaptor = ArgumentCaptor.forClass(BonsaiOrder.class);
		verify(orderManagement).save(savedOrderCaptor.capture());
		BonsaiOrder saved = savedOrderCaptor.getValue();

		assertThat(saved.getCustomerName()).isNull();
		assertThat(saved.getCustomerPhone()).isNull();
		assertThat(saved.getPayableTotal()).isZero();
		assertThat(saved.getPaymentDetailsSnapshot())
				.contains("XXXX-XXXX-XXXX-1111")
				.doesNotContain("4111111111111111", "789");
		assertThat(saved.getChargeLines().stream()
				.map(line -> BonsaiCurrencies.toVndLong(line.getPrice()))
				.toList())
				.containsExactly(-60_000L);
	}

	@Test
	void checkout_insufficientStockOrMissingInventoryRecord_throws409WithoutSavingOrCompleting() {
		UserAccount staff = mockStaffUser();
		BonsaiProduct p1 = fertilizer("PB-S1", 100_000L, TODAY.plusDays(30));
		BonsaiProduct p2 = fertilizer("PB-S2", 100_000L, TODAY.plusDays(30));
		Cart cart = new Cart();
		cart.addOrUpdateItem(p1, Quantity.of(2, Metric.UNIT));
		cart.addOrUpdateItem(p2, Quantity.of(3, Metric.UNIT));

		when(businessTime.getTime()).thenReturn(NOW);
		when(catalog.findById(p1.getId())).thenReturn(Optional.of(p1));
		when(catalog.findById(p2.getId())).thenReturn(Optional.of(p2));
		when(pricingPipelineFactory.buildCalculator(null))
				.thenReturn(ctx -> PriceBreakdown.ofBase(ctx.subtotalAmount()));
		when(inventoryService.acquirePessimisticLock(p1.getId())).thenReturn(stockItem(p1, 5));
		when(inventoryService.acquirePessimisticLock(p2.getId())).thenReturn(stockItem(p2, 1));

		assertThatThrownBy(() -> salesService.checkout(
				cart, null, PaymentRequest.cash(null, 500_000L, true), null, staff))
				.isInstanceOf(InsufficientStockException.class)
				.hasMessageContaining("hiện còn 1 / đặt 3");

		// Thiếu bản ghi tồn kho -> quy đổi còn 0 / đặt 3
		when(inventoryService.acquirePessimisticLock(p2.getId()))
				.thenThrow(new ResourceNotFoundException("Không tìm thấy bản ghi tồn kho."));
		assertThatThrownBy(() -> salesService.checkout(
				cart, null, PaymentRequest.cash(null, 500_000L, true), null, staff))
				.isInstanceOf(InsufficientStockException.class)
				.hasMessageContaining("hiện còn 0 / đặt 3");

		verify(paymentProcessor, never()).process(any());
		verifyNoInteractions(orderManagement);
	}

	@Test
	void checkout_orderCompletionFailureDuringCompleteOrder_translatesToInsufficientStockException() {
		UserAccount staff = mockStaffUser();
		BonsaiProduct product = fertilizer("PB-RACE", 100_000L, TODAY.plusDays(30));
		Cart cart = cartWith(product, 1);

		when(businessTime.getTime()).thenReturn(NOW);
		when(catalog.findById(product.getId())).thenReturn(Optional.of(product));
		when(pricingPipelineFactory.buildCalculator(null))
				.thenReturn(ctx -> PriceBreakdown.ofBase(ctx.subtotalAmount()));
		when(inventoryService.acquirePessimisticLock(product.getId())).thenReturn(stockItem(product, 1));
		when(paymentProcessor.process(any(PaymentRequest.class))).thenReturn(paidCashResult(100_000L, 0L));
		when(orderManagement.save(any(BonsaiOrder.class))).thenAnswer(inv -> inv.getArgument(0));
		doThrow(new OrderCompletionFailure(mock(BonsaiOrder.class), "Insufficient stock"))
				.when(orderManagement).completeOrder(any(BonsaiOrder.class));

		assertThatThrownBy(() -> salesService.checkout(
				cart, null, PaymentRequest.cash(null, 100_000L, true), null, staff))
				.isInstanceOf(InsufficientStockException.class)
				.hasCauseInstanceOf(OrderCompletionFailure.class);
	}

	@Test
	void checkout_simulatedPaymentFailure_cancelsOrderInSameTransactionAndReturnsPaymentFailed() {
		UserAccount staff = mockStaffUser();
		BonsaiProduct product = fertilizer("PB-FAIL", 250_000L, TODAY.plusDays(30));
		Cart cart = cartWith(product, 1);
		Voucher voucher = new Voucher(
				"FAIL10",
				"Giảm 10%",
				DiscountType.PERCENTAGE,
				10L,
				50_000L,
				200_000L,
				NOW.minusDays(1),
				NOW.plusDays(7),
				true);
		PriceBreakdown breakdown = new PriceBreakdown(
				250_000L,
				25_000L,
				225_000L,
				List.of(new AppliedDiscount(AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE, "FAIL10", "Voucher FAIL10", 25_000L)));
		String failureReason = "Chưa xác nhận được giao dịch chuyển khoản QR mô phỏng.";
		BonsaiPaymentMethod qrMethod = new BonsaiPaymentMethod(
				PaymentMethodType.BANK_TRANSFER_QR,
				PaymentMethodType.BANK_TRANSFER_QR.getDisplayName(),
				"Mã GD: " + VALID_QR_REF);
		PaymentExecutionResult failedResult = PaymentExecutionResult.failed(
				qrMethod,
				UUID.randomUUID().toString(),
				"txCode=" + VALID_QR_REF + "; transferContent=BONSAICARE 11111111",
				null,
				null,
				failureReason);

		when(businessTime.getTime()).thenReturn(NOW);
		when(catalog.findById(product.getId())).thenReturn(Optional.of(product));
		when(voucherService.validateAndGet("FAIL10", 250_000L, NOW)).thenReturn(voucher);
		when(pricingPipelineFactory.buildCalculator(voucher)).thenReturn(ctx -> breakdown);
		when(inventoryService.acquirePessimisticLock(product.getId())).thenReturn(stockItem(product, 5));
		when(paymentProcessor.process(any(PaymentRequest.class))).thenReturn(failedResult);
		when(orderManagement.save(any(BonsaiOrder.class))).thenAnswer(inv -> inv.getArgument(0));

		PaymentRequest qrRequest = PaymentRequest.bankTransferQr(null, VALID_QR_REF, VALID_QR_REF, true, false);
		CheckoutResult result = salesService.checkout(cart, "FAIL10", qrRequest, VALID_QR_REF, staff);

		InOrder order = inOrder(paymentProcessor, inventoryService, orderManagement);
		ArgumentCaptor<BonsaiOrder> savedOrderCaptor = ArgumentCaptor.forClass(BonsaiOrder.class);
		order.verify(paymentProcessor).validate(any(PaymentRequest.class));
		order.verify(inventoryService).acquirePessimisticLock(product.getId());
		order.verify(paymentProcessor).process(any(PaymentRequest.class));
		order.verify(orderManagement).save(savedOrderCaptor.capture());
		order.verify(orderManagement).cancelOrder(any(BonsaiOrder.class), eq(failureReason));

		verify(orderManagement, never()).payOrder(any());
		verify(orderManagement, never()).completeOrder(any());

		BonsaiOrder saved = savedOrderCaptor.getValue();
		assertThat(saved.getPaymentStatus()).isEqualTo(PaymentStatus.FAILED);
		assertThat(saved.getCancelReason()).isEqualTo(failureReason);
		assertThat(saved.getCompletedAt()).isNull();
		assertThat(saved.getAppliedVoucherCode()).isEqualTo("FAIL10");
		assertThat(saved.getAppliedVoucherSnapshot()).isEqualTo("FAIL10|PERCENTAGE|10|50000|200000");

		assertThat(result.completed()).isFalse();
		assertThat(result.paymentFailed()).isTrue();
		assertThat(result.orderId()).isEqualTo(saved.getId());
		assertThat(result.orderCode()).isEqualTo(saved.getOrderCode());
		assertThat(result.failureReason()).isEqualTo(failureReason);
	}

	@Test
	void checkout_declaresSingleTransactionWithoutRequiresNewAndStaffPreAuthorize() throws NoSuchMethodException {
		Method method = SalesService.class.getMethod(
				"checkout",
				Cart.class,
				String.class,
				PaymentRequest.class,
				String.class,
				UserAccount.class);

		Transactional transactional = method.getAnnotation(Transactional.class);
		assertThat(transactional).isNotNull();
		assertThat(transactional.propagation())
				.isEqualTo(Propagation.REQUIRED)
				.isNotEqualTo(Propagation.REQUIRES_NEW);
		assertThat(transactional.rollbackFor()).contains(OrderCompletionFailure.class);

		PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);
		assertThat(preAuthorize).isNotNull();
		assertThat(preAuthorize.value()).isEqualTo("hasRole('STAFF')");
	}

}
