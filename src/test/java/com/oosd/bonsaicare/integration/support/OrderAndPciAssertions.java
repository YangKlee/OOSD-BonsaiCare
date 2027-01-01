package com.oosd.bonsaicare.integration.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.sql.Blob;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.salespointframework.order.ChargeLine;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;

public class OrderAndPciAssertions {

	private final OrderManagement<BonsaiOrder> orderManagement;
	private final TransactionTemplate readOnlyTx;
	private final JdbcTemplate jdbcTemplate;

	public OrderAndPciAssertions(
			OrderManagement<BonsaiOrder> orderManagement,
			PlatformTransactionManager transactionManager,
			JdbcTemplate jdbcTemplate) {
		this.orderManagement = Objects.requireNonNull(orderManagement, "OrderManagement không được để trống.");
		Objects.requireNonNull(transactionManager, "PlatformTransactionManager không được để trống.");
		this.readOnlyTx = new TransactionTemplate(transactionManager);
		this.readOnlyTx.setReadOnly(true);
		this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "JdbcTemplate không được để trống.");
	}

	public void assertCompletedOrder(
			OrderIdentifier orderId,
			String expectedCreator,
			PaymentMethodType expectedMethod,
			long expectedSubtotal,
			long expectedDiscount,
			long expectedPayable) {
		readOnlyTx.executeWithoutResult(status -> {
			BonsaiOrder order = requireOrder(orderId);
			assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.COMPLETED);
			assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
			assertThat(order.getPaymentMethodType()).isEqualTo(expectedMethod);
			assertThat(order.getCreatorUsernameSnapshot()).isEqualTo(expectedCreator);
			assertThat(UUID.fromString(order.getOrderCode())).isNotNull();
			assertThat(UUID.fromString(order.getPaymentReference())).isNotNull();
			assertThat(order.getSubtotalAmount()).isEqualTo(expectedSubtotal);
			assertThat(order.getTotalDiscountAmount()).isEqualTo(expectedDiscount);
			assertThat(order.getPayableTotal()).isEqualTo(expectedPayable);
			assertThat(order.getCompletedAt()).isNotNull();
		});
	}

	public void assertCanceledFailedOrder(
			OrderIdentifier orderId,
			String expectedCreator,
			PaymentMethodType expectedMethod) {
		readOnlyTx.executeWithoutResult(status -> {
			BonsaiOrder order = requireOrder(orderId);
			assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.CANCELED);
			assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.FAILED);
			assertThat(order.getPaymentMethodType()).isEqualTo(expectedMethod);
			assertThat(order.getCreatorUsernameSnapshot()).isEqualTo(expectedCreator);
			assertThat(order.getCancelReason()).isNotBlank();
		});
	}

	public void assertNegativeChargeLinesWithoutZero(
			OrderIdentifier orderId,
			int expectedCount,
			long expectedTotalDiscount) {
		readOnlyTx.executeWithoutResult(status -> {
			BonsaiOrder order = requireOrder(orderId);
			List<ChargeLine> chargeLines = order.getAllChargeLines().toList();
			assertThat(chargeLines).hasSize(expectedCount);

			long summedAbsDiscount = 0L;
			for (ChargeLine line : chargeLines) {
				long amountVnd = BonsaiCurrencies.toVndLong(line.getPrice());
				assertThat(amountVnd)
						.as("Mỗi ChargeLine giảm giá phải âm (< 0 VND), cấm lưu dòng 0 VND")
						.isLessThan(0L);
				summedAbsDiscount += Math.abs(amountVnd);
			}
			assertThat(summedAbsDiscount).isEqualTo(expectedTotalDiscount);
		});
	}

	public void assertItemSnapshot(
			OrderIdentifier orderId,
			String expectedProductCode,
			String expectedProductName,
			String expectedPackagingSpec,
			long expectedUnitPrice,
			int expectedQuantity) {
		readOnlyTx.executeWithoutResult(status -> {
			BonsaiOrder order = requireOrder(orderId);
			List<OrderItemSnapshot> matching = order.getItemSnapshots().stream()
					.filter(item -> expectedProductCode.equals(item.getProductCode()))
					.toList();
			assertThat(matching).hasSize(1);
			OrderItemSnapshot snapshot = matching.get(0);
			assertThat(snapshot.getProductName()).isEqualTo(expectedProductName);
			assertThat(snapshot.getPackagingSpec()).isEqualTo(expectedPackagingSpec);
			assertThat(snapshot.getUnitPriceAtSale()).isEqualTo(expectedUnitPrice);
			assertThat(snapshot.getQuantity()).isEqualTo(expectedQuantity);
			assertThat(snapshot.getLineTotal()).isEqualTo(expectedUnitPrice * expectedQuantity);
		});
	}

	public void assertNoRawCardOrCvvInDatabase(String rawCard16Digits, String rawCvv) {
		Objects.requireNonNull(rawCard16Digits, "Số thẻ kiểm toán không được để trống.");
		Objects.requireNonNull(rawCvv, "Mã CVV kiểm toán không được để trống.");
		String spacedCard = rawCard16Digits.replaceAll("(.{4})(?!$)", "$1 ");
		String dashedCard = rawCard16Digits.replaceAll("(.{4})(?!$)", "$1-");

		List<String> serializedRows = jdbcTemplate.query(
				"SELECT payment_details_snapshot, payment_method FROM orders",
				(rs, rowNum) -> {
					String snapshot = rs.getString("payment_details_snapshot");
					Object rawPaymentMethod = rs.getObject("payment_method");
					String serializedMethod = toAuditableString(rawPaymentMethod);
					return (snapshot == null ? "" : snapshot) + "\n" + serializedMethod;
				});

		assertThat(serializedRows).isNotEmpty();
		for (String rowContent : serializedRows) {
			assertThat(rowContent).doesNotContain(rawCard16Digits);
			assertThat(rowContent).doesNotContain(spacedCard);
			assertThat(rowContent).doesNotContain(dashedCard);
			assertThat(rowContent).doesNotContain(rawCvv);
		}
	}

	public void assertNoSensitiveDataInLogs(
			CapturedOutput output,
			String rawCard16Digits,
			String rawCvv,
			String customerName,
			String customerPhone) {
		Objects.requireNonNull(output, "CapturedOutput không được để trống.");
		assertNoSensitiveDataInLogText(output.getAll(), rawCard16Digits, rawCvv, customerName, customerPhone);
	}

	public void assertNoSensitiveDataInLogText(
			String logText,
			String rawCard16Digits,
			String rawCvv,
			String customerName,
			String customerPhone) {
		Objects.requireNonNull(logText, "Nội dung log kiểm toán không được để trống.");
		if (rawCard16Digits != null && !rawCard16Digits.isBlank()) {
			assertThat(logText).doesNotContain(rawCard16Digits);
		}
		if (rawCvv != null && !rawCvv.isBlank()) {
			assertThat(logText).doesNotContain(rawCvv);
		}
		if (customerName != null && !customerName.isBlank()) {
			assertThat(logText).doesNotContain(customerName);
		}
		if (customerPhone != null && !customerPhone.isBlank()) {
			assertThat(logText).doesNotContain(customerPhone);
		}
	}

	private BonsaiOrder requireOrder(OrderIdentifier orderId) {
		Objects.requireNonNull(orderId, "OrderIdentifier không được để trống.");
		return orderManagement.get(orderId)
				.orElseThrow(() -> new AssertionError("Không tìm thấy đơn hàng trong OrderManagement: " + orderId));
	}

	private static String toAuditableString(Object rawColumnValue) {
		if (rawColumnValue == null) {
			return "";
		}
		if (rawColumnValue instanceof byte[] bytes) {
			return new String(bytes, StandardCharsets.ISO_8859_1);
		}
		if (rawColumnValue instanceof Blob blob) {
			try {
				byte[] bytes = blob.getBytes(1L, (int) blob.length());
				return new String(bytes, StandardCharsets.ISO_8859_1);
			} catch (Exception ex) {
				throw new IllegalStateException("Không thể đọc cột BLOB payment_method để kiểm toán PCI.", ex);
			}
		}
		return String.valueOf(rawColumnValue);
	}

}
