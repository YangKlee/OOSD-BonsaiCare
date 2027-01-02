package com.oosd.bonsaicare.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.repository.BonsaiCatalog;

import jakarta.persistence.EntityManager;

/** US-05. Chạy MVC ngoài giao dịch tạo dữ liệu để kiểm tra open-in-view=false. */
@SpringBootTest
@AutoConfigureMockMvc
class CatalogWebTests {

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

	@Autowired
	private EntityManager entityManager;

	private final List<BonsaiProduct> createdProducts = new ArrayList<>();

	@AfterEach
	void tearDown() {
		try {
			transactions.executeWithoutResult(status -> {
				for (BonsaiProduct product : createdProducts) {
					catalog.findById(product.getId()).ifPresent(managed -> {
						inventory.findByProductIdentifier(managed.getId()).ifPresent(item -> {
							inventory.delete(item);
							entityManager.flush();
						});
						catalog.delete(managed);
						entityManager.flush();
					});
				}
			});
		} finally {
			createdProducts.clear();
			businessTime.reset();
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"/catalog", "/catalog/missing", "/products", "/products/missing"})
	void accessIsCheckedBeforeLookingUpProducts(String path) throws Exception {
		mvc.perform(get(path)).andExpect(redirectedUrl("/login"));
		String deniedRole = path.startsWith("/catalog") ? "MANAGER" : "STAFF";
		mvc.perform(get(path).with(user("internal").roles(deniedRole))).andExpect(status().isForbidden());
		mvc.perform(get(path).with(user("legacy").roles("CUSTOMER"))).andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = {"STAFF", "MANAGER"})
	void dualRoleUsesTheScopeOfTheRequestedPage() throws Exception {
		BonsaiProduct old = product("MVC-OLD", null, 3, true);
		BonsaiProduct current = product("MVC-CURRENT", null, 6, false);

		String counter = body(mvc.perform(get("/catalog").param("status", "INACTIVE"))
				.andExpect(status().isOk()).andExpect(view().name("catalog/list"))
				.andExpect(model().attributeExists("criteria", "result")).andReturn());
		assertThat(counter).contains("MVC-CURRENT", "/catalog/" + current.getId())
				.doesNotContain("MVC-OLD", "name=\"status\"", "/edit", "/deactivate");
		mvc.perform(get("/catalog/{id}", old.getId())).andExpect(status().isNotFound());
		mvc.perform(get("/catalog/missing")).andExpect(status().isNotFound());

		String manage = body(mvc.perform(get("/products"))
				.andExpect(status().isOk()).andExpect(view().name("catalog/manage")).andReturn());
		assertThat(manage).contains("MVC-OLD", "MVC-CURRENT", "/products/new", "/products/" + old.getId() + "/activate",
				"/products/" + current.getId() + "/deactivate").doesNotContain("/cart/items");
		String detail = body(mvc.perform(get("/products/{id}", old.getId()))
				.andExpect(status().isOk()).andExpect(view().name("catalog/detail")).andReturn());
		assertThat(detail).contains("Ngừng bán", "3 bao", "/edit", "/activate", "Đã khóa bất biến")
				.doesNotContain("/cart/items");
	}

	@Test
	@WithMockUser(roles = "STAFF")
	void staffCanAddAvailableItemsIncludingOnTheExpiryDate() throws Exception {
		BonsaiProduct item = product("MVC-TODAY", businessTime.getTime().toLocalDate(), 7, false);
		String list = body(mvc.perform(get("/catalog").param("keyword", "  mvc-toDay  ")
						.param("category", "SOIL").param("plantType", "BONSAI").param("carePurpose", "REPOTTING_SOIL"))
				.andExpect(status().isOk()).andReturn());
		String detail = body(mvc.perform(get("/catalog/{id}", item.getId()))
				.andExpect(status().isOk()).andExpect(view().name("catalog/detail")).andReturn());
		for (String page : new String[] {list, detail}) {
			assertThat(page).contains("MVC-TODAY", "Đất trồng", "Bao 5 lít", "7 bao", "90.000 đ", "Dùng chung",
					"Thay đất & Cải tạo giá thể").doesNotContain("Đã hết hạn", "/edit", "Đã khóa bất biến", "/inventory");
			assertThat(cartForm(page)).contains("Thêm vào giỏ", "method=\"post\"", "name=\"productId\"",
					"value=\"" + item.getId() + "\"", "name=\"quantity\"")
					.containsPattern("name=\"_csrf\"[^>]*value=\"[^\"]+\"")
					.doesNotContainPattern("<button[^>]*type=\"submit\"[^>]*disabled");
		}
		String filteredReturnUrl = "/catalog?keyword=mvc-toDay&category=SOIL&plantType=BONSAI&carePurpose=REPOTTING_SOIL";
		assertThat(cartForm(list)).contains("name=\"returnUrl\"", "value=\"" + filteredReturnUrl + "\"");
		assertThat(cartForm(detail)).contains("name=\"returnUrl\"", "value=\"/catalog/" + item.getId() + "\"");
		String unfiltered = body(mvc.perform(get("/catalog")).andExpect(status().isOk()).andReturn());
		assertThat(cartForm(unfiltered)).contains("name=\"returnUrl\"", "value=\"/catalog\"");
		assertThat(detail).contains("min=\"1\"", "max=\"7\"", "Đất dùng để thay chậu");
	}

