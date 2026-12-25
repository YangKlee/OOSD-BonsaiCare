package com.oosd.bonsaicare.controller;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.oosd.bonsaicare.config.SecurityConfig;

/**
 * Controller xử lý trang chủ công khai và luồng đăng nhập cho tài khoản nội bộ
 * (FR-01, UC-AUT-01, D18, SDD §6.2).
 */
@Controller
@ConditionalOnWebApplication
public class AuthController {

	private static final String VIEW_INDEX = "index";
	private static final String VIEW_LOGIN = "auth/login";

	/**
	 * Hiển thị trang chủ ({@code index.html}) cho cả khách chưa đăng nhập lẫn tài khoản nội bộ.
	 *
	 * <p>Theo {@code SDD §6.2}, {@code templates/index.html} tự phân nhánh giao diện bằng
	 * {@code sec:authorize} (trang giới thiệu cho khách ẩn danh, bảng lối tắt nghiệp vụ theo vai trò
	 * cho {@code MANAGER}, {@code STAFF} và {@code MANAGER + STAFF}) nên không chuyển hướng tại đây
	 * để tránh vòng lặp redirect với tài khoản kiêm nhiệm và giữ tương thích {@code MasterLayoutWebTests}.
	 *
	 * @return tên view trang chủ {@code index}
	 */
	@GetMapping("/")
	public String home() {
		return VIEW_INDEX;
	}

	/**
	 * Hiển thị biểu mẫu đăng nhập hoặc tự động điều hướng về trang đích theo vai trò nếu người dùng
	 * đã đăng nhập hợp lệ (UC-AUT-01 {@code AF-2}, {@code AF-3}).
	 *
	 * @param error tham số {@code ?error} khi sai tên đăng nhập hoặc mật khẩu
	 * @param disabled tham số {@code ?disabled} khi tài khoản bị vô hiệu hóa
	 * @param logout tham số {@code ?logout} sau khi đăng xuất thành công
	 * @param expired tham số {@code ?expired} khi phiên làm việc hết hạn
	 * @param authentication thông tin xác thực hiện tại (có thể {@code null} hoặc ẩn danh)
	 * @param model model truyền cờ trạng thái banner xuống {@code auth/login.html}
	 * @return view {@code auth/login} hoặc chuỗi {@code redirect:} tới trang đích của vai trò
	 */
	@GetMapping("/login")
	public String login(
			@RequestParam(name = "error", required = false) String error,
			@RequestParam(name = "disabled", required = false) String disabled,
			@RequestParam(name = "logout", required = false) String logout,
			@RequestParam(name = "expired", required = false) String expired,
			Authentication authentication,
			Model model) {
		if (isAuthenticated(authentication)) {
			return "redirect:" + SecurityConfig.resolveDefaultTargetUrl(authentication);
		}

		// Kiểm tra != null để hỗ trợ cả tham số dạng cờ rỗng (/login?error) lẫn có giá trị (/login?error=true)
		model.addAttribute("loginError", error != null);
		model.addAttribute("loginDisabled", disabled != null);
		model.addAttribute("loginLogout", logout != null);
		model.addAttribute("loginExpired", expired != null);
		return VIEW_LOGIN;
	}

	private static boolean isAuthenticated(Authentication authentication) {
		return authentication != null
				&& authentication.isAuthenticated()
				&& !(authentication instanceof AnonymousAuthenticationToken);
	}

}
