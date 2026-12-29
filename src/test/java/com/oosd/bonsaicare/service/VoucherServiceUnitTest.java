package com.oosd.bonsaicare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.salespointframework.time.BusinessTime;
import org.springframework.dao.DataIntegrityViolationException;

import com.oosd.bonsaicare.dto.ThresholdPolicyRequest;
import com.oosd.bonsaicare.dto.VoucherRequest;
import com.oosd.bonsaicare.exception.InvalidVoucherException;
import com.oosd.bonsaicare.exception.ResourceNotFoundException;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;

@ExtendWith(MockitoExtension.class)
class VoucherServiceUnitTest {

	private static final LocalDateTime FROM = LocalDateTime.of(2026, 12, 1, 0, 0, 0);
	private static final LocalDateTime TO = LocalDateTime.of(2026, 12, 31, 23, 59, 59);
	private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 22, 12, 0, 0);

	@Mock
	private VoucherRepository voucherRepository;

	@Mock
	private OrderThresholdPolicyRepository thresholdPolicyRepository;

	@Mock
	private BusinessTime businessTime;

	private VoucherService voucherService;

	@BeforeEach
	void setUp() {
		voucherService = new VoucherService(voucherRepository, thresholdPolicyRepository, businessTime);
	}

	@Test
	void createVoucherNormalizesCodeAndAcceptsValidPercentageBoundaries() {
		when(voucherRepository.existsByCode("BONSAI10")).thenReturn(false);
		when(voucherRepository.existsByCode("MAX99")).thenReturn(false);
		when(voucherRepository.saveAndFlush(any(Voucher.class))).thenAnswer(inv -> inv.getArgument(0));

		VoucherRequest minPercent = buildPercentageRequest("  bonsai10  ", 1L, 50_000L, 200_000L, FROM, TO);
		Voucher createdMin = voucherService.createVoucher(minPercent);
		assertThat(createdMin.getCode()).isEqualTo("BONSAI10");
		assertThat(createdMin.getDiscountValue()).isEqualTo(1L);
		assertThat(createdMin.getMaxDiscountAmount()).isEqualTo(50_000L);

		VoucherRequest maxPercent = buildPercentageRequest("max99", 99L, null, 0L, FROM, TO);
		Voucher createdMax = voucherService.createVoucher(maxPercent);
		assertThat(createdMax.getCode()).isEqualTo("MAX99");
		assertThat(createdMax.getDiscountValue()).isEqualTo(99L);
		assertThat(createdMax.getMaxDiscountAmount()).isNull();
	}

	@Test
	void getVoucherThrowsResourceNotFoundExceptionWhenMissing() {
		when(voucherRepository.findById(999L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> voucherService.getVoucher(999L))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("999");
	}

	@Test
	void createVoucherRejectsDuplicateCodeConcurrentConstraintAndInvalidBoundaries() {
		when(voucherRepository.existsByCode("DUP10")).thenReturn(true);
		assertThatThrownBy(() -> voucherService.createVoucher(
				buildPercentageRequest("dup10", 10L, 50_000L, 100_000L, FROM, TO)))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("đã tồn tại")
				.extracting(ex -> ((InvalidVoucherException) ex).getField())
				.isEqualTo("code");

		when(voucherRepository.existsByCode("RACE10")).thenReturn(false);
		when(voucherRepository.saveAndFlush(any(Voucher.class)))
				.thenThrow(new DataIntegrityViolationException("uk_voucher_code"));
		assertThatThrownBy(() -> voucherService.createVoucher(
				buildPercentageRequest("race10", 10L, 50_000L, 100_000L, FROM, TO)))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("đã tồn tại");

		when(voucherRepository.existsByCode(any())).thenReturn(false);

		VoucherRequest shortDesc = buildPercentageRequest("SHORT1", 10L, 50_000L, 100_000L, FROM, TO);
		shortDesc.setDescription("A");
		assertThatThrownBy(() -> voucherService.createVoucher(shortDesc))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("từ 2 đến 200")
				.extracting(ex -> ((InvalidVoucherException) ex).getField())
				.isEqualTo("description");

		assertThatThrownBy(() -> voucherService.createVoucher(
				buildPercentageRequest("ZERO0", 0L, 50_000L, 100_000L, FROM, TO)))
				.isInstanceOf(InvalidVoucherException.class);
		assertThatThrownBy(() -> voucherService.createVoucher(
				buildPercentageRequest("FULL100", 100L, 50_000L, 100_000L, FROM, TO)))
				.isInstanceOf(InvalidVoucherException.class);

		assertThatThrownBy(() -> voucherService.createVoucher(
				buildPercentageRequest("CAPZERO", 10L, 0L, 100_000L, FROM, TO)))
				.isInstanceOf(InvalidVoucherException.class);

		VoucherRequest zeroFixed = buildFixedRequest("FIX0", 0L, null, 100_000L, FROM, TO);
		assertThatThrownBy(() -> voucherService.createVoucher(zeroFixed))
				.isInstanceOf(InvalidVoucherException.class);

		VoucherRequest cappedFixed = buildFixedRequest("FIXCAP", 30_000L, 50_000L, 100_000L, FROM, TO);
		assertThatThrownBy(() -> voucherService.createVoucher(cappedFixed))
				.isInstanceOf(InvalidVoucherException.class)
				.extracting(ex -> ((InvalidVoucherException) ex).getField())
				.isEqualTo("maxDiscountAmount");

		assertThatThrownBy(() -> voucherService.createVoucher(
				buildPercentageRequest("BADTIME", 10L, 50_000L, 100_000L, TO, FROM)))
				.isInstanceOf(InvalidVoucherException.class)
				.extracting(ex -> ((InvalidVoucherException) ex).getField())
				.isEqualTo("validTo");
		assertThatThrownBy(() -> voucherService.createVoucher(
				buildPercentageRequest("SAMETIME", 10L, 50_000L, 100_000L, FROM, FROM)))
				.isInstanceOf(InvalidVoucherException.class);

		assertThatThrownBy(() -> voucherService.createVoucher(
				buildPercentageRequest("NEGMIN", 10L, 50_000L, -1_000L, FROM, TO)))
				.isInstanceOf(InvalidVoucherException.class);
	}

	@Test
	void updateVoucherLocksImmutableCodeAndUpdatesValidFields() {
		Voucher existing = new Voucher("BONSAI10", "Mô tả cũ", DiscountType.PERCENTAGE, 10L, 50_000L, 200_000L, FROM,
				TO, true);
		when(voucherRepository.findById(1L)).thenReturn(Optional.of(existing));
		when(voucherRepository.save(any(Voucher.class))).thenAnswer(inv -> inv.getArgument(0));

		VoucherRequest changedCode = buildPercentageRequest("OTHER20", 20L, 60_000L, 200_000L, FROM, TO);
		assertThatThrownBy(() -> voucherService.updateVoucher(1L, changedCode))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("bất biến");

		VoucherRequest validUpdate = buildPercentageRequest("bonsai10", 15L, 80_000L, 250_000L, FROM, TO);
		validUpdate.setDescription("Giảm 15% tối đa 80.000 VND");
		validUpdate.setActive(false);

		Voucher updated = voucherService.updateVoucher(1L, validUpdate);
		assertThat(updated.getCode()).isEqualTo("BONSAI10");
		assertThat(updated.getDiscountValue()).isEqualTo(15L);
		assertThat(updated.getMaxDiscountAmount()).isEqualTo(80_000L);
		assertThat(updated.getMinOrderAmount()).isEqualTo(250_000L);
		assertThat(updated.isActive()).isFalse();
	}

	@Test
	void toggleActiveFlipsVoucherStatus() {
		Voucher existing = new Voucher("GIAM30K", "Giảm 30k", DiscountType.FIXED_AMOUNT, 30_000L, null, 150_000L, FROM,
				TO, true);
		when(voucherRepository.findById(2L)).thenReturn(Optional.of(existing));
		when(voucherRepository.save(any(Voucher.class))).thenAnswer(inv -> inv.getArgument(0));

		Voucher disabled = voucherService.toggleActive(2L);
		assertThat(disabled.isActive()).isFalse();

		Voucher reEnabled = voucherService.toggleActive(2L);
		assertThat(reEnabled.isActive()).isTrue();
	}

	@Test
	void validateAndGetEnforcesAllInvalidRulesMultipleCodesAndExactBoundaryTimestamps() {
		Voucher activeVoucher = new Voucher("BONSAI10", "Giảm 10%", DiscountType.PERCENTAGE, 10L, 50_000L, 200_000L,
				FROM, TO, true);
		Voucher inactiveVoucher = new Voucher("OFF50K", "Đã tắt", DiscountType.FIXED_AMOUNT, 50_000L, null, 200_000L,
				FROM, TO, false);

		when(voucherRepository.findByCode("UNKNOWN")).thenReturn(Optional.empty());
		when(voucherRepository.findByCode("OFF50K")).thenReturn(Optional.of(inactiveVoucher));
		when(voucherRepository.findByCode("BONSAI10")).thenReturn(Optional.of(activeVoucher));

		assertThatThrownBy(() -> voucherService.validateAndGet("BONSAI10, GIAM30K", 300_000L, NOW))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("tối đa 01 mã voucher")
				.extracting(ex -> ((InvalidVoucherException) ex).getErrorCode())
				.isEqualTo(InvalidVoucherException.ERROR_CODE);

		assertThatThrownBy(() -> voucherService.validateAndGet("BONSAI10;GIAM30K", 300_000L, NOW))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("tối đa 01 mã voucher");

		assertThatThrownBy(() -> voucherService.validateAndGet("unknown", 300_000L, NOW))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("không tồn tại");

		assertThatThrownBy(() -> voucherService.validateAndGet("off50k", 300_000L, NOW))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("tạm ngừng");

		assertThatThrownBy(() -> voucherService.validateAndGet("bonsai10", 300_000L, FROM.minusSeconds(1)))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("chưa đến")
				.hasMessageContaining("01/12/2026 00:00:00");

		assertThatThrownBy(() -> voucherService.validateAndGet("bonsai10", 300_000L, TO.plusSeconds(1)))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("hết hạn")
				.hasMessageContaining("31/12/2026 23:59:59");

		assertThatThrownBy(() -> voucherService.validateAndGet("bonsai10", 199_999L, NOW))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("tối thiểu")
				.hasMessageContaining("199.999 VND");

		assertThat(voucherService.validateAndGet("  bonsai10 ", 200_000L, FROM)).isSameAs(activeVoucher);
		assertThat(voucherService.validateAndGet("BONSAI10", 200_000L, TO)).isSameAs(activeVoucher);
	}

	@Test
	void updateThresholdPolicyValidatesEnabledDiscountMinLabelAndAllowsDisabling() {
		when(businessTime.getTime()).thenReturn(NOW);
		OrderThresholdPolicy existing = OrderThresholdPolicy.defaultPolicy(NOW.minusDays(1));
		when(thresholdPolicyRepository.findTopByOrderByIdAsc()).thenReturn(Optional.of(existing));
		when(thresholdPolicyRepository.save(any(OrderThresholdPolicy.class))).thenAnswer(inv -> inv.getArgument(0));

		ThresholdPolicyRequest invalidEnabled = new ThresholdPolicyRequest();
		invalidEnabled.setEnabled(true);
		invalidEnabled.setMinOrderAmount(500_000L);
		invalidEnabled.setDiscountAmount(0L);
		invalidEnabled.setLabel("Ưu đãi lỗi");

		assertThatThrownBy(() -> voucherService.updateThresholdPolicy(invalidEnabled))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("lớn hơn 0")
				.extracting(ex -> ((InvalidVoucherException) ex).getField())
				.isEqualTo("discountAmount");

		ThresholdPolicyRequest shortLabel = new ThresholdPolicyRequest();
		shortLabel.setEnabled(true);
		shortLabel.setMinOrderAmount(500_000L);
		shortLabel.setDiscountAmount(20_000L);
		shortLabel.setLabel("A");

		assertThatThrownBy(() -> voucherService.updateThresholdPolicy(shortLabel))
				.isInstanceOf(InvalidVoucherException.class)
				.hasMessageContaining("từ 2 đến 150")
				.extracting(ex -> ((InvalidVoucherException) ex).getField())
				.isEqualTo("label");

		ThresholdPolicyRequest disableRequest = new ThresholdPolicyRequest();
		disableRequest.setEnabled(false);
		disableRequest.setMinOrderAmount(600_000L);
		disableRequest.setDiscountAmount(0L);
		disableRequest.setLabel("Tạm tắt ưu đãi ngưỡng");

		OrderThresholdPolicy updated = voucherService.updateThresholdPolicy(disableRequest);
		assertThat(updated.isEnabled()).isFalse();
		assertThat(updated.getMinOrderAmount()).isEqualTo(600_000L);
		assertThat(updated.getDiscountAmount()).isZero();
		assertThat(updated.getUpdatedAt()).isEqualTo(NOW);
		verify(thresholdPolicyRepository).save(existing);
	}

	private static VoucherRequest buildPercentageRequest(
			String code,
			Long discountValue,
			Long maxDiscountAmount,
			Long minOrderAmount,
			LocalDateTime validFrom,
			LocalDateTime validTo) {
		VoucherRequest req = new VoucherRequest();
		req.setCode(code);
		req.setDescription("Giảm theo phần trăm");
		req.setDiscountType(DiscountType.PERCENTAGE);
		req.setDiscountValue(discountValue);
		req.setMaxDiscountAmount(maxDiscountAmount);
		req.setMinOrderAmount(minOrderAmount);
		req.setValidFrom(validFrom);
		req.setValidTo(validTo);
		req.setActive(true);
		return req;
	}

	private static VoucherRequest buildFixedRequest(
			String code,
			Long discountValue,
			Long maxDiscountAmount,
			Long minOrderAmount,
			LocalDateTime validFrom,
			LocalDateTime validTo) {
		VoucherRequest req = new VoucherRequest();
		req.setCode(code);
		req.setDescription("Giảm tiền cố định");
		req.setDiscountType(DiscountType.FIXED_AMOUNT);
		req.setDiscountValue(discountValue);
		req.setMaxDiscountAmount(maxDiscountAmount);
		req.setMinOrderAmount(minOrderAmount);
		req.setValidFrom(validFrom);
		req.setValidTo(validTo);
		req.setActive(true);
		return req;
	}

}
