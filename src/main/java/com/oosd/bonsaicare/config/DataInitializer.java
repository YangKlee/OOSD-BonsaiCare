package com.oosd.bonsaicare.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.data.util.Streamable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.DiscountType;
import com.oosd.bonsaicare.model.OrderThresholdPolicy;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.model.StockReceipt;
import com.oosd.bonsaicare.model.Voucher;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository;
import com.oosd.bonsaicare.repository.StockReceiptRepository;
import com.oosd.bonsaicare.repository.VoucherRepository;

/**
 * Khởi tạo lũy đẳng (idempotent) dữ liệu mẫu cho phát triển, kiểm thử và trình diễn đồ án
 * (A-09, D2, D3, D6, D8, D11, D13, D14, D16, D17).
 *
 * <p>Thành phần này triển khai {@link org.salespointframework.core.DataInitializer} nên được
 * {@code DataInitializerInvoker} của Salespoint 11.0.0 tự động gọi khi ứng dụng khởi động.
 * Toàn bộ mật khẩu tài khoản mẫu được đọc từ các biến môi trường sau (tuyệt đối không lưu
 * mật khẩu thật trong Git — NFR-02):
 * <ul>
 *   <li>{@value #ENV_MANAGER_PASSWORD} — tài khoản {@code manager} ({@code MANAGER})</li>
 *   <li>{@value #ENV_STAFF1_PASSWORD} — tài khoản {@code staff1} ({@code STAFF})</li>
 *   <li>{@value #ENV_STAFF2_PASSWORD} — tài khoản {@code staff2} ({@code STAFF})</li>
 *   <li>{@value #ENV_OWNER_PASSWORD} (hoặc alias {@value #ENV_MANAGER_STAFF_PASSWORD})
 *       — tài khoản kiêm nhiệm {@code owner} ({@code MANAGER}, {@code STAFF})</li>
 *   <li>{@value #ENV_CUSTOMER1_PASSWORD} — tài khoản {@code customer1} ({@code CUSTOMER})</li>
 *   <li>{@value #ENV_CUSTOMER2_PASSWORD} — tài khoản {@code customer2} ({@code CUSTOMER})</li>
 * </ul>
 *
 * <p>Chỉ khi toàn bộ profile đang kích hoạt thuộc nhóm môi trường cục bộ/dev/test/demo
 * ({@code dev}, {@code test}, {@code h2}, {@code local}, {@code demo}) — hoặc khi người vận hành
 * bật tường minh {@value #PROP_ALLOW_DEMO_PASSWORDS}={@code true}
 * ({@value #ENV_ALLOW_DEMO_PASSWORDS}={@code true}) ngoài nhóm {@code prod}/{@code production}/
 * {@code staging}/{@code stage} — và biến môi trường chưa được đặt thì hệ thống mới dùng chuỗi
 * giả lập {@code <username>-dev-only}. Với các profile còn lại (bao gồm {@code mysql},
 * {@code default}, {@code prod}, {@code staging}), thiếu biến môi trường sẽ ném
 * {@link IllegalStateException}. Không bao giờ ghi log giá trị mật khẩu.
 */
@Component
public class DataInitializer implements org.salespointframework.core.DataInitializer {

	private static final Logger LOG = LoggerFactory.getLogger(DataInitializer.class);

	/** Biến môi trường mật khẩu cho tài khoản {@code manager} (MANAGER thuần). */
	public static final String ENV_MANAGER_PASSWORD = "BONSAICARE_SEED_MANAGER_PASSWORD";

	/** Biến môi trường mật khẩu cho tài khoản {@code staff1} (STAFF thuần). */
	public static final String ENV_STAFF1_PASSWORD = "BONSAICARE_SEED_STAFF1_PASSWORD";

	/** Biến môi trường mật khẩu cho tài khoản {@code staff2} (STAFF thuần). */
	public static final String ENV_STAFF2_PASSWORD = "BONSAICARE_SEED_STAFF2_PASSWORD";

