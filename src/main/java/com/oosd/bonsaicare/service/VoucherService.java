package com.oosd.bonsaicare.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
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
import com.oosd.bonsaicare.exception.ResourceNotFoundException;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;

@Service
public class VoucherService {

	private static final Pattern VOUCHER_CODE_PATTERN = Pattern.compile("^[A-Z0-9_-]{3,30}$");
	private static final Pattern MULTIPLE_VOUCHER_SEPARATOR = Pattern.compile("[,;\\s]+");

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
				.orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mã voucher với ID: " + id));
	}

	@PreAuthorize("hasAnyRole('MANAGER','STAFF')")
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
			throw new InvalidVoucherException("code", "Mã voucher '" + normalizedCode + "' đã tồn tại");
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
			throw new InvalidVoucherException("code", "Mã voucher '" + normalizedCode + "' đã tồn tại", ex);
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
				throw new InvalidVoucherException("code", "Mã voucher là bất biến, không được phép chỉnh sửa");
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
		validateThresholdPolicyRequest(request);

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

	@PreAuthorize("hasAnyRole('MANAGER','STAFF')")
	@Transactional(readOnly = true, noRollbackFor = InvalidVoucherException.class)
	public Voucher validateAndGet(String rawCode, long subtotal) {
		return validateAndGet(rawCode, subtotal, businessTime.getTime());
	}

	@PreAuthorize("hasAnyRole('MANAGER','STAFF')")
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
							+ voucher.getValidFrom().format(ServiceFormatters.DATE_TIME_FORMATTER) + ")");
		}
		if (now.isAfter(voucher.getValidTo())) {
			throw new InvalidVoucherException(
					"Mã voucher '" + normalizedCode + "' đã hết hạn sử dụng (hết hạn lúc "
							+ voucher.getValidTo().format(ServiceFormatters.DATE_TIME_FORMATTER) + ")");
		}
		if (subtotal < voucher.getMinOrderAmount()) {
			throw new InvalidVoucherException(
					"Đơn hàng chưa đạt giá trị tối thiểu " + BonsaiCurrencies.formatVndWithCode(voucher.getMinOrderAmount())
							+ " (hiện tại: " + BonsaiCurrencies.formatVndWithCode(subtotal) + ") để áp dụng mã '" + normalizedCode + "'");
		}
		return voucher;
	}

	public LocalDateTime currentBusinessTime() {
		return businessTime.getTime();
	}

	private static String normalizeAndValidateCode(String rawCode) {
		if (rawCode == null || rawCode.isBlank()) {
			throw new InvalidVoucherException("code", "Mã voucher không được để trống");
		}
		String normalized = rawCode.trim().toUpperCase(Locale.ROOT);
		if (!VOUCHER_CODE_PATTERN.matcher(normalized).matches()) {
			throw new InvalidVoucherException(
					"code",
					"Mã voucher phải từ 3 đến 30 ký tự và chỉ chứa chữ cái, chữ số, dấu gạch dưới hoặc gạch ngang");
		}
		return normalized;
	}

	private static void validateVoucherFields(VoucherRequest request) {
		if (request.getDescription() == null || request.getDescription().isBlank()) {
			throw new InvalidVoucherException("description", "Mô tả voucher không được để trống");
		}
		String trimmedDesc = request.getDescription().trim();
		if (trimmedDesc.length() < 2 || trimmedDesc.length() > 200) {
			throw new InvalidVoucherException("description", "Mô tả voucher phải từ 2 đến 200 ký tự");
		}
		if (request.getDiscountType() == null) {
			throw new InvalidVoucherException("discountType", "Loại giảm giá không được để trống");
		}
		if (request.getDiscountValue() == null) {
			throw new InvalidVoucherException("discountValue", "Giá trị giảm không được để trống");
		}
		if (request.getMinOrderAmount() == null) {
			throw new InvalidVoucherException("minOrderAmount", "Giá trị đơn tối thiểu không được để trống");
		}
		if (request.getMinOrderAmount() < 0L) {
			throw new InvalidVoucherException("minOrderAmount", "Giá trị đơn tối thiểu không được âm");
		}
		if (request.getValidFrom() == null) {
			throw new InvalidVoucherException("validFrom", "Thời điểm bắt đầu hiệu lực không được để trống");
		}
		if (request.getValidTo() == null) {
			throw new InvalidVoucherException("validTo", "Thời điểm kết thúc hiệu lực không được để trống");
		}
		if (!request.getValidTo().isAfter(request.getValidFrom())) {
			throw new InvalidVoucherException(
					"validTo",
					"Thời điểm kết thúc phải lớn hơn thời điểm bắt đầu hiệu lực");
		}
		if (request.getDiscountType() == DiscountType.PERCENTAGE) {
			if (request.getDiscountValue() < 1L || request.getDiscountValue() > 99L) {
				throw new InvalidVoucherException("discountValue", "Voucher phần trăm phải trong khoảng 1..99");
			}
			if (request.getMaxDiscountAmount() != null && request.getMaxDiscountAmount() <= 0L) {
				throw new InvalidVoucherException("maxDiscountAmount", "Trần giảm giá tối đa phải lớn hơn 0 VND");
			}
		} else {
			if (request.getDiscountValue() <= 0L) {
				throw new InvalidVoucherException("discountValue", "Giá trị giảm cố định phải lớn hơn 0 VND");
			}
			if (request.getMaxDiscountAmount() != null) {
				throw new InvalidVoucherException(
						"maxDiscountAmount",
						"Voucher giảm tiền cố định không được có trần giảm tối đa");
			}
		}
	}

	private static void validateThresholdPolicyRequest(ThresholdPolicyRequest request) {
		if (request.getMinOrderAmount() == null) {
			throw new InvalidVoucherException("minOrderAmount", "Ngưỡng đơn tối thiểu không được để trống");
		}
		if (request.getMinOrderAmount() < 0L) {
			throw new InvalidVoucherException("minOrderAmount", "Ngưỡng đơn tối thiểu không được âm");
		}
		if (request.getDiscountAmount() == null) {
			throw new InvalidVoucherException("discountAmount", "Số tiền giảm theo ngưỡng không được để trống");
		}
		if (request.getDiscountAmount() < 0L) {
			throw new InvalidVoucherException("discountAmount", "Số tiền giảm theo ngưỡng không được âm");
		}
		if (request.isEnabled() && request.getDiscountAmount() <= 0L) {
			throw new InvalidVoucherException(
					"discountAmount",
					"Khi bật chính sách ưu đãi ngưỡng, số tiền giảm phải lớn hơn 0 VND");
		}
		if (request.getLabel() == null || request.getLabel().isBlank()) {
			throw new InvalidVoucherException("label", "Nhãn hiển thị ưu đãi ngưỡng không được để trống");
		}
		String trimmedLabel = request.getLabel().trim();
		if (trimmedLabel.length() < 2 || trimmedLabel.length() > 150) {
			throw new InvalidVoucherException("label", "Nhãn hiển thị ưu đãi ngưỡng phải từ 2 đến 150 ký tự");
		}
	}

}
