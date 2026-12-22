package com.oosd.bonsaicare.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Cấu hình Spring Web MVC cho các route tĩnh, view cơ bản và interceptor ngữ cảnh layout.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

	private final LayoutModelInterceptor layoutModelInterceptor;

	public WebMvcConfig(LayoutModelInterceptor layoutModelInterceptor) {
		this.layoutModelInterceptor = layoutModelInterceptor;
	}

	@Override
	public void addViewControllers(ViewControllerRegistry registry) {
		registry.addViewController("/").setViewName("index");
		registry.addViewController("/login").setViewName("auth/login");
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(layoutModelInterceptor)
				.excludePathPatterns("/css/**", "/js/**", "/images/**", "/h2-console/**");
	}

}
