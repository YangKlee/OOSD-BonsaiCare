package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccount.UserAccountIdentifier;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import com.oosd.bonsaicare.dto.OrderDetailView;
import com.oosd.bonsaicare.exception.OrderNotFoundException;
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
import com.oosd.bonsaicare.repository.VoucherRepository;

/**
 * Kiểm thử đơn vị cho {@link OrderQueryService#getOrderDetail} và các helper bản chụp (TASK-92 / US-14).
 */
@ExtendWith(MockitoExtension.class)
class OrderQueryDetailUnitTest {

	@Mock
	private OrderManagement<BonsaiOrder> orderManagement;

	@Mock
	private BonsaiCatalog bonsaiCatalog;

	@Mock
	private VoucherRepository voucherRepository;

	@Mock
	private UserAccountManagement userAccountManagement;

	private OrderQueryService orderQueryService;

	@BeforeEach
	void setUp() {
		orderQueryService = new OrderQueryService(
				orderManagement,
				bonsaiCatalog,
				voucherRepository,
				userAccountManagement);
	}

	@Test
	void managerAndManagerStaffCanViewAnyOrderReadOnly() {
		UserAccount staffOwner = mockUser("staff1", Role.of("STAFF"));
		UserAccount manager = mockUser("manager", Role.of("MANAGER"));
		UserAccount owner = mockUser("owner", Role.of("MANAGER"), Role.of("STAFF"));

		BonsaiProduct activeProduct = sampleProduct("DT-01", "Đất Akadama hạt trung", 90_000L);
		BonsaiOrder order = sampleOrder(
				staffOwner.getId(),
				"staff1",
				PaymentMethodType.CASH,
				PaymentStatus.PAID,
				"cashReceived=500000;changeAmount=70000",
				null,
				OrderStatus.COMPLETED,
				500_000L,
				null,
				null,
				0L,
				null);
		order.addItemSnapshot(OrderItemSnapshot.fromProduct(activeProduct, 2));

		OrderIdentifier orderId = order.getId();
		when(orderManagement.get(orderId)).thenReturn(Optional.of(order));
		when(bonsaiCatalog.findById(activeProduct.getId())).thenReturn(Optional.of(activeProduct));
		when(userAccountManagement.get(staffOwner.getId())).thenReturn(Optional.of(staffOwner));

		OrderDetailView managerDetail = orderQueryService.getOrderDetail(orderId.toString(), manager);
		assertThat(managerDetail.managerView()).isTrue();
		assertThat(managerDetail.canReturnToCart()).isFalse();
		assertThat(managerDetail.creatorDisplay()).isEqualTo("staff1 · Nhân viên");
		assertThat(managerDetail.paymentMethodLabel()).isEqualTo("Tiền mặt tại quầy");
		assertThat(managerDetail.paymentStatusLabel()).isEqualTo("Đã thanh toán");
		assertThat(managerDetail.paymentRows())
				.extracting(OrderDetailView.PaymentDetailRow::label, OrderDetailView.PaymentDetailRow::value)
				.containsExactly(
						org.assertj.core.groups.Tuple.tuple("Tiền khách đưa", "500.000 đ"),
						org.assertj.core.groups.Tuple.tuple("Tiền thối lại", "70.000 đ"));

		OrderDetailView ownerDetail = orderQueryService.getOrderDetail(orderId.toString(), owner);
		assertThat(ownerDetail.managerView()).isTrue();
		assertThat(ownerDetail.orderCode()).isEqualTo(order.getOrderCode());

		verify(orderManagement, never()).save(any());
		verify(bonsaiCatalog, never()).save(any());
		verify(voucherRepository, never()).save(any());
	}

	@Test
	void staffAndCustomerDeniedOtherUsersOrderAndNullUserRejected() {
		UserAccount staff1 = mockUser("staff1", Role.of("STAFF"));
		UserAccount staff2 = mockUser("staff2", Role.of("STAFF"));
		UserAccount customer1 = mockUser("customer1", Role.of("CUSTOMER"));
		UserAccount customer2 = mockUser("customer2", Role.of("CUSTOMER"));

		BonsaiOrder staff2Order = sampleOrder(
				staff2.getId(),
				"staff2",
				PaymentMethodType.CASH,
				PaymentStatus.PAID,
				"cashReceived=200000;changeAmount=20000",
				null,
				OrderStatus.COMPLETED,
				180_000L,
				null,
				null,
				0L,
				null);

		BonsaiOrder customer2Order = sampleOrder(
				customer2.getId(),
				"customer2",
				PaymentMethodType.COD,
				PaymentStatus.PENDING_COD,
				"recipientName=Nguyễn Bình;recipientPhone=0912345678;shippingAddress=12 Đường Mai",
				null,
				OrderStatus.COMPLETED,
				180_000L,
				null,
				null,
				0L,
				null);

		when(orderManagement.get(staff2Order.getId())).thenReturn(Optional.of(staff2Order));
		when(orderManagement.get(customer2Order.getId())).thenReturn(Optional.of(customer2Order));

		assertThatThrownBy(() -> orderQueryService.getOrderDetail(staff2Order.getId().toString(), staff1))
				.isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("không có quyền");

		assertThatThrownBy(() -> orderQueryService.getOrderDetail(customer2Order.getId().toString(), staff1))
				.isInstanceOf(AccessDeniedException.class);

		assertThatThrownBy(() -> orderQueryService.getOrderDetail(customer2Order.getId().toString(), customer1))
				.isInstanceOf(AccessDeniedException.class);

		assertThatThrownBy(() -> orderQueryService.getOrderDetail(staff2Order.getId().toString(), null))
				.isInstanceOf(AccessDeniedException.class);
	}

