package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.salespointframework.order.Cart;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.oosd.bonsaicare.BonsaicareApplication;
import com.oosd.bonsaicare.config.LegacyOrderPaymentMigrator;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.repository.BonsaiCatalog;

/**
 * Kiểm thử tích hợp tái hiện nâng cấp CSDL H2 file từ commit {@code cea0ec9} (có đơn {@code COD}, {@code PAY_LATER},
 * cột {@code payment_due_date} và BLOB {@code BonsaiPaymentMethod} đã tuần tự hóa) lên bản hiện tại với
 * {@code ddl-auto=update}.
 */
class LegacyOrderPaymentUpgradeIntegrationTest {

	@Test
	void managerCanReadLegacyCodAndPayLaterOrdersAfterH2FileUpgradeAndRestart(@TempDir Path tempDir) throws Exception {
		String dbPath = tempDir.resolve("bonsaicare-upgrade-it").toAbsolutePath().toString().replace('\\', '/');
		String jdbcUrl = "jdbc:h2:file:" + dbPath + ";AUTO_SERVER=FALSE";

		String[] baseArgs = {
				"--spring.profiles.active=h2",
				"--spring.datasource.url=" + jdbcUrl,
				"--spring.h2.console.enabled=false",
				"--spring.jpa.hibernate.ddl-auto=update"
		};

		String codOrderId;
		String payLaterOrderId;
		String canceledCodOrderId;
		String cashOrderId;

		// Boot 1: Dựng trạng thái CSDL H2 file giống hệt commit cea0ec9 (có cột payment_due_date & BLOB COD/PAY_LATER).
		try (ConfigurableApplicationContext seedBoot = new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.NONE)
				.run(baseArgs)) {
			DataSource dataSource = seedBoot.getBean(DataSource.class);
			JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
			UserAccountManagement userAccountManagement = seedBoot.getBean(UserAccountManagement.class);
			BonsaiCatalog bonsaiCatalog = seedBoot.getBean(BonsaiCatalog.class);
			@SuppressWarnings("unchecked")
			OrderManagement<BonsaiOrder> orderManagement = seedBoot.getBean(OrderManagement.class);

			jdbcTemplate.execute("ALTER TABLE orders ADD COLUMN IF NOT EXISTS payment_due_date DATE");

			UserAccount legacyCustomer = userAccountManagement.create(
					"customer1",
					UnencryptedPassword.of("LegacyCust#123"),
					"customer1@bonsaicare.local",
					Role.of("CUSTOMER"));
			legacyCustomer.setFirstname("Minh");
			legacyCustomer.setLastname("Khách cũ");
			legacyCustomer.setEnabled(true);
			userAccountManagement.save(legacyCustomer);

			UserAccount staff1 = userAccountManagement.findByUsername("staff1").orElseThrow();
			BonsaiProduct product = bonsaiCatalog.findByProductCode("DT-01").orElseThrow();

			BonsaiOrder codOrder = createCompletedOrder(
					orderManagement, legacyCustomer, product, 2, "placeholder");
			BonsaiOrder payLaterOrder = createCompletedOrder(
					orderManagement, legacyCustomer, product, 1, "placeholder");
			BonsaiOrder canceledCodOrder = createCanceledOrder(
					orderManagement, legacyCustomer, product, 1, "placeholder",
					"Đơn đã hủy do thanh toán mô phỏng thất bại. Tồn kho không thay đổi.");
			BonsaiOrder cashOrder = createCompletedOrder(
					orderManagement, staff1, product, 1, "cashReceived=300000;changeAmount=50000");

			codOrderId = codOrder.getId().toString();
			payLaterOrderId = payLaterOrder.getId().toString();
			canceledCodOrderId = canceledCodOrder.getId().toString();
			cashOrderId = cashOrder.getId().toString();

			byte[] legacyCodBlob = serializeLegacyBonsaiPaymentMethod(
					"COD",
					"Thanh toán khi nhận hàng (COD)",
					"Nguyễn Minh An | 09•• ••• 678");
			byte[] legacyPayLaterBlob = serializeLegacyBonsaiPaymentMethod(
					"PAY_LATER",
					"Mua trước trả sau",
					"Kỳ hạn 14 ngày | Hạn 03/01/2027");
			byte[] legacyCanceledCodBlob = serializeLegacyBonsaiPaymentMethod(
					"COD",
					"Thanh toán khi nhận hàng (COD)",
					"Thanh toán thất bại");

			// Chứng minh BLOB được ghi thực sự không thể giải tuần tự hóa bằng enum PaymentMethodType hiện tại.
			assertThatThrownBy(() -> deserializePlain(legacyCodBlob))
					.isInstanceOf(InvalidObjectException.class)
					.hasMessageContaining("COD");
			assertThatThrownBy(() -> deserializePlain(legacyPayLaterBlob))
					.isInstanceOf(InvalidObjectException.class)
					.hasMessageContaining("PAY_LATER");

			jdbcTemplate.update(
					"UPDATE orders SET payment_method = ?, payment_method_type = 'COD', payment_status = 'PENDING_COD', "
							+ "payment_details_snapshot = ? WHERE order_id = ?",
					legacyCodBlob,
					"recipientName=Nguyễn Minh An;recipientPhone=0912345678;shippingAddress=12 Đường Mai, TP. HCM",
					codOrderId);
			jdbcTemplate.update(
					"UPDATE orders SET payment_method = ?, payment_method_type = 'PAY_LATER', payment_status = 'DEFERRED', "
							+ "payment_details_snapshot = ?, payment_due_date = ? WHERE order_id = ?",
					legacyPayLaterBlob,
					"termDays=14",
					Date.valueOf(LocalDate.of(2027, 1, 3)),
					payLaterOrderId);
			jdbcTemplate.update(
					"UPDATE orders SET payment_method = ?, payment_method_type = 'COD', payment_status = 'FAILED', "
							+ "payment_details_snapshot = ? WHERE order_id = ?",
					legacyCanceledCodBlob,
					"recipientName=Nguyễn Minh An;recipientPhone=0912345678;shippingAddress=12 Đường Mai, TP. HCM",
					canceledCodOrderId);
		}