	/** Biến môi trường mật khẩu cho tài khoản kiêm nhiệm {@code owner} (MANAGER + STAFF). */
	public static final String ENV_OWNER_PASSWORD = "BONSAICARE_SEED_OWNER_PASSWORD";

	/** Biến môi trường alias cho tài khoản kiêm nhiệm {@code owner} (MANAGER + STAFF). */
	public static final String ENV_MANAGER_STAFF_PASSWORD = "BONSAICARE_SEED_MANAGER_STAFF_PASSWORD";

	/** Biến môi trường mật khẩu cho tài khoản {@code customer1} (CUSTOMER). */
	public static final String ENV_CUSTOMER1_PASSWORD = "BONSAICARE_SEED_CUSTOMER1_PASSWORD";

	/** Biến môi trường mật khẩu cho tài khoản {@code customer2} (CUSTOMER). */
	public static final String ENV_CUSTOMER2_PASSWORD = "BONSAICARE_SEED_CUSTOMER2_PASSWORD";

	/** Thuộc tính Spring bật tường minh mật khẩu demo cục bộ (vd. khi chạy profile {@code mysql} ở máy dev). */
	public static final String PROP_ALLOW_DEMO_PASSWORDS = "bonsaicare.seed.allow-demo-passwords";

	/** Biến môi trường bật tường minh mật khẩu demo cục bộ (vd. khi chạy profile {@code mysql} ở máy dev). */
	public static final String ENV_ALLOW_DEMO_PASSWORDS = "BONSAICARE_SEED_ALLOW_DEMO_PASSWORDS";

	private static final Set<String> LOCAL_FALLBACK_PROFILES = Set.of(
			"dev", "test", "h2", "local", "demo");

	private static final Set<String> BLOCKED_DEMO_PROFILES = Set.of(
			"prod", "production", "staging", "stage");

	private static final String SEED_RECEIPT_PERFORMER = "manager";
	private static final String SEED_RECEIPT_NOTE = "Nhập kho khởi tạo dữ liệu mẫu";
	private static final String DEV_ONLY_PASSWORD_SUFFIX = "-dev-only";

	private static final List<AccountSeedSpec> ACCOUNT_SEEDS = List.of(
			new AccountSeedSpec(
					"manager",
					"manager@bonsaicare.local",
					"Minh",
					"Quản lý",
					ENV_MANAGER_PASSWORD,
					null,
					List.of(Role.of("MANAGER"))),
			new AccountSeedSpec(
					"staff1",
					"staff1@bonsaicare.local",
					"Lan",
					"Nhân viên 1",
					ENV_STAFF1_PASSWORD,
					null,
					List.of(Role.of("STAFF"))),
			new AccountSeedSpec(
					"staff2",
					"staff2@bonsaicare.local",
					"Hùng",
					"Nhân viên 2",
					ENV_STAFF2_PASSWORD,
					null,
					List.of(Role.of("STAFF"))),
			new AccountSeedSpec(
					"owner",
					"owner@bonsaicare.local",
					"Tuấn",
					"Chủ cửa hàng",
					ENV_OWNER_PASSWORD,
					ENV_MANAGER_STAFF_PASSWORD,
					List.of(Role.of("MANAGER"), Role.of("STAFF"))),
			new AccountSeedSpec(
					"customer1",
					"customer1@bonsaicare.local",
					"An",
					"Khách hàng 1",
					ENV_CUSTOMER1_PASSWORD,
					null,
					List.of(Role.of("CUSTOMER"))),
			new AccountSeedSpec(
					"customer2",
					"customer2@bonsaicare.local",
					"Bình",
					"Khách hàng 2",
					ENV_CUSTOMER2_PASSWORD,
					null,
					List.of(Role.of("CUSTOMER"))));

