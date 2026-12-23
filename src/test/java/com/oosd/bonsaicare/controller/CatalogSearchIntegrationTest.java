package com.oosd.bonsaicare.controller;

import static com.oosd.bonsaicare.model.CarePurpose.PRUNING_SHAPING;
import static com.oosd.bonsaicare.model.CarePurpose.REPOTTING_SOIL;
import static com.oosd.bonsaicare.model.PlantType.BONSAI;
import static com.oosd.bonsaicare.model.PlantType.GENERAL;
import static com.oosd.bonsaicare.model.PlantType.ORCHID;
import static com.oosd.bonsaicare.model.ProductCategory.PRUNING_TOOL;
import static com.oosd.bonsaicare.model.ProductCategory.SOIL;
import static com.oosd.bonsaicare.model.ProductCategory.WATERING_CAN;
import static com.oosd.bonsaicare.model.ProductStatus.ACTIVE;
import static com.oosd.bonsaicare.model.ProductStatus.INACTIVE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.time.BusinessTime;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.HtmlUtils;

import com.oosd.bonsaicare.dto.CatalogSearchCriteria;
import com.oosd.bonsaicare.dto.CatalogSearchResult;
import com.oosd.bonsaicare.dto.ProductDetailView;
import com.oosd.bonsaicare.model.BonsaiCurrencies;
import com.oosd.bonsaicare.model.BonsaiOrder;
import com.oosd.bonsaicare.model.BonsaiPaymentMethod;
import com.oosd.bonsaicare.model.BonsaiProduct;
import com.oosd.bonsaicare.model.CarePurpose;
import com.oosd.bonsaicare.model.OrderItemSnapshot;
import com.oosd.bonsaicare.model.PaymentMethodType;
import com.oosd.bonsaicare.model.PaymentStatus;
import com.oosd.bonsaicare.model.PlantType;
import com.oosd.bonsaicare.model.ProductCategory;
import com.oosd.bonsaicare.model.ProductStatus;
import com.oosd.bonsaicare.model.SaleUnit;
import com.oosd.bonsaicare.repository.BonsaiCatalog;

/** US-05. Mỗi yêu cầu MVC chạy ngoài giao dịch chuẩn bị dữ liệu để kiểm tra open-in-view=false. */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(username = "staff1", roles = "STAFF")
class CatalogSearchIntegrationTest {

	private static final String NO_RESULTS = "Không tìm thấy sản phẩm nào phù hợp với tiêu chí đã chọn.";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private BonsaiCatalog catalog;

	@Autowired
	private UniqueInventory<UniqueInventoryItem> inventory;

	@Autowired
	private OrderManagement<BonsaiOrder> orders;

	@Autowired
	private UserAccountManagement accounts;

	@Autowired
	private BusinessTime businessTime;

	@Autowired
	private TransactionTemplate transactions;

	private final String prefix = "CSIT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
	private final List<BonsaiProduct> createdProducts = new ArrayList<>();
	private BonsaiOrder createdOrder;

	@AfterEach
	void tearDown() {
		businessTime.reset();
		transactions.executeWithoutResult(tx -> {
			if (createdOrder != null) {
				orders.get(createdOrder.getId()).ifPresent(orders::delete);
			}
			for (BonsaiProduct product : createdProducts) {
				inventory.findByProductIdentifier(product.getId()).ifPresent(inventory::delete);
				catalog.findById(product.getId()).ifPresent(catalog::delete);
			}
		});
	}

