# Báo cáo Nghiệm thu Kiểm thử Tổng thể (`D04` — `T8.1` / `TASK-76`)

> **Dự án:** `OOSD-BonsaiCare` — *Đề tài 25: Quản lý cửa hàng sản phẩm chăm sóc cây cảnh*  
> **Nền tảng kiểm thử:** Java `25.0.4` LTS · Spring Boot `4.2.0` · Salespoint Framework `11.0.0` · JaCoCo `0.8.14` · H2 (in-memory & file) · Thymeleaf + Bootstrap 5  
> **Múi giờ chuẩn:** `UTC+7` (`Asia/Ho_Chi_Minh`, `BusinessTime`) · `open-in-view: false`  
> **Nhánh nghiệm thu:** `review/TASK-76-d04-test-acceptance-report` (base từ `develop` @ `baa3a5e`)  
> **Ngày nghiệm thu:** `28/12/2026` (`UTC+7`)  
> **Tài liệu nguồn chuẩn:** [T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md](T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md) (§3, §6.2) · [T01](../requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md) (§6) · [T02](../requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md) (§7) · [T03](../requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md) (§7 `TC-NFR-07`) · [Đề bài §10.2–§11](../project/do_an_quan_ly_ban_hang_salespoint.md) · [Biên bản T8.2 / TASK-77](../../tasks/TASK-77/verification-report.md) · [Truy vết 73 TC](../TEST_TRACEABILITY_73_TC.md)

---

## 1. Tóm tắt điều hành & Kết luận nghiệm thu (`Executive Summary`)

Báo cáo **`D04`** là đầu mối tổng hợp nghiệm thu chất lượng cuối cùng cho toàn bộ **73 kịch bản `TC-*`** (`D18`), sau khi các cụm kiểm thử chuyên sâu đã hoàn tất và hợp nhất về `develop` gồm: **`US-15`** (bảo mật, danh mục, tồn kho, đơn hàng, bền vững dữ liệu), **`US-16`** (luồng bán hàng 9 bước, 03 phương thức tại quầy, đồng thời đa luồng, bản chụp bất biến & PCI), **`US-17`** (bộ kiểm thử tự động, JaCoCo `>= 75%`, truy vết 73 TC & CI), **`T8.2` / `TASK-77`** (kiểm chứng `TC-NFR-01..06`) và toàn bộ **13 Story nghiệp vụ còn hiệu lực** (`US-02` đã hủy theo `D18`).

| Chỉ tiêu chất lượng | Mục tiêu nghiệm thu | Kết quả thực tế (`.\mvnw.cmd -B verify`) | Đánh giá |
| :--- | :--- | :--- | :---: |
| **Unit & Web MVC Tests (Surefire)** | `0` failures, `0` errors | **`34` lớp test · `427 / 427` ca PASS** (`0` fail, `0` error, `0` skipped) | **ĐẠT** |
| **Integration Tests (Failsafe)** | `0` failures, `0` errors | **`22` lớp test · `148 / 148` ca PASS** (`0` fail, `0` error, `0` skipped) | **ĐẠT** |
| **Tổng số ca kiểm thử tự động thực thi** | `100%` PASS | **`56` lớp test · `575 / 575` ca PASS** (`0` fail, `0` error, `0` skipped) | **ĐẠT** |
| **Độ phủ JaCoCo tầng `service/` (Line)** | **`>= 75.00%`** (`NFR-07`) | **`86.90%`** (`1,619 / 1,863` dòng — vượt ngưỡng **`+11.90%`**) | **ĐẠT** |
| **Độ phủ JaCoCo toàn dự án (Line)** | Theo dõi chất lượng | **`89.20%`** (`3,801 / 4,261` dòng, `112` lớp / `10` package) | **ĐẠT** |
| **Tổng hợp `73` kịch bản `TC-*` (`D18`)** | `73 / 73` có trạng thái rõ ràng | **`72` Đạt + `1` Đạt (Ngoại lệ môi trường được chấp nhận — `TC-NFR-04`)** | **ĐẠT** |
| **Story nghiệp vụ & QA đầu vào** | `13` Story hiệu lực + `US-15..17` | **`13 / 13` Đạt** (`US-02` đã hủy theo `D18`), **`US-15..17` & `T8.2` Đạt** | **ĐẠT** |
| **Lỗi tồn đọng `Blocker` / `High`** | `0` Blocker, `0` High | **`0` Blocker · `0` High** (`0` TODO/FIXME, `0` `@Disabled`/`@Ignore`) | **ĐẠT** |
| **An toàn dữ liệu & Redaction (`NFR-02`)** | `0` secret / full PAN / CVV | **`0` rò rỉ** trong Git (working tree & full history), DB, Session, HTML & log SLF4J | **ĐẠT** |

**Kết luận tổng thể:** Hệ thống `OOSD-BonsaiCare` **ĐỦ ĐIỀU KIỆN NGHIỆM THU CHẤT LƯỢNG (`GO`)** ở mốc `T8.1`, sẵn sàng bàn giao báo cáo `D04` cho `T8.2` (đã hợp nhất `TASK-77`) và `T8.3` (`TASK-78` — đóng gói và xuất PDF nộp bài).

> **Lưu ý về độ lệch số liệu so với biên bản `TASK-77` trước đó:** Biên bản [tasks/TASK-77/verification-report.md](../../tasks/TASK-77/verification-report.md) ghi `554` ca (`424` Surefire + `130` Failsafe) tại thời điểm trước khi hợp nhất PR #27 (`US-16`) và PR #28 (`US-17` gồm `TestTraceabilityAuditTest`). Báo cáo `D04` này sử dụng số liệu hợp nhất mới nhất trên `develop` @ `baa3a5e`: **`575` ca (`427` Surefire + `148` Failsafe)**.

---

## 2. Tổng hợp kết quả theo User Story, `US-15..17`, `T8.2` & Subtask Kiểm thử

### 2.1. Ma trận kết quả 13 Story nghiệp vụ còn hiệu lực, `US-02` (đã hủy), `US-15..17` & `T8.2`

*(Ghi chú truy vết: Các mã `US-03`, `US-04`, `US-05`, `US-06`, `US-07`, `US-09`, `US-11`, `US-12`, `US-13`, `US-14`, `US-15`, `US-16` xuất hiện trực tiếp trong Javadoc/commit/PR; các mã `US-01`, `US-08`, `US-10`, `US-17` được ánh xạ theo chuỗi PR và đặc tả `T8.1`. Toàn bộ **34 lớp Surefire (`427` ca)** và **22 lớp Failsafe (`148` ca)** được phân bổ **không trùng lặp, không bỏ sót**.)*

