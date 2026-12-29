package com.oosd.bonsaicare.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.salespointframework.EnableSalespoint;
import org.salespointframework.catalog.Catalog;
import org.salespointframework.catalog.Product;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.payment.PaymentMethod;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.repository.Repository;

import com.oosd.bonsaicare.BonsaicareApplication;
import com.oosd.bonsaicare.config.DataInitializer;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.repository.BonsaiCatalog;
import com.oosd.bonsaicare.service.payment.BankTransferQrPaymentStrategy;
import com.oosd.bonsaicare.service.payment.CashPaymentStrategy;
import com.oosd.bonsaicare.service.payment.CreditCardPaymentStrategy;
import com.oosd.bonsaicare.service.payment.PaymentProcessor;
import com.oosd.bonsaicare.service.payment.PaymentStrategy;
import com.oosd.bonsaicare.service.pricing.BaseOrderPriceCalculator;
import com.oosd.bonsaicare.service.pricing.FixedAmountVoucherDecorator;
import com.oosd.bonsaicare.service.pricing.OrderThresholdDiscountDecorator;
import com.oosd.bonsaicare.service.pricing.PercentageVoucherDecorator;
import com.oosd.bonsaicare.service.pricing.PriceCalculator;
import com.oosd.bonsaicare.service.pricing.PricingContext;
import com.oosd.bonsaicare.service.pricing.PricingDecorator;

import jakarta.persistence.EntityManager;

class NfrArchitectureAuditTest {

	private static final Path MAIN_JAVA_ROOT = Path.of("src/main/java/com/oosd/bonsaicare");
	private static final Path MAIN_APP_YAML = Path.of("src/main/resources/application.yaml");
	private static final Path TEST_APP_YAML = Path.of("src/test/resources/application.yaml");
	private static final Pattern FORBIDDEN_WALL_CLOCK_CALL = Pattern.compile(
			"\\b(Clock\\.system\\w*|LocalDate\\.now|LocalDateTime\\.now|Instant\\.now)\\s*\\(");

	@Test
	void tcNfr05_openInViewIsDisabledAndVietnamTimezoneConfigured() throws IOException {
		String mainYaml = Files.readString(MAIN_APP_YAML, StandardCharsets.UTF_8);
		String testYaml = Files.readString(TEST_APP_YAML, StandardCharsets.UTF_8);

		assertThat(mainYaml)
				.contains("open-in-view: false")
				.contains("Asia/Ho_Chi_Minh");
		assertThat(testYaml)
				.contains("open-in-view: false")
				.contains("Asia/Ho_Chi_Minh");
	}

	@Test
	void tcNfr05_controllersAreThinAndNeverDependOnRepositoriesOrEntityManager() throws Exception {
		List<Class<?>> controllers = loadPackageClasses("controller");
		assertThat(controllers).hasSize(6);

		List<String> violations = new ArrayList<>();
		for (Class<?> controller : controllers) {
			for (Field field : controller.getDeclaredFields()) {
				Class<?> fieldType = field.getType();
				if (Repository.class.isAssignableFrom(fieldType)
						|| EntityManager.class.isAssignableFrom(fieldType)
						|| UniqueInventory.class.isAssignableFrom(fieldType)
						|| OrderManagement.class.isAssignableFrom(fieldType)
						|| UserAccountManagement.class.isAssignableFrom(fieldType)) {
					violations.add(controller.getSimpleName() + "." + field.getName() + " : " + fieldType.getSimpleName());
				}
			}
		}

		assertThat(violations)
				.as("Controller không được gọi trực tiếp Repository, EntityManager hay kho dữ liệu Salespoint")
				.isEmpty();
	}

	@Test
	void tcNfr05_servicesNeverDependDirectlyOnEntityManager() throws Exception {
		List<Class<?>> services = loadPackageClasses("service");
		assertThat(services).isNotEmpty();

		List<String> violations = new ArrayList<>();
		for (Class<?> service : services) {
			for (Field field : service.getDeclaredFields()) {
				if (EntityManager.class.isAssignableFrom(field.getType())) {
					violations.add(service.getSimpleName() + "." + field.getName());
				}
			}
		}

		assertThat(violations)
				.as("Tầng service không được giữ EntityManager trực tiếp; mọi truy vấn khóa phải nằm ở repository/")
				.isEmpty();
	}