	private final UserAccountManagement userAccountManagement;
	private final BonsaiCatalog bonsaiCatalog;
	private final UniqueInventory<UniqueInventoryItem> inventory;
	private final StockReceiptRepository stockReceiptRepository;
	private final VoucherRepository voucherRepository;
	private final OrderThresholdPolicyRepository orderThresholdPolicyRepository;
	private final BusinessTime businessTime;
	private final Environment environment;

	public DataInitializer(
			UserAccountManagement userAccountManagement,
			BonsaiCatalog bonsaiCatalog,
			UniqueInventory<UniqueInventoryItem> inventory,
			StockReceiptRepository stockReceiptRepository,
			VoucherRepository voucherRepository,
			OrderThresholdPolicyRepository orderThresholdPolicyRepository,
			BusinessTime businessTime,
			Environment environment) {
		this.userAccountManagement = userAccountManagement;
		this.bonsaiCatalog = bonsaiCatalog;
		this.inventory = inventory;
		this.stockReceiptRepository = stockReceiptRepository;
		this.voucherRepository = voucherRepository;
		this.orderThresholdPolicyRepository = orderThresholdPolicyRepository;
		this.businessTime = businessTime;
		this.environment = environment;
	}

	@Override
	@Transactional
	public void initialize() {
		LocalDateTime now = businessTime.getTime();
		LocalDate today = now.toLocalDate();

		seedAccounts();
		seedProductsAndInventory(today, now);
		seedVouchers(now);
		seedOrderThresholdPolicy(now);
	}

	private void seedAccounts() {
		Set<String> existingEmails = null;
		for (AccountSeedSpec spec : ACCOUNT_SEEDS) {
			if (userAccountManagement.findByUsername(spec.username()).isPresent()) {
				continue;
			}
			if (existingEmails == null) {
				existingEmails = loadExistingEmails();
			}
			String normalizedEmail = normalizeEmail(spec.email());
			if (existingEmails.contains(normalizedEmail)) {
				LOG.info(
						"Bỏ qua khởi tạo tài khoản mẫu '{}' vì email '{}' đã thuộc về một tài khoản hiện có.",
						spec.username(),
						spec.email());
				continue;
			}
			String rawPassword = resolveSeedPassword(spec);
			UserAccount account = userAccountManagement.create(
					spec.username(),
					UnencryptedPassword.of(rawPassword),
					spec.email(),
					spec.roles());
			account.setFirstname(spec.firstname());
			account.setLastname(spec.lastname());
			account.setEnabled(true);
			userAccountManagement.save(account);
			existingEmails.add(normalizedEmail);
			LOG.info("Đã khởi tạo tài khoản mẫu '{}' với vai trò {}.", spec.username(), spec.roles());
		}
	}

	private Set<String> loadExistingEmails() {
		Set<String> emails = new HashSet<>();
		Streamable<UserAccount> allAccounts = userAccountManagement.findAll();
		if (allAccounts == null) {
			return emails;
		}
		for (UserAccount account : allAccounts) {
			if (account != null && account.getEmail() != null && !account.getEmail().isBlank()) {
				emails.add(normalizeEmail(account.getEmail()));
			}
		}
		return emails;
	}

	private static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private String resolveSeedPassword(AccountSeedSpec spec) {
		String configured = readNonBlankProperty(spec.primaryEnvVar());
		if (configured != null) {
			return configured;
		}
		if (spec.aliasEnvVar() != null) {
			String aliasConfigured = readNonBlankProperty(spec.aliasEnvVar());
			if (aliasConfigured != null) {
				return aliasConfigured;
			}
		}

		if (!isLocalFallbackAllowed()) {
			String envHint = spec.aliasEnvVar() == null
					? spec.primaryEnvVar()
					: spec.primaryEnvVar() + " (hoặc " + spec.aliasEnvVar() + ")";
			throw new IllegalStateException(
					"Thiếu biến môi trường bắt buộc " + envHint + " để khởi tạo tài khoản mẫu '"
							+ spec.username() + "' trên môi trường hiện tại. "
							+ "Với môi trường local/demo (như profile mysql/default), hãy đặt biến môi trường "
							+ "hoặc bật rõ " + PROP_ALLOW_DEMO_PASSWORDS + "=true ("
							+ ENV_ALLOW_DEMO_PASSWORDS + "=true).");
		}

		LOG.warn(
				"Biến môi trường {} chưa được đặt; sử dụng mật khẩu giả lập chỉ dành cho dev/test cho tài khoản '{}'.",
				spec.primaryEnvVar(),
				spec.username());
		return spec.username() + DEV_ONLY_PASSWORD_SUFFIX;
	}

