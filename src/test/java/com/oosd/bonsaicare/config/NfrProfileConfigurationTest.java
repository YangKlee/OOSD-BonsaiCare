package com.oosd.bonsaicare.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

/**
 * Kiểm thử đơn vị cấu hình profile lưu trữ mặc định {@code h2} (H2 file cục bộ), profile {@code mysql}
 * và profile {@code test} (H2 in-memory) khớp tài liệu {@code SDD §2.3}, {@code SRS §5}, {@code TC-NFR-04},
 * {@code TC-NFR-06} ({@code TASK-77}).
 */
class NfrProfileConfigurationTest {

	@Test
	void tcNfr04And06_defaultProfileIsH2FileAndMysqlProfileDisablesH2ConsoleWithVietnamTimezone() throws IOException {
		String mainYaml = Files.readString(Path.of("src/main/resources/application.yaml"), StandardCharsets.UTF_8);
		String h2Yaml = Files.readString(Path.of("src/main/resources/application-h2.yaml"), StandardCharsets.UTF_8);
		String mysqlYaml = Files.readString(Path.of("src/main/resources/application-mysql.yaml"), StandardCharsets.UTF_8);
		String testYaml = Files.readString(Path.of("src/test/resources/application.yaml"), StandardCharsets.UTF_8);

		// Profile mặc định là h2 (chạy sạch không cần cài MySQL theo TC-NFR-06)
		assertThat(mainYaml)
				.contains("default: h2")
				.contains("open-in-view: false")
				.contains("Asia/Ho_Chi_Minh")
				.contains("http-only: true")
				.contains("timeout: 30m");

		// Profile h2 lưu bền vững ra file ./data/bonsaicare và bật H2 console cho dev
		assertThat(h2Yaml)
				.contains("jdbc:h2:file:./data/bonsaicare")
				.contains("org.h2.Driver")
				.contains("enabled: true")
				.contains("path: /h2-console")
				.contains("ddl-auto: update");

		// Profile mysql hỗ trợ biến môi trường DB_URL/DB_USERNAME/DB_PASSWORD, múi giờ UTC+7 và tắt H2 console (GAP-04)
		assertThat(mysqlYaml)
				.contains("${DB_URL:")
				.contains("${DB_USERNAME:")
				.contains("${DB_PASSWORD:")
				.contains("serverTimezone=Asia/Ho_Chi_Minh")
				.contains("com.mysql.cj.jdbc.Driver")
				.contains("enabled: false")
				.contains("ddl-auto: update");

		// Profile test dùng H2 in-memory và tắt H2 console
		assertThat(testYaml)
				.contains("jdbc:h2:mem:")
				.contains("open-in-view: false")
				.contains("Asia/Ho_Chi_Minh")
				.contains("enabled: false");
	}

}
