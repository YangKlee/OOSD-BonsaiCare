package com.oosd.bonsaicare.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Cấu hình Spring Web MVC cho interceptor ngữ cảnh layout trên các route động.
 * Các route {@code /} và {@code /login} được tiếp quản bởi {@code AuthController} (TASK-14).
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

	private final LayoutModelInterceptor layoutModelInterceptor;

	public WebMvcConfig(LayoutModelInterceptor layoutModelInterceptor) {
		this.layoutModelInterceptor = layoutModelInterceptor;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(layoutModelInterceptor)
				.excludePathPatterns("/css/**", "/js/**", "/images/**", "/h2-console/**");
	}

}
