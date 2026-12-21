package com.oosd.bonsaicare.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.oosd.bonsaicare.model.OrderThresholdPolicy;

/**
 * Repository cấu hình ưu đãi tự động theo ngưỡng đơn hàng (singleton row).
 */
public interface OrderThresholdPolicyRepository extends JpaRepository<OrderThresholdPolicy, Long> {

	Optional<OrderThresholdPolicy> findTopByOrderByIdAsc();

}