	private String readNonBlankProperty(String key) {
		String value = environment.getProperty(key);
		if (value == null || value.isBlank()) {
			return null;
		}
		if (!value.equals(value.trim())) {
			throw new IllegalArgumentException(
					"Giá trị biến môi trường " + key + " không được chứa khoảng trắng ở đầu hoặc cuối.");
		}
		return value;
	}

	private Boolean readOptionalBooleanFlag(String propertyKey, String envKey) {
		String value = readOptionalTrimmedFlag(propertyKey);
		if (value == null) {
			value = readOptionalTrimmedFlag(envKey);
		}
		if (value == null) {
			return null;
		}
		if ("true".equalsIgnoreCase(value)) {
			return Boolean.TRUE;
		}
		if ("false".equalsIgnoreCase(value)) {
			return Boolean.FALSE;
		}
		throw new IllegalArgumentException(
				"Giá trị cấu hình " + propertyKey + " / " + envKey + " chỉ chấp nhận 'true' hoặc 'false'.");
	}

	private String readOptionalTrimmedFlag(String key) {
		String value = environment.getProperty(key);
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

	private boolean isLocalFallbackAllowed() {
		String[] activeProfiles = environment.getActiveProfiles();
		String[] effectiveProfiles = activeProfiles.length > 0
				? activeProfiles
				: environment.getDefaultProfiles();
		if (effectiveProfiles.length == 0) {
			return false;
		}
		boolean allLocalFallback = true;
		for (String profile : effectiveProfiles) {
			if (profile == null) {
				return false;
			}
			String normalized = profile.trim().toLowerCase(Locale.ROOT);
			if (BLOCKED_DEMO_PROFILES.contains(normalized)) {
				return false;
			}
			if (!LOCAL_FALLBACK_PROFILES.contains(normalized)) {
				allLocalFallback = false;
			}
		}
		Boolean explicitFlag = readOptionalBooleanFlag(PROP_ALLOW_DEMO_PASSWORDS, ENV_ALLOW_DEMO_PASSWORDS);
		if (explicitFlag != null) {
			return explicitFlag;
		}
		return allLocalFallback;
	}

	private void seedProductsAndInventory(LocalDate today, LocalDateTime now) {
		List<ProductSeedSpec> productSeeds = List.of(
				new ProductSeedSpec(
						"PB-BS01",
						"Phân hữu cơ vi sinh Nhật Bản",
						80_000L,
						ProductCategory.FERTILIZER,
						SaleUnit.BAG,
						"Túi 1 kg",
						Set.of(PlantType.BONSAI, PlantType.ORCHID),
						Set.of(CarePurpose.NUTRITION, CarePurpose.ROOT_FLOWER_BOOST),
						today.plusMonths(12),
						"Phân hữu cơ tan chậm giàu dinh dưỡng giúp khỏe rễ và bền màu lá.",
						25),
				new ProductSeedSpec(
						"PB-GN01",
						"Phân bón lá NPK vi lượng đa năng",
						95_000L,
						ProductCategory.FERTILIZER,
						SaleUnit.BOX,
						"Hộp 500 g",
						Set.of(PlantType.GENERAL),
						Set.of(CarePurpose.NUTRITION, CarePurpose.BASIC_PEST_CONTROL),
						today.plusMonths(9),
						"Phân bón lá bổ sung trung vi lượng dùng chung cho nhiều loại cây cảnh.",
						18),
				new ProductSeedSpec(
						"DT-01",
						"Đất Akadama hạt trung Nhật Bản",
						250_000L,
						ProductCategory.SOIL,
						SaleUnit.SACK,
						"Bao 5 lít",
						Set.of(PlantType.BONSAI, PlantType.SUCCULENT_CACTUS),
						Set.of(CarePurpose.REPOTTING_SOIL),
						null,
						"Giá thể đất nung vô cơ thoát nước tốt, không áp dụng hạn sử dụng.",
						15),
				new ProductSeedSpec(
						"DT-HC01",
						"Đất trộn hữu cơ vi sinh trồng kiểng",
						90_000L,
						ProductCategory.SOIL,
						SaleUnit.BAG,
						"Túi 2 kg",
						Set.of(PlantType.INDOOR_PLANT, PlantType.ORNAMENTAL_FRUIT, PlantType.GARDEN_PLANT),
						Set.of(CarePurpose.REPOTTING_SOIL, CarePurpose.NUTRITION),
						today.plusMonths(6),
						"Đất trồng trộn hữu cơ giàu mùn và vi sinh có lợi cho cây thay chậu.",
						20),
				new ProductSeedSpec(
						"BT-01",
						"Bình tưới vòi dài thép không gỉ 1 lít",
						60_000L,
						ProductCategory.WATERING_CAN,
						SaleUnit.PIECE,
						"Cái 1 lít",
						Set.of(PlantType.GENERAL),
						Set.of(CarePurpose.WATERING_MISTING),
						null,
						"Bình tưới vòi nhỏ giúp điều tiết lượng nước chính xác tận gốc cây.",
						12),
				new ProductSeedSpec(
						"BT-02",
						"Bình phun sương áp lực cao 2 lít",
						145_000L,
						ProductCategory.WATERING_CAN,
						SaleUnit.PIECE,
						"Cái 2 lít",
						Set.of(PlantType.ORCHID, PlantType.INDOOR_PLANT),
						Set.of(CarePurpose.WATERING_MISTING, CarePurpose.BASIC_PEST_CONTROL),
						null,
						"Bình phun sương cầm tay tạo tia mịn, tồn kho mẫu bằng 0 để minh họa hết hàng.",
						0),
				new ProductSeedSpec(
						"DC-01",
						"Kéo tỉa dăm thép carbon 20 cm",
						220_000L,
						ProductCategory.PRUNING_TOOL,
						SaleUnit.PIECE,
						"Cái 20 cm",
						Set.of(PlantType.BONSAI),
						Set.of(CarePurpose.PRUNING_SHAPING),
						null,
						"Kéo mũi nhọn thép carbon sắc bén chuyên tỉa chi dăm và tạo dáng bonsai.",
						10),
				new ProductSeedSpec(
						"DC-02",
						"Bộ dụng cụ cắt tỉa và uốn cành đa năng",
						320_000L,
						ProductCategory.PRUNING_TOOL,
						SaleUnit.SET,
						"Bộ 3 món",
						Set.of(PlantType.GENERAL),
						Set.of(CarePurpose.PRUNING_SHAPING),
						null,
						"Bộ dụng cụ cắt tỉa cơ bản dùng chung cho chăm sóc cây cảnh tại nhà.",
						8));

		for (ProductSeedSpec spec : productSeeds) {
			Optional<BonsaiProduct> existing = bonsaiCatalog.findByProductCode(spec.productCode());
			if (existing.isPresent()) {
				// Bảo vệ phòng thủ: chỉ tạo UniqueInventoryItem rỗng nếu thiếu; không ghi đè dữ liệu hiện có.
				BonsaiProduct product = existing.get();
				if (inventory.findByProduct(product).isEmpty()) {
					inventory.save(new UniqueInventoryItem(product, Quantity.of(0)));
				}
				continue;
			}

			BonsaiProduct savedProduct = bonsaiCatalog.save(new BonsaiProduct(
					spec.productCode(),
					spec.name(),
					BonsaiCurrencies.vnd(spec.priceVnd()),
					spec.category(),
					spec.saleUnit(),
					spec.packagingSpec(),
					spec.suitablePlantTypes(),
					spec.carePurposes(),
					spec.expiryDate(),
					spec.description()));

			inventory.save(new UniqueInventoryItem(savedProduct, Quantity.of(spec.initialStock())));

			if (spec.initialStock() > 0) {
				stockReceiptRepository.save(new StockReceipt(
						savedProduct,
						spec.initialStock(),
						0,
						SEED_RECEIPT_PERFORMER,
						now,
						SEED_RECEIPT_NOTE));
			}
		}
	}

	private void seedVouchers(LocalDateTime now) {
		List<VoucherSeedSpec> voucherSeeds = List.of(
				new VoucherSeedSpec(
						"BONSAI10",
						"Giảm 10% (tối đa 50.000 VND) cho đơn từ 200.000 VND",
						DiscountType.PERCENTAGE,
						10L,
						50_000L,
						200_000L,
						now.minusDays(30),
						now.plusMonths(6),
						true),
				new VoucherSeedSpec(
						"GIAM30K",
						"Giảm trực tiếp 30.000 VND cho đơn từ 150.000 VND",
						DiscountType.FIXED_AMOUNT,
						30_000L,
						null,
						150_000L,
						now.minusDays(30),
						now.plusMonths(6),
						true),
				new VoucherSeedSpec(
						"OLD2025",
						"Voucher khuyến mãi đã hết hạn (mẫu demo)",
						DiscountType.PERCENTAGE,
						15L,
						60_000L,
						200_000L,
						now.minusMonths(12),
						now.minusDays(1),
						true),
				new VoucherSeedSpec(
						"OFF50K",
						"Giảm 50.000 VND (tạm ngưng áp dụng - mẫu demo)",
						DiscountType.FIXED_AMOUNT,
						50_000L,
						null,
						300_000L,
						now.minusDays(30),
						now.plusMonths(6),
						false));

		for (VoucherSeedSpec spec : voucherSeeds) {
			if (voucherRepository.existsByCode(spec.code())) {
				continue;
			}
			voucherRepository.save(new Voucher(
					spec.code(),
					spec.description(),
					spec.discountType(),
					spec.discountValue(),
					spec.maxDiscountAmount(),
					spec.minOrderAmount(),
					spec.validFrom(),
					spec.validTo(),
					spec.active()));
		}
	}

	private void seedOrderThresholdPolicy(LocalDateTime now) {
		if (orderThresholdPolicyRepository.findTopByOrderByIdAsc().isPresent()) {
			return;
		}
		orderThresholdPolicyRepository.save(OrderThresholdPolicy.defaultPolicy(now));
	}

	private record AccountSeedSpec(
			String username,
			String email,
			String firstname,
			String lastname,
			String primaryEnvVar,
			String aliasEnvVar,
			List<Role> roles) {
	}

	private record ProductSeedSpec(
			String productCode,
			String name,
			long priceVnd,
			ProductCategory category,
			SaleUnit saleUnit,
			String packagingSpec,
			Set<PlantType> suitablePlantTypes,
			Set<CarePurpose> carePurposes,
			LocalDate expiryDate,
			String description,
			int initialStock) {
	}

	private record VoucherSeedSpec(
			String code,
			String description,
			DiscountType discountType,
			long discountValue,
			Long maxDiscountAmount,
			long minOrderAmount,
			LocalDateTime validFrom,
			LocalDateTime validTo,
			boolean active) {
	}

}
