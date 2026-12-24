# GitHub Copilot Instructions — `OOSD-BonsaiCare`

> Tóm tắt đồng bộ từ `AGENTS.md` (Nguồn chuẩn duy nhất — SSOT). Đọc thêm `AGENTS.md` khi cần quy định chi tiết.

## 1. Tra cứu `/docs` & Tuân thủ yêu cầu
- **Không đọc nguyên tệp lớn** trong `docs/`. Luôn tra cứu 3 bước:
  1. `node docs/index/docs-index.mjs lookup "<mã|từ khóa>"` (hoặc mở 1 shard trong `docs/index/`: `INDEX.md`, `ids.md`, `code-map.md`, `toc-core.md`, `toc-detail.md`).
  2. `read_file` đúng khoảng dòng trả về.
  3. Chỉ mở `T00`–`T07` khi cần luồng phụ, ngoại lệ, PlantUML hoặc `TC-*`.
- **Cấm đọc thô:** `docs/archive/*.docx`, `docs/design/desktop.js`, `docs/design/anh.html`, `docs/index/index.json`.
- **Thứ tự Nguồn chuẩn:** `docs/SDD_BonsaiCare.md` (`D03`, `ADR-01..09`, `GAP-01..09`) → `database.sql` (13 bảng) → `docs/SRS_BonsaiCare.md` → `docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md` (`D1..D18`) → `T01`–`T03` / `T04`–`T07` → `T00`, `docs/project/*`, `docs/design/`.
- Tra cứu mã `FR`/`EX`/`UC`/`BR`/`D1..D18`/`ADR`/`GAP`/route/bảng SQL trước khi sửa code. Không thêm tính năng ngoài `A-01..12` (không `CUSTOMER`, không tự đăng ký, không REST/SPA/Redis/MQ, không upload ảnh, không cổng thanh toán thật). Giữ khớp route, HTTP status (`200`/`302` PRG/`400`/`403`/`404`/`409`/`500`), `errorCode` (`SDD §6.3`), mẫu OOP (`Decorator`/`Template Method`/`Factory` ở `service.pricing`; `Strategy` ở `service.payment`). Nếu yêu cầu mâu thuẫn `/docs`, nêu rõ mã mục và hỏi xác nhận.

## 2. 5 bất biến kỹ thuật
- **Stack:** Java 25 · Spring Boot 4.2.0 · Salespoint 11.0.0 · Thymeleaf + Bootstrap 5 · H2 file / MySQL 8+.
- **Thời gian, JPA & tiền tệ:** `UTC+7` (`Asia/Ho_Chi_Minh`, `BusinessTime`) · `open-in-view: false` (map DTO xong trong `@Transactional`) · `VND` số nguyên (`long` / JavaMoney `VND`, cấm `float`/`double`).
- **Phân quyền (`D1`, `D18`, `A-07`, `BR-09`):** Phòng thủ 3 lớp (URL `SecurityConfig` + `@PreAuthorize` + Ownership check). Chỉ 2 vai trò nội bộ (`MANAGER`, `STAFF`; không tự đăng ký). `STAFF` (gồm `MANAGER + STAFF`) bán quầy 3 PT (`CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`), tùy chọn `customerName`/`customerPhone` khách vãng lai; `MANAGER` thuần bị `403` tại `/catalog/**`, `/cart/**`, `/sales/checkout`; `STAFF` thuần chỉ xem đơn mình lập.
- **Tồn kho & SP (`D3`, `D4`, `D9`, `D10`, `D12`):** Xóa mềm `INACTIVE`; `FERTILIZER` bắt buộc HSD, `SOIL` tùy chọn, dụng cụ `null`; khóa 04 trường bất biến sau khi có tồn/đơn; `PESSIMISTIC_WRITE` khóa theo `productId` tăng dần trong 01 single transaction (cấm `Propagation.REQUIRES_NEW`).
- **Bảo mật (`NFR-02`, `PAY-BR03`):** `CREDIT_CARD` chỉ lưu 4 số cuối (`**** **** **** XXXX`). Cấm lưu/log số thẻ đầy đủ, `CVV`, mật khẩu, `JSESSIONID`, `customerName`/`customerPhone`, hoặc `BONSAICARE_SEED_*_PASSWORD`.

