package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccount.UserAccountIdentifier;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.util.Streamable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import com.oosd.bonsaicare.dto.OrderSummaryView;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.VoucherRepository;

/**
 * Kiểm thử đơn vị cho {@link OrderQueryService#findOrders} bao gồm kiểm soát phạm vi vai trò {@code A-07},
 * lọc trạng thái, tìm kiếm từ khóa, sắp xếp, phân trang và ánh xạ {@link OrderSummaryView}
 * (US-13, TASK-91, FR-12.1, FR-12.2, A-07).
 */
@ExtendWith(MockitoExtension.class)
class OrderQueryListUnitTest {

	private static final Role ROLE_MANAGER = Role.of("MANAGER");
	private static final Role ROLE_STAFF = Role.of("STAFF");
	private static final Role ROLE_CUSTOMER = Role.of("CUSTOMER");
	private static final LocalDateTime BASE_TIME = LocalDateTime.of(2026, 12, 20, 9, 0, 0);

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
	void anonymousUserIsDeniedWithoutTouchingDependencies() {
		assertThatThrownBy(() -> orderQueryService.findOrders(null, null, null, null))
				.isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("đăng nhập");

		verifyNoInteractions(orderManagement, bonsaiCatalog, voucherRepository, userAccountManagement);
	}

	@Test
	void userWithoutInternalRoleOrLegacyCustomerIsDenied() {
		UserAccount noRoleUser = mockUser("noRole");
		UserAccount legacyCustomer = mockUser("customer1", ROLE_CUSTOMER);

		assertThatThrownBy(() -> orderQueryService.findOrders(noRoleUser, null, null, null))
				.isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("không có quyền");

		assertThatThrownBy(() -> orderQueryService.findOrders(legacyCustomer, null, null, null))
				.isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("không có quyền");

		verifyNoInteractions(orderManagement, bonsaiCatalog, voucherRepository, userAccountManagement);
	}

	@Test
	void managerAndManagerStaffWithoutFiltersQueryFindAllAndNeverFindBy() {
		UserAccount staff1 = mockUser("staff1", ROLE_STAFF);
		UserAccount manager = mockUser("manager", ROLE_MANAGER);
		UserAccount owner = mockUser("owner", ROLE_MANAGER, ROLE_STAFF);

		BonsaiOrder order = sampleOrder(staff1, "ORD-MGR-001", OrderStatus.COMPLETED, BASE_TIME);
		when(orderManagement.findAll(any(Pageable.class)))
				.thenAnswer(inv -> new PageImpl<>(List.of(order), inv.getArgument(0), 1L));

		Page<OrderSummaryView> managerPage = orderQueryService.findOrders(manager, null, null, null);
		assertThat(managerPage.getContent()).hasSize(1);
		assertThat(managerPage.getContent().getFirst().orderCode()).isEqualTo("ORD-MGR-001");
		assertThat(managerPage.getTotalElements()).isEqualTo(1L);

		Page<OrderSummaryView> ownerPage = orderQueryService.findOrders(owner, null, null, null);
		assertThat(ownerPage.getContent()).hasSize(1);
		assertThat(ownerPage.getContent().getFirst().orderCode()).isEqualTo("ORD-MGR-001");
		assertThat(ownerPage.getTotalElements()).isEqualTo(1L);

		verify(orderManagement, times(2)).findAll(any(Pageable.class));
		verify(orderManagement, never()).findBy(any(OrderStatus.class));
		verify(orderManagement, never()).findBy(any(UserAccount.class));
		verify(orderManagement, never()).save(any());
		verifyNoInteractions(bonsaiCatalog, voucherRepository, userAccountManagement);
	}