	@ParameterizedTest
	@ValueSource(strings = { "", " ", "abc-invalid-id", "1-1-1-1-1", "00000000-0000-0000-0000-00000000000z" })
	void malformedIdRejectedBeforeLookup(String rawId) {
		UserAccount manager = mockUser("manager", Role.of("MANAGER"));
		assertThatThrownBy(() -> orderQueryService.getOrderDetail(rawId, manager))
				.isInstanceOf(OrderNotFoundException.class);
		verifyNoInteractions(orderManagement);
	}

	@Test
	void missingOrderOrNullIdentifierThrowsOrderNotFound() {
		UserAccount manager = mockUser("manager", Role.of("MANAGER"));
		OrderIdentifier missingId = OrderIdentifier.of(UUID.randomUUID().toString());
		when(orderManagement.get(missingId)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> orderQueryService.getOrderDetail(missingId.toString(), manager))
				.isInstanceOf(OrderNotFoundException.class);

		assertThatThrownBy(() -> orderQueryService.getOrderDetail(null, manager))
				.isInstanceOf(OrderNotFoundException.class);
	}

	@Test
	void discontinuedProductPreservesImmutableSnapshotAndMarksDiscontinued() {
		UserAccount customer1 = mockUser("customer1", Role.of("CUSTOMER"));
		BonsaiProduct product = sampleProduct("PB-01", "Phân bón cũ", 120_000L);
		OrderItemSnapshot snapshot = OrderItemSnapshot.fromProduct(product, 2);

		// Đổi tên, đổi giá và ngừng kinh doanh sản phẩm hiện tại sau khi đã chốt đơn
		product.setName("Phân bón đã đổi tên");
		product.setPrice(BonsaiCurrencies.vnd(190_000L));
		product.discontinue();

		BonsaiOrder order = sampleOrder(
				customer1.getId(),
				"customer1",
				PaymentMethodType.COD,
				PaymentStatus.PENDING_COD,
				"recipientName=Nguyễn Minh An;recipientPhone=0912345123;shippingAddress=12 đường Mai, TP. HCM",
				null,
				OrderStatus.COMPLETED,
				240_000L,
				null,
				null,
				0L,
				null);
		order.addItemSnapshot(snapshot);

		when(orderManagement.get(order.getId())).thenReturn(Optional.of(order));
		when(bonsaiCatalog.findById(product.getId())).thenReturn(Optional.of(product));
		when(userAccountManagement.get(customer1.getId())).thenReturn(Optional.of(customer1));

		OrderDetailView detail = orderQueryService.getOrderDetail(order.getId().toString(), customer1);

		assertThat(detail.items()).hasSize(1);
		OrderDetailView.LineItem item = detail.items().getFirst();
		assertThat(item.productName()).isEqualTo("Phân bón cũ");
		assertThat(item.unitPriceAtSale()).isEqualTo(120_000L);
		assertThat(item.lineTotal()).isEqualTo(240_000L);
		assertThat(item.discontinued()).isTrue();
		assertThat(detail.paymentRows())
				.extracting(OrderDetailView.PaymentDetailRow::label, OrderDetailView.PaymentDetailRow::value)
				.containsExactly(
						org.assertj.core.groups.Tuple.tuple("Người nhận", "Nguyễn Minh An · 09•• ••• 123"),
						org.assertj.core.groups.Tuple.tuple("Địa chỉ", "12 đường Mai, TP. HCM"));
	}

