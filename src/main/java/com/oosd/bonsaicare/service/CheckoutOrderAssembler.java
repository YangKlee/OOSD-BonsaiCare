package com.oosd.bonsaicare.service;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.UserAccount;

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

/**
 * Thành phần chuyên trách chuẩn hóa dữ liệu khách vãng lai, dựng {@link PaymentRequest} gắn ngữ cảnh máy chủ
 * và lắp ráp thực thể {@link BonsaiOrder} kèm bản chụp bất biến ({@link OrderItemSnapshot}, {@code ChargeLine},
 * bản chụp voucher và khuyến mãi) cho {@link SalesService} (SRP, {@code BR-08}, {@code D8}, {@code D18}).
 */
final class CheckoutOrderAssembler {

	private static final Locale VI_LOCALE = Locale.forLanguageTag("vi-VN");
	private static final Pattern CUSTOMER_PHONE_PATTERN = Pattern.compile("^0[0-9]{9,10}$");
	private static final int MAX_CUSTOMER_NAME_LENGTH = 100;
	private static final int MAX_DISCOUNTS_SUMMARY_LENGTH = 500;

	/**
	 * Chuẩn hóa thông tin khách vãng lai và gắn ngữ cảnh nguồn trên máy chủ (tổng tiền, phiên QR) vào
	 * {@link PaymentRequest} trước khi xác thực thanh toán và khóa tồn kho ({@code BR-04}, {@code PAY-BR02}).
	 */
	PaymentRequest prepareServerPaymentRequest(
			PaymentRequest paymentReq,
			String expectedQrRef,
			long payableTotal) {
		if (paymentReq == null) {
			throw new InvalidPaymentException("Dữ liệu thanh toán không được để trống.");
		}
		String normalizedCustomerName = normalizeAndValidateCustomerName(paymentReq.customerName());
		String normalizedCustomerPhone = normalizeAndValidateCustomerPhone(paymentReq.customerPhone());
		String normalizedExpectedQrRef = normalizeOptionalText(expectedQrRef);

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

	/**
	 * Lắp ráp {@link BonsaiOrder} hoàn chỉnh gồm các dòng {@code OrderLine} của Salespoint, bản chụp
	 * {@link OrderItemSnapshot}, bản chụp thanh toán đã che chuẩn PCI và các dòng {@code ChargeLine} giảm giá âm.
	 */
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

		// Bỏ qua mọi dòng giảm giá <= 0 VND theo quy tắc D8.
		for (AppliedDiscount discount : priceBreakdown.discounts()) {
			if (discount.amount() > 0L) {
				order.addChargeLine(BonsaiCurrencies.vnd(-discount.amount()), discount.label());
			}
		}
		return order;
	}

	String formatVnd(long amount) {
		NumberFormat formatter = NumberFormat.getIntegerInstance(VI_LOCALE);
		formatter.setGroupingUsed(true);
		return formatter.format(amount) + " đ";
	}

	String normalizeOptionalText(String value) {
		return (value == null || value.isBlank()) ? null : value.trim();
	}

	private String normalizeAndValidateCustomerName(String rawName) {
		String normalized = normalizeOptionalText(rawName);
		if (normalized != null && normalized.length() > MAX_CUSTOMER_NAME_LENGTH) {
			throw new InvalidPaymentException("customerName", "Tên khách hàng tối đa 100 ký tự.");
		}
		return normalized;
	}

	private String normalizeAndValidateCustomerPhone(String rawPhone) {
		String normalized = normalizeOptionalText(rawPhone);
		if (normalized != null && !CUSTOMER_PHONE_PATTERN.matcher(normalized).matches()) {
			throw new InvalidPaymentException(
					"customerPhone",
					"Số điện thoại khách hàng phải gồm 10 hoặc 11 chữ số và bắt đầu bằng 0.");
		}
		return normalized;
	}

	private static String formatVoucherSnapshot(Voucher voucher) {
		// Định dạng pipe tương thích trực tiếp với OrderVoucherSnapshotEvaluator:
		// code|DISCOUNT_TYPE|discountValue|maxDiscountAmountOrEmpty|minOrderAmount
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
				parts.add(discount.label() + ": -" + formatVnd(discount.amount()));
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

	/**
	 * Dòng giỏ hàng đã được đối chiếu với bản ghi {@link BonsaiProduct} mới nhất trong CSDL.
	 */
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
