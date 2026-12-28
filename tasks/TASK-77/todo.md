# Todo: TASK-77 — Kiểm chứng & Hoàn thiện Yêu cầu Phi chức năng (`TC-NFR-01..06`)

## Phase 1 — Kiến trúc SRP/SOLID/DRY & 100% Salespoint (`TC-NFR-05`)
- [x] Chuẩn hóa `CreditCardPaymentStrategy` và `BankTransferQrPaymentStrategy` dùng Salespoint `BusinessTime`
- [x] Gom khóa `PESSIMISTIC_WRITE` và `refreshProduct` về `BonsaiCatalogCustomImpl`, gỡ `EntityManager` khỏi `InventoryService`
- [x] Tách `ProductFieldValidator`, `ProductConstraintTranslator` khỏi `ProductService`
- [x] Tách `CheckoutOrderAssembler` khỏi `SalesService` và dùng chung `CartItemValidator.requireSellableForCheckout`
- [x] Tạo & chạy pass `NfrArchitectureAuditTest` (`7/7` PASS)
- [x] Commit Phase 1 (`8a8b113`)

## Phase 2 — Phân quyền 3 lớp `BR-09` (`TC-NFR-03`)
- [x] Bổ sung `@PreAuthorize("hasAnyRole('MANAGER','STAFF')")` cho `OrderQueryService` và `InventoryService.acquirePessimisticLock`
- [x] Cập nhật `SecurityMatrixIntegrationTest` gọi `OrderQueryService` trong đúng `SecurityContext`
- [x] Tạo & chạy pass `NfrAuthorizationAuditIntegrationTest` (`4/4` PASS)
- [x] Commit Phase 2 (`2c1c214`)

## Phase 3 — Bảo mật PCI, BCrypt, Redaction Log & Git Hygiene (`TC-NFR-02`)
- [x] Quét working tree & toàn bộ lịch sử Git (`0` bí mật, `0` full PAN, `0` `.env`/`.mv.db`)
- [x] Siết `.gitignore` bổ sung `.env`, `.env.*`, `*.mv.db`, `*.trace.db`
- [x] Tạo & chạy pass `NfrSecurityPciIntegrationTest` (`3/3` PASS)
- [x] Commit Phase 3 (`9b485e0`)

## Phase 4 — Bền vững H2 File & Profile MySQL (`TC-NFR-04`)
- [x] Đồng bộ `spring.profiles.default: h2` trong `src/main/resources/application.yaml`
- [x] Tạo & chạy pass `NfrPersistenceRestartIntegrationTest` (`2/2` PASS) và `NfrProfileConfigurationTest` (`1/1` PASS)
- [x] Sửa cách ly URL `@TempDir` trong `PersistenceAndSeedIntegrationTest`
- [x] Commit Phase 4 (`0f04225`)

## Phase 5 — Khả dụng Tiếng Việt, Responsive `768px`/`1280px` & `<= 3` Click (`TC-NFR-01`)
- [x] Tạo & chạy pass `NfrUsabilityWebTests` (`4/4` PASS)
- [x] Duyệt responsive thực tế 10 màn hình chính trên trình duyệt ở `1280×800` và `768×1024`
- [x] Tinh chỉnh nút lọc 768px (`inventory/list.html`) và Việt hóa nhãn QR (`cart/fragments.html`)
- [x] Commit Phase 5 (`57246bb`)

## Phase 6 — Cài đặt Sạch `README.md` (`TC-NFR-06`), Full Regression & DoD
- [x] Hoàn thiện `README.md` (§7.3–§7.4) và đồng bộ `docs/index` (`build` + `check`)
- [x] Diễn tập clone sạch trên JDK 25 với `.\mvnw.cmd spring-boot:run` không sửa mã (`Started BonsaicareApplication in 9.066s`)
- [x] Chạy full regression suite: Surefire `424/424` PASS + Failsafe `130/130` PASS (**554/554 PASS**)
- [x] Lập biên bản kiểm chứng `tasks/TASK-77/verification-report.md` và commit Phase 6
