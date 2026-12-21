# [T08] Biên bản Review chéo & Chốt hồ sơ Yêu cầu – Thiết kế (`D01`, `D02`)

## 1. Thông tin tài liệu, Phạm vi & Phân công rà soát chéo

### 1.1. Thông tin chung

| Hạng mục | Chi tiết |
| :--- | :--- |
| **Mã nhiệm vụ** | `T08` |
| **Tên nhiệm vụ** | Review chéo & Chốt toàn bộ hồ sơ Yêu cầu – Thiết kế (`D01`, `D02`) |
| **Giai đoạn** | Giai đoạn 3 — Thiết kế lớp & Chốt hồ sơ trước khi cài đặt *(Bước 4 → chuẩn bị chuyển Bước 5, Mục 13)* |
| **Đề tài** | Đề tài 25 — Quản lý cửa hàng sản phẩm chăm sóc cây cảnh (`OOSD-BonsaiCare`) |
| **Sản phẩm nghiệm thu** | - **`D01` (Báo cáo yêu cầu):** `T00`, `T01`, `T02`, `T03`<br>- **`D02` (Hồ sơ UML & Thiết kế):** `T04`, `T05`, `T06`, `T07`<br>- **Biên bản chốt hồ sơ:** `T08` *(tài liệu này)* |
| **Công nghệ nền mục tiêu** | Java 25, Spring Boot 4.2.0, Salespoint Framework 11.0.0, Thymeleaf + **Bootstrap 5** (+ CSS tối thiểu `style.css`), H2 File (`./data/bonsaicare`) / MySQL, JUnit 5 / MockMvc; múi giờ **`UTC+7` (`Asia/Ho_Chi_Minh`)**, định dạng **`dd/MM/yyyy HH:mm:ss`** |
| **Công cụ kiểm tra UML** | `PlantUML 1.2024.3` *(kèm extension `jebbs.plantuml-2.18.1`)* |
| **Ngày lập** | 20/12/2026 *(cập nhật chốt `D17`: 21/12/2026)* |
| **Phiên bản** | 1.5 — Bổ sung **`D17`**: khôi phục `STAFF` (`MANAGER + STAFF`) bán hàng tại quầy song song với `CUSTOMER` tự mua; bổ sung `CASH` thành 05 phương thức thanh toán mô phỏng tách chặt theo kênh (Strategy Pattern); `06` tài khoản hoạt động mẫu; `A-07` cho `STAFF` thuần & `CUSTOMER`; tách sạch Analysis Class Diagram (`t04_02`); hoàn thiện `D01` tự đầy đủ. |
| **Tài liệu nguồn** | - [Đề án quản lý bán hàng Salespoint](../project/do_an_quan_ly_ban_hang_salespoint.md)<br>- [Kế hoạch giai đoạn đầu](../project/ke_hoach_giai_doan_dau.md)<br>- [T00 — TASK-1 Bối cảnh và phạm vi](../requirements/T00_boi_canh_va_pham_vi.md)<br>- [T01 — Sản phẩm & Danh mục](../requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md)<br>- [T02 — Tồn kho, Bán hàng & Voucher](../requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md)<br>- [T03 — Tài khoản, Phân quyền, Tra cứu đơn & NFR](../requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md)<br>- [T04 — Use Case, Analysis Class, Sequence SP & Catalog](../uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md)<br>- [T05 — State, Sequence Bán hàng, Decorator & Inventory/Orders](../uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md)<br>- [T06 — Component, Sequence Auth/Đơn & Tổng hợp Salespoint](../uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md)<br>- [T07 — Master Design Class Diagram & Quyết định thiết kế](../uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md) |

### 1.2. Ma trận phân công rà soát chéo (`ke_hoach_giai_doan_dau.md` — `T08`)

| Người rà soát | Thành viên được rà soát | Hồ sơ trọng tâm | Hạng mục đối chiếu chính | Trạng thái kỹ thuật |
| :--- | :--- | :--- | :--- | :---: |
| **Dương** | **Hùng** | `T02`, `T05` | `FR-05`..`FR-11`, `EX-05`, `BR-01`..`BR-08`/`BR-10`, `EX05-BR01`..`08`, State `OrderStatus`, Sequence Bán hàng `UC-SAL-01`, Decorator Pattern (4 mục Mục 8.4), chống bán vượt đồng thời | Đã rà soát kỹ thuật — Sẵn sàng xác nhận |
| **Hùng** | **Vương** | `T03`, `T06` | `FR-01`, `FR-02`, `FR-12`, ma trận `BR-09` (100% `FR`/`EX`), `NFR-01`..`NFR-07`, `UC-AUT-01`, `UC-ORD-01`, Component Diagram (`NFR-05`), Sequence Phân quyền/Tra cứu, tổng hợp 05 nội dung Salespoint (Mục 9) | Đã rà soát kỹ thuật — Sẵn sàng xác nhận |
| **Vương** | **Dương** | `T01`, `T04`, `T07` | `FR-03`, `FR-04`, `EX-04`, `BR-PRD-01`..`08`, `EX04-BR01`..`05`, Use Case Diagram, Analysis Class (miền nghiệp vụ và các mẫu thiết kế tính giá), Sequence `UC-PRD-01`/`UC-PRD-02`, Master DCD & 4 nhóm quyết định thiết kế Mục 8.3 | Đã rà soát kỹ thuật — Sẵn sàng xác nhận |

> **Ghi chú minh bạch về xác nhận nhóm:** Các kiểm tra kỹ thuật, đối chiếu API Salespoint 11.0.0 và biên dịch tự động toàn bộ sơ đồ PlantUML đã hoàn tất trong phạm vi hồ sơ phân tích – thiết kế. Phần xác nhận đồng thuận chính thức của **03 thành viên (Dương, Hùng, Vương)** được để trống ở Mục 6.3 để nhóm trực tiếp ký/xác nhận trước khi chuyển sang giai đoạn cài đặt — tài liệu **không** tự điền chữ ký hay giả lập biên bản họp chưa diễn ra.

---

## 2. Biên bản rà soát chéo & Các điểm chuẩn hóa / chỉnh sửa đã xử lý

### 2.1. Tổng hợp chuẩn hóa nghiệp vụ và kiến trúc xuyên suốt `T00`–`T07`

| STT | Vấn đề phát hiện khi đối chiếu | Quyết định chuẩn hóa đã áp dụng | Tài liệu chịu ảnh hưởng | Trạng thái |
| :-: | :--- | :--- | :--- | :---: |
| 1 | Bản nháp `T00` (`Boi-canh-va-pham-vi_Chuan-hoa.docx`) chèn 02 quy tắc sản phẩm vào `BR-03`/`BR-04`, làm lệch số hiệu `BR-03..BR-10` so với Đề bài gốc (Mục 6) và Kế hoạch | Giữ nguyên hệ mã chuẩn **`BR-01`..`BR-10`** theo Đề bài gốc; tách quy tắc đặc thù cây cảnh thành **`BR-PRD-01`..`BR-PRD-08`**, lọc thành **`EX04-BR01`..`EX04-BR05`**, voucher thành **`EX05-BR01`..`EX05-BR08`** kèm bảng ánh xạ ở `T01` Mục 4.5, `T02` Mục 4.3, `T03` Mục 4.2 | `T01`, `T02`, `T03` | Đã chốt chuẩn |
| 2 | `T00` ghi `Đất trồng` *"có hạn sử dụng nếu có"*, còn đề bài `T01` tách rõ nhóm có hạn (`Phân bón`, `Đất trồng`) với dụng cụ bền (`Bình tưới`, `Dụng cụ cắt tỉa`) | **Đã chốt qua `/grill-me` (`D3`):** `FERTILIZER` bắt buộc `expiryDate`; **`SOIL` tùy chọn `expiryDate`** (giá thể vô cơ như Akadama/Perlite/Pumice để trống `null` `"Không áp dụng"`, đất hữu cơ có nhập thì kiểm tra hạn); dụng cụ bền luôn `null` | `TASK-1`, `T01`, `T02`, `T04`, `T07`, `README.md` | **Đã chốt dứt điểm (`D3`)** |
| 3 | Bản nháp `T00` chỉ mô tả `EX-05` mức tối giản (chỉ `%`, không trần, không CRUD, không xếp chồng), khác với `ke_hoach_giai_doan_dau.md` (`T02`/`T05`) | **Đã chốt qua `/grill-me` (`D7`, `D8`):** `MANAGER` có CRUD Voucher (`PERCENTAGE` nguyên `1..99%` có trần, `FIXED_AMOUNT`, `code` bất biến, `validTo > validFrom`) **và cấu hình trực tiếp `OrderThresholdPolicy` (1 dòng trong CSDL)** ngay trên `/vouchers` (`VoucherController`/`VoucherService`), xếp chồng qua **Decorator Pattern**, bỏ `ChargeLine` `0 VND` | `TASK-1`, `T02`, `T03`, `T04`, `T05`, `T06`, `T07`, `README.md` | **Đã chốt dứt điểm (`D7`, `D8`)** |
| 4 | Quyền bán hàng của `MANAGER` cần thống nhất theo `T00` Bảng 2 tránh hiểu nhầm kế thừa vai trò | Khẳng định **`MANAGER` KHÔNG tự động có quyền `STAFF`** ở giỏ hàng/áp voucher/thanh toán (`403 Forbidden`), trừ khi tài khoản được gán đồng thời cả hai vai trò `MANAGER` và `STAFF`; sơ đồ thể hiện `StoreManager` và `SalesStaff` là hai vai trò độc lập | `T02`, `T03` (`BR-09`), `T04` Diagram 1, `T06` | Đã chốt chuẩn |
| 5 | Cần bám đúng API thực tế trong **`salespoint-framework-11.0.0.jar`** (tránh giả định API sai) | Xác minh bằng `javap`: `OrderStatus` (`OPEN`, `PAID`, `COMPLETED`, `CANCELED`); `Role.toAuthority()` tự thêm `ROLE_`; `BusinessTime.getTime(): LocalDateTime` (không có `Instant`); `InventoryManagement` là package-private (kích hoạt nội bộ qua `InventoryListeners.InventoryOrderEventListener`); **`UniqueInventory` KHÔNG có `findByProductForUpdate`** → tách thành truy vấn custom `acquirePessimisticLock` dùng `LockModeType.PESSIMISTIC_WRITE` | `T02`, `T03`, `T04`, `T05`, `T06`, `T07` | Đã xác minh JAR |
| 6 | Hiện trạng `SecurityConfig.java` mới có `.anyRequest().authenticated()`, thiếu role rules, `@EnableMethodSecurity`, trang lỗi `403`/`404`/`500` và handler chi tiết | Lập bảng đối chiếu `Baseline` vs `Target Design` (`GAP-01`..`GAP-09`) tại `T03` Mục 3.2.2; giữ nhất quán `/login?logout`, `DisabledException` → `/login?disabled`, `AccessDeniedHandlerImpl` forward `/error` → `templates/error/403.html` | `T03`, `T06`, `T07` | Sẵn sàng cài đặt |