	@Test
	void deactivatedOrModifiedVoucherSetsWarningFlagWhilePreservingDiscounts() {
		UserAccount staff1 = mockUser("staff1", Role.of("STAFF"));
		LocalDateTime from = LocalDateTime.of(2026, 12, 1, 0, 0);
		LocalDateTime to = LocalDateTime.of(2026, 12, 31, 23, 59);

		Voucher inactiveVoucher = new Voucher(
				"BONSAI10", "Giảm 10%", DiscountType.PERCENTAGE, 10L, 50_000L, 200_000L, from, to, false);
		Voucher modifiedVoucher = new Voucher(
				"BONSAI10", "Giảm 20%", DiscountType.PERCENTAGE, 20L, 80_000L, 200_000L, from, to, true);
		Voucher unchangedVoucher = new Voucher(
				"BONSAI10", "Giảm 10%", DiscountType.PERCENTAGE, 10L, 50_000L, 200_000L, from, to, true);

		BonsaiOrder order = sampleOrder(
				staff1.getId(),
				"staff1",
				PaymentMethodType.CASH,
				PaymentStatus.PAID,
				"cashReceived=500000;changeAmount=70000",
				null,
				OrderStatus.OPEN,
				500_000L,
				"BONSAI10",
				"BONSAI10|PERCENTAGE|10|50000|200000",
				70_000L,
				"Voucher BONSAI10 và ưu đãi ngưỡng");
		order.addChargeLine(BonsaiCurrencies.vnd(-50_000L), "Voucher BONSAI10");
		order.addChargeLine(BonsaiCurrencies.vnd(-20_000L), "Ưu đãi đơn từ 500.000 đ");
		ReflectionTestUtils.setField(order, "orderStatus", OrderStatus.COMPLETED);

		when(orderManagement.get(order.getId())).thenReturn(Optional.of(order));
		when(userAccountManagement.get(staff1.getId())).thenReturn(Optional.of(staff1));

		when(voucherRepository.findByCode("BONSAI10")).thenReturn(Optional.of(inactiveVoucher));
		OrderDetailView inactiveDetail = orderQueryService.getOrderDetail(order.getId().toString(), staff1);
		assertThat(inactiveDetail.voucherChangedOrInactive()).isTrue();
		assertThat(inactiveDetail.payableTotal()).isEqualTo(430_000L);
		assertThat(inactiveDetail.discountLines()).hasSize(2);
		assertThat(inactiveDetail.promotionFootnote())
				.isEqualTo("BONSAI10 giảm 10% cho đơn từ 200.000 đ, tối đa 50.000 đ.");

		when(voucherRepository.findByCode("BONSAI10")).thenReturn(Optional.of(modifiedVoucher));
		assertThat(orderQueryService.getOrderDetail(order.getId().toString(), staff1).voucherChangedOrInactive()).isTrue();

		when(voucherRepository.findByCode("BONSAI10")).thenReturn(Optional.of(unchangedVoucher));
		assertThat(orderQueryService.getOrderDetail(order.getId().toString(), staff1).voucherChangedOrInactive()).isFalse();
	}

