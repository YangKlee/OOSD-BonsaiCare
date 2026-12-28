package com.oosd.bonsaicare.service.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.salespointframework.time.BusinessTime;

import com.oosd.bonsaicare.exception.InvalidPaymentException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;

/**
 * Kiểm thử đơn vị JUnit 5 thuần cho Strategy Pattern thanh toán tại quầy (TASK-58, PAY-BR01..06, TC-PAY-01..06).
 * Không khởi động Spring context để chạy tức thì (&lt; 1 giây).
 */
class PaymentProcessorTest {

	// Thời điểm cố định: 24/12/2026 12:00 UTC+7 theo Salespoint BusinessTime
	private static final LocalDateTime FIXED_NOW = LocalDateTime.of(2026, 12, 24, 12, 0);

	private static final String VALID_VISA_PAN = "4111111111111111";
	private static final String VALID_VISA_FORMATTED = "4111 1111-1111 1111";
	private static final String INVALID_LUHN_PAN = "4111111111111112";
	private static final String VALID_CVV = "789";

	private BusinessTime businessTime;
	private CashPaymentStrategy cashStrategy;
	private CreditCardPaymentStrategy cardStrategy;
	private BankTransferQrPaymentStrategy qrStrategy;
	private PaymentProcessor processor;

	@BeforeEach
	void setUp() {
		businessTime = mock(BusinessTime.class);
		when(businessTime.getTime()).thenReturn(FIXED_NOW);
		cashStrategy = new CashPaymentStrategy();
		cardStrategy = new CreditCardPaymentStrategy(businessTime);
		qrStrategy = new BankTransferQrPaymentStrategy(businessTime);
		processor = new PaymentProcessor(List.of(cashStrategy, cardStrategy, qrStrategy));
	}

	@Test
	void tcPay01_creditCardValidLuhnAndExpiry_succeedsAndRedactsSensitiveData() {
		PaymentRequest request = PaymentRequest.creditCard(
				BonsaiCurrencies.vnd(250_000L),
				VALID_VISA_FORMATTED,
				"NGUYEN VAN A",
				"12/26",
				VALID_CVV,
				true);

		PaymentExecutionResult result = processor.process(request);

		assertThat(result.success()).isTrue();
		assertThat(result.paymentStatus()).isEqualTo(PaymentStatus.PAID);
		assertThat(result.paymentMethod().getMethodType()).isEqualTo(PaymentMethodType.CREDIT_CARD);
		assertThat(result.paymentMethod().getMaskedSummary())
				.contains("XXXX-XXXX-XXXX-1111", "NGUYEN VAN A", "12/26")
				.doesNotContain(VALID_VISA_PAN, VALID_CVV);
		assertThat(result.paymentDetailsSnapshot())
				.contains("XXXX-XXXX-XXXX-1111", "NGUYEN VAN A", "12/26")
				.doesNotContain(VALID_VISA_PAN, VALID_CVV);
		assertThat(result.paymentReference()).isNotBlank().hasSizeLessThanOrEqualTo(36);
		assertThat(request.toString()).doesNotContain(VALID_VISA_PAN, VALID_CVV);
	}

	@Test
	void tcPay02_creditCardInvalidInputsThrowInvalidPaymentExceptionWithoutLeakingPanOrCvv() {
		// Sai checksum Luhn
		PaymentRequest badLuhn = PaymentRequest.creditCard(
				BonsaiCurrencies.vnd(100_000L), INVALID_LUHN_PAN, "NGUYEN VAN A", "12/28", VALID_CVV, true);
		assertThatThrownBy(() -> processor.process(badLuhn))
				.isInstanceOf(InvalidPaymentException.class)
				.hasMessageNotContaining(INVALID_LUHN_PAN)
				.hasMessageNotContaining(VALID_CVV);

		// Tên chủ thẻ rỗng hoặc 1 ký tự
		PaymentRequest shortHolder = PaymentRequest.creditCard(
				BonsaiCurrencies.vnd(100_000L), VALID_VISA_PAN, "A", "12/28", VALID_CVV, true);
		assertThatThrownBy(() -> processor.process(shortHolder))
				.isInstanceOf(InvalidPaymentException.class);

		// Thẻ hết hạn theo UTC+7 (11/26 < 12/26)
		PaymentRequest expiredCard = PaymentRequest.creditCard(
				BonsaiCurrencies.vnd(100_000L), VALID_VISA_PAN, "NGUYEN VAN A", "11/26", VALID_CVV, true);
		assertThatThrownBy(() -> processor.process(expiredCard))
				.isInstanceOf(InvalidPaymentException.class)
				.hasMessageContaining("hết hạn");

		// Sai định dạng MM/YY
		PaymentRequest badExpiry = PaymentRequest.creditCard(
				BonsaiCurrencies.vnd(100_000L), VALID_VISA_PAN, "NGUYEN VAN A", "13/28", VALID_CVV, true);
		assertThatThrownBy(() -> processor.process(badExpiry))
				.isInstanceOf(InvalidPaymentException.class);

		// Sai CVV
		PaymentRequest badCvv = PaymentRequest.creditCard(
				BonsaiCurrencies.vnd(100_000L), VALID_VISA_PAN, "NGUYEN VAN A", "12/28", "12", true);
		assertThatThrownBy(() -> processor.process(badCvv))
				.isInstanceOf(InvalidPaymentException.class)
				.hasMessageNotContaining(VALID_VISA_PAN);
	}