	@Test
	void tcPrd07_deactivationPreservesCompletedOrderAndHidesProductFromStaff() throws Exception {
		BonsaiProduct sold = tool("SOLD", "Kéo tỉa đã bán", ACTIVE);
		BonsaiProduct current = tool("NEW", "Kéo tỉa mẫu mới", ACTIVE);
		createdOrder = completeSale(sold);

		MvcResult before = mvc.perform(get("/catalog/{id}", sold.getId()))
				.andExpect(status().isOk()).andExpect(view().name("catalog/detail")).andReturn();
		assertThat(html(before)).contains(sold.getProductCode(), sold.getName());

		mvc.perform(post("/products/{id}/deactivate", sold.getId())
						.with(user("manager").roles("MANAGER")).with(csrf()))
				.andExpect(status().isFound()).andExpect(redirectedUrl("/products"));
		assertThat(catalog.findById(sold.getId()).orElseThrow().getBusinessStatus()).isEqualTo(INACTIVE);

		transactions.executeWithoutResult(tx -> {
			BonsaiOrder reloaded = orders.get(createdOrder.getId()).orElseThrow();
			assertThat(reloaded.getOrderStatus()).isEqualTo(OrderStatus.COMPLETED);
			assertThat(reloaded.getItemSnapshots()).singleElement().satisfies(snapshot -> {
				assertThat(snapshot.getProductId()).isEqualTo(sold.getId());
				assertThat(snapshot.getProductCode()).isEqualTo(sold.getProductCode());
				assertThat(snapshot.getProductName()).isEqualTo(sold.getName());
				assertThat(snapshot.getUnitPriceAtSale()).isEqualTo(sold.getPriceVnd());
				assertThat(snapshot.getQuantity()).isEqualTo(1);
			});
		});

		MvcResult search = mvc.perform(get("/catalog").param("keyword", sold.getProductCode()))
				.andExpect(status().isOk()).andReturn();
		assertThat(result(search).products()).isEmpty();
		assertThat(html(search)).contains(NO_RESULTS).doesNotContain(sold.getName(), "/catalog/" + sold.getId());

		MvcResult forced = mvc.perform(get("/catalog").param("status", "INACTIVE"))
				.andExpect(status().isOk()).andReturn();
		CatalogSearchResult counter = result(forced);
		assertThat(counter.criteria().status()).isEqualTo(ACTIVE);
		assertThat(counter.products()).extracting(ProductDetailView::businessStatus).containsOnly(ACTIVE);
		assertThat(counter.products()).extracting(ProductDetailView::productCode)
				.contains(current.getProductCode()).doesNotContain(sold.getProductCode());
		assertThat(html(forced)).contains(current.getProductCode()).doesNotContain(sold.getProductCode());
		mvc.perform(get("/catalog/{id}", sold.getId())).andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void tcPrd07_managerCanSeeInactiveProductsOnlyInManagementViews() throws Exception {
		BonsaiProduct current = tool("NEW", "Kéo cắt lá", ACTIVE);
		BonsaiProduct old = tool("OLD", "Kéo cắt lá ngừng bán", INACTIVE);

		mvc.perform(get("/catalog")).andExpect(status().isForbidden());
		mvc.perform(get("/catalog/{id}", current.getId())).andExpect(status().isForbidden());
		mvc.perform(get("/catalog/{id}", old.getId())).andExpect(status().isForbidden());

		MvcResult list = mvc.perform(get("/products"))
				.andExpect(status().isOk()).andExpect(view().name("catalog/manage")).andReturn();
		assertThat(result(list).products()).extracting(ProductDetailView::productCode)
				.contains(current.getProductCode(), old.getProductCode());
		assertThat(html(list)).contains(current.getProductCode(), old.getProductCode());
		MvcResult detail = mvc.perform(get("/products/{id}", old.getId()))
				.andExpect(status().isOk()).andExpect(view().name("catalog/detail")).andReturn();
		assertThat(html(detail)).contains(old.getProductCode(), old.getName(), "Ngừng bán");
	}

	@Test
	void tcPrd09_staffSearchesPartialCodeAndAccentedNameIgnoringCaseAndOuterSpaces() throws Exception {
		BonsaiProduct match = tool("KEO-09", "Kéo tỉa cành Nhật Bản", ACTIVE);
		BonsaiProduct inactive = tool("KEO-OLD", "Kéo tỉa cành mẫu cũ", INACTIVE);
		BonsaiProduct other = tool("DAO", "Dao ghép cây", ACTIVE);

		for (String query : List.of("  " + prefix.toLowerCase(Locale.ROOT) + "-keo  ", "   kÉo TỉA cÀnH   ")) {
			MvcResult page = mvc.perform(get("/catalog").param("keyword", query))
					.andExpect(status().isOk()).andExpect(view().name("catalog/list")).andReturn();
			CatalogSearchResult search = result(page);
			assertThat(search.criteria().keyword()).isEqualTo(query.trim());
			assertThat(search.products()).extracting(ProductDetailView::productCode)
					.filteredOn(code -> code.startsWith(prefix)).containsExactly(match.getProductCode());
			String body = html(page);
			assertKeyword(body, query.trim());
			assertThat(body).contains(match.getProductCode(), match.getName())
					.doesNotContain(inactive.getProductCode(), other.getProductCode());
		}
	}

	@Test
	void tcPrd10_generalMatchesBonsaiOnlyWhenAllOtherFiltersAndKeywordMatch() throws Exception {
		BonsaiProduct bonsai = tool("EX-1", "Kéo bonsai", ACTIVE);
		BonsaiProduct general = product("EX-2", "Kéo đa năng", PRUNING_TOOL, GENERAL, PRUNING_SHAPING, ACTIVE);
		BonsaiProduct purpose = product("EX-3", "Kéo cắt rễ", PRUNING_TOOL, GENERAL, REPOTTING_SOIL, ACTIVE);
		BonsaiProduct category = product("EX-4", "Bình tưới", WATERING_CAN, GENERAL, PRUNING_SHAPING, ACTIVE);
		BonsaiProduct plant = product("EX-5", "Kéo tỉa lan", PRUNING_TOOL, ORCHID, PRUNING_SHAPING, ACTIVE);
		BonsaiProduct inactive = tool("EX-6", "Kéo bonsai cũ", INACTIVE);
		BonsaiProduct unrelated = tool("OTHER", "Kéo khác mã", ACTIVE);

		MvcResult page = mvc.perform(get("/catalog").param("keyword", prefix + "-EX")
						.param("category", "PRUNING_TOOL").param("plantType", "BONSAI")
						.param("carePurpose", "PRUNING_SHAPING"))
				.andExpect(status().isOk()).andReturn();
		assertThat(result(page).products()).extracting(ProductDetailView::productCode)
				.containsExactlyInAnyOrder(bonsai.getProductCode(), general.getProductCode());
		assertThat(html(page)).contains(bonsai.getProductCode(), general.getProductCode())
				.doesNotContain(purpose.getProductCode(), category.getProductCode(), plant.getProductCode(),
						inactive.getProductCode(), unrelated.getProductCode());
	}

	@Test
	@WithMockUser(roles = "MANAGER")
	void tcPrd10_managerCannotCreateProductForBothGeneralAndBonsai() throws Exception {
		String code = prefix + "-MIX";
		MvcResult page = mvc.perform(post("/products").with(csrf())
						.param("productCode", code).param("name", "Kéo cắt lá").param("price", "90000")
						.param("category", "PRUNING_TOOL").param("saleUnit", "PIECE").param("packagingSpec", "Hộp 1 cái")
						.param("suitablePlantTypes", "GENERAL", "BONSAI").param("carePurposes", "PRUNING_SHAPING"))
				.andExpect(status().isBadRequest()).andExpect(view().name("catalog/form"))
				.andExpect(model().attributeHasFieldErrors("form", "suitablePlantTypes"))
				.andExpect(model().attribute("errorMessage", containsString("Dùng chung"))).andReturn();
		assertThat(html(page)).contains("'Dùng chung' không được chọn kèm loại cây cụ thể");
		assertThat(catalog.existsByProductCode(code)).isFalse();
	}

	@Test
	void tcPrd11_emptyResultKeepsAllSelectionsAndResetRestoresOnlyActiveProducts() throws Exception {
		BonsaiProduct tool = product("TOOL", "Kéo cắt lan", PRUNING_TOOL, ORCHID, PRUNING_SHAPING, ACTIVE);
		BonsaiProduct soil = product("SOIL", "Đất trồng lan", SOIL, ORCHID, REPOTTING_SOIL, ACTIVE);
		BonsaiProduct old = product("OLD", "Đất ngừng bán", SOIL, ORCHID, PRUNING_SHAPING, INACTIVE);

		MvcResult empty = mvc.perform(get("/catalog").param("keyword", "  " + prefix + "  ")
						.param("category", "SOIL").param("plantType", "ORCHID").param("carePurpose", "PRUNING_SHAPING"))
				.andExpect(status().isOk()).andReturn();
		CatalogSearchResult filtered = result(empty);
		assertThat(filtered.products()).isEmpty();
		assertThat(filtered.criteria()).isEqualTo(new CatalogSearchCriteria(prefix, SOIL, ORCHID, PRUNING_SHAPING, ACTIVE));
		String body = html(empty);
		assertThat(body).contains(NO_RESULTS, "href=\"/catalog\">Đặt lại");
		assertKeyword(body, prefix);
		for (String option : List.of("SOIL", "ORCHID", "PRUNING_SHAPING")) {
			assertThat(body).containsPattern("<option\\b(?=[^>]*value=\"" + option + "\")[^>]*\\bselected\\b");
		}

		MvcResult reset = mvc.perform(get("/catalog")).andExpect(status().isOk()).andReturn();
		CatalogSearchResult restored = result(reset);
		assertThat(restored.criteria()).isEqualTo(new CatalogSearchCriteria("", null, null, null, ACTIVE));
		assertThat(restored.products()).extracting(ProductDetailView::businessStatus).containsOnly(ACTIVE);
		assertThat(restored.products()).extracting(ProductDetailView::productCode)
				.contains(tool.getProductCode(), soil.getProductCode()).doesNotContain(old.getProductCode());
		assertThat(html(reset)).contains(tool.getProductCode(), soil.getProductCode())
				.doesNotContain(old.getProductCode(), NO_RESULTS);
	}

	@Test
	void tcPrd11_invalidPlantTypeShowsWarningAndKeepsValidFilters() throws Exception {
		MvcResult page = mvc.perform(get("/catalog").param("plantType", "INVALID_VALUE")
						.param("category", "SOIL").param("keyword", prefix))
				.andExpect(status().isOk()).andExpect(model().attributeExists("filterWarning")).andReturn();
		assertThat(result(page).criteria()).isEqualTo(new CatalogSearchCriteria(prefix, SOIL, null, null, ACTIVE));
		assertThat(html(page)).contains("Một số tiêu chí lọc không hợp lệ đã được bỏ qua.");
	}

	private BonsaiProduct tool(String suffix, String name, ProductStatus status) {
		return product(suffix, name, PRUNING_TOOL, BONSAI, PRUNING_SHAPING, status);
	}

	private BonsaiProduct product(String suffix, String name, ProductCategory category, PlantType plant,
			CarePurpose purpose, ProductStatus status) {
		BonsaiProduct saved = transactions.execute(tx -> {
			BonsaiProduct product = new BonsaiProduct(prefix + "-" + suffix, name, BonsaiCurrencies.vnd(90_000),
					category, category == SOIL ? SaleUnit.SACK : SaleUnit.PIECE, category == SOIL ? "Bao 5 lít" : "1 cái",
					Set.of(plant), Set.of(purpose), null, null);
			if (status == INACTIVE) {
				product.discontinue();
			}
			BonsaiProduct item = catalog.save(product);
			inventory.save(new UniqueInventoryItem(item, Quantity.of(5)));
			return item;
		});
		createdProducts.add(saved);
		return saved;
	}

	private BonsaiOrder completeSale(BonsaiProduct product) {
		return transactions.execute(tx -> {
			UserAccount staff = accounts.findByUsername("staff1").orElseThrow();
			BonsaiOrder order = new BonsaiOrder(null, staff.getId(), staff.getUsername(), null, null,
					new BonsaiPaymentMethod(PaymentMethodType.CASH, "Tiền mặt tại quầy", "CASH"),
					PaymentStatus.PAID, UUID.randomUUID().toString(), "method=CASH;received=" + product.getPriceVnd(),
					product.getPriceVnd(), null, null, 0L, null);
			Cart cart = new Cart();
			cart.addOrUpdateItem(product, Quantity.of(1));
			cart.addItemsTo(order);
			order.addItemSnapshot(OrderItemSnapshot.fromProduct(product, 1));
			order = orders.save(order);
			orders.payOrder(order);
			orders.completeOrder(order);
			order.markCompletedAt(businessTime.getTime());
			return orders.save(order);
		});
	}

	private static CatalogSearchResult result(MvcResult page) {
		var view = page.getModelAndView();
		assertThat(view).isNotNull();
		CatalogSearchResult result = (CatalogSearchResult) view.getModel().get("result");
		assertThat(result).isNotNull();
		assertThat(view.getModel().get("criteria")).isEqualTo(result.criteria());
		return result;
	}

	private static String html(MvcResult page) throws Exception {
		return HtmlUtils.htmlUnescape(page.getResponse().getContentAsString(StandardCharsets.UTF_8));
	}

	private static void assertKeyword(String html, String keyword) {
		assertThat(html).containsPattern("<input\\b(?=[^>]*name=\"keyword\")[^>]*value=\"" + Pattern.quote(keyword) + "\"");
	}
}