	@Test
	void managerWithoutFiltersReturnsEmptyPageWhenFindAllReturnsNull() {
		UserAccount manager = mockUser("manager", ROLE_MANAGER);
		when(orderManagement.findAll(any(Pageable.class))).thenReturn(null);

		Page<OrderSummaryView> result = orderQueryService.findOrders(manager, null, null, null);

		assertThat(result).isNotNull();
		assertThat(result.getContent()).isEmpty();
		assertThat(result.getTotalElements()).isZero();
		assertThat(result.getSize()).isEqualTo(20);
		assertThat(result.getNumber()).isZero();
		verify(orderManagement).findAll(any(Pageable.class));
		verify(orderManagement, never()).findBy(any(OrderStatus.class));
		verify(orderManagement, never()).findBy(any(UserAccount.class));
		verifyNoInteractions(bonsaiCatalog, voucherRepository, userAccountManagement);
	}

	@Test
	void pureStaffAlwaysQueriesByCurrentUserAndExcludesIntermediateStatuses() {
		UserAccount staff1 = mockUser("staff1", ROLE_STAFF);
		BonsaiOrder completed = sampleOrder(staff1, "ORD-STF-001", OrderStatus.COMPLETED, BASE_TIME.plusMinutes(2));
		BonsaiOrder canceled = sampleOrder(
				staff1,
				"ORD-STF-002",
				OrderStatus.CANCELED,
				PaymentMethodType.BANK_TRANSFER_QR,
				PaymentStatus.FAILED,
				200_000L,
				0L,
				BASE_TIME.plusMinutes(1),
				null,
				"Thanh toán QR mô phỏng thất bại");
		BonsaiOrder open = sampleOrder(staff1, "ORD-STF-003", OrderStatus.OPEN, BASE_TIME.plusMinutes(3));
		BonsaiOrder paid = sampleOrder(staff1, "ORD-STF-004", OrderStatus.PAID, BASE_TIME.plusMinutes(4));

		when(orderManagement.findBy(staff1)).thenReturn(Streamable.of(completed, canceled, open, paid));

		Page<OrderSummaryView> result = orderQueryService.findOrders(staff1, null, null, null);

		assertThat(result.getTotalElements()).isEqualTo(2L);
		assertThat(result.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly("ORD-STF-001", "ORD-STF-002");

		verify(orderManagement, times(1)).findBy(staff1);
		verify(orderManagement, never()).findAll(any(Pageable.class));
		verify(orderManagement, never()).findBy(any(OrderStatus.class));
		verify(orderManagement, never()).save(any());
		verifyNoInteractions(bonsaiCatalog, voucherRepository, userAccountManagement);
	}

	@Test
	void managerAndManagerStaffFilterByNormalizedStatusCallsFindByStatusWithoutFindAll() {
		UserAccount staff1 = mockUser("staff1", ROLE_STAFF);
		UserAccount manager = mockUser("manager", ROLE_MANAGER);
		UserAccount owner = mockUser("owner", ROLE_MANAGER, ROLE_STAFF);

		BonsaiOrder completed = sampleOrder(staff1, "ORD-CMP-001", OrderStatus.COMPLETED, BASE_TIME.plusMinutes(2));
		BonsaiOrder canceled = sampleOrder(staff1, "ORD-CAN-001", OrderStatus.CANCELED, BASE_TIME.plusMinutes(1));

		when(orderManagement.findBy(OrderStatus.COMPLETED)).thenReturn(Streamable.of(completed, canceled));
		when(orderManagement.findBy(OrderStatus.CANCELED)).thenReturn(Streamable.of(canceled, completed));

		Page<OrderSummaryView> completedPage = orderQueryService.findOrders(manager, "  completed  ", null, null);
		assertThat(completedPage.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly("ORD-CMP-001");

		Page<OrderSummaryView> canceledPage = orderQueryService.findOrders(owner, "canceled", null, null);
		assertThat(canceledPage.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly("ORD-CAN-001");

		verify(orderManagement).findBy(OrderStatus.COMPLETED);
		verify(orderManagement).findBy(OrderStatus.CANCELED);
		verify(orderManagement, never()).findAll(any(Pageable.class));
		verify(orderManagement, never()).findBy(any(UserAccount.class));
		verifyNoInteractions(bonsaiCatalog, voucherRepository, userAccountManagement);
	}

	@Test
	void managerKeywordSearchWithoutStatusMergesCompletedAndCanceledWithDeduplication() {
		UserAccount staff2 = mockUser("staff2", ROLE_STAFF);
		UserAccount bonsaiStaff = mockUser("bonsai_staff", ROLE_STAFF);
		UserAccount manager = mockUser("manager", ROLE_MANAGER);

		String sharedOrderId = "11111111-1111-1111-1111-111111111111";
		BonsaiOrder completedByCode = withOrderId(
				sampleOrder(staff2, "BONSAI-001", OrderStatus.COMPLETED, BASE_TIME.plusMinutes(3)),
				sharedOrderId);
		BonsaiOrder canceledWithDuplicateId = withOrderId(
				sampleOrder(bonsaiStaff, "ORD-DUP-002", OrderStatus.CANCELED, BASE_TIME.plusMinutes(4)),
				sharedOrderId);
		BonsaiOrder canceledByCreator = sampleOrder(
				bonsaiStaff, "ORD-999", OrderStatus.CANCELED, BASE_TIME.plusMinutes(2));
		BonsaiOrder openOrderWrongStatus = sampleOrder(
				staff2, "BONSAI-OPEN", OrderStatus.OPEN, BASE_TIME.plusMinutes(5));
		BonsaiOrder nonMatching = sampleOrder(
				staff2, "ORD-OTHER", OrderStatus.COMPLETED, BASE_TIME.plusMinutes(1));

		when(orderManagement.findBy(OrderStatus.COMPLETED))
				.thenReturn(Streamable.of(completedByCode, completedByCode, openOrderWrongStatus, nonMatching));
		when(orderManagement.findBy(OrderStatus.CANCELED))
				.thenReturn(Streamable.of(canceledWithDuplicateId, canceledByCreator));

		Page<OrderSummaryView> result = orderQueryService.findOrders(manager, null, "  BoNsAi  ", null);

		assertThat(result.getTotalElements()).isEqualTo(2L);
		assertThat(result.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly("BONSAI-001", "ORD-999");

		verify(orderManagement).findBy(OrderStatus.COMPLETED);
		verify(orderManagement).findBy(OrderStatus.CANCELED);
		verify(orderManagement, never()).findAll(any(Pageable.class));
		verify(orderManagement, never()).findBy(any(UserAccount.class));
		verifyNoInteractions(bonsaiCatalog, voucherRepository, userAccountManagement);
	}

	@Test
	void managerCombinesStatusFilterAndCreatorKeywordCaseInsensitive() {
		UserAccount staff1 = mockUser("staff1", ROLE_STAFF);
		UserAccount staff2 = mockUser("staff2", ROLE_STAFF);
		UserAccount manager = mockUser("manager", ROLE_MANAGER);

		BonsaiOrder staff1Completed = sampleOrder(staff1, "ORD-001", OrderStatus.COMPLETED, BASE_TIME);
		BonsaiOrder staff2Completed = sampleOrder(staff2, "ORD-002", OrderStatus.COMPLETED, BASE_TIME.plusMinutes(1));

		when(orderManagement.findBy(OrderStatus.COMPLETED))
				.thenReturn(Streamable.of(staff1Completed, staff2Completed));

		Page<OrderSummaryView> result = orderQueryService.findOrders(manager, "COMPLETED", "  StAfF1  ", null);

		assertThat(result.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly("ORD-001");

		verify(orderManagement).findBy(OrderStatus.COMPLETED);
		verify(orderManagement, never()).findBy(OrderStatus.CANCELED);
		verify(orderManagement, never()).findAll(any(Pageable.class));
		verifyNoInteractions(bonsaiCatalog, voucherRepository, userAccountManagement);
	}

	@Test
	void pureStaffFiltersByStatusAndMatchesKeywordOnlyByOrderCodeNotCreatorUsername() {
		UserAccount staff1 = mockUser("staff1", ROLE_STAFF);
		BonsaiOrder completedMatch = sampleOrder(staff1, "ORD-BONSAI-01", OrderStatus.COMPLETED, BASE_TIME.plusMinutes(2));
		BonsaiOrder canceledMatch = sampleOrder(staff1, "ORD-BONSAI-02", OrderStatus.CANCELED, BASE_TIME.plusMinutes(1));
		BonsaiOrder completedOther = sampleOrder(staff1, "ORD-OTHER-03", OrderStatus.COMPLETED, BASE_TIME);

		when(orderManagement.findBy(staff1))
				.thenReturn(Streamable.of(completedMatch, canceledMatch, completedOther));

		Page<OrderSummaryView> filtered = orderQueryService.findOrders(staff1, "COMPLETED", "  bonsai  ", null);
		assertThat(filtered.getTotalElements()).isEqualTo(1L);
		assertThat(filtered.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly("ORD-BONSAI-01");

		Page<OrderSummaryView> searchByCreator = orderQueryService.findOrders(staff1, null, "staff1", null);
		assertThat(searchByCreator.getContent()).isEmpty();
		assertThat(searchByCreator.getTotalElements()).isZero();

		verify(orderManagement, times(2)).findBy(staff1);
		verify(orderManagement, never()).findAll(any(Pageable.class));
		verify(orderManagement, never()).findBy(any(OrderStatus.class));
		verifyNoInteractions(bonsaiCatalog, voucherRepository, userAccountManagement);
	}

	@ParameterizedTest
	@ValueSource(strings = { "INVALID", "OPEN", "PAID", "   ", "unknown" })
	void invalidOrUnsupportedStatusValuesAreIgnoredSafelyForManagerAndStaff(String rawStatus) {
		UserAccount manager = mockUser("manager", ROLE_MANAGER);
		UserAccount staff1 = mockUser("staff1", ROLE_STAFF);

		BonsaiOrder completed = sampleOrder(staff1, "ORD-001", OrderStatus.COMPLETED, BASE_TIME.plusMinutes(2));
		BonsaiOrder canceled = sampleOrder(staff1, "ORD-002", OrderStatus.CANCELED, BASE_TIME.plusMinutes(1));
		BonsaiOrder open = sampleOrder(staff1, "ORD-003", OrderStatus.OPEN, BASE_TIME.plusMinutes(3));
		BonsaiOrder paid = sampleOrder(staff1, "ORD-004", OrderStatus.PAID, BASE_TIME.plusMinutes(4));

		when(orderManagement.findAll(any(Pageable.class)))
				.thenAnswer(inv -> new PageImpl<>(List.of(completed), inv.getArgument(0), 1L));
		when(orderManagement.findBy(OrderStatus.COMPLETED)).thenReturn(Streamable.of(completed));
		when(orderManagement.findBy(OrderStatus.CANCELED)).thenReturn(Streamable.of(canceled));
		when(orderManagement.findBy(staff1)).thenReturn(Streamable.of(completed, canceled, open, paid));

		Page<OrderSummaryView> managerNoKeyword = orderQueryService.findOrders(manager, rawStatus, null, null);
		assertThat(managerNoKeyword.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly("ORD-001");

		Page<OrderSummaryView> managerWithKeyword = orderQueryService.findOrders(manager, rawStatus, "ORD", null);
		assertThat(managerWithKeyword.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly("ORD-001", "ORD-002");

		Page<OrderSummaryView> staffResult = orderQueryService.findOrders(staff1, rawStatus, null, null);
		assertThat(staffResult.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly("ORD-001", "ORD-002");

		verify(orderManagement).findAll(any(Pageable.class));
		verify(orderManagement).findBy(OrderStatus.COMPLETED);
		verify(orderManagement).findBy(OrderStatus.CANCELED);
		verify(orderManagement).findBy(staff1);
		verifyNoInteractions(bonsaiCatalog, voucherRepository, userAccountManagement);
	}

	@Test
	void nullStreamableOrNullElementsFromOrderManagementHandledSafelyWithoutNpe() {
		UserAccount manager = mockUser("manager", ROLE_MANAGER);
		UserAccount staff1 = mockUser("staff1", ROLE_STAFF);

		BonsaiOrder validStaffOrder = sampleOrder(staff1, "ORD-STF-VALID", OrderStatus.COMPLETED, BASE_TIME);
		BonsaiOrder validCanceledOrder = sampleOrder(staff1, "ORD-CAN-VALID", OrderStatus.CANCELED, BASE_TIME);

		when(orderManagement.findBy(staff1))
				.thenReturn(null, Streamable.of(Arrays.asList(validStaffOrder, null)));
		when(orderManagement.findBy(OrderStatus.COMPLETED)).thenReturn(null);
		when(orderManagement.findBy(OrderStatus.CANCELED))
				.thenReturn(Streamable.of(Arrays.asList(null, validCanceledOrder)));

		Page<OrderSummaryView> staffNullStream = orderQueryService.findOrders(staff1, null, null, null);
		assertThat(staffNullStream.getContent()).isEmpty();
		assertThat(staffNullStream.getTotalElements()).isZero();

		Page<OrderSummaryView> staffWithNullElement = orderQueryService.findOrders(staff1, null, null, null);
		assertThat(staffWithNullElement.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly("ORD-STF-VALID");

		Page<OrderSummaryView> managerNullStatus = orderQueryService.findOrders(manager, "COMPLETED", null, null);
		assertThat(managerNullStatus.getContent()).isEmpty();
		assertThat(managerNullStatus.getTotalElements()).isZero();

		Page<OrderSummaryView> managerKeywordWithNulls = orderQueryService.findOrders(manager, null, "ORD", null);
		assertThat(managerKeywordWithNulls.getContent())
				.extracting(OrderSummaryView::orderCode)
				.containsExactly("ORD-CAN-VALID");

		verifyNoInteractions(bonsaiCatalog, voucherRepository, userAccountManagement);
	}

	private static UserAccount mockUser(String username, Role... roles) {
		UserAccount account = mock(UserAccount.class);
		UserAccountIdentifier id = UserAccountIdentifier.of(UUID.randomUUID().toString());
		Set<Role> roleSet = Set.of(roles);
		lenient().when(account.getId()).thenReturn(id);
		lenient().when(account.getUsername()).thenReturn(username);
		lenient().when(account.hasRole(any(Role.class)))
				.thenAnswer(inv -> roleSet.contains(inv.getArgument(0)));
		return account;
	}

	private static BonsaiOrder sampleOrder(
			UserAccount creator,
			String orderCode,
			OrderStatus orderStatus,
			LocalDateTime dateCreated) {
		return sampleOrder(
				creator,
				orderCode,
				orderStatus,
				PaymentMethodType.CASH,
				PaymentStatus.PAID,
				180_000L,
				0L,
				dateCreated,
				null,
				null);
	}

	private static BonsaiOrder sampleOrder(
			UserAccount creator,
			String orderCode,
			OrderStatus orderStatus,
			PaymentMethodType paymentMethodType,
			PaymentStatus paymentStatus,
			long subtotalAmount,
			long totalDiscountAmount,
			LocalDateTime dateCreated,
			LocalDateTime completedAt,
			String cancelReason) {
		BonsaiOrder order = new BonsaiOrder(
				orderCode,
				creator.getId(),
				creator.getUsername(),
				null,
				null,
				new BonsaiPaymentMethod(paymentMethodType, paymentMethodType.getDisplayName(), "Tóm tắt an toàn"),
				paymentStatus,
				UUID.randomUUID().toString(),
				"cashReceived=200000;changeAmount=20000",
				subtotalAmount,
				null,
				null,
				totalDiscountAmount,
				null);
		ReflectionTestUtils.setField(order, "orderStatus", orderStatus);
		ReflectionTestUtils.setField(order, "dateCreated", dateCreated);
		if (completedAt != null) {
			order.markCompletedAt(completedAt);
		}
		if (cancelReason != null) {
			order.recordCancelReason(cancelReason);
		}
		return order;
	}

	private static BonsaiOrder withOrderId(BonsaiOrder order, String rawUuid) {
		ReflectionTestUtils.setField(order, "orderIdentifier", OrderIdentifier.of(rawUuid));
		return order;
	}

}