	@Test
	void tcPay03_bankTransferQr_generatesPreviewValidatesReferenceAndCompletes() {
		QrPaymentPreview preview = qrStrategy.generatePreview(BonsaiCurrencies.vnd(420_000L));
		assertThat(preview.qrSessionId()).isNotBlank();
		assertThat(preview.amountVnd()).isEqualTo(420_000L);
		assertThat(preview.transferContent()).startsWith("BONSAICARE ");
		assertThat(preview.expiresAt()).isNotNull();

		// Chưa xác nhận đã chuyển khoản -> InvalidPaymentException
		PaymentRequest unconfirmed = PaymentRequest.bankTransferQr(
				BonsaiCurrencies.vnd(420_000L), preview.qrSessionId(), preview.qrSessionId(), false, true);
		assertThatThrownBy(() -> processor.process(unconfirmed))
				.isInstanceOf(InvalidPaymentException.class);

		// Thiếu mã tham chiếu -> InvalidPaymentException
		PaymentRequest blankRef = PaymentRequest.bankTransferQr(
				BonsaiCurrencies.vnd(420_000L), preview.qrSessionId(), "   ", true, true);
		assertThatThrownBy(() -> processor.process(blankRef))
				.isInstanceOf(InvalidPaymentException.class);

		// Sai mã tham chiếu so với phiên QR -> InvalidPaymentException
		PaymentRequest wrongRef = PaymentRequest.bankTransferQr(
				BonsaiCurrencies.vnd(420_000L), preview.qrSessionId(), "WRONG-REF", true, true);
		assertThatThrownBy(() -> processor.process(wrongRef))
				.isInstanceOf(InvalidPaymentException.class);

		// Hợp lệ -> PAID
		PaymentRequest validQr = PaymentRequest.bankTransferQr(
				BonsaiCurrencies.vnd(420_000L), preview.qrSessionId(), preview.qrSessionId(), true, true);
		PaymentExecutionResult result = processor.process(validQr);

		assertThat(result.success()).isTrue();
		assertThat(result.paymentStatus()).isEqualTo(PaymentStatus.PAID);
		assertThat(result.paymentMethod().getMethodType()).isEqualTo(PaymentMethodType.BANK_TRANSFER_QR);
		assertThat(result.paymentDetailsSnapshot()).contains("txCode=" + preview.qrSessionId());
		assertThat(result.paymentReference()).isNotBlank().hasSizeLessThanOrEqualTo(36);
	}

	@Test
	void tcPay04_simulatedFailureReturnsFailedStatusWithReasonAndRedactsCardData() {
		// Mô phỏng thẻ bị từ chối
		PaymentRequest failedCard = PaymentRequest.creditCard(
				BonsaiCurrencies.vnd(200_000L), VALID_VISA_PAN, "TRAN THI B", "06/29", VALID_CVV, false);
		PaymentExecutionResult cardResult = processor.process(failedCard);

		assertThat(cardResult.success()).isFalse();
		assertThat(cardResult.paymentStatus()).isEqualTo(PaymentStatus.FAILED);
		assertThat(cardResult.failureReason()).isNotBlank();
		assertThat(cardResult.paymentDetailsSnapshot())
				.contains("XXXX-XXXX-XXXX-1111")
				.doesNotContain(VALID_VISA_PAN, VALID_CVV);

		// Mô phỏng QR chưa xác nhận giao dịch
		QrPaymentPreview preview = qrStrategy.generatePreview(BonsaiCurrencies.vnd(150_000L));
		PaymentRequest failedQr = PaymentRequest.bankTransferQr(
				BonsaiCurrencies.vnd(150_000L), preview.qrSessionId(), preview.qrSessionId(), true, false);
		PaymentExecutionResult qrResult = processor.process(failedQr);

		assertThat(qrResult.success()).isFalse();
		assertThat(qrResult.paymentStatus()).isEqualTo(PaymentStatus.FAILED);
		assertThat(qrResult.failureReason()).isNotBlank();
	}