### 2.2. Nhật ký lỗi cụ thể đã phát hiện và khắc phục trong vòng review tự động

| Tài liệu | Phát hiện khi review chéo | Nội dung đã chỉnh sửa | Kết quả tái kiểm tra |
| :---: | :--- | :--- | :---: |
| **`T03`** | (1) `layout.html`/`index.html` không có `${param.logout}` và `SecurityConfig.java:36` redirect `/`; (2) `DisabledException` mặc định về `/login?error` thay vì thông báo riêng; (3) `.accessDeniedPage("/error/403")` sẽ lỗi `404` nếu không map controller riêng; (4) `/h2-console/**` ở `mysql` chưa nêu rõ `302 /login` khi chưa đăng nhập | (1) Chuẩn hóa đăng xuất về `/login?logout` tái sử dụng `login.html:13`, ghi `GAP-05`; (2) bổ sung `AuthenticationFailureHandler` → `/login?disabled` (`GAP-06`, `EF-2`, `TC-AUT-06`) kèm đánh đổi dò username; (3) dùng `AccessDeniedHandlerImpl` mặc định forward `/error` → `error/403.html` (`GAP-07`); (4) sửa mã từ chối `/h2-console/**` ở `mysql` thành `302 /login` / `404` | **0 lỗi** (đã xác nhận sạch) |
| **`T05`** | (1) Route checkout ghi `POST /checkout` lệch `T03`/`T06`; (2) gọi `UniqueInventory.findByProductForUpdate` không tồn tại ở Salespoint 11.0.0; (3) thanh kích hoạt `IM`/`OM` trong `t05_02.svg` bị ngắt ở nhánh `else` | (1) Đổi thành `POST /sales/checkout`; (2) tách bước `SS.acquirePessimisticLock` (`LockModeType.PESSIMISTIC_WRITE`) + `UniqueInventory.findByProduct`; (3) cấu trúc lại `alt` để thanh `IM` và `OM` phủ liền mạch cả hai nhánh | **0 lỗi** (`-checkonly` & `-tsvg` exit `0`, `SVG_LINKS=0`) |
| **`T06`** | (1) Component Diagram thiếu `cartSvc ..> vchSvc` (`EX05-BR06`, `NFR-05`); (2) `BusinessTime` ghi `LocalDateTime / Instant`; (3) **23 liên kết `<a href=...>` vô ý** trong SVG do dấu `[...]` Creole trong `alt`/`else`/`loop` | (1) Đổi `cartCtrl ..> vchSvc` thành `cartSvc ..> vchSvc`, thêm giải thích `ordQSvc ..> spAcc`; (2) sửa thành `LocalDateTime getTime()`; (3) bỏ `[` `]` quanh 23 điều kiện guard trong `t06_2..4.puml` | **0 lỗi** (`-checkonly` & `-tsvg` exit `0`, `SVG_LINKS=0`) |
| **`T07`** | *(Đã xử lý trong đợt đồng bộ `D8`–`D13`)* `Catalog<BonsaiProduct>` giữ tham số `T` thay vì `BonsaiProduct`; bổ sung `OrderThresholdPolicy`, `OrderThresholdPolicyRepository`, `PriceChangedException`, `orderCode`/`receiptNumber`; gộp `SalesController` vào `CartController` | Đã đồng bộ cả Master DCD & Zoom View | **0 lỗi** (đã xác nhận sạch) |

### 2.3. Nhật ký phiên phỏng vấn thống nhất yêu cầu với khách hàng (`/grill-me` — `D1`..`D13`, 20/12/2026)

| Mã | Chủ đề | Quyết định đã thống nhất | Tài liệu đã cập nhật |
| :---: | :--- | :--- | :--- |
| **`D1`** | Phạm vi & tách vai trò | Giữ tách biệt chặt `MANAGER` vs `STAFF` (`403` nếu quản lý bán tại quầy mà thiếu `STAFF`); tài khoản seed qua `DataInitializer` (bỏ CRUD `/users/**`, cảnh báo kho `EX-03`, điều chỉnh giảm tồn khỏi `README.md`) | `README.md`, `TASK-1`, `T03`, `T06`, `T08` |
| **`D2`** | Phạm vi đơn `STAFF` & tài khoản mẫu | Giữ `A-07` (`STAFF` chỉ xem đơn mình lập, `403` đơn người khác); bộ gốc gồm **04 tài khoản nội bộ** (`1 MANAGER`, `2 STAFF`, `1 MANAGER+STAFF` → trang đích `/`). `D14` bổ sung tài khoản khách thứ năm | `TASK-1`, `T03`, `T06`, `T08` |
| **`D3`** | Hạn sử dụng nhóm `SOIL` | `FERTILIZER` bắt buộc hạn; **`SOIL` tùy chọn hạn** (`null` = `"Không áp dụng"` cho giá thể vô cơ như Akadama); dụng cụ bền luôn `null` | `README.md`, `TASK-1`, `T01`, `T02`, `T04`, `T06`, `T07`, `T08` |
| **`D4`** | Khóa bất biến & hàng hết hạn | Khi `stock > 0` hoặc đã có `StockReceipt`/`BonsaiOrder`: khóa không cho sửa `expiryDate`, `category`, `saleUnit`, `packagingSpec`; hàng hết hạn còn tồn chuyển `INACTIVE` & tạo mã SP mới | `README.md`, `TASK-1`, `T01`, `T02`, `T04`, `T07`, `T08` |
| **`D5`** | Nhập hàng `FR-06` | SP mới mặc định `ACTIVE`, tồn `= 0`; chặn nhập khi `INACTIVE` hoặc hết hạn (`SOIL` `expiryDate == null` vẫn nhập được) | `T02`, `T04`, `T05`, `T08` |
| **`D6`** | Danh mục & bộ lọc `EX-04` | Chốt 7 `PlantType` (`GENERAL` độc lập loại trừ lẫn nhau), 6 `CarePurpose`; lọc dropdown đơn + **thêm `ProductCategory` trên cả `/catalog` và `/products`**; `GET /catalog/{inactiveId}` → `404`; SP thuần chữ (không upload ảnh) | `README.md`, `TASK-1`, `T01`, `T03`, `T04`, `T06`, `T07`, `T08` |
| **`D7`** | Phạm vi `EX-05` | Chốt theo `T02`/`T05`/`T07` (`MANAGER` CRUD Voucher + `%` có trần + `FIXED_AMOUNT` + xếp chồng qua Decorator) | `README.md`, `TASK-1`, `T08` |
| **`D8`** | `OrderThresholdPolicy` trong DB & biên Voucher | Lưu 1 dòng DB `OrderThresholdPolicy` + `OrderThresholdPolicyRepository` (mặc định bật, `500k` giảm `20k`), quản lý trên `/vouchers` (`POST /vouchers/threshold`); `code` bất biến, `%` nguyên `1..99`, `validTo > validFrom`, bỏ `ChargeLine` `0 VND` | `README.md`, `TASK-1`, `T02`, `T03`, `T04`, `T05`, `T06`, `T07`, `T08` |
| **`D9`** | Đơn `CANCELED` khi thanh toán thất bại | Gọi `orderManagement.cancelOrder` **trong cùng transaction** sau khóa tồn (không dùng `REQUIRES_NEW` tránh deadlock); Salespoint 11.0.0 phát `OrderCompleted` (`-qty`) rồi `OrderCanceled` (`+qty`) → **tồn ròng `= 0`**, commit `CANCELED` kèm `cancelReason` | `README.md`, `TASK-1`, `T02`, `T03`, `T04`, `T05`, `T06`, `T07`, `T08` |
| **`D10`** | Chặn vượt tồn & đổi giá giữa chừng | Giỏ hàng chặn cứng vượt tồn; checkout kiểm tra đổi giá DB so với `CartItem` → `PriceChangedException` (`409`), cập nhật giá mới & đánh giá lại voucher bắt xác nhận lại | `README.md`, `TASK-1`, `T02`, `T05`, `T06`, `T07`, `T08` |
| **`D11`** | UX checkout, PRG & mã chứng từ | Khối thanh toán mô phỏng đặt ngay trên `/cart`; PRG `302 → GET /orders/{orderId}` khi thành công; thêm `orderCode` (`GUID`), `receiptNumber` (`GUID`) — chuẩn hóa dùng `GUID` (`UUID` RFC 4122, 36 ký tự) cho mọi mã chứng từ và mã tham chiếu giao dịch tự sinh — và tìm kiếm `keyword` trên `/orders` | `README.md`, `TASK-1`, `T02`, `T03`, `T04`, `T05`, `T06`, `T07`, `T08` |
| **`D12`** | Kiến trúc tinh gọn | Gộp checkout vào **`CartController`** (`@SessionAttributes({"cart", "appliedVoucherCode"})`, bỏ `SalesController` → **06 Controller**); dùng thẳng `OrderManagement` (không thêm `BonsaiOrderRepository`); giữ `appliedVoucherSnapshot` dạng `String`; bỏ `discontinuedAt`; khóa `PESSIMISTIC_WRITE` cho cả `checkout` và `restock`; gộp `OrderThresholdPolicy` vào `VoucherController`/`VoucherService` | `README.md`, `TASK-1`, `T02`, `T03`, `T04`, `T05`, `T06`, `T07`, `T08` |
| **`D13`** | NFR múi giờ, định dạng & Bootstrap 5 | Thống nhất **`UTC+7` (`Asia/Ho_Chi_Minh`)** ép lúc khởi động (`TimeZone.setDefault(...)`); hiển thị **`dd/MM/yyyy HH:mm:ss`** (`dd/MM/yyyy` cho hạn dùng); dùng **Bootstrap 5** (+ CSS tối thiểu `style.css`); tắt **`spring.jpa.open-in-view: false`** | `README.md`, `TASK-1`, `T01`–`T08` |

