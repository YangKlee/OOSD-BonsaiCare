# AGENTS.md — Quy tắc phát triển & Tra cứu tài liệu (`OOSD-BonsaiCare`)

> **Nguồn chuẩn duy nhất (Single Source of Truth):** Tệp này quy định toàn bộ luật bắt buộc cho mọi AI coding agent làm việc trên kho `OOSD-BonsaiCare`. Mọi tệp quy tắc dành riêng cho công cụ khác (`CLAUDE.md`, `GEMINI.md`, `.github/copilot-instructions.md`, `.cursor/rules/bonsaicare.mdc`, `.windsurf/rules/bonsaicare.md`, `.clinerules/bonsaicare.md`) đều dẫn chiếu hoặc tóm tắt từ tệp này.

Kho tài liệu gốc: **19 tệp (~908 KB, ~290k token)** + 14 `.puml` + 75 PNG. **Không đọc nguyên tệp lớn.**

---

## 1. Quy trình tra cứu tài liệu tiết kiệm token

1. Chạy `node docs/index/docs-index.mjs lookup "<mã|từ khóa>"` (hỗ trợ `FR`/`EX`/`UC`/`BR`/`PAY-BR`/`NFR`/`D1..D18`/`ADR`/`GAP`/`TC`/`Q`, tuyến HTTP, bảng SQL, lớp UML, frame UI, tiếng Việt không dấu) hoặc mở đúng 1 shard trong `docs/index/`: `INDEX.md` · `ids.md` · `code-map.md` · `toc-core.md` · `toc-detail.md`.
2. Dùng `read_file` với đúng `StartLine`–`EndLine` nhận được.
3. Chỉ mở `T00`–`T07` khi cần luồng phụ, ngoại lệ, PlantUML hoặc từng `TC-*`.

**Cấm đọc thô:** `docs/archive/*.docx`, `docs/design/desktop.js`, `docs/design/anh.html`, `docs/index/index.json` (chỉ dùng cho CLI).

---

## 2. Tuân thủ yêu cầu & thiết kế trong `/docs` (Requirement Compliance)

### Thứ tự Nguồn chuẩn (khi xung đột, nguồn ưu tiên cao hơn thắng)

1. `docs/SDD_BonsaiCare.md` — thiết kế mục tiêu `D03`, `ADR-01..09`, `GAP-01..09` (ưu tiên cao nhất khi cài đặt).
2. `database.sql` — DDL SQL 13 bảng, chỉ mục và ràng buộc dữ liệu.
3. `docs/SRS_BonsaiCare.md` — đặc tả yêu cầu & nghiệm thu `D01` (`FR-01..12`, `EX-04`, `EX-05`, `BR-01..10`, `NFR-01..07`, `A-01..12`).
4. `docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md` — `D1`–`D18`, truy vết, `Q1`–`Q15`, script xuất UML.
5. `T01`–`T03` (`BR-PRD-*`, `EX04-BR*`, `EX05-BR*`, `PAY-BR*`, `TC-*`) · `T04`–`T07` (PlantUML).
6. `T00` (bối cảnh v2.5), `docs/project/*` (đề bài & kế hoạch), `docs/design/` (25 màn hình UI desktop).

### Quy tắc thực thi bắt buộc

