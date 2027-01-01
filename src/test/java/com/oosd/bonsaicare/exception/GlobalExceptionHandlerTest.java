package com.oosd.bonsaicare.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.RequestDispatcher;

class GlobalExceptionHandlerTest {

	private MockMvc standaloneMockMvc;

	@BeforeEach
	void setUp() {
		this.standaloneMockMvc = MockMvcBuilders
				.standaloneSetup(new FaultyController())
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@AfterEach
	void clearSecurityContext() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void newExceptionsMatchSddErrorCodesAndHierarchy() {
		ProductAlreadyInactiveException alreadyInactive = new ProductAlreadyInactiveException("Đã ngừng bán.");
		assertThat(alreadyInactive).isInstanceOf(BusinessRuleException.class);
		assertThat(alreadyInactive.getErrorCode()).isEqualTo("PRODUCT_ALREADY_INACTIVE");

		ProductNotSellableException notSellable = new ProductNotSellableException("Không thể bán.");
		assertThat(notSellable).isInstanceOf(BusinessRuleException.class);
		assertThat(notSellable.getErrorCode()).isEqualTo("PRODUCT_NOT_SELLABLE");

		InsufficientStockException insufficientStock = new InsufficientStockException("Hết hàng.");
		assertThat(insufficientStock).isInstanceOf(BusinessRuleException.class);
		assertThat(insufficientStock.getErrorCode()).isEqualTo("INSUFFICIENT_STOCK");

		InvalidPaymentException invalidPayment = new InvalidPaymentException("receivedAmount", "Tiền khách đưa không đủ.");
		assertThat(invalidPayment).isInstanceOf(BusinessRuleException.class);
		assertThat(invalidPayment.getErrorCode()).isEqualTo("INVALID_PAYMENT");
		assertThat(invalidPayment.getField()).isEqualTo("receivedAmount");

		PriceChangedException priceChanged = new PriceChangedException("Giá đã thay đổi.");
		assertThat(priceChanged).isInstanceOf(BusinessRuleException.class);
		assertThat(priceChanged.getErrorCode()).isEqualTo("PRICE_CHANGED");

		InvalidVoucherException invalidVoucher = new InvalidVoucherException("Mã voucher không hợp lệ.");
		assertThat(invalidVoucher).isInstanceOf(BusinessRuleException.class);
		assertThat(invalidVoucher.getErrorCode()).isEqualTo("INVALID_VOUCHER");

		InventoryRestockException restockEx = new InventoryRestockException(
				InventoryRestockException.CODE_INVALID_QUANTITY, "quantity", "Số lượng không hợp lệ.");
		assertThat(restockEx).isInstanceOf(BusinessRuleException.class);
		assertThat(restockEx.getErrorCode()).isEqualTo("INVALID_RESTOCK_QUANTITY");
		assertThat(restockEx.getField()).isEqualTo("quantity");

		ResourceNotFoundException notFound = new ResourceNotFoundException("Không tìm thấy tài nguyên.");
		assertThat(notFound).isInstanceOf(BusinessRuleException.class);
		assertThat(notFound.getErrorCode()).isEqualTo("RESOURCE_NOT_FOUND");
	}

	@Test
	void handlesNotFoundExceptionsWith404AndError404View() throws Exception {
		standaloneMockMvc.perform(get("/test/resource-not-found"))
				.andExpect(status().isNotFound())
				.andExpect(view().name("error/404"))
				.andExpect(model().attribute("statusCode", 404))
				.andExpect(model().attribute("errorCode", "RESOURCE_NOT_FOUND"))
				.andExpect(model().attribute("errorMessage", "Không tìm thấy tài nguyên mẫu."));

		standaloneMockMvc.perform(get("/test/product-not-found"))
				.andExpect(status().isNotFound())
				.andExpect(view().name("error/404"))
				.andExpect(model().attribute("errorCode", "PRODUCT_NOT_FOUND"));

		standaloneMockMvc.perform(get("/test/order-not-found"))
				.andExpect(status().isNotFound())
				.andExpect(view().name("error/404"))
				.andExpect(model().attribute("errorCode", "ORDER_NOT_FOUND"));

		standaloneMockMvc.perform(get("/test/no-resource"))
				.andExpect(status().isNotFound())
				.andExpect(view().name("error/404"))
				.andExpect(model().attribute("statusCode", 404));
	}

	@Test
	void handlesBusinessRuleExceptionsWith400And409Statuses() throws Exception {
		standaloneMockMvc.perform(get("/test/product-not-sellable"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("error/business"))
				.andExpect(model().attribute("statusCode", 400))
				.andExpect(model().attribute("errorCode", "PRODUCT_NOT_SELLABLE"));

		standaloneMockMvc.perform(get("/test/invalid-payment"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("error/business"))
				.andExpect(model().attribute("statusCode", 400))
				.andExpect(model().attribute("errorCode", "INVALID_PAYMENT"));

		standaloneMockMvc.perform(get("/test/already-inactive"))
				.andExpect(status().isConflict())
				.andExpect(view().name("error/business"))
				.andExpect(model().attribute("statusCode", 409))
				.andExpect(model().attribute("errorCode", "PRODUCT_ALREADY_INACTIVE"));

		standaloneMockMvc.perform(get("/test/insufficient-stock"))
				.andExpect(status().isConflict())
				.andExpect(view().name("error/business"))
				.andExpect(model().attribute("statusCode", 409))
				.andExpect(model().attribute("errorCode", "INSUFFICIENT_STOCK"));

		standaloneMockMvc.perform(get("/test/price-changed"))
				.andExpect(status().isConflict())
				.andExpect(view().name("error/business"))
				.andExpect(model().attribute("statusCode", 409))
				.andExpect(model().attribute("errorCode", "PRICE_CHANGED"));

		standaloneMockMvc.perform(get("/test/invalid-voucher"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("error/business"))
				.andExpect(model().attribute("statusCode", 400))
				.andExpect(model().attribute("errorCode", "INVALID_VOUCHER"));

		standaloneMockMvc.perform(get("/test/inventory-restock"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("error/business"))
				.andExpect(model().attribute("statusCode", 400))
				.andExpect(model().attribute("errorCode", "INVALID_RESTOCK_QUANTITY"));
	}

	@Test
	void handlesAccessDeniedAndAuthorizationDeniedWith403() throws Exception {
		SecurityContextHolder.getContext().setAuthentication(
				UsernamePasswordAuthenticationToken.authenticated(
						"staff1", "N/A", List.of(new SimpleGrantedAuthority("ROLE_STAFF"))));

		standaloneMockMvc.perform(get("/test/access-denied"))
				.andExpect(status().isForbidden())
				.andExpect(view().name("error/403"))
				.andExpect(model().attribute("statusCode", 403))
				.andExpect(model().attribute("errorCode", "ACCESS_DENIED"));

		standaloneMockMvc.perform(get("/test/authorization-denied"))
				.andExpect(status().isForbidden())
				.andExpect(view().name("error/403"))
				.andExpect(model().attribute("statusCode", 403))
				.andExpect(model().attribute("errorCode", "ACCESS_DENIED"));
	}

	@Test
	void rethrowsAccessDeniedWhenUnauthenticatedOrAnonymous() {
		GlobalExceptionHandler handler = new GlobalExceptionHandler();
		AccessDeniedException ex = new AuthorizationDeniedException("Cần đăng nhập.");

		SecurityContextHolder.clearContext();
		assertThatThrownBy(() -> handler.handleAccessDenied(
				ex, new MockHttpServletRequest(), new MockHttpServletResponse(), new ExtendedModelMap()))
				.isSameAs(ex);

		SecurityContextHolder.getContext().setAuthentication(
				new AnonymousAuthenticationToken(
						"key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
		assertThatThrownBy(() -> handler.handleAccessDenied(
				ex, new MockHttpServletRequest(), new MockHttpServletResponse(), new ExtendedModelMap()))
				.isSameAs(ex);
	}

	@Test
	void preservesHttp4xxStatusesForStandardSpringMvcExceptions() throws Exception {
		standaloneMockMvc.perform(post("/test/typed").param("count", "1"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(view().name("error/business"))
				.andExpect(model().attribute("statusCode", 405))
				.andExpect(model().attribute("errorCode", "REQUEST_ERROR"))
				.andExpect(model().attribute("errorMessage", "Phương thức yêu cầu không được hỗ trợ."));

		standaloneMockMvc.perform(get("/test/typed"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("error/business"))
				.andExpect(model().attribute("statusCode", 400))
				.andExpect(model().attribute("errorCode", "REQUEST_ERROR"));
	}

	@Test
	void handlesTypeMismatchAndResponseStatusExceptions() throws Exception {
		standaloneMockMvc.perform(get("/test/typed").param("count", "abc"))
				.andExpect(status().isBadRequest())
				.andExpect(view().name("error/business"))
				.andExpect(model().attribute("statusCode", 400))
				.andExpect(model().attribute("errorCode", "INVALID_PARAMETER"));

		standaloneMockMvc.perform(get("/test/response-status/404"))
				.andExpect(status().isNotFound())
				.andExpect(view().name("error/404"))
				.andExpect(model().attribute("statusCode", 404));

		standaloneMockMvc.perform(get("/test/response-status/403"))
				.andExpect(status().isForbidden())
				.andExpect(view().name("error/403"))
				.andExpect(model().attribute("statusCode", 403));

		standaloneMockMvc.perform(get("/test/response-status/500"))
				.andExpect(status().isInternalServerError())
				.andExpect(view().name("error/500"))
				.andExpect(model().attribute("statusCode", 500));
	}

	@Test
	void handlesUnexpectedExceptionWith500AndHidesInternalDetails() throws Exception {
		standaloneMockMvc.perform(get("/test/unexpected"))
				.andExpect(status().isInternalServerError())
				.andExpect(view().name("error/500"))
				.andExpect(model().attribute("statusCode", 500))
				.andExpect(model().attribute("errorCode", "INTERNAL_ERROR"))
				.andExpect(model().attribute("errorMessage",
						"Hệ thống đang gặp sự cố. Vui lòng thử lại sau hoặc liên hệ quản lý."));
	}

	@Controller
	static class FaultyController {

		@GetMapping("/test/resource-not-found")
		String resourceNotFound() {
			throw new ResourceNotFoundException("Không tìm thấy tài nguyên mẫu.");
		}

		@GetMapping("/test/product-not-found")
		String productNotFound() {
			throw new ProductNotFoundException("Không tìm thấy sản phẩm.");
		}

		@GetMapping("/test/order-not-found")
		String orderNotFound() {
			throw new OrderNotFoundException("Không tìm thấy đơn hàng.");
		}

		@GetMapping("/test/no-resource")
		String noResource() throws NoResourceFoundException {
			throw new NoResourceFoundException(HttpMethod.GET, "/missing", "/missing");
		}

		@GetMapping("/test/product-not-sellable")
		String productNotSellable() {
			throw new ProductNotSellableException("Sản phẩm đang ngừng kinh doanh.");
		}

		@GetMapping("/test/invalid-payment")
		String invalidPayment() {
			throw new InvalidPaymentException("receivedAmount", "Số tiền khách đưa chưa đủ.");
		}

		@GetMapping("/test/already-inactive")
		String alreadyInactive() {
			throw new ProductAlreadyInactiveException("Sản phẩm đã ngừng kinh doanh trước đó.");
		}

		@GetMapping("/test/insufficient-stock")
		String insufficientStock() {
			throw new InsufficientStockException("Tồn kho chỉ còn 2 sản phẩm.");
		}

		@GetMapping("/test/price-changed")
		String priceChanged() {
			throw new PriceChangedException("Giá sản phẩm đã cập nhật từ 80.000 đ sang 90.000 đ.");
		}

		@GetMapping("/test/invalid-voucher")
		String invalidVoucher() {
			throw new InvalidVoucherException("Mã voucher không tồn tại hoặc đã hết hạn.");
		}

		@GetMapping("/test/inventory-restock")
		String inventoryRestock() {
			throw new InventoryRestockException(
					InventoryRestockException.CODE_INVALID_QUANTITY,
					"quantity",
					"Số lượng nhập kho phải lớn hơn 0.");
		}

		@GetMapping("/test/access-denied")
		String accessDenied() {
			throw new AccessDeniedException("Không có quyền truy cập.");
		}

		@GetMapping("/test/authorization-denied")
		String authorizationDenied() {
			throw new AuthorizationDeniedException("Bị từ chối bởi @PreAuthorize.");
		}

		@GetMapping("/test/typed")
		String typedParam(@RequestParam("count") int count) {
			return "index";
		}

		@GetMapping("/test/response-status/{code}")
		String responseStatus(@PathVariable("code") int code) {
			throw new ResponseStatusException(HttpStatus.valueOf(code), "Lỗi theo mã HTTP " + code);
		}

		@GetMapping("/test/unexpected")
		String unexpected() {
			throw new IllegalStateException("SECRET_DB_PASSWORD_123 SELECT * FROM users");
		}

	}

	@TestConfiguration
	static class MethodSecurityTestConfig {

		@Controller
		static class PreAuthorizedProbeController {

			@GetMapping("/images/probe-protected-method")
			@PreAuthorize("hasRole('MANAGER')")
			String protectedMethod() {
				return "index";
			}

		}

	}

	@Nested
	@SpringBootTest
	@AutoConfigureMockMvc
	@ActiveProfiles("test")
	@Import(MethodSecurityTestConfig.PreAuthorizedProbeController.class)
	class ErrorPagesIntegrationTests {

		@Autowired
		private MockMvc mockMvc;

		@Test
		void preAuthorizeAccessDeniedForAnonymousRedirectsToLogin() throws Exception {
			mockMvc.perform(get("/images/probe-protected-method"))
					.andExpect(status().is3xxRedirection())
					.andExpect(redirectedUrl("/login"));
		}

		@Test
		void preAuthorizeAccessDeniedForAuthenticatedUserReturns403() throws Exception {
			mockMvc.perform(get("/images/probe-protected-method").with(user("staff1").roles("STAFF")))
					.andExpect(status().isForbidden())
					.andExpect(view().name("error/403"))
					.andExpect(content().string(allOf(
							containsString("403"),
							containsString("Bạn không có quyền truy cập"))));
		}

		@Test
		void urlFilterAccessDeniedForwardsToErrorWithStatus403AttributeAndRenders403Page() throws Exception {
			mockMvc.perform(get("/products").with(user("staff1").roles("STAFF")))
					.andExpect(status().isForbidden())
					.andExpect(forwardedUrl("/error"))
					.andExpect(request().attribute(RequestDispatcher.ERROR_STATUS_CODE, 403));

			mockMvc.perform(get("/error")
							.accept(MediaType.TEXT_HTML)
							.with(user("staff1").roles("STAFF"))
							.with(request -> {
								request.setDispatcherType(DispatcherType.FORWARD);
								return request;
							})
							.requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 403)
							.requestAttr(RequestDispatcher.ERROR_REQUEST_URI, "/products"))
					.andExpect(status().isForbidden())
					.andExpect(content().string(allOf(
							containsString("403"),
							containsString("Bạn không có quyền truy cập"),
							containsString("href=\"/\""),
							containsString("/css/bootstrap.min.css"),
							not(containsString("Đã xảy ra sự cố hệ thống")),
							not(containsString("Exception")))));
		}

		@Test
		void unmappedRouteRendersVietnamese404PageWithoutStackTrace() throws Exception {
			mockMvc.perform(get("/khong-ton-tai-abc").with(user("staff1").roles("STAFF")))
					.andExpect(status().isNotFound())
					.andExpect(view().name("error/404"))
					.andExpect(content().string(allOf(
							containsString("404"),
							containsString("Không tìm thấy nội dung"),
							containsString("href=\"/\""),
							containsString("/css/bootstrap.min.css"),
							not(containsString("NoResourceFoundException")),
							not(containsString("at com.oosd")))));
		}

		@Test
		void error500PageRendersVietnameseMessageWithoutStackTrace() throws Exception {
			mockMvc.perform(get("/error")
							.accept(MediaType.TEXT_HTML)
							.requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500)
							.requestAttr(RequestDispatcher.ERROR_MESSAGE, "SECRET_DB_PASSWORD_123"))
					.andExpect(status().isInternalServerError())
					.andExpect(content().string(allOf(
							containsString("500"),
							containsString("Đã xảy ra sự cố hệ thống"),
							containsString("href=\"/\""),
							containsString("/css/bootstrap.min.css"),
							not(containsString("SECRET_DB_PASSWORD_123")),
							not(containsString("at com.oosd")))));
		}

	}

}
