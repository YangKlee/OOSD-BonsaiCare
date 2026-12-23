---
trigger: always_on
description: Quy tắc bắt buộc cho OOSD-BonsaiCare (Coding Convention, Design by Contract, tuân thủ /docs)
---

# Quy tắc `OOSD-BonsaiCare` (tóm tắt từ `AGENTS.md` — SSOT)

Đọc `AGENTS.md` ở thư mục gốc để xem đầy đủ quy định.

## 1. Tuân thủ `/docs` & tra cứu tiết kiệm token
- Không đọc nguyên tệp lớn trong `docs/`; cấm đọc thô `docs/archive/*.docx`, `docs/design/desktop.js`, `docs/design/anh.html`, `docs/index/index.json`.
- Quy trình: `node docs/index/docs-index.mjs lookup "<mã|từ khóa>"` → `read_file` đúng `StartLine`–`EndLine` → chỉ mở `T00`–`T07` khi cần chi tiết.
- Thứ tự Nguồn chuẩn: `docs/SDD_BonsaiCare.md` (`D03`, `ADR-01..09`, `GAP-01..09`) → `database.sql` → `docs/SRS_BonsaiCare.md` → `docs/reports/T08_...` (`D1..D18`) → `T01`–`T07` → `T00`, `docs/project/*`, `docs/design/`.
- Tra cứu mã `FR`/`EX`/`UC`/`BR`/`D1..D18`/`ADR`/`GAP`/route/bảng SQL trước khi sửa code; không thêm tính năng ngoài `A-01..12` (không `CUSTOMER`, không tự đăng ký, không REST/SPA/Redis/MQ, không upload ảnh, không cổng thanh toán thật). Nếu yêu cầu mâu thuẫn `/docs`, nêu mã mục và hỏi xác nhận.

## 2. 5 bất biến kỹ thuật
- Stack: Java 25 · Spring Boot 4.2.0 · Salespoint 11.0.0 · Thymeleaf + Bootstrap 5 · H2 file / MySQL 8+.
- Thời gian/JPA/tiền: `UTC+7` (`Asia/Ho_Chi_Minh`, `BusinessTime`) · `open-in-view: false` · `VND` số nguyên (`long`/JavaMoney, cấm `float`/`double`).
- Phân quyền (`D1`, `D18`, `A-07`, `BR-09`): 3 lớp (URL + `@PreAuthorize` + Ownership). Chỉ `MANAGER`/`STAFF`; `STAFF` (gồm `MANAGER + STAFF`) bán quầy 3 PT (`CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`), tùy chọn `customerName`/`customerPhone`; `MANAGER` thuần bị `403` tại `/catalog/**`, `/cart/**`, `/sales/checkout`; `STAFF` thuần chỉ xem đơn mình lập.
- Tồn kho/SP (`D3`, `D4`, `D9`, `D10`, `D12`): Xóa mềm `INACTIVE`; `FERTILIZER` bắt buộc HSD, `SOIL` tùy chọn, dụng cụ `null`; khóa 04 trường bất biến sau tồn/đơn; `PESSIMISTIC_WRITE` khóa theo `productId` tăng dần trong 01 single transaction (cấm `REQUIRES_NEW`).
- Bảo mật (`NFR-02`, `PAY-BR03`): `CREDIT_CARD` chỉ lưu 4 số cuối; cấm lưu/log số thẻ đầy đủ, `CVV`, mật khẩu, `JSESSIONID`, `customerName`/`customerPhone`, `BONSAICARE_SEED_*_PASSWORD`.

## 3. Coding Convention & Dễ đọc
- Thụt lề **Tab (`\t`)**, UTF-8, >120 ký tự xuống dòng; import theo nhóm `java.*` → `javax.*` → `org.*` → `com.oosd.bonsaicare.*` → `jakarta.*` (cấm `*`).
- Constructor injection (`private final`, cấm `@Autowired` field); Java `record` bất biến cho DTO hiển thị/Value Object.
- Tên bám thuật ngữ `/docs`; thay magic number/string bằng hằng số; phụ thuộc 1 chiều `Controller → Service → Repository/Salespoint → Model`; Thin Controller; guard clause / early return (<= 2–3 cấp lồng).
- Javadoc tiếng Việt ngắn (mã `/docs`, `@param`, `@return`, `@throws`); comment *tại sao*; cấm mã chết/`catch` rỗng; lỗi nghiệp vụ kế thừa `BusinessRuleException` (`errorCode` + thông báo tiếng Việt, không lộ stack trace); log SLF4J `{}`; Thymeleaf dùng `fragments/layout`, `th:action` (`_csrf`), `sec:authorize`, giữ form không nhạy cảm khi `400`.

## 4. Design by Contract (DbC)
- **Preconditions:** Fail-fast bằng `Objects.requireNonNull(...)` & kiểm tra miền giá trị ngay đầu constructor/method; Service/Model tự kiểm tra lại nghiệp vụ & quyền; dùng `Optional<T>` / `List.of()` / `Set.of()` thay vì trả `null` mơ hồ.
- **Class Invariants:** Entity & Value Object tự cưỡng chế bất biến và tạo bản sao phòng thủ (`List.copyOf`, `Set.copyOf`, `Collections.unmodifiableSet`); bảo toàn bất biến `BonsaiProduct`, `PriceBreakdown`, `BonsaiOrder` (snapshot bất biến; `CANCELED` tồn ròng `= 0`).
- **Postconditions:** Ghi ở Service nguyên tử trong 01 `@Transactional` (đủ trạng thái đích hoặc rollback sạch).
- **LSP:** Giữ `final` trên `PricingDecorator.calculate(...)`; decorator con chỉ cài `applyDiscount(...)`, không bỏ tầng trong, không trả `null`, không giảm âm/vượt `payableTotal`; `PaymentStrategy.validate(...)` thuần kiểm tra, `execute(...)` không lưu CVV/số thẻ đầy đủ.

## 5. Lệnh kiểm chứng (PowerShell 5.1 — không `python`, không `&&`/`||`)
- Test: `.\mvnw.cmd test` | `.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify`
- Mục lục (khi sửa `docs/`, `database.sql`, `README.md`): `node docs/index/docs-index.mjs build; node docs/index/docs-index.mjs check`
