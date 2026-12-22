package com.oosd.bonsaicare.service;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.Voucher;

/**
 * Helper đối chiếu chỉ đọc bản chụp voucher trên đơn hàng cũ với trạng thái hiện tại trong DB (TC-ORD-07, EX05-BR07)
 * và tạo dòng chú thích khuyến mãi ngắn gọn cho thẻ Tóm tắt đơn hàng.
 */
final class OrderVoucherSnapshotEvaluator {

	private OrderVoucherSnapshotEvaluator() {
	}

	static boolean isVoucherChangedOrInactive(
			String appliedVoucherCode,
			String appliedVoucherSnapshot,
			Optional<Voucher> currentVoucher) {
		if (appliedVoucherCode == null || appliedVoucherCode.isBlank()) {
			return false;
		}
		if (currentVoucher == null || currentVoucher.isEmpty()) {
			return true;
		}
		Voucher voucher = currentVoucher.get();
		if (!voucher.isActive()) {
			return true;
		}
		if (appliedVoucherSnapshot == null || appliedVoucherSnapshot.isBlank()) {
			return false;
		}

		String trimmed = appliedVoucherSnapshot.trim();
		if (trimmed.contains("|")) {
			return differsFromPipeSnapshot(trimmed, voucher);
		}
		Map<String, String> kv = OrderPaymentSnapshotFormatter.parseKeyValues(trimmed);
		if (!kv.isEmpty()) {
			return differsFromKeyValueSnapshot(kv, voucher);
		}
		return differsFromDescriptiveSnapshot(trimmed, voucher);
	}

	static String buildPromotionFootnote(
			String appliedVoucherCode,
			String appliedVoucherSnapshot,
			String appliedDiscountsSummary) {
		if (appliedVoucherSnapshot != null && !appliedVoucherSnapshot.isBlank()) {
			String trimmed = appliedVoucherSnapshot.trim();
			if (trimmed.contains("|")) {
				String formatted = formatPipeSnapshot(trimmed, appliedVoucherCode);
				if (formatted != null) {
					return formatted;
				}
			}
			return trimmed;
		}
		if (appliedDiscountsSummary != null && !appliedDiscountsSummary.isBlank()) {
			return appliedDiscountsSummary.trim();
		}
		return null;
	}

	private static boolean differsFromPipeSnapshot(String snapshot, Voucher voucher) {
		String[] parts = snapshot.split("\\|", -1);
		if (parts.length < 3) {
			return false;
		}
		DiscountType snapshotType = parseDiscountType(parts[1]);
		if (snapshotType != null && snapshotType != voucher.getDiscountType()) {
			return true;
		}
		Long snapshotValue = parseNullableLong(parts[2]);
		if (snapshotValue != null && snapshotValue != voucher.getDiscountValue()) {
			return true;
		}
		if (parts.length >= 4) {
			Long snapshotMax = parseNullableLong(parts[3]);
			if (!Objects.equals(snapshotMax, voucher.getMaxDiscountAmount())) {
				return true;
			}
		}
		if (parts.length >= 5) {
			Long snapshotMin = parseNullableLong(parts[4]);
			if (snapshotMin != null && snapshotMin != voucher.getMinOrderAmount()) {
				return true;
			}
		}
		return false;
	}

	private static boolean differsFromKeyValueSnapshot(Map<String, String> kv, Voucher voucher) {
		String rawType = kv.get("discounttype");
		if (rawType == null) {
			rawType = kv.get("type");
		}
		if (rawType != null) {
			DiscountType snapshotType = parseDiscountType(rawType);
			if (snapshotType != null && snapshotType != voucher.getDiscountType()) {
				return true;
			}
		}
		String rawValue = kv.get("discountvalue");
		if (rawValue == null) {
			rawValue = kv.get("value");
		}
		if (rawValue != null) {
			Long snapshotValue = parseNullableLong(rawValue);
			if (snapshotValue != null && snapshotValue != voucher.getDiscountValue()) {
				return true;
			}
		}
		if (kv.containsKey("maxdiscountamount") || kv.containsKey("max")) {
			String rawMax = kv.containsKey("maxdiscountamount") ? kv.get("maxdiscountamount") : kv.get("max");
			Long snapshotMax = parseNullableLong(rawMax);
			if (!Objects.equals(snapshotMax, voucher.getMaxDiscountAmount())) {
				return true;
			}
		}
		if (kv.containsKey("minorderamount") || kv.containsKey("min")) {
			String rawMin = kv.containsKey("minorderamount") ? kv.get("minorderamount") : kv.get("min");
			Long snapshotMin = parseNullableLong(rawMin);
			if (snapshotMin != null && snapshotMin != voucher.getMinOrderAmount()) {
				return true;
			}
		}
		return false;
	}

	private static boolean differsFromDescriptiveSnapshot(String snapshot, Voucher voucher) {
		if (voucher.getDiscountType() == DiscountType.PERCENTAGE) {
			String expectedPercent = voucher.getDiscountValue() + "%";
			if (!snapshot.contains(expectedPercent)) {
				return true;
			}
			if (voucher.getMaxDiscountAmount() != null) {
				String formattedMax = OrderPaymentSnapshotFormatter.formatVnd(voucher.getMaxDiscountAmount())
						.replace(" đ", "");
				if (snapshot.toLowerCase(Locale.ROOT).contains("tối đa") && !snapshot.contains(formattedMax)) {
					return true;
				}
			}
			return false;
		}
		String formattedAmount = OrderPaymentSnapshotFormatter.formatVnd(voucher.getDiscountValue())
				.replace(" đ", "");
		return !snapshot.contains(formattedAmount) && !snapshot.contains(String.valueOf(voucher.getDiscountValue()));
	}

	private static String formatPipeSnapshot(String snapshot, String fallbackCode) {
		String[] parts = snapshot.split("\\|", -1);
		if (parts.length < 3) {
			return null;
		}
		String code = parts[0].isBlank() ? (fallbackCode == null ? "" : fallbackCode) : parts[0].trim();
		DiscountType type = parseDiscountType(parts[1]);
		Long value = parseNullableLong(parts[2]);
		if (type == null || value == null) {
			return null;
		}
		Long maxDiscount = parts.length >= 4 ? parseNullableLong(parts[3]) : null;
		Long minOrder = parts.length >= 5 ? parseNullableLong(parts[4]) : null;

		StringBuilder sb = new StringBuilder();
		if (!code.isBlank()) {
			sb.append(code).append(" ");
		}
		if (type == DiscountType.PERCENTAGE) {
			sb.append("giảm ").append(value).append("%");
		} else {
			sb.append("giảm ").append(OrderPaymentSnapshotFormatter.formatVnd(value));
		}
		if (minOrder != null && minOrder > 0) {
			sb.append(" cho đơn từ ").append(OrderPaymentSnapshotFormatter.formatVnd(minOrder));
		}
		if (maxDiscount != null && maxDiscount > 0) {
			sb.append(", tối đa ").append(OrderPaymentSnapshotFormatter.formatVnd(maxDiscount));
		}
		sb.append(".");
		return sb.toString();
	}

	private static DiscountType parseDiscountType(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		try {
			return DiscountType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException ex) {
			return null;
		}
	}

	private static Long parseNullableLong(String raw) {
		if (raw == null || raw.isBlank() || "null".equalsIgnoreCase(raw.trim()) || "none".equalsIgnoreCase(raw.trim())) {
			return null;
		}
		try {
			return Long.parseLong(raw.trim());
		} catch (NumberFormatException ex) {
			return null;
		}
	}

}