	@Test
	void tcNfr05_noFieldInjectionWithAutowiredInProductionCode() throws Exception {
		List<Class<?>> allClasses = loadAllMainClasses();
		assertThat(allClasses).isNotEmpty();

		List<String> violations = new ArrayList<>();
		for (Class<?> type : allClasses) {
			for (Field field : type.getDeclaredFields()) {
				if (field.isAnnotationPresent(Autowired.class)) {
					violations.add(type.getSimpleName() + "." + field.getName());
				}
			}
		}

		assertThat(violations)
				.as("Cấm dùng @Autowired trên field; bắt buộc dùng constructor injection")
				.isEmpty();
	}

	@Test
	void tcNfr04And05_noFloatingPointTypesInDomainDtosPricingOrPayment() throws Exception {
		List<Class<?>> financialClasses = new ArrayList<>();
		financialClasses.addAll(loadPackageClasses("model"));
		financialClasses.addAll(loadPackageClasses("dto"));
		financialClasses.addAll(loadPackageClasses("service/pricing"));
		financialClasses.addAll(loadPackageClasses("service/payment"));

		List<String> violations = new ArrayList<>();
		for (Class<?> type : financialClasses) {
			for (Field field : type.getDeclaredFields()) {
				Class<?> fieldType = field.getType();
				if (fieldType == float.class
						|| fieldType == double.class
						|| fieldType == Float.class
						|| fieldType == Double.class) {
					violations.add(type.getSimpleName() + "." + field.getName() + " : " + fieldType.getSimpleName());
				}
			}
		}

		assertThat(violations)
				.as("Cấm dùng float/double cho tiền tệ hoặc nghiệp vụ VND")
				.isEmpty();
	}

	@Test
	void tcNfr05_productionCodeUsesSalespointBusinessTimeAndAvoidsRequiresNew() throws IOException {
		List<String> clockViolations = new ArrayList<>();
		List<String> requiresNewViolations = new ArrayList<>();

		try (Stream<Path> files = Files.walk(MAIN_JAVA_ROOT)) {
			List<Path> javaFiles = files
					.filter(path -> path.toString().endsWith(".java"))
					.toList();

			for (Path file : javaFiles) {
				String codeWithoutComments = stripComments(Files.readString(file, StandardCharsets.UTF_8));
				String relativePath = MAIN_JAVA_ROOT.relativize(file).toString().replace('\\', '/');

				if (FORBIDDEN_WALL_CLOCK_CALL.matcher(codeWithoutComments).find()) {
					clockViolations.add(relativePath);
				}
				if (codeWithoutComments.contains("Propagation.REQUIRES_NEW")) {
					requiresNewViolations.add(relativePath);
				}
			}
		}

		assertThat(clockViolations)
				.as("Mọi thời gian nghiệp vụ phải đi qua Salespoint BusinessTime thay vì Clock.system/LocalDate*.now()")
				.isEmpty();
		assertThat(requiresNewViolations)
				.as("Cấm dùng Propagation.REQUIRES_NEW theo ADR-07 / D9")
				.isEmpty();
	}