## 3. Coding Convention & Dễ đọc, dễ hiểu
- Thụt lề **Tab (`\t`)**, UTF-8, xuống dòng khi >120 ký tự; thứ tự import: `java.*` → `javax.*` → `org.*` → `com.oosd.bonsaicare.*` → `jakarta.*` (cấm wildcard `*`).
- Dùng **constructor injection** (`private final`), cấm `@Autowired` trên field. Dùng Java `record` bất biến cho DTO hiển thị / Value Object.
- Đặt tên: `PascalCase` / `camelCase` / `UPPER_SNAKE_CASE`, bám sát thuật ngữ `/docs`; thay magic number/string bằng hằng số.
- Phụ thuộc 1 chiều `Controller → Service → Repository/Salespoint → Model`. Thin Controller chỉ bind `@Valid` DTO, gọi Service, trả view hoặc PRG `redirect:`. Hàm gọn (SRP), dùng **guard clause / early return** (tối đa 2–3 cấp lồng), tách helper `private` rõ nghĩa.
- Javadoc tiếng Việt ngắn cho API nghiệp vụ công khai (mã `/docs`, `@param`, `@return`, `@throws`); comment giải thích *tại sao*; cấm mã chết và `catch` rỗng.
- Ngoại lệ nghiệp vụ kế thừa `BusinessRuleException` (`errorCode` + thông báo tiếng Việt), không lộ stack trace ra HTML; log SLF4J tham số hóa `{}` đúng mức `INFO`/`WARN`/`ERROR`.
- Thymeleaf kế thừa `fragments/layout`, dùng `th:action` (tự gắn `_csrf`), `sec:authorize` khớp máy chủ, giữ dữ liệu form không nhạy cảm khi `HTTP 400`.

## 4. Design by Contract (DbC)
- **Preconditions (Fail-Fast):** Kiểm tra tham số ngay đầu constructor/phương thức công khai (`Objects.requireNonNull(...)`, miền giá trị, ngày hợp lệ); ném `NullPointerException`, `IllegalArgumentException` hoặc `BusinessRuleException`. Service/Model không tin caller ngầm định (tự kiểm tra lại nghiệp vụ và quyền). Không trả `null` mơ hồ — dùng `Optional<T>` hoặc `List.of()`/`Set.of()`.
- **Class Invariants:** Entity miền và Value Object tự cưỡng chế bất biến trong constructor/compact constructor và mọi phương thức đổi trạng thái; thay đổi trạng thái qua phương thức miền, dùng bản sao phòng thủ (`List.copyOf`, `Set.copyOf`, `Collections.unmodifiableSet`). Bảo toàn bất biến của `BonsaiProduct`, `PriceBreakdown` (`payableTotal == Math.max(0L, subtotal - totalDiscount)`), `BonsaiOrder` (snapshot bất biến; `CANCELED` tồn ròng `= 0`).
- **Postconditions:** Thao tác ghi ở Service trọn vẹn trong 01 `@Transactional` — đạt đủ trạng thái đích hoặc rollback sạch không tác dụng phụ dở dang.
- **LSP / Đa hình:** `PriceCalculator`/`PricingDecorator` và `PaymentStrategy` không siết chặt precondition hay nới lỏng postcondition. Giữ `final` trên `PricingDecorator.calculate(...)`; decorator con chỉ cài `applyDiscount(...)`, không bỏ qua tầng trong, không trả `null`, không giảm âm/vượt `payableTotal`. `PaymentStrategy.validate(...)` không gây tác dụng phụ; `execute(...)` không lưu CVV/số thẻ đầy đủ.

## 5. Kiểm thử & Đồng bộ mục lục (PowerShell 5.1 — không dùng `python` hay `&&`/`||`)
- Kèm test cho happy path, biên, vi phạm hợp đồng DbC và phân quyền (mục tiêu `>= 75%` dòng `service/`, `NFR-07`).
- Unit test: `.\mvnw.cmd test`
- Integration test: `.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify`
- Sau khi sửa `docs/`, `database.sql` hoặc `README.md`: `node docs/index/docs-index.mjs build; node docs/index/docs-index.mjs check`