		String[] webArgs = {
				"--spring.profiles.active=h2",
				"--spring.datasource.url=" + jdbcUrl,
				"--spring.h2.console.enabled=false",
				"--spring.jpa.hibernate.ddl-auto=update",
				"--server.port=0"
		};

		// Boot 2: Khởi động bản nâng cấp trên cùng tệp H2 với ddl-auto=update.
		try (ConfigurableApplicationContext upgradedBoot = new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.SERVLET)
				.run(webArgs)) {
			MockMvc mockMvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) upgradedBoot)
					.apply(springSecurity())
					.build();

			mockMvc.perform(get("/orders/{orderId}", codOrderId).with(user("manager").roles("MANAGER")))
					.andExpect(status().isOk())
					.andExpect(view().name("order/detail"))
					.andExpect(content().string(allOf(
							containsString("Hoàn tất"),
							containsString("customer1 · Khách hàng"),
							containsString("Thanh toán khi nhận hàng"),
							containsString("Chờ thu hộ"),
							containsString("Nguyễn Minh An · 09•• ••• 678"),
							containsString("12 Đường Mai, TP. HCM"),
							not(containsString("0912345678")),
							not(containsString("Quay lại giỏ hàng")))));

			mockMvc.perform(get("/orders/{orderId}", payLaterOrderId).with(user("manager").roles("MANAGER")))
					.andExpect(status().isOk())
					.andExpect(view().name("order/detail"))
					.andExpect(content().string(allOf(
							containsString("Hoàn tất"),
							containsString("customer1 · Khách hàng"),
							containsString("Mua trước trả sau"),
							containsString("Trả sau"),
							containsString("Kỳ hạn"),
							containsString("14 ngày"),
							containsString("Hạn thanh toán"),
							containsString("03/01/2027"))));

			mockMvc.perform(get("/orders/{orderId}", canceledCodOrderId).with(user("manager").roles("MANAGER")))
					.andExpect(status().isOk())
					.andExpect(view().name("order/detail"))
					.andExpect(content().string(allOf(
							containsString("Đã hủy"),
							containsString("Thanh toán khi nhận hàng"),
							containsString("Thất bại"),
							not(containsString("Quay lại giỏ hàng")))));

			mockMvc.perform(get("/orders/{orderId}", cashOrderId).with(user("manager").roles("MANAGER")))
					.andExpect(status().isOk())
					.andExpect(view().name("order/detail"))
					.andExpect(content().string(allOf(
							containsString("Hoàn tất"),
							containsString("Tiền mặt tại quầy"))));

			mockMvc.perform(get("/orders/{orderId}", codOrderId).with(user("owner").roles("MANAGER", "STAFF")))
					.andExpect(status().isOk());
			mockMvc.perform(get("/orders/{orderId}", payLaterOrderId).with(user("owner").roles("MANAGER", "STAFF")))
					.andExpect(status().isOk());

			mockMvc.perform(get("/orders/{orderId}", codOrderId).with(user("staff1").roles("STAFF")))
					.andExpect(status().isForbidden());
			mockMvc.perform(get("/orders/{orderId}", codOrderId).with(user("customer1").roles("CUSTOMER")))
					.andExpect(status().isForbidden());

			@SuppressWarnings("unchecked")
			OrderManagement<BonsaiOrder> orderManagement = upgradedBoot.getBean(OrderManagement.class);
			assertThat(orderManagement.findAll(Pageable.unpaged()).getContent()).hasSize(4);

			// Đảm bảo vẫn tạo được đơn mới với đủ ba phương thức tại quầy và enum chỉ còn đúng ba phương thức.
			assertThat(PaymentMethodType.values()).containsExactlyInAnyOrder(
					PaymentMethodType.CASH,
					PaymentMethodType.CREDIT_CARD,
					PaymentMethodType.BANK_TRANSFER_QR);

			UserAccountManagement userAccountManagement = upgradedBoot.getBean(UserAccountManagement.class);
			BonsaiCatalog bonsaiCatalog = upgradedBoot.getBean(BonsaiCatalog.class);
			UserAccount staff1 = userAccountManagement.findByUsername("staff1").orElseThrow();
			BonsaiProduct product = bonsaiCatalog.findByProductCode("DT-01").orElseThrow();
			for (PaymentMethodType method : PaymentMethodType.values()) {
				BonsaiOrder newOrder = createCompletedOrderWithMethod(
						orderManagement, staff1, product, 1, method, "ref=NEW-" + method.name());
				assertThat(orderManagement.get(newOrder.getId())).isPresent();
			}

			// Bảo toàn nguyên vẹn payment_method_type và payment_status gốc trên DB.
			JdbcTemplate jdbcTemplate = new JdbcTemplate(upgradedBoot.getBean(DataSource.class));
			Map<String, Object> codRow = jdbcTemplate.queryForMap(
					"SELECT payment_method_type, payment_status FROM orders WHERE order_id = ?", codOrderId);
			assertThat(codRow.get("payment_method_type")).isEqualTo("COD");
			assertThat(codRow.get("payment_status")).isEqualTo("PENDING_COD");

			Map<String, Object> payLaterRow = jdbcTemplate.queryForMap(
					"SELECT payment_method_type, payment_status FROM orders WHERE order_id = ?", payLaterOrderId);
			assertThat(payLaterRow.get("payment_method_type")).isEqualTo("PAY_LATER");
			assertThat(payLaterRow.get("payment_status")).isEqualTo("DEFERRED");

			// Lần di trú thứ hai là lũy đẳng.
			LegacyOrderPaymentMigrator migrator = upgradedBoot.getBean(LegacyOrderPaymentMigrator.class);
			assertThat(migrator.migrate()).isZero();
		}

		// Boot 3: Khởi động lại lần nữa trên cùng tệp H2 để kiểm chứng độ bền sau nâng cấp.
		try (ConfigurableApplicationContext restartBoot = new SpringApplicationBuilder(BonsaicareApplication.class)
				.web(WebApplicationType.SERVLET)
				.run(webArgs)) {
			MockMvc mockMvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) restartBoot)
					.apply(springSecurity())
					.build();

			mockMvc.perform(get("/orders/{orderId}", codOrderId).with(user("manager").roles("MANAGER")))
					.andExpect(status().isOk())
					.andExpect(content().string(containsString("Thanh toán khi nhận hàng")));

			mockMvc.perform(get("/orders/{orderId}", payLaterOrderId).with(user("manager").roles("MANAGER")))
					.andExpect(status().isOk())
					.andExpect(content().string(allOf(
							containsString("Mua trước trả sau"),
							containsString("03/01/2027"))));

			// Kiểm tra các đơn tạo ở Boot 2 vẫn đọc được bình thường.
			@SuppressWarnings("unchecked")
			OrderManagement<BonsaiOrder> orderManagement = restartBoot.getBean(OrderManagement.class);
			List<BonsaiOrder> allOrders = orderManagement.findAll(Pageable.unpaged()).getContent();
			assertThat(allOrders).hasSize(7);
		}
	}

	private static BonsaiOrder createCompletedOrder(
			OrderManagement<BonsaiOrder> orderManagement,
			UserAccount owner,
			BonsaiProduct product,
			int quantity,
			String paymentDetailsSnapshot) {
		return createCompletedOrderWithMethod(
				orderManagement, owner, product, quantity, PaymentMethodType.CASH, paymentDetailsSnapshot);
	}

	private static BonsaiOrder createCompletedOrderWithMethod(
			OrderManagement<BonsaiOrder> orderManagement,
			UserAccount owner,
			BonsaiProduct product,
			int quantity,
			PaymentMethodType methodType,
			String paymentDetailsSnapshot) {
		long subtotal = product.getPriceVnd() * quantity;
		BonsaiOrder order = new BonsaiOrder(
				null,
				owner.getId(),
				owner.getUsername(),
				null,
				null,
				new BonsaiPaymentMethod(methodType, methodType.getDisplayName(), "Tóm tắt an toàn"),
				PaymentStatus.PAID,
				UUID.randomUUID().toString(),
				paymentDetailsSnapshot,
				subtotal,
				null,
				null,
				0L,
				null);
		Cart cart = new Cart();
		cart.addOrUpdateItem(product, Quantity.of(quantity));
		cart.addItemsTo(order);
		order.addItemSnapshot(OrderItemSnapshot.fromProduct(product, quantity));

		order = orderManagement.save(order);
		orderManagement.payOrder(order);
		orderManagement.completeOrder(order);
		order.markCompletedAt(LocalDateTime.now());
		return orderManagement.save(order);
	}

	private static BonsaiOrder createCanceledOrder(
			OrderManagement<BonsaiOrder> orderManagement,
			UserAccount owner,
			BonsaiProduct product,
			int quantity,
			String paymentDetailsSnapshot,
			String cancelReason) {
		long subtotal = product.getPriceVnd() * quantity;
		BonsaiOrder order = new BonsaiOrder(
				null,
				owner.getId(),
				owner.getUsername(),
				null,
				null,
				new BonsaiPaymentMethod(PaymentMethodType.CASH, PaymentMethodType.CASH.getDisplayName(), "Thất bại"),
				PaymentStatus.FAILED,
				UUID.randomUUID().toString(),
				paymentDetailsSnapshot,
				subtotal,
				null,
				null,
				0L,
				null);
		Cart cart = new Cart();
		cart.addOrUpdateItem(product, Quantity.of(quantity));
		cart.addItemsTo(order);
		order.addItemSnapshot(OrderItemSnapshot.fromProduct(product, quantity));

		order = orderManagement.save(order);
		orderManagement.cancelOrder(order, cancelReason);
		order.recordCancelReason(cancelReason);
		return orderManagement.save(order);
	}

	private static byte[] serializeLegacyBonsaiPaymentMethod(
			String legacyMethodName,
			String description,
			String maskedSummary) throws IOException {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
			oos.writeObject(new BonsaiPaymentMethod(PaymentMethodType.CASH, description, maskedSummary));
			oos.flush();
		}
		return replaceSerializedEnumString(baos.toByteArray(), "CASH", legacyMethodName);
	}

	private static Object deserializePlain(byte[] blob) throws IOException, ClassNotFoundException {
		try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(blob))) {
			return ois.readObject();
		}
	}

	private static byte[] replaceSerializedEnumString(byte[] data, String oldName, String newName) {
		byte[] target = encodeTcString(oldName);
		byte[] replacement = encodeTcString(newName);
		int matchIndex = -1;
		int matchCount = 0;
		for (int i = 0; i <= data.length - target.length; i++) {
			boolean matches = true;
			for (int j = 0; j < target.length; j++) {
				if (data[i + j] != target[j]) {
					matches = false;
					break;
				}
			}
			if (matches) {
				matchIndex = i;
				matchCount++;
			}
		}
		assertThat(matchCount).isEqualTo(1);
		ByteArrayOutputStream out = new ByteArrayOutputStream(data.length - target.length + replacement.length);
		out.write(data, 0, matchIndex);
		out.write(replacement, 0, replacement.length);
		out.write(data, matchIndex + target.length, data.length - matchIndex - target.length);
		return out.toByteArray();
	}

	private static byte[] encodeTcString(String value) {
		byte[] utf8 = value.getBytes(StandardCharsets.UTF_8);
		byte[] encoded = new byte[3 + utf8.length];
		encoded[0] = 0x74;
		encoded[1] = (byte) ((utf8.length >>> 8) & 0xFF);
		encoded[2] = (byte) (utf8.length & 0xFF);
		System.arraycopy(utf8, 0, encoded, 3, utf8.length);
		return encoded;
	}

}