#### D14 — Khách hàng tự mua trên ứng dụng

Yêu cầu bổ sung sau phiên `D1`–`D13` cho phép khách hàng thêm sản phẩm vào giỏ và tự thanh toán mô phỏng (mock). Đề bài mục 4 cho phép thêm tác nhân. Nhóm vẫn giữ luồng bán tại quầy, 12 yêu cầu chức năng và hai mở rộng đã chọn.

- `ACT-03` dùng tài khoản `CUSTOMER` được cấp sẵn. Bộ dữ liệu mẫu gồm 05 tài khoản. Trang đích mặc định của khách là `/catalog`. Khách có giỏ riêng theo phiên và chỉ tra cứu đơn do mình lập (`A-07`).
- `UC-SAL-01` dùng chung giá, voucher, kiểm tra tồn và `POST /sales/checkout` cho khách và nhân viên. Thanh toán thành công tạo đơn `COMPLETED`, trừ tồn một lần và xóa giỏ. Thanh toán thất bại lưu `CANCELED`, tồn ròng không đổi và giữ giỏ để thử lại.
- `creatorUsernameSnapshot` lưu tên đăng nhập của người lập đơn. `userAccountIdentifier` xác định chủ đơn. Quản lý xem được cả hai loại giao dịch. Không bổ sung thanh toán thật hay giao hàng *(yêu cầu khách hàng tự đăng ký tài khoản `CUSTOMER` được bổ sung sau đó ở `D16`)*.

#### D15 — 04 phương thức thanh toán mô phỏng theo Strategy Pattern và tách quyền thanh toán chỉ cho khách hàng *(lịch sử — đã được điều chỉnh mở rộng bởi `D17`)*

> *Ghi chú: nội dung dưới đây ghi nhận quyết định ngày 20/12/2026; phần tách quyền `STAFF` không thanh toán và số lượng 04 phương thức đã được cập nhật bởi **`D17`** (21/12/2026) để khôi phục quyền bán tại quầy cho `STAFF` và bổ sung phương thức `CASH`.*

Yêu cầu bổ sung sau `D14` thay thế hoàn toàn phương thức tiền mặt cũ bằng **04 phương thức thanh toán mô phỏng (mock)** điều phối qua **Strategy Pattern** (`com.oosd.bonsaicare.service.payment`) và chuyển toàn bộ quyền giỏ hàng/thanh toán sang `CUSTOMER`:

- **04 phương thức (`PaymentMethodType`):** `COD` (người nhận/SĐT/địa chỉ → `PENDING_COD`), `CREDIT_CARD` (số thẻ 16 số Luhn, tên, `MM/YY`, CVV; chỉ lưu `**** **** **** XXXX`, không lưu full số thẻ/CVV → `PAID`), `BANK_TRANSFER_QR` (QR SVG/Canvas cục bộ, đối chiếu mã phiên `qrTransferReference` (`GUID`) & xác nhận → `PAID`), `PAY_LATER` (kỳ hạn `14`/`30` ngày, hạn mức mock `5.000.000 VND`, tính `paymentDueDate` → `DEFERRED`). Mọi mã `paymentReference` của cả 04 phương thức đều sinh theo định dạng `GUID` (`UUID` 36 ký tự).
- **Tích hợp Salespoint 11.0.0:** `BonsaiPaymentMethod extends PaymentMethod` lưu `@Lob` trên `Order`. Do `Order.complete()` bắt buộc `isPaid()`, cả 04 phương thức đều đi qua `OPEN → PAID → COMPLETED` khi giả lập thành công (trừ tồn 1 lần) và phân biệt bằng `BonsaiOrder.paymentStatus` (`PAID`/`PENDING_COD`/`DEFERRED`). Lỗi dữ liệu thanh toán ném `InvalidPaymentException` (`400`, `0` đơn, `0` trừ kho); giả lập thất bại (`simulateSuccess == false`) lưu `CANCELED` (`paymentStatus = FAILED`, tồn ròng `= 0`).
- **Tách vai trò (`BR-09`, `A-07`):** Chỉ `CUSTOMER` truy cập `/cart/**` và `POST /sales/checkout`. `STAFF`, `MANAGER` thuần và `MANAGER + STAFF` đều nhận `403 Forbidden`. `STAFF` xem `/catalog` (chỉ đọc để tư vấn) và xem toàn bộ `/orders` (chỉ đọc để hỗ trợ khách). Bộ mẫu 05 tài khoản đổi thành `1 MANAGER`, `1 STAFF`, `1 MANAGER+STAFF`, `2 CUSTOMER` (`customer1`, `customer2`).
- **Điều chỉnh so với đề bài gốc (Mục 4 & 5):** Nêu minh bạch rằng luồng giỏ hàng/thanh toán được chuyển sang `CUSTOMER` và `STAFF` đảm nhiệm tư vấn/theo dõi đơn chỉ đọc; vẫn bảo toàn đầy đủ `FR-01`..`FR-12`, `EX-04`, `EX-05`.

#### D16 — Khách hàng tự đăng ký tài khoản (`CUSTOMER`)

Yêu cầu bổ sung sau `D15` cho phép khách hàng chưa có tài khoản tự đăng ký tài khoản `CUSTOMER` trên giao diện web (mở rộng trong phạm vi `FR-01`, `FR-02`/`BR-09`, **không** thêm `FR-13` hay mở rộng thứ 3):

