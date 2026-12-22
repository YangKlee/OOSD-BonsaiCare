package com.oosd.bonsaicare.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.data.util.Streamable;
import org.springframework.mock.env.MockEnvironment;

import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;
import com.oosd.bonsaicare.repository.StockReceiptRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;

@ExtendWith(MockitoExtension.class)
class DataInitializerTest {

	@Mock
	private UserAccountManagement userAccountManagement;

	@Mock
	private BonsaiCatalog bonsaiCatalog;

	@Mock
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Mock
	private StockReceiptRepository stockReceiptRepository;

	@Mock
	private VoucherRepository voucherRepository;

	@Mock
	private OrderThresholdPolicyRepository orderThresholdPolicyRepository;

	@Mock
	private BusinessTime businessTime;

	private DataInitializer createInitializer(MockEnvironment environment) {
		return new DataInitializer(
				userAccountManagement,
				bonsaiCatalog,
				inventory,
				stockReceiptRepository,
				voucherRepository,
				orderThresholdPolicyRepository,
				businessTime,
				environment);
	}

	private void stubEmptyRepositories(LocalDateTime now) {
		when(businessTime.getTime()).thenReturn(now);
		when(userAccountManagement.findByUsername(anyString())).thenReturn(Optional.empty());
		when(userAccountManagement.findAll()).thenReturn(Streamable.empty());
		when(userAccountManagement.create(anyString(), any(UnencryptedPassword.class), anyString(), anyIterable()))
				.thenAnswer(invocation -> mock(UserAccount.class));
		when(bonsaiCatalog.findByProductCode(anyString())).thenReturn(Optional.empty());
		when(bonsaiCatalog.save(any(BonsaiProduct.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(voucherRepository.existsByCode(anyString())).thenReturn(false);
		when(orderThresholdPolicyRepository.findTopByOrderByIdAsc()).thenReturn(Optional.empty());
	}

	@Test
	void usesEnvironmentPasswordsWhenConfigured() {
		LocalDateTime now = LocalDateTime.of(2026, 12, 22, 10, 0, 0);
		stubEmptyRepositories(now);

		MockEnvironment env = new MockEnvironment();
		env.setActiveProfiles("prod");
		env.setProperty(DataInitializer.ENV_MANAGER_PASSWORD, "EnvManagerPass#1");
		env.setProperty(DataInitializer.ENV_STAFF1_PASSWORD, "EnvStaff1Pass#2");
		env.setProperty(DataInitializer.ENV_STAFF2_PASSWORD, "EnvStaff2Pass#3");
		env.setProperty(DataInitializer.ENV_OWNER_PASSWORD, "EnvOwnerPass#4");
		env.setProperty(DataInitializer.ENV_CUSTOMER1_PASSWORD, "EnvCustomer1Pass#5");
		env.setProperty(DataInitializer.ENV_CUSTOMER2_PASSWORD, "EnvCustomer2Pass#6");

		createInitializer(env).initialize();

		ArgumentCaptor<String> usernameCaptor = ArgumentCaptor.forClass(String.class);
		ArgumentCaptor<UnencryptedPassword> passwordCaptor = ArgumentCaptor.forClass(UnencryptedPassword.class);
		verify(userAccountManagement, times(6))
				.create(usernameCaptor.capture(), passwordCaptor.capture(), anyString(), anyIterable());

		assertThat(usernameCaptor.getAllValues())
				.containsExactly("manager", "staff1", "staff2", "owner", "customer1", "customer2");
		assertThat(passwordCaptor.getAllValues())
				.containsExactly(
						UnencryptedPassword.of("EnvManagerPass#1"),
						UnencryptedPassword.of("EnvStaff1Pass#2"),
						UnencryptedPassword.of("EnvStaff2Pass#3"),
						UnencryptedPassword.of("EnvOwnerPass#4"),
						UnencryptedPassword.of("EnvCustomer1Pass#5"),
						UnencryptedPassword.of("EnvCustomer2Pass#6"));

		verify(bonsaiCatalog, times(8)).save(any(BonsaiProduct.class));
		verify(inventory, times(8)).save(any(UniqueInventoryItem.class));
		verify(stockReceiptRepository, times(7)).save(any(StockReceipt.class));
		verify(voucherRepository, times(4)).save(any(Voucher.class));
		verify(orderThresholdPolicyRepository, times(1)).save(any(OrderThresholdPolicy.class));
	}

	@Test
	void supportsManagerStaffAliasEnvVarForOwner() {
		LocalDateTime now = LocalDateTime.of(2026, 12, 22, 10, 0, 0);
		stubEmptyRepositories(now);

		MockEnvironment env = new MockEnvironment();
		env.setActiveProfiles("prod");
		env.setProperty(DataInitializer.ENV_MANAGER_PASSWORD, "EnvManagerPass#1");
		env.setProperty(DataInitializer.ENV_STAFF1_PASSWORD, "EnvStaff1Pass#2");
		env.setProperty(DataInitializer.ENV_STAFF2_PASSWORD, "EnvStaff2Pass#3");
		env.setProperty(DataInitializer.ENV_MANAGER_STAFF_PASSWORD, "EnvAliasOwnerPass#4");
		env.setProperty(DataInitializer.ENV_CUSTOMER1_PASSWORD, "EnvCustomer1Pass#5");
		env.setProperty(DataInitializer.ENV_CUSTOMER2_PASSWORD, "EnvCustomer2Pass#6");

		createInitializer(env).initialize();

		verify(userAccountManagement).create(
				"owner",
				UnencryptedPassword.of("EnvAliasOwnerPass#4"),
				"owner@bonsaicare.local",
				List.of(Role.of("MANAGER"), Role.of("STAFF")));
	}

	@Test
	void failsFastOutsideDevTestWhenEnvPasswordMissing() {
		when(businessTime.getTime()).thenReturn(LocalDateTime.of(2026, 12, 22, 10, 0, 0));
		when(userAccountManagement.findByUsername("manager")).thenReturn(Optional.empty());
		when(userAccountManagement.findAll()).thenReturn(Streamable.empty());

		MockEnvironment prodEnv = new MockEnvironment();
		prodEnv.setActiveProfiles("prod");

		assertThatThrownBy(() -> createInitializer(prodEnv).initialize())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining(DataInitializer.ENV_MANAGER_PASSWORD);

		MockEnvironment mixedEnv = new MockEnvironment();
		mixedEnv.setActiveProfiles("dev", "prod");

		assertThatThrownBy(() -> createInitializer(mixedEnv).initialize())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining(DataInitializer.ENV_MANAGER_PASSWORD);

		verify(userAccountManagement, never())
				.create(anyString(), any(UnencryptedPassword.class), anyString(), anyIterable());
	}

	@Test
	void failsFastForMysqlAndDefaultProfilesWhenEnvPasswordMissing() {
		when(businessTime.getTime()).thenReturn(LocalDateTime.of(2026, 12, 22, 10, 0, 0));
		when(userAccountManagement.findByUsername("manager")).thenReturn(Optional.empty());
		when(userAccountManagement.findAll()).thenReturn(Streamable.empty());

		for (String profile : List.of("mysql", "default")) {
			MockEnvironment env = new MockEnvironment();
			env.setActiveProfiles(profile);

			assertThatThrownBy(() -> createInitializer(env).initialize())
					.isInstanceOf(IllegalStateException.class)
					.hasMessageContaining(DataInitializer.ENV_MANAGER_PASSWORD);
		}

		MockEnvironment defaultOnlyEnv = new MockEnvironment();
		defaultOnlyEnv.setDefaultProfiles("default");
		assertThatThrownBy(() -> createInitializer(defaultOnlyEnv).initialize())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining(DataInitializer.ENV_MANAGER_PASSWORD);

		verify(userAccountManagement, never())
				.create(anyString(), any(UnencryptedPassword.class), anyString(), anyIterable());
	}

	@Test
	@SuppressWarnings("unchecked")
	void allowsDemoFallbackOnMysqlWhenExplicitlyEnabled() {
		for (String flagKey : List.of(
				DataInitializer.PROP_ALLOW_DEMO_PASSWORDS,
				DataInitializer.ENV_ALLOW_DEMO_PASSWORDS)) {
			userAccountManagement = mock(UserAccountManagement.class);
			bonsaiCatalog = mock(BonsaiCatalog.class);
			inventory = mock(UniqueInventory.class);
			stockReceiptRepository = mock(StockReceiptRepository.class);
			voucherRepository = mock(VoucherRepository.class);
			orderThresholdPolicyRepository = mock(OrderThresholdPolicyRepository.class);
			businessTime = mock(BusinessTime.class);
			stubEmptyRepositories(LocalDateTime.of(2026, 12, 22, 10, 0, 0));

			MockEnvironment env = new MockEnvironment();
			env.setActiveProfiles("mysql");
			env.setProperty(flagKey, "true");

			createInitializer(env).initialize();

			ArgumentCaptor<UnencryptedPassword> passwordCaptor = ArgumentCaptor.forClass(UnencryptedPassword.class);
			verify(userAccountManagement, times(6))
					.create(anyString(), passwordCaptor.capture(), anyString(), anyIterable());
			assertThat(passwordCaptor.getAllValues())
					.containsExactly(
							UnencryptedPassword.of("manager-dev-only"),
							UnencryptedPassword.of("staff1-dev-only"),
							UnencryptedPassword.of("staff2-dev-only"),
							UnencryptedPassword.of("owner-dev-only"),
							UnencryptedPassword.of("customer1-dev-only"),
							UnencryptedPassword.of("customer2-dev-only"));
		}
	}

	@Test
	void usesConfiguredEnvPasswordsOnMysqlWithoutAllowDemoFlag() {
		stubEmptyRepositories(LocalDateTime.of(2026, 12, 22, 10, 0, 0));

		MockEnvironment env = new MockEnvironment();
		env.setActiveProfiles("mysql");
		env.setProperty(DataInitializer.ENV_MANAGER_PASSWORD, "MysqlManagerPass#1");
		env.setProperty(DataInitializer.ENV_STAFF1_PASSWORD, "MysqlStaff1Pass#2");
		env.setProperty(DataInitializer.ENV_STAFF2_PASSWORD, "MysqlStaff2Pass#3");
		env.setProperty(DataInitializer.ENV_OWNER_PASSWORD, "MysqlOwnerPass#4");
		env.setProperty(DataInitializer.ENV_CUSTOMER1_PASSWORD, "MysqlCustomer1Pass#5");
		env.setProperty(DataInitializer.ENV_CUSTOMER2_PASSWORD, "MysqlCustomer2Pass#6");

		createInitializer(env).initialize();

		ArgumentCaptor<UnencryptedPassword> passwordCaptor = ArgumentCaptor.forClass(UnencryptedPassword.class);
		verify(userAccountManagement, times(6))
				.create(anyString(), passwordCaptor.capture(), anyString(), anyIterable());
		assertThat(passwordCaptor.getAllValues())
				.containsExactly(
						UnencryptedPassword.of("MysqlManagerPass#1"),
						UnencryptedPassword.of("MysqlStaff1Pass#2"),
						UnencryptedPassword.of("MysqlStaff2Pass#3"),
						UnencryptedPassword.of("MysqlOwnerPass#4"),
						UnencryptedPassword.of("MysqlCustomer1Pass#5"),
						UnencryptedPassword.of("MysqlCustomer2Pass#6"));
	}

	@Test
	void blocksDemoFallbackOnProdAndStagingEvenWhenExplicitlyEnabled() {
		when(businessTime.getTime()).thenReturn(LocalDateTime.of(2026, 12, 22, 10, 0, 0));
		when(userAccountManagement.findByUsername("manager")).thenReturn(Optional.empty());
		when(userAccountManagement.findAll()).thenReturn(Streamable.empty());

		MockEnvironment prodEnv = new MockEnvironment();
		prodEnv.setActiveProfiles("prod");
		prodEnv.setProperty(DataInitializer.PROP_ALLOW_DEMO_PASSWORDS, "true");
		assertThatThrownBy(() -> createInitializer(prodEnv).initialize())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining(DataInitializer.ENV_MANAGER_PASSWORD);

		MockEnvironment mixedEnv = new MockEnvironment();
		mixedEnv.setActiveProfiles("dev", "prod");
		mixedEnv.setProperty(DataInitializer.ENV_ALLOW_DEMO_PASSWORDS, "true");
		assertThatThrownBy(() -> createInitializer(mixedEnv).initialize())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining(DataInitializer.ENV_MANAGER_PASSWORD);

		MockEnvironment stagingEnv = new MockEnvironment();
		stagingEnv.setActiveProfiles("staging");
		stagingEnv.setProperty(DataInitializer.PROP_ALLOW_DEMO_PASSWORDS, "true");
		assertThatThrownBy(() -> createInitializer(stagingEnv).initialize())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining(DataInitializer.ENV_MANAGER_PASSWORD);

		verify(userAccountManagement, never())
				.create(anyString(), any(UnencryptedPassword.class), anyString(), anyIterable());
	}

	@Test
	void respectsExplicitFalseAndRejectsInvalidAllowDemoFlag() {
		when(businessTime.getTime()).thenReturn(LocalDateTime.of(2026, 12, 22, 10, 0, 0));
		when(userAccountManagement.findByUsername("manager")).thenReturn(Optional.empty());
		when(userAccountManagement.findAll()).thenReturn(Streamable.empty());

		for (String profile : List.of("h2", "dev")) {
			MockEnvironment disabledEnv = new MockEnvironment();
			disabledEnv.setActiveProfiles(profile);
			disabledEnv.setProperty(DataInitializer.PROP_ALLOW_DEMO_PASSWORDS, "false");
			assertThatThrownBy(() -> createInitializer(disabledEnv).initialize())
					.isInstanceOf(IllegalStateException.class)
					.hasMessageContaining(DataInitializer.ENV_MANAGER_PASSWORD);
		}

		MockEnvironment invalidEnv = new MockEnvironment();
		invalidEnv.setActiveProfiles("mysql");
		invalidEnv.setProperty(DataInitializer.PROP_ALLOW_DEMO_PASSWORDS, "maybe");
		assertThatThrownBy(() -> createInitializer(invalidEnv).initialize())
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining(DataInitializer.PROP_ALLOW_DEMO_PASSWORDS);

		verify(userAccountManagement, never())
				.create(anyString(), any(UnencryptedPassword.class), anyString(), anyIterable());
	}

	@Test
	void skipsSeedAccountWhenEmailAlreadyBelongsToAnotherUsername() {
		LocalDateTime now = LocalDateTime.of(2026, 12, 22, 10, 0, 0);
		UserAccount existingRenamedCustomer = mock(UserAccount.class);
		when(existingRenamedCustomer.getEmail()).thenReturn("Customer1@bonsaicare.local");

		when(businessTime.getTime()).thenReturn(now);
		when(userAccountManagement.findByUsername(anyString())).thenReturn(Optional.empty());
		when(userAccountManagement.findAll()).thenReturn(Streamable.of(existingRenamedCustomer));
		when(userAccountManagement.create(anyString(), any(UnencryptedPassword.class), anyString(), anyIterable()))
				.thenAnswer(invocation -> mock(UserAccount.class));
		when(bonsaiCatalog.findByProductCode(anyString())).thenReturn(Optional.empty());
		when(bonsaiCatalog.save(any(BonsaiProduct.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(voucherRepository.existsByCode(anyString())).thenReturn(false);
		when(orderThresholdPolicyRepository.findTopByOrderByIdAsc()).thenReturn(Optional.empty());

		MockEnvironment env = new MockEnvironment();
		env.setActiveProfiles("test");

		createInitializer(env).initialize();

		ArgumentCaptor<String> usernameCaptor = ArgumentCaptor.forClass(String.class);
		verify(userAccountManagement, times(5))
				.create(usernameCaptor.capture(), any(UnencryptedPassword.class), anyString(), anyIterable());
		assertThat(usernameCaptor.getAllValues())
				.containsExactly("manager", "staff1", "staff2", "owner", "customer2");
		verify(userAccountManagement, never()).save(existingRenamedCustomer);
	}

	@Test
	@SuppressWarnings("unchecked")
	void usesSyntheticFallbackInDevOrTestProfiles() {
		for (String profile : List.of("test", "h2", "dev")) {
			userAccountManagement = mock(UserAccountManagement.class);
			bonsaiCatalog = mock(BonsaiCatalog.class);
			inventory = mock(UniqueInventory.class);
			stockReceiptRepository = mock(StockReceiptRepository.class);
			voucherRepository = mock(VoucherRepository.class);
			orderThresholdPolicyRepository = mock(OrderThresholdPolicyRepository.class);
			businessTime = mock(BusinessTime.class);
			stubEmptyRepositories(LocalDateTime.of(2026, 12, 22, 10, 0, 0));

			MockEnvironment env = new MockEnvironment();
			env.setActiveProfiles(profile);

			createInitializer(env).initialize();

			ArgumentCaptor<String> usernameCaptor = ArgumentCaptor.forClass(String.class);
			ArgumentCaptor<UnencryptedPassword> passwordCaptor = ArgumentCaptor.forClass(UnencryptedPassword.class);
			verify(userAccountManagement, times(6))
					.create(usernameCaptor.capture(), passwordCaptor.capture(), anyString(), anyIterable());

			assertThat(passwordCaptor.getAllValues())
					.containsExactly(
							UnencryptedPassword.of("manager-dev-only"),
							UnencryptedPassword.of("staff1-dev-only"),
							UnencryptedPassword.of("staff2-dev-only"),
							UnencryptedPassword.of("owner-dev-only"),
							UnencryptedPassword.of("customer1-dev-only"),
							UnencryptedPassword.of("customer2-dev-only"));
		}
	}

	@Test
	void skipsAllInsertsWhenDataAlreadyExists() {
		when(businessTime.getTime()).thenReturn(LocalDateTime.of(2026, 12, 22, 10, 0, 0));
		when(userAccountManagement.findByUsername(anyString()))
				.thenReturn(Optional.of(mock(UserAccount.class)));

		BonsaiProduct existingProduct = mock(BonsaiProduct.class);
		when(bonsaiCatalog.findByProductCode(anyString())).thenReturn(Optional.of(existingProduct));
		when(inventory.findByProduct(existingProduct))
				.thenReturn(Optional.of(mock(UniqueInventoryItem.class)));
		when(voucherRepository.existsByCode(anyString())).thenReturn(true);
		when(orderThresholdPolicyRepository.findTopByOrderByIdAsc())
				.thenReturn(Optional.of(OrderThresholdPolicy.defaultPolicy(LocalDateTime.of(2026, 12, 1, 0, 0))));

		MockEnvironment env = new MockEnvironment();
		env.setActiveProfiles("prod");

		createInitializer(env).initialize();

		verify(userAccountManagement, never())
				.create(anyString(), any(UnencryptedPassword.class), anyString(), anyIterable());
		verify(userAccountManagement, never()).save(any(UserAccount.class));
		verify(bonsaiCatalog, never()).save(any(BonsaiProduct.class));
		verify(inventory, never()).save(any(UniqueInventoryItem.class));
		verifyNoInteractions(stockReceiptRepository);
		verify(voucherRepository, never()).save(any(Voucher.class));
		verify(orderThresholdPolicyRepository, never()).save(any(OrderThresholdPolicy.class));
	}

	@Test
	void computesDatesFromBusinessTimeUtcPlus7() {
		LocalDateTime now = LocalDateTime.of(2026, 12, 22, 23, 30, 0);
		LocalDate today = now.toLocalDate();
		stubEmptyRepositories(now);

		MockEnvironment env = new MockEnvironment();
		env.setActiveProfiles("test");

		createInitializer(env).initialize();

		ArgumentCaptor<BonsaiProduct> productCaptor = ArgumentCaptor.forClass(BonsaiProduct.class);
		verify(bonsaiCatalog, times(8)).save(productCaptor.capture());

		for (BonsaiProduct product : productCaptor.getAllValues()) {
			if (product.getCategory() == ProductCategory.FERTILIZER) {
				assertThat(product.getExpiryDate()).isNotNull().isAfterOrEqualTo(today);
			} else if ("DT-01".equals(product.getProductCode())) {
				assertThat(product.getExpiryDate()).isNull();
			} else if ("DT-HC01".equals(product.getProductCode())) {
				assertThat(product.getExpiryDate()).isEqualTo(today.plusMonths(6));
			} else {
				assertThat(product.getExpiryDate()).isNull();
			}
		}

		ArgumentCaptor<StockReceipt> receiptCaptor = ArgumentCaptor.forClass(StockReceipt.class);
		verify(stockReceiptRepository, times(7)).save(receiptCaptor.capture());
		assertThat(receiptCaptor.getAllValues())
				.allSatisfy(receipt -> assertThat(receipt.getReceivedAt()).isEqualTo(now));

		ArgumentCaptor<Voucher> voucherCaptor = ArgumentCaptor.forClass(Voucher.class);
		verify(voucherRepository, times(4)).save(voucherCaptor.capture());
		assertThat(voucherCaptor.getAllValues())
				.filteredOn(v -> "BONSAI10".equals(v.getCode()))
				.singleElement()
				.satisfies(v -> assertThat(v.isApplicable(200_000L, now)).isTrue());
		assertThat(voucherCaptor.getAllValues())
				.filteredOn(v -> "GIAM30K".equals(v.getCode()))
				.singleElement()
				.satisfies(v -> assertThat(v.isApplicable(150_000L, now)).isTrue());
		assertThat(voucherCaptor.getAllValues())
				.filteredOn(v -> "OLD2025".equals(v.getCode()))
				.singleElement()
				.satisfies(v -> assertThat(v.isApplicable(200_000L, now)).isFalse());

		ArgumentCaptor<OrderThresholdPolicy> policyCaptor = ArgumentCaptor.forClass(OrderThresholdPolicy.class);
		verify(orderThresholdPolicyRepository).save(policyCaptor.capture());
		assertThat(policyCaptor.getValue().getUpdatedAt()).isEqualTo(now);
	}

	@Test
	void sourceCodeDocumentsEnvVarsAndContainsNoRealPasswords() throws IOException {
		Path sourcePath = Path.of("src/main/java/com/oosd/bonsaicare/config/DataInitializer.java");
		String source = Files.readString(sourcePath, StandardCharsets.UTF_8);

		assertThat(source).contains(
				"BONSAICARE_SEED_MANAGER_PASSWORD",
				"BONSAICARE_SEED_STAFF1_PASSWORD",
				"BONSAICARE_SEED_STAFF2_PASSWORD",
				"BONSAICARE_SEED_OWNER_PASSWORD",
				"BONSAICARE_SEED_MANAGER_STAFF_PASSWORD",
				"BONSAICARE_SEED_CUSTOMER1_PASSWORD",
				"BONSAICARE_SEED_CUSTOMER2_PASSWORD",
				"BONSAICARE_SEED_ALLOW_DEMO_PASSWORDS",
				"bonsaicare.seed.allow-demo-passwords");

		assertThat(source)
				.doesNotContain("123456")
				.doesNotContain("admin123")
				.doesNotContain("password123")
				.doesNotContain("P@ssw0rd")
				.doesNotContain("Secret@");
	}

}