	@ParameterizedTest
	@ValueSource(booleans = {false, true})
	@WithMockUser(roles = "STAFF")
	void unavailableProductsStayVisibleWithDisabledCartButton(boolean expired) throws Exception {
		BonsaiProduct item = expired
				? product("MVC-EXPIRED", businessTime.getTime().toLocalDate().minusDays(1), 4, false)
				: product("MVC-EMPTY", null, 0, false);
		for (String path : new String[] {"/catalog?keyword=" + item.getProductCode(), "/catalog/" + item.getId()}) {
			String page = body(mvc.perform(get(path)).andExpect(status().isOk()).andReturn());
			assertThat(page).contains(expired ? "Đã hết hạn" : "Hết hàng", expired ? "4 bao" : "0 bao");
			assertThat(cartForm(page)).containsPattern("<button[^>]*type=\"submit\"[^>]*disabled");
			if (!expired) {
				assertThat(page).contains("Không áp dụng");
			}
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"/catalog", "/products"})
	@WithMockUser(roles = {"STAFF", "MANAGER"})
	void noResultsKeepsEverySelectedFilterAndResetsToTheCurrentPage(String path) throws Exception {
		String page = body(mvc.perform(get(path).param("keyword", "  not-found-34  ")
						.param("category", "SOIL").param("plantType", "ORCHID")
						.param("carePurpose", "NUTRITION").param("status", "INACTIVE"))
				.andExpect(status().isOk()).andReturn());
		assertThat(page).contains("Không tìm thấy sản phẩm", "value=\"not-found-34\"", "href=\"" + path + "\">Đặt lại");
		for (String filter : new String[] {"SOIL", "ORCHID", "NUTRITION"}) {
			assertThat(page).containsPattern("<option[^>]*value=\"" + filter + "\"[^>]*selected");
		}
		if (path.equals("/products")) {
			assertThat(page).containsPattern("<option[^>]*value=\"INACTIVE\"[^>]*selected");
		}
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void changingStatusRequiresCsrfAndPreservesStock() throws Exception {
		BonsaiProduct item = product("MVC-TOGGLE", null, 9, false);
		String path = "/products/" + item.getId();
		mvc.perform(post(path + "/deactivate")).andExpect(status().isForbidden());
		mvc.perform(post(path + "/deactivate").with(csrf()).with(user("clerk").roles("STAFF")))
				.andExpect(status().isForbidden());
		mvc.perform(post(path + "/deactivate").with(csrf())).andExpect(redirectedUrl("/products"));
		mvc.perform(post(path + "/deactivate").with(csrf())).andExpect(status().isConflict());
		mvc.perform(get("/catalog/{id}", item.getId()).with(user("clerk").roles("STAFF")))
				.andExpect(status().isNotFound());
		mvc.perform(post(path + "/activate").with(csrf())).andExpect(redirectedUrl("/products"));
		String page = body(mvc.perform(get("/catalog/{id}", item.getId()).with(user("clerk").roles("STAFF")))
				.andExpect(status().isOk()).andReturn());
		assertThat(page).contains("9 bao");
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void expiredItemCannotBeReactivated() throws Exception {
		BonsaiProduct expired = product("MVC-OLD-EXP", businessTime.getTime().toLocalDate().minusDays(1), 2, true);
		mvc.perform(post("/products/{id}/activate", expired.getId()).with(csrf())).andExpect(status().isBadRequest());
		mvc.perform(get("/catalog/{id}", expired.getId()).with(user("clerk").roles("STAFF")))
				.andExpect(status().isNotFound());
	}

	private BonsaiProduct product(String code, LocalDate expiry, int stock, boolean inactive) {
		return transactions.execute(status -> {
			BonsaiProduct product = new BonsaiProduct(code, "Đất Akadama " + code, BonsaiCurrencies.vnd(90_000),
					ProductCategory.SOIL, SaleUnit.SACK, "Bao 5 lít", Set.of(PlantType.GENERAL),
					Set.of(CarePurpose.REPOTTING_SOIL), expiry, "Đất dùng để thay chậu");
			if (inactive) {
				product.discontinue();
			}
			BonsaiProduct saved = catalog.save(product);
			createdProducts.add(saved);
			inventory.save(new UniqueInventoryItem(saved, Quantity.of(stock)));
			return saved;
		});
	}

	private static String cartForm(String page) {
		int action = page.indexOf("action=\"/cart/items\"");
		assertThat(action).as("Biểu mẫu thêm vào giỏ").isPositive();
		return page.substring(page.lastIndexOf("<form", action), page.indexOf("</form>", action));
	}

	private static String body(MvcResult result) throws Exception {
		return HtmlUtils.htmlUnescape(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
	}
}
