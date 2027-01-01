package com.oosd.bonsaicare.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.oosd.bonsaicare.exception.InvalidCartOperationException;
import com.oosd.bonsaicare.model.ExpiryStatus;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.service.payment.QrPaymentPreview;
import com.oosd.bonsaicare.service.pricing.AppliedDiscount;
import com.oosd.bonsaicare.service.pricing.PriceBreakdown;

class CartDtoUnitTest {

	private static final ProductIdentifier PRODUCT_ID = ProductIdentifier.of("prod-1");
	private static final String QR_REF = "11111111-2222-3333-4444-555555555555";

	private static CartLineView sampleLine(
			int quantity,
			long unitPriceAtAdd,
			long currentUnitPrice,
			int currentStock,
			boolean sellable,
			String lineError) {
		return new CartLineView(
				"item-1",
				PRODUCT_ID,
				"PB-01",
				"Phân bón NPK",
				"Túi 500g",
				SaleUnit.BAG,
				quantity,
				unitPriceAtAdd,
				currentUnitPrice,
				currentUnitPrice * quantity,
				currentStock,
				ProductStatus.ACTIVE,
				ExpiryStatus.VALID,
				sellable,
				unitPriceAtAdd != currentUnitPrice,
				lineError);
	}

	private static QrPaymentPreview sampleQrPreview(long amountVnd) {
		return new QrPaymentPreview(
				QR_REF,
				amountVnd,
				"BONSAICARE 11111111",
				LocalDateTime.of(2026, 12, 26, 10, 15));
	}

	@Test
	void cartLineView_validAndHelperMethodsWorkAsExpected() {
		CartLineView readyLine = sampleLine(2, 100_000L, 100_000L, 5, true, null);
		assertThat(readyLine.hasStockIssue()).isFalse();
		assertThat(readyLine.hasError()).isFalse();
		assertThat(readyLine.isCheckoutReady()).isTrue();

		CartLineView stockIssueLine = sampleLine(4, 100_000L, 120_000L, 3, true, "Không đủ tồn kho");
		assertThat(stockIssueLine.priceChanged()).isTrue();
		assertThat(stockIssueLine.hasStockIssue()).isTrue();
		assertThat(stockIssueLine.hasError()).isTrue();
		assertThat(stockIssueLine.isCheckoutReady()).isFalse();

		CartLineView blankErrorLine = sampleLine(1, 100_000L, 100_000L, 2, true, "   ");
		assertThat(blankErrorLine.lineError()).isNull();
		assertThat(blankErrorLine.hasError()).isFalse();
		assertThat(blankErrorLine.isCheckoutReady()).isTrue();
	}

