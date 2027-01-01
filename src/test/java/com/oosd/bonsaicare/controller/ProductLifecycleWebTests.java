package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.HtmlUtils;

import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.repository.BonsaiCatalog;

/**
 * Kiểm thử Web MockMvc cho vòng đời ngừng kinh doanh và mở bán lại sản phẩm trên {@code manage.html}
 * và {@code detail.html} (TASK-31, US-04, TC-PRD-07, TC-PRD-08).
 */
@SpringBootTest
@AutoConfigureMockMvc
class ProductLifecycleWebTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private BonsaiCatalog catalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private TransactionTemplate transactions;

	@Autowired
	private BusinessTime businessTime;

	@Test
	@WithMockUser(roles = "MANAGER")
	void tcPrd07_deactivateAndReactivateShowButtonsModalFlashMessagesAndPreserveStock() throws Exception {
		BonsaiProduct item = saveProduct("LIFE-WEB-01", businessTime.getTime().toLocalDate().plusMonths(3), 12, false);
		String deactivateUrl = "/products/" + item.getId() + "/deactivate";
		String activateUrl = "/products/" + item.getId() + "/activate";

		// 1. Cả manage.html và detail.html đều hiển thị nút Ngừng bán kèm modal xác nhận
		String manageBefore = html(mvc.perform(get("/products").param("keyword", item.getProductCode()))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/manage"))
				.andReturn());
		assertThat(manageBefore).contains("Ngừng bán", deactivateUrl, "id=\"confirmStop\"", "data-product=\"Phân hữu cơ LIFE-WEB-01\"");

		String detailBefore = html(mvc.perform(get("/products/{id}", item.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("catalog/detail"))
				.andReturn());
		assertThat(detailBefore).contains("Ngừng bán", deactivateUrl, "id=\"confirmStop\"", "12 túi");

		// 2. Ngừng bán thành công -> flashSuccess, trạng thái INACTIVE, tồn kho giữ nguyên = 12
		MvcResult deactivateResult = mvc.perform(post(deactivateUrl).with(csrf()))
				.andExpect(status().isFound())
				.andExpect(redirectedUrl("/products"))
				.andExpect(flash().attributeExists("flashSuccess"))
				.andReturn();
		assertThat(String.valueOf(deactivateResult.getFlashMap().get("flashSuccess")))
				.contains("LIFE-WEB-01", "ngừng bán");
		assertThat(catalog.findById(item.getId()).orElseThrow().getBusinessStatus())
				.isEqualTo(ProductStatus.INACTIVE);
		assertThat(inventory.findByProductIdentifier(item.getId()).orElseThrow().getQuantity())
				.isEqualTo(Quantity.of(12));

		// 3. STAFF không còn thấy sản phẩm trên /catalog và nhận 404 khi gõ trực tiếp URL
		mvc.perform(get("/catalog/{id}", item.getId()).with(user("staff1").roles("STAFF")))
				.andExpect(status().isNotFound());

		// 4. Ngừng bán lặp lại trả 409 kèm flashError trên trang chi tiết
		String conflictDetail = html(mvc.perform(post(deactivateUrl).with(csrf()))
				.andExpect(status().isConflict())
				.andExpect(view().name("catalog/detail"))
				.andReturn());
		assertThat(conflictDetail).contains("đã ngừng kinh doanh", "Mở bán lại", activateUrl);

		// 5. Mở bán lại hợp lệ -> flashSuccess, trạng thái ACTIVE, STAFF xem lại được kèm tồn = 12
		MvcResult activateResult = mvc.perform(post(activateUrl).with(csrf()))
				.andExpect(status().isFound())
				.andExpect(redirectedUrl("/products"))
				.andExpect(flash().attributeExists("flashSuccess"))
				.andReturn();
		assertThat(String.valueOf(activateResult.getFlashMap().get("flashSuccess")))
				.contains("LIFE-WEB-01", "mở bán lại");
		assertThat(catalog.findById(item.getId()).orElseThrow().getBusinessStatus())
				.isEqualTo(ProductStatus.ACTIVE);

		String staffDetail = html(mvc.perform(get("/catalog/{id}", item.getId()).with(user("staff1").roles("STAFF")))
				.andExpect(status().isOk())
				.andReturn());
		assertThat(staffDetail).contains("LIFE-WEB-01", "12 túi");
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void tcPrd08_expiredProductDisablesReactivateButtonAndRejectsDirectPostWith400() throws Exception {
		LocalDate yesterday = businessTime.getTime().toLocalDate().minusDays(1);
		BonsaiProduct expired = saveProduct("LIFE-EXP-01", yesterday, 5, true);

		String manageHtml = html(mvc.perform(get("/products").param("keyword", expired.getProductCode()))
				.andExpect(status().isOk())
				.andReturn());
		assertThat(manageHtml).contains("Đã hết hạn", "Mở bán lại")
				.containsPattern("<button[^>]*disabled[^>]*>Mở bán lại</button>");

		String detailHtml = html(mvc.perform(get("/products/{id}", expired.getId()))
				.andExpect(status().isOk())
				.andReturn());
		assertThat(detailHtml).contains("Đã hết hạn", "Sản phẩm đã hết hạn. Hãy tạo mã mới cho lô hàng mới.")
				.containsPattern("<button[^>]*disabled[^>]*>Mở bán lại</button>");

		// Vượt mặt UI gửi POST trực tiếp -> bị từ chối 400 kèm flashError
		String rejectedHtml = html(mvc.perform(post("/products/{id}/activate", expired.getId()).with(csrf()))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("catalog/detail"))
				.andReturn());
		assertThat(rejectedHtml).contains("đã hết hạn sử dụng");
		assertThat(catalog.findById(expired.getId()).orElseThrow().getBusinessStatus())
				.isEqualTo(ProductStatus.INACTIVE);
	}

	@Test
	void lifecycleRoutesEnforceRoleCsrfAndReturn404ForMissingProduct() throws Exception {
		BonsaiProduct item = saveProduct("LIFE-SEC-01", null, 3, false);

		// STAFF bị chặn 403 trên cả deactivate lẫn activate
		mvc.perform(post("/products/{id}/deactivate", item.getId()).with(user("staff1").roles("STAFF")).with(csrf()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mvc.perform(post("/products/{id}/activate", item.getId()).with(user("staff1").roles("STAFF")).with(csrf()))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));

		// Thiếu CSRF bị chặn 403
		mvc.perform(post("/products/{id}/deactivate", item.getId()).with(user("manager").roles("MANAGER")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));
		mvc.perform(post("/products/{id}/activate", item.getId()).with(user("manager").roles("MANAGER")))
				.andExpect(status().isForbidden())
				.andExpect(forwardedUrl("/error"));

		// ID không tồn tại trả 404
		mvc.perform(post("/products/missing-id-lifecycle/deactivate").with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isNotFound())
				.andExpect(view().name("error/404"));
		mvc.perform(post("/products/missing-id-lifecycle/activate").with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isNotFound())
				.andExpect(view().name("error/404"));
	}

	private BonsaiProduct saveProduct(String code, LocalDate expiryDate, int stock, boolean inactive) {
		return transactions.execute(status -> {
			ProductCategory category = expiryDate == null ? ProductCategory.SOIL : ProductCategory.FERTILIZER;
			SaleUnit saleUnit = expiryDate == null ? SaleUnit.SACK : SaleUnit.BAG;
			String name = expiryDate == null ? "Đất Akadama " + code : "Phân hữu cơ " + code;
			BonsaiProduct product = new BonsaiProduct(
					code,
					name,
					BonsaiCurrencies.vnd(95_000L),
					category,
					saleUnit,
					expiryDate == null ? "Bao 5 lít" : "Túi 1 kg",
					Set.of(PlantType.BONSAI),
					Set.of(CarePurpose.NUTRITION),
					expiryDate,
					"Sản phẩm kiểm thử Web vòng đời");
			if (inactive) {
				product.discontinue();
			}
			BonsaiProduct saved = catalog.save(product);
			inventory.save(new UniqueInventoryItem(saved, Quantity.of(stock)));
			return saved;
		});
	}

	private static String html(MvcResult result) throws Exception {
		return HtmlUtils.htmlUnescape(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
	}

}
