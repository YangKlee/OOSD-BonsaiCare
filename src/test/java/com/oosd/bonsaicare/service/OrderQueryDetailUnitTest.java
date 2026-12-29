package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
import com.oosd.bonsaicare.model.LegacyPaymentMethod;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.VoucherRepository;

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
	void constructorRejectsNullDependencies() {
		assertThatThrownBy(() -> new OrderQueryService(null, bonsaiCatalog, voucherRepository, userAccountManagement))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new OrderQueryService(orderManagement, null, voucherRepository, userAccountManagement))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new OrderQueryService(orderManagement, bonsaiCatalog, null, userAccountManagement))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> new OrderQueryService(orderManagement, bonsaiCatalog, voucherRepository, null))
				.isInstanceOf(NullPointerException.class);
	}

	@Test
	void managerAndManagerStaffCanViewAnyOrderReadOnly() {
		UserAccount staffOwner = mockUser("staff1", Role.of("STAFF"));
		UserAccount manager = mockUser("manager", Role.of("MANAGER"));
		UserAccount owner = mockUser("owner", Role.of("MANAGER"), Role.of("STAFF"));

		BonsaiProduct activeProduct = sampleProduct("DT-01", "Đất Akadama hạt trung", 90_000L);
		BonsaiOrder order = sampleOrder(staffOwner, PaymentMethodType.CASH, PaymentStatus.PAID,
				"cashReceived=250000;changeAmount=70000", OrderStatus.COMPLETED, 180_000L,
				" Nguyễn Minh An ", " 0901234567 ");
		order.addItemSnapshot(OrderItemSnapshot.fromProduct(activeProduct, 2));

		OrderIdentifier orderId = order.getId();
		when(orderManagement.get(orderId)).thenReturn(Optional.of(order));
		when(bonsaiCatalog.findById(activeProduct.getId())).thenReturn(Optional.of(activeProduct));
		when(userAccountManagement.get(staffOwner.getId())).thenReturn(Optional.of(staffOwner));

		OrderDetailView managerDetail = orderQueryService.getOrderDetail(orderId.toString(), manager);
		assertThat(managerDetail.managerView()).isTrue();
		assertThat(managerDetail.canReturnToCart()).isFalse();
		assertThat(managerDetail.creatorDisplay()).isEqualTo("staff1 · Nhân viên");
		assertThat(managerDetail.customerName()).isEqualTo("Nguyễn Minh An");
		assertThat(managerDetail.customerPhone()).isEqualTo("0901234567");
		assertThat(managerDetail.paymentMethodLabel()).isEqualTo("Tiền mặt tại quầy");
		assertThat(managerDetail.paymentStatusLabel()).isEqualTo("Đã thanh toán");
		assertThat(managerDetail.paymentRows())
				.extracting(OrderDetailView.PaymentDetailRow::label, OrderDetailView.PaymentDetailRow::value)
				.containsExactly(
						org.assertj.core.groups.Tuple.tuple("Tiền khách đưa", "250.000 đ"),
						org.assertj.core.groups.Tuple.tuple("Tiền thối lại", "70.000 đ"));

		OrderDetailView ownerDetail = orderQueryService.getOrderDetail(orderId.toString(), owner);
		assertThat(ownerDetail.managerView()).isTrue();
		assertThat(ownerDetail.orderCode()).isEqualTo(order.getOrderCode());

		verify(orderManagement, never()).save(any());
		verify(bonsaiCatalog, never()).save(any());
		verify(voucherRepository, never()).save(any());
	}

	@Test
	void staffCannotViewAnotherStaffOrderAndAnonymousUserIsDenied() {
		UserAccount staff1 = mockUser("staff1", Role.of("STAFF"));
		UserAccount staff2 = mockUser("staff2", Role.of("STAFF"));
		BonsaiOrder staff2Order = sampleCashOrder(staff2, "Nguyễn Bình", "0912345678");
		when(orderManagement.get(staff2Order.getId())).thenReturn(Optional.of(staff2Order));

		assertThatThrownBy(() -> orderQueryService.getOrderDetail(staff2Order.getId().toString(), staff1))
				.isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("không có quyền");

		assertThatThrownBy(() -> orderQueryService.getOrderDetail(staff2Order.getId().toString(), null))
				.isInstanceOf(AccessDeniedException.class);
		verifyNoInteractions(bonsaiCatalog, userAccountManagement, voucherRepository);
	}

	@Test
	void creatorWithoutAnInternalRoleCannotReadOrder() {
		UserAccount formerStaff = mockUser("staff2");
		BonsaiOrder order = sampleCashOrder(formerStaff, null, null);
		when(orderManagement.get(order.getId())).thenReturn(Optional.of(order));

		assertThatThrownBy(() -> orderQueryService.getOrderDetail(order.getId().toString(), formerStaff))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void guestDetailsAreIndependentlyOptional() {
		UserAccount staff = mockUser("staff1", Role.of("STAFF"));
		BonsaiOrder withName = sampleCashOrder(staff, "A".repeat(100), "  ");
		assertThat(withName.getCustomerName()).hasSize(100);
		assertThat(withName.getCustomerPhone()).isNull();

		BonsaiOrder withPhone = sampleCashOrder(staff, "  ", "01234567890");
		assertThat(withPhone.getCustomerName()).isNull();
		assertThat(withPhone.getCustomerPhone()).isEqualTo("01234567890");
	}

	@Test
	void guestNameLongerThanOneHundredCharactersIsRejected() {
		UserAccount staff = mockUser("staff1", Role.of("STAFF"));
		assertThatThrownBy(() -> sampleCashOrder(staff, "A".repeat(101), null))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("Tên người mua");
	}

	@ParameterizedTest
	@ValueSource(strings = { "090123456", "090123456789", "0901234567890123", "1901234567", "090123456a" })
	void invalidGuestPhoneIsRejected(String phone) {
		UserAccount staff = mockUser("staff1", Role.of("STAFF"));
		assertThatThrownBy(() -> sampleCashOrder(staff, null, phone))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("Số điện thoại người mua");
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
		UserAccount staff1 = mockUser("staff1", Role.of("STAFF"));
		BonsaiProduct product = sampleProduct("PB-01", "Phân bón cũ", 120_000L);
		OrderItemSnapshot snapshot = OrderItemSnapshot.fromProduct(product, 2);

		product.setName("Phân bón đã đổi tên");
		product.setPrice(BonsaiCurrencies.vnd(190_000L));
		product.discontinue();

		BonsaiOrder order = sampleOrder(staff1, PaymentMethodType.CASH, PaymentStatus.PAID,
				"cashReceived=250000;changeAmount=10000", OrderStatus.COMPLETED, 240_000L, null, null);
		order.addItemSnapshot(snapshot);

		when(orderManagement.get(order.getId())).thenReturn(Optional.of(order));
		when(bonsaiCatalog.findById(product.getId())).thenReturn(Optional.of(product));
		when(userAccountManagement.get(staff1.getId())).thenReturn(Optional.of(staff1));

		OrderDetailView detail = orderQueryService.getOrderDetail(order.getId().toString(), staff1);

		assertThat(detail.items()).hasSize(1);
		OrderDetailView.LineItem item = detail.items().getFirst();
		assertThat(item.productName()).isEqualTo("Phân bón cũ");
		assertThat(item.unitPriceAtSale()).isEqualTo(120_000L);
		assertThat(item.lineTotal()).isEqualTo(240_000L);
		assertThat(item.discontinued()).isTrue();
		assertThat(detail.canReturnToCart()).isFalse();
		assertThat(detail.customerName()).isNull();
		assertThat(detail.customerPhone()).isNull();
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

		BonsaiOrder order = new BonsaiOrder(
				null, staff1.getId(), staff1.getUsername(), null, null,
				new BonsaiPaymentMethod(PaymentMethodType.CASH, "Tiền mặt tại quầy", "CASH"),
				PaymentStatus.PAID, UUID.randomUUID().toString(),
				"cashReceived=500000;changeAmount=70000",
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
		UserAccount staff1 = mockUser("staff1", Role.of("STAFF"));
		BonsaiOrder order = sampleOrder(staff1, PaymentMethodType.CREDIT_CARD, PaymentStatus.PAID,
				"cardNumber=" + card + ";holder=NGUYEN MINH AN;exp=08/29;cvv=987",
				OrderStatus.COMPLETED, 430_000L, null, null);

		when(orderManagement.get(order.getId())).thenReturn(Optional.of(order));
		when(userAccountManagement.get(staff1.getId())).thenReturn(Optional.of(staff1));

		OrderDetailView detail = orderQueryService.getOrderDetail(order.getId().toString(), staff1);
		assertThat(detail.paymentRows()).containsExactly(
				new OrderDetailView.PaymentDetailRow("Số thẻ", "**** **** **** 4242"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "****", "123", "123456******", "**** 4242,cvv=987", "invalid" })
	void invalidCardDetailsAreNeverRenderedVerbatim(String card) {
		assertThat(OrderPaymentSnapshotFormatter.maskCardNumber(card)).isEqualTo("**** **** **** ****");
	}

	@Test
	void onlyStaffWhoCreatedCanceledQrOrderCanReturnToCart() {
		UserAccount staff1 = mockUser("staff1", Role.of("STAFF"));
		UserAccount manager = mockUser("manager", Role.of("MANAGER"));
		UserAccount owner = mockUser("owner", Role.of("MANAGER"), Role.of("STAFF"));
		BonsaiOrder canceledQrOrder = sampleOrder(staff1, PaymentMethodType.BANK_TRANSFER_QR, PaymentStatus.FAILED,
				"txCode=TX-QR-001;transferContent=BONSAI-TX-QR-001", OrderStatus.CANCELED, 430_000L,
				null, null);
		canceledQrOrder.recordCancelReason("Thanh toán QR mô phỏng thất bại.");
		when(userAccountManagement.get(staff1.getId())).thenReturn(Optional.of(staff1));
		when(orderManagement.get(canceledQrOrder.getId())).thenReturn(Optional.of(canceledQrOrder));

		OrderDetailView staffCanceled = orderQueryService.getOrderDetail(canceledQrOrder.getId().toString(), staff1);
		assertThat(staffCanceled.isCanceled()).isTrue();
		assertThat(staffCanceled.paymentStatusLabel()).isEqualTo("Thất bại");
		assertThat(staffCanceled.canReturnToCart()).isTrue();
		assertThat(staffCanceled.effectiveCancelReason()).isEqualTo("Thanh toán QR mô phỏng thất bại.");
		assertThat(staffCanceled.paymentRows())
				.extracting(OrderDetailView.PaymentDetailRow::label, OrderDetailView.PaymentDetailRow::value)
				.containsExactly(
						org.assertj.core.groups.Tuple.tuple("Mã giao dịch", "TX-QR-001"),
						org.assertj.core.groups.Tuple.tuple("Nội dung chuyển khoản", "BONSAI-TX-QR-001"));

		OrderDetailView managerCanceled = orderQueryService.getOrderDetail(canceledQrOrder.getId().toString(), manager);
		assertThat(managerCanceled.canReturnToCart()).isFalse();
		assertThat(orderQueryService.getOrderDetail(canceledQrOrder.getId().toString(), owner).canReturnToCart()).isFalse();
	}

	@Test
	void managerViewsLegacyCodOrderWithMaskedPhoneAndCustomerRole() {
		UserAccount customer1 = mockUser("customer1", Role.of("CUSTOMER"));
		UserAccount manager = mockUser("manager", Role.of("MANAGER"));
		BonsaiOrder codOrder = sampleLegacyOrder(
				customer1,
				"COD",
				"Thanh toán khi nhận hàng (COD)",
				"Nguyễn Minh An | 09•• ••• 678",
				"PENDING_COD",
				"recipientName=Nguyễn Minh An;recipientPhone=0912345678;shippingAddress=12 Đường Mai, TP. HCM",
				OrderStatus.COMPLETED);

		when(orderManagement.get(codOrder.getId())).thenReturn(Optional.of(codOrder));
		when(userAccountManagement.get(customer1.getId())).thenReturn(Optional.of(customer1));

		OrderDetailView detail = orderQueryService.getOrderDetail(codOrder.getId().toString(), manager);
		assertThat(detail.managerView()).isTrue();
		assertThat(detail.canReturnToCart()).isFalse();
		assertThat(detail.paymentMethodType()).isNull();
		assertThat(detail.paymentStatus()).isNull();
		assertThat(detail.paymentMethodLabel()).isEqualTo("Thanh toán khi nhận hàng");
		assertThat(detail.paymentStatusLabel()).isEqualTo("Chờ thu hộ");
		assertThat(detail.creatorDisplay()).isEqualTo("customer1 · Khách hàng");
		assertThat(detail.paymentRows())
				.extracting(OrderDetailView.PaymentDetailRow::label, OrderDetailView.PaymentDetailRow::value)
				.containsExactly(
						org.assertj.core.groups.Tuple.tuple("Người nhận", "Nguyễn Minh An · 09•• ••• 678"),
						org.assertj.core.groups.Tuple.tuple("Địa chỉ", "12 Đường Mai, TP. HCM"));
	}

	@Test
	void managerViewsLegacyPayLaterOrderWithFormattedDueDateAndFallbackCreatorRole() {
		UserAccount customer1 = mockUser("customer1", Role.of("CUSTOMER"));
		UserAccount owner = mockUser("owner", Role.of("MANAGER"), Role.of("STAFF"));
		BonsaiOrder payLaterOrder = sampleLegacyOrder(
				customer1,
				"PAY_LATER",
				"Mua trước trả sau",
				"Kỳ hạn 14 ngày",
				"DEFERRED",
				"termDays=14;dueDate=2027-01-03",
				OrderStatus.COMPLETED);

		when(orderManagement.get(payLaterOrder.getId())).thenReturn(Optional.of(payLaterOrder));
		when(userAccountManagement.get(customer1.getId())).thenReturn(Optional.empty());

		OrderDetailView detail = orderQueryService.getOrderDetail(payLaterOrder.getId().toString(), owner);
		assertThat(detail.managerView()).isTrue();
		assertThat(detail.paymentMethodType()).isNull();
		assertThat(detail.paymentStatus()).isNull();
		assertThat(detail.paymentMethodLabel()).isEqualTo("Mua trước trả sau");
		assertThat(detail.paymentStatusLabel()).isEqualTo("Trả sau");
		assertThat(detail.creatorDisplay()).isEqualTo("customer1 · Khách hàng");
		assertThat(detail.paymentRows())
				.extracting(OrderDetailView.PaymentDetailRow::label, OrderDetailView.PaymentDetailRow::value)
				.containsExactly(
						org.assertj.core.groups.Tuple.tuple("Kỳ hạn", "14 ngày"),
						org.assertj.core.groups.Tuple.tuple("Hạn thanh toán", "03/01/2027"));
	}

	@Test
	void legacyCanceledCodOrderIsReadableByManagerOnly() {
		UserAccount customer1 = mockUser("customer1", Role.of("CUSTOMER"));
		UserAccount staff1 = mockUser("staff1", Role.of("STAFF"));
		UserAccount manager = mockUser("manager", Role.of("MANAGER"));
		BonsaiOrder canceledCodOrder = sampleLegacyOrder(
				customer1,
				"COD",
				"Thanh toán khi nhận hàng (COD)",
				"Thanh toán thất bại",
				"FAILED",
				"recipientName=Nguyễn Minh An;recipientPhone=0912345678;shippingAddress=12 Đường Mai, TP. HCM",
				OrderStatus.CANCELED);

		when(orderManagement.get(canceledCodOrder.getId())).thenReturn(Optional.of(canceledCodOrder));
		when(userAccountManagement.get(customer1.getId())).thenReturn(Optional.of(customer1));

		OrderDetailView managerDetail = orderQueryService.getOrderDetail(canceledCodOrder.getId().toString(), manager);
		assertThat(managerDetail.isCanceled()).isTrue();
		assertThat(managerDetail.paymentMethodType()).isNull();
		assertThat(managerDetail.paymentStatus()).isEqualTo(PaymentStatus.FAILED);
		assertThat(managerDetail.paymentMethodLabel()).isEqualTo("Thanh toán khi nhận hàng");
		assertThat(managerDetail.paymentStatusLabel()).isEqualTo("Thất bại");
		assertThat(managerDetail.canReturnToCart()).isFalse();

		assertThatThrownBy(() -> orderQueryService.getOrderDetail(canceledCodOrder.getId().toString(), staff1))
				.isInstanceOf(AccessDeniedException.class);
		assertThatThrownBy(() -> orderQueryService.getOrderDetail(canceledCodOrder.getId().toString(), customer1))
				.isInstanceOf(AccessDeniedException.class);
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

	private static BonsaiOrder sampleCashOrder(UserAccount creator, String customerName, String customerPhone) {
		return sampleOrder(creator, PaymentMethodType.CASH, PaymentStatus.PAID,
				"cashReceived=200000;changeAmount=20000", OrderStatus.COMPLETED, 180_000L,
				customerName, customerPhone);
	}

	private static BonsaiOrder sampleOrder(
			UserAccount creator,
			PaymentMethodType methodType,
			PaymentStatus paymentStatus,
			String paymentDetailsSnapshot,
			OrderStatus orderStatus,
			long subtotalAmount,
			String customerName,
			String customerPhone) {
		BonsaiOrder order = new BonsaiOrder(
				null, creator.getId(), creator.getUsername(), customerName, customerPhone,
				new BonsaiPaymentMethod(methodType, methodType.getDisplayName(), "Tóm tắt an toàn"),
				paymentStatus, UUID.randomUUID().toString(), paymentDetailsSnapshot,
				subtotalAmount, null, null, 0L, null);
		ReflectionTestUtils.setField(order, "orderStatus", orderStatus);
		ReflectionTestUtils.setField(order, "dateCreated", LocalDateTime.of(2026, 12, 21, 10, 15, 23));
		return order;
	}

	private static BonsaiOrder sampleLegacyOrder(
			UserAccount creator,
			String legacyMethodCode,
			String description,
			String maskedSummary,
			String legacyPaymentStatusCode,
			String paymentDetailsSnapshot,
			OrderStatus orderStatus) {
		BonsaiOrder order = sampleOrder(
				creator,
				PaymentMethodType.CASH,
				PaymentStatus.PAID,
				paymentDetailsSnapshot,
				orderStatus,
				430_000L,
				null,
				null);
		order.setPaymentMethod(new LegacyPaymentMethod(legacyMethodCode, description, maskedSummary));
		ReflectionTestUtils.setField(order, "paymentMethodTypeCode", legacyMethodCode);
		ReflectionTestUtils.setField(order, "paymentStatusCode", legacyPaymentStatusCode);
		return order;
	}

}
