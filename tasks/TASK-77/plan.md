# Plan: TASK-77 — Kiểm chứng & Hoàn thiện Yêu cầu Phi chức năng (`TC-NFR-01..06`)

> **Jira Issue:** `TASK-77` — *Kiểm chứng yêu cầu phi chức năng: bảo mật PCI/Git, bền vững H2/MySQL và responsive UI (`TC-NFR-01..06`)*  
> **Epic:** `TASK-75` — `[EPIC-08] Kiểm thử Tổng thể, Đáp ứng Phi chức năng (NFR) & Hoàn thiện Bàn giao (D04–D07)`  
> **Branch:** `feat/TASK-77-nfr-verification`  
> **Nguồn chuẩn:** `docs/SDD_BonsaiCare.md` (§2.3, §6–§7), `docs/SRS_BonsaiCare.md` (§5), `docs/requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md` (§5, §7 `TC-NFR-01..06`), `docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md` (`PAY-BR01..06`), `AGENTS.md`

---

## 1. Mục tiêu & Nguyên tắc Thiết kế

Thực hiện kiểm chứng nghiệm thu và củng cố toàn diện 06 yêu cầu phi chức năng `NFR-01`..`NFR-06` (`TC-NFR-01..06`) trước khi bàn giao `D04`–`D07` (`TASK-78`), đồng thời bảo đảm tuân thủ tuyệt đối:
- **SRP / SOLID / DRY & Tránh God File:** Tách rạch ròi trách nhiệm validation, SQL constraint translation, order snapshot assembly, persistence locking và orchestration.
- **Design Patterns:** Giữ nguyên & khóa chặt hợp đồng Decorator + Template Method (`PricingDecorator`), Strategy Pattern (`PaymentProcessor` + 03 chiến lược tại quầy), Repository Pattern.
- **100% Salespoint Framework 11.0.0:** Mọi thời gian nghiệp vụ đi qua `BusinessTime` (`UTC+7`), danh mục/kho/giỏ/đơn/tài khoản/khởi tạo mẫu dùng đúng API Salespoint.

---

## 2. Phân rã 6 Phase Thực thi

1. **Phase 1 — Kiến trúc Sạch, SRP/SOLID/DRY & 100% Salespoint (`TC-NFR-05`):**
   - Chuẩn hóa `CreditCardPaymentStrategy` & `BankTransferQrPaymentStrategy` dùng Salespoint `BusinessTime` thay vì `Clock.system(...)`.
   - Gom khóa `PESSIMISTIC_WRITE` + `refreshProduct(...)` về `BonsaiCatalogCustomImpl`, gỡ bỏ `EntityManager` khỏi `InventoryService`.
   - Tách `ProductFieldValidator` & `ProductConstraintTranslator` khỏi `ProductService`; tách `CheckoutOrderAssembler` khỏi `SalesService` và dùng chung quy tắc sản phẩm bán được tại `CartItemValidator`.
   - Tạo bộ kiểm thử kiểm toán kiến trúc tự động `NfrArchitectureAuditTest`.
2. **Phase 2 — Kiểm chứng & Củng cố Phân quyền 3 Lớp `BR-09` (`TC-NFR-03`):**
   - Bổ sung `@PreAuthorize` cho `OrderQueryService` và `InventoryService.acquirePessimisticLock(...)`.
   - Tạo `NfrAuthorizationAuditIntegrationTest` kiểm chứng đủ 03 lớp (URL rules, `@EnableMethodSecurity`/`@PreAuthorize` proxy, ownership `A-07` & `INACTIVE` catalog `404`, `/h2-console/**` tắt khi `h2.console.enabled=false`).
3. **Phase 3 — Bảo mật PCI, BCrypt, Redaction Log & Git Hygiene (`TC-NFR-02`):**
   - Quét toàn bộ working tree & lịch sử Git (`0` bí mật/token/full PAN/`.env`/`.mv.db`); siết `.gitignore`.
   - Tạo `NfrSecurityPciIntegrationTest` kiểm tra 100% BCrypt qua SQL trực tiếp, an toàn PCI qua DB/Session/HTML/SLF4J `ListAppender` trên đủ 3 luồng thẻ (`400`, `CANCELED`, `COMPLETED`), cookie `HttpOnly`, timeout `30m` và tái sinh session ID.
4. **Phase 4 — Bền vững Dữ liệu H2 File & Profile MySQL (`TC-NFR-04`):**
   - Đồng bộ `application.yaml` đặt `spring.profiles.default: h2` khớp `SDD`/`SRS`/`README.md`.
   - Tạo `NfrPersistenceRestartIntegrationTest` (2 chu kỳ tắt/khởi động lại cách ly trên `@TempDir` đủ 4 nghiệp vụ SP/Kho/Voucher/Đơn hàng trên H2 file & chế độ tương thích `mysql`) và `NfrProfileConfigurationTest`.
   - Sửa lỗi cách ly URL của `PersistenceAndSeedIntegrationTest`.
5. **Phase 5 — Khả dụng Tiếng Việt, Responsive `768px`/`1280px` & `<= 3` Click (`TC-NFR-01`):**
   - Tạo `NfrUsabilityWebTests` kiểm chứng offline Bootstrap 5, `lang="vi"`, `.table-responsive`, điều hướng `<= 3` click theo vai trò, trang lỗi `403`/`404`/`500` và giữ dữ liệu form `400`.
   - Duyệt thực tế 10 tuyến trên trình duyệt tại `1280×800` và `768×1024`; tinh chỉnh nút lọc `768px` trên `inventory/list.html` và Việt hóa nhãn ngân hàng mô phỏng trên `cart/fragments.html`.
6. **Phase 6 — Cài đặt Sạch `README.md` (`TC-NFR-06`), Full Regression & Biên bản DoD:**
   - Cập nhật `README.md` đầy đủ hướng dẫn H2 mặc định, MySQL 8+, bảng 04 tài khoản demo và biến môi trường `BONSAICARE_SEED_*_PASSWORD`; đồng bộ `docs/index`.
   - Diễn tập clone sạch ra thư mục tạm, chạy `.\mvnw.cmd spring-boot:run` không sửa mã.
   - Chạy toàn bộ Surefire + Failsafe và xuất biên bản `tasks/TASK-77/verification-report.md`.