| Story | Jira / PR merge | Phạm vi (`FR`/`EX`/`BR`/`NFR`) | Unit / Web Tests — Surefire (số ca) | Integration Tests — Failsafe (số ca) | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **`US-01`** | `TASK-11`, `TASK-13`, `TASK-15`, `TASK-16`, `TASK-17`, `TASK-19`, `TASK-79` (PR #2, #5, #15, #17) | Xác thực, phân quyền 3 lớp `BR-09`, lỗi tập trung, Master Layout Bootstrap 5, seed dữ liệu `A-09` | `SecurityConfigTest` (9), `AuthControllerTest` (5), `GlobalExceptionHandlerTest` (13), `MasterLayoutWebTests` (7), `DataInitializerTest` (13) — **47** | `AuthAndSecurityIntegrationTest` (13), `DataInitializerIntegrationTest` (8) — **21** | **ĐẠT** |
| **`US-02`** | `feat/remove-customer-actor` (PR #11) | ~~Tự đăng ký tài khoản `CUSTOMER`~~ — **Đã hủy theo quyết định `D18`**; chỉ giữ migrator tương thích đọc đơn lịch sử cũ | `LegacyOrderPaymentMigratorUnitTest` (7) — **7** | `LegacyOrderPaymentUpgradeIntegrationTest` (1) — **1** | **ĐÃ HỦY (`D18`)** *(migrator đạt)* |
| **`US-03`** | `TASK-25` (PR #7) | Thêm mới & cập nhật SP chăm sóc cây, khóa 04 trường bất biến `D4` (`FR-04`, `BR-PRD-01..07`) | `ProductServiceUnitTest` (30), `ProductServiceCrudTest` (41), `ProductFormWebTests` (14) — **85** | `ProductManagementIntegrationTest` (11), `ProductServiceIntegrationTest` (11) — **22** | **ĐẠT** |
| **`US-04`** | `TASK-29`, `TASK-30`, `TASK-31`, `TASK-84` (PR #22) | Ngừng kinh doanh & mở bán lại SP, chặn bán SP `INACTIVE`/hết hạn (`BR-PRD-04`, `BR-PRD-08`) | `ProductLifecycleUnitTest` (10), `ProductLifecycleWebTests` (3) — **13** | *(Bao phủ chéo trong `CatalogSearchIntegrationTest`, `CatalogInventoryIntegrationTest`, `SalesCheckoutIntegrationTest`)* — **0** | **ĐẠT** |
| **`US-05`** | `TASK-32`..`35`, `TASK-85` (PR #13) | Xem, tìm kiếm & lọc kết hợp danh mục theo vai trò (`FR-03`, `EX-04`, `D6`) | `CatalogSearchUnitTest` (9), `ProductSearchUnitTest` (52), `CatalogWebTests` (12) — **73** | `CatalogSearchIntegrationTest` (7) — **7** | **ĐẠT** |
| **`US-06`** | `TASK-37` (PR #3, #6) | Tra cứu tồn kho & lịch sử phiếu nhập bất biến (`FR-05`, `FR-06` đọc) | `InventoryQueryUnitTest` (6), `InventoryQueryWebTests` (5) — **11** | *(Bao phủ chéo trong `InventoryRestockIntegrationTest`, `CatalogInventoryIntegrationTest`)* — **0** | **ĐẠT** |
| **`US-07`** | `TASK-40`..`43`, `TASK-87` (PR #8) | Nhập hàng nguyên tử `PESSIMISTIC_WRITE` & sinh `StockReceipt` GUID (`FR-06`, `BR-01`, `D5`, `D11`) | `InventoryRestockUnitTest` (5) — **5** | `InventoryRestockIntegrationTest` (11) — **11** | **ĐẠT** |
| **`US-08`** | `TASK-45`..`48` (PR #14) | Khuyến mãi `EX-05b`: Decorator, Template Method & Simple Factory (`EX05-BR01..08`, `D8`) | `PricingCoreUnitTest` (12), `PricingPipelineTest` (23) — **35** | *(Bao phủ chéo trong `CartIntegrationTest`, `SalesCheckoutIntegrationTest`, `EndToEndSalesFlowIntegrationTest`)* — **0** | **ĐẠT** |
| **`US-09`** | `TASK-49` (PR #4) | Quản lý Voucher CRUD & `OrderThresholdPolicy` động (`EX-05a`, `D8`) | `VoucherServiceUnitTest` (6) — **6** | `VoucherManagementIntegrationTest` (5) — **5** | **ĐẠT** |
| **`US-10`** | `TASK-54`..`58` (PR #23) | Strategy Pattern 03 phương thức thanh toán mô phỏng tại quầy (`PAY-BR01..06`, `D18`) | `PaymentProcessorTest` (13) — **13** | *(Bao phủ chéo trong `SalesCheckoutIntegrationTest`, `EndToEndSalesFlowIntegrationTest`, `SnapshotAndPaymentSafetyIntegrationTest`)* — **0** | **ĐẠT** |
| **`US-11`** | `TASK-59`..`62`, `TASK-89` (PR #25) | Phiên giỏ hàng, tính tiền phía máy chủ, áp/gỡ Voucher (`FR-07`, `FR-08`, `BR-01..04`, `A-10`) | `CartDtoUnitTest` (7), `CartServiceUnitTest` (17) — **24** | `CartIntegrationTest` (14) — **14** | **ĐẠT** |
| **`US-12`** | `TASK-63`..`66`, `TASK-90` (PR #26) | Chốt đơn nguyên tử tại quầy, khóa `PESSIMISTIC_WRITE`, `COMPLETED`/`CANCELED` (`FR-09..11`, `D9..D12`) | `CheckoutResultUnitTest` (8), `SalesServiceCheckoutUnitTest` (14), `CartCheckoutWebTests` (6) — **28** | `SalesCheckoutIntegrationTest` (10) — **10** | **ĐẠT** |
| **`US-13`** | `TASK-68`..`71`, `TASK-91` (PR #21) | Tra cứu, tìm kiếm, lọc & phân trang đơn hàng theo phạm vi `A-07` (`FR-12.1`, `FR-12.2`, `GAP-03`) | `OrderQueryListUnitTest` (19), `OrderListWebTests` (12) — **31** | `OrderListIntegrationTest` (8) — **8** | **ĐẠT** |
| **`US-14`** | `TASK-72`, `TASK-92` (PR #10) | Chi tiết đơn hàng chỉ đọc & bảo toàn bản chụp bất biến (`FR-12.4`, `BR-08`, `PAY-BR03`) | `OrderQueryDetailUnitTest` (31) — **31** | `OrderDetailIntegrationTest` (9) — **9** | **ĐẠT** |
| **Nền tảng** | Khởi tạo & CI gốc (PR #1) | Context Spring Boot/Salespoint & ánh xạ ORM 13 bảng `database.sql` | `BonsaicareApplicationTests` (3) — **3** | `OrmMappingIntegrationTest` (5) — **5** | **ĐẠT** |
| **`US-15`** *(đầu vào)* | `TASK-80`, `TASK-81`, `TASK-93`, `TASK-94` (PR #24) | Kiểm thử tích hợp xuyên phân hệ Security, Catalog, Inventory, Orders & Persistence | — | `SecurityMatrixIntegrationTest` (3), `CatalogInventoryIntegrationTest` (3), `PersistenceAndSeedIntegrationTest` (2) — **8** | **ĐẠT** |
| **`US-16`** *(đầu vào)* | `TASK-95`..`98` (PR #27) | Kiểm thử tích hợp luồng 9 bước, 03 phương thức tại quầy, khuyến mãi, đồng thời đa luồng, bản chụp & PCI | — | `EndToEndSalesFlowIntegrationTest` (10), `ConcurrencyCheckoutRestockIntegrationTest` (3), `SnapshotAndPaymentSafetyIntegrationTest` (5) — **18** | **ĐẠT** |
| **`US-17`** *(đầu vào)* | `TASK-99` (PR #28) | Tự động hóa test suite, cổng JaCoCo `>= 75%` tầng `service/`, truy vết 73 TC & CI GitHub Actions | `TestTraceabilityAuditTest` (3) — **3** *(kèm `RegressionTestSuite` — xem mục 5.2)* | *(CI chạy trọn `./mvnw -B verify`)* — **0** | **ĐẠT** |
| **`T8.2`** *(đầu vào)* | `TASK-77` (PR #29) | Kiểm chứng phi chức năng `TC-NFR-01..06`, kiểm toán kiến trúc/phân quyền/PCI/H2/MySQL/responsive | `NfrArchitectureAuditTest` (7), `NfrProfileConfigurationTest` (1), `NfrUsabilityWebTests` (4) — **12** | `NfrAuthorizationAuditIntegrationTest` (4), `NfrPersistenceRestartIntegrationTest` (2), `NfrSecurityPciIntegrationTest` (3) — **9** | **ĐẠT** |
| **TỔNG** | **13 Story hiệu lực + `US-02` hủy + `US-15..17` + `T8.2`** | **Phủ 100% `FR-01..12`, `EX-04`, `EX-05`, `BR-01..10`, `NFR-01..07`** | **`34` lớp · `427` ca PASS** | **`22` lớp · `148` ca PASS** | **`575 / 575` ĐẠT** |

### 2.2. Phụ lục kết quả chi tiết từng lớp kiểm thử (`target/surefire-reports` & `target/failsafe-reports`)

#### A. Unit & Web MVC Tests — Surefire (`34` lớp, `427` ca, `0` lỗi)

| # | Lớp kiểm thử (`com.oosd.bonsaicare.*`) | Số ca | Fail / Err / Skip | Thời gian (s) | Trọng tâm kiểm thử |
| :-: | :--- | :-: | :-: | :-: | :--- |
| 1 | `architecture.NfrArchitectureAuditTest` | 7 | 0 / 0 / 0 | 4.147 | `open-in-view`, `UTC+7`, thin controller, SRP, no `float`/`double`, Patterns (`TC-NFR-05`) |
| 2 | `BonsaicareApplicationTests` | 3 | 0 / 0 / 0 | 39.417 | Khởi động context Salespoint, view công khai, chặn `CUSTOMER` cũ |
| 3 | `config.DataInitializerTest` | 13 | 0 / 0 / 0 | 3.352 | Biến môi trường seed, fail-fast ngoài dev/test, idempotency, `BusinessTime` |
| 4 | `config.LegacyOrderPaymentMigratorUnitTest` | 7 | 0 / 0 / 0 | 0.488 | Migrator an toàn allowlist & tương thích đọc đơn lịch sử trước `D18` |
| 5 | `config.MasterLayoutWebTests` | 7 | 0 / 0 / 0 | 1.237 | Navbar phân vai, badge giỏ hàng, Bootstrap 5 offline, flash slots (`TC-NFR-01`) |
| 6 | `config.NfrProfileConfigurationTest` | 1 | 0 / 0 / 0 | 0.014 | Profile mặc định `h2` & cấu hình `mysql` tắt H2 console (`TC-NFR-04`, `06`) |
| 7 | `config.SecurityConfigTest` | 9 | 0 / 0 / 0 | 19.112 | Redirect theo vai trò, rotation session ID, CSRF, H2 console profile gate |
| 8 | `controller.AuthControllerTest` | 5 | 0 / 0 / 0 | 0.019 | `GET /`, `GET /login`, banner lỗi/disabled/logout, `resolveDefaultTargetUrl` |
| 9 | `controller.CartCheckoutWebTests` | 6 | 0 / 0 / 0 | 6.252 | `POST /sales/checkout`: `302` PRG, `200 CANCELED`, `400`, `409`, `403` |
| 10 | `controller.CatalogWebTests` | 12 | 0 / 0 / 0 | 2.307 | Phạm vi danh mục vai trò, nút giỏ vô hiệu, bộ lọc, CSRF đổi trạng thái |
| 11 | `controller.InventoryQueryWebTests` | 5 | 0 / 0 / 0 | 1.234 | Tra cứu tồn kho & phiếu nhập, phân quyền `STAFF` `403` (`TC-INV-01`, `06`, `07`) |
| 12 | `controller.NfrUsabilityWebTests` | 4 | 0 / 0 / 0 | 5.542 | `lang="vi"`, offline CSS/JS, `.table-responsive`, `<= 3` click, lỗi `403`/`404`/`500` |
| 13 | `controller.OrderListWebTests` | 12 | 0 / 0 / 0 | 4.533 | `GET /orders` theo vai trò, phân trang giữ filter, chuẩn hóa tham số lỗi |
| 14 | `controller.ProductFormWebTests` | 14 | 0 / 0 / 0 | 2.512 | `GET/POST /products`, khóa 4 trường `D4`, giữ dữ liệu form `400`, RBAC & CSRF |
| 15 | `controller.ProductLifecycleWebTests` | 3 | 0 / 0 / 0 | 0.432 | Ngừng bán/mở bán lại, chặn mở bán SP hết hạn (`TC-PRD-07`, `08`) |
| 16 | `dto.CartDtoUnitTest` | 7 | 0 / 0 / 0 | 0.028 | Hợp đồng DbC `CartLineView`, `CartView`, `CartCheckoutForm` & Redaction |
| 17 | `dto.CheckoutResultUnitTest` | 8 | 0 / 0 / 0 | 0.029 | Hợp đồng DbC & factory của `CheckoutResult` (`COMPLETED`/`FAILED`) |
| 18 | `exception.GlobalExceptionHandlerTest` | 13 | 0 / 0 / 0 | 4.055 | Ánh xạ `errorCode` (`SDD §6.3`), HTTP `400`/`403`/`404`/`405`/`409`/`500` |
| 19 | `service.CartServiceUnitTest` | 17 | 0 / 0 / 0 | 0.818 | Cộng dồn giỏ, chặn vượt tồn `A-10`, áp/gỡ voucher, đánh giá lại giá DB |
| 20 | `service.CatalogSearchUnitTest` | 9 | 0 / 0 / 0 | 0.077 | Bộ lọc `EX-04`, rule `GENERAL`, 404 SP `INACTIVE`, ranh giới HSD |
| 21 | `service.InventoryQueryUnitTest` | 6 | 0 / 0 / 0 | 0.047 | Lọc tồn `IN_STOCK`/`OUT_OF_STOCK`, sắp xếp `StockReceipt` mới nhất trước |
| 22 | `service.InventoryRestockUnitTest` | 5 | 0 / 0 / 0 | 0.053 | Khóa trước kiểm tra, tăng tồn nguyên tử, bất biến `StockReceipt` |
| 23 | `service.OrderQueryDetailUnitTest` | 31 | 0 / 0 / 0 | 0.357 | Ownership `A-07`, snapshot SP/voucher, che số thẻ PCI, tương thích đơn cũ |
| 24 | `service.OrderQueryListUnitTest` | 19 | 0 / 0 / 0 | 0.134 | Phân nhánh `MANAGER` vs `STAFF` thuần, lọc `status`, `keyword`, phân trang 20 |
| 25 | `service.payment.PaymentProcessorTest` | 13 | 0 / 0 / 0 | 0.057 | Strategy Pattern 03 PT (`CASH`, `CREDIT_CARD` Luhn, `BANK_TRANSFER_QR`), `TC-PAY-01..06` |
| 26 | `service.pricing.PricingCoreUnitTest` | 12 | 0 / 0 / 0 | 0.028 | Hợp đồng DbC `PricingContext`, `AppliedDiscount`, `PriceBreakdown`, chống tràn `long` |
| 27 | `service.pricing.PricingPipelineTest` | 23 | 0 / 0 / 0 | 0.055 | Toán học Decorator + Template Method + Factory, `TC-VCH-01..05` |
| 28 | `service.ProductLifecycleUnitTest` | 10 | 0 / 0 / 0 | 0.042 | Chuyển trạng thái `ACTIVE`/`INACTIVE` và ranh giới HSD `UTC+7` |
| 29 | `service.ProductSearchUnitTest` | 52 | 0 / 0 / 0 | 0.252 | Toàn bộ tổ hợp lọc `EX-04`, `GENERAL`, khóa `D4`, bulk lookup |
| 30 | `service.ProductServiceCrudTest` | 41 | 0 / 0 / 0 | 0.179 | Validation, HSD 4 nhóm, `DataIntegrityViolation`, khóa 04 trường `D4` |
| 31 | `service.ProductServiceUnitTest` | 30 | 0 / 0 / 0 | 0.171 | Tạo/cập nhật SP, Bean Validation, biên `expiryDate` `UTC+7` |
| 32 | `service.SalesServiceCheckoutUnitTest` | 14 | 0 / 0 / 0 | 0.483 | `InOrder` khóa theo `productId` tăng dần, đổi giá `409`, `CANCELED`, 1 transaction |
| 33 | `service.VoucherServiceUnitTest` | 6 | 0 / 0 / 0 | 0.043 | CRUD voucher, khóa mã `code`, toggle, biên thời gian, `OrderThresholdPolicy` |
| 34 | `support.TestTraceabilityAuditTest` | 3 | 0 / 0 / 0 | 0.129 | Audit tự động 73 mã `TC-*`, `open-in-view: false`, `README` JDK 25 (`TC-NFR-07`) |
| — | **Tổng Surefire** | **427** | **0 / 0 / 0** | — | **100% PASS** |

#### B. Integration Tests — Failsafe (`22` lớp, `148` ca, `0` lỗi)

| # | Lớp kiểm thử (`com.oosd.bonsaicare.*`) | Số ca | Fail / Err / Skip | Thời gian (s) | Trọng tâm kiểm thử |
| :-: | :--- | :-: | :-: | :-: | :--- |
| 1 | `config.DataInitializerIntegrationTest` | 8 | 0 / 0 / 0 | 55.123 | Seed 4 tài khoản BCrypt, 8+ SP, restart H2 file x2, `seed-data.sql`, `mysql` env |
| 2 | `controller.AuthAndSecurityIntegrationTest` | 13 | 0 / 0 / 0 | 8.942 | Toàn bộ `TC-AUT-01..12` end-to-end với `SecurityConfig` & DB thật |
| 3 | `controller.CartIntegrationTest` | 14 | 0 / 0 / 0 | 3.119 | `TC-SAL-02..05`, `TC-VCH-06..08`, cô lập session giữa các nhân viên |
| 4 | `controller.CatalogSearchIntegrationTest` | 7 | 0 / 0 / 0 | 4.500 | `TC-PRD-07`, `09`, `10`, `11` ngoài transaction (`open-in-view: false`) |
| 5 | `controller.InventoryRestockIntegrationTest` | 11 | 0 / 0 / 0 | 1.918 | `TC-INV-02..06`, rollback nguyên tử, chờ khóa đồng thời với discontinue/expire |
| 6 | `controller.LegacyOrderPaymentUpgradeIntegrationTest` | 1 | 0 / 0 / 0 | 8.074 | Nâng cấp H2 file đọc đơn `COD`/`PAY_LATER` lịch sử sau restart |
| 7 | `controller.OrderDetailIntegrationTest` | 9 | 0 / 0 / 0 | 1.114 | `TC-ORD-03..07`, khách vãng lai tùy chọn, `404` ID sai, snapshot bất biến |
| 8 | `controller.OrderListIntegrationTest` | 8 | 0 / 0 / 0 | 3.490 | `TC-ORD-01`, `02`, `08`, cô lập `A-07`, phân trang `> 20` đơn (`AC-3`) |
| 9 | `controller.ProductManagementIntegrationTest` | 11 | 0 / 0 / 0 | 2.741 | `TC-PRD-01..06`, `12`, race condition trùng mã & khóa `D4` với restock |
| 10 | `controller.SalesCheckoutIntegrationTest` | 10 | 0 / 0 / 0 | 3.733 | `TC-SAL-01..10`, `TC-VCH-09`, `11`, `TC-PAY-01..06`, audit PCI DB/log |
| 11 | `controller.VoucherManagementIntegrationTest` | 5 | 0 / 0 / 0 | 0.906 | `TC-VCH-09`, `10`, đổi chính sách ngưỡng tức thì, `STAFF` `403` |
| 12 | `integration.CatalogInventoryIntegrationTest` | 3 | 0 / 0 / 0 | 2.530 | **`US-15`:** Liên phân hệ tạo SP, lọc `EX-04`, khóa `D4` & nhập kho |
| 13 | `integration.ConcurrencyCheckoutRestockIntegrationTest` | 3 | 0 / 0 / 0 | 0.571 | **`US-16`:** 2 NV tranh đơn vị cuối, restock+checkout đồng thời, multi-SKU chống deadlock |
| 14 | `integration.EndToEndSalesFlowIntegrationTest` | 10 | 0 / 0 / 0 | 1.966 | **`US-16`:** Luồng 9 bước 3 PT, PRG F5, xếp chồng voucher+ngưỡng, chặn biên 0 VND |
| 15 | `integration.NfrAuthorizationAuditIntegrationTest` | 4 | 0 / 0 / 0 | 0.598 | **`T8.2`:** Kiểm toán 3 lớp `BR-09`, 19 tuyến quản trị, 10 tuyến quầy, `h2-console` |
| 16 | `integration.NfrPersistenceRestartIntegrationTest` | 2 | 0 / 0 / 0 | 4.465 | **`T8.2`:** Đủ 4 nghiệp vụ qua 2 chu kỳ restart trên H2 file & `MODE=MySQL` |
| 17 | `integration.NfrSecurityPciIntegrationTest` | 3 | 0 / 0 / 0 | 0.314 | **`T8.2`:** SQL BCrypt 100%, PCI 3 luồng thẻ trên DB/Session/HTML/SLF4J, `HttpOnly` |
| 18 | `integration.PersistenceAndSeedIntegrationTest` | 2 | 0 / 0 / 0 | 2.087 | **`US-15`:** Seed baseline lũy đẳng & bền vững H2 file restart (`TC-NFR-04`) |
| 19 | `integration.SecurityMatrixIntegrationTest` | 3 | 0 / 0 / 0 | 1.086 | **`US-15`:** Ma trận `TC-AUT-01..12` & `TC-ORD-03` 3 lớp độc lập |
| 20 | `integration.SnapshotAndPaymentSafetyIntegrationTest` | 5 | 0 / 0 / 0 | 0.480 | **`US-16`:** `CANCELED` tồn ròng 0, đổi giá `409`, snapshot bất biến, PCI, `BR-10` |
| 21 | `repository.OrmMappingIntegrationTest` | 5 | 0 / 0 / 0 | 0.198 | Ánh xạ JPA 13 bảng, `PESSIMISTIC_WRITE`, LOB snapshot & Salespoint lifecycle |
| 22 | `service.ProductServiceIntegrationTest` | 11 | 0 / 0 / 0 | 0.727 | `open-in-view: false`, bulk read, khóa `D4`, tranh chấp mã đồng thời |
| — | **Tổng Failsafe** | **148** | **0 / 0 / 0** | — | **100% PASS** |

---

## 3. Báo cáo Độ phủ Mã nguồn JaCoCo `0.8.14` (`NFR-07`, ngưỡng `>= 75%` tầng `service/`)

Cổng kiểm soát độ phủ tự động được cấu hình trong [pom.xml](../../pom.xml) (`jacoco-maven-plugin:0.8.14`, execution `check-service-line-coverage`, `LINE COVEREDRATIO >= 0.75` cho `com.oosd.bonsaicare.service.*` và `com.oosd.bonsaicare.service..*`) và chạy tự động trong GitHub Actions tại [.github/workflows/ci.yml](../../.github/workflows/ci.yml) (`./mvnw -B verify`, tải lên artifact `target/surefire-reports`, `target/failsafe-reports`, `target/site/jacoco` lưu 14 ngày).

Kết quả chạy thực tế `jacoco:report` & `jacoco:check` (`Analyzed bundle 'bonsaicare' with 112 classes` → **`All coverage checks have been met.`**):

### 3.1. Tổng hợp độ phủ theo toàn bộ `10` package

| Package | Số lớp | Line Covered / Total | **Line %** | Branch Covered / Total | Branch % | Instruction % | Method % |
| :--- | :-: | :---: | :---: | :---: | :---: | :---: | :---: |
| `com.oosd.bonsaicare` | 1 | 3 / 6 | 50.00% | 0 / 0 | 100.00% | 46.67% | 66.67% |
| `com.oosd.bonsaicare.config` | 18 | 579 / 630 | 91.90% | 258 / 338 | 76.33% | 92.50% | 95.83% |
| `com.oosd.bonsaicare.controller` | 6 | 536 / 578 | 92.73% | 128 / 184 | 69.57% | 92.35% | 96.47% |
| `com.oosd.bonsaicare.dto` | 19 | 440 / 461 | 95.44% | 165 / 214 | 77.10% | 94.73% | 99.41% |
| `com.oosd.bonsaicare.exception` | 17 | 141 / 159 | 88.68% | 24 / 32 | 75.00% | 90.08% | 92.16% |
| `com.oosd.bonsaicare.model` | 18 | 465 / 546 | 85.16% | 187 / 309 | 60.52% | 79.79% | 94.08% |
| `com.oosd.bonsaicare.repository` | 1 | 18 / 18 | 100.00% | 2 / 2 | 100.00% | 100.00% | 100.00% |
| **`com.oosd.bonsaicare.service`** | **15** | **1,277 / 1,495** | **85.42%** | **625 / 945** | **66.14%** | **86.51%** | **96.60%** |
| **`com.oosd.bonsaicare.service.payment`** | **8** | **212 / 236** | **89.83%** | **109 / 144** | **75.69%** | **90.56%** | **100.00%** |
| **`com.oosd.bonsaicare.service.pricing`** | **9** | **130 / 132** | **98.48%** | **68 / 74** | **91.89%** | **98.70%** | **100.00%** |
| **TỔNG TẦNG `service/` (`NFR-07 >= 75%`)** | **32** | **1,619 / 1,863** | **`86.90%`** | **802 / 1,163** | **68.96%** | **87.92%** | **97.35%** |
| **TỔNG TOÀN DỰ ÁN** | **112** | **3,801 / 4,261** | **`89.20%`** | **1,566 / 2,242** | **69.85%** | **88.94%** | **96.47%** |

### 3.2. Chi tiết toàn bộ `32` lớp & inner record tầng `service/`

| Lớp (`com.oosd.bonsaicare.*`) | Line Covered / Total | **Line %** | Branch Covered / Total | Branch % |
| :--- | :---: | :---: | :---: | :---: |
| `service.CartItemValidator` | 99 / 118 | 83.90% | 40 / 50 | 80.00% |
| `service.CartPricingEvaluator` | 21 / 22 | 95.45% | 9 / 10 | 90.00% |
| `service.CartPricingEvaluator.PricingEvaluation` | 1 / 1 | 100.00% | 0 / 0 | 100.00% |
| `service.CartService` | 76 / 80 | 95.00% | 23 / 30 | 76.67% |
| `service.CheckoutOrderAssembler` | 68 / 70 | 97.14% | 37 / 42 | 88.10% |
| `service.CheckoutOrderAssembler.ResolvedCartLine` | 1 / 1 | 100.00% | 0 / 0 | 100.00% |
| `service.InventoryService` | 103 / 107 | 96.26% | 41 / 50 | 82.00% |
| `service.OrderPaymentSnapshotFormatter` | 121 / 177 | 68.36% | 66 / 163 | 40.49% |
| `service.OrderQueryService` | 224 / 239 | 93.72% | 129 / 162 | 79.63% |
| `service.OrderVoucherSnapshotEvaluator` | 54 / 114 | 47.37% | 44 / 136 | 32.35% |
| `service.ProductConstraintTranslator` | 13 / 33 | 39.39% | 13 / 38 | 34.21% |
| `service.ProductFieldValidator` | 84 / 87 | 96.55% | 78 / 88 | 88.64% |
| `service.ProductService` | 157 / 160 | 98.13% | 57 / 60 | 95.00% |
| `service.SalesService` | 155 / 172 | 90.12% | 54 / 68 | 79.41% |
| `service.VoucherService` | 100 / 114 | 87.72% | 34 / 48 | 70.83% |
| `service.payment.BankTransferQrPaymentStrategy` | 43 / 46 | 93.48% | 19 / 24 | 79.17% |
| `service.payment.CashPaymentStrategy` | 37 / 41 | 90.24% | 10 / 12 | 83.33% |
| `service.payment.CreditCardPaymentStrategy` | 67 / 74 | 90.54% | 32 / 42 | 76.19% |
| `service.payment.PaymentExecutionResult` | 12 / 18 | 66.67% | 18 / 28 | 64.29% |
| `service.payment.PaymentProcessor` | 32 / 33 | 96.97% | 13 / 14 | 92.86% |
| `service.payment.PaymentRequest` | 14 / 14 | 100.00% | 9 / 10 | 90.00% |
| `service.payment.PaymentStrategy` | 1 / 1 | 100.00% | 3 / 4 | 75.00% |
| `service.payment.QrPaymentPreview` | 6 / 9 | 66.67% | 5 / 10 | 50.00% |
| `service.pricing.AppliedDiscount` | 11 / 11 | 100.00% | 14 / 14 | 100.00% |
| `service.pricing.BaseOrderPriceCalculator` | 3 / 3 | 100.00% | 0 / 0 | 100.00% |
| `service.pricing.FixedAmountVoucherDecorator` | 17 / 18 | 94.44% | 6 / 8 | 75.00% |
| `service.pricing.OrderThresholdDiscountDecorator` | 24 / 24 | 100.00% | 14 / 14 | 100.00% |
| `service.pricing.PercentageVoucherDecorator` | 23 / 24 | 95.83% | 8 / 10 | 80.00% |
| `service.pricing.PriceBreakdown` | 24 / 24 | 100.00% | 15 / 16 | 93.75% |
| `service.pricing.PricingContext` | 5 / 5 | 100.00% | 2 / 2 | 100.00% |
| `service.pricing.PricingDecorator` | 7 / 7 | 100.00% | 0 / 0 | 100.00% |
| `service.pricing.PricingPipelineFactory` | 16 / 16 | 100.00% | 9 / 10 | 90.00% |

**Nhận xét kỹ thuật về 5 lớp helper dưới `75%`:**
- Toàn bộ **06 service nghiệp vụ cốt lõi** (`ProductService` `98.13%`, `InventoryService` `96.26%`, `CartService` `95.00%`, `OrderQueryService` `93.72%`, `SalesService` `90.12%`, `VoucherService` `87.72%`), toàn bộ **cụm Decorator `service.pricing`** (`94.44%–100.00%`) và toàn bộ **03 Strategy `service.payment`** (`90.24%–93.48%`, `PaymentProcessor` `96.97%`) đều vượt xa ngưỡng `75%`.
- 05 lớp helper dưới `75%` chỉ chứa các nhánh phòng thủ / tương thích định dạng hiếm gặp, không gây rủi ro nghiệp vụ:
  - `ProductConstraintTranslator` (`39.39%`): ánh xạ SQL constraint theo nhiều dialect (MySQL error code, nested cause chain ngoài H2).
  - `OrderVoucherSnapshotEvaluator` (`47.37%`): nhánh fallback phân tích snapshot JSON/chuỗi cũ khi trường voucher bị chỉnh sửa hoặc thiếu key.
  - `OrderPaymentSnapshotFormatter` (`68.36%`): nhánh tương thích đơn lịch sử trước `D18` và định dạng chuỗi snapshot bị lỗi cấu trúc.
  - `PaymentExecutionResult` (`66.67%`) & `QrPaymentPreview` (`66.67%`): nhánh guard `Objects.requireNonNull` / `IllegalArgumentException` phòng thủ ở record compact constructor.

---

## 4. Ma trận Nghiệm thu Toàn bộ `73` Kịch bản `TC-*` (`D18`)

### 4.1. Tổng hợp trạng thái theo 08 nhóm kịch bản

| Nhóm | Khoảng mã | Tổng số | Đạt | Đạt (Ngoại lệ chấp nhận) | Không đạt | Chưa chạy |
| :--- | :--- | :-: | :-: | :-: | :-: | :-: |
| Sản phẩm & Danh mục (`T01`) | `TC-PRD-01..12` | 12 | 12 | 0 | 0 | 0 |
| Tồn kho & Nhập hàng (`T02`) | `TC-INV-01..07` | 7 | 7 | 0 | 0 | 0 |
| Bán hàng tại quầy (`T02`) | `TC-SAL-01..10` | 10 | 10 | 0 | 0 | 0 |
| Khuyến mãi & Decorator (`T02`) | `TC-VCH-01..11` | 11 | 11 | 0 | 0 | 0 |
| Thanh toán mô phỏng 03 PT (`T02`) | `TC-PAY-01..06` | 6 | 6 | 0 | 0 | 0 |
| Tài khoản, Phiên & Phân quyền (`T03`) | `TC-AUT-01..12` | 12 | 12 | 0 | 0 | 0 |
| Tra cứu & Chi tiết Đơn hàng (`T03`) | `TC-ORD-01..08` | 8 | 8 | 0 | 0 | 0 |
| Phi chức năng (`T03`) | `TC-NFR-01..07` | 7 | 6 | 1 (`TC-NFR-04`) | 0 | 0 |
| **TỔNG CỘNG** | **73 mã `TC-*`** | **73** | **72** | **1** | **0** | **0** |

### 4.2. Nhóm `TC-PRD-*` — Sản phẩm, Vòng đời & Lọc `EX-04` (`12 / 12` Đạt)

| Mã TC | Loại | Dữ liệu đầu vào & Kịch bản kiểm thử | Kết quả mong đợi | Lớp / Phương thức kiểm thử & Bằng chứng | Kết quả thực tế |
| :--- | :---: | :--- | :--- | :--- | :---: |
| **`TC-PRD-01`** | `Integration` + `Unit` | `MANAGER` thêm mới SP nhóm `FERTILIZER` đủ thuộc tính đặc thù, HSD `>= today` (`UTC+7`) | Lưu `ACTIVE`, tồn kho khởi tạo `= 0` | `ProductManagementIntegrationTest.tcPrd01_*`, `ProductServiceUnitTest`, `CatalogInventoryIntegrationTest` | **Đạt** |
| **`TC-PRD-02`** | `Integration` + `Unit` | `MANAGER` thêm `WATERING_CAN` / `PRUNING_TOOL` | `expiryDate = null`, hiển thị `"Không áp dụng"` | `ProductManagementIntegrationTest.tcPrd02_*`, `ProductServiceUnitTest`, `ProductFormWebTests` | **Đạt** |
| **`TC-PRD-03`** | `Integration` + `Unit` | Thêm SP trùng `productCode` (không phân biệt hoa/thường, trùng mã `INACTIVE`, đua đồng thời) | Từ chối `400`, giữ form; tạo đồng thời chỉ `1` thành công | `ProductManagementIntegrationTest.tcPrd03_*`, `ProductServiceUnitTest`, `ProductServiceIntegrationTest` | **Đạt** |
| **`TC-PRD-04`** | `Integration` + `Unit` | Thêm/sửa SP có `price <= 0`, thiếu quy cách/loại cây/mục đích | Từ chối `400`, báo lỗi chi tiết từng trường | `ProductManagementIntegrationTest.tcPrd04_*`, `ProductServiceUnitTest`, `ProductFormWebTests` | **Đạt** |
| **`TC-PRD-05`** | `Integration` + `Unit` | `FERTILIZER` thiếu hạn hoặc `< today`; `SOIL` vô cơ (`Akadama`) bỏ trống `expiryDate` | `FERTILIZER` bị từ chối; `SOIL` không hạn lưu thành công (`null`) | `ProductManagementIntegrationTest.tcPrd05_*`, `ProductServiceUnitTest` | **Đạt** |
| **`TC-PRD-06`** | `Integration` + `Unit` | Cập nhật tên/giá SP đã có đơn cũ; thử sửa 4 trường khóa (`expiryDate`, `category`, `saleUnit`, `packagingSpec`) khi đã có tồn/phiếu nhập/đơn (`D4`) | Đổi tên/giá OK (đơn cũ giữ nguyên); chặn sửa 4 trường khóa kể cả đua đồng thời với restock | `ProductManagementIntegrationTest.tcPrd06_*`, `d4_postEdit*`, `CatalogInventoryIntegrationTest` | **Đạt** |
| **`TC-PRD-07`** | `Integration` + `Web MVC` | Ngừng kinh doanh SP đã có đơn cũ; `STAFF` tìm, mở `GET /catalog/{id}` và thử thêm giỏ | Đơn cũ nguyên vẹn; ẩn khỏi quầy; `GET /catalog/{id}` trả `404`; chặn thêm giỏ | `CatalogSearchIntegrationTest.tcPrd07_*`, `ProductLifecycleWebTests.tcPrd07_*` | **Đạt** |
| **`TC-PRD-08`** | `Web MVC` + `Unit` | `FERTILIZER` quá hạn `expiryDate < today` (`UTC+7`); thử mở bán lại hoặc bán | Gắn nhãn `"Đã hết hạn"`, vô hiệu hóa mở bán/thêm giỏ, POST trực tiếp trả `400` | `ProductLifecycleWebTests.tcPrd08_*`, `ProductLifecycleUnitTest`, `ProductSearchUnitTest` | **Đạt** |
| **`TC-PRD-09`** | `Integration` + `Unit` | `STAFF` tìm kiếm theo một phần mã/tên tiếng Việt có dấu, khác hoa/thường, thừa khoảng trắng | Trả đúng SP `ACTIVE` khớp từ khóa sau `trim()` | `CatalogSearchIntegrationTest.tcPrd09_*`, `CatalogSearchUnitTest`, `ProductSearchUnitTest` | **Đạt** |
| **`TC-PRD-10`** | `Integration` + `Unit` | Lọc kết hợp `Bonsai` + `Cắt tỉa & Tạo dáng` + nhóm hàng (gồm `GENERAL`); thử gán `GENERAL` kèm `Bonsai` | Trả đúng phép giao AND có `GENERAL`; từ chối `GENERAL` lẫn loại cây cụ thể | `CatalogSearchIntegrationTest.tcPrd10_*`, `CatalogInventoryIntegrationTest`, `ProductServiceUnitTest` | **Đạt** |
| **`TC-PRD-11`** | `Integration` + `Web MVC` | Lọc tổ hợp không có kết quả, tham số lọc lỗi, sau đó bấm `Đặt lại` | Giữ nguyên tiêu chí đã chọn, báo không có kết quả; `Đặt lại` khôi phục SP `ACTIVE` | `CatalogSearchIntegrationTest.tcPrd11_*`, `CatalogWebTests` | **Đạt** |
| **`TC-PRD-12`** | `Integration` | `STAFF` thuần gửi HTTP trực tiếp vào các tuyến thêm/sửa/ngừng bán; thiếu CSRF; `owner` hợp lệ | `STAFF` nhận `403`, thiếu CSRF `403`, ẩn danh `302 /login`, `owner` thành công | `ProductManagementIntegrationTest.tcPrd12_*` | **Đạt** |

### 4.3. Nhóm `TC-INV-*` — Tồn kho & Nhập hàng (`7 / 7` Đạt)

| Mã TC | Loại | Dữ liệu đầu vào & Kịch bản kiểm thử | Kết quả mong đợi | Lớp / Phương thức kiểm thử & Bằng chứng | Kết quả thực tế |
| :--- | :---: | :--- | :--- | :--- | :---: |
| **`TC-INV-01`** | `Web MVC` + `Unit` | `MANAGER` mở `GET /inventory`, lọc `Hết hàng (stock == 0)` | Hiện đúng tồn `UniqueInventory`, lọc đúng `stock == 0`, vô hiệu hóa nút nhập SP không đủ điều kiện | `InventoryQueryWebTests.tcInv01*`, `InventoryQueryUnitTest` | **Đạt** |
| **`TC-INV-02`** | `Integration` + `Unit` | `MANAGER` / `owner` nhập `+50` cho SP `ACTIVE` (tồn `10`) và đất vô cơ | Tồn tăng đúng, tạo `StockReceipt` (`stockBefore`, `stockAfter`, `performedBy`, `receivedAt`, `GUID`), bỏ qua trường client giả mạo | `InventoryRestockIntegrationTest.tcInv02*`, `InventoryRestockUnitTest`, `CatalogInventoryIntegrationTest` | **Đạt** |
| **`TC-INV-03`** | `Integration` + `Unit` | Nhập số lượng `0`, `-5`, `2.5` | Trả `400` thông báo tiếng Việt số nguyên dương; tồn kho & `StockReceipt` không đổi | `InventoryRestockIntegrationTest.tcInv03*`, `InventoryRestockUnitTest` | **Đạt** |
| **`TC-INV-04`** | `Integration` + `Unit` | Nhập hàng cho SP `INACTIVE` hoặc `FERTILIZER` hết hạn | Trả `400` kèm hướng dẫn mở bán lại / tạo mã mới; không đổi kho | `InventoryRestockIntegrationTest.tcInv04*`, `InventoryRestockUnitTest` | **Đạt** |
| **`TC-INV-05`** | `Integration` | `note` dài `256` ký tự hoặc `productId` không tồn tại | Trả `400` (note > 255) / `404` (thiếu SP); dữ liệu không đổi | `InventoryRestockIntegrationTest.tcInv05*` | **Đạt** |
| **`TC-INV-06`** | `Integration` + `Web MVC` | `STAFF`, ẩn danh, thiếu CSRF truy cập `/inventory/**` & `POST /inventory/restock` | `STAFF` & thiếu CSRF nhận `403`, ẩn danh `302 /login`; kho & phiếu nhập giữ nguyên | `InventoryQueryWebTests.tcInv06*`, `InventoryRestockIntegrationTest.tcInv06*` | **Đạt** |
| **`TC-INV-07`** | `Web MVC` + `Unit` | `MANAGER` mở lịch sử phiếu nhập & lọc mã/tên sản phẩm | Sắp xếp mới nhất trước (kèm tie-breaker), snapshot bất biến, `open-in-view: false` an toàn | `InventoryQueryWebTests.tcInv07*`, `InventoryQueryUnitTest` | **Đạt** |

### 4.4. Nhóm `TC-SAL-*` — Bán hàng tại quầy & Đồng thời (`10 / 10` Đạt)

| Mã TC | Loại | Dữ liệu đầu vào & Kịch bản kiểm thử | Kết quả mong đợi | Lớp / Phương thức kiểm thử & Bằng chứng | Kết quả thực tế |
| :--- | :---: | :--- | :--- | :--- | :---: |
| **`TC-SAL-01`** | `Integration` | Luồng 9 bước (không voucher), thử đủ tổ hợp khách vãng lai (trống, chỉ tên, chỉ SĐT, đủ cả hai) + F5 PRG | `OPEN → PAID → COMPLETED`, trừ tồn đúng, xóa giỏ, `302` PRG không trùng đơn | `SalesCheckoutIntegrationTest.tcSal01_*`, `EndToEndSalesFlowIntegrationTest` | **Đạt** |
| **`TC-SAL-02`** | `Integration` + `Unit` | Thêm/sửa SL `0`, `-1`, `1.5`; chốt đơn giỏ rỗng | Trả `400`, giữ SL cũ / chặn giỏ rỗng, `0` đơn, `0` trừ kho | `CartIntegrationTest.tcSal02_*`, `SalesCheckoutIntegrationTest.tcSal02_*`, `CartServiceUnitTest` | **Đạt** |
| **`TC-SAL-03`** | `Integration` + `Unit` | Thêm SP `INACTIVE` hoặc SP trong giỏ bị ngừng bán trước lúc xác nhận | Chặn ở cả lớp giỏ và lớp checkout; không tạo đơn `COMPLETED`, tồn giữ nguyên | `CartIntegrationTest.tcSal03_*`, `SalesCheckoutIntegrationTest.tcSal02_03_*`, `SalesServiceCheckoutUnitTest` | **Đạt** |
| **`TC-SAL-04`** | `Integration` + `Unit` | `FERTILIZER` / `SOIL` có hạn quá hạn `UTC+7` lúc thêm giỏ / xác nhận | Từ chối kèm thông báo hết hạn; tồn kho không đổi | `CartIntegrationTest.tcSal04_*`, `SalesCheckoutIntegrationTest.tcSal02_03_*`, `SalesServiceCheckoutUnitTest` | **Đạt** |
| **`TC-SAL-05`** | `Integration` + `Unit` | Thêm vượt tồn (`stock=3`, thêm `5`); tồn giảm `< SL` trước khi checkout | Chặn cứng ở giỏ (`A-10` không giữ chỗ); giảm giữa chừng rollback nguyên tử, giữ giỏ | `CartIntegrationTest.tcSal05_*`, `SalesCheckoutIntegrationTest.tcSal02_03_*`, `SalesServiceCheckoutUnitTest` | **Đạt** |
| **`TC-SAL-06`** | `Integration` | Chọn giả lập thanh toán thất bại (`simulateSuccess=false`) trên giỏ đủ tồn | Lưu đơn `CANCELED`, `paymentStatus=FAILED` kèm `cancelReason`, tồn ròng `= 0`, giữ giỏ | `SalesCheckoutIntegrationTest.tcSal06_*`, `SnapshotAndPaymentSafetyIntegrationTest` | **Đạt** |
| **`TC-SAL-07`** | `Integration` | 2 NV (`staff1`, `staff2`) tranh `1` đơn vị cuối; `MANAGER` nhập kho đồng thời `STAFF` chốt đơn; multi-SKU ngược thứ tự | Đúng `1` đơn thành công, không âm tồn, phiếu nhập khớp `stockBefore`/`stockAfter`, không deadlock | `SalesCheckoutIntegrationTest.tcSal07_*`, `ConcurrencyCheckoutRestockIntegrationTest` (3/3) | **Đạt** |
| **`TC-SAL-08`** | `Integration` + `Web MVC` | Giả mạo `total`/`unitPrice` từ client; `MANAGER` đổi giá DB khi SP nằm trong giỏ | Bỏ qua tiền client gửi; đổi giá DB ném `PriceChangedException` (`409`), cập nhật giỏ | `SalesCheckoutIntegrationTest.tcSal08_*`, `SnapshotAndPaymentSafetyIntegrationTest`, `CartCheckoutWebTests` | **Đạt** |
| **`TC-SAL-09`** | `Integration` | Đổi tên/giá và ngừng bán SP sau khi đơn đã `COMPLETED` | Đơn cũ giữ nguyên `OrderItemSnapshot` lúc bán (mã, tên, quy cách, đơn giá, thành tiền) | `SalesCheckoutIntegrationTest.tcSal09_*`, `SnapshotAndPaymentSafetyIntegrationTest` | **Đạt** |
| **`TC-SAL-10`** | `Integration` | Thử chuyển trạng thái trái quy tắc (`COMPLETED → CANCELED`, `OPEN → COMPLETED` bỏ qua `payOrder`) | Bị Salespoint / miền `BonsaiOrder` từ chối nghiêm ngặt (`BR-10`) | `SalesCheckoutIntegrationTest.tcSal10_*`, `SnapshotAndPaymentSafetyIntegrationTest` | **Đạt** |

### 4.5. Nhóm `TC-VCH-*` — Voucher & Decorator Pattern (`11 / 11` Đạt)

| Mã TC | Loại | Dữ liệu đầu vào & Kịch bản kiểm thử | Kết quả mong đợi | Lớp / Phương thức kiểm thử & Bằng chứng | Kết quả thực tế |
| :--- | :---: | :--- | :--- | :--- | :---: |
| **`TC-VCH-01`** | `Unit` | Voucher `PERCENTAGE` `10%` (`min=200k`, `max=50k`) cho giỏ `220.000` (`"  bonsai10  "`) | Chuẩn hóa `BONSAI10`, giảm `22.000`, `payableTotal = 198.000 VND` | `PricingPipelineTest.tcVch01_*` | **Đạt** |
| **`TC-VCH-02`** | `Unit` | Làm tròn xuống `205.555 × 10%`; chạm trần `700.000 × 10%` (trần `50.000`) | `205.555 → -20.555 (185.000)`; `700.000 → -50.000 (650.000)` | `PricingPipelineTest.tcVch02_*` (2 test) | **Đạt** |
| **`TC-VCH-03`** | `Unit` | Voucher `FIXED_AMOUNT` `30.000` (`min=150k`) cho giỏ `180.000` | Giảm `30.000`, `payableTotal = 150.000 VND` | `PricingPipelineTest.tcVch03_*` | **Đạt** |
| **`TC-VCH-04`** | `Unit` + `Integration` | Xếp chồng `BONSAI10` (`10%`, trần `50k`) + `OrderThresholdPolicy` (`>= 500k` giảm `20k`) trên giỏ `600.000` | Tổng giảm `70.000`, `payableTotal = 530.000`, lưu `02` `ChargeLine` âm | `PricingPipelineTest.tcVch04_*`, `EndToEndSalesFlowIntegrationTest.stackedPromotion_*` | **Đạt** |
| **`TC-VCH-05`** | `Unit` + `Integration` | `FIXED_AMOUNT 100k` (`min=0`) cho giỏ `60.000` kèm ưu đãi ngưỡng | Chặn âm `payableTotal = 0 VND`, bỏ qua không tạo `ChargeLine` `0 VND` | `PricingPipelineTest.tcVch05_*`, `EndToEndSalesFlowIntegrationTest.fixedVoucherExceedingSubtotal_*` | **Đạt** |
| **`TC-VCH-06`** | `Integration` + `Unit` | Áp mã không tồn tại / tắt `active` / chưa đến hạn / hết hạn / `< minOrderAmount` | Trả `400` kèm lý do cụ thể từng trường hợp, chặn checkout | `CartIntegrationTest.tcVch06_*`, `EndToEndSalesFlowIntegrationTest`, `VoucherServiceUnitTest` | **Đạt** |
| **`TC-VCH-07`** | `Integration` | Áp `02` mã voucher cùng lúc | Trả `400`, chỉ cho phép tối đa `01` voucher/đơn | `CartIntegrationTest.tcVch07_*` | **Đạt** |
| **`TC-VCH-08`** | `Integration` | Đang áp `BONSAI10` (`220k`), giảm SL xuống còn `160k` | Đánh giá lại phía máy chủ, báo mất điều kiện và khóa checkout đến khi gỡ mã | `CartIntegrationTest.tcVch08_*`, `CartServiceUnitTest` | **Đạt** |
| **`TC-VCH-09`** | `Integration` | Sửa tỷ lệ voucher, tắt `active`, cập nhật `POST /vouchers/threshold` sau khi có đơn `COMPLETED` | Đơn mới áp ngay không restart; đơn cũ giữ nguyên `ChargeLine` & snapshot | `VoucherManagementIntegrationTest.tcVch09*`, `SalesCheckoutIntegrationTest.tcSal09_tcVch09_*` | **Đạt** |
| **`TC-VCH-10`** | `Integration` + `Unit` | CRUD voucher sai biên (trùng mã, sửa `code`, `100%`, `validTo <= validFrom`); `STAFF` gọi `/vouchers/**` | Từ chối dữ liệu lỗi `400`; `STAFF` nhận `403` trên toàn bộ 7 endpoint & route con | `VoucherManagementIntegrationTest.tcVch10*` (2 test), `VoucherServiceUnitTest` | **Đạt** |
| **`TC-VCH-11`** | `Integration` | Áp voucher hợp lệ rồi chọn giả lập thanh toán thất bại | Tồn kho ròng `= 0`, lưu đơn `CANCELED` (`FAILED`) kèm `appliedVoucherSnapshot` & `cancelReason` | `SalesCheckoutIntegrationTest.tcSal06_tcVch11_tcPay04_*`, `SnapshotAndPaymentSafetyIntegrationTest` | **Đạt** |

### 4.6. Nhóm `TC-PAY-*` — 03 Phương thức Thanh toán Mô phỏng & Strategy (`6 / 6` Đạt)

| Mã TC | Loại | Dữ liệu đầu vào & Kịch bản kiểm thử | Kết quả mong đợi | Lớp / Phương thức kiểm thử & Bằng chứng | Kết quả thực tế |
| :--- | :---: | :--- | :--- | :--- | :---: |
| **`TC-PAY-01`** | `Unit` + `Integration` | `STAFF` trả `CREDIT_CARD` hợp lệ (số thẻ Luhn kiểm thử `4111...1111`, chủ thẻ, hạn `MM/YY`, CVV) | `COMPLETED`, `PAID`, `paymentReference` `GUID`, chỉ lưu `XXXX-XXXX-XXXX-1111` (che toàn bộ PAN/CVV) | `PaymentProcessorTest.tcPay01_*`, `SalesCheckoutIntegrationTest.tcPay01_02_*`, `EndToEndSalesFlowIntegrationTest` | **Đạt** |
| **`TC-PAY-02`** | `Unit` + `Integration` | `CREDIT_CARD` sai Luhn, thiếu tên/1 ký tự, hết hạn, sai CVV | Ném `InvalidPaymentException` (`400`), `0` đơn, `0` trừ tồn, giữ giỏ, xóa trường thẻ nhạy cảm | `PaymentProcessorTest.tcPay02_*`, `SalesCheckoutIntegrationTest.tcPay01_02_*`, `EndToEndSalesFlowIntegrationTest` | **Đạt** |
| **`TC-PAY-03`** | `Unit` + `Integration` | `BANK_TRANSFER_QR`: chưa xác nhận / sai mã phiên, sau đó xác nhận đúng mã phiên | Hai lần đầu `400`; lần cuối `COMPLETED`, `PAID`, `GUID`, làm mới mã phiên QR | `PaymentProcessorTest.tcPay03_*`, `SalesCheckoutIntegrationTest.tcPay03_04_*`, `EndToEndSalesFlowIntegrationTest` | **Đạt** |
| **`TC-PAY-04`** | `Unit` + `Integration` | Giả lập thất bại (`simulateSuccess=false`) với dữ liệu hợp lệ | Lưu `CANCELED`, `FAILED` kèm `cancelReason`, tồn ròng `= 0`, giữ giỏ | `PaymentProcessorTest.tcPay04_*`, `SalesCheckoutIntegrationTest.tcPay03_04_*`, `SnapshotAndPaymentSafetyIntegrationTest` | **Đạt** |
| **`TC-PAY-05`** | `Unit` + `Integration` | `MANAGER` thuần gọi `/cart/**`, `POST /sales/checkout`; `STAFF` & `owner` bán quầy | `MANAGER` thuần nhận `403` (0 đơn/0 trừ kho); `STAFF` & `owner` được phép | `PaymentProcessorTest.tcPay05_*`, `SalesCheckoutIntegrationTest.tcPay05_06_*`, `EndToEndSalesFlowIntegrationTest` | **Đạt** |
| **`TC-PAY-06`** | `Unit` + `Integration` | `CASH`: đơn `300k` trả `500k`; sau đó trả `200k` hoặc bỏ trống | `500k` → `COMPLETED`, `PAID`, `GUID`, `changeAmount = 200.000`; `200k`/trống → `400`, `0` đơn | `PaymentProcessorTest.tcPay06_*`, `SalesCheckoutIntegrationTest.tcPay05_06_*`, `EndToEndSalesFlowIntegrationTest` | **Đạt** |

### 4.7. Nhóm `TC-AUT-*` — Xác thực, Phiên, CSRF & Phân quyền (`12 / 12` Đạt)

| Mã TC | Loại | Dữ liệu đầu vào & Kịch bản kiểm thử | Kết quả mong đợi | Lớp / Phương thức kiểm thử & Bằng chứng | Kết quả thực tế |
| :--- | :---: | :--- | :--- | :--- | :---: |
| **`TC-AUT-01`** | `Integration` | Đăng nhập `MANAGER` hợp lệ (có CSRF) | `302 /products`, menu quản trị, ẩn menu giỏ hàng/bán | `AuthAndSecurityIntegrationTest.tcAut01_*`, `SecurityMatrixIntegrationTest` | **Đạt** |
| **`TC-AUT-02`** | `Integration` | Đăng nhập `STAFF` hợp lệ (có CSRF) | `302 /catalog`, menu bán hàng, ẩn menu quản trị | `AuthAndSecurityIntegrationTest.tcAut02_*` | **Đạt** |
| **`TC-AUT-03`** | `Integration` + `Unit` | `POST /logout` có CSRF và thử `GET /logout` | `POST` hủy phiên → `302 /login?logout`; `GET` trả `405` | `AuthAndSecurityIntegrationTest.tcAut03_*`, `SecurityMatrixIntegrationTest`, `SecurityConfigTest` | **Đạt** |
| **`TC-AUT-04`** | `Integration` + `Unit` | Đã đăng nhập, truy cập lại `GET /login` | `302` chuyển hướng về trang đích theo vai trò, không lặp | `AuthAndSecurityIntegrationTest.tcAut04_*`, `AuthControllerTest`, `SecurityMatrixIntegrationTest` | **Đạt** |
| **`TC-AUT-05`** | `Integration` + `Unit` | Sai mật khẩu hoặc username không tồn tại | `302 /login?error`, thông báo chung không lộ tồn tại tài khoản, không tạo session | `AuthAndSecurityIntegrationTest.tcAut05_*`, `SecurityConfigTest`, `SecurityMatrixIntegrationTest` | **Đạt** |
| **`TC-AUT-06`** | `Integration` + `Unit` | Đăng nhập tài khoản bị vô hiệu hóa (`isEnabled()==false`) | `302 /login?disabled`, thông báo bị khóa, không tạo session | `AuthAndSecurityIntegrationTest.tcAut06_*`, `SecurityConfigTest`, `SecurityMatrixIntegrationTest` | **Đạt** |
| **`TC-AUT-07`** | `Integration` | `POST /login` với `username` / `password` rỗng | `302 /login?error`, không gây `500` | `AuthAndSecurityIntegrationTest.tcAut07_*` | **Đạt** |
| **`TC-AUT-08`** | `Integration` + `Unit` | Gọi `/orders` khi chưa đăng nhập hoặc phiên hết hạn | `302 /login` (hoặc `/login?expired`), không lộ dữ liệu | `AuthAndSecurityIntegrationTest.tcAut08_*`, `OrderListIntegrationTest`, `SecurityMatrixIntegrationTest` | **Đạt** |
| **`TC-AUT-09`** | `Integration` | `STAFF` thuần gọi trực tiếp các tuyến quản trị (`products`, `inventory`, `vouchers`) | `100%` trả `403`, dữ liệu DB không đổi | `AuthAndSecurityIntegrationTest.tcAut09_*`, `SecurityMatrixIntegrationTest`, `NfrAuthorizationAuditIntegrationTest` | **Đạt** |
| **`TC-AUT-10`** | `Integration` | `MANAGER` thuần gọi `/cart`, `/cart/items`, `/cart/voucher`, `/sales/checkout` | `100%` trả `403`, không tạo giỏ/đơn hay trừ kho | `AuthAndSecurityIntegrationTest.tcAut10_*`, `SecurityMatrixIntegrationTest`, `NfrAuthorizationAuditIntegrationTest` | **Đạt** |
| **`TC-AUT-11`** | `Integration` | Tài khoản `owner` (`MANAGER` + `STAFF`) truy cập cả khu vực quản trị, quầy và `/orders` | Được phép đầy đủ cả 2 phân hệ, `302 /` sau login | `AuthAndSecurityIntegrationTest.tcAut11_*`, `SecurityMatrixIntegrationTest`, `NfrAuthorizationAuditIntegrationTest` | **Đạt** |
| **`TC-AUT-12`** | `Integration` | `POST /login`, `POST /logout`, `POST /products` thiếu/sai token `_csrf` | `100%` trả `403`, không tác dụng phụ dữ liệu | `AuthAndSecurityIntegrationTest.tcAut12_*`, `SecurityMatrixIntegrationTest` | **Đạt** |

### 4.8. Nhóm `TC-ORD-*` — Tra cứu & Chi tiết Đơn hàng (`8 / 8` Đạt)

| Mã TC | Loại | Dữ liệu đầu vào & Kịch bản kiểm thử | Kết quả mong đợi | Lớp / Phương thức kiểm thử & Bằng chứng | Kết quả thực tế |
| :--- | :---: | :--- | :--- | :--- | :---: |
| **`TC-ORD-01`** | `Integration` + `Web MVC` | `manager` và `owner` mở `GET /orders` khi nhiều tài khoản đã lập đơn | Thấy toàn bộ đơn chỉ đọc, có cột `Người lập`, sắp xếp mới nhất trước | `OrderListIntegrationTest.tcOrd01*`, `OrderListWebTests`, `OrderQueryListUnitTest` | **Đạt** |
| **`TC-ORD-02`** | `Integration` + `Web MVC` | `staff1` mở `GET /orders`, lọc trạng thái, tìm mã/username `staff2`, chuyển trang | Chỉ thấy đơn của `staff1`, không rò rỉ bản ghi hay `totalElements` (`A-07`) | `OrderListIntegrationTest.tcOrd02*`, `OrderListWebTests`, `OrderQueryListUnitTest` | **Đạt** |
| **`TC-ORD-03`** | `Integration` + `Unit` | `staff1` mở trực tiếp `GET /orders/{orderIdCuaStaff2}` (có tên/SĐT khách) | Trả `403`, không lộ nội dung đơn hay tên/SĐT người mua | `OrderDetailIntegrationTest.tcOrd03*`, `SecurityMatrixIntegrationTest.tcOrd03_*`, `OrderQueryDetailUnitTest` | **Đạt** |
| **`TC-ORD-04`** | `Integration` + `Unit` | `manager`, `owner`, `staff2` xem đơn của `staff2` (có/không thông tin khách) | Trả `200`, chỉ đọc, đúng snapshot, chỉ hiển thị trường khách có giá trị | `OrderDetailIntegrationTest.tcOrd04*`, `OrderQueryDetailUnitTest` | **Đạt** |
| **`TC-ORD-05`** | `Integration` + `Unit` | Truy cập `GET /orders/{idKhongTonTai}` và `GET /orders/abc-invalid-id` | Trả `404` (`error/404`), không phát sinh `500` | `OrderDetailIntegrationTest.tcOrd05*`, `OrderQueryDetailUnitTest` | **Đạt** |
| **`TC-ORD-06`** | `Integration` + `Unit` | Xem đơn cũ sau khi SP đổi tên/giá và chuyển `INACTIVE` | Hiển thị đúng `OrderItemSnapshot` lúc bán + nhãn ngừng kinh doanh | `OrderDetailIntegrationTest.tcOrd06*`, `OrderQueryDetailUnitTest` | **Đạt** |
| **`TC-ORD-07`** | `Integration` + `Unit` | Xem đơn cũ có voucher sau khi voucher bị sửa / tắt `active` | Giữ nguyên `ChargeLine` âm, snapshot voucher, `payableTotal` + cảnh báo | `OrderDetailIntegrationTest.tcOrd07*`, `OrderQueryDetailUnitTest` | **Đạt** |
| **`TC-ORD-08`** | `Integration` + `Web MVC` | Lọc `status=CANCELED&keyword=<GUID_prefix>`, tìm theo username (`MANAGER`), `status=INVALID`, empty state, phân trang `> 20` | Khớp đúng phạm vi vai trò, hiện `FAILED` & `cancelReason`; `INVALID` trả `200`, phân trang giữ filter | `OrderListIntegrationTest.tcOrd08*`, `ac3Pagination*`, `OrderListWebTests`, `OrderQueryListUnitTest` | **Đạt** |

### 4.9. Nhóm `TC-NFR-*` — Phi chức năng (`6` Đạt + `1` Đạt với ngoại lệ môi trường chấp nhận)

| Mã TC | Loại | Dữ liệu đầu vào & Kịch bản kiểm thử | Kết quả mong đợi | Lớp / Phương thức kiểm thử & Bằng chứng | Kết quả thực tế |
| :--- | :---: | :--- | :--- | :--- | :---: |
| **`TC-NFR-01`** | `Web MVC` + `Manual` | Tiếng Việt 100%, Bootstrap 5 offline, responsive `1280px`/`768px`, `<= 3` click, lỗi `403`/`404`/`500` | `23/23` template `lang="vi"`, `0` CDN ngoài, `7/7` bảng `.table-responsive`, `10/10` tuyến không tràn ngang, `0` stack trace | `NfrUsabilityWebTests` (4/4), `MasterLayoutWebTests` (7/7), [TASK-77 report](../../tasks/TASK-77/verification-report.md) | **Đạt** |
| **`TC-NFR-02`** | `Integration` + `Audit` | SQL bảng `user_account`, `CREDIT_CARD` 3 luồng (DB + BLOB + Session + HTML + SLF4J), quét Git history | `100%` BCrypt, `0` mật khẩu thật / full PAN / CVV / PII rò rỉ; `HttpOnly=true`, timeout `30m`, rotate session ID | `NfrSecurityPciIntegrationTest` (3/3), `SalesCheckoutIntegrationTest`, `SnapshotAndPaymentSafetyIntegrationTest`, [TASK-77 report](../../tasks/TASK-77/verification-report.md) | **Đạt** |
| **`TC-NFR-03`** | `Integration` + `Audit` | Rà soát `SecurityConfig`, `@EnableMethodSecurity`, `@PreAuthorize`, ma trận `BR-09`, `/h2-console/**` | `05/05` Controller nghiệp vụ & `06/06` Service bảo vệ đủ 3 lớp; `19/19` tuyến quản trị & `10/10` tuyến quầy chặn đúng | `NfrAuthorizationAuditIntegrationTest` (4/4), `SecurityMatrixIntegrationTest` (3/3) | **Đạt** |
| **`TC-NFR-04`** | `Integration` + `Unit` | Tạo SP/Kho/Voucher/Đơn, restart 2 chu kỳ H2 file `./data/bonsaicare`; kiểm tra profile `mysql` | `0` mất dữ liệu, `0` trùng seed trên 7 bảng; profile `mysql` & `MODE=MySQL;DATABASE_TO_LOWER=TRUE` restart sạch | `NfrPersistenceRestartIntegrationTest` (2/2), `PersistenceAndSeedIntegrationTest` (2/2), `NfrProfileConfigurationTest`, `DataInitializerIntegrationTest` | **Đạt (Ngoại lệ môi trường được chấp nhận)** — *xem `EXC-01` §5.2* |
| **`TC-NFR-05`** | `Code Audit` | Kiểm toán phân tầng MVC, `open-in-view: false`, `BusinessTime`, Patterns, không `float`/`double`/`@Autowired` field | `7/7` quy tắc kiến trúc đạt, khớp `T06`/`T07`, `0` `EntityManager` trong Controller/Service | `NfrArchitectureAuditTest` (7/7), `TestTraceabilityAuditTest.tcNfr05_*` | **Đạt** |
| **`TC-NFR-06`** | `Manual` + `Automated` | Clone sạch ra `%TEMP%\bonsaicare-clean-nfr06`, chạy `.\mvnw.cmd spring-boot:run` trên JDK 25 không sửa mã | Khởi chạy Tomcat `:8080` sau `9.066s`, tự tạo H2 file, `4/4` smoke test đạt, `README.md` đầy đủ | [TASK-77 report](../../tasks/TASK-77/verification-report.md), `NfrProfileConfigurationTest`, `TestTraceabilityAuditTest.tcNfr06_*` | **Đạt** |
| **`TC-NFR-07`** | `Automated Suite` | Chạy `.\mvnw.cmd -B verify` trên toàn bộ test suite + kiểm tra truy vết 73 TC + cổng JaCoCo | `0` test fail (`575/575` PASS), `73/73` TC liên kết nguồn test, JaCoCo tầng `service/` `>= 75%` (thực tế **`86.90%`**) | `TestTraceabilityAuditTest` (3/3), `jacoco:check`, báo cáo `D04` này | **Đạt** |

### 4.10. Đối chiếu 06 hạng mục kiểm thử tối thiểu (§10.2) & 07 bước trình diễn (§10.3)

| Hạng mục bắt buộc theo Đề bài §10.2 | Mã `TC-*` / Bằng chứng đại diện | Trạng thái |
| :--- | :--- | :---: |
| 1. Tính tổng tiền giỏ hàng | `TC-SAL-01`, `TC-SAL-08`, `TC-VCH-01..05` (`PricingPipelineTest`, `CartServiceUnitTest`) | **ĐẠT** |
| 2. Kiểm tra số lượng hợp lệ | `TC-INV-03`, `TC-SAL-02` (`InventoryRestockIntegrationTest`, `CartIntegrationTest`) | **ĐẠT** |
| 3. Từ chối bán hàng khi tồn kho không đủ | `TC-SAL-05`, `TC-SAL-07` (`ConcurrencyCheckoutRestockIntegrationTest`, `SalesCheckoutIntegrationTest`) | **ĐẠT** |
| 4. Cập nhật tồn kho khi giao dịch thành công | `TC-INV-02`, `TC-SAL-01`, `TC-PAY-01`, `03`, `06` (`EndToEndSalesFlowIntegrationTest`) | **ĐẠT** |
| 5. Không cập nhật tồn kho khi giao dịch thất bại | `TC-SAL-06`, `TC-VCH-11`, `TC-PAY-02`, `04` (`SnapshotAndPaymentSafetyIntegrationTest`) | **ĐẠT** |
| 6. Kiểm soát quyền truy cập chức năng quản lý | `TC-PRD-12`, `TC-INV-06`, `TC-VCH-10`, `TC-AUT-09..11`, `TC-NFR-03` (`NfrAuthorizationAuditIntegrationTest`) | **ĐẠT** |

Cả **07 bước trình diễn (§10.3)** đều đã có bằng chứng kiểm thử tự động end-to-end: (1) đăng nhập quản lý & nhân viên (`TC-AUT-01`, `02`), (2) quản lý & tìm kiếm SP (`TC-PRD-01..11`), (3) xem & nhập tồn kho (`TC-INV-01..07`), (4) bán hàng thành công 3 PT (`TC-SAL-01`, `TC-PAY-01`, `03`, `06`), (5) tra cứu đơn (`TC-ORD-01..08`), (6) bán vượt tồn bị từ chối (`TC-SAL-05`, `07`), (7) giải thích kiến trúc & Patterns (`TC-NFR-05`, `T08 §5`).

---

## 5. Đánh giá Lỗi tồn đọng, Ngoại lệ & Kiểm toán Chất lượng

### 5.1. Tổng hợp lỗi theo mức độ nghiêm trọng

| Mức độ | Số lượng tồn đọng | Ghi chú |
| :--- | :---: | :--- |
| **Blocker** | **`0`** | Không có lỗi chặn chạy, chặn build, mất dữ liệu hay sập ứng dụng. |
| **High** | **`0`** | Không có lỗi sai nghiệp vụ, sai tiền tệ VND, âm tồn kho, vượt quyền `BR-09`/`A-07` hay rò rỉ dữ liệu PCI/secret. |
| **Medium** | **`0`** *(1 đã khắc phục)* | `OBS-01` (lệch chỉ mục `docs/index`) đã khắc phục hoàn tất ngay trong `TASK-76`. |
| **Low** | **`1`** *(1 đã khắc phục)* | `OBS-02` (mô tả CI trong `README.md`) đã khắc phục; `OBS-03` (`RegressionTestSuite` naming) ghi nhận để cải tiến sau. |

### 5.2. Ngoại lệ được chấp nhận & Quan sát kỹ thuật

| Mã | Mức độ | Mô tả chi tiết | Biện pháp / Lý do chấp nhận | Trạng thái |
| :--- | :---: | :--- | :--- | :---: |
| **`EXC-01`** | Ngoại lệ môi trường | **`TC-NFR-04` (MySQL 8+ thật):** Máy kiểm chứng cục bộ và runner CI GitHub Actions không chạy sẵn tiến trình MySQL 8+ cổng `3306`. | Đã kiểm chứng đầy đủ vòng đời 4 nghiệp vụ qua 2 chu kỳ restart trên H2 file (`./data/bonsaicare`), cấu hình profile `mysql` (`DB_URL`/`DB_USERNAME`/`DB_PASSWORD`, `Asia/Ho_Chi_Minh`, `h2.console.enabled=false`) và restart 2 chu kỳ chế độ tương thích `MODE=MySQL;DATABASE_TO_LOWER=TRUE`. Hướng dẫn chạy MySQL thật đã có tại [README.md §7.3](../../README.md). | **Được chấp nhận** |
| **`OBS-01`** | Medium | `node docs/index/docs-index.mjs check` trước `TASK-76` báo 5 lỗi do `docs/TEST_TRACEABILITY_73_TC.md` (từ PR #28) chưa đăng ký trong `docs-index.mjs`. | Đã đăng ký cả `D04_bao_cao_nghiem_thu_kiem_thu.md` và `TEST_TRACEABILITY_73_TC.md` vào `docs/index/docs-index.mjs`, chạy `build` và `check` đạt **`CHECK OK`**. | **Đã khắc phục (`TASK-76`)** |
| **`OBS-02`** | Low | `docs/TEST_TRACEABILITY_73_TC.md` và `README.md §7.5` còn mô tả CI 2 job cũ và chưa liệt kê các lớp test mới từ `US-15`, `US-16`, `T8.2`. | Đã cập nhật đồng bộ khớp thực tế `.github/workflows/ci.yml` (1 job `verify` chạy `./mvnw -B verify` + JaCoCo) và dẫn chiếu đầy đủ sang `D04`. | **Đã khắc phục (`TASK-76`)** |
| **`OBS-03`** | Low | Lớp smoke `src/test/java/com/oosd/bonsaicare/support/RegressionTestSuite.java` (1 ca từ `TASK-99`) có hậu tố `*Suite` nên không khớp pattern mặc định của Surefire/Failsafe. | Không sửa `pom.xml` trong nhánh review tài liệu. Toàn bộ `73` TC và các factory/lớp miền đều đã được `56` lớp test đang thực thi bao phủ trực tiếp. Có thể đổi tên thành `*Test` hoặc bổ sung pattern trong đợt bảo trì sau. | **Ghi nhận cải tiến sau** |

### 5.3. Kết quả vệ sinh mã nguồn & kiểm toán tự động
- **`0`** vị trí chứa `TODO` / `FIXME` / `HACK` trong `src/main` và `src/test`.
- **`0`** test bị vô hiệu hóa (`@Disabled`, `@Ignore`, `Assumptions.*`).
- **`0`** test chập chờn (flaky) — toàn bộ `575` ca pass ổn định với exit code `0` (`5a65de8` đã khử dứt điểm va chạm ngẫu nhiên chuỗi CVV 3 chữ số trong `_csrf`/UUID).
- **`0`** vi phạm Redaction (`NFR-02`): mật khẩu, `CVV`, số thẻ đầy đủ, `JSESSIONID`, PII khách vãng lai không xuất hiện trong Git, DB hay log SLF4J.

---

## 6. Mức độ sẵn sàng bàn giao cho `T8.2` & `T8.3` và Checklist DoD (`TASK-76`)

### 6.1. Sẵn sàng chuyển tiếp
- **Đối với `T8.2` (`TASK-77` — Kiểm chứng NFR `TC-NFR-01..06`):** Đã hoàn tất và hợp nhất vào `develop` tại PR #29 ([verification-report.md](../../tasks/TASK-77/verification-report.md)); toàn bộ kết quả `TC-NFR-01..06` đã được đối chiếu và hợp nhất vào Mục 4.9 của báo cáo `D04` này.
- **Đối với `T8.3` (`TASK-78` — Đóng gói bàn giao `D04`–`D07` & xuất PDF):**
  - Tệp `docs/reports/D04_bao_cao_nghiem_thu_kiem_thu.md` đã hoàn chỉnh định dạng bảng chuẩn, sẵn sàng xuất PDF nộp **`D04`**.
  - Các lệnh tái lập minh chứng kiểm thử khi đóng gói / bảo vệ:
    ```powershell
    .\mvnw.cmd -B verify                        # Chạy trọn 427 Surefire + 148 Failsafe + JaCoCo >= 75%
    node docs/index/docs-index.mjs check        # Xác nhận CHECK OK cho toàn bộ tài liệu docs/
    ```
  - Báo cáo HTML JaCoCo trực quan sinh tại `target/site/jacoco/index.html`; báo cáo XML Surefire/Failsafe tại `target/surefire-reports/` và `target/failsafe-reports/`.
  - Liên kết chuẩn cho `D05` ([README.md §7](../../README.md)), `D06` ([SDD_BonsaiCare.md](../SDD_BonsaiCare.md), [T08 §5](T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md)), và `D07` (lịch sử Git `develop`, PR #1..#29).

### 6.2. Checklist Definition of Done (`TASK-76` / `T8.1`)

- [x] Tổng hợp đầy đủ kết quả pass của **`US-15`**, **`US-16`**, **`US-17`**, **`T8.2` (`TASK-77`)** và toàn bộ **13 Story nghiệp vụ còn hiệu lực** (`US-02` đã hủy theo `D18`) cùng toàn bộ Subtask Unit Test tương ứng (`34` lớp Surefire = `427` ca, `22` lớp Failsafe = `148` ca, tổng **`575 / 575` PASS**).
- [x] Xác nhận độ phủ tầng `service/` đạt **`86.90%` (`>= 75.00%`)** qua báo cáo JaCoCo `0.8.14` mới nhất (`jacoco:check` PASS).
- [x] Xác nhận toàn bộ **`73 / 73`** mã `TC-*` có trạng thái kết quả rõ ràng (`72` Đạt + `1` Đạt với ngoại lệ môi trường được chấp nhận là `TC-NFR-04`).
- [x] Xác nhận **`0` lỗi Blocker / `0` lỗi High** tồn đọng.
- [x] Hoàn thiện báo cáo nghiệm thu kiểm thử **`D04`** sẵn sàng cho `T8.2` và `T8.3`.
