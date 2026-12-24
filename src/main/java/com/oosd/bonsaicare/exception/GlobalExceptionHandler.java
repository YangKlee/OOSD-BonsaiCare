package com.oosd.bonsaicare.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Bộ xử lý ngoại lệ tập trung cho toàn bộ tầng Web MVC (TASK-15, SDD §6.3, NFR-01, NFR-02).
 *
 * <p>Đặt {@link Ordered#LOWEST_PRECEDENCE} để các {@code @ExceptionHandler} cục bộ trong từng
 * controller (ví dụ {@code OrderController}) hoặc advice chuyên biệt luôn được ưu tiên. Mọi phản hồi
 * HTML đều dùng thông điệp tiếng Việt thân thiện, không lộ stack trace hay thông tin nhạy cảm.
 */
@ControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalExceptionHandler {

	private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private static final String VIEW_FORBIDDEN = "error/403";
	private static final String VIEW_NOT_FOUND = "error/404";
	private static final String VIEW_SERVER_ERROR = "error/500";
	private static final String VIEW_BUSINESS_ERROR = "error/business";

	private static final String DEFAULT_FORBIDDEN_MESSAGE = "Tài khoản của bạn không có quyền xem nội dung này.";
	private static final String DEFAULT_NOT_FOUND_MESSAGE = "Trang bạn muốn xem không tồn tại hoặc đường dẫn không đúng.";
	private static final String DEFAULT_BAD_PARAM_MESSAGE = "Tham số yêu cầu không đúng định dạng.";
	private static final String DEFAULT_INTERNAL_MESSAGE = "Hệ thống đang gặp sự cố. Vui lòng thử lại sau hoặc liên hệ quản lý.";

	/**
	 * Xử lý các ngoại lệ không tìm thấy tài nguyên/nghiệp vụ (HTTP 404).
	 *
	 * @param ex ngoại lệ không tìm thấy
	 * @param request request hiện tại dùng để ghi log an toàn
	 * @param response response để gắn mã trạng thái HTTP 404
	 * @param model model truyền thông điệp tiếng Việt xuống view {@code error/404}
	 * @return tên view {@code error/404}
	 */
	@ExceptionHandler({
			ResourceNotFoundException.class,
			ProductNotFoundException.class,
			OrderNotFoundException.class
	})
	public String handleNotFound(
			RuntimeException ex,
			HttpServletRequest request,
			HttpServletResponse response,
			Model model) {
		String errorCode = resolveNotFoundCode(ex);
		LOG.warn("Không tìm thấy tài nguyên [{}] tại {} {}", errorCode, request.getMethod(), request.getRequestURI());
		response.setStatus(HttpStatus.NOT_FOUND.value());
		populateErrorModel(model, HttpStatus.NOT_FOUND.value(), errorCode, safeMessage(ex.getMessage(), DEFAULT_NOT_FOUND_MESSAGE));
		return VIEW_NOT_FOUND;
	}

	/**
	 * Xử lý các ngoại lệ vi phạm quy tắc nghiệp vụ không được controller bắt cục bộ (HTTP 400 / 409).
	 *
	 * @param ex ngoại lệ nghiệp vụ kế thừa {@link BusinessRuleException}
	 * @param request request hiện tại dùng để ghi log an toàn
	 * @param response response để gắn mã HTTP suy ra từ {@link ResponseStatus} (mặc định 400)
	 * @param model model truyền mã lỗi và thông điệp tiếng Việt xuống view {@code error/business}
	 * @return tên view {@code error/business}
	 */
	@ExceptionHandler(BusinessRuleException.class)
	public String handleBusinessRule(
			BusinessRuleException ex,
			HttpServletRequest request,
			HttpServletResponse response,
			Model model) {
		HttpStatus status = resolveBusinessStatus(ex);
		LOG.warn("Vi phạm quy tắc nghiệp vụ [{}] (HTTP {}) tại {} {}",
				ex.getErrorCode(), status.value(), request.getMethod(), request.getRequestURI());
		response.setStatus(status.value());
		populateErrorModel(
				model,
				status.value(),
				ex.getErrorCode(),
				safeMessage(ex.getMessage(), "Yêu cầu không hợp lệ. Vui lòng kiểm tra lại dữ liệu."));
		return VIEW_BUSINESS_ERROR;
	}

	/**
	 * Xử lý từ chối truy cập từ tầng Method Security ({@code @PreAuthorize}), bao gồm cả
	 * {@code AuthorizationDeniedException} (lớp con của {@link AccessDeniedException} trong Spring Security 7).
	 *
	 * @param ex ngoại lệ từ chối quyền truy cập
	 * @param request request hiện tại dùng để ghi log an toàn
	 * @param response response để gắn mã trạng thái HTTP 403
	 * @param model model truyền thông điệp xuống view {@code error/403}
	 * @return tên view {@code error/403}
	 */
	@ExceptionHandler(AccessDeniedException.class)
	public String handleAccessDenied(
			AccessDeniedException ex,
			HttpServletRequest request,
			HttpServletResponse response,
			Model model) {
		LOG.warn("Từ chối truy cập (HTTP 403) tại {} {}", request.getMethod(), request.getRequestURI());
		response.setStatus(HttpStatus.FORBIDDEN.value());
		populateErrorModel(model, HttpStatus.FORBIDDEN.value(), "ACCESS_DENIED", DEFAULT_FORBIDDEN_MESSAGE);
		return VIEW_FORBIDDEN;
	}

	/**
	 * Xử lý đường dẫn/tài nguyên tĩnh không tồn tại từ Spring MVC (HTTP 404).
	 *
	 * @param ex ngoại lệ {@link NoResourceFoundException}
	 * @param request request hiện tại
	 * @param response response để gắn mã HTTP 404
	 * @param model model truyền thông điệp xuống view {@code error/404}
	 * @return tên view {@code error/404}
	 */
	@ExceptionHandler(NoResourceFoundException.class)
	public String handleNoResourceFound(
			NoResourceFoundException ex,
			HttpServletRequest request,
			HttpServletResponse response,
			Model model) {
		LOG.warn("Không tìm thấy đường dẫn (HTTP 404) tại {} {}", request.getMethod(), request.getRequestURI());
		response.setStatus(HttpStatus.NOT_FOUND.value());
		populateErrorModel(model, HttpStatus.NOT_FOUND.value(), "RESOURCE_NOT_FOUND", DEFAULT_NOT_FOUND_MESSAGE);
		return VIEW_NOT_FOUND;
	}

	/**
	 * Xử lý tham số URL hoặc query string sai kiểu dữ liệu (HTTP 400).
	 *
	 * @param ex ngoại lệ chuyển kiểu tham số
	 * @param request request hiện tại
	 * @param response response để gắn mã HTTP 400
	 * @param model model truyền thông điệp thân thiện xuống view {@code error/business}
	 * @return tên view {@code error/business}
	 */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public String handleTypeMismatch(
			MethodArgumentTypeMismatchException ex,
			HttpServletRequest request,
			HttpServletResponse response,
			Model model) {
		LOG.warn("Tham số không đúng định dạng (HTTP 400) cho '{}' tại {} {}",
				ex.getName(), request.getMethod(), request.getRequestURI());
		response.setStatus(HttpStatus.BAD_REQUEST.value());
		populateErrorModel(model, HttpStatus.BAD_REQUEST.value(), "INVALID_PARAMETER", DEFAULT_BAD_PARAM_MESSAGE);
		return VIEW_BUSINESS_ERROR;
	}

	/**
	 * Bảo toàn mã HTTP từ {@link ResponseStatusException} do các controller hiện hữu ném ra
	 * (ví dụ {@code ProductController}, {@code VoucherController} ném {@code 404}).
	 *
	 * @param ex ngoại lệ {@link ResponseStatusException}
	 * @param request request hiện tại
	 * @param response response để gắn đúng mã HTTP
	 * @param model model truyền thông điệp lỗi xuống view tương ứng
	 * @return tên view lỗi phù hợp với mã trạng thái
	 */
	@ExceptionHandler(ResponseStatusException.class)
	public String handleResponseStatus(
			ResponseStatusException ex,
			HttpServletRequest request,
			HttpServletResponse response,
			Model model) {
		HttpStatusCode statusCode = ex.getStatusCode();
		int status = statusCode.value();
		response.setStatus(status);

		if (status == HttpStatus.NOT_FOUND.value()) {
			LOG.warn("Không tìm thấy nội dung (HTTP 404) tại {} {}", request.getMethod(), request.getRequestURI());
			populateErrorModel(model, status, "RESOURCE_NOT_FOUND", safeMessage(ex.getReason(), DEFAULT_NOT_FOUND_MESSAGE));
			return VIEW_NOT_FOUND;
		}
		if (status == HttpStatus.FORBIDDEN.value()) {
			LOG.warn("Từ chối truy cập (HTTP 403) tại {} {}", request.getMethod(), request.getRequestURI());
			populateErrorModel(model, status, "ACCESS_DENIED", DEFAULT_FORBIDDEN_MESSAGE);
			return VIEW_FORBIDDEN;
		}
		if (statusCode.is5xxServerError()) {
			LOG.error("Lỗi hệ thống (HTTP {}) tại {} {}", status, request.getMethod(), request.getRequestURI(), ex);
			populateErrorModel(model, HttpStatus.INTERNAL_SERVER_ERROR.value(), "INTERNAL_ERROR", DEFAULT_INTERNAL_MESSAGE);
			return VIEW_SERVER_ERROR;
		}

		LOG.warn("Yêu cầu không hợp lệ (HTTP {}) tại {} {}", status, request.getMethod(), request.getRequestURI());
		populateErrorModel(
				model,
				status,
				"REQUEST_ERROR",
				safeMessage(ex.getReason(), "Yêu cầu không thể xử lý. Vui lòng thử lại."));
		return VIEW_BUSINESS_ERROR;
	}

	/**
	 * Fallback cuối cùng cho mọi ngoại lệ không mong đợi (HTTP 500).
	 * Stack trace chỉ được ghi ở log máy chủ, tuyệt đối không trả ra HTML (NFR-01, NFR-02).
	 *
	 * @param ex ngoại lệ không mong đợi
	 * @param request request hiện tại
	 * @param response response để gắn mã HTTP 500
	 * @param model model truyền thông điệp chung xuống view {@code error/500}
	 * @return tên view {@code error/500}
	 */
	@ExceptionHandler(Exception.class)
	public String handleUnexpected(
			Exception ex,
			HttpServletRequest request,
			HttpServletResponse response,
			Model model) {
		LOG.error("Lỗi hệ thống không mong đợi tại {} {}", request.getMethod(), request.getRequestURI(), ex);
		response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
		populateErrorModel(model, HttpStatus.INTERNAL_SERVER_ERROR.value(), "INTERNAL_ERROR", DEFAULT_INTERNAL_MESSAGE);
		return VIEW_SERVER_ERROR;
	}

	private static String resolveNotFoundCode(RuntimeException ex) {
		if (ex instanceof BusinessRuleException businessRuleException) {
			return businessRuleException.getErrorCode();
		}
		if (ex instanceof ResourceNotFoundException resourceNotFoundException) {
			return resourceNotFoundException.getErrorCode();
		}
		return ResourceNotFoundException.ERROR_CODE;
	}

	private static HttpStatus resolveBusinessStatus(BusinessRuleException ex) {
		ResponseStatus annotation = AnnotatedElementUtils.findMergedAnnotation(ex.getClass(), ResponseStatus.class);
		if (annotation != null) {
			return annotation.code();
		}
		return HttpStatus.BAD_REQUEST;
	}

	private static void populateErrorModel(Model model, int statusCode, String errorCode, String errorMessage) {
		model.addAttribute("statusCode", statusCode);
		model.addAttribute("errorCode", errorCode);
		model.addAttribute("errorMessage", errorMessage);
	}

	private static String safeMessage(String message, String fallback) {
		return (message == null || message.isBlank()) ? fallback : message;
	}

}
