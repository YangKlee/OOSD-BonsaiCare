package com.oosd.bonsaicare.config;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.salespointframework.order.Cart;
import org.salespointframework.quantity.Quantity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.SaleUnit;

@SpringBootTest
@AutoConfigureMockMvc
class MasterLayoutWebTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void anonymousUserSeesPublicNavbarAndOfflineBootstrapAssets() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(view().name("index"))
				.andExpect(content().string(allOf(
						containsString("<title>Trang chủ | BonsaiCare</title>"),
						containsString("/css/bootstrap.min.css"),
						containsString("/css/style.css"),
						containsString("/js/bootstrap.bundle.min.js"),
						containsString("Dụng cụ và vật tư"),
						containsString("href=\"/login\""),
						containsString("href=\"/register\""),
						containsString("Cửa hàng sản phẩm chăm sóc cây cảnh"))))
				.andExpect(content().string(not(containsString("Ngày nghiệp vụ"))))
				.andExpect(content().string(not(containsString("UTC+7"))))
				.andExpect(content().string(not(containsString("href=\"/catalog\""))))
				.andExpect(content().string(not(containsString("href=\"/cart\""))))
				.andExpect(content().string(not(containsString("href=\"/products\""))))
				.andExpect(content().string(not(containsString("href=\"/inventory\""))))
				.andExpect(content().string(not(containsString("href=\"/vouchers\""))))
				.andExpect(content().string(not(containsString("href=\"/orders\""))))
				.andExpect(content().string(not(containsString("action=\"/logout\""))));

		mockMvc.perform(get("/css/bootstrap.min.css")).andExpect(status().isOk());
		mockMvc.perform(get("/js/bootstrap.bundle.min.js")).andExpect(status().isOk());
		mockMvc.perform(get("/css/style.css")).andExpect(status().isOk());
	}

	@Test
	@WithMockUser(username = "manager", roles = "MANAGER")
	void managerOnlySeesManagementNavbarAndPostLogoutWithCsrf() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("href=\"/products\""),
						containsString("href=\"/inventory\""),
						containsString("href=\"/vouchers\""),
						containsString("href=\"/orders\""),
						containsString(">manager<"),
						containsString(">Quản lý<"),
						containsString("Quản trị cửa hàng"),
						containsString("action=\"/logout\""),
						containsString("method=\"post\""),
						containsString("name=\"_csrf\""))))
				.andExpect(content().string(not(containsString("href=\"/catalog\""))))
				.andExpect(content().string(not(containsString("href=\"/cart\""))))
				.andExpect(content().string(not(containsString("href=\"/login\""))))
				.andExpect(content().string(not(containsString("href=\"/register\""))));
	}

	@Test
	@WithMockUser(username = "staff", roles = "STAFF")
	void staffOnlySeesCounterSalesNavbarWithoutManagementLinks() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("href=\"/catalog\""),
						containsString("href=\"/cart\""),
						containsString("href=\"/orders\""),
						containsString(">staff<"),
						containsString(">Nhân viên bán hàng<"),
						containsString("Bán hàng tại quầy"),
						containsString("action=\"/logout\""),
						containsString("name=\"_csrf\""))))
				.andExpect(content().string(not(containsString("href=\"/products\""))))
				.andExpect(content().string(not(containsString("href=\"/inventory\""))))
				.andExpect(content().string(not(containsString("href=\"/vouchers\""))));
	}

	@Test
	@WithMockUser(username = "khachhang", roles = "CUSTOMER")
	void customerSeesShoppingNavbarAndSalespointCartBadgeCount() throws Exception {
		BonsaiProduct sampleProduct = new BonsaiProduct(
				"PB-LAYOUT-01",
				"Phân bón hữu cơ thử nghiệm",
				BonsaiCurrencies.vnd(120_000L),
				ProductCategory.FERTILIZER,
				SaleUnit.BAG,
				"Túi 1 kg",
				Set.of(PlantType.BONSAI),
				Set.of(CarePurpose.NUTRITION),
				LocalDate.now().plusMonths(6),
				"Dùng kiểm thử badge giỏ hàng Salespoint");

		Cart salespointCart = new Cart();
		salespointCart.addOrUpdateItem(sampleProduct, Quantity.of(3));

		MockHttpSession session = new MockHttpSession();
		session.setAttribute("cart", salespointCart);

		mockMvc.perform(get("/").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("href=\"/catalog\""),
						containsString("href=\"/cart\""),
						containsString("href=\"/orders\""),
						containsString(">khachhang<"),
						containsString(">Khách hàng<"),
						containsString("Mua sắm tại BonsaiCare"),
						containsString("bonsai-cart-badge"),
						containsString(">3<"),
						containsString("action=\"/logout\""),
						containsString("name=\"_csrf\""))))
				.andExpect(content().string(not(containsString("href=\"/products\""))))
				.andExpect(content().string(not(containsString("href=\"/inventory\""))))
				.andExpect(content().string(not(containsString("href=\"/vouchers\""))));
	}

	@Test
	@WithMockUser(username = "dual_admin", roles = { "MANAGER", "STAFF" })
	void dualRoleManagerAndStaffSeesCombinedHubAndAllAuthorizedLinks() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("href=\"/catalog\""),
						containsString("href=\"/cart\""),
						containsString("href=\"/products\""),
						containsString("href=\"/inventory\""),
						containsString("href=\"/vouchers\""),
						containsString("href=\"/orders\""),
						containsString(">dual_admin<"),
						containsString(">Quản lý kiêm bán hàng<"),
						containsString("Công việc tại cửa hàng"),
						containsString("Bán tại quầy"),
						containsString("Quản lý sản phẩm"),
						containsString("Kho hàng"),
						containsString("Khuyến mãi"),
						containsString("action=\"/logout\""),
						containsString("name=\"_csrf\""))));
	}

	@Test
	void flashSuccessAndFlashErrorSlotsRenderInMasterLayout() throws Exception {
		mockMvc.perform(get("/")
				.flashAttr("flashSuccess", "Thao tác cập nhật thành công.")
				.flashAttr("flashError", "Không thể xử lý yêu cầu lúc này."))
				.andExpect(status().isOk())
				.andExpect(content().string(allOf(
						containsString("bonsai-alert-success"),
						containsString("Thao tác cập nhật thành công."),
						containsString("alert-danger"),
						containsString("Không thể xử lý yêu cầu lúc này."))));
	}

}
