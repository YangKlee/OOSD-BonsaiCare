package com.oosd.bonsaicare.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.StockReceipt;

/**
 * Repository chứng từ nhập kho append-only.
 */
public interface StockReceiptRepository extends JpaRepository<StockReceipt, Long> {

	boolean existsByProduct(BonsaiProduct product);

	Optional<StockReceipt> findByReceiptNumber(String receiptNumber);

	List<StockReceipt> findAllByOrderByReceivedAtDesc();

	List<StockReceipt> findAllByOrderByReceivedAtDescIdDesc();

	List<StockReceipt> findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(String keyword);

	List<StockReceipt> findByProductCodeContainingIgnoreCaseOrProductNameContainingIgnoreCaseOrderByReceivedAtDesc(
			String productCodeKeyword,
			String productNameKeyword);

	List<StockReceipt> findByProductCodeContainingIgnoreCaseOrProductNameContainingIgnoreCaseOrderByReceivedAtDescIdDesc(
			String productCodeKeyword,
			String productNameKeyword);

}