- **Tuyến & phân quyền:** `GET /register` và `POST /register` mở công khai (`permitAll()`) kèm CSRF bắt buộc (`403` nếu thiếu/sai). Người dùng đã đăng nhập bị chuyển hướng `302` về trang đích theo vai trò. Máy chủ (`AccountService.registerCustomer`) luôn **gán cứng duy nhất `Role.of("CUSTOMER")`** và `enabled = true`, bỏ qua mọi tham số vai trò giả mạo.
- **Dữ liệu (`CustomerRegistrationRequest`):** `username` (4–30 ký tự `[a-z0-9_-]`, chuẩn hóa chữ thường, duy nhất toàn hệ thống; trùng kể cả đồng thời ném `DuplicateUsernameException` `400`), `fullName` (2–100 ký tự, tách vào `firstname`/`lastname`), `email` hợp lệ tối đa 150 ký tự (chuẩn hóa chữ thường, **duy nhất toàn hệ thống** theo `USER_ACCOUNT.email <<UK>>` trong `erd.puml`; trùng kể cả đồng thời ném `DuplicateEmailException` `400`), `password` (8–64 ký tự, băm BCrypt) và `confirmPassword` khớp `password`. Lỗi trả `400`, giữ trường không nhạy cảm và xóa trắng 2 ô mật khẩu; thành công PRG `302 → /login?registered`.
- **Dữ liệu mẫu & ngoài phạm vi:** Vẫn seed lũy đẳng 05 tài khoản mẫu (`DataInitializer`), lưu bền vững song song các tài khoản tự đăng ký. Vẫn giữ ngoài phạm vi: tự đăng ký `MANAGER`/`STAFF`, xác thực email/OTP, quên mật khẩu qua email, OAuth2, sửa hồ sơ/đổi mật khẩu và CRUD tài khoản `/users/**` (`D1`).
- **Tài liệu & UML đồng bộ:** Bổ sung `UC-AUT-02` (`T03`, `T04`, `T06` #4 `t06_04`, `SRS`), nâng tổng số sơ đồ dùng chung từ 15 lên **16** (`T06` `UC-ORD-01` sang `t06_05` Hình 14, `T07` sang Hình 15–16), cập nhật `CustomerRegistrationRequest`, `DuplicateUsernameException` và `DuplicateEmailException` trong `T06` (`t06_04`), `T07` (`t07_01`) và `srs/use-case.puml`.


#### D17 — Khôi phục quyền bán tại quầy cho `STAFF`, bổ sung `CASH` (05 phương thức tách chặt theo kênh), tách sạch Analysis Class Diagram và hoàn thiện `D01` (21/12/2026)

Quyết định `D17` khắc phục mâu thuẫn chính giữa `D15` và đề bài gốc (Mục 1, 4, 5.4, 6, 10.3), đồng thời hoàn thiện tính tự đầy đủ của hồ sơ `D01` (`SRS_BonsaiCare.md`) và chuẩn hóa UML `D02`:

- **Phân quyền bán hàng & tra cứu đơn (`BR-09`, `A-07`):** Khôi phục quyền lập giỏ, áp voucher và xác nhận bán tại quầy (`/cart/**`, `POST /sales/checkout`, `UC-SAL-01`) cho **`STAFF` và `MANAGER + STAFF`**, song song với **`CUSTOMER`** tự mua. Chỉ **`MANAGER` thuần** bị chặn `403 Forbidden` (giữ `D1`: không vẽ `StoreManager --|> SalesStaff`). Với `FR-12`, **`MANAGER` (và `MANAGER + STAFF`)** xem toàn bộ đơn hàng cửa hàng (chỉ đọc, tìm thêm theo tên đăng nhập người lập); **`STAFF` thuần và `CUSTOMER`** chỉ xem đơn mình lập (`403` nếu truy cập đơn người khác).
- **05 phương thức thanh toán mô phỏng tách chặt theo kênh (Strategy Pattern):** Bổ sung **`CashPaymentStrategy` (`CASH`)** vào `PaymentMethodType` (`CASH`, `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`) và trường `cashReceived` vào `PaymentRequest` (`cashReceived >= payableTotal` nguyên đồng VND; máy chủ tự tính `changeAmount = cashReceived - payableTotal` và lưu cả hai vào bản chụp; trả `PAID`). **Kênh tại quầy (`STAFF`, `MANAGER + STAFF`):** `CASH` (mặc định), `CREDIT_CARD`, `BANK_TRANSFER_QR`. **Kênh tự mua (`CUSTOMER`):** `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`. `PaymentProcessor` bổ sung `allowedMethodsFor(user)` và kiểm tra kênh trong `validate(request, payableTotal, currentUser, now)` — gửi sai kênh trả `InvalidPaymentException` (`HTTP 400`).
- **Bộ dữ liệu mẫu (`A-09`):** Nâng lên **06 tài khoản hoạt động** (`1 MANAGER`, `2 STAFF` `staff1`/`staff2`, `1 MANAGER+STAFF`, `2 CUSTOMER` `customer1`/`customer2`); nhánh `enabled = false` (`/login?disabled`) kiểm thử bằng kiểm thử tự động.
- **Tách sạch Analysis Class Diagram (`t04_02` / Hình 2):** Đưa `t04_02` về thuần 12 lớp khái niệm miền nghiệp vụ + các enum miền (thêm `CASH`) theo Bruegge & Dutoit; chi tiết Decorator và Strategy giữ nguyên ở `T05` (`t05_03`, `t05_04`) và `T07` (`t07_01`, `t07_02`).
- **Hoàn thiện biên `D01`:** Bổ sung rõ `cardHolderName` (2–100 ký tự, không chỉ khoảng trắng), `fullName` 1 từ → `lastname = ""`, `email` chuẩn hóa chữ thường và **duy nhất (`<<UK>>`)** *(đã chuẩn hóa lại để khớp 100% với `docs/uml/architecture/erd.puml` và `docs/SDD_BonsaiCare.md`; bổ sung `DuplicateEmailException`)*, ghi rõ không có luồng tất toán `COD`/`PAY_LATER` sau chốt đơn, điền `Level = User-goal` cho cả 8 bảng UC, bổ sung bảng Tác nhân & mục tiêu, bảng `A-01`–`A-12`, bảng `BR-01`–`BR-10`, bảng tóm tắt Salespoint Mục 9, sửa các mã `TC-PAY-*` khớp `T02` và thêm `TC-SAL-02`, `TC-SAL-05`, `TC-PAY-09`, `TC-PAY-10`.

### 2.4. Ghi nhận vệ sinh kho mã nguồn trước khi nộp (`Mục 11`)

Khi rà soát ban đầu cây thư mục `docs/`, phát hiện 04 tệp **không liên quan tới tài liệu OOSD** (`Pixelorama_v1.2.4_setup.exe`, `Microsoft.Services.Store.winmd` và 02 tệp lịch thi PDF/XLSX). **Đã hoàn tất dọn dẹp và cấu trúc lại `docs/`:** đã xóa 04 tệp không liên quan, xóa các `.gitkeep` thừa, chuyển 03 bản nháp `.docx` cũ của `T00` vào `docs/archive/`, chuẩn hóa cấu trúc thành `project/`, `requirements/`, `uml/`, `reports/`, `archive/`, và bổ sung mục lục [docs/README.md](../README.md) để đáp ứng quy định Mục 11 (*"không chứa các tệp không cần thiết"*).

---

## 3. Ma trận truy vết tổng thể End-to-End (`D01` ↔ `D02`)

Bảng dưới đây xác nhận **100% yêu cầu bắt buộc (`FR-01`..`FR-12`), 02 chức năng mở rộng (`EX-04`, `EX-05`), toàn bộ `BR`, `NFR`** đều có Use Case, sơ đồ UML và lớp thiết kế / mô-đun Salespoint tương ứng:

| Yêu cầu / Quy tắc | Tài liệu đặc tả | Use Case ID | Sơ đồ PlantUML liên quan (`T04`–`T07`) | Lớp thiết kế & Mô-đun Salespoint 11.0.0 | Kiểm thử dự kiến (`D04`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **`FR-01`** Đăng ký khách hàng, đăng nhập/đăng xuất, CSRF, session | `T03` (Mục 3.1) | `UC-AUT-01`, `UC-AUT-02` | `T04` #1; `T06` #1, #2, #4; `T07` #1 | `AuthController`, `SecurityConfig`, `WebMvcConfig`, `DataInitializer`, `AccountService`, `CustomerRegistrationRequest`, `DuplicateUsernameException`, `DuplicateEmailException`; `User Accounts` (`UserAccountManagement`, `AuthenticationManagement`, `Password`) | `TC-AUT-01`..`08`, `TC-AUT-12`, `TC-REG-01`..`06` |
| **`FR-02`**, **`BR-09`** Phân quyền máy chủ 3 lớp | `T03` (Mục 3.2, 4.1) | `UC-AUT-01`, `UC-ORD-01` | `T04` #1; `T06` #1, #3, #4; `T07` #1 | `SecurityConfig` (`@EnableMethodSecurity`), `@PreAuthorize`, `OrderQueryService`, `GlobalExceptionHandler`; `Role` (`MANAGER`, `STAFF`, `CUSTOMER`) | `TC-AUT-09`..`11`, `TC-ORD-03`, `TC-NFR-03` |
| **`FR-03`** Xem & tìm kiếm SP theo mã/tên | `T01` (Mục 3.1) | `UC-PRD-02` | `T04` #1, #2, #5; `T06` #1; `T07` #1, #2 | `ProductController`, `ProductService`, `BonsaiCatalog`, `BonsaiProduct`; `Catalog` (`Product`, `Catalog<T>`) | `TC-PRD-09` |
| **`EX-04`**, **`EX04-BR01`..`05`** Lọc loại cây/mục đích/nhóm hàng (`D6`) | `T01` (Mục 3.3, 4.4) | `UC-PRD-02` | `T04` #1, #5; `T06` #1; `T07` #1 | `ProductController`, `ProductService`, `BonsaiCatalog`, `ProductCategory`, `PlantType` (`GENERAL` độc lập), `CarePurpose`, `ProductStatus` | `TC-PRD-10`, `TC-PRD-11` |
| **`FR-04`**, **`BR-PRD-01`..`08`**, **`BR-02`** Quản lý & ngừng bán SP, HSD (`D3`, `D4`) | `T01` (Mục 3.2, 4.1–4.3) | `UC-PRD-01` | `T04` #1, #2, #3, #4; `T06` #1, #3; `T07` #1, #2 | `ProductController`, `ProductService`, `BonsaiProduct`, `BonsaiCatalog`, `StockReceiptRepository` (`existsByProduct`); `Catalog`, `UniqueInventory`, `BusinessTime` (`UTC+7`, `Asia/Ho_Chi_Minh`) | `TC-PRD-01`..`08`, `TC-PRD-12` |
| **`FR-05`**, **`FR-06`**, **`BR-01`** Xem kho & nhập hàng (`StockReceipt`, `D5`, `D11`, `D12`) | `T02` (Mục 3.1–3.2, 4.1) | `UC-INV-01` | `T04` #1, #2; `T06` #1; `T07` #1, #2 | `InventoryController`, `InventoryService` (`PESSIMISTIC_WRITE`), `StockReceipt` (`receiptNumber`), `StockReceiptRepository`; `UniqueInventory`, `UniqueInventoryItem`, `BusinessTime` | `TC-INV-01`..`07` |
| **`FR-07`**, **`FR-08`**, **`BR-01`..`04`** Giỏ hàng & tính tiền máy chủ (`D10`, `D12`, `D17`) | `T02` (Mục 3.3–3.4, 4.1) | `UC-SAL-01` | `T04` #1, #2; `T05` #2; `T06` #1; `T07` #1, #2 | `CartController` (`@SessionAttributes`, `STAFF` & `CUSTOMER`), `CartService`, `PricingPipelineFactory`, `PriceCalculator`; `Cart`, `CartItem`, `Orders` | `TC-SAL-02`, `TC-SAL-03`, `TC-SAL-04`, `TC-SAL-08` |
| **`EX-05a`**, **`EX05-BR03`** Quản lý Voucher CRUD & `OrderThresholdPolicy` (`D8`) | `T02` (Mục 2.2, 3.5.A), `T03` (`BR-09`) | `T04` #1 (`UC_VCH_MGR`, `UC_THR_MGR`) | `T04` #1, #2; `T06` #1; `T07` #1, #2 | `VoucherController` (`POST /vouchers/threshold`), `VoucherService`, `Voucher`, `VoucherRepository`, `OrderThresholdPolicy`, `OrderThresholdPolicyRepository`, `DiscountType` | `TC-VCH-09`, `TC-VCH-10` |
| **`EX-05b`**, **`EX05-BR01`..`08`** Áp Voucher & Decorator Pattern (`D8`, `D17`) | `T02` (Mục 3.5.B, 4.2, 4.4) | `UC-SAL-01` | `T04` #1, #2; `T05` #2, #3; `T06` #1; `T07` #1, #2 | `CartService`, `SalesService`, `VoucherService`, `PriceCalculator`, `BaseOrderPriceCalculator`, `PricingDecorator`, 03 concrete decorators, `PricingPipelineFactory`; `ChargeLine` | `TC-VCH-01`..`08`, `TC-VCH-11` |
| **`FR-09`**, **`FR-10`**, **`FR-11`**, **`BR-05`..`08`**, **`BR-10`** Checkout, `CANCELED`, PRG (`D9`–`D12`, `D17`) | `T02` (Mục 3.6–3.8, 5.1–5.2) | `UC-SAL-01` | `T04` #1, #2; `T05` #1, #2, #4; `T06` #1; `T07` #1, #2 | **`CartController`** *(`STAFF` & `CUSTOMER`)*, `SalesService`, `PriceChangedException`, `InvalidPaymentException`, `BonsaiOrder`, `BonsaiPaymentMethod`, `OrderItemSnapshot`; `OrderManagement<BonsaiOrder>`, `InventoryManagement`, `PaymentMethod` | `TC-SAL-01`, `TC-SAL-05`..`10` |
| **`D15`**, **`D17`**, **`PAY-BR01`..`06`** 05 phương thức thanh toán mô phỏng tách chặt theo kênh (**Strategy Pattern**) | `T02` (Mục 2.3, 3.6, 4.5, 6.1, 7.4) | `UC-SAL-01` | `T04` #1, #2; `T05` #1, #2, #4; `T06` #1; `T07` #1, #2 | `PaymentProcessor` (`allowedMethodsFor`, `validate` theo kênh), `PaymentStrategy`, **05 concrete strategies** (gồm `CashPaymentStrategy`), `PaymentRequest` (`cashReceived`), `PaymentExecutionResult`, `QrPaymentPreview`, `BonsaiPaymentMethod`, `PaymentMethodType`, `PaymentStatus`, `InvalidPaymentException` | **`TC-PAY-01`..`10`** |
| **`FR-12`**, **`BR-08`**, **`BR-09`**, **`A-07`** Tra cứu, tìm kiếm & chi tiết đơn (`D9`, `D11`, `D12`, `D17`) | `T03` (Mục 3.3, 4.1) | `UC-ORD-01` | `T04` #1, #2; `T06` #1, #5; `T07` #1, #2 | `OrderController`, `OrderQueryService` (`MANAGER` toàn bộ chỉ đọc; `STAFF` thuần & `CUSTOMER` chỉ đơn mình), `BonsaiOrder`, `OrderItemSnapshot`, `BonsaiCatalog`; `OrderManagement<BonsaiOrder>` | `TC-ORD-01`..`08` |
| **`D14`**, **`D17`**, **`ACT-02`**, **`ACT-03`** Bán tại quầy & khách tự mua | `T00` mục 2, `T01`, `T02` mục 6.1, `T03` mục 4.1 | `UC-AUT-01`, `UC-PRD-02`, `UC-SAL-01`, `UC-ORD-01` | `T04`–`T07`, [SRS mục 7–8](../SRS_BonsaiCare.md#use-cases) | `SecurityConfig`, `ProductService`, `CartController`, `CartService`, `SalesService`, `PaymentProcessor`, `OrderQueryService` | `TC-CUS-01`–`03` (`T02`), `TC-CUS-04`–`05` (`T03`), `TC-SAL-07` |
| **`D16`** Tự đăng ký tài khoản `CUSTOMER` (`FR-01`, `FR-02`, `BR-09`, `NFR-02`) | `T00` Mục 2, 3.1, 3.4, `T03` Mục 2.2, 3.1, 6.2 | `UC-AUT-02` | `T04` #1; `T06` #1, #4 (`t06_04`); `T07` #1; `srs/use-case` | `SecurityConfig`, `AuthController` (`registerPage`, `register`), `AccountService` (`registerCustomer`), `CustomerRegistrationRequest`, `DuplicateUsernameException`, `DuplicateEmailException`; `UserAccountManagement.create(..., email, Role.CUSTOMER)` | `TC-REG-01`..`06` |
| **`NFR-01`..`NFR-07`** Phi chức năng & chất lượng (`D13`, `D15`, `D16`, `D17`) | `T03` (Mục 5) | Toàn hệ thống | `T06` #1 (`NFR-05`); `T07` #1 | Spring Boot MVC (**06 Controller, 07 Service + `service.pricing` & `service.payment`, 04 Repository**) + **Bootstrap 5** + `open-in-view: false` + `UTC+7` | `TC-NFR-01`..`07` |

> **Ghi chú:** Bộ `TC-PRD-*` (`12` ca), `TC-INV-*` (`7` ca), `TC-SAL-*` (`10` ca), `TC-VCH-*` (`11` ca), **`TC-PAY-*` (`10` ca, chi tiết trong `T02`)**, `TC-AUT-*` (`12` ca), **`TC-REG-*` (`6` ca, `D16`)**, `TC-ORD-*` (`8` ca), `TC-CUS-*` (`5` ca) và `TC-NFR-*` (`7` ca) đều là **kế hoạch kiểm thử (`D04` tương lai)**. Hiện tại `src/test/` mới có **`02` smoke test nền tảng** (`BonsaicareApplicationTests.java`).

---

<a id="uml-review"></a>

## 4. Tổng hợp chất lượng biên dịch PlantUML & Sẵn sàng xuất PDF (`D02`)

Toàn bộ **16 sơ đồ PlantUML** thuộc 04 tài liệu UML (`T04`–`T07`) đều tuân thủ nghiêm ngặt quy tắc **100% tiếng Anh trong mã `@startuml...@enduml`**, chuẩn **UML 2.5**, **không có chỉ thị `note`**, **không có siêu liên kết Creole SVG (`<a href=...>`)**, và biên dịch sạch trên `PlantUML 1.2024.3`:

| # | Task | Tệp Markdown | Tiêu đề sơ đồ (`title`) | Loại UML 2.5 | Ngôn ngữ | `note` | SVG Links | Trạng thái |
| :-: | :---: | :--- | :--- | :--- | :---: | :---: | :---: | :---: |
| [1](../SRS_BonsaiCare.md#fig-1) | `T04` | `T04_..._catalog.md` | `System Use Case Diagram - BonsaiCare` | Use Case Diagram | 100% EN | 0 | 0 | Sạch (exit 0) |
| [2 *(D02)*](../uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-02) | `T04` | `T04_..._catalog.md` | `Analysis Class Diagram - BonsaiCare Core Domain Model` | Analysis Class Diagram | 100% EN | 0 | 0 | Sạch (exit 0) |
| [3](../SRS_BonsaiCare.md#fig-3) | `T04` | `T04_..._catalog.md` | `Sequence Diagram 3a - Create Product (UC-PRD-01)` | Sequence Diagram | 100% EN | 0 | 0 | Sạch (exit 0) |
| [4](../SRS_BonsaiCare.md#fig-4) | `T04` | `T04_..._catalog.md` | `Sequence Diagram 3b - Discontinue Product (UC-PRD-01)` | Sequence Diagram | 100% EN | 0 | 0 | Sạch (exit 0) |
| [5](../SRS_BonsaiCare.md#fig-5) | `T04` | `T04_..._catalog.md` | `Sequence Diagram 4 - Browse, Search & Filter Products (UC-PRD-02 / EX-04)` | Sequence Diagram | 100% EN | 0 | 0 | Sạch (exit 0) |
| [6](../SRS_BonsaiCare.md#fig-6) | `T05` | `T05_..._orders.md` | `BonsaiCare Order State Machine (Salespoint 11.0.0 OrderStatus)` | State Machine Diagram | 100% EN | 0 | 0 | Sạch (exit 0) |
| [7](../SRS_BonsaiCare.md#fig-7) | `T05` | `T05_..._orders.md` | `Sales Checkout with Voucher and Payment Strategy (UC-SAL-01)` | Sequence Diagram | 100% EN | 0 | 0 | Sạch (exit 0) |
| [8](../SRS_BonsaiCare.md#fig-8) | `T05` | `T05_..._orders.md` | `BonsaiCare Decorator Pattern - Pricing & Voucher Pipeline (EX-05)` | Class Diagram (Pattern) | 100% EN | 0 | 0 | Sạch (exit 0) |
| [9](../SRS_BonsaiCare.md#fig-9) | `T05` | `T05_..._orders.md` | `BonsaiCare Strategy Pattern - Simulated Payment Pipeline` | Class Diagram (Pattern) | 100% EN | 0 | 0 | Sạch (exit 0) |
| [10](../SRS_BonsaiCare.md#fig-10) | `T06` | `T06_..._salespoint.md` | `OOSD-BonsaiCare System Component Diagram (Target Architecture)` | Component Diagram | 100% EN | 0 | 0 | Sạch (exit 0) |
| [11](../SRS_BonsaiCare.md#fig-11) | `T06` | `T06_..._salespoint.md` | `UC-AUT-01a Authentication Flow (Login and Session Creation)` | Sequence Diagram | 100% EN | 0 | 0 | Sạch (exit 0) |
| [12](../SRS_BonsaiCare.md#fig-12) | `T06` | `T06_..._salespoint.md` | `UC-AUT-01b Server-Side Authorization Enforcement (BR-09)` | Sequence Diagram | 100% EN | 0 | 0 | Sạch (exit 0) |
| [13](../SRS_BonsaiCare.md#fig-13) | `T06` | `T06_..._salespoint.md` | `UC-AUT-02 Customer Account Registration Flow` | Sequence Diagram | 100% EN | 0 | 0 | Sạch (exit 0) |
| [14](../SRS_BonsaiCare.md#fig-14) | `T06` | `T06_..._salespoint.md` | `UC-ORD-01 Role-Based Order History and Detail Lookup` | Sequence Diagram | 100% EN | 0 | 0 | Sạch (exit 0) |
| [15](../SRS_BonsaiCare.md#fig-15) | `T07` | `T07_..._thiet_ke.md` | `Master Design Class Diagram - OOSD-BonsaiCare (Target Architecture)` | Design Class Diagram | 100% EN | 0 | 0 | Sạch (exit 0) |
| [16](../SRS_BonsaiCare.md#fig-16) | `T07` | `T07_..._thiet_ke.md` | `Core Domain, Salespoint Integration, Decorator and Payment Strategy Zoom View` | Design Class Diagram (Zoom) | 100% EN | 0 | 0 | Sạch (exit 0) |

<a id="export-uml"></a>

### Xuất lại ảnh PNG và SVG từ PlantUML

Lệnh dưới đây xuất cả [5 sơ đồ kiến trúc và thiết kế](../uml/architecture/README.md) trong `docs/uml/architecture/`. Bộ này được đánh số riêng với các hình trong SRS.

[Danh mục sơ đồ](../uml/README.md) gồm **16 sơ đồ** phân tích/thiết kế thuộc `T04`–`T07` (`docs/uml/images/`), 01 sơ đồ lớp thực thể bổ trợ (`entity_class_diagram.*`), và **08 sơ đồ tóm tắt độc lập** (`docs/uml/srs/`). Trong [SRS](../SRS_BonsaiCare.md#use-cases) (`D01`), **Hình 2** dùng `srs/requirements-class.*` (mức yêu cầu), 15 hình còn lại dùng chung với `T04`–`T07`; `t04_02` được giữ nguyên trong `T04` để đưa vào tài liệu phân tích (`D02`).

Chạy đoạn PowerShell sau từ thư mục gốc dự án sau khi sửa mã PlantUML. Lệnh tìm `plantuml.jar` trong tiện ích PlantUML của VS Code. Nếu dùng bản cài khác, đặt `$jar` theo đường dẫn tương ứng. Giới hạn ảnh 16.384 pixel giúp xuất đủ chiều rộng sơ đồ lớp tổng thể.

```powershell
$ErrorActionPreference = "Stop"
$root = (Resolve-Path ".\docs\uml").Path
$jar = (Get-ChildItem "$HOME\.vscode\extensions\jebbs.plantuml-*\plantuml.jar" |
    Sort-Object LastWriteTime -Descending | Select-Object -First 1).FullName
if (-not $jar) { throw "Set the path to plantuml.jar." }
$work = Join-Path ([System.IO.Path]::GetTempPath()) ([guid]::NewGuid().ToString())
try {
    $images = Join-Path $work "images"
    $srs = Join-Path $work "srs"
    $architecture = Join-Path $work "architecture"
    New-Item -ItemType Directory -Path $images, $srs, $architecture -Force | Out-Null
    Copy-Item -LiteralPath "$root\entity_class_diagram.puml" -Destination $work
    Copy-Item -Path "$root\srs\*.puml" -Destination $srs
    Copy-Item -Path "$root\architecture\*.puml" -Destination $architecture

    foreach ($doc in Get-ChildItem -Path "$root\T0*.md") {
        $task = $doc.BaseName.Substring(0, 3).ToLowerInvariant()
        $text = [System.IO.File]::ReadAllText($doc.FullName)
        $pattern = '(?ms)^```plantuml\r?\n(@startuml.*?^@enduml)\r?\n```'
        $i = 0
        foreach ($block in [regex]::Matches($text, $pattern)) {
            $i++
            $path = Join-Path $images ("{0}_{1:D2}.puml" -f $task, $i)
            [System.IO.File]::WriteAllText($path, $block.Groups[1].Value)
        }
    }

    $files = Get-ChildItem $work -Recurse -Filter "*.puml" | Select-Object -ExpandProperty FullName
    $options = @("-Djava.awt.headless=true", "-DPLANTUML_LIMIT_SIZE=16384", "-Xmx1536m", "-jar", $jar, "-nometadata", "-charset", "UTF-8")
    foreach ($mode in "-checkonly", "-tsvg", "-tpng") {
        & java @options $mode $files
        if ($LASTEXITCODE -ne 0) { throw "PlantUML failed ($mode)" }
    }

    foreach ($file in Get-ChildItem $work -Recurse -File -Include "*.png", "*.svg") {
        $relative = $file.FullName.Substring($work.Length + 1)
        $dest = Join-Path $root $relative
        New-Item -ItemType Directory -Force -Path (Split-Path $dest) | Out-Null
        Copy-Item -LiteralPath $file.FullName -Destination $dest
    }
} finally {
    if (Test-Path -LiteralPath $work) {
        Remove-Item -LiteralPath $work -Recurse -Force
    }
}
```

> **Gợi ý xuất PDF sạch đẹp (Mục 11):** Riêng sơ đồ số **15 (`Master Design Class Diagram`)** nên chèn vào trang **A3/A4 ngang (landscape)** hoặc dùng SVG vector không vỡ nét, đi kèm sơ đồ số **16 (`Core Domain, Salespoint Integration, Decorator and Payment Strategy Zoom View`)** ở trang kế tiếp để giảng viên đọc rõ mọi thuộc tính và phương thức.

---

## 5. Bảng chuẩn bị trả lời 15 Câu hỏi gợi ý bảo vệ (Mục 18)

| # | Câu hỏi gợi ý (Mục 18) | Tóm tắt câu trả lời chuẩn dựa trên thiết kế `T01`–`T07` | Tham chiếu |
| :-: | :--- | :--- | :--- |
| 1 | Mô tả luồng mua/bán chính và chỉ ra các lớp tham gia | 9 bước (`STAFF`/`MANAGER + STAFF` tại quầy hoặc `CUSTOMER` tự mua): chọn/lọc SP `EX-04` → `Cart` chặn vượt tồn → tính tiền Decorator → chọn phương thức đúng kênh (**`STAFF`:** `CASH`/`CREDIT_CARD`/`BANK_TRANSFER_QR`; **`CUSTOMER`:** `COD`/`CREDIT_CARD`/`BANK_TRANSFER_QR`/`PAY_LATER`) → `POST /sales/checkout` (`CartController`) → `PriceChangedException` + `PaymentProcessor.validate` (kiểm tra kênh & dữ liệu, `400` nếu sai) + khóa `PESSIMISTIC_WRITE` → `PaymentProcessor.process` → `OPEN → PAID → COMPLETED` (`PAID`/`PENDING_COD`/`DEFERRED`) & PRG `302 → /orders/{orderId}`; giả lập thất bại → `cancelOrder` cùng tx lưu `CANCELED` (`FAILED`, tồn ròng `= 0`). Lớp chính: `CartController`, `CartService`, `SalesService`, `VoucherService`, `PricingPipelineFactory`, `PaymentProcessor`, `PaymentStrategy`, `BonsaiPaymentMethod`, `BonsaiOrder`, `OrderManagement`, `UniqueInventory`, `BusinessTime`. | `T02` Mục 5.1, `T05` #2 & #4 |
| 2 | Vì sao lựa chọn các lớp nghiệp vụ và quan hệ như trong Design Class Diagram? | Phân tách tầng tinh gọn (`NFR-05`, `D12`, `D15`, `D17`): **06 Controller** mỏng (`CartController` cho `STAFF`/`CUSTOMER`, gộp checkout), **07 Service** + 02 cụm pattern (`service.pricing` Decorator & `service.payment` Strategy), **04 Repository** tùy chỉnh; `BonsaiProduct`/`BonsaiOrder`/`BonsaiPaymentMethod` kế thừa mở rộng thực thể Salespoint; `OrderItemSnapshot` `@Embeddable`; `StockReceipt` `append-only`. | `T07` Mục 5.1 |
| 3 | Thành phần Salespoint nào được dùng? Phần nào nhóm tự phát triển? | Dùng 04 mô-đun (`Catalog`, `Inventory`, `Orders`, `User Accounts`) + `BusinessTime`, lớp trừu tượng `PaymentMethod`, `MonetaryAmount`. Nhóm tự phát triển: `BonsaiProduct`, `BonsaiCatalog`, `StockReceipt`, `Voucher`, `OrderThresholdPolicy`, `BonsaiOrder`, `BonsaiPaymentMethod`, `OrderItemSnapshot`, cụm **Decorator** `EX-05`, cụm **Strategy** `service.payment` (05 chiến lược — `D15`, `D17`), 07 Service, 06 Controller, 04 Repository, `SecurityConfig`/`DataInitializer`/`GlobalExceptionHandler` (`InvalidPaymentException`, `DuplicateUsernameException`, `DuplicateEmailException`) và UI **Bootstrap 5**. | `T06` Mục 6.1–6.2, [`SDD` Mục 2.4](../SDD_BonsaiCare.md#2-architecture) |
| 4 | Nếu không dùng Salespoint, nhóm phải tự xây dựng chức năng nền nào? | Tự xây bảng/repository sản phẩm & tiền tệ JavaMoney (`Catalog`), quản lý tồn kho theo `Metric`/đơn vị & sự kiện trừ/hoàn kho (`Inventory`), mô hình giỏ hàng/đơn hàng/dòng phụ thu & vòng đời `OrderStatus` (`Orders`), quản lý tài khoản/vai trò/mã hóa BCrypt/argument resolver `@LoggedIn` (`User Accounts`), và trừu tượng thời gian kiểm thử (`BusinessTime`). | `T06` Mục 5–6 |
| 5 | Kiểm tra tồn kho ở đâu và làm thế nào tránh bán vượt? | Chặn cứng sớm ở giỏ (`CartService`, `D10`), và kiểm tra quyết định trong `SalesService.checkout` (`@Transactional`): khóa bi quan `LockModeType.PESSIMISTIC_WRITE` (`acquirePessimisticLock` theo thứ tự `productId` tăng dần; **dùng chung cả trong `InventoryService.restock`** — `D12`), sau đó `completeOrder` → `InventoryManagement.verifyAndUpdate`. | `T02` Mục 3.8, `T05` #2 & Mục 7.2 |
| 6 | Thanh toán thất bại sau khi xác nhận thì xử lý thế nào? | Phân tách 2 nhánh (`D15`, `D17`): (a) **lỗi nhập liệu/sai kênh/vượt hạn mức/`cashReceived < payableTotal`** → `InvalidPaymentException` (`400`, `0` đơn, `0` trừ kho, giữ form); (b) **dữ liệu và kênh hợp lệ nhưng giả lập thất bại** (`simulateSuccess == false`) → gọi `orderManagement.cancelOrder(savedOrder, reason)` trong cùng tx (`D9`), lưu `CANCELED` (`paymentStatus = FAILED`, tồn ròng `= 0`), giữ `Cart`. | `T02` Mục 5.2, `T05` #1 & #2 |
| 7 | Vì sao cần lưu giá bán tại thời điểm giao dịch trong đơn hàng? | Vì `MANAGER` có thể sửa giá/tên sản phẩm hoặc ngừng bán về sau (`FR-04`). Do đó bắt buộc chụp `OrderItemSnapshot` (`unitPriceAtSale`, `productCode`, `productName`, `packagingSpec`), `appliedVoucherSnapshot` (`String`) và bản chụp thanh toán an toàn (`paymentDetailsSnapshot`: `cashReceived`/`changeAmount` cho `CASH`, chỉ 4 số cuối thẻ và không CVV cho `CREDIT_CARD`). | `T01` Mục 4.2, `T02` Mục 2.3–2.4, `T03` Mục 3.3 |
| 8 | Mẫu thiết kế nào được áp dụng? Vấn đề nào khiến nhóm chọn? | **04 mẫu GoF do nhóm tự thiết kế:** **Decorator** (`EX-05`, xếp chồng động `0..1` voucher + `0..1` ưu đãi ngưỡng, tránh `if-else` nguyên khối & bùng nổ lớp con `2^n` — OCP/SRP), **Template Method** (`PricingDecorator.calculate()` cố định gọi tầng bọc trước hook `applyDiscount()` — DRY/IoC), **Simple Factory** (`PricingPipelineFactory` đọc `OrderThresholdPolicy` động từ DB `D8`, đồng nhất `CartService`/`SalesService` — DIP), **Strategy** (`PaymentProcessor` + `PaymentStrategy` + **05 concrete strategies** tách kênh `D15`/`D17` — cô lập khỏi `SalesService`, mở rộng phương thức thứ 6 không sửa lõi, bảo toàn PCI/unit test). **04 nhóm mẫu Kiến trúc / Dữ liệu / Framework:** **Repository** (tách SQL/`H2`↔`MySQL`, dễ mock), **DTO / Value Object & Immutable Snapshot** (`open-in-view: false`, chống mass-assignment `D16`, đóng băng lịch sử `BR-08`), **Domain Event / Observer** (tái sử dụng `OrderEvents` → `InventoryListeners` của Salespoint 11.0.0, tồn ròng `= 0` khi `cancelOrder` `D9`), **Layered MVC / `@ControllerAdvice` / Composite View / PRG** (`NFR-05`, `NFR-01`, chặn F5 gửi trùng `D11`). **Không lạm dụng mẫu (Mục 8.4):** không tự viết Singleton thủ công (dùng Spring IoC + DB singleton row), không bọc State Pattern chồng `OrderStatus` Salespoint, không dùng Abstract Factory/CQRS tách DB thừa. | `T05` #3 & #4, `T07` #1 & #2, [`SDD` Mục 4.2](../SDD_BonsaiCare.md#42-design-patterns) |
| 9 | Chỉ ra điểm thể hiện nguyên tắc OOP / quyết định thiết kế trong mã nguồn | *Trạng thái hiện tại là trước cài đặt (`D01`/`D02`);* khi chuyển sang `D03`: (a) **OCP & Composition** ở `PricingDecorator` (`o--> PriceCalculator`) và `PaymentProcessor` (`o--> PaymentStrategy` tự nạp Spring DI), (b) **DIP & Single Source of Truth** ở `PricingPipelineFactory` (trả interface `PriceCalculator`) và các Service phụ thuộc interface `Repository`, (c) **SRP & Layering** giữa 06 Thin Controllers ↔ `CartService`/`SalesService` ↔ `OrderQueryService` (`readOnly = true`), (d) **Encapsulation & Immutability** ở `BonsaiProduct.discontinue()`, `CreditCardPaymentStrategy.maskCardNumber()`, `OrderItemSnapshot` (`@Embeddable`) và `PriceBreakdown` bất biến. | `T07` Mục 5.1, [`SDD` Mục 4.2](../SDD_BonsaiCare.md#42-design-patterns), `D03` tương lai |
| 10 | Nếu bổ sung phương thức thanh toán mới, thay đổi thành phần nào? | Nhờ **Strategy Pattern** (`D15`, `D17`), để thêm phương thức thứ 6 chỉ cần thêm 01 giá trị vào `PaymentMethodType`, 01 lớp `@Component implements PaymentStrategy` (Spring tự inject vào `List<PaymentStrategy>` của `PaymentProcessor`), đăng ký kênh trong `allowedMethodsFor` và khối form tương ứng trên `templates/cart/` — **không** sửa `SalesService`, `BonsaiOrder` hay cụm Decorator. | `T05` #4, `T07` Mục 5.4, [`SDD` Mục 4.2.4](../SDD_BonsaiCare.md#42-design-patterns) |
| 11 | Sản phẩm ngừng kinh doanh nhưng đã có trong đơn cũ xử lý thế nào? | **Cấm xóa cứng (`BR-PRD-04`)**, chuyển `INACTIVE` qua `discontinue()`; đơn cũ giữ nguyên `OrderItemSnapshot` + nhãn phụ *"Đã ngừng kinh doanh"*; khóa bất biến 4 trường khi có tồn/giao dịch (`D4`); `STAFF` hoặc `CUSTOMER` truy cập `GET /catalog/{inactiveId}` nhận **`404 Not Found`** (`D6`). | `T01` Mục 4.2, `T03` Mục 3.3, `T04` #4 |
| 12 | Những trường hợp kiểm thử nào kiểm tra quy tắc nghiệp vụ? | Đã thiết kế ma trận **`TC-PRD-01..12`**, **`TC-INV-01..07`**, **`TC-SAL-01..10`**, **`TC-VCH-01..11`**, **`TC-PAY-01..10`**, **`TC-CUS-01..05`**, **`TC-AUT-01..12`**, **`TC-REG-01..06`**, **`TC-ORD-01..08`**, **`TC-NFR-01..07`** (`JUnit 5`, `MockMvc`, concurrency, `CASH`/Luhn/QR/PayLater/sai kênh, chống leo thang vai trò đăng ký, `403` `MANAGER` thuần checkout). *Hiện mới chạy `02` smoke test.* | `T01`–`T03`, `D04` tương lai |
| 13 | Hai nhân viên (hoặc hai khách hàng) cùng bán/mua sản phẩm khi tồn chỉ còn `1` thì đảm bảo gì? | Bảo đảm **không bán vượt (`stock >= 0`)**: đúng `01` giao dịch thành công (`1 → 0`), giao dịch kia rollback (`OrderCompletionFailure`), không trừ âm và giữ `Cart` nhờ `PESSIMISTIC_WRITE` (sắp xếp `productId` tăng dần chống deadlock; dùng chung cho `restock` — `D12`, `D17`). | `T02` Mục 3.8 & `TC-SAL-07`, `T05` Mục 7.2 |
| 14 | Thêm một loại sản phẩm với thuộc tính đặc thù thì mở rộng thế nào? | Bổ sung giá trị vào `ProductCategory` (và quy tắc `requiresExpiryDate` nếu là vật tư tiêu hao), hoặc tách lớp con kế thừa từ `BonsaiProduct` / cấu trúc `@Embeddable` chi tiết theo chiến lược JPA phù hợp; `Salespoint Catalog`, `Inventory`, `Orders` và `PricingDecorator` gần như không phải đổi. | `T07` Mục 5.4 |
| 15 | Nếu có thêm thời gian, nhóm sẽ cải tiến phần nào? Vì sao? | Bổ sung (1) quản lý lô hàng `FEFO` nhiều hạn dùng cho cùng một mã SP (bỏ giới hạn `A-05`), (2) màn hình quản trị tài khoản/phân quyền `/users/**`, (3) các mở rộng hữu ích như `EX-01` (lọc đơn theo ngày), `EX-03` (cảnh báo tồn thấp), `EX-06` (hủy/hoàn trả đơn sau bán), (4) kiểm thử tự động báo cáo JaCoCo & tắt hẳn `spring.jpa.open-in-view`. | `T00` Mục 3.4, `T03` Mục 3.2.2 |

---

## 6. Checklist chốt hồ sơ `D01`–`D02` & Kế hoạch chuyển tiếp sang Cài đặt (Bước 5–14)

### 6.1. Các hạng mục mở cần xác nhận nhanh & triển khai khi bắt đầu code

1. **Xác nhận nghiệp vụ từ `T00`–`T01` (đã chốt qua `/grill-me` ngày 20/12/2026):**
   - **[ĐÃ CHỐT — `D3`]** Quy tắc `Đất trồng` (`SOIL`): **tùy chọn `expiryDate`** (giá thể vô cơ như Akadama để trống `null` `"Không áp dụng"`; đất hữu cơ có nhập thì kiểm tra hạn); `FERTILIZER` bắt buộc; dụng cụ bền luôn `null`.
   - **[ĐÃ CHỐT — `D6`]** Bộ danh mục chuẩn hóa `PlantType` (`7` giá trị, `GENERAL` độc lập loại trừ lẫn nhau) và `CarePurpose` (`6` giá trị) tại `T01` Mục 2.2.
   - `D14` bổ sung khách tự mua; `D15` bổ sung Strategy Pattern thanh toán mô phỏng *(sau đó được **`D17`** điều chỉnh mở rộng: khôi phục `STAFF` bán tại quầy, bổ sung `CASH` thành **05 phương thức tách chặt theo kênh**, `06` tài khoản mẫu, `A-07` cho `STAFF` thuần & `CUSTOMER`)*; **`D16`** bổ sung khách hàng tự đăng ký tài khoản `CUSTOMER` tại `/register` (`UC-AUT-02`).
   - **[ĐÃ HOÀN TẤT]** Đã xóa 04 tệp không thuộc dự án trong `docs/` (`Pixelorama_v1.2.4_setup.exe`, `Microsoft.Services.Store.winmd` và 02 tệp lịch thi PDF/XLSX), lưu trữ bản nháp `.docx` tại `docs/archive/` và cấu trúc lại `docs/` (Mục 11).
2. **Danh sách `GAP` nền mã nguồn cần đóng ở giai đoạn cài đặt (`T03` Mục 3.2.2):**
   - `GAP-01` & `GAP-02`: Bổ sung URL rules theo ma trận `BR-09` (`/register` công khai kèm CSRF theo `D16`; `CartController` `/cart/**` & `POST /sales/checkout` cho **`hasAnyRole('STAFF','CUSTOMER')`** theo `D17`; `GET /catalog/**` cho `STAFF`/`CUSTOMER`; `POST /vouchers/threshold` cho `MANAGER`) và `@EnableMethodSecurity` / `@PreAuthorize` trong `SecurityConfig.java`.
   - `GAP-03`: Triển khai `OrderQueryService`: `MANAGER` (và `MANAGER + STAFF`) xem toàn cửa hàng (chỉ đọc), **`STAFF` thuần và `CUSTOMER`** kiểm tra sở hữu từng đơn (`A-07`); tìm kiếm `keyword`, lọc `COMPLETED`/`CANCELED`.
   - `GAP-04`: Ràng buộc `/h2-console/**` chỉ bật ở dev H2 profile (tắt ở `mysql`).
   - `GAP-05` & `GAP-06`: `AuthController` xử lý `GET`/`POST /register` (`CustomerRegistrationRequest`, `D16`), chặn lặp `/login` và `/register`, `templates/auth/register.html` kèm banner `${param.registered}`, `AuthenticationSuccessHandler` theo vai trò (`MANAGER+STAFF` → `/`, `MANAGER` → `/products`, `STAFF`/`CUSTOMER` → `/catalog`), `.logoutSuccessUrl("/login?logout")`, `AuthenticationFailureHandler` (`DisabledException` → `/login?disabled`), `server.servlet.session.timeout: 30m`, banner `${param.expired}`/`${param.disabled}` trên `login.html`.
   - `GAP-07` & `GAP-08`: `GlobalExceptionHandler` (gồm `DuplicateUsernameException` `400`, `DuplicateEmailException` `400`, `PriceChangedException` `409`, **`InvalidPaymentException` `400`**), trang lỗi tiếng Việt `error/403.html`, `404.html`, `500.html` tích hợp **Bootstrap 5**, và menu `sec:authorize` (thêm **Đăng ký** `/register` cho `isAnonymous()`) trong `fragments/layout.html`.
   - `GAP-09`: Đặt **`spring.jpa.open-in-view: false`** (`D13`), ánh xạ DTO đầy đủ trong `@Transactional(readOnly = true)` và ép **`TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"))`** (`UTC+7`, định dạng `dd/MM/yyyy HH:mm:ss`) ngay trong `BonsaicareApplication`.
3. **Thẩm mỹ tài liệu `D02`:** Đã đồng bộ `Catalog<BonsaiProduct>`, `PaymentMethod` và cụm Strategy trong `T07`; khi xuất PDF đặt sơ đồ `T07` #1 trên trang landscape.

### 6.2. Lộ trình cài đặt & kiểm thử (bám sát Mục 13 Bước 5–14)

| Mốc | Công việc chính | Phân công gợi ý (giữ đúng cụm `T01`–`T03`) |
| :---: | :--- | :--- |
| **Bước 5–6** | Hoàn thiện `SecurityConfig` (`GAP-01`..`08`), `DataInitializer` (**06 tài khoản mẫu `1M`/`2S`/`1MS`/`2C`** + SP + voucher seed), `AccountService.registerCustomer` & `auth/register.html` (`D16`), `BonsaiProduct`, `BonsaiCatalog`, `ProductService`/`ProductController` (`FR-01`..`FR-04`, `EX-04`) | Vương (`Auth`/`Register`/`Security`/`Error`) + Dương (`Catalog`/`Product`) |
| **Bước 7–8** | Cài đặt `StockReceipt`, `InventoryService`/`Controller` (`FR-05`, `FR-06`), `Voucher`/`VoucherService`/`Controller` (`EX-05a`), cụm **Decorator `service.pricing`**, cụm **Strategy `service.payment`** (`BonsaiPaymentMethod`, **05 strategies tách kênh gồm `CashPaymentStrategy`**, `InvalidPaymentException`), `CartService`/`Controller` (`FR-07`, `FR-08`, `EX-05b`, form theo kênh + QR SVG cục bộ) | Hùng |
| **Bước 9–10** | Cài đặt `BonsaiOrder` (kèm bản chụp thanh toán an toàn), `OrderItemSnapshot`, `SalesService` (`FR-09`..`FR-11`, `PESSIMISTIC_WRITE`, rollback) và `OrderQueryService`/`OrderController` (`FR-12`, `A-07`, `MANAGER` toàn bộ chỉ đọc; `STAFF` thuần & `CUSTOMER` chỉ đơn mình) | Hùng (`Sales`) + Vương (`OrderQuery` & tích hợp phân quyền) |
| **Bước 11–12** | Tích hợp end-to-end, viết & chạy toàn bộ kiểm thử `TC-PRD`, `TC-INV`, `TC-SAL`, `TC-VCH`, `TC-PAY`, `TC-AUT`, `TC-REG`, `TC-ORD`, `TC-CUS`, `TC-NFR` bằng `.\mvnw.cmd test`, diễn tập H2 file persistent & MySQL (`D04`, `D05`) | Cả nhóm |
| **Bước 13–14** | Xuất PDF `D01` & `D02` (16 sơ đồ PlantUML), hoàn thiện `D06`, `D07`, *(đã hoàn tất dọn file thừa và cấu trúc lại `docs/`)*, diễn tập trình diễn & bảo vệ | Cả nhóm |

### 6.3. Xác nhận đồng thuận nội bộ trước khi cài đặt *(để trống để nhóm ký tay/xác nhận Git)*

| Thành viên | Cụm phụ trách | Vai trò review chéo | Xác nhận đồng thuận (`D01`, `D02`) | Ngày xác nhận |
| :--- | :--- | :--- | :---: | :---: |
| **Dương** | `T00`, `T01`, `T04`, `T07` | Đã review `T02`, `T05` (Hùng) | `[ ] Chờ ký/xác nhận` | `..../..../2026` |
| **Hùng** | `T02`, `T05` | Đã review `T03`, `T06` (Vương) | `[ ] Chờ ký/xác nhận` | `..../..../2026` |
| **Vương** | `T03`, `T06`, `T08` | Đã review `T01`, `T04`, `T07` (Dương) | `[ ] Chờ ký/xác nhận` | `..../..../2026` |

---

## 7. Bảng kiểm tra Tiêu chí chấp nhận (`T08`)

| STT | Tiêu chí chấp nhận trong Kế hoạch `T08` (`ke_hoach_giai_doan_dau.md`) | Vị trí đáp ứng trong tài liệu | Trạng thái |
| :---: | :--- | :--- | :---: |
| 1 | Không còn mâu thuẫn về tên lớp, tác nhân, trạng thái đơn hàng hay quy tắc nghiệp vụ giữa các tài liệu đặc tả (`T00`–`T03`) và các sơ đồ UML (`T04`–`T07`) | Mục 2.1, Mục 2.2 và Mục 3 *(đã chốt chuẩn hóa `BR-01..10`, `SOIL`, `EX-05`, `MANAGER`, `STAFF`, `CUSTOMER` theo `D14`–`D17`, Salespoint 11.0.0 APIs)* | Đạt |
| 2 | 100% sơ đồ bắt buộc ở Mục 8 đều có đủ (`16` sơ đồ PlantUML thuộc `T04`–`T07`), viết 100% tiếng Anh, 0 `note`, 0 lỗi cú pháp (`-checkonly` & `-tsvg`), sẵn sàng xuất PDF (`D02`) | Mục 4 *(kèm lệnh tái kiểm tra và xuất PNG, SVG)* | Đạt |
| 3 | Cả 03 thành viên (Dương, Hùng, Vương) có đủ tài liệu hiểu rõ luồng nghiệp vụ chính, thiết kế tổng thể, 15 câu hỏi bảo vệ và biểu mẫu xác nhận chốt hồ sơ trước khi bắt đầu cài đặt | Mục 1.2, Mục 5 & Mục 6.3 *(mục ký duyệt thực tế để trống trung thực cho nhóm tự xác nhận)* | Đạt *(chờ ký duyệt thủ công của nhóm)* |