	@Test
	void cartLineView_rejectsInvalidQuantitiesPricesAndInconsistentDerivedFields() {
		assertThatThrownBy(() -> sampleLine(0, 100_000L, 100_000L, 5, true, null))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> sampleLine(-1, 100_000L, 100_000L, 5, true, null))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> sampleLine(1, 100_000L, 100_000L, -1, true, null))
				.isInstanceOf(IllegalArgumentException.class);

		assertThatThrownBy(() -> new CartLineView(
				"item-1", PRODUCT_ID, "PB-01", "Phân bón", "Túi 500g", SaleUnit.BAG,
				2, 100_000L, 100_000L, 150_000L, 5,
				ProductStatus.ACTIVE, ExpiryStatus.VALID, true, false, null))
				.isInstanceOf(IllegalArgumentException.class);

		assertThatThrownBy(() -> new CartLineView(
				"item-1", PRODUCT_ID, "PB-01", "Phân bón", "Túi 500g", SaleUnit.BAG,
				1, 100_000L, 120_000L, 120_000L, 5,
				ProductStatus.ACTIVE, ExpiryStatus.VALID, true, false, null))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void cartView_emptyAndValidCheckoutReadyViewsExposeImmutableCollections() {
		CartView empty = CartView.empty();
		assertThat(empty.isEmpty()).isTrue();
		assertThat(empty.totalItemCount()).isZero();
		assertThat(empty.priceBreakdown().subtotalAmount()).isZero();
		assertThat(empty.canCheckout()).isFalse();
		assertThat(empty.hasAppliedVoucher()).isFalse();
		assertThat(empty.hasVoucherError()).isFalse();
		assertThat(empty.hasDiscounts()).isFalse();
		assertThat(empty.hasPriceChanges()).isFalse();

		CartLineView line = sampleLine(2, 100_000L, 120_000L, 5, true, null);
		List<CartLineView> mutableLines = new ArrayList<>(List.of(line));
		PriceBreakdown breakdown = PriceBreakdown.ofBase(240_000L)
				.withDiscount(new AppliedDiscount(AppliedDiscount.SOURCE_VOUCHER_FIXED, "GIAM30K", "Giảm 30k", 30_000L));

		CartView view = new CartView(
				mutableLines,
				2,
				breakdown,
				"GIAM30K",
				true,
				null,
				sampleQrPreview(210_000L),
				List.of(),
				true);

		mutableLines.clear();
		assertThat(view.lines()).hasSize(1);
		assertThat(view.canCheckout()).isTrue();
		assertThat(view.hasAppliedVoucher()).isTrue();
		assertThat(view.hasDiscounts()).isTrue();
		assertThat(view.hasPriceChanges()).isTrue();
		assertThatThrownBy(() -> view.lines().add(line))
				.isInstanceOf(UnsupportedOperationException.class);
		assertThatThrownBy(() -> view.blockingErrors().add("Lỗi"))
				.isInstanceOf(UnsupportedOperationException.class);
	}

	@Test
	void cartView_rejectsContradictoryStateAndBlocksCheckoutOnErrors() {
		CartLineView line = sampleLine(2, 100_000L, 100_000L, 5, true, null);
		PriceBreakdown breakdown = PriceBreakdown.ofBase(200_000L);

		CartView voucherErrorView = new CartView(
				List.of(line), 2, breakdown, "BONSAI10", false, "Chưa đạt tối thiểu", null, List.of(), false);
		assertThat(voucherErrorView.canCheckout()).isFalse();
		assertThat(voucherErrorView.hasVoucherError()).isTrue();

		CartView blockingView = new CartView(
				List.of(line), 2, breakdown, null, false, null, null, List.of("Cần kiểm tra lại giỏ hàng"), false);
		assertThat(blockingView.canCheckout()).isFalse();

		CartLineView overStock = sampleLine(4, 100_000L, 100_000L, 2, true, null);
		CartView overStockView = new CartView(
				List.of(overStock), 4, PriceBreakdown.ofBase(400_000L), null, false, null, null, List.of(), false);
		assertThat(overStockView.canCheckout()).isFalse();

		assertThatThrownBy(() -> new CartView(
				List.of(), 0, PriceBreakdown.ofBase(0L), null, false, null, null, List.of(), true))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new CartView(
				List.of(line), 2, breakdown, "BONSAI10", false, "Hết hạn", null, List.of(), true))
				.isInstanceOf(IllegalArgumentException.class);

		assertThatThrownBy(() -> new CartView(
				List.of(line), 3, breakdown, null, false, null, null, List.of(), true))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new CartView(
				List.of(line), 2, PriceBreakdown.ofBase(199_000L), null, false, null, null, List.of(), true))
				.isInstanceOf(IllegalArgumentException.class);

		assertThatThrownBy(() -> new CartView(
				List.of(line), 2, breakdown, null, true, null, null, List.of(), true))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new CartView(
				List.of(line), 2, breakdown, "BONSAI10", true, "Lỗi", null, List.of(), false))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void cartCheckoutForm_normalizesOptionalGuestFieldsClearsCardsAndRedactsToString() {
		CartCheckoutForm form = CartCheckoutForm.defaultForm("  " + QR_REF + "  ");
		assertThat(form.getMethodType()).isEqualTo(PaymentMethodType.CASH);
		assertThat(form.isSimulateSuccess()).isTrue();
		assertThat(form.getQrTransferReference()).isEqualTo(QR_REF);

		form.setMethodType(null);
		assertThat(form.getMethodType()).isEqualTo(PaymentMethodType.CASH);

		form.setCustomerName("   ");
		form.setCustomerPhone("   ");
		assertThat(form.getCustomerName()).isNull();
		assertThat(form.getCustomerPhone()).isNull();

		form.setCustomerName("  Nguyen Van Khach  ");
		form.setCustomerPhone("  0912345678  ");
		form.setCardNumber("4111111111111111");
		form.setCardCvv("789");
		form.setCardHolderName("  NGUYEN VAN A  ");
		form.setCardExpiry("  12/28  ");

		assertThat(form.getCustomerName()).isEqualTo("Nguyen Van Khach");
		assertThat(form.getCustomerPhone()).isEqualTo("0912345678");
		assertThat(form.getCardHolderName()).isEqualTo("NGUYEN VAN A");
		assertThat(form.getCardExpiry()).isEqualTo("12/28");

		String logged = form.toString();
		assertThat(logged)
				.doesNotContain("4111111111111111", "789", "Nguyen Van Khach", "0912345678")
				.contains("methodType=CASH", "simulateSuccess=true");

		form.clearSensitiveCardFields();
		assertThat(form.getCardNumber()).isNull();
		assertThat(form.getCardCvv()).isNull();
	}

	@Test
	void invalidCartOperationException_usesStandardErrorCodeAndBadRequestStatus() {
		InvalidCartOperationException ex = new InvalidCartOperationException("Số lượng phải lớn hơn 0.");
		assertThat(ex.getErrorCode()).isEqualTo("INVALID_CART_OPERATION");
		assertThat(ex.getMessage()).isEqualTo("Số lượng phải lớn hơn 0.");

		ResponseStatus annotation = InvalidCartOperationException.class.getAnnotation(ResponseStatus.class);
		assertThat(annotation).isNotNull();
		assertThat(annotation.value()).isEqualTo(HttpStatus.BAD_REQUEST);
	}

	@Test
	void toPaymentRequest_mapsAllFieldsLeavesTotalNullSetsServerQrSessionAndRedactsSensitiveData() {
		String expectedSessionQr = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";
		CartCheckoutForm form = CartCheckoutForm.defaultForm("  client-qr-ref  ");
		form.setMethodType(PaymentMethodType.CREDIT_CARD);
		form.setSimulateSuccess(false);
		form.setCustomerName("  Nguyễn Văn Khách  ");
		form.setCustomerPhone("  0912345678  ");
		form.setCashReceived(300_000L);
		form.setCardNumber("4111111111111111");
		form.setCardHolderName("  NGUYEN VAN A  ");
		form.setCardExpiry("  12/28  ");
		form.setCardCvv("789");
		form.setQrTransferConfirmed(true);

		var request = form.toPaymentRequest(expectedSessionQr);

		assertThat(request.methodType()).isEqualTo(PaymentMethodType.CREDIT_CARD);
		assertThat(request.totalAmount()).isNull();
		assertThat(request.cashTendered()).isEqualTo(300_000L);
		assertThat(request.cardNumber()).isEqualTo("4111111111111111");
		assertThat(request.cardHolder()).isEqualTo("NGUYEN VAN A");
		assertThat(request.expiry()).isEqualTo("12/28");
		assertThat(request.cvv()).isEqualTo("789");
		assertThat(request.transferReference()).isEqualTo("client-qr-ref");
		assertThat(request.qrSessionId()).isEqualTo(expectedSessionQr);
		assertThat(request.qrConfirmed()).isTrue();
		assertThat(request.simulateSuccess()).isFalse();
		assertThat(request.customerName()).isEqualTo("Nguyễn Văn Khách");
		assertThat(request.customerPhone()).isEqualTo("0912345678");

		assertThat(request.toString())
				.contains("cardNumber=***REDACTED***", "cvv=***REDACTED***",
						"hasCustomerName=true", "hasCustomerPhone=true")
				.doesNotContain("4111111111111111", "789", "Nguyễn Văn Khách", "0912345678");
	}

}
