package com.oosd.bonsaicare.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.oosd.bonsaicare.model.Voucher;

/**
 * Repository mã giảm giá (voucher).
 */
public interface VoucherRepository extends JpaRepository<Voucher, Long> {

	boolean existsByCode(String code);

	Optional<Voucher> findByCode(String code);

	List<Voucher> findAllByOrderByCodeAsc();

}