	@ParameterizedTest
	@ValueSource(strings = { "4111111111114242", "777777******4242", "**** **** **** 4242", "4242" })
	void creditCardSnapshotMasksPanAndNeverExposesCvv(String card) {
		UserAccount customer1 = mockUser("customer1", Role.of("CUSTOMER"));
		BonsaiOrder order = sampleOrder(
				customer1.getId(),
				"customer1",
				PaymentMethodType.CREDIT_CARD,
				PaymentStatus.PAID,
				"cardNumber=" + card + ";holder=NGUYEN MINH AN;exp=08/29;cvv=987",
				null,
				OrderStatus.COMPLETED,
				430_000L,
				null,
				null,
				0L,
				null);

		when(orderManagement.get(order.getId())).thenReturn(Optional.of(order));
		when(userAccountManagement.get(customer1.getId())).thenReturn(Optional.of(customer1));

		OrderDetailView detail = orderQueryService.getOrderDetail(order.getId().toString(), customer1);
		assertThat(detail.paymentRows()).containsExactly(
				new OrderDetailView.PaymentDetailRow("Số thẻ", "**** **** **** 4242"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "****", "123", "123456******", "**** 4242,cvv=987", "invalid" })
	void invalidCardDetailsAreNeverRenderedVerbatim(String card) {
		assertThat(OrderPaymentSnapshotFormatter.maskCardNumber(card)).isEqualTo("**** **** **** ****");
	}

	@Test
	void qrPayLaterAndCanceledOrderContextMappedCorrectly() {
		UserAccount customer1 = mockUser("customer1", Role.of("CUSTOMER"));
		UserAccount manager = mockUser("manager", Role.of("MANAGER"));

		BonsaiOrder payLaterOrder = sampleOrder(
				customer1.getId(),
				"customer1",
				PaymentMethodType.PAY_LATER,
				PaymentStatus.DEFERRED,
				"termDays=14",
				LocalDate.of(2027, 1, 3),
				OrderStatus.COMPLETED,
				430_000L,
				null,
				null,
				0L,
				null);

		when(orderManagement.get(payLaterOrder.getId())).thenReturn(Optional.of(payLaterOrder));
		when(userAccountManagement.get(customer1.getId())).thenReturn(Optional.of(customer1));

		OrderDetailView payLaterDetail = orderQueryService.getOrderDetail(payLaterOrder.getId().toString(), customer1);
		assertThat(payLaterDetail.paymentMethodLabel()).isEqualTo("Mua trước trả sau");
		assertThat(payLaterDetail.paymentStatusLabel()).isEqualTo("Trả sau");
		assertThat(payLaterDetail.paymentRows())
				.extracting(OrderDetailView.PaymentDetailRow::label, OrderDetailView.PaymentDetailRow::value)
				.containsExactly(
						org.assertj.core.groups.Tuple.tuple("Kỳ hạn", "14 ngày"),
						org.assertj.core.groups.Tuple.tuple("Hạn thanh toán", "03/01/2027"));

		BonsaiOrder canceledQrOrder = sampleOrder(
				customer1.getId(),
				"customer1",
				PaymentMethodType.BANK_TRANSFER_QR,
				PaymentStatus.FAILED,
				"txCode=TX-QR-001;transferContent=BONSAI-TX-QR-001",
				null,
				OrderStatus.CANCELED,
				430_000L,
				null,
				null,
				0L,
				null);
		canceledQrOrder.recordCancelReason("Thanh toán QR mô phỏng thất bại.");

		when(orderManagement.get(canceledQrOrder.getId())).thenReturn(Optional.of(canceledQrOrder));

		OrderDetailView customerCanceled = orderQueryService.getOrderDetail(canceledQrOrder.getId().toString(), customer1);
		assertThat(customerCanceled.isCanceled()).isTrue();
		assertThat(customerCanceled.canReturnToCart()).isTrue();
		assertThat(customerCanceled.effectiveCancelReason()).isEqualTo("Thanh toán QR mô phỏng thất bại.");
		assertThat(customerCanceled.paymentRows())
				.extracting(OrderDetailView.PaymentDetailRow::label, OrderDetailView.PaymentDetailRow::value)
				.containsExactly(
						org.assertj.core.groups.Tuple.tuple("Mã giao dịch", "TX-QR-001"),
						org.assertj.core.groups.Tuple.tuple("Nội dung chuyển khoản", "BONSAI-TX-QR-001"));

		OrderDetailView managerCanceled = orderQueryService.getOrderDetail(canceledQrOrder.getId().toString(), manager);
		assertThat(managerCanceled.canReturnToCart()).isFalse();
	}

	private static UserAccount mockUser(String username, Role... roles) {
		UserAccount account = mock(UserAccount.class);
		UserAccountIdentifier id = UserAccountIdentifier.of(UUID.randomUUID().toString());
		Set<Role> roleSet = Set.of(roles);
		org.mockito.Mockito.lenient().when(account.getId()).thenReturn(id);
		org.mockito.Mockito.lenient().when(account.getUsername()).thenReturn(username);
		org.mockito.Mockito.lenient().when(account.hasRole(any(Role.class)))
				.thenAnswer(inv -> roleSet.contains(inv.getArgument(0)));
		return account;
	}

	private static BonsaiProduct sampleProduct(String code, String name, long priceVnd) {
		BonsaiProduct product = new BonsaiProduct(
				code,
				name,
				BonsaiCurrencies.vnd(priceVnd),
				ProductCategory.SOIL,
				SaleUnit.SACK,
				"Bao 5 lít",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.REPOTTING_SOIL),
				null,
				"Mô tả sản phẩm");
		ReflectionTestUtils.setField(product, "id", ProductIdentifier.of(UUID.randomUUID().toString()));
		return product;
	}

	private static BonsaiOrder sampleOrder(
			UserAccountIdentifier ownerId,
			String creatorUsername,
			PaymentMethodType methodType,
			PaymentStatus paymentStatus,
			String paymentDetailsSnapshot,
			LocalDate paymentDueDate,
			OrderStatus orderStatus,
			long subtotalAmount,
			String appliedVoucherCode,
			String appliedVoucherSnapshot,
			long totalDiscountAmount,
			String appliedDiscountsSummary) {
		BonsaiOrder order = new BonsaiOrder(
				UUID.randomUUID().toString(),
				ownerId,
				creatorUsername,
				new BonsaiPaymentMethod(methodType, methodType.getDisplayName(), "Tóm tắt an toàn"),
				paymentStatus,
				UUID.randomUUID().toString(),
				paymentDetailsSnapshot,
				paymentDueDate,
				subtotalAmount,
				appliedVoucherCode,
				appliedVoucherSnapshot,
				totalDiscountAmount,
				appliedDiscountsSummary);
		ReflectionTestUtils.setField(order, "orderStatus", orderStatus);
		ReflectionTestUtils.setField(order, "dateCreated", LocalDateTime.of(2026, 12, 21, 10, 15, 23));
		return order;
	}

}
