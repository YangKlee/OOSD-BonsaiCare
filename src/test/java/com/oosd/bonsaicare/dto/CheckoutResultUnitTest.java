package com.oosd.bonsaicare.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.useraccount.UserAccount.UserAccountIdentifier;

import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;

/**
 * Kiểm thử đơn vị hợp đồng DbC và factory của DTO bất biến {@link CheckoutResult} (TASK-64).
 */
class CheckoutResultUnitTest {

	private static final OrderIdentifier ORDER_ID = OrderIdentifier.of("11111111-2222-3333-4444-555555555555");
	private static final String ORDER_CODE = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";

	private static BonsaiOrder sampleOrder(PaymentStatus status) {
		BonsaiPaymentMethod paymentMethod = new BonsaiPaymentMethod(
				PaymentMethodType.CASH,
				PaymentMethodType.CASH.getDisplayName(),
				"Khách đưa 100.000 đ | Thối lại 0 đ");
		return new BonsaiOrder(
				ORDER_CODE,
				UserAccountIdentifier.of(UUID.randomUUID().toString()),
				"staff1",
				null,
				null,
				paymentMethod,
				status,
				UUID.randomUUID().toString(),
				"cashReceived=100000; changeAmount=0",
				100_000L,
				null,
				null,
				0L,
				null);
	}

	@Test
	void completed_fromExplicitFieldsAndOrder_setsExpectedStateAndTrimsOrderCode() {
		CheckoutResult fromFields = CheckoutResult.completed(ORDER_ID, "  " + ORDER_CODE + "  ");
		assertThat(fromFields.completed()).isTrue();
		assertThat(fromFields.paymentFailed()).isFalse();
		assertThat(fromFields.orderId()).isEqualTo(ORDER_ID);
		assertThat(fromFields.orderIdValue()).isEqualTo(ORDER_ID.toString());
		assertThat(fromFields.orderCode()).isEqualTo(ORDER_CODE);
		assertThat(fromFields.failureReason()).isNull();

		BonsaiOrder order = sampleOrder(PaymentStatus.PAID);
		CheckoutResult fromOrder = CheckoutResult.completed(order);
		assertThat(fromOrder.completed()).isTrue();
		assertThat(fromOrder.paymentFailed()).isFalse();
		assertThat(fromOrder.orderId()).isEqualTo(order.getId());
		assertThat(fromOrder.orderIdValue()).isEqualTo(order.getId().toString());
		assertThat(fromOrder.orderCode()).isEqualTo(ORDER_CODE);
		assertThat(fromOrder.failureReason()).isNull();
	}

	@Test
	void paymentFailed_fromExplicitFieldsAndOrder_setsExpectedStateAndTrimsReason() {
		CheckoutResult fromFields = CheckoutResult.paymentFailed(
				ORDER_ID,
				"  " + ORDER_CODE + "  ",
				"  Ngân hàng từ chối giao dịch.  ");
		assertThat(fromFields.completed()).isFalse();
		assertThat(fromFields.paymentFailed()).isTrue();
		assertThat(fromFields.orderId()).isEqualTo(ORDER_ID);
		assertThat(fromFields.orderIdValue()).isEqualTo(ORDER_ID.toString());
		assertThat(fromFields.orderCode()).isEqualTo(ORDER_CODE);
		assertThat(fromFields.failureReason()).isEqualTo("Ngân hàng từ chối giao dịch.");

		BonsaiOrder order = sampleOrder(PaymentStatus.FAILED);
		CheckoutResult fromOrder = CheckoutResult.paymentFailed(order, "  Mô phỏng thất bại. ");
		assertThat(fromOrder.completed()).isFalse();
		assertThat(fromOrder.paymentFailed()).isTrue();
		assertThat(fromOrder.orderId()).isEqualTo(order.getId());
		assertThat(fromOrder.orderCode()).isEqualTo(ORDER_CODE);
		assertThat(fromOrder.failureReason()).isEqualTo("Mô phỏng thất bại.");
	}

	@Test
	void constructor_normalizesBlankFailureReasonOnCompleted() {
		CheckoutResult result = new CheckoutResult(true, false, ORDER_ID, ORDER_CODE, "   ");
		assertThat(result.failureReason()).isNull();
	}

	@Test
	void constructor_rejectsConflictingFlagsOrNullOrderOrNullOrderId() {
		assertThatThrownBy(() -> new CheckoutResult(true, true, ORDER_ID, ORDER_CODE, null))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new CheckoutResult(false, false, ORDER_ID, ORDER_CODE, null))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> CheckoutResult.completed(null, ORDER_CODE))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> CheckoutResult.completed((BonsaiOrder) null))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> CheckoutResult.paymentFailed((BonsaiOrder) null, "Lỗi thanh toán"))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new CheckoutResult(true, false, ORDER_ID, ORDER_CODE, "Có lý do lỗi"))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {"   ", "\t"})
	void constructor_rejectsBlankOrderCodeOrMissingFailureReasonWhenFailed(String invalid) {
		assertThatThrownBy(() -> CheckoutResult.completed(ORDER_ID, invalid))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> CheckoutResult.paymentFailed(ORDER_ID, ORDER_CODE, invalid))
				.isInstanceOf(IllegalArgumentException.class);
	}

}
