package com.oosd.bonsaicare.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Smoke regression cho context Spring, H2 và các factory dữ liệu dùng chung. */
class RegressionTestSuite extends AbstractIntegrationTest {

	@Test
	void testDataFactoryBuildsRepresentativeProductsAndVouchers() {
		assertThat(TestDataFactory.bonsai("TST-BONSAI-01").getProductCode()).isEqualTo("TST-BONSAI-01");
		assertThat(TestDataFactory.fertilizer("TST-FERT-01").getExpiryDate()).isNotNull();
		assertThat(TestDataFactory.soil("TST-SOIL-01").getExpiryDate()).isNull();
		assertThat(TestDataFactory.tool("TST-TOOL-01").getExpiryDate()).isNull();
		assertThat(TestDataFactory.percentageVoucher("TST-PCT").getDiscountType().name()).isEqualTo("PERCENTAGE");
		assertThat(TestDataFactory.fixedAmountVoucher("TST-FIX").getDiscountType().name()).isEqualTo("FIXED_AMOUNT");
	}
}