- **Tra cứu trước khi sửa mã:** Luôn đối chiếu đúng mã `FR`/`EX`/`UC`/`BR`/`D1..D18`/`ADR`/`GAP`/route/bảng SQL/lớp UML liên quan trước khi thiết kế, thêm mới hoặc chỉnh sửa code.
- **Giữ đúng phạm vi `A-01..12`:** Không bịa hoặc mở rộng tính năng ngoài đặc tả (không thêm vai trò `CUSTOMER`, không mở tự đăng ký công khai, không dựng REST/OpenAPI/SPA/Redis/MQ, không upload ảnh sản phẩm, không kết nối cổng thanh toán thật).
- **Khớp hợp đồng hệ thống với `/docs`:** Giữ đúng route HTTP, mã trạng thái (`200`, `302` PRG, `400`, `403`, `404`, `409`, `500`), tên bảng/cột SQL (`database.sql`), `errorCode` (`SDD §6.3`), kiến trúc 07 phân hệ + các mẫu OOP (`Decorator` / `Template Method` / `Simple Factory` tại `service.pricing`; `Strategy` tại `service.payment`; Domain Events của Salespoint), và giao diện tiếng Việt Bootstrap 5 (`docs/design/`).
- **Xử lý sai lệch:** Khi mã nguồn hiện tại lệch `/docs`, đối chiếu `GAP-01..09` và `ADR-01..09`. Nếu yêu cầu mới mâu thuẫn `/docs`, nêu rõ mã mục bị ảnh hưởng và hỏi xác nhận trước khi sửa đặc tả hay code.

### 5 bất biến kỹ thuật cốt lõi

- **Stack:** Java 25 · Spring Boot 4.2.0 · Salespoint 11.0.0 · Thymeleaf + Bootstrap 5 · H2 file / MySQL 8+.
- **Thời gian, JPA & tiền tệ:** `UTC+7` (`Asia/Ho_Chi_Minh`, `BusinessTime`) · `open-in-view: false` (ánh xạ DTO hoàn tất trong `@Transactional`) · `VND` số nguyên (`long` / JavaMoney `VND`; cấm `float`/`double`).
- **Phân quyền & kênh (`D1`, `D18`, `A-07`, `BR-09`):** Phòng thủ 3 lớp độc lập (URL `SecurityConfig` + `@PreAuthorize` + Ownership/Scope check). Chỉ 2 vai trò nội bộ (`MANAGER`, `STAFF`; không tự đăng ký công khai). `STAFF` (gồm `MANAGER + STAFF`) bán quầy 3 PT (`CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`), tùy chọn ghi `customerName`/`customerPhone` khách vãng lai trên đơn; `MANAGER` thuần bị `403` tại `/catalog/**`, `/cart/**`, `/sales/checkout`; `STAFF` thuần chỉ xem đơn mình lập.
- **Tồn kho & SP (`D3`, `D4`, `D9`, `D10`, `D12`):** Xóa mềm `INACTIVE`; `FERTILIZER` bắt buộc HSD, `SOIL` tùy chọn, dụng cụ `null`; khóa 04 trường bất biến sau khi có tồn/đơn; `PESSIMISTIC_WRITE` khóa theo `productId` tăng dần trong 01 single transaction (cấm `Propagation.REQUIRES_NEW`).
- **Bảo mật & Redaction (`NFR-02`, `PAY-BR03`):** `CREDIT_CARD` chỉ lưu 4 số cuối (`**** **** **** XXXX`). Cấm tuyệt đối lưu/ghi log số thẻ đầy đủ, `CVV`, mật khẩu, `JSESSIONID`, `customerName`/`customerPhone` người mua hoặc biến `BONSAICARE_SEED_*_PASSWORD`.

---

## 3. Coding Convention & Mã nguồn dễ đọc, dễ hiểu

- **Định dạng & cấu trúc Java:**
  - Thụt lề bằng **Tab (`\t`)** thống nhất với kho mã; mã hóa UTF-8; xuống dòng rõ ràng khi dòng vượt 120 ký tự.
  - Thứ tự nhóm import: `java.*` → `javax.*` → `org.*` → `com.oosd.bonsaicare.*` → `jakarta.*` (cấm wildcard `*`).
  - Dùng **constructor injection** với trường `private final` (cấm `@Autowired` trên field).
  - Dùng Java `record` bất biến cho DTO hiển thị và Value Object (ví dụ: `PriceBreakdown`, `AppliedDiscount`, `InventoryStockView`, `OrderDetailView`).
