package com.oosd.bonsaicare.service;

import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.regex.Pattern;

import org.salespointframework.time.BusinessTime;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.dto.ThresholdPolicyRequest;
import com.oosd.bonsaicare.dto.VoucherRequest;
import com.oosd.bonsaicare.exception.InvalidVoucherException;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;

@Service
public class VoucherService {

	private static final Pattern VOUCHER_CODE_PATTERN = Pattern.compile("^[A-Z0-9_-]{3,30}$");
	private static final Pattern MULTIPLE_VOUCHER_SEPARATOR = Pattern.compile("[,;\\s]+");
	private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
	private static final Locale VIETNAMESE_LOCALE = Locale.forLanguageTag("vi-VN");

	private final VoucherRepository voucherRepository;
	private final OrderThresholdPolicyRepository thresholdPolicyRepository;
	private final BusinessTime businessTime;

	public VoucherService(
			VoucherRepository voucherRepository,
			OrderThresholdPolicyRepository thresholdPolicyRepository,
			BusinessTime businessTime) {
		this.voucherRepository = Objects.requireNonNull(voucherRepository, "VoucherRepository không được để trống");
		this.thresholdPolicyRepository = Objects.requireNonNull(
				thresholdPolicyRepository,
				"OrderThresholdPolicyRepository không được để trống");
		this.businessTime = Objects.requireNonNull(businessTime, "BusinessTime không được để trống");
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional(readOnly = true)
	public List<Voucher> listVouchers() {
		return voucherRepository.findAllByOrderByCodeAsc();
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional(readOnly = true)
	public Voucher getVoucher(Long id) {
		Objects.requireNonNull(id, "ID voucher không được để trống");
		return voucherRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Không tìm thấy mã voucher với ID: " + id));
	}

	@Transactional(readOnly = true)
	public OrderThresholdPolicy getThresholdPolicy() {
		return thresholdPolicyRepository.findTopByOrderByIdAsc()
				.orElseGet(() -> OrderThresholdPolicy.defaultPolicy(businessTime.getTime()));
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional
	public Voucher createVoucher(VoucherRequest request) {
		Objects.requireNonNull(request, "Dữ liệu voucher không được để trống");
		String normalizedCode = normalizeAndValidateCode(request.getCode());
		if (voucherRepository.existsByCode(normalizedCode)) {
			throw new IllegalArgumentException("Mã voucher '" + normalizedCode + "' đã tồn tại");
		}
		validateVoucherFields(request);

		Voucher voucher = new Voucher(
				normalizedCode,
				request.getDescription(),
				request.getDiscountType(),
				request.getDiscountValue(),
				request.getMaxDiscountAmount(),
				request.getMinOrderAmount(),
				request.getValidFrom(),
				request.getValidTo(),
				request.isActive());
		try {
			return voucherRepository.saveAndFlush(voucher);
		} catch (DataIntegrityViolationException ex) {
			throw new IllegalArgumentException("Mã voucher '" + normalizedCode + "' đã tồn tại", ex);
		}
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional
	public Voucher updateVoucher(Long id, VoucherRequest request) {
		Objects.requireNonNull(request, "Dữ liệu voucher không được để trống");
		Voucher existing = getVoucher(id);

		if (request.getCode() != null && !request.getCode().isBlank()) {
			String incomingCode = request.getCode().trim().toUpperCase(Locale.ROOT);
			if (!existing.getCode().equals(incomingCode)) {
				throw new IllegalArgumentException("Mã voucher là bất biến, không được phép chỉnh sửa");
			}
		}

		validateVoucherFields(request);

		existing.updateDetails(
				request.getDescription(),
				request.getDiscountType(),
				request.getDiscountValue(),
				request.getMaxDiscountAmount(),
				request.getMinOrderAmount(),
				request.getValidFrom(),
				request.getValidTo());
		existing.setActive(request.isActive());
		return voucherRepository.save(existing);
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional
	public Voucher toggleActive(Long id) {
		Voucher existing = getVoucher(id);
		existing.setActive(!existing.isActive());
		return voucherRepository.save(existing);
	}

	@PreAuthorize("hasRole('MANAGER')")
	@Transactional
	public OrderThresholdPolicy updateThresholdPolicy(ThresholdPolicyRequest request) {
		Objects.requireNonNull(request, "Dữ liệu chính sách ưu đãi ngưỡng không được để trống");
		if (request.getMinOrderAmount() == null) {
			throw new IllegalArgumentException("Ngưỡng đơn tối thiểu không được để trống");
		}
		if (request.getDiscountAmount() == null) {
			throw new IllegalArgumentException("Số tiền giảm theo ngưỡng không được để trống");
		}

		LocalDateTime now = businessTime.getTime();
		OrderThresholdPolicy policy = thresholdPolicyRepository.findTopByOrderByIdAsc()
				.map(existing -> {
					existing.updatePolicy(
							request.isEnabled(),
							request.getMinOrderAmount(),
							request.getDiscountAmount(),
							request.getLabel(),
							now);
					return existing;
				})
				.orElseGet(() -> new OrderThresholdPolicy(
						request.isEnabled(),
						request.getMinOrderAmount(),
						request.getDiscountAmount(),
						request.getLabel(),
						now));
		return thresholdPolicyRepository.save(policy);
	}

	@Transactional(readOnly = true, noRollbackFor = InvalidVoucherException.class)
	public Voucher validateAndGet(String rawCode, long subtotal) {
		return validateAndGet(rawCode, subtotal, businessTime.getTime());
	}

	@Transactional(readOnly = true, noRollbackFor = InvalidVoucherException.class)
	public Voucher validateAndGet(String rawCode, long subtotal, LocalDateTime now) {
		Objects.requireNonNull(now, "Thời điểm kiểm tra voucher không được để trống");
		if (rawCode == null || rawCode.isBlank()) {
			throw new InvalidVoucherException("Vui lòng nhập mã voucher");
		}

		String trimmed = rawCode.trim();
		if (MULTIPLE_VOUCHER_SEPARATOR.matcher(trimmed).find()) {
			throw new InvalidVoucherException("Mỗi đơn hàng chỉ được áp dụng tối đa 01 mã voucher");
		}

		String normalizedCode = trimmed.toUpperCase(Locale.ROOT);
		Voucher voucher = voucherRepository.findByCode(normalizedCode)
				.orElseThrow(() -> new InvalidVoucherException("Mã voucher '" + normalizedCode + "' không tồn tại"));

		if (!voucher.isActive()) {
			throw new InvalidVoucherException("Mã voucher '" + normalizedCode + "' hiện đang tạm ngừng áp dụng");
		}
		if (now.isBefore(voucher.getValidFrom())) {
			throw new InvalidVoucherException(
					"Mã voucher '" + normalizedCode + "' chưa đến thời gian hiệu lực (bắt đầu từ "
							+ voucher.getValidFrom().format(DATE_TIME_FORMATTER) + ")");
		}
		if (now.isAfter(voucher.getValidTo())) {
			throw new InvalidVoucherException(
					"Mã voucher '" + normalizedCode + "' đã hết hạn sử dụng (hết hạn lúc "
							+ voucher.getValidTo().format(DATE_TIME_FORMATTER) + ")");
		}
		if (subtotal < voucher.getMinOrderAmount()) {
			throw new InvalidVoucherException(
					"Đơn hàng chưa đạt giá trị tối thiểu " + formatVnd(voucher.getMinOrderAmount())
							+ " (hiện tại: " + formatVnd(subtotal) + ") để áp dụng mã '" + normalizedCode + "'");
		}
		return voucher;
	}

	public LocalDateTime currentBusinessTime() {
		return businessTime.getTime();
	}

	private static String normalizeAndValidateCode(String rawCode) {
		if (rawCode == null || rawCode.isBlank()) {
			throw new IllegalArgumentException("Mã voucher không được để trống");
		}
		String normalized = rawCode.trim().toUpperCase(Locale.ROOT);
		if (!VOUCHER_CODE_PATTERN.matcher(normalized).matches()) {
			throw new IllegalArgumentException(
					"Mã voucher phải từ 3 đến 30 ký tự và chỉ chứa chữ cái, chữ số, dấu gạch dưới hoặc gạch ngang");
		}
		return normalized;
	}

	private static void validateVoucherFields(VoucherRequest request) {
		if (request.getDiscountType() == null) {
			throw new IllegalArgumentException("Loại giảm giá không được để trống");
		}
		if (request.getDiscountValue() == null) {
			throw new IllegalArgumentException("Giá trị giảm không được để trống");
		}
		if (request.getMinOrderAmount() == null) {
			throw new IllegalArgumentException("Giá trị đơn tối thiểu không được để trống");
		}
		if (request.getValidFrom() == null || request.getValidTo() == null) {
			throw new IllegalArgumentException("Thời gian hiệu lực voucher không được để trống");
		}
		if (request.getDiscountType() == DiscountType.FIXED_AMOUNT && request.getMaxDiscountAmount() != null) {
			throw new IllegalArgumentException("Voucher giảm tiền cố định không được có trần giảm tối đa");
		}
	}

	private static String formatVnd(long amount) {
		return NumberFormat.getIntegerInstance(VIETNAMESE_LOCALE).format(amount) + " VND";
	}

}
