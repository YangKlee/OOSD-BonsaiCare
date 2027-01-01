# Biên bản Kiểm chứng Yêu cầu Phi chức năng (`TC-NFR-01..06` — `TASK-77`)

> **Dự án:** `OOSD-BonsaiCare` (Java 25.0.4.1 LTS · Spring Boot 4.2.0 · Salespoint Framework 11.0.0)  
> **Jira Issue:** `TASK-77` (Epic `TASK-75`) · **Nhánh kiểm chứng:** `feat/TASK-77-nfr-verification`  
> **Ngày kiểm chứng:** `28/12/2026` (`UTC+7`, `Asia/Ho_Chi_Minh`)  
> **Trạng thái tổng thể:** **ĐẠT (6/6 mục `TC-NFR-01..06` đạt; 554/554 bài kiểm thử tự động PASS)**

---

## 1. Bảng Tổng hợp Kết quả Kiểm chứng `TC-NFR-01..06`

| Mã TC | Nhóm NFR | Phương pháp Xác minh | Kết quả | Bằng chứng & Chỉnh sửa Phát sinh |
| :---: | :--- | :--- | :---: | :--- |
| **`TC-NFR-01`** | Khả dụng, Tiếng Việt, Responsive `768px`/`1280px`, `<= 3` click, Trang lỗi `403`/`404`/`500` | `MockMvc` (`NfrUsabilityWebTests`) + Duyệt trình duyệt thực tế (`1280×800`, `768×1024`) | **ĐẠT** | - `23/23` template có `lang="vi"`, `0` CDN ngoài, `7/7` bảng bọc `.table-responsive`.<br>- `10/10` tuyến duyệt trực tiếp ở `1280px` & `768px` không tràn ngang khung trang; `.navbar-toggler` ẩn ở `1280px` và hiện ở `768px`.<br>- Trang `403`/`404`/`500` thân thiện tiếng Việt, `0` stack trace.<br>- **Fix nhỏ:** Chống xuống dòng nút `Tìm kiếm`/`Đặt lại` ở `768px` (`inventory/list.html`) và Việt hóa `(Mock Bank)` → `(Ngân hàng mô phỏng)` (`cart/fragments.html`). |
| **`TC-NFR-02`** | Bảo mật Tài khoản (BCrypt), Phiên, PCI (`PAY-BR03`), Redaction Log & Git Hygiene | Integration (`NfrSecurityPciIntegrationTest`) + Quét Git Working Tree & Full History | **ĐẠT** | - SQL trực tiếp bảng `user_account`: **100%** mật khẩu là hash BCrypt (`$2a$10$...`), `0` plaintext.<br>- Kiểm chứng 03 luồng `CREDIT_CARD` (`400`, `CANCELED`, `COMPLETED`) qua DB thô (`payment_details_snapshot` + BLOB `payment_method`), `MockHttpSession`, HTML trả về và SLF4J `ListAppender`: chỉ lưu 4 số cuối (`XXXX-XXXX-XXXX-0366`), **`0`** rò rỉ full PAN, `CVV`, tên/SĐT khách vãng lai hay mật khẩu seed.<br>- `HttpOnly=true`, `timeout=30m`, tái sinh `JSESSIONID` (`changeSessionId()`).<br>- Quét toàn bộ file & lịch sử `git log --all`: **`0`** mật khẩu thật/token/full PAN/`.env`/`.mv.db`. Đã siết `.gitignore`. |
| **`TC-NFR-03`** | Kiểm soát Truy cập Phía Máy chủ 03 Lớp (`BR-09`, `A-07`, `D18`, `GAP-04`) | Code Audit + Integration (`NfrAuthorizationAuditIntegrationTest`, `SecurityMatrixIntegrationTest`) | **ĐẠT** | - **Fix bảo mật Lớp 2:** Bổ sung `@PreAuthorize("hasAnyRole('MANAGER','STAFF')")` cho `OrderQueryService` và `InventoryService.acquirePessimisticLock(...)`.<br>- Xác minh `@EnableMethodSecurity` trên `SecurityConfig`, `@PreAuthorize` trên 05/05 Controller & 06/06 Service nghiệp vụ.<br>- `STAFF` thuần nhận `403` trên 19/19 tuyến quản trị; `MANAGER` thuần nhận `403` trên 10/10 tuyến bán tại quầy; `owner` vào hợp lệ cả 2 khu vực; `STAFF` xem đơn người khác nhận `403` và xem `/catalog/{inactiveId}` nhận `404`; `/h2-console/**` bị chặn khi tắt. |
| **`TC-NFR-04`** | Nhất quán & Bền vững Dữ liệu (`H2 file` & `mysql`, `UTC+7`, tiền tệ VND nguyên) | Integration (`NfrPersistenceRestartIntegrationTest`, `PersistenceAndSeedIntegrationTest`) + Unit (`NfrProfileConfigurationTest`) | **ĐẠT** | - **Fix cấu hình:** Đồng bộ `spring.profiles.default: h2` trong `application.yaml` khớp `SDD`/`SRS`/`README.md`.<br>- Diễn tập tắt/khởi động lại 2 chu kỳ cách ly trên H2 file (`@TempDir`) đủ 4 nghiệp vụ (Tạo SP → Nhập kho `15` → Tạo voucher `10%` → Chốt đơn `COMPLETED` áp voucher + ưu đãi ngưỡng `470.000 đ` & đơn `CANCELED` tồn ròng `0`): **`0` mất dữ liệu, `0` trùng lặp seed** trên 7 bảng.<br>- Xác minh cấu hình profile `mysql` (`DB_URL`/`DB_USERNAME`/`DB_PASSWORD`, `serverTimezone=Asia/Ho_Chi_Minh`, `h2.console.enabled=false`) và restart 2 chu kỳ ở chế độ tương thích `MODE=MySQL;DATABASE_TO_LOWER=TRUE` kèm `BONSAICARE_SEED_*_PASSWORD` (**0 trùng seed**). *(Ghi chú: máy hiện tại không chạy dịch vụ MySQL cục bộ cổng `3306`; lệnh chạy thật đã ghi rõ tại `README.md §7.3`.)* |
| **`TC-NFR-05`** | Kiến trúc MVC Tinh gọn, SRP/SOLID/DRY, Design Patterns & 100% Salespoint (`open-in-view: false`) | Code Audit + Automated Guard (`NfrArchitectureAuditTest`) | **ĐẠT** | - **Refactor chuẩn hóa:** Chuyển `CreditCardPaymentStrategy` & `BankTransferQrPaymentStrategy` sang Salespoint `BusinessTime`; gom khóa `PESSIMISTIC_WRITE` + `refreshProduct` về `BonsaiCatalogCustomImpl` (gỡ `EntityManager` khỏi `InventoryService`); tách `ProductFieldValidator`, `ProductConstraintTranslator` khỏi `ProductService` và `CheckoutOrderAssembler` khỏi `SalesService`, dùng chung `CartItemValidator`.<br>- `NfrArchitectureAuditTest` (`7/7` PASS) xác minh: `open-in-view: false`, 06 Controller mỏng (`0` Repository/`EntityManager`), `0` `@Autowired` field, `0` `float`/`double`, `0` `Clock.system`/`LocalDate*.now()`, `0` `Propagation.REQUIRES_NEW`, `final` Template Method trên `PricingDecorator`, Strategy Pattern 3 PT, 100% Salespoint hierarchy. |
| **`TC-NFR-06`** | Khả năng Cài đặt Sạch & Tài liệu Hướng dẫn `README.md` | Diễn tập Clone sạch trên JDK 25 không sửa mã | **ĐẠT** | - Bổ sung §7.3–§7.4 trong `README.md` (H2 mặc định, MySQL 8+, bảng 04 tài khoản mẫu demo, biến môi trường `BONSAICARE_SEED_*_PASSWORD`) và đồng bộ `docs/index`.<br>- Clone sạch sang `%TEMP%\bonsaicare-clean-nfr06`, chạy nguyên lệnh `.\mvnw.cmd spring-boot:run`: tự kích hoạt profile mặc định `h2`, khởi chạy Tomcat cổng `8080` sau `9.066s`, tự tạo `./data/bonsaicare.mv.db`, và pass smoke test (`4/4` PASS) mà không cần sửa bất kỳ dòng mã nào. |