- **Đặt tên & tính rõ nghĩa:**
  - `PascalCase` cho class/interface/enum/record, `camelCase` cho phương thức/biến, `UPPER_SNAKE_CASE` cho hằng `static final`.
  - Dùng đúng thuật ngữ miền trong `/docs` (`productCode`, `businessStatus`, `payableTotal`, `discontinue`, `reactivate`).
  - Thay magic number/string lặp lại bằng hằng số có tên rõ nghĩa; tránh viết tắt tối nghĩa.
- **Phân tầng & hàm gọn (SRP):**
  - Phụ thuộc một chiều: `Controller → Service → Repository / Salespoint → Model`. Tầng `Controller` và `View` cấm gọi trực tiếp Repository hoặc `EntityManager`.
  - Thin Controller: chỉ bind `@Valid` DTO, gọi Service, trả tên view hoặc PRG `redirect:`.
  - Mỗi hàm làm một việc rõ ràng; ưu tiên **guard clause / early return** để giảm lồng khối (tối đa 2–3 cấp); tách helper `private` diễn đạt đúng ý định nghiệp vụ.
- **Javadoc, comment, ngoại lệ, log & view:**
  - Viết Javadoc tiếng Việt ngắn gọn cho class/interface/phương thức nghiệp vụ công khai (dẫn chiếu mã `/docs` và mô tả `@param`, `@return`, `@throws`).
  - Comment giải thích *tại sao* (bất biến, ràng buộc bytecode Salespoint, thứ tự khóa chống deadlock); cấm để mã chết hoặc đoạn code bị comment-out.
  - Ngoại lệ nghiệp vụ kế thừa `BusinessRuleException` (gắn `errorCode` chuẩn `SDD §6.3` và thông báo tiếng Việt thân thiện); cấm `catch` rỗng và cấm lộ stack trace ra HTML.
  - Log qua SLF4J tham số hóa `{}` đúng mức `INFO` / `WARN` / `ERROR`, tuân thủ chính sách Redaction.
  - Template Thymeleaf kế thừa `fragments/layout`, dùng `th:action` (tự động gắn `_csrf`), dùng `sec:authorize` khớp ma trận quyền phía máy chủ, và giữ lại dữ liệu biểu mẫu không nhạy cảm khi trả `HTTP 400`.

---

## 4. Design by Contract (DbC — Thiết kế theo Hợp đồng)

### 4.1. Preconditions (Tiền điều kiện — Fail-Fast tại biên)

- Kiểm tra tham số ngay đầu constructor và phương thức công khai: dùng `Objects.requireNonNull(...)` cho tham chiếu bắt buộc; kiểm tra miền giá trị (VND nguyên `> 0` hoặc `>= 0`, số lượng nhập `> 0`, mã hợp lệ, `validFrom <= validTo`) và ném ngoại lệ rõ nghĩa (`NullPointerException`, `IllegalArgumentException`, hoặc lớp con `BusinessRuleException`).
- `Controller` kiểm tra định dạng qua `@Valid`; tầng `Service` và `Model` **không tin caller ngầm định** — phải tự xác minh lại tiền điều kiện nghiệp vụ và quyền truy cập (`@PreAuthorize`, ownership `A-07`).
- Tránh trả `null` mơ hồ: dùng `Optional<T>` cho giá trị có thể vắng mặt và trả tập hợp rỗng (`List.of()`, `Set.of()`) thay vì `null`.

### 4.2. Class Invariants (Bất biến lớp — Không tồn tại đối tượng bất hợp lệ)

