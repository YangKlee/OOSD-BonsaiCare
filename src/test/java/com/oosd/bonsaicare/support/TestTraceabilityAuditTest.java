package com.oosd.bonsaicare.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/** Đối chiếu 73 TC đặc tả với mã TC được khai báo trong test source. */
class TestTraceabilityAuditTest {

	private static final Pattern TEST_CASE = Pattern.compile("TC-(?:PRD|INV|SAL|VCH|PAY|AUT|ORD|NFR)-[0-9]{2}");
	private static final Pattern TEST_METHOD = Pattern.compile("\\bvoid\\s+(\\w+)\\s*\\(");
	private static final Pattern METHOD_CASE = Pattern.compile("tc(Prd|Inv|Sal|Vch|Pay|Aut|Ord|Nfr)([0-9]{2})", Pattern.CASE_INSENSITIVE);
	private static final Pattern RANGE = Pattern.compile("`(TC-[A-Z]+-[0-9]{2})`[.][.]`(TC-[A-Z]+-[0-9]{2})`[ ]*[|][ ]*([0-9]+)");

	@Test
	void allDocumentedTestCasesHaveAutomatedSourceReferences() throws IOException {
		// TC-NFR-07: Suite tự kiểm kê toàn bộ 73 mã kịch bản kiểm thử bắt buộc.
		Path docsRoot = Path.of("docs");
		String ids = Files.readString(docsRoot.resolve("index/ids.md"));
		Set<String> documented = documentedCases(ids);
		Set<String> references = new TreeSet<>();
		try (var paths = Files.walk(Path.of("src/test/java"))) {
			paths.filter(path -> path.toString().endsWith(".java")).forEach(path -> {
				String source = readUnchecked(path);
				TEST_CASE.matcher(source).results().map(match -> match.group()).forEach(references::add);
				Matcher methodMatcher = TEST_METHOD.matcher(source);
				while (methodMatcher.find()) {
					Matcher caseMatcher = METHOD_CASE.matcher(methodMatcher.group(1));
					while (caseMatcher.find()) {
						references.add("TC-" + caseMatcher.group(1).toUpperCase() + "-" + caseMatcher.group(2));
					}
				}
			});
		}

		assertThat(documented).hasSize(73);
		assertThat(references).containsAll(documented)
				.as("Mỗi TC phải được nêu trong test source hoặc tên method test chuyên biệt");
	}

	@Test
	void tcNfr05_applicationKeepsTheDocumentedLayeredStructureAndDisablesOpenInView() throws IOException {
		Path appConfig = Path.of("src/main/resources/application.yaml");
		String configuration = Files.readString(appConfig);
		assertThat(configuration).contains("open-in-view: false");
		assertThat(Path.of("src/main/java/com/oosd/bonsaicare/controller")).isDirectory();
		assertThat(Path.of("src/main/java/com/oosd/bonsaicare/service")).isDirectory();
		assertThat(Path.of("src/main/java/com/oosd/bonsaicare/repository")).isDirectory();
		assertThat(Path.of("src/main/java/com/oosd/bonsaicare/model")).isDirectory();
	}

	@Test
	void tcNfr06_readmeDocumentsCleanJdk25BuildAndRunCommands() throws IOException {
		String readme = Files.readString(Path.of("README.md"));
		assertThat(readme).contains("JDK 25", ".\\mvnw.cmd spring-boot:run");
	}

	private static Set<String> documentedCases(String index) {
		Set<String> ids = new TreeSet<>();
		Matcher matcher = RANGE.matcher(index);
		while (matcher.find()) {
			String first = matcher.group(1);
			String last = matcher.group(2);
			int count = Integer.parseInt(matcher.group(3));
			int start = Integer.parseInt(first.substring(first.lastIndexOf('-') + 1));
			for (int offset = 0; offset < count; offset++) {
				ids.add(first.substring(0, first.lastIndexOf('-') + 1) + "%02d".formatted(start + offset));
			}
			assertThat(ids).contains(last);
		}
		return ids;
	}

	private static String readUnchecked(Path path) {
		try {
			return Files.readString(path);
		} catch (IOException exception) {
			throw new IllegalStateException("Không đọc được test source: " + path, exception);
		}
	}
}