---

## 2. Kết quả Kiểm thử Tự động Hồi quy Toàn hệ thống

| Bộ Kiểm thử | Lệnh thực thi | Số lượng Test | Failures | Errors | Skipped | Kết quả |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: |
| **Unit & Web MVC Tests (Surefire)** | `.\mvnw.cmd test` | **424** | 0 | 0 | 0 | **PASS** |
| **Integration Tests (Failsafe)** | `.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify` | **130** | 0 | 0 | 0 | **PASS** |
| **Tổng cộng** | | **554** | **0** | **0** | **0** | **100% PASS** |
| **Kiểm tra Mục lục Tài liệu** | `node docs/index/docs-index.mjs check` | — | 0 | 0 | — | **PASS** |

---

## 3. Xác nhận Tiêu chí Hoàn thành (`TASK-77` Definition of Done)

- [x] Có biên bản kiểm chứng đủ 06 mục `TC-NFR-01..06` (toàn bộ 06/06 đạt; mọi phát hiện đã được khắc phục triệt để).
- [x] Mọi chỉnh sửa phát sinh đã pass 100% `.\mvnw.cmd test` (`424/424`) và `failsafe:verify` (`130/130`).
- [x] Xác nhận **`0`** mật khẩu thật, **`0`** mã `CVV` và **`0`** số thẻ đầy đủ trong Git (working tree & full history), CSDL (kể cả BLOB) và log SLF4J.
