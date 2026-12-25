package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.salespointframework.quantity.Metric;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;

import com.oosd.bonsaicare.dto.CartLineView;
import com.oosd.bonsaicare.dto.CartView;
import com.oosd.bonsaicare.exception.InsufficientStockException;
import com.oosd.bonsaicare.exception.InvalidCartOperationException;
import com.oosd.bonsaicare.exception.InvalidExpiryDateException;
import com.oosd.bonsaicare.exception.InvalidVoucherException;
import com.oosd.bonsaicare.exception.ProductNotFoundException;
import com.oosd.bonsaicare.exception.ProductNotSellableException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.service.payment.PaymentProcessor;
import com.oosd.bonsaicare.service.payment.QrPaymentPreview;
import com.oosd.bonsaicare.service.pricing.AppliedDiscount;
import com.oosd.bonsaicare.service.pricing.PriceBreakdown;
import com.oosd.bonsaicare.service.pricing.PricingContext;
import com.oosd.bonsaicare.service.pricing.PricingPipelineFactory;

@ExtendWith(MockitoExtension.class)
class CartServiceUnitTest {

	private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 26, 10, 0, 0);
	private static final LocalDate TODAY = NOW.toLocalDate();
	private static final String QR_REF = "11111111-2222-3333-4444-555555555555";

	@Mock
	private BonsaiCatalog catalog;

	@Mock
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Mock
	private VoucherService voucherService;

	@Mock
	private PricingPipelineFactory pricingPipelineFactory;

	@Mock
	private PaymentProcessor paymentProcessor;

	@Mock
	private BusinessTime businessTime;

	private CartService cartService;

	@BeforeEach
	void setUp() {
		cartService = new CartService(
				catalog,
				inventory,
				voucherService,
				pricingPipelineFactory,
				paymentProcessor,
				businessTime);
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
				"Sản phẩm kiểm thử");
	}

	private static UniqueInventoryItem stockItem(BonsaiProduct product, int qty) {
		return new UniqueInventoryItem(product, Quantity.of(qty, Metric.UNIT));
	}

	private static Voucher samplePercentVoucher(String code, long minOrder) {
		return new Voucher(
				code,
				"Giảm 10% tối đa 50.000 VND",
				DiscountType.PERCENTAGE,
				10L,
				50_000L,
				minOrder,
				NOW.minusDays(5),
				NOW.plusDays(5),
				true);
	}

	@Test
	void parsePositiveQuantity_acceptsValidIntegers() {
		assertThat(cartService.parsePositiveQuantity("1")).isEqualTo(1);
		assertThat(cartService.parsePositiveQuantity(" 5 ")).isEqualTo(5);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {"   ", "0", "-1", "1.5", "abc"})
	void parsePositiveQuantity_rejectsInvalidValues(String raw) {
		assertThatThrownBy(() -> cartService.parsePositiveQuantity(raw))
				.isInstanceOf(InvalidCartOperationException.class);
	}

	@Test
	void addItem_accumulatesSameProductIntoSingleLineWithoutMutatingInventory() {
		when(businessTime.getTime()).thenReturn(NOW);
		BonsaiProduct product = fertilizer("PB-01", 100_000L, TODAY.plusDays(30));
		when(catalog.findById(product.getId())).thenReturn(Optional.of(product));
		when(inventory.findByProduct(product)).thenReturn(Optional.of(stockItem(product, 5)));

		Cart cart = new Cart();
		cartService.addItem(cart, product.getId(), 1);
		cartService.addItem(cart, product.getId(), 1);

		assertThat(cart.size()).isEqualTo(1);
		assertThat(cart.getQuantity(product.getId()).getAmount().intValueExact()).isEqualTo(2);
		verify(inventory, never()).save(any());
	}

	@Test
	void addItem_rejectsOverStockOutOfStockInvalidQtyInactiveExpiredAndMissingProduct() {
		Cart cart = new Cart();

		assertThatThrownBy(() -> cartService.addItem(cart, ProductIdentifier.of("missing"), 0))
				.isInstanceOf(InvalidCartOperationException.class);
		assertThatThrownBy(() -> cartService.addItem(cart, ProductIdentifier.of("missing"), -2))
				.isInstanceOf(InvalidCartOperationException.class);

		ProductIdentifier missingId = ProductIdentifier.of("missing-id");
		when(catalog.findById(missingId)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> cartService.addItem(cart, missingId, 1))
				.isInstanceOf(ProductNotFoundException.class);

		BonsaiProduct inactive = fertilizer("PB-OFF", 100_000L, TODAY.plusDays(30));
		inactive.discontinue();
		when(catalog.findById(inactive.getId())).thenReturn(Optional.of(inactive));
		assertThatThrownBy(() -> cartService.addItem(cart, inactive.getId(), 1))
				.isInstanceOf(ProductNotSellableException.class);

		when(businessTime.getTime()).thenReturn(NOW);
		BonsaiProduct expired = fertilizer("PB-EXP", 100_000L, TODAY.minusDays(1));
		when(catalog.findById(expired.getId())).thenReturn(Optional.of(expired));
		assertThatThrownBy(() -> cartService.addItem(cart, expired.getId(), 1))
				.isInstanceOf(InvalidExpiryDateException.class);

		BonsaiProduct outOfStock = fertilizer("PB-ZERO", 100_000L, TODAY.plusDays(10));
		when(catalog.findById(outOfStock.getId())).thenReturn(Optional.of(outOfStock));
		when(inventory.findByProduct(outOfStock)).thenReturn(Optional.of(stockItem(outOfStock, 0)));
		assertThatThrownBy(() -> cartService.addItem(cart, outOfStock.getId(), 1))
				.isInstanceOf(InsufficientStockException.class)
				.hasMessageContaining("hết hàng");

		BonsaiProduct limited = fertilizer("PB-LIM", 100_000L, TODAY.plusDays(10));
		when(catalog.findById(limited.getId())).thenReturn(Optional.of(limited));
		when(inventory.findByProduct(limited)).thenReturn(Optional.of(stockItem(limited, 3)));
		cartService.addItem(cart, limited.getId(), 2);
		assertThatThrownBy(() -> cartService.addItem(cart, limited.getId(), 2))
				.isInstanceOf(InsufficientStockException.class)
				.hasMessageContaining("chỉ còn 3");
		assertThat(cart.getQuantity(limited.getId()).getAmount().intValueExact()).isEqualTo(2);
		verify(inventory, never()).save(any());
	}

	@Test
	void updateItemQuantity_updatesInPlaceKeepingIdAndRejectsInvalidOrOverStock() {
		when(businessTime.getTime()).thenReturn(NOW);
		BonsaiProduct product = fertilizer("PB-01", 100_000L, TODAY.plusDays(30));
		when(catalog.findById(product.getId())).thenReturn(Optional.of(product));
		when(inventory.findByProduct(product)).thenReturn(Optional.of(stockItem(product, 5)));

		Cart cart = new Cart();
		cartService.addItem(cart, product.getId(), 1);
		CartItem initialItem = cart.iterator().next();
		String originalItemId = initialItem.getId();

		cartService.updateItemQuantity(cart, originalItemId, 3);
		CartItem updatedItem = cart.getItem(originalItemId).orElseThrow();
		assertThat(updatedItem.getId()).isEqualTo(originalItemId);
		assertThat(updatedItem.getQuantity().getAmount().intValueExact()).isEqualTo(3);
		assertThat(BonsaiCurrencies.toVndLong(updatedItem.getProduct().getPrice())).isEqualTo(100_000L);

		assertThatThrownBy(() -> cartService.updateItemQuantity(cart, originalItemId, 0))
				.isInstanceOf(InvalidCartOperationException.class);
		assertThatThrownBy(() -> cartService.updateItemQuantity(cart, originalItemId, -2))
				.isInstanceOf(InvalidCartOperationException.class);
		assertThat(cart.getQuantity(product.getId()).getAmount().intValueExact()).isEqualTo(3);

		assertThatThrownBy(() -> cartService.updateItemQuantity(cart, originalItemId, 6))
				.isInstanceOf(InsufficientStockException.class);
		assertThat(cart.getQuantity(product.getId()).getAmount().intValueExact()).isEqualTo(3);

		assertThatThrownBy(() -> cartService.updateItemQuantity(cart, "no-such-item", 2))
				.isInstanceOf(InvalidCartOperationException.class);
		verify(inventory, never()).save(any());
	}

	@Test
	void removeItemAndClearCart_autoClearVoucherWhenCartBecomesEmpty() {
		BonsaiProduct p1 = fertilizer("PB-01", 100_000L, TODAY.plusDays(30));
		BonsaiProduct p2 = fertilizer("PB-02", 150_000L, TODAY.plusDays(30));
		Cart cart = new Cart();
		String id1 = cart.addOrUpdateItem(p1, Quantity.of(1, Metric.UNIT)).orElseThrow().getId();
		String id2 = cart.addOrUpdateItem(p2, Quantity.of(1, Metric.UNIT)).orElseThrow().getId();

		String afterFirstRemove = cartService.removeItem(cart, id1, "BONSAI10");
		assertThat(afterFirstRemove).isEqualTo("BONSAI10");

		String afterLastRemove = cartService.removeItem(cart, id2, afterFirstRemove);
		assertThat(afterLastRemove).isNull();
		assertThat(cart.isEmpty()).isTrue();

		cart.addOrUpdateItem(p1, Quantity.of(1, Metric.UNIT));
		assertThat(cartService.clearCart(cart)).isNull();
		assertThat(cart.isEmpty()).isTrue();
	}

	@Test
	void applyVoucher_normalizesCodeRejectsEmptyCartAndBlocksSecondVoucher() {
		Cart cart = new Cart();

		assertThatThrownBy(() -> cartService.applyVoucher(cart, null, "BONSAI10"))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("trống");

		BonsaiProduct p1 = fertilizer("PB-01", 250_000L, TODAY.plusDays(30));
		cart.addOrUpdateItem(p1, Quantity.of(1, Metric.UNIT));

		assertThatThrownBy(() -> cartService.applyVoucher(cart, "BONSAI10", "GIAM30K"))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("tối đa 01 mã voucher");

		when(businessTime.getTime()).thenReturn(NOW);
		when(catalog.findById(p1.getId())).thenReturn(Optional.of(p1));
		Voucher voucher = samplePercentVoucher("BONSAI10", 200_000L);
		when(voucherService.validateAndGet("  bonsai10  ", 250_000L, NOW)).thenReturn(voucher);

		String applied = cartService.applyVoucher(cart, "", "  bonsai10  ");
		assertThat(applied).isEqualTo("BONSAI10");
		verify(voucherService).validateAndGet("  bonsai10  ", 250_000L, NOW);
	}

	@Test
	void buildCartView_emptyCartReturnsEmptyWithoutCallingPricingOrQr() {
		CartView view = cartService.buildCartView(new Cart(), "BONSAI10", null, QR_REF);

		assertThat(view.isEmpty()).isTrue();
		assertThat(view.canCheckout()).isFalse();
		assertThat(view.appliedVoucherCode()).isNull();
		verifyNoInteractions(pricingPipelineFactory, paymentProcessor);
	}

	@Test
	void buildCartView_recalculatesWithCurrentDbPriceCallsDecoratorAndGeneratesSessionQr() {
		when(businessTime.getTime()).thenReturn(NOW);
		BonsaiProduct addedSnapshot = fertilizer("PB-01", 100_000L, TODAY.plusDays(30));
		BonsaiProduct latestInDb = fertilizer("PB-01", 120_000L, TODAY.plusDays(30));

		Cart cart = new Cart();
		cart.addOrUpdateItem(addedSnapshot, Quantity.of(2, Metric.UNIT));

		when(catalog.findById(addedSnapshot.getId())).thenReturn(Optional.of(latestInDb));
		when(inventory.findByProduct(latestInDb)).thenReturn(Optional.of(stockItem(latestInDb, 5)));

		Voucher voucher = samplePercentVoucher("BONSAI10", 200_000L);
		when(voucherService.validateAndGet("BONSAI10", 240_000L, NOW)).thenReturn(voucher);

		PriceBreakdown expectedBreakdown = PriceBreakdown.ofBase(240_000L)
				.withDiscount(new AppliedDiscount(
						AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE, "BONSAI10", "Giảm 10%", 24_000L));
		when(pricingPipelineFactory.buildCalculator(voucher))
				.thenReturn((PricingContext ctx) -> expectedBreakdown);

		QrPaymentPreview qrPreview = new QrPaymentPreview(QR_REF, 216_000L, "BONSAICARE 11111111", NOW.plusMinutes(15));
		when(paymentProcessor.generateQrPreview(eq(BonsaiCurrencies.vnd(216_000L)), eq(QR_REF)))
				.thenReturn(qrPreview);

		CartView view = cartService.buildCartView(cart, "BONSAI10", null, QR_REF);

		assertThat(view.totalItemCount()).isEqualTo(2);
		assertThat(view.priceBreakdown()).isEqualTo(expectedBreakdown);
		assertThat(view.appliedVoucherCode()).isEqualTo("BONSAI10");
		assertThat(view.voucherValid()).isTrue();
		assertThat(view.voucherError()).isNull();
		assertThat(view.qrPreview()).isEqualTo(qrPreview);
		assertThat(view.canCheckout()).isTrue();

		CartLineView line = view.lines().get(0);
		assertThat(line.unitPriceAtAdd()).isEqualTo(100_000L);
		assertThat(line.currentUnitPrice()).isEqualTo(120_000L);
		assertThat(line.lineTotal()).isEqualTo(240_000L);
		assertThat(line.priceChanged()).isTrue();
		verify(inventory, never()).save(any());
	}

	@Test
	void buildCartView_reevaluatesInvalidVoucherAndBlocksCheckout() {
		when(businessTime.getTime()).thenReturn(NOW);
		BonsaiProduct product = fertilizer("PB-01", 100_000L, TODAY.plusDays(30));

		Cart cart = new Cart();
		cart.addOrUpdateItem(product, Quantity.of(1, Metric.UNIT));

		when(catalog.findById(product.getId())).thenReturn(Optional.of(product));
		when(inventory.findByProduct(product)).thenReturn(Optional.of(stockItem(product, 5)));
		when(voucherService.validateAndGet("BONSAI10", 100_000L, NOW))
				.thenThrow(new InvalidVoucherException("Đơn hàng chưa đạt giá trị tối thiểu 200.000 VND."));
		when(pricingPipelineFactory.buildCalculator(null))
				.thenReturn((PricingContext ctx) -> PriceBreakdown.ofBase(ctx.subtotalAmount()));
		when(paymentProcessor.generateQrPreview(eq(BonsaiCurrencies.vnd(100_000L)), eq(QR_REF)))
				.thenReturn(new QrPaymentPreview(QR_REF, 100_000L, "BONSAICARE 11111111", NOW.plusMinutes(15)));

		CartView view = cartService.buildCartView(cart, "BONSAI10", null, QR_REF);

		assertThat(view.appliedVoucherCode()).isEqualTo("BONSAI10");
		assertThat(view.voucherValid()).isFalse();
		assertThat(view.voucherError()).contains("tối thiểu 200.000 VND");
		assertThat(view.canCheckout()).isFalse();
		verify(pricingPipelineFactory).buildCalculator(null);
	}

	@Test
	void buildCartView_blocksCheckoutWhenLineBecomesInactiveOrOverStockInDb() {
		when(businessTime.getTime()).thenReturn(NOW);
		BonsaiProduct added = fertilizer("PB-01", 100_000L, TODAY.plusDays(30));
		BonsaiProduct inactiveNow = fertilizer("PB-01", 100_000L, TODAY.plusDays(30));
		inactiveNow.discontinue();

		Cart cart = new Cart();
		cart.addOrUpdateItem(added, Quantity.of(3, Metric.UNIT));

		when(catalog.findById(added.getId())).thenReturn(Optional.of(inactiveNow));
		when(inventory.findByProduct(inactiveNow)).thenReturn(Optional.of(stockItem(inactiveNow, 1)));
		when(pricingPipelineFactory.buildCalculator(null))
				.thenReturn((PricingContext ctx) -> PriceBreakdown.ofBase(ctx.subtotalAmount()));
		when(paymentProcessor.generateQrPreview(eq(BonsaiCurrencies.vnd(300_000L)), eq(QR_REF)))
				.thenReturn(new QrPaymentPreview(QR_REF, 300_000L, "BONSAICARE 11111111", NOW.plusMinutes(15)));

		CartView view = cartService.buildCartView(cart, null, null, QR_REF);

		assertThat(view.canCheckout()).isFalse();
		assertThat(view.lines().get(0).hasError()).isTrue();
		assertThat(view.lines().get(0).lineError()).contains("ngừng kinh doanh");

		inactiveNow.reactivate(TODAY);
		CartView overStockView = cartService.buildCartView(cart, null, null, QR_REF);
		assertThat(overStockView.canCheckout()).isFalse();
		assertThat(overStockView.lines().get(0).hasStockIssue()).isTrue();
		assertThat(overStockView.lines().get(0).lineError()).contains("chỉ còn 1");
	}

}
