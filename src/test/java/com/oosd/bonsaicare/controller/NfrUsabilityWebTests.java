package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.util.HtmlUtils;

/**
 * Kiểm thử tầng Web MVC cho yêu cầu phi chức năng khả dụng, tiếng Việt thống nhất,
 * điều hướng &lt;= 3 lần nhấp, Bootstrap 5 offline, responsive và trang lỗi an toàn
 * ({@code TASK-77}, {@code TC-NFR-01}, {@code NFR-01}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NfrUsabilityWebTests {

	private static final Path TEMPLATES_ROOT = Path.of("src/main/resources/templates");
	private static final Path STYLE_CSS = Path.of("src/main/resources/static/css/style.css");

	@Autowired
	private MockMvc mockMvc;

	@Test
	void tcNfr01_allTemplatesAreVietnameseOfflineAndWrapTablesInTableResponsive() throws IOException {
		try (Stream<Path> paths = Files.walk(TEMPLATES_ROOT)) {
			List<Path> htmlFiles = paths.filter(p -> p.toString().endsWith(".html")).toList();
			assertThat(htmlFiles).isNotEmpty();

			for (Path file : htmlFiles) {
				String content = Files.readString(file, StandardCharsets.UTF_8);
				String name = TEMPLATES_ROOT.relativize(file).toString().replace('\\', '/');

				assertThat(content)
						.as("Template %s phải khai báo lang=\"vi\"", name)
						.contains("lang=\"vi\"");
				assertThat(content)
						.as("Template %s không được phụ thuộc CDN ngoài để chạy offline", name)
						.doesNotContain("cdn.jsdelivr.net")
						.doesNotContain("cdnjs.cloudflare.com")
						.doesNotContain("fonts.googleapis.com")
						.doesNotContain("unpkg.com");

				if (content.contains("<table")) {
					assertThat(content)
							.as("Template %s chứa bảng dữ liệu bắt buộc bọc trong .table-responsive", name)
							.contains("table-responsive");
				}
			}
		}

		String css = Files.readString(STYLE_CSS, StandardCharsets.UTF_8);
		assertThat(css)
				.contains("@media (min-width: 768px)")
				.contains("@media (min-width: 992px)");
	}

	@Test
	void tcNfr01_navigationFromHomeToAllCoreFeaturesTakesAtMost3ClicksPerRole() throws Exception {
		// 1. MANAGER thuần: từ "/" (click 1) vào đủ /products, /inventory, /vouchers, /orders
		String managerHome = performGetAs("/", "manager", "MANAGER");
		assertThat(managerHome)
				.contains("viewport")
				.contains("/css/bootstrap.min.css")
				.contains("/js/bootstrap.bundle.min.js")
				.contains("navbar-toggler")
				.contains("href=\"/products\"")
				.contains("href=\"/inventory\"")
				.contains("href=\"/vouchers\"")
				.contains("href=\"/orders\"");

		// Click 2 từ /products -> /products/new; từ /inventory -> /inventory/restock & /inventory/receipts; từ /vouchers -> /vouchers/new
		assertThat(performGetAs("/products", "manager", "MANAGER"))
				.contains("href=\"/products/new\"")
				.contains("table-responsive");
		assertThat(performGetAs("/inventory", "manager", "MANAGER"))
				.contains("href=\"/inventory/restock")
				.contains("href=\"/inventory/receipts\"")
				.contains("table-responsive");
		assertThat(performGetAs("/inventory/receipts", "manager", "MANAGER"))
				.contains("table-responsive");
		assertThat(performGetAs("/vouchers", "manager", "MANAGER"))
				.contains("href=\"/vouchers/new\"")
				.contains("table-responsive");
		assertThat(performGetAs("/orders", "manager", "MANAGER"))
				.contains("Đơn hàng");

		// 2. STAFF thuần: từ "/" (click 1) vào đủ /catalog, /cart, /orders
		String staffHome = performGetAs("/", "staff1", "STAFF");
		assertThat(staffHome)
				.contains("href=\"/catalog\"")
				.contains("href=\"/cart\"")
				.contains("href=\"/orders\"");

		assertThat(performGetAs("/catalog", "staff1", "STAFF"))
				.contains("table-responsive");
		assertThat(performGetAs("/cart", "staff1", "STAFF"))
				.contains("Giỏ hàng");

		// 3. MANAGER + STAFF (owner): từ "/" (click 1) vào đủ cả 2 nhóm quản trị và bán tại quầy
		String ownerHome = performGetAs("/", "owner", "MANAGER", "STAFF");
		assertThat(ownerHome)
				.contains("href=\"/products\"")
				.contains("href=\"/inventory\"")
				.contains("href=\"/vouchers\"")
				.contains("href=\"/catalog\"")
				.contains("href=\"/cart\"")
				.contains("href=\"/orders\"");
	}

	@Test
	void tcNfr01_errorPages403404500ShowFriendlyVietnameseWithoutStackTrace() throws Exception {
		// 404 Not Found qua đường dẫn đơn hàng không tồn tại
		MvcResult notFoundResult = mockMvc.perform(get("/orders/khong-ton-tai-id")
						.with(user("manager").roles("MANAGER")))
				.andExpect(status().isNotFound())
				.andReturn();
		assertFriendlyErrorHtml("404", notFoundResult.getResponse().getContentAsString(StandardCharsets.UTF_8));

		// Kiểm tra nội dung cả 03 template lỗi 403, 404, 500
		for (String code : List.of("403", "404", "500")) {
			String template = Files.readString(TEMPLATES_ROOT.resolve("error/" + code + ".html"), StandardCharsets.UTF_8);
			assertFriendlyErrorHtml(code, template);
		}
	}

	@Test
	void tcNfr01_validationError400PreservesValidInputOnProductAndVoucherForms() throws Exception {
		// Form tạo sản phẩm lỗi giá (<= 0) giữ lại mã và tên đã nhập
		MvcResult productResult = mockMvc.perform(post("/products")
						.with(user("manager").roles("MANAGER"))
						.with(csrf())
						.param("productCode", "NFR-KEEP-01")
						.param("name", "Phân bón giữ dữ liệu form")
						.param("price", "0")
						.param("category", "PRUNING_TOOL")
						.param("saleUnit", "PIECE")
						.param("packagingSpec", "Cái 20 cm")
						.param("suitablePlantTypes", "GENERAL")
						.param("carePurposes", "PRUNING_SHAPING"))
				.andExpect(status().isBadRequest())
				.andReturn();

		String productHtml = HtmlUtils.htmlUnescape(
				productResult.getResponse().getContentAsString(StandardCharsets.UTF_8));
		assertThat(productHtml)
				.contains("NFR-KEEP-01")
				.contains("Phân bón giữ dữ liệu form")
				.contains("Cái 20 cm");

		// Form tạo voucher lỗi thiếu khoảng ngày vẫn giữ lại mã và mô tả đã nhập
		MvcResult voucherResult = mockMvc.perform(post("/vouchers")
						.with(user("manager").roles("MANAGER"))
						.with(csrf())
						.param("code", "KEEPVCH01")
						.param("description", "Voucher giữ dữ liệu khi lỗi 400")
						.param("discountType", "FIXED_AMOUNT")
						.param("discountValue", "0")
						.param("minOrderAmount", "100000"))
				.andExpect(status().isBadRequest())
				.andReturn();

		String voucherHtml = HtmlUtils.htmlUnescape(
				voucherResult.getResponse().getContentAsString(StandardCharsets.UTF_8));
		assertThat(voucherHtml)
				.contains("KEEPVCH01")
				.contains("Voucher giữ dữ liệu khi lỗi 400");
	}

	private String performGetAs(String path, String username, String... roles) throws Exception {
		return mockMvc.perform(get(path).with(user(username).roles(roles)))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString(StandardCharsets.UTF_8);
	}

	private static void assertFriendlyErrorHtml(String statusCode, String html) {
		assertThat(html)
				.contains(statusCode)
				.contains("Về trang chủ")
				.doesNotContain("Whitelabel Error Page")
				.doesNotContain("java.lang.")
				.doesNotContain("org.springframework.")
				.doesNotContain("NullPointerException")
				.doesNotContain("Stack trace");
	}

}
