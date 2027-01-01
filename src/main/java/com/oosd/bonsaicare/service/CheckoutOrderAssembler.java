package com.oosd.bonsaicare.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.UserAccount;
import org.springframework.stereotype.Component;

import com.oosd.bonsaicare.exception.InvalidPaymentException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.service.payment.PaymentExecutionResult;
import com.oosd.bonsaicare.service.payment.PaymentRequest;
import com.oosd.bonsaicare.service.pricing.AppliedDiscount;
import com.oosd.bonsaicare.service.pricing.PriceBreakdown;

@Component
class CheckoutOrderAssembler {

	private static final Pattern CUSTOMER_PHONE_PATTERN = Pattern.compile("^0[0-9]{9,10}$");
	private static final int MAX_CUSTOMER_NAME_LENGTH = 100;
	private static final int MAX_DISCOUNTS_SUMMARY_LENGTH = 500;

	PaymentRequest prepareServerPaymentRequest(
			PaymentRequest paymentReq,
			String expectedQrRef,
			long payableTotal) {
		if (paymentReq == null) {
			throw new InvalidPaymentException("Dữ liệu thanh toán không được để trống.");
		}
		String normalizedCustomerName = normalizeAndValidateCustomerName(paymentReq.customerName());
		String normalizedCustomerPhone = normalizeAndValidateCustomerPhone(paymentReq.customerPhone());
		String normalizedExpectedQrRef = ServiceFormatters.normalizeOptionalText(expectedQrRef);

		if (paymentReq.methodType() == PaymentMethodType.BANK_TRANSFER_QR && normalizedExpectedQrRef == null) {
			throw new InvalidPaymentException(
					"transferReference",
					"Phiên thanh toán chuyển khoản QR không hợp lệ. Vui lòng tải lại giỏ hàng.");
		}

		return paymentReq.withServerContext(
				BonsaiCurrencies.vnd(payableTotal),
				normalizedExpectedQrRef,
				normalizedCustomerName,
				normalizedCustomerPhone);
	}

	BonsaiOrder assembleOrder(
			List<ResolvedCartLine> resolvedLines,
			Voucher validatedVoucher,
			PriceBreakdown priceBreakdown,
			PaymentExecutionResult paymentResult,
			UserAccount currentUser,
			String normalizedCustomerName,
			String normalizedCustomerPhone) {
		Objects.requireNonNull(resolvedLines, "Danh sách dòng hàng không được để trống.");
		Objects.requireNonNull(priceBreakdown, "Bảng tính giá không được để trống.");
		Objects.requireNonNull(paymentResult, "Kết quả thanh toán không được để trống.");
		Objects.requireNonNull(currentUser, "Tài khoản lập đơn không được để trống.");

		String orderCode = UUID.randomUUID().toString();
		String appliedVoucherCodeValue = (validatedVoucher != null) ? validatedVoucher.getCode() : null;
		String appliedVoucherSnapshot = (validatedVoucher != null) ? formatVoucherSnapshot(validatedVoucher) : null;
		String appliedDiscountsSummary = formatDiscountsSummary(priceBreakdown.discounts());

		BonsaiOrder order = new BonsaiOrder(
				orderCode,
				currentUser.getId(),
				currentUser.getUsername(),
				normalizedCustomerName,
				normalizedCustomerPhone,
				paymentResult.paymentMethod(),
				paymentResult.paymentStatus(),
				paymentResult.paymentReference(),
				paymentResult.paymentDetailsSnapshot(),
				priceBreakdown.subtotalAmount(),
				appliedVoucherCodeValue,
				appliedVoucherSnapshot,
				priceBreakdown.totalDiscountAmount(),
				appliedDiscountsSummary);

		for (ResolvedCartLine line : resolvedLines) {
			order.addOrderLine(line.product(), line.quantityObj());
			order.addItemSnapshot(OrderItemSnapshot.fromProduct(line.product(), line.quantity()));
		}

		for (AppliedDiscount discount : priceBreakdown.discounts()) {
			if (discount.amount() > 0L) {
				order.addChargeLine(BonsaiCurrencies.vnd(-discount.amount()), discount.label());
			}
		}
		return order;
	}

	private String normalizeAndValidateCustomerName(String rawName) {
		String normalized = ServiceFormatters.normalizeOptionalText(rawName);
		if (normalized != null && normalized.length() > MAX_CUSTOMER_NAME_LENGTH) {
			throw new InvalidPaymentException("customerName", "Tên khách hàng tối đa 100 ký tự.");
		}
		return normalized;
	}

	private String normalizeAndValidateCustomerPhone(String rawPhone) {
		String normalized = ServiceFormatters.normalizeOptionalText(rawPhone);
		if (normalized != null && !CUSTOMER_PHONE_PATTERN.matcher(normalized).matches()) {
			throw new InvalidPaymentException(
					"customerPhone",
					"Số điện thoại khách hàng phải gồm 10 hoặc 11 chữ số và bắt đầu bằng 0.");
		}
		return normalized;
	}

	private static String formatVoucherSnapshot(Voucher voucher) {
		String maxDiscount = (voucher.getMaxDiscountAmount() != null)
				? String.valueOf(voucher.getMaxDiscountAmount())
				: "";
		return voucher.getCode()
				+ "|" + voucher.getDiscountType().name()
				+ "|" + voucher.getDiscountValue()
				+ "|" + maxDiscount
				+ "|" + voucher.getMinOrderAmount();
	}

	private String formatDiscountsSummary(List<AppliedDiscount> discounts) {
		if (discounts == null || discounts.isEmpty()) {
			return null;
		}
		List<String> parts = new ArrayList<>(discounts.size());
		for (AppliedDiscount discount : discounts) {
			if (discount.amount() > 0L) {
				parts.add(discount.label() + ": -" + BonsaiCurrencies.formatVnd(discount.amount()));
			}
		}
		if (parts.isEmpty()) {
			return null;
		}
		String summary = String.join("; ", parts);
		if (summary.length() > MAX_DISCOUNTS_SUMMARY_LENGTH) {
			return summary.substring(0, MAX_DISCOUNTS_SUMMARY_LENGTH - 3) + "...";
		}
		return summary;
	}

	record ResolvedCartLine(
			ProductIdentifier productId,
			BonsaiProduct product,
			Quantity quantityObj,
			int quantity,
			long cartUnitPrice,
			long currentUnitPrice,
			boolean priceChanged) {
	}

}