- Entity miền (`BonsaiProduct`, `Voucher`, `OrderThresholdPolicy`, `BonsaiOrder`, `StockReceipt`, `BonsaiPaymentMethod`) và Value Object (`PricingContext`, `PriceBreakdown`, `AppliedDiscount`) tự cưỡng chế bất biến trong constructor / compact constructor và mọi phương thức đổi trạng thái.
- Đóng gói thay đổi trạng thái qua phương thức miền (`updateClassificationAndExpiry`, `discontinue`, `reactivate`, `withDiscount`); tránh setter công khai làm vỡ bất biến. Luôn tạo bản sao phòng thủ (`List.copyOf`, `Set.copyOf`, `Collections.unmodifiableSet`) khi nhận hoặc trả collection.
- Bất biến miền trọng yếu cần bảo toàn:
  - `BonsaiProduct`: `FERTILIZER` bắt buộc HSD, dụng cụ `null`, giá VND dương, `GENERAL` độc lập với loại cây cụ thể, `productCode` bất biến.
  - `PriceBreakdown`: `subtotalAmount >= 0`, `totalDiscountAmount >= 0`, `payableTotal == Math.max(0L, subtotalAmount - totalDiscountAmount)`, `discounts` bất biến và không chứa khoản `<= 0`.
  - `BonsaiOrder`: snapshot dòng hàng (`OrderItemSnapshot`), `ChargeLine` và payment snapshot bất biến sau khi chốt đơn; đơn `CANCELED` khi thanh toán thất bại giữ tồn kho ròng `= 0`.

### 4.3. Postconditions (Hậu điều kiện & Tính nguyên tử)

- Thao tác ghi ở tầng `Service` bảo đảm hậu điều kiện trọn vẹn trong 01 `@Transactional`: đạt đầy đủ trạng thái đích (tạo SP kèm tồn `= 0`; nhập kho tăng tồn đúng `quantity` kèm `StockReceipt`; checkout tạo đơn & trừ tồn đồng bộ), hoặc ném ngoại lệ và rollback sạch không để tác dụng phụ dở dang.
- Tài liệu hóa rõ hợp đồng `@param`, `@return`, `@throws` trong Javadoc của interface và phương thức nghiệp vụ công khai.

### 4.4. Hợp đồng kế thừa & Đa hình (LSP)

- Mọi cài đặt `PriceCalculator` / `PricingDecorator` và `PaymentStrategy` không được siết chặt tiền điều kiện và không được nới lỏng hậu điều kiện của siêu kiểu.
- Giữ từ khóa `final` trên Template Method `PricingDecorator.calculate(...)`; Concrete Decorator chỉ cài hook `applyDiscount(...)`, không bỏ qua tầng trong, không trả `null`, không tạo mức giảm âm hoặc vượt quá `payableTotal`.
- Concrete `PaymentStrategy`: `validate(...)` thuần kiểm tra không tác dụng phụ (không khóa kho, không tạo đơn); `execute(...)` không bao giờ lưu `CVV` hoặc số thẻ đầy đủ.

---

## 5. Kiểm thử, Đồng bộ mục lục & Bảo trì quy tắc

- **Kiểm thử tự động (`NFR-07`):** Mọi thay đổi nghiệp vụ hoặc hợp đồng DbC phải kèm test bao phủ happy path, giá trị biên, vi phạm tiền điều kiện/bất biến và phân quyền (mục tiêu `>= 75%` dòng mã tầng `service/`).
- **Lệnh kiểm thử (PowerShell 5.1 — không dùng `python` hay `&&`/`||`):**
  - Unit tests: `.\mvnw.cmd test`
  - Integration tests: `.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify`
- **Đồng bộ mục lục sau khi sửa `docs/`, `database.sql` hoặc `README.md`:**
  ```powershell
  node docs/index/docs-index.mjs build; node docs/index/docs-index.mjs check
  ```
- **Bảo trì bộ quy tắc đa-agent:** Khi thay đổi quy tắc cốt lõi trong `AGENTS.md`, cập nhật đồng bộ bản tóm tắt tại `.github/copilot-instructions.md`, `.cursor/rules/bonsaicare.mdc`, `.windsurf/rules/bonsaicare.md` và `.clinerules/bonsaicare.md` (`CLAUDE.md` và `GEMINI.md` tự dẫn chiếu qua `@AGENTS.md`).
