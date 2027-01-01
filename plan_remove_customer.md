# Kế hoạch gỡ bỏ vai trò Khách hàng (`CUSTOMER`) — `OOSD-BonsaiCare`

> **Trạng thái** — Đã hoàn thành giai đoạn 1–5 (phần mã nguồn, kiểm thử, UML, đặc tả, `desktop.js`/`index.html`/`anh.html` và chỉ mục) trên `feat/remove-customer-actor`. Còn bước người dùng chạy plugin `docs/design/manifest.json` trên Figma Desktop để lưu lại `BonsaiCare.fig` và xuất PNG mới.  
> **Mốc đối chiếu:** Nhánh `feat/remove-customer-actor` tại commit `cea0ec9` (đồng bộ `0/0` với `origin/develop`, đã gộp PR #8 `task-40-inventory-restock` và PR #10 `task-72-order-detail`).  
> **Quyết định mục tiêu:** **`D18`** — Hủy `D14`–`D16`, thu gọn `D17` về mô hình **POS tại quầy** gồm 02 vai trò nội bộ (`MANAGER`, `STAFF`) và 03 phương thức thanh toán mô phỏng tại quầy (`CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`).

---

## 1. Mục tiêu, Bối cảnh & Điểm mới so với đánh giá trước

### 1.1. Lý do điều chỉnh phạm vi (bám sát đề bài)

Theo `docs/project/do_an_quan_ly_ban_hang_salespoint.md`:
1. **Đúng trọng tâm bài toán POS tại quầy (Mục 1 & Mục 6):** luồng tối thiểu là Nhân viên đăng nhập → tìm sản phẩm → tạo giỏ → xác nhận thanh toán → tra cứu đơn.
2. **Tránh phình phạm vi không được cộng điểm (Mục 17):** chạy song song tự mua online kéo theo tự đăng ký `/register`, tách kênh thanh toán, thông tin giao nhận, ghi nợ trả sau...
3. **Không vướng giới hạn mở rộng (Mục 12.2):** đề chỉ cho tối đa **02** chức năng mở rộng. *(Đính chính nhỏ: trong hồ sơ hiện tại nhóm đang chọn **`EX-04` + `EX-05`**, không phải `EX-03` — `EX-03` đã bỏ từ `D1`.)*
4. **Dễ bảo vệ & nhất quán UML (Mục 20):** ưu tiên ứng dụng gọn, mô hình OOP sạch và sử dụng Salespoint hợp lý.

### 1.2. Thay đổi đáng kể so với bản đánh giá trước PR #8 & PR #10

Ở commit `cea0ec9`, phạm vi mã nguồn **đã mở rộng đáng kể** so với lúc mới merge PR #7:
- **Đã thêm trong `src/main`:** `OrderController`, `OrderQueryService`, `OrderPaymentSnapshotFormatter`, `OrderDetailView`, `templates/order/detail.html`, rule `/orders/**` trong `SecurityConfig`, banner `param.registered` & link `/register` trong `templates/auth/login.html` (cũng như các điều kiện `th:if="${orderListAvailable != false}"` / `th:if="${cartAvailable != false}"` trong `fragments/layout.html`).
- **Đã thêm trong `src/test`:** `InventoryRestockIntegrationTest` (2 dòng khớp), `OrderDetailIntegrationTest` (**37 dòng khớp**), `OrderQueryDetailUnitTest` (**39 dòng khớp**).
- **Sửa lỗi cần giữ lại:** commit `808d8b8` đã thêm override `BonsaiOrder.getTotal()` tránh lệch tiền tệ `VND/EUR` khi đơn không có `ChargeLine` — **tuyệt đối không làm mất** khi xóa `paymentDueDate`.

### 1.3. Phần chưa cài đặt (công sức tiết kiệm trực tiếp khi cắt ngay lúc này)

Các hạng mục sau **chưa có trong `src/`**, cắt bỏ bây giờ giúp không phải viết và test:
- `AuthController` phần `/register`, `AccountService`, `CustomerRegistrationRequest`, `DuplicateUsernameException`, `DuplicateEmailException`, `templates/auth/register.html`.
- `CartController`, `CartService`, `SalesService`, `templates/cart/index.html` (chỉ cần viết **1 luồng POS tại quầy**).
- `PaymentProcessor` (bỏ `allowedMethodsFor` tách kênh), `CodPaymentStrategy`, `PayLaterPaymentStrategy` (bỏ validate SĐT/địa chỉ giao hàng, kỳ hạn `14`/`30` ngày, hạn mức `5.000.000 VND`, `paymentDueDate`).
- `GET /catalog` & `GET /orders` (list) chưa phải phân nhánh cho `CUSTOMER`.

### 1.4. Ranh giới đích sau khi gỡ bỏ (`D18`)

| Hạng mục | Hiện tại (`D14`–`D17`) | Sau khi gỡ bỏ (`D18`) |
| :--- | :--- | :--- |
| **Tác nhân** | 03 (`ACT-01` `MANAGER`, `ACT-02` `STAFF`, `ACT-03` `CUSTOMER`) | **02 nội bộ** (`ACT-01` `MANAGER`, `ACT-02` `STAFF`); giữ `D1` (tách chặt `MANAGER` vs `STAFF`, hỗ trợ tài khoản kiêm nhiệm `MANAGER + STAFF` `owner`) |
| **Tài khoản mẫu (`A-09`)** | 06 (`manager`, `staff1`, `staff2`, `owner`, `customer1`, `customer2`) | **04** (`manager`, `staff1`, `staff2`, `owner`) |
| **Tự đăng ký (`/register`)** | Có (`UC-AUT-02`, `D16`) | **Bỏ hoàn toàn** |
| **Phương thức thanh toán** | 05 tách kênh (`CASH`, `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`) | **03 tại quầy** (`CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`); bỏ tách kênh |
| **`PaymentStatus`** | 04 (`PAID`, `PENDING_COD`, `DEFERRED`, `FAILED`) | **02** (`PAID`, `FAILED`) |
| **Cột `ORDERS.payment_due_date`** | Có (dành cho `PAY_LATER`) | **Xóa** (giữ nguyên **13 bảng SQL**) |
| **Use Cases (`SRS §7`)** | 08 UC | **07 UC** (xóa `UC-AUT-02`) |
| **Sơ đồ `T04`–`T07` / `SRS`** | 16 sơ đồ `T04`–`T07` / 16 hình `SRS` | **15 sơ đồ `T04`–`T07` / 15 hình `SRS`** (xóa `t06_04`, dồn `t06_05` → `t06_04`) |
| **Kế hoạch kiểm thử (`TC-*`)** | 88 ca | **73 ca** (xóa 15 ca: `TC-REG-01..06`, `TC-CUS-01..05`, `TC-PAY-01/02/06/10`) |
| **Mẫu thiết kế giữ lại** | Decorator + Template Method + Simple Factory (`EX-05`), Strategy 5 PT (`FR-09`), `PESSIMISTIC_WRITE` + `cancelOrder` (`D9`) | **Giữ nguyên giá trị OOSD:** Decorator + Template Method + Simple Factory (`EX-05`), **Strategy 3 PT tại quầy** (`CASH` tính tiền thối, `CREDIT_CARD` Luhn + PCI, `BANK_TRANSFER_QR` QR cục bộ + GUID), `PESSIMISTIC_WRITE` + `cancelOrder` tồn ròng `= 0` (`D9`) |

---

## 2. Quyết định cần chốt trước khi thực thi (Decision Gate)

> Chốt 3 điểm dưới đây trước khi bắt đầu Giai đoạn 1 để tránh sửa đi sửa lại ở `database.sql`, `erd.puml`, `BonsaiOrder`, `SDD` và `SRS`.

- [x] **Q1 — Chọn B.** Lưu tên và số điện thoại khách vãng lai tùy chọn trên đơn tại quầy.
  - **Phương án A (Khuyến nghị mặc định):** POS thuần túy — **không** thêm trường khách hàng trên `ORDERS` / `BonsaiOrder`; mỗi đơn chỉ ghi nhận người lập là tài khoản nội bộ (`creatorUsernameSnapshot`).
  - **Phương án B (Tùy chọn):** Ghi nhận khách vãng lai tùy chọn trên đơn hàng — thêm 2 cột nullable `customer_name VARCHAR(100)` và `customer_phone VARCHAR(15)` trực tiếp trên `ORDERS` / `BonsaiOrder` + `OrderDetailView` + form checkout (không tạo bảng `CUSTOMER`, không đăng nhập).
    - *Delta nếu chọn B:* cập nhật thêm `database.sql`, `erd.puml`, `entity_class_diagram.puml`, `class.puml`, `BonsaiOrder`, `OrderDetailView`, `OrderQueryService`, `order/detail.html`, `PaymentRequest`/`CartController`/`SalesService` (khi cài đặt), `SDD §3.2/§5.1`, `SRS`, `T02` và `T03`.
- [x] **Q2 — Chọn Mức 2** cho `docs/design/` ở giai đoạn 5.
  - **Mức 1 (Khuyến nghị thực dụng):** Xóa 6 thư mục PNG thuần khách (`03`, `04`, `05`, `06`, `10`, `11` — 28 PNG), giữ 25 thư mục / 81 PNG; cập nhật `SDD §5.2`, `docs/design/README.md`, `docs-index.mjs` (`25`); ghi chú `BonsaiCare.fig`, `index.html`, `anh.html` là bản lưu lịch sử (không nằm trong danh sách nộp bắt buộc `D01`–`D07`).
  - **Mức 2 (Triệt để):** Mở `docs/design/BonsaiCare.fig` trên Figma Desktop, gỡ toàn bộ section/nút của khách hàng & `/register`, sau đó xuất lại PNG + `index.html` + `anh.html` + `desktop.js`.
- [x] **Q3 — Giữ `ADR-03` về tài khoản nội bộ và chọn (a)** để đánh lại `TC-PAY-01..06`.
  - **`ADR-03` (Khuyến nghị):** chuyển đổi nội dung thành *"Quản trị tài khoản nội bộ cố định qua `DataInitializer`, không mở tự đăng ký công khai (`D1`, `D18`, `A-09`)"* để giữ đủ **`ADR-01`..`ADR-09`**, không phải đánh lại số trong toàn bộ tài liệu và `docs-index.mjs`.
  - **`TC-PAY-*`:** chọn (a) đánh lại liên tục `TC-PAY-01..06`, **hoặc** (b) xóa 4 mã cũ (`TC-PAY-01`, `TC-PAY-02`, `TC-PAY-06`, `TC-PAY-10`) và giữ nguyên số của 6 ca còn lại (`03, 04, 05, 07, 08, 09`). *(Khuyến nghị (a) để hồ sơ sạch khi nộp `D04`.)*

---

## 3. Bảng tổng hợp định lượng phạm vi thay đổi (tại commit `cea0ec9`)

| Tầng | Số lượng ảnh hưởng | Chi tiết ngắn |
| :--- | :---: | :--- |
| **Mã nguồn chính (`src/main`)** | **14 tệp** (10 Java + 4 Thymeleaf) | Chỉnh sửa vừa phải; `application.yaml` L23 (`bootstrap-mode: deferred`) là **dương tính giả — KHÔNG sửa** |
| **Kiểm thử (`src/test`)** | **12 tệp** | Đáng kể nhất ở `OrderDetailIntegrationTest` (37 dòng), `OrderQueryDetailUnitTest` (39 dòng), `DataInitializer*Test` (44 dòng) |
| **CSDL & dữ liệu mẫu** | **2 tệp** | `database.sql`, `seed-data.sql` (vẫn giữ **13 bảng**) |
| **Sơ đồ UML (`.puml` + ảnh xuất)** | **22 / 30 sơ đồ** | Sửa 10/14 tệp độc lập và 11 sơ đồ nhúng, xóa 1 sơ đồ đăng ký. Còn 29 sơ đồ. Luồng tra cứu đơn chuyển từ `t06_05` sang `t06_04`. |
| **Tài liệu Markdown** | **18 tệp `.md`** | `SDD`, `SRS`, `T08`, `T00`–`T07`, `ke_hoach_giai_doan_dau.md`, 4 `README` con trong `docs/`, `README.md`, `AGENTS.md` |
| **Công cụ chỉ mục (`docs/index/`)** | **1 script + tái sinh 6 tệp** | Cập nhật assertion/chuỗi trong `docs/index/docs-index.mjs`, chạy `build` & `check` |
| **Thiết kế UI (`docs/design/`)** | **6 / 31 thư mục** (`28 / 109 PNG`) | Thuần khách: `03`, `04`, `05`, `06`, `10`, `11`; thêm 3 thư mục dùng chung (`00`, `01`, `02`) nếu chọn Mức 2 |

> *Ghi chú phạm vi:* `docs/archive/*.docx` và `docs/project/do_an_quan_ly_ban_hang_salespoint.md` (đề bài gốc) **không chỉnh sửa**. `docs/uml/architecture/deployment.puml` và 3 tệp `docs/uml/srs/{domain,pricing,restock}.puml` giữ nguyên. Hình 2 (`requirements-class.puml`) được bổ sung vào phạm vi giai đoạn 3 theo xác nhận của người dùng.

---

## 4. Giai đoạn 1 — CSDL, Mô hình miền & Mã nguồn `src/main` (2 SQL + 14 tệp)

Các commit giai đoạn 1 gồm `2773fbd`, `ef96386`, `14d4916` và `ddf7836`.

> **Ghi chú khi tiếp tục** — Với phương án B, constructor `BonsaiOrder` nhận `customerName`, `customerPhone` ngay sau `creatorUsernameSnapshot` và bỏ `paymentDueDate`. Có thể truyền `null` độc lập cho từng trường. Tên tối đa 100 ký tự. Số điện thoại gồm 10–11 chữ số bắt đầu bằng `0`. Bổ sung ô nhập khi triển khai checkout. Khi quét mã ở §9.1, giữ các trường tên và số điện thoại theo Q1.

### 4.1. CSDL & dữ liệu mẫu (2 tệp)

- [x] [database.sql](database.sql):
  - L65: sửa `chk_account_role_name` thành `CHECK (role_name IN ('MANAGER', 'STAFF'))`.
  - L203: xóa cột `payment_due_date DATE NULL`.
  - L208–214: thu gọn `chk_orders_payment_method_type` còn `('CASH', 'CREDIT_CARD', 'BANK_TRANSFER_QR')`.
  - L215: thu gọn `chk_orders_payment_status` còn `('PAID', 'FAILED')`.
  - L221: xóa ràng buộc `chk_orders_payment_due_date`.
  - *(Nếu Q1 chọn Phương án B: thêm `customer_name VARCHAR(100) NULL` và `customer_phone VARCHAR(15) NULL` vào `ORDERS`.)*
- [x] [seed-data.sql](seed-data.sql):
  - L34–35: xóa mô tả mật khẩu mẫu `customer1`, `customer2` ở header comment.
  - L77–83: xóa 2 lệnh `INSERT INTO tmp_bonsaicare_seed_users` cho `customer1`, `customer2`.
  - L105–113: xóa 2 lệnh `INSERT INTO user_account` cho `customer1`, `customer2`.
  - L136–142: xóa 2 lệnh `INSERT INTO user_account_roles` gán `CUSTOMER`.

### 4.2. Mã nguồn Java (`src/main/java` — 10 tệp)

- [x] [DataInitializer.java](src/main/java/com/oosd/bonsaicare/config/DataInitializer.java):
  - Cập nhật Javadoc L43 (bỏ `D14, D16`, thêm `D18`) và xóa L55–56.
  - Xóa `ENV_CUSTOMER1_PASSWORD` (L88–89) và `ENV_CUSTOMER2_PASSWORD` (L91–92).
  - Xóa 2 phần tử `customer1`, `customer2` trong `ACCOUNT_SEEDS` (L143–158) → còn **4 tài khoản nội bộ**.
- [x] [SecurityConfig.java](src/main/java/com/oosd/bonsaicare/config/SecurityConfig.java):
  - L32: đổi `.requestMatchers("/orders/**").hasAnyRole("MANAGER", "STAFF", "CUSTOMER")` → `.hasAnyRole("MANAGER", "STAFF")`.
- [x] [LayoutModelInterceptor.java](src/main/java/com/oosd/bonsaicare/config/LayoutModelInterceptor.java):
  - Xóa `AUTHORITY_CUSTOMER` (L35), biến `isCustomer` (L78) và nhánh `if (isCustomer) { return "Khách hàng"; }` (L89–91).
- [x] [PaymentMethodType.java](src/main/java/com/oosd/bonsaicare/model/PaymentMethodType.java):
  - Xóa `COD` (L9) và `PAY_LATER` (L12); sửa Javadoc bỏ *"mua trực tuyến"*.
- [x] [PaymentStatus.java](src/main/java/com/oosd/bonsaicare/model/PaymentStatus.java):
  - Xóa `PENDING_COD` (L9) và `DEFERRED` (L10) → chỉ còn `PAID`, `FAILED`.
- [x] [BonsaiOrder.java](src/main/java/com/oosd/bonsaicare/model/BonsaiOrder.java):
  - Xóa `import java.time.LocalDate;` (L3), trường `paymentDueDate` (L55–56), tham số constructor `LocalDate paymentDueDate` (L96), kiểm tra `PAY_LATER` (L112–114), phép gán `this.paymentDueDate = paymentDueDate;` (L124) và `getPaymentDueDate()` (L192–194).
  - **Giữ nguyên** override `getTotal()` (L148–154, bản sửa `VND/EUR` từ commit `808d8b8`).
  - *(Nếu Q1 chọn Phương án B: thêm `customerName`, `customerPhone` kèm kiểm tra độ dài/SĐT optional.)*
- [x] [OrderController.java](src/main/java/com/oosd/bonsaicare/controller/OrderController.java):
  - L32: đổi `@PreAuthorize("hasAnyRole('MANAGER','STAFF','CUSTOMER')")` → `@PreAuthorize("hasAnyRole('MANAGER','STAFF')")`.
- [x] [OrderDetailView.java](src/main/java/com/oosd/bonsaicare/dto/OrderDetailView.java):
  - Xóa `import java.time.LocalDate;` (L3) và trường `LocalDate paymentDueDate` (L33).
- [x] [OrderQueryService.java](src/main/java/com/oosd/bonsaicare/service/OrderQueryService.java):
  - Xóa `ROLE_CUSTOMER` (L50).
  - Cập nhật Javadoc L70–73 (`A-07`, `D18`).
  - L105–107: rút `canReturnToCart` thành `status == OrderStatus.CANCELED && isOwner && currentUser.hasRole(ROLE_STAFF)`.
  - L125: bỏ đối số `order.getPaymentDueDate()` khi dựng `OrderDetailView`.
  - L218 & L228–230: xóa `hasCustomer` và nhánh trả `"Khách hàng"` trong `resolveCreatorRoleLabel`.
  - L240–242: xóa nhánh `COD` / `PAY_LATER` trong `inferRoleFromPaymentMethod` (chỉ giữ `CASH` → `"Nhân viên"`).
- [x] [OrderPaymentSnapshotFormatter.java](src/main/java/com/oosd/bonsaicare/service/OrderPaymentSnapshotFormatter.java):
  - Cập nhật Javadoc L22 (03 phương thức tại quầy).
  - Xóa nhánh `COD`, `PAY_LATER` trong `paymentMethodLabel` (L40, L43) và `formatPaymentRows` (L68, L71).
  - Xóa nhánh `PENDING_COD`, `DEFERRED` trong `paymentStatusLabel` (L50, L51).
  - Xóa các helper không còn dùng: `appendCodRows` (L95–108), `appendPayLaterRows` (L150–168), `formatTerm` (L250–255), `maskPhone` (L265–280), `joinWithDot` (L308–316).
  - Dọn `import java.time.LocalDate;`, `import java.time.format.DateTimeFormatter;` và hằng `DATE_FORMAT` (L4, L5, L27).

### 4.3. Giao diện Thymeleaf (`src/main/resources/templates` — 4 tệp)

- [x] [fragments/layout.html](src/main/resources/templates/fragments/layout.html):
  - L58: đổi `hasAnyRole('MANAGER','STAFF','CUSTOMER')` → `hasAnyRole('MANAGER','STAFF')` (**giữ nguyên** `th:if="${orderListAvailable != false}"`).
  - L70–74: xóa `<li class="nav-item" sec:authorize="hasRole('CUSTOMER') and !hasRole('STAFF')">` (`Danh mục`).
  - L81–82: xóa nút `Đăng ký` (`th:href="@{/register}"`).
  - L88 & L101: đổi `hasAnyRole('STAFF','CUSTOMER')` → `hasRole('STAFF')` (**giữ nguyên** `th:if="${cartAvailable != false}"`).
- [x] [index.html](src/main/resources/templates/index.html):
  - L25: xóa nút `Tạo tài khoản` (`th:href="@{/register}"`).
  - L118 & L122: xóa tiêu đề/mô tả riêng cho `CUSTOMER`.
  - L205–233: xóa 2 lối tắt `Danh mục sản phẩm` và `Giỏ hàng của tôi` của `CUSTOMER`.
  - L246: xóa dòng mô tả `Đơn hàng` của `CUSTOMER`.
- [x] [auth/login.html](src/main/resources/templates/auth/login.html):
  - L101–107: xóa banner `th:if="${param.registered}"`.
  - L155–158: xóa đoạn `<p>Chưa có tài khoản? <a th:href="@{/register}">Đăng ký ngay</a></p>`.
- [x] [order/detail.html](src/main/resources/templates/order/detail.html):
  - Đổi 3 chuỗi placeholder tĩnh: L73 (`customer1 · Khách hàng` → `staff1 · Nhân viên`), L130 (`Thanh toán khi nhận hàng` → `Tiền mặt tại quầy`), L134 (`Chờ thu hộ` → `Đã thanh toán`).

---

## 5. Giai đoạn 2 — Cập nhật Bộ kiểm thử tự động `src/test` (12 tệp)

> Đã cập nhật 12 tệp qua các commit `d39fd39`, `c065342`, `8f22a7f`, `3ba74fe`, `86015f8` và `7b040d8`. Cả 157 kiểm thử Surefire và 57 kiểm thử Failsafe đều đạt. Đã đóng gói JAR thành công. Các tham chiếu `/register` còn lại trong kiểm thử dùng để xác nhận giao diện không hiển thị liên kết đăng ký.

- [x] [DataInitializerTest.java](src/test/java/com/oosd/bonsaicare/config/DataInitializerTest.java) (22 dòng khớp): bỏ 2 biến env `customer1`/`customer2`, đổi assert 6 → **4** tài khoản (`manager`, `staff1`, `staff2`, `owner`), chuyển kịch bản bỏ qua do trùng email (khi tài khoản bị đổi username) sang `staff2@bonsaicare.local`.
- [x] [DataInitializerIntegrationTest.java](src/test/java/com/oosd/bonsaicare/config/DataInitializerIntegrationTest.java) (22 dòng khớp): tương tự, đổi assert 6 → **4** tài khoản, bỏ `ENV_CUSTOMER*`, chuyển kịch bản rename/trùng email sang `staff2`.
- [x] [MasterLayoutWebTests.java](src/test/java/com/oosd/bonsaicare/config/MasterLayoutWebTests.java) (5 dòng khớp): bỏ assert `href="/register"`, đổi thành assert trang chủ ẩn danh **không chứa** `/register`, xóa test `customerSeesShoppingNavbarAndSalespointCartBadgeCount`.
- [x] [InventoryQueryWebTests.java](src/test/java/com/oosd/bonsaicare/controller/InventoryQueryWebTests.java) (2 dòng khớp): xóa test `tcInv06CustomerCannotAccessAnyInventoryRoute` (giữ nguyên kiểm thử chặn `STAFF`).
- [x] [InventoryRestockIntegrationTest.java](src/test/java/com/oosd/bonsaicare/controller/InventoryRestockIntegrationTest.java) (2 dòng khớp): xóa test `tcInv06CustomerCannotGetOrPostRestock` (giữ nguyên kiểm thử chặn `STAFF`).
- [x] [ProductFormWebTests.java](src/test/java/com/oosd/bonsaicare/controller/ProductFormWebTests.java) (3 dòng khớp): đổi fixture `UserAccount` tạo đơn sang `Role.of("STAFF")`, bỏ test `customerGets403OnAllCreateAndEditProductRoutes`, cập nhật lời gọi `new BonsaiOrder(...)` bỏ `paymentDueDate`.
- [x] [ProductManagementIntegrationTest.java](src/test/java/com/oosd/bonsaicare/controller/ProductManagementIntegrationTest.java) (7 dòng khớp): đổi fixture `UserAccount` sang `Role.of("STAFF")`, bỏ/cập nhật `tcPrd12_customerForbiddenOnAllProductsRoutes` (giữ kiểm thử chặn `STAFF`), bỏ tham số `paymentDueDate` ở `new BonsaiOrder(...)`.
- [x] [VoucherManagementIntegrationTest.java](src/test/java/com/oosd/bonsaicare/controller/VoucherManagementIntegrationTest.java) (6 dòng khớp): đổi fixture `UserAccount` sang `Role.of("STAFF")`, xóa `tcVch10CustomerReceives403OnAllSevenVoucherEndpointsAndInvalidSubroutes` (giữ kiểm thử chặn `STAFF`), bỏ tham số `paymentDueDate` ở `new BonsaiOrder(...)`.
- [x] [OrmMappingIntegrationTest.java](src/test/java/com/oosd/bonsaicare/repository/OrmMappingIntegrationTest.java) (1 dòng khớp): đổi `Role.of("CUSTOMER")` → `Role.of("STAFF")` và bỏ `paymentDueDate` khi tạo `BonsaiOrder`.
- [x] [ProductServiceIntegrationTest.java](src/test/java/com/oosd/bonsaicare/service/ProductServiceIntegrationTest.java) (3 dòng khớp): đổi `Role.of("CUSTOMER")` → `Role.of("STAFF")`, xóa `customerCannotCreateOrUpdateProducts` (giữ kiểm thử chặn `STAFF`).
- [x] [OrderDetailIntegrationTest.java](src/test/java/com/oosd/bonsaicare/controller/OrderDetailIntegrationTest.java) (**37 dòng khớp**):
  - Bỏ tham số `LocalDate paymentDueDate` khỏi helper tạo đơn.
  - Xóa `tcOrd03AndTcCus04CustomerCannotViewOtherCustomerOrStaffOrder`, `tcOrd04ManagerStaffViewsCustomerPayLaterOrder`, `customerOwnCanceledOrderShowsCancelReasonAndOnlyWorkingReturnLinks` và các kịch bản `COD`/`PAY_LATER`/`PENDING_COD`/`DEFERRED`.
  - Cập nhật `tcOrd03StaffCannotViewOtherStaffOrCustomerOrder` → chỉ kiểm thử `staff1` bị `403` khi mở đơn của `staff2` (và kiểm thử `staff1` không rò dữ liệu).
  - Cập nhật `tcOrd04ManagerViewsStaffCashAndCustomerCreditCardOrdersReadOnly` → `MANAGER` xem đơn `CASH` của `staff1` và đơn `CREDIT_CARD`/`BANK_TRANSFER_QR` của `staff2`.
  - **Bảo toàn độ phủ:** chuyển các assertion `TC-ORD-06` (sản phẩm ngừng bán), `TC-ORD-07` (voucher thay đổi), đơn hủy `CANCELED` (`canReturnToCart`) sang đơn của `staff1` với `CASH`/`CREDIT_CARD`/`BANK_TRANSFER_QR`.
- [x] [OrderQueryDetailUnitTest.java](src/test/java/com/oosd/bonsaicare/service/OrderQueryDetailUnitTest.java) (**39 dòng khớp**):
  - Bỏ `paymentDueDate` khỏi helper `sampleOrder`.
  - Xóa các ca `COD`/`maskPhone` và `PAY_LATER`/`DEFERRED`; chuyển ca từ chối đơn người khác sang `staff1` vs `staff2` (+ null user).
  - Giữ & chuyển các kiểm thử `CASH` (tiền khách đưa/tiền thối), `CREDIT_CARD` (che số thẻ PCI, bỏ CVV), `BANK_TRANSFER_QR`, đơn hủy `CANCELED` (`canReturnToCart = true` cho chủ đơn `STAFF`, `false` cho `MANAGER` không phải chủ đơn hoặc đơn `COMPLETED`) sang `staff1`/`staff2`.

**Kiểm tra ngay sau Giai đoạn 2** *(khớp `.github/workflows/ci.yml`)*:
```powershell
.\mvnw.cmd -B test
.\mvnw.cmd -B test-compile failsafe:integration-test failsafe:verify
```

---

## 6. Giai đoạn 3 — Sơ đồ UML (`docs/uml/`) & Xuất lại PNG/SVG

> PlantUML 1.2024.3 đã kiểm tra và xuất đủ 29 cặp PNG/SVG (14 độc lập, 15 nhúng). Đã kiểm tra 300 liên kết UML, đồng bộ tham chiếu hình trong SRS, SDD, T08 và cập nhật phần đếm UML của chỉ mục. `build` và `check` đều đạt. Phần đặc tả và thuyết minh còn lại thuộc giai đoạn 4.

### 6.1. Đã sửa 10 / 14 tệp `.puml` độc lập

- [x] [docs/uml/architecture/context.puml](docs/uml/architecture/context.puml) — bỏ actor `Customer`, đổi `Visitor` thành chỉ `Sign in`, bỏ `COD`/`pay later`.
- [x] [docs/uml/architecture/subsystem.puml](docs/uml/architecture/subsystem.puml) — bỏ `AccountService` ở thành phần `Accounts and access`.
- [x] [docs/uml/architecture/erd.puml](docs/uml/architecture/erd.puml) — xóa dòng `payment_due_date : Date` (L106) trong `ORDERS`. *(Nếu Q1 chọn B: thêm `customer_name`, `customer_phone`.)*
- [x] [docs/uml/architecture/class.puml](docs/uml/architecture/class.puml) — bỏ `AuthController.register`, `AccountService`, `CodPaymentStrategy`, `PayLaterPaymentStrategy`, `MAX_PAY_LATER_LIMIT`, `PaymentProcessor.allowedMethodsFor`.
- [x] [docs/uml/entity_class_diagram.puml](docs/uml/entity_class_diagram.puml) — bỏ `paymentDueDate`, `COD`, `PAY_LATER`, `PENDING_COD`, `DEFERRED`.
- [x] [docs/uml/srs/use-case.puml](docs/uml/srs/use-case.puml) — bỏ actor `Customer`, `UC-AUT-02`, đổi `5 strategies` → `3 strategies`.
- [x] [docs/uml/srs/checkout.puml](docs/uml/srs/checkout.puml) — đổi sang `Sales Staff`, bỏ `PENDING_COD`/`DEFERRED`.
- [x] [docs/uml/srs/design.puml](docs/uml/srs/design.puml) — bỏ `CodPaymentStrategy`, `PayLaterPaymentStrategy`.
- [x] [docs/uml/srs/order-state.puml](docs/uml/srs/order-state.puml) — đổi `PAID / PENDING_COD / DEFERRED` → `PAID`.
- [x] [docs/uml/srs/requirements-class.puml](docs/uml/srs/requirements-class.puml) — Hình 2 bỏ `Payment.dueDate`, bổ sung `Order.customerName` và `Order.customerPhone` với bội số `[0..1]`.
- *Giữ nguyên:* `deployment.puml`, `srs/domain.puml`, `srs/pricing.puml`, `srs/restock.puml`.

### 6.2. Đã sửa 11 và xóa 1 trong 16 sơ đồ PlantUML nhúng trong `T04`–`T07`

- [x] [T04](docs/uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md):
  - `t04_01` (`System Use Case Diagram`): bỏ actor `Customer` và use case `UC-AUT-02`.
  - `t04_02` (`Analysis Class Diagram`): bỏ `COD`, `PAY_LATER`, `PENDING_COD`, `DEFERRED`, `paymentDueDate`.
  - `t04_05` (`Sequence Diagram 4`): chỉ còn actor `SalesStaff`.
  - *(Giữ sạch `t04_03`, `t04_04`.)*
- [x] [T05](docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md):
  - `t05_02` (`Sales Checkout`): bỏ nhánh `Customer` / `allowedMethodsFor`.
  - `t05_04` (`Strategy Pattern`): rút từ **5 → 3** concrete strategies (`Cash`, `CreditCard`, `BankTransferQr`), bỏ `allowedMethodsFor`.
  - *(Mã PlantUML của `t05_01` State Machine và `t05_03` Decorator sạch; chỉ cập nhật thuyết minh của `t05_01` ở L87.)*
- [x] [T06](docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md):
  - `t06_01` (`Component Diagram`): bỏ `AccountService`, `/register`, `Customer`, 2 strategy bỏ đi.
  - `t06_02` (`UC-AUT-01a`): bỏ nhánh redirect `CUSTOMER`.
  - `t06_03` (`UC-AUT-01b`): bỏ `CUSTOMER` trong ví dụ phân quyền.
  - **XÓA HẲN `t06_04` (`UC-AUT-02 Customer Account Registration Flow`).**
  - `t06_05` (`UC-ORD-01`) → sửa bỏ `CUSTOMER` và **đổi số thành `t06_04` (Hình 13)** khi xuất lại ảnh.
- [x] [T07](docs/uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md):
  - `t07_01` (`Master Design Class Diagram`) và `t07_02` (`Zoom View`): bỏ `AccountService`, `CustomerRegistrationRequest`, `DuplicateUsernameException`, `DuplicateEmailException`, `CodPaymentStrategy`, `PayLaterPaymentStrategy`, `paymentDueDate`, `allowedMethodsFor`, `COD`/`PAY_LATER`/`PENDING_COD`/`DEFERRED`.

### 6.3. Xuất lại ảnh PNG/SVG & dọn ảnh mồ côi

> Đã dùng `plantuml.jar` có sẵn trong tiện ích `jebbs.plantuml-2.18.1` theo hướng dẫn tại T08 §4. Hai ảnh cũ `t06_05` đã được chuyển khỏi `docs/uml/images/` sang thư mục dự phòng cục bộ `target/plantuml-phase3/previous/`.

- [x] Chạy script PowerShell tại `T08 §4` (`#export-uml`) để `-checkonly`, `-tsvg`, `-tpng` toàn bộ `.puml` (rời + nhúng `T04`–`T07`).
- [x] **Dọn hai ảnh mồ côi** sau khi xóa `UC-AUT-02` và dồn `t06_05` → `t06_04`. Lệnh dưới đây chỉ cần thiết nếu còn ảnh cũ.
  ```powershell
  Remove-Item -LiteralPath "docs\uml\images\t06_05.png", "docs\uml\images\t06_05.svg" -Force
  ```

---

## 7. Giai đoạn 4 — Đồng bộ Tài liệu Đặc tả, Thiết kế & Hướng dẫn (18 tệp `.md`)

Thực hiện theo đúng thứ tự Nguồn chuẩn trong `AGENTS.md`:

1. [x] [docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md](docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md):
   - Thêm mục **`#### D18 — ...`** trong `§2.3` (ghi nhận hủy `D14`–`D16`, thu gọn `D17` về POS 2 vai trò + 3 PT thanh toán + 4 tài khoản mẫu; đánh dấu `D14`–`D17` là *lịch sử — đã thay thế bởi `D18`* tương tự cách `D15` đang ghi chú).
   - Cập nhật `§3` Ma trận truy vết (`FR-01/02/07/09/12`, bỏ dòng `D16` & `TC-REG`/`TC-CUS`).
   - Cập nhật `§4` bảng sơ đồ từ **16 → 15** (xóa dòng `13` `UC-AUT-02`, dồn `14–16` → `13–15`).
   - Cập nhật `§5` câu hỏi bảo vệ: `Q1`, `Q2`, `Q3`, `Q6`, `Q8`, `Q10`, `Q11`, `Q12`, `Q13`.
2. [x] [docs/SDD_BonsaiCare.md](docs/SDD_BonsaiCare.md):
   - Thu gọn **7 Service → 6 Service** (bỏ `AccountService`), bỏ `CustomerRegistrationRequest`, `DuplicateUsernameException`, `DuplicateEmailException`.
   - `§4.2.4` Strategy Pattern: **5 → 3** phương thức tại quầy, bỏ `allowedMethodsFor` tách kênh, cập nhật bảng concrete strategies.
   - `§5.1` HTTP MVC: xóa `GET /register` & `POST /register`; cập nhật quyền route `/catalog`, `/cart/**`, `/sales/checkout` (`STAFF`), `/orders/**` (`MANAGER`, `STAFF`); bỏ `CustomerRegistrationRequest` và các trường `COD`/`PAY_LATER` khỏi `PaymentRequest`.
   - `§5.2` UI/UX: cập nhật bảng 11 section ↔ 25 thư mục (nếu Q2 chọn Mức 1) và bỏ slot `CUSTOMER` / `Payment Channel Slot` tách kênh. *(Đang ở trạng thái chuyển tiếp chờ gỡ trên Figma Mức 2 ở Giai đoạn 5.)*
   - `§6.1` Bảo mật: bỏ đoạn `§6.1.3` chống leo thang đăng ký `D16` (giữ `BR-09` 3 lớp, BCrypt, CSRF, PCI hygiene, env seed).
   - `§7.1.B` `GAP-01..09`: thu gọn `GAP-01`, `GAP-03`, `GAP-05`, `GAP-07`, `GAP-08`.
   - `§7.2` `ADR-01..09`: cập nhật `ADR-01`, `ADR-02`, `ADR-06`; chuyển đổi `ADR-03` theo Q3 (không mở tự đăng ký công khai).
   - Đánh lại số `Hình 13..15` khớp `T08`/`SRS`.
3. [x] [docs/SRS_BonsaiCare.md](docs/SRS_BonsaiCare.md):
   - Bỏ `ACT-03` ở `§2.1`, sửa `A-07`, `A-08`, `A-09` ở `§2.3`.
   - Cập nhật `FR-01` (bỏ đăng ký khách), `FR-02`, `FR-03`, `FR-07`, `FR-09` (3 PT tại quầy), `FR-12` (bỏ `CUSTOMER`).
   - **Xóa hẳn mục `7.2. UC-AUT-02`** → dồn số `7.3..7.8` thành `7.2..7.7` (tổng **07 UC**).
   - Cập nhật `UC-SAL-01`, `UC-ORD-01`, `§8.3.4` (Strategy 3 PT), `§8.4`–`§8.5` (xóa `#fig-13` đăng ký, dồn `#fig-14..16` → `#fig-13..15`).
4. [x] Bộ `T00`–`T03`:
   - [T00_boi_canh_va_pham_vi.md](docs/requirements/T00_boi_canh_va_pham_vi.md): bỏ `ACT-03`, sửa `A-07`–`A-09`, bảng phạm vi/ngoài phạm vi.
   - [T01_phan_tich_yeu_cau_va_use_case_san_pham.md](docs/requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md): bỏ `CUSTOMER` khỏi `FR-03`, `UC-PRD-02`.
   - [T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md](docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md): cập nhật `FR-07`–`FR-11`, `EX-05.B`, `PAY-BR01..06` (3 PT tại quầy), `UC-SAL-01`; xóa `TC-CUS-01..03` và `TC-PAY-01/02/06/10` (xử lý số hiệu theo Q3); cập nhật câu chữ `TC-SAL-07`, `TC-PAY-03/04/05/07/08/09`.
   - [T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md](docs/requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md): cập nhật `§2.2` (4 tài khoản mẫu, bỏ tự đăng ký), `§3.1` (`FR-01`), `§3.3` (`FR-12`), `§4.1` (ma trận `BR-09` còn 2 vai trò), xóa `§6.2 UC-AUT-02`, xóa `TC-REG-01..06` và `TC-CUS-04..05`, cập nhật `TC-ORD-01..04/08`.
5. [x] Văn bản thuyết minh trong 4 tệp UML (`T04`, `T05`, `T06`, `T07`) — đồng bộ toàn bộ đoạn mô tả, bảng và `t06_04` / `t06_05` sau khi đã sửa mã PlantUML ở Giai đoạn 3.
6. [x] [docs/project/ke_hoach_giai_doan_dau.md](docs/project/ke_hoach_giai_doan_dau.md) — bỏ `ACT-03` / khách hàng ở các dòng tham chiếu (L101–102, L146–147, L171–173, L180, L248).
7. [x] 4 tệp `README` con:
   - [docs/README.md](docs/README.md)
   - [docs/uml/README.md](docs/uml/README.md) (16 → 15 hình, xóa dòng `t06_04` đăng ký, dồn `t06_05` → `t06_04`)
   - [docs/uml/architecture/README.md](docs/uml/architecture/README.md) (4 tác nhân → 3 tác nhân gồm Visitor/Manager/Staff, 5 PT → 3 PT)
   - [docs/design/README.md](docs/design/README.md) (ghi chú chuyển tiếp Mức 2 chờ Giai đoạn 5 theo Q2)
8. [x] [README.md](README.md) và [AGENTS.md](AGENTS.md) — cập nhật bất biến phân quyền & kênh (`D1`, `D18`, `A-07`: bỏ `CUSTOMER`, `/register`, `COD`, `PAY_LATER`, `D15–D17` → `D18`, cập nhật số lượng tệp/sơ đồ nếu thay đổi).

---

## 8. Giai đoạn 5 — Xử lý `docs/design/` & Cập nhật Chỉ mục `docs/index/`

### 8.1. `docs/design/` (theo Q2)

- [ ] **Nếu Q2 = Mức 1:** xóa 6 thư mục PNG thuần khách (**28 PNG**, còn lại **25 thư mục / 81 PNG**):
  ```powershell
  $dirs = @(
    "docs\design\03-dang-ky",
    "docs\design\04-danh-muc-san-pham",
    "docs\design\05-chi-tiet-san-pham",
    "docs\design\06-gio-hang-khach-hang",
    "docs\design\10-don-hang-cua-toi",
    "docs\design\11-chi-tiet-don-khach-hang"
  )
  foreach ($d in $dirs) {
    if (Test-Path -LiteralPath $d) { Remove-Item -LiteralPath $d -Recurse -Force }
  }
  ```
- [ ] **Nếu Q2 = Mức 2 (phối hợp — đang thực hiện):**
  - [x] Đã xóa 6 thư mục PNG thuần khách (28 PNG) + 6 ảnh đăng ký/khách cũ lẻ (còn **25 thư mục / 75 PNG**).
  - [x] Đã cập nhật `docs/design/desktop.js` (09 section / 81 khung theo `D18` + `Q1 = B`, `flowStartingPoints` bỏ `catalog`), `docs/design/anh.html` (khớp 25 thư mục / 75 PNG), `docs/design/README.md`, `SDD §5.2`, `docs/README.md`, `AGENTS.md`.
  - [ ] Chạy lại plugin `docs/design/manifest.json` trên Figma Desktop (trang trống) để lưu đè `docs/design/BonsaiCare.fig` và xuất lại PNG mới + cập nhật `anh.html`.

### 8.2. Cập nhật [docs/index/docs-index.mjs](docs/index/docs-index.mjs)

Các vị trí đang hardcode cần sửa đồng bộ trước khi chạy `build` & `check`:
- [x] L25: tiêu đề `T08` (`D1-D17` → `D1-D18`).
- [x] L64–96 (`REQUIRED_UI_TEMPLATES`): đã xóa 6 key thư mục khách (còn 25 key).
- [x] L647 (`ucDetailMap`): xóa `'UC-AUT-02'`.
- [x] L770 (regex parse `D14..D18` trong `T08 §2.3`): đổi `/^(D1[4-7])\s*[—–-]\s*(.+)$/` → `/^(D1[4-8])\s*[—–-]\s*(.+)$/`.
- [x] L1041: tiêu đề `D1–D17` → `D1–D18`.
- [x] Các tiêu đề và mô tả chỉ mục tự tính số sơ đồ UML (14 độc lập + 15 nhúng) và số thư mục UI (25 thư mục).
- [x] L1094 (`tplByCtrl.AuthController`): xóa `auth/register`.
- [x] L1190, L1203, L1206: cập nhật nhãn `D1–D18`, `Simulated Payments (D18)`.
- [x] `cmdCheck`:
  - [x] `expectRange('ACT-', 1, 3)` → `expectRange('ACT-', 1, 2)`.
  - [x] `expectRange('D', 1, 17, 0)` → `expectRange('D', 1, 18, 0)`.
  - [x] `ucCount !== 8` → `ucCount !== 7`.
  - [x] `designScreens.length !== 31` → `designScreens.length !== 25`.
  - [x] `umlEntries.length !== 15`.
- [x] Chạy tái sinh & kiểm chứng:
  ```powershell
  node docs/index/docs-index.mjs build; node docs/index/docs-index.mjs check
  ```

---

## 9. Tiêu chí nghiệm thu (Verification Checklist) & Rủi ro cần tránh

### 9.1. Lệnh kiểm chứng cuối (PowerShell 5.1 — không dùng `&&`/`||`)

- [x] **Quét sạch tàn dư trong `src/`, `database.sql`, `seed-data.sql`** *(chỉ còn `application.yaml:23 bootstrap-mode: deferred`, `customerName`/`customerPhone` theo `Q1 = B`, và 3 assertion âm tính `not(containsString("/register"))` trong `MasterLayoutWebTests.java`)*:
  ```powershell
  $pat = 'CUSTOMER|customer1|customer2|khách hàng|khach hang|/register|param\.registered|PAY_LATER|PENDING_COD|DEFERRED|\bCOD\b|paymentDueDate|payment_due_date|UC-AUT-02|ACT-03'
  Get-ChildItem -Path src, database.sql, seed-data.sql -Recurse -File | Select-String -Pattern $pat
  ```
- [x] **Quét kiểm tra `docs/`** *(chỉ còn phép xuất hiện trong đoạn ghi lịch sử đã hủy ở `T08 §2.3` và `docs/archive/`)*:
  ```powershell
  $pat = 'CUSTOMER|customer1|customer2|/register|UC-AUT-02|ACT-03|PAY_LATER|PENDING_COD|DEFERRED|\bCOD\b|AccountService|CustomerRegistrationRequest|DuplicateEmailException|DuplicateUsernameException|CodPaymentStrategy|PayLaterPaymentStrategy|payment_due_date|paymentDueDate'
  Get-ChildItem -Path docs -Recurse -File | Where-Object { $_.Extension -in ".md",".puml" -and $_.FullName -notlike "*\docs\index\*" -and $_.FullName -notlike "*\docs\archive\*" } | Select-String -Pattern $pat | Group-Object Path | Select-Object Name, Count
  ```
- [x] **Build, Unit Test, Integration Test & Package** *(khớp `.github/workflows/ci.yml`)*:
  ```powershell
  .\mvnw.cmd -B test; if ($LASTEXITCODE -eq 0) { .\mvnw.cmd -B test-compile failsafe:integration-test failsafe:verify }; if ($LASTEXITCODE -eq 0) { .\mvnw.cmd -B package -DskipTests }
  ```
- [x] **Kiểm chứng chỉ mục tài liệu:**
  ```powershell
  node docs/index/docs-index.mjs build; node docs/index/docs-index.mjs check
  ```
  Kỳ vọng: `CHECK OK: ... 29` (14 standalone `.puml` + 15 inline UML), `13 tables`, `25 UI dirs`.
- [ ] **Kiểm tra thủ công nhanh trên `http://localhost:8080`:**
  - Trang chủ ẩn danh không còn nút *Tạo tài khoản* / *Đăng ký*.
  - `/login` không còn link *Đăng ký ngay* và không hiển thị banner đăng ký thành công.
  - Đăng nhập đủ 4 tài khoản mẫu (`manager`, `staff1`, `staff2`, `owner`).
  - Xem chi tiết đơn hàng của `staff1` / `manager` / `owner` hiển thị đúng (không lỗi `500`, không rò thông tin đơn người khác).
  - *Lưu ý nếu dùng H2 file cũ `./data/bonsaicare.mv.db`:* xóa DB cũ hoặc dọn dòng `customer1`/`customer2` khi kiểm thử lại seed 4 tài khoản.

### 9.2. Rủi ro & Bẫy dễ vấp (Pitfalls)

- **Quên sửa `docs/index/docs-index.mjs`:** lệnh `check` sẽ fail vì kiểm tra cứng `ACT-03`, `8 UC`, `15 inline UML`, `31 UI dirs`.
- **Đặt `plan_remove_customer.md` vào trong `docs/`:** `docs-index.mjs check` sẽ báo `Unindexed markdown file`. Giữ ở root repo và **nhớ xóa hoặc loại khỏi bản nộp `D03`** cuối kỳ (Mục 11 đề bài: *"không chứa các tệp không cần thiết"*).
- **Quên xóa 2 ảnh mồ côi `docs/uml/images/t06_05.png` & `.svg`:** sau khi xóa `UC-AUT-02` và dồn `t06_05` → `t06_04`, script xuất UML không tự xóa ảnh cũ.
- **Sửa nhầm `src/main/resources/application.yaml` L23 (`bootstrap-mode: deferred`):** đây là cấu hình Spring Data JPA Deferred Repository Bootstrap, **không liên quan** đến `PaymentStatus.DEFERRED`.
- **Làm hỏng override `BonsaiOrder.getTotal()` (commit `808d8b8`)** hoặc sót đối số `paymentDueDate` trong constructor `new BonsaiOrder(...)` ở các tệp test.
- **Xuất UML:** dùng `plantuml.jar` của tiện ích `jebbs.plantuml` hoặc cung cấp đường dẫn cho `$jar`. Chạy lại script T08 §4 sau mỗi lần sửa sơ đồ.
- **Xung đột Git với thành viên khác:** mở 1 PR riêng từ nhánh `feat/remove-customer-actor` vào `develop` và báo cả nhóm pull/rebase trước khi bắt đầu cài đặt `/catalog`, `/cart`, `/sales/checkout`, `/orders` (list).