	@Test
	void tcPay05_processorDispatchesCorrectStrategyAndRejectsUnsupportedOrNull() {
		assertThat(processor.resolve(PaymentMethodType.CASH)).isSameAs(cashStrategy);
		assertThat(processor.resolve(PaymentMethodType.CREDIT_CARD)).isSameAs(cardStrategy);
		assertThat(processor.resolve(PaymentMethodType.BANK_TRANSFER_QR)).isSameAs(qrStrategy);
		assertThat(cashStrategy.supports(PaymentMethodType.CASH)).isTrue();
		assertThat(cashStrategy.supports(PaymentMethodType.CREDIT_CARD)).isFalse();

		assertThatThrownBy(() -> processor.resolve(null))
				.isInstanceOf(InvalidPaymentException.class);
		assertThatThrownBy(() -> processor.process(null))
				.isInstanceOf(InvalidPaymentException.class);
		assertThatThrownBy(() -> processor.validate(null))
				.isInstanceOf(InvalidPaymentException.class);

		PaymentProcessor cashOnlyProcessor = new PaymentProcessor(List.of(cashStrategy));
		assertThatThrownBy(() -> cashOnlyProcessor.resolve(PaymentMethodType.CREDIT_CARD))
				.isInstanceOf(InvalidPaymentException.class);

		assertThatThrownBy(() -> new PaymentProcessor(List.of(cashStrategy, new CashPaymentStrategy())))
				.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void tcPay06_cashPaymentCalculatesExactChangeAndRejectsInsufficientOrInvalidTendered() {
		// Khách đưa dư: đơn 300.000, đưa 500.000 -> thối 200.000
		PaymentRequest overpaid = PaymentRequest.cash(BonsaiCurrencies.vnd(300_000L), 500_000L, true);
		PaymentExecutionResult result = processor.process(overpaid);

		assertThat(result.success()).isTrue();
		assertThat(result.paymentStatus()).isEqualTo(PaymentStatus.PAID);
		assertThat(result.paymentMethod().getMethodType()).isEqualTo(PaymentMethodType.CASH);
		assertThat(result.cashTendered()).isEqualTo(500_000L);
		assertThat(result.changeAmount()).isEqualTo(200_000L);
		assertThat(result.paymentDetailsSnapshot())
				.contains("cashReceived=500000", "changeAmount=200000");

		// Khách đưa vừa đủ -> tiền thối = 0
		PaymentRequest exact = PaymentRequest.cash(BonsaiCurrencies.vnd(300_000L), 300_000L, true);
		assertThat(processor.process(exact).changeAmount()).isZero();

		// Thiếu tiền -> ném InvalidPaymentException chỉ rõ số tiền thiếu
		PaymentRequest shortCash = PaymentRequest.cash(BonsaiCurrencies.vnd(300_000L), 200_000L, true);
		assertThatThrownBy(() -> processor.process(shortCash))
				.isInstanceOf(InvalidPaymentException.class)
				.hasMessageContaining("100.000");

		// Tiền khách đưa âm hoặc null -> InvalidPaymentException
		assertThatThrownBy(() -> processor.process(PaymentRequest.cash(BonsaiCurrencies.vnd(300_000L), -10_000L, true)))
				.isInstanceOf(InvalidPaymentException.class);
		assertThatThrownBy(() -> processor.process(PaymentRequest.cash(BonsaiCurrencies.vnd(300_000L), null, true)))
				.isInstanceOf(InvalidPaymentException.class);
	}

	@ParameterizedTest
	@ValueSource(strings = {"4111111111111111", "4111 1111 1111 1111", "4111-1111-1111-1111"})
	void creditCardAcceptsSpacesAndHyphensAnd4DigitCvv(String pan) {
		PaymentRequest request = PaymentRequest.creditCard(
				BonsaiCurrencies.vnd(50_000L), pan, "LE THI C", "01/30", "1234", true);
		PaymentExecutionResult result = processor.process(request);
		assertThat(result.success()).isTrue();
		assertThat(result.paymentMethod().getMaskedSummary()).contains("XXXX-XXXX-XXXX-1111").doesNotContain("1234");
	}

	@Test
	void getSupportedMethods_returnsImmutableOrderedCounterMethods() {
		List<PaymentMethodType> methods = processor.getSupportedMethods();

		assertThat(methods).containsExactly(
				PaymentMethodType.CASH,
				PaymentMethodType.CREDIT_CARD,
				PaymentMethodType.BANK_TRANSFER_QR);
		assertThatThrownBy(() -> methods.add(PaymentMethodType.CASH))
				.isInstanceOf(UnsupportedOperationException.class);
	}

	@Test
	void generateQrPreview_withSessionReference_usesExactReferenceAndExpectedExpiry() {
		String sessionRef = "11111111-2222-3333-4444-555555555555";

		QrPaymentPreview preview = processor.generateQrPreview(BonsaiCurrencies.vnd(420_000L), sessionRef);

		assertThat(preview.qrSessionId()).isEqualTo(sessionRef);
		assertThat(preview.amountVnd()).isEqualTo(420_000L);
		assertThat(preview.transferContent()).startsWith("BONSAICARE 11111111");
		assertThat(preview.expiresAt()).isEqualTo(LocalDateTime.of(2026, 12, 24, 12, 15));
	}

	@Test
	void generateQrPreview_rejectsBlankReferenceOrNegativeAmountOrMissingQrStrategy() {
		assertThatThrownBy(() -> processor.generateQrPreview(BonsaiCurrencies.vnd(100_000L), null))
				.isInstanceOf(InvalidPaymentException.class);
		assertThatThrownBy(() -> processor.generateQrPreview(BonsaiCurrencies.vnd(100_000L), "   "))
				.isInstanceOf(InvalidPaymentException.class);
		assertThatThrownBy(() -> processor.generateQrPreview(
				BonsaiCurrencies.vnd(-1_000L),
				"11111111-2222-3333-4444-555555555555"))
				.isInstanceOf(InvalidPaymentException.class);

		PaymentProcessor cashOnlyProcessor = new PaymentProcessor(List.of(cashStrategy));
		assertThatThrownBy(() -> cashOnlyProcessor.generateQrPreview(
				BonsaiCurrencies.vnd(100_000L),
				"11111111-2222-3333-4444-555555555555"))
				.isInstanceOf(InvalidPaymentException.class);
	}

	@Test
	void paymentRequest_supportsBackwardCompatibleConstructorWithCustomerAndServerContextAndRedactsPii() {
		String guestName = "Nguyễn Văn Khách";
		String guestPhone = "0912345678";
		String expectedQr = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";

		PaymentRequest legacy = new PaymentRequest(
				PaymentMethodType.CREDIT_CARD,
				BonsaiCurrencies.vnd(100_000L),
				null,
				VALID_VISA_PAN,
				"NGUYEN VAN A",
				"12/28",
				VALID_CVV,
				"client-ref",
				"client-session",
				false,
				true);
		assertThat(legacy.customerName()).isNull();
		assertThat(legacy.customerPhone()).isNull();

		PaymentRequest withCustomer = legacy.withCustomer(guestName, guestPhone);
		assertThat(withCustomer.customerName()).isEqualTo(guestName);
		assertThat(withCustomer.customerPhone()).isEqualTo(guestPhone);
		assertThat(withCustomer.totalAmountVnd()).isEqualTo(100_000L);
		assertThat(withCustomer.cardNumber()).isEqualTo(VALID_VISA_PAN);

		PaymentRequest serverScoped = withCustomer.withServerContext(
				BonsaiCurrencies.vnd(250_000L),
				expectedQr,
				"Khách đã chuẩn hóa",
				"0987654321");
		assertThat(serverScoped.totalAmountVnd()).isEqualTo(250_000L);
		assertThat(serverScoped.qrSessionId()).isEqualTo(expectedQr);
		assertThat(serverScoped.transferReference()).isEqualTo("client-ref");
		assertThat(serverScoped.customerName()).isEqualTo("Khách đã chuẩn hóa");
		assertThat(serverScoped.customerPhone()).isEqualTo("0987654321");
		assertThat(serverScoped.cardNumber()).isEqualTo(VALID_VISA_PAN);
		assertThat(serverScoped.cvv()).isEqualTo(VALID_CVV);

		assertThat(serverScoped.toString())
				.contains("cardNumber=***REDACTED***", "cvv=***REDACTED***",
						"hasCustomerName=true", "hasCustomerPhone=true")
				.doesNotContain(VALID_VISA_PAN, VALID_CVV, "Khách đã chuẩn hóa", "0987654321");
		assertThat(legacy.toString())
				.contains("hasCustomerName=false", "hasCustomerPhone=false");
		assertThat(legacy.withCustomer("   ", "").toString())
				.contains("hasCustomerName=false", "hasCustomerPhone=false");
	}

}