	@Test
	void tcNfr05_designPatternsAndSalespointFrameworkContractsArePreserved() throws Exception {
		assertThat(Modifier.isAbstract(PricingDecorator.class.getModifiers())).isTrue();
		assertThat(PriceCalculator.class).isAssignableFrom(PricingDecorator.class);
		Method templateMethod = PricingDecorator.class.getDeclaredMethod("calculate", PricingContext.class);
		assertThat(Modifier.isFinal(templateMethod.getModifiers()))
				.as("PricingDecorator.calculate phải là final (Template Method + LSP)")
				.isTrue();
		assertThat(PriceCalculator.class).isAssignableFrom(BaseOrderPriceCalculator.class);
		assertThat(PricingDecorator.class).isAssignableFrom(FixedAmountVoucherDecorator.class);
		assertThat(PricingDecorator.class).isAssignableFrom(PercentageVoucherDecorator.class);
		assertThat(PricingDecorator.class).isAssignableFrom(OrderThresholdDiscountDecorator.class);

		BusinessTime stubBusinessTime = mock(BusinessTime.class);
		List<PaymentStrategy> strategies = List.of(
				new CashPaymentStrategy(),
				new CreditCardPaymentStrategy(stubBusinessTime),
				new BankTransferQrPaymentStrategy(stubBusinessTime));
		PaymentProcessor processor = new PaymentProcessor(strategies);
		assertThat(processor.getSupportedMethods()).containsExactlyInAnyOrder(
				PaymentMethodType.CASH,
				PaymentMethodType.CREDIT_CARD,
				PaymentMethodType.BANK_TRANSFER_QR);

		assertThat(BonsaicareApplication.class.isAnnotationPresent(EnableSalespoint.class)).isTrue();
		assertThat(Product.class).isAssignableFrom(BonsaiProduct.class);
		assertThat(Order.class).isAssignableFrom(BonsaiOrder.class);
		assertThat(PaymentMethod.class).isAssignableFrom(BonsaiPaymentMethod.class);
		assertThat(Catalog.class).isAssignableFrom(BonsaiCatalog.class);
		assertThat(org.salespointframework.core.DataInitializer.class).isAssignableFrom(DataInitializer.class);
	}

	@Test
	void tcNfr05_paymentProcessorDependsOnlyOnAbstractionsNotConcreteStrategies() throws IOException {
		String source = stripComments(Files.readString(
				MAIN_JAVA_ROOT.resolve("service/payment/PaymentProcessor.java"),
				StandardCharsets.UTF_8));

		assertThat(source)
				.as("PaymentProcessor (Strategy Context) không được phụ thuộc hay downcast sang concrete strategy (DIP/OCP)")
				.doesNotContain("CashPaymentStrategy")
				.doesNotContain("CreditCardPaymentStrategy")
				.doesNotContain("BankTransferQrPaymentStrategy");
	}

	@Test
	void tcNfr05_allCustomExceptionsExtendBusinessRuleException() throws Exception {
		List<Class<?>> exceptionPackageClasses = loadPackageClasses("exception");
		List<String> violations = new ArrayList<>();

		for (Class<?> type : exceptionPackageClasses) {
			if (Throwable.class.isAssignableFrom(type)
					&& !type.getSimpleName().equals("BusinessRuleException")
					&& !com.oosd.bonsaicare.exception.BusinessRuleException.class.isAssignableFrom(type)) {
				violations.add(type.getSimpleName());
			}
		}

		assertThat(violations)
				.as("Mọi ngoại lệ nghiệp vụ trong package exception phải kế thừa BusinessRuleException (SDD §6.3)")
				.isEmpty();
	}

	private static List<Class<?>> loadAllMainClasses() throws Exception {
		return loadClassesUnder(MAIN_JAVA_ROOT);
	}

	private static List<Class<?>> loadPackageClasses(String subPath) throws Exception {
		return loadClassesUnder(MAIN_JAVA_ROOT.resolve(subPath));
	}

	private static List<Class<?>> loadClassesUnder(Path directory) throws Exception {
		List<Class<?>> classes = new ArrayList<>();
		try (Stream<Path> paths = Files.walk(directory)) {
			List<Path> javaFiles = paths
					.filter(path -> path.toString().endsWith(".java"))
					.sorted()
					.toList();
			for (Path file : javaFiles) {
				String relative = MAIN_JAVA_ROOT.relativize(file).toString()
						.replace('\\', '.')
						.replace('/', '.');
				String className = "com.oosd.bonsaicare." + relative.substring(0, relative.length() - ".java".length());
				classes.add(Class.forName(className));
			}
		}
		return classes;
	}

	private static String stripComments(String source) {
		String withoutBlock = source.replaceAll("(?s)/\\*.*?\\*/", "");
		return withoutBlock.replaceAll("(?m)//.*$", "");
	}

}
