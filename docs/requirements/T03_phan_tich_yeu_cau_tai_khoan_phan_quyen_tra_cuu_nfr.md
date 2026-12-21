# [T03] Phân tích yêu cầu Tài khoản – Phân quyền – Tra cứu Đơn & Yêu cầu phi chức năng

## 1. Thông tin tài liệu & Phạm vi nhiệm vụ `T03`

### 1.1. Thông tin chung

| Hạng mục | Chi tiết |
| :--- | :--- |
| **Mã nhiệm vụ** | `T03` *(liên kết backlog: `TASK-4`)* |
| **Tên nhiệm vụ** | Phân tích yêu cầu Tài khoản – Phân quyền – Tra cứu Đơn & Yêu cầu phi chức năng |
| **Giai đoạn** | Giai đoạn 1 — Thu thập & Phân tích yêu cầu *(Bước 2, Mục 8.1 & Mục 13)* |
| **Đề tài** | Đề tài 25 — Quản lý cửa hàng sản phẩm chăm sóc cây cảnh (`OOSD-BonsaiCare`) |
| **Phụ trách** | Vương |
| **Task phụ thuộc đầu vào** | `T00` *(Bối cảnh cửa hàng sản phẩm chăm sóc cây cảnh, danh sách tác nhân, phạm vi bắt buộc, giả định `A-01`..`A-12` và chốt `EX-04`, `EX-05`)* |
| **Sản phẩm đầu ra** | Đặc tả `FR-01`, `FR-02`, `FR-12`; ma trận phân quyền đầy đủ `BR-09`; đặc tả đo lường cho 07 yêu cầu phi chức năng (`NFR-01`..`NFR-07`); 03 bảng đặc tả Use Case chi tiết (`UC-AUT-01`, `UC-AUT-02`, `UC-ORD-01`); ma trận truy vết kiểm thử (`TC-AUT-*`, `TC-REG-*`, `TC-ORD-*`, `TC-NFR-*`) |
| **Ngày lập** | 21/12/2026 |
| **Phiên bản** | 1.5 — Đồng bộ `D17`: khôi phục quyền bán tại quầy cho `STAFF` (và `MANAGER + STAFF`), `05` phương thức thanh toán mô phỏng tách kênh (thêm `CASH`), `STAFF` thuần & `CUSTOMER` chỉ xem đơn mình lập (`A-07`), `06` tài khoản hoạt động mẫu; chuẩn hóa `email` là duy nhất (`<<UK>>`, `DuplicateEmailException`) để đồng bộ với `erd.puml` và `SDD_BonsaiCare.md`. |
| **Tài liệu tham chiếu** | - [Đề án quản lý bán hàng Salespoint](../project/do_an_quan_ly_ban_hang_salespoint.md) *(Mục 4, 5.1, 5.4, 6, 7, 8.1, 10.2, 11, 12.2, 17, 18)*<br>- [Kế hoạch giai đoạn đầu](../project/ke_hoach_giai_doan_dau.md) *(Chi tiết `T03`, phụ thuộc `T04`–`T08`)*<br>- [T00 — TASK-1 Bối cảnh và phạm vi](./T00_boi_canh_va_pham_vi.md)<br>- [T01 Đặc tả Sản phẩm – Danh mục](./T01_phan_tich_yeu_cau_va_use_case_san_pham.md)<br>- [SecurityConfig.java](../../src/main/java/com/oosd/bonsaicare/config/SecurityConfig.java) *(hiện trạng cấu hình nền)*<br>- [WebMvcConfig.java](../../src/main/java/com/oosd/bonsaicare/config/WebMvcConfig.java)<br>- [pom.xml](../../pom.xml) *(Java 25, Spring Boot 4.2.0, Salespoint 11.0.0)*<br>- [application.yaml](../../src/main/resources/application.yaml) & [application-mysql.yaml](../../src/main/resources/application-mysql.yaml)<br>- [README.md](../../README.md) |

> **Lưu ý về trạng thái mã nguồn:** Tài liệu `T03` chỉ đặc tả yêu cầu phân tích và thiết kế mục tiêu cho giai đoạn cài đặt tiếp theo; không chỉnh sửa mã nguồn trong `src/` ở nhiệm vụ này. Các nhận định về hiện trạng được đối chiếu trực tiếp từ khung dự án hiện có (`SecurityConfig.java`, `WebMvcConfig.java`, `pom.xml`, `application*.yaml`, `templates/`, `BonsaicareApplicationTests.java`) và được tách bạch rõ ràng với **thiết kế mục tiêu**.

### 1.2. Phạm vi cụm Tài khoản – Phân quyền – Tra cứu Đơn – NFR & Ranh giới trách nhiệm

Cụm nghiệp vụ **`T03`** chịu trách nhiệm đảm bảo nền tảng bảo mật truy cập, phân định ranh giới quyền hạn phía máy chủ (`FR-01`, `FR-02`, `BR-09`), cung cấp chức năng tra cứu lịch sử và chi tiết đơn hàng đúng phạm vi vai trò (`FR-12`, `A-07`), đồng thời thiết lập các tiêu chí chất lượng phi chức năng đo lường được (`NFR-01`..`NFR-07`) áp dụng xuyên suốt toàn hệ thống **OOSD-BonsaiCare**.

Ranh giới phối hợp với hai cụm nghiệp vụ còn lại:

- **Với cụm Sản phẩm – Danh mục (`T01` — Dương):**
  - `T03` áp đặt cơ chế xác thực và kiểm tra vai trò `MANAGER` ở phía máy chủ (`BR-09`, `NFR-03`) lên toàn bộ các thao tác thêm, cập nhật, ngừng kinh doanh và mở bán lại sản phẩm của `FR-04` (`ProductController`).
  - `T03` quy định rõ phạm vi hiển thị danh mục khác nhau theo vai trò (`FR-03`, `EX-04`): `MANAGER` xem toàn bộ sản phẩm (`ACTIVE` và `INACTIVE`), trong khi `STAFF` hoặc `CUSTOMER` chỉ xem sản phẩm `ACTIVE` phục vụ bán hàng (`EX04-BR04`).
  - Khi tra cứu đơn hàng cũ tại `FR-12`, `T03` hiển thị dữ liệu lịch sử bất biến (`OrderItemSnapshot`) kể cả khi sản phẩm gốc trong `T01` đã bị đổi tên, đổi giá hoặc chuyển sang `INACTIVE` (`BR-08`), kèm nhãn nhận biết trạng thái ngừng kinh doanh hiện tại (nếu có).
- **Với cụm Tồn kho – Giỏ hàng – Bán hàng – Voucher (`T02` — Hùng):**
  - `T03` áp đặt kiểm tra vai trò `MANAGER` phía máy chủ cho các thao tác nhập thêm hàng và xem lịch sử phiếu nhập `StockReceipt` (`FR-06`, `InventoryController`), cũng như quản lý danh mục voucher CRUD và `OrderThresholdPolicy` (`EX-05`, `VoucherController`).
  - `T03` áp đặt kiểm tra vai trò **`STAFF` hoặc `CUSTOMER`** phía máy chủ cho các thao tác giỏ hàng, tính tiền, áp dụng mã voucher khi thanh toán và xác nhận giao dịch với **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (`FR-07`..`FR-11`, `EX-05`, **`CartController`** — đã gộp `POST /sales/checkout`, bỏ `SalesController` theo `D12`, `D17`). **Chỉ `MANAGER` thuần bị chặn `403 Forbidden`** (`D1`, `D17`).
  - `T03` chỉ đọc và trình bày lại dữ liệu đơn hàng do `T02` (`SalesService`) ghi nhận qua `OrderManagement<BonsaiOrder>`, bao gồm `orderCode` (`GUID`), `OrderItemSnapshot`, `OrderStatus` (`COMPLETED`, `CANCELED` kèm `cancelReason`), các dòng giảm giá âm `ChargeLine`, bản chụp voucher (`appliedVoucherCode`, `appliedVoucherSnapshot`, `appliedDiscountsSummary`) và bản chụp thanh toán (`paymentMethodType`, `paymentStatus`, `paymentReference`, `paymentDetailsSnapshot`, `paymentDueDate`). `T03` **không** định nghĩa lại quy tắc tính tiền, thanh toán, tồn kho hay chuyển trạng thái đơn (`BR-01`..`BR-08`, `BR-10`, `EX05-BR01`..`08`, `PAY-BR01`..`06`).
- **Ngoài phạm vi bắt buộc (`Mục 17`, `T00` Mục 3.4):**
  - Cho phép khách hàng tự đăng ký tài khoản `CUSTOMER` tại `/register` (`D16`, `UC-AUT-02`), nhưng **không** bổ sung màn hình quản trị tài khoản đầy đủ (`/users/**`: tạo/sửa/xóa/cấp vai trò người dùng qua giao diện web), **không** cho tự đăng ký vai trò nội bộ (`MANAGER`/`STAFF`), **không** xác thực email/OTP thật hay khôi phục mật khẩu qua email, **không** đăng nhập mạng xã hội (OAuth2) và **không** chỉnh sửa hồ sơ/đổi mật khẩu trên web.
  - Không tự ý đưa các mở rộng ngoài `EX-04`, `EX-05` vào phạm vi bắt buộc, đặc biệt: **không** làm lọc lịch sử đơn theo khoảng thời gian (`EX-01`), thống kê doanh thu (`EX-02`), cảnh báo tồn thấp (`EX-03`), quy trình hủy đơn hoàn kho trên UI (`EX-06`), in/xuất hóa đơn (`EX-07`) hay nhật ký kiểm toán quản lý tổng quát (`EX-08`).

---

## 2. Tác nhân, Vai trò, Chính sách tài khoản mẫu & Ánh xạ API Salespoint

### 2.1. Định nghĩa Tác nhân và Vai trò người dùng

Hệ thống có **03 tác nhân nghiệp vụ**. Salespoint ánh xạ `Role` sang authority của Spring Security qua `Role.toAuthority()` với tiền tố `ROLE_`. Bảng dưới đây phân biệt quyền của từng vai trò.

| Mã tác nhân | Tên tác nhân | Vai trò Salespoint | Authority Spring Security | Mục tiêu & Trách nhiệm chính | Giới hạn bắt buộc |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **`ACT-01`** | **Quản lý cửa hàng** | `Role.of("MANAGER")` | `ROLE_MANAGER` | Đăng nhập/đăng xuất; xem/tìm/lọc **toàn bộ** danh mục sản phẩm (`ACTIVE` & `INACTIVE`); thêm, cập nhật, ngừng kinh doanh và mở bán lại sản phẩm (`FR-04`); xem tồn kho & nhập thêm hàng kèm phiếu nhập `StockReceipt` (`FR-05`, `FR-06`); quản lý CRUD voucher khuyến mãi & `OrderThresholdPolicy` (`EX-05`); tra cứu **toàn bộ** lịch sử và chi tiết đơn hàng trong cửa hàng (`FR-12`). | Tài khoản **`MANAGER` thuần** **không** có quyền lập giỏ hàng, áp voucher thanh toán hay xác nhận mua hàng (`403 Forbidden` — `D1`, `D17`); muốn bán tại quầy phải được gán đồng thời `MANAGER + STAFF`. Không xóa cứng sản phẩm (`BR-PRD-04`). |
| **`ACT-02`** | **Nhân viên bán hàng** | `Role.of("STAFF")` | `ROLE_STAFF` | Đăng nhập/đăng xuất; xem/tìm/lọc sản phẩm **`Đang kinh doanh`** (`/catalog` — `FR-03`, `EX-04`) kèm tồn kho khả dụng; lập giỏ hàng, áp/gỡ voucher, chọn **03 phương thức tại quầy** (`CASH` tính tiền thối, `CREDIT_CARD`, `BANK_TRANSFER_QR`), xác nhận bán hàng tại quầy (`UC-SAL-01`); tra cứu lịch sử và chi tiết **chỉ các đơn do mình lập** (`A-07`, `FR-12`). | **Không** dùng `COD`/`PAY_LATER` (`400 InvalidPaymentException`); không thêm/sửa/ngừng kinh doanh sản phẩm; không nhập hàng/xem phiếu nhập; không quản lý voucher; không xem đơn do nhân viên/khách khác lập (`403 Forbidden` — `A-07`, `D17`). |
| **`ACT-03`** | **Khách hàng** | `Role.of("CUSTOMER")` | `ROLE_CUSTOMER` | Tự đăng ký tài khoản `CUSTOMER` tại `/register` (`UC-AUT-02`, `D16`), đăng nhập, tìm và lọc sản phẩm `ACTIVE`, xem tồn, thêm hàng, sửa số lượng, xóa dòng, áp hoặc gỡ voucher, chọn **04 phương thức tự mua** (`COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`), xác nhận mua hàng, tra cứu **chỉ đơn của mình** (`A-07`), đăng xuất. | Chỉ được tự đăng ký vai trò `CUSTOMER` (máy chủ chặn leo thang đặc quyền). **Không** dùng `CASH` (`400 InvalidPaymentException`). Không quản trị sản phẩm, kho, voucher hoặc chính sách giảm giá. Không truy cập đơn do người khác lập (`403 Forbidden`). |

> **Nguyên tắc phân tách nhiệm vụ (`T00` Bảng 2 & `D17`):** Trong mô hình phân quyền của BonsaiCare, `MANAGER` **không kế thừa** vai trò `STAFF` (*không* có quan hệ tổng quát hóa `MANAGER --|> STAFF` trong Use Case Diagram `T04`). `STAFF`, `MANAGER + STAFF` và `CUSTOMER` đều được lập giỏ hàng và thanh toán (`UC-SAL-01`) với **05 phương thức thanh toán mô phỏng tách chặt theo kênh**; riêng **`MANAGER` thuần** bị chặn `403` tại `/cart/**` và `POST /sales/checkout`.

**Các trường hợp không thao tác trực tiếp trên ứng dụng**
- Khách hàng phải đăng nhập với vai trò `CUSTOMER` để mua hàng (`D14`, `D15`); khách mới có thể tự đăng ký tại `/register` (`D16`).
- **Thành phần kỹ thuật nội bộ:** Salespoint Framework, Spring Security, cơ sở dữ liệu H2/MySQL và cụm thanh toán mô phỏng (**Strategy Pattern**, `BonsaiPaymentMethod`) là thành phần hệ thống, không mô hình hóa như người dùng nghiệp vụ.
- **Nhà cung cấp / Đơn vị vận chuyển:** Nằm ngoài phạm vi bắt buộc (Mục 17).

### 2.2. Chính sách tài khoản khởi tạo mẫu (`A-09`), tự đăng ký khách hàng (`D16`) & Bảo mật thông tin đăng nhập

1. **Không xây dựng màn hình quản trị tài khoản đầy đủ trong phạm vi bắt buộc:** Theo `T00` (`TASK-1` Mục 2) và `D1`, tài khoản nội bộ được chuẩn bị bằng cơ chế khởi tạo dữ liệu mẫu (`DataInitializer`) gọi Salespoint `UserAccountManagement`. Thư mục `src/main/resources/templates/user/` hiện chỉ chứa `.gitkeep` như chỗ giữ sẵn cho mở rộng sau này, **không** cam kết màn hình CRUD tài khoản/phân quyền `/users/**` trong bản nộp bắt buộc. Riêng khách hàng có thể tự tạo tài khoản `CUSTOMER` qua `/register` (`AccountService.registerCustomer(...)`, `D16`).
2. **Cơ chế khởi tạo an toàn và lũy đẳng (idempotent):**
   - Khi ứng dụng khởi động, `DataInitializer` (triển khai cơ chế khởi tạo dữ liệu của Salespoint / Spring Boot) gọi `AccountService` kiểm tra `userAccountManagement.findByUsername(...)` trước khi tạo mới, bảo đảm việc khởi động lại nhiều lần trên H2 file (`./data/bonsaicare`) hoặc MySQL không gây trùng lặp tài khoản hay ghi đè trạng thái đã thay đổi.
   - Khởi tạo chuẩn **06 tài khoản hoạt động mẫu** (`D2`, `D14`, `D15`, `D17` — phục vụ kiểm thử phân quyền `BR-09`, cô lập đơn hàng `A-07` và bán đồng thời `BR-06` cho cả cặp nhân viên lẫn cặp khách hàng, và tài khoản kiêm nhiệm; nhánh tài khoản bị vô hiệu hóa `enabled = false` kiểm thử bằng kiểm thử tự động):
     - `01` tài khoản quản lý thuần (`MANAGER`, trang đích `/products`).
     - **`02` tài khoản nhân viên (`staff1`, `staff2`, vai trò `STAFF`, trang đích `/catalog` — bán tại quầy với `CASH`/`CREDIT_CARD`/`BANK_TRANSFER_QR` và chỉ xem đơn mình lập)**.
     - `01` tài khoản quản lý kiêm nhân viên (`MANAGER` + `STAFF`, trang đích **`/`** — hiển thị lối tắt quản trị, danh mục, giỏ hàng bán tại quầy và lịch sử đơn toàn cửa hàng).
     - **`02` tài khoản khách hàng (`customer1`, `customer2`, vai trò `CUSTOMER`, trang đích `/catalog` — tự mua với `COD`/`CREDIT_CARD`/`BANK_TRANSFER_QR`/`PAY_LATER` và chỉ xem đơn mình lập)**. Ngoài 02 tài khoản mẫu này, khách mới có thể tự đăng ký tài khoản `CUSTOMER` trên giao diện `/register` (`D16`); các tài khoản tự đăng ký được lưu bền vững song song trong cùng bảng `UserAccount` và không bị mất khi khởi động lại.
3. **Tuân thủ quy định bảo mật Git (Đề bài Mục 11 & `NFR-02`):**
   - Tuyệt đối **không lưu mật khẩu thật, khóa bí mật hoặc dữ liệu cá nhân thật** vào kho mã nguồn Git.
   - Mật khẩu khởi tạo demo trong `DataInitializer` nên đọc từ biến môi trường / thuộc tính cấu hình ngoài (ví dụ nhóm biến `BONSAICARE_SEED_*_PASSWORD`) với giá trị giả lập chỉ dùng cho môi trường cục bộ/trình diễn nếu không cấu hình, được tài liệu hóa rõ ràng tại `D05` (`README.md`).
   - Toàn bộ mật khẩu khi lưu xuống CSDL đều được băm một chiều (BCrypt) thông qua `Password.UnencryptedPassword.of(...)` và `UserAccountManagement.create(...)` của Salespoint; không bao giờ lưu hoặc ghi log mật khẩu văn bản thuần.

### 2.3. Ánh xạ API Salespoint 11.0.0 và các lớp do nhóm thiết kế

Bảng dưới đây đối chiếu chính xác API đã xác minh từ tệp `salespoint-framework-11.0.0.jar` với các lớp do nhóm phát triển trong phạm vi `T03`:

| Nhóm chức năng | Thành phần Salespoint 11.0.0 (đã xác minh từ JAR) | API chính sử dụng | Lớp tùy chỉnh của nhóm tham gia |
| :--- | :--- | :--- | :--- |
| **Quản lý tài khoản** | `UserAccount`, `UserAccountManagement`, `Role`, `Password` | - `Role.of("MANAGER")`, `Role.of("STAFF")`, `Role.of("CUSTOMER")`, `getName()`, `toAuthority()` (package-private, tự thêm tiền tố `ROLE_`)<br>- `Password.UnencryptedPassword.of(String)` *(mã hóa sang `Password.EncryptedPassword` qua Spring Security `PasswordEncoder` / BCrypt)*<br>- `UserAccount`: `getId()`, `getUsername()`, `getFirstname()`, `getLastname()`, `getEmail()`, `getPassword()`, `isEnabled()`, `hasRole(Role)`, `getRoles()`, `add(Role)`, `remove(Role)`, `setFirstname(String)`, `setLastname(String)`, `setEmail(String)`, `setEnabled(boolean)`<br>- `UserAccountManagement`: `create(String, UnencryptedPassword, Role...)`, `create(String, UnencryptedPassword, String, Role...)` *(truyền `email` — `D16`)*, `get(UserAccountIdentifier)`, `save(UserAccount)`, `enable(...)`, `disable(...)`, `changePassword(...)`, `contains(...)`, `findAll()`, `findEnabled()`, `findDisabled()`, `findByUsername(String)`, `delete(UserAccount)` | `AccountService`, `DataInitializer`, `CustomerRegistrationRequest`, `DuplicateUsernameException`, `DuplicateEmailException` |
| **Xác thực & Phiên** | `AuthenticationManagement`, `@LoggedIn` (`LoggedInUserAccountArgumentResolver`), Spring Security (`UserDetailsService`, `SecurityFilterChain`) | - `AuthenticationManagement`: `getCurrentUser()`, `matches(UnencryptedPassword, EncryptedPassword)`, `updateAuthentication(UserAccount)`, `getCurrentlyLoggedInUserAccounts()`<br>- Tham số Controller `@LoggedIn Optional<UserAccount>` lấy tài khoản đang đăng nhập an toàn | `SecurityConfig`, `WebMvcConfig`, `AuthController`, `AccountService`, `GlobalExceptionHandler` |
| **Tra cứu đơn hàng** | `OrderManagement<BonsaiOrder>`, `Order`, `OrderStatus`, `ChargeLine`, `PaymentMethod`, `BusinessTime` | - `OrderManagement<BonsaiOrder>`: `get(OrderIdentifier)`, `findBy(UserAccount)`, `findBy(OrderStatus)`, `findAll(Pageable)`<br>- `Order`: `getUserAccountIdentifier()`, `getDateCreated()`, `getOrderStatus()`, `getPaymentMethod()`, `getOrderLines()`, `getChargeLines()`, `getTotal()`<br>- `OrderStatus`: `OPEN`, `PAID`, `COMPLETED`, `CANCELED`<br>- `ChargeLine`: `getPrice()`, `getDescription()`<br>- `PaymentMethod` (lớp trừu tượng, kế thừa bởi `BonsaiPaymentMethod`) | `OrderController`, `OrderQueryService`, `BonsaiOrder`, `BonsaiPaymentMethod`, `OrderItemSnapshot`, `GlobalExceptionHandler` |
| **Điểm bảo vệ liên phân hệ** | Spring Security URL rules & `@PreAuthorize` | Kiểm soát truy cập tại Controller/Service các phân hệ `T01`, `T02` | `ProductController`, `InventoryController`, `CartController` *(gộp checkout)*, `VoucherController` *(gồm `OrderThresholdPolicy`)* |

---

## 3. Đặc tả chi tiết Yêu cầu chức năng (`FR-01`, `FR-02`, `FR-12`)

### 3.1. `FR-01` — Đăng ký khách hàng, đăng nhập, đăng xuất, quản lý phiên, CSRF và giao diện theo vai trò

- **Mục đích:** Cho phép khách hàng mới tự đăng ký tài khoản `CUSTOMER` (`D16`), cho phép người dùng hợp lệ xác thực vào hệ thống, kết thúc phiên an toàn khi rời quầy, bảo vệ mọi yêu cầu thay đổi trạng thái khỏi tấn công CSRF và hiển thị menu/chức năng tương thích với vai trò được cấp.
- **Tác nhân sử dụng:** Khách hàng chưa có tài khoản (tự đăng ký tại `/register`), Quản lý cửa hàng (`ACT-01`), Nhân viên bán hàng (`ACT-02`), Khách hàng (`ACT-03`), người dùng chưa đăng nhập (chỉ truy cập trang chủ `/`, trang đăng nhập `/login` và trang đăng ký `/register`).
- **Yêu cầu chi tiết:**
  0. **Đăng ký tài khoản khách hàng (`GET /register`, `POST /register` — `D16`):**
     - Trang đăng ký (`templates/auth/register.html`) hiển thị công khai (`permitAll()`) cho người dùng chưa đăng nhập (`isAnonymous()`), gồm biểu mẫu `CustomerRegistrationRequest`:
       - `username`: bắt buộc, chuẩn hóa `trim().toLowerCase()`, dài **4–30 ký tự**, chỉ gồm `[a-z0-9_-]`, **duy nhất** toàn hệ thống (không phân biệt hoa thường). Kiểm tra trước qua `userAccountManagement.findByUsername(normalizedUsername)` và bắt cả `DataIntegrityViolationException` khi 2 yêu cầu trùng gửi đồng thời → ném `DuplicateUsernameException` (`HTTP 400`).
       - `fullName`: bắt buộc, dài **2–100 ký tự** (không chỉ khoảng trắng). Ánh xạ sang `UserAccount.setFirstname(...)` và `setLastname(...)` (tách từ cuối hoặc phần tên/họ đệm; nếu chỉ có 1 từ thì lưu vào `firstname`, `lastname = ""`).
       - `email`: bắt buộc, chuẩn hóa `trim().toLowerCase()`, đúng định dạng email (`@Email`), tối đa **150 ký tự**, **duy nhất** toàn hệ thống (không phân biệt hoa thường, khớp `USER_ACCOUNT.email <<UK>>`); kiểm tra tồn tại trước khi tạo và bắt `DataIntegrityViolationException` khi gửi đồng thời → ném `DuplicateEmailException` (`HTTP 400`); truyền trực tiếp vào `UserAccountManagement.create(normalizedUsername, Password.UnencryptedPassword.of(rawPassword), normalizedEmail, Role.of("CUSTOMER"))`.
       - `password`: bắt buộc, dài **8–64 ký tự**, không chứa khoảng trắng đầu/cuối hoặc toàn khoảng trắng; băm một chiều **BCrypt** qua Salespoint, tuyệt đối không lưu hoặc ghi log văn bản thuần.
       - `confirmPassword`: bắt buộc, phải khớp chính xác `password` (chỉ đối chiếu, không lưu).
     - **Chống leo thang đặc quyền:** `AccountService.registerCustomer(...)` luôn **gán cứng duy nhất `Role.of("CUSTOMER")`** và `enabled = true`, bỏ qua mọi tham số vai trò (`role`, `roles`, v.v.) nếu client cố tình chèn vào request. Không cho tự đăng ký `MANAGER` hoặc `STAFF`.
     - **Bảo vệ CSRF & chặn người đã đăng nhập:** `POST /register` bắt buộc token `_csrf` hợp lệ (thiếu/sai trả `403 Forbidden`). Người dùng đã đăng nhập (`MANAGER`, `STAFF`, `CUSTOMER`, `MANAGER + STAFF`) truy cập `GET`/`POST /register` được `AuthController` chuyển hướng `302` về trang đích theo vai trò (`/products`, `/catalog`, `/`).
     - **Phản hồi UX & PRG:** Khi lỗi kiểm tra định dạng, mật khẩu không khớp hoặc trùng `username` (`HTTP 400`), hiển thị lại `templates/auth/register.html` kèm thông báo lỗi tiếng Việt rõ từng trường, **giữ nguyên** `username`/`fullName`/`email` hợp lệ và **xóa trắng** 2 ô mật khẩu. Khi thành công, lưu bền vững vào CSDL và chuyển hướng **PRG `302 → /login?registered`** kèm banner *"Đăng ký tài khoản thành công, vui lòng đăng nhập."* trên `templates/auth/login.html`.
  1. **Đăng nhập (`GET /login`, `POST /login`):**
     - Trang đăng nhập (`templates/auth/login.html`) hiển thị biểu mẫu gồm `username` (tên đăng nhập) và `password` (mật khẩu), liên kết sang **Đăng ký tài khoản khách hàng** (`/register`), kèm vùng thông báo lỗi/trạng thái rõ ràng bằng tiếng Việt (`param.error`, `param.logout`; mục tiêu bổ sung thêm `param.registered`, `param.disabled` và `param.expired`).
     - Spring Security xử lý `POST /login` thông qua `UserDetailsService` do Salespoint cung cấp (truy vấn `UserAccountManagement`, đối chiếu mật khẩu đã băm BCrypt và kiểm tra `UserAccount.isEnabled()`).
     - Khi đăng nhập thất bại do sai tên đăng nhập hoặc mật khẩu: không tạo phiên xác thực, chuyển hướng về `/login?error` và hiển thị thông báo chung (*"Tên đăng nhập hoặc mật khẩu không chính xác"*), **không tiết lộ** liệu tên đăng nhập có tồn tại hay không.
     - Khi tài khoản tồn tại nhưng đã bị vô hiệu hóa (`isEnabled() == false`): thiết kế mục tiêu sử dụng `AuthenticationFailureHandler` tùy chỉnh để bắt `DisabledException`, từ chối đăng nhập và chuyển hướng về `/login?disabled` hiển thị thông báo rõ (*"Tài khoản đã bị vô hiệu hóa, vui lòng liên hệ quản lý cửa hàng"*). *(Ghi chú đánh đổi bảo mật: thông báo phân biệt trạng thái khóa chỉ áp dụng sau khi xác minh đúng thông tin đăng nhập; trường hợp sai mật khẩu / tài khoản không tồn tại vẫn dùng thông báo chung `/login?error` để tránh dò tên đăng nhập).*
     - Khi đăng nhập thành công: tái sinh mã định danh phiên (chống tấn công *session fixation* bằng `changeSessionId`) và điều hướng tới URL bảo vệ hợp lệ trước đó (`SavedRequest`) hoặc trang đích mặc định theo vai trò (**`MANAGER` → `/products`; `STAFF` hoặc `CUSTOMER` → `/catalog`; tài khoản kiêm `MANAGER` + `STAFF` → `/`** hiển thị đầy đủ lối tắt của cả hai nhóm — `D2`). *(Ghi chú: hiện trạng `SecurityConfig.java` đang điều hướng cố định về `/` bằng `defaultSuccessUrl("/", true)`; xem bảng đối chiếu ở Mục 3.2.2).*
     - Nếu người dùng **đã đăng nhập** mà truy cập lại `GET /login`, `AuthController` (mục tiêu) tự động chuyển hướng về trang đích theo vai trò để tránh lặp bước đăng nhập.
  2. **Đăng xuất (`POST /logout`):**
     - Chỉ chấp nhận phương thức **`POST /logout`** kèm token CSRF hợp lệ (tuyệt đối không dùng `GET /logout` để tránh tấn công đăng xuất cưỡng bức CSRF).
     - Khi đăng xuất: hủy `HttpSession` phía máy chủ, xóa `SecurityContext`, xóa cookie phiên (`JSESSIONID`) và chuyển hướng về **`/login?logout`** để tái sử dụng banner `${param.logout}` đã có sẵn trong `templates/auth/login.html` dòng 13 (*"Bạn đã đăng xuất thành công"*). *(Ghi chú: hiện trạng `SecurityConfig.java` dòng 36 đang đặt `.logoutSuccessUrl("/")` không kèm `?logout`, và `layout.html`/`index.html` không có `${param.logout}`; xem đối chiếu tại Mục 3.2.2).*
  3. **Quản lý phiên làm việc (Session Management):**
     - Sử dụng phiên máy chủ (`HttpSession`, cookie `JSESSIONID` đánh dấu `HttpOnly` để hạn chế truy cập qua JavaScript; khuyến nghị bật cờ `Secure` khi triển khai sau HTTPS).
     - Thiết lập thời gian hết hạn phiên không hoạt động (mục tiêu: `server.servlet.session.timeout: 30m`).
     - Khi phiên hết hạn hoặc không hợp lệ mà người dùng truy cập trang được bảo vệ hoặc gửi thao tác form: máy chủ từ chối xử lý và chuyển hướng về `/login?expired` (kèm thông báo *"Phiên làm việc đã hết hạn, vui lòng đăng nhập lại"*).
  4. **Bảo vệ chống giả mạo yêu cầu liên trang (CSRF):**
     - Bật CSRF mặc định của Spring Security (`Synchronizer Token Pattern`) trên **100%** yêu cầu thay đổi trạng thái (`POST`, `PUT`, `PATCH`, `DELETE`), bao gồm `/login`, `/logout`, quản lý sản phẩm, nhập kho, voucher, giỏ hàng và xác nhận bán hàng.
     - Toàn bộ biểu mẫu Thymeleaf sử dụng `th:action="@{...}"` để tự động chèn trường ẩn `_csrf`.
     - Ngoại lệ duy nhất là `/h2-console/**` trong profile phát triển cục bộ H2 (khi chạy profile `mysql`/sản xuất, `h2-console` phải tắt hoàn toàn).
     - Nếu request `POST`/`PUT`/`PATCH`/`DELETE` thiếu token hoặc token không hợp lệ: máy chủ trả **`403 Forbidden`**, không thực hiện thay đổi dữ liệu và hiển thị thông báo phiên bảo mật không hợp lệ (`templates/error/403.html`).
  5. **Giao diện thích ứng theo vai trò (Role-Aware UI):**
     - Tầng giao diện Thymeleaf sử dụng `thymeleaf-extras-springsecurity6` (`sec:authorize="isAnonymous()"`, `sec:authorize="isAuthenticated()"`, `sec:authorize="hasRole('MANAGER')"`, `sec:authorize="hasAnyRole('STAFF','CUSTOMER')"`) trong `fragments/layout.html` và các trang chức năng để chỉ hiển thị liên kết/nút phù hợp vai trò:
       - **Khách chưa đăng nhập:** Trang chủ, Đăng nhập, Đăng ký (`/register`).
       - **`MANAGER` (thuần):** Trang chủ, Quản lý sản phẩm (`/products`), Kho & Phiếu nhập (`/inventory`), Quản lý Voucher (`/vouchers`), Lịch sử đơn hàng (`/orders`), Đăng xuất *(hiển thị tên đăng nhập & nhãn vai trò)*.
       - **`STAFF` (thuần):** Trang chủ, Danh mục bán hàng (`/catalog` — có nút Thêm vào giỏ), Giỏ hàng (`/cart` — 03 phương thức tại quầy: `CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`), Đơn hàng của tôi (`/orders`), Đăng xuất *(không hiện mục quản trị)*.
       - **`CUSTOMER`:** Danh mục (`/catalog` — có nút Thêm vào giỏ), Giỏ hàng (`/cart` — 04 phương thức tự mua: `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`), Đơn hàng của tôi (`/orders`) và Đăng xuất. Không hiển thị liên kết quản trị.
       - **Tài khoản kiêm `MANAGER` + `STAFF`:** hiển thị đầy đủ các liên kết quản trị, `/catalog`, **`/cart`** (bán tại quầy — 03 phương thức) và `/orders` (toàn cửa hàng).
     - **Nguyên tắc bắt buộc:** Ẩn/hiện nút trên giao diện **chỉ phục vụ trải nghiệm người dùng (`NFR-01`)**, tuyệt đối **không** thay thế kiểm soát phân quyền phía máy chủ (`FR-02`, `NFR-03`).

### 3.2. `FR-02` — Phân quyền phía máy chủ & Phân tích hiện trạng `SecurityConfig.java`

#### 3.2.1. Kiến trúc phòng thủ nhiều lớp (Defense-in-Depth) mục tiêu

Hệ thống thực thi kiểm soát quyền truy cập ở **03 lớp độc lập phía máy chủ** nhằm ngăn chặn triệt để tình huống người dùng gõ trực tiếp URL, chỉnh sửa form/DevTools hoặc gửi HTTP request thủ công (`curl`/Postman):

1. **Lớp 1 — Quy tắc URL tại `SecurityConfig` (`SecurityFilterChain`):**
   - Ánh xạ chặt chẽ mẫu đường dẫn và phương thức HTTP (`GET`/`POST`/`PUT`/`PATCH`) sang biểu thức quyền (`permitAll()`, `hasRole("MANAGER")`, `hasAnyRole("STAFF", "CUSTOMER")`, `hasAnyRole("MANAGER", "STAFF", "CUSTOMER")`, và cuối chuỗi là `.anyRequest().authenticated()` theo nguyên tắc *deny-by-default*).
   - Tích hợp xử lý ngoại lệ xác thực/phân quyền: chưa đăng nhập truy cập trang HTML bảo vệ → chuyển hướng `302` về `/login`; đã đăng nhập nhưng thiếu vai trò → trả HTTP **`403 Forbidden`** và hiển thị `templates/error/403.html` *(thông báo rõ quyền bị từ chối bằng tiếng Việt, không lộ stack trace)*.
2. **Lớp 2 — Bảo mật cấp phương thức (`@EnableMethodSecurity` + `@PreAuthorize`):**
   - Kích hoạt `@EnableMethodSecurity` trên `SecurityConfig`.
   - Gắn `@PreAuthorize` trực tiếp trên các Controller và/hoặc Service trọng yếu (`@PreAuthorize("hasRole('MANAGER')")` trên `ProductController` `/products/**`, `InventoryController`, `VoucherController`; **`@PreAuthorize("hasAnyRole('STAFF','CUSTOMER')")`** trên **`CartController`** gồm `/cart/**` và `POST /sales/checkout` — `D17`; `@PreAuthorize("hasAnyRole('STAFF','CUSTOMER')")` trên `GET /catalog/**`; `@PreAuthorize("hasAnyRole('MANAGER','STAFF','CUSTOMER')")` trên `OrderController`).
   - Giúp ngăn lỗ hổng bỏ sót nếu thay đổi đường dẫn `@RequestMapping` hoặc khi một thành phần dịch vụ khác gọi trực tiếp tầng `service/`.
3. **Lớp 3 — Kiểm tra quyền sở hữu dữ liệu theo từng bản ghi (`A-07`, `D17` & phạm vi dữ liệu):**
   - Trong `OrderQueryService`: mọi thao tác tra cứu đơn hàng chi tiết (`getOrderDetail(orderId, currentUser)`) đều kiểm tra tường minh quyền truy cập đối với từng bản ghi `BonsaiOrder`:
     - Nếu `currentUser.hasRole(Role.of("MANAGER"))` *(gồm cả `MANAGER + STAFF`)* → được phép xem mọi đơn hàng (chỉ đọc).
     - Ngược lại (`STAFF` thuần hoặc `CUSTOMER`) → chỉ được phép xem khi `order.getUserAccountIdentifier().equals(currentUser.getId())`; nếu không khớp → ném ngoại lệ `AccessDeniedException` (được `GlobalExceptionHandler` / Spring Security ánh xạ sang **`403 Forbidden`**).
   - Trong `ProductService`: khi `STAFF` hoặc `CUSTOMER` truy vấn danh mục bán hàng (`/catalog`), hệ thống luôn cưỡng chế điều kiện lọc `status == ACTIVE` ở phía máy chủ (`EX04-BR04`), không nhận tham số `status=INACTIVE` từ trình duyệt để xem sản phẩm ngừng bán.
   - `CartController` chỉ dùng giỏ và voucher thuộc phiên đăng nhập. `SalesService` lấy người lập từ `@LoggedIn` khi xác nhận, bỏ qua mọi ID tài khoản do trình duyệt gửi. Đăng xuất hoặc hết phiên phải xóa giỏ và mã voucher.

#### 3.2.2. Đối chiếu hiện trạng `SecurityConfig.java` so với Thiết kế mục tiêu

Khảo sát trực tiếp mã nguồn nền hiện tại của kho lưu trữ (`src/main/java/com/oosd/bonsaicare/config/SecurityConfig.java`, `WebMvcConfig.java`, `application*.yaml`, `templates/`) cho thấy những hạng mục đã có và các khoảng trống (`GAP`) cần bổ sung ở giai đoạn cài đặt:

| Hạng mục bảo mật | Hiện trạng nền (`Baseline` hiện tại) | Thiết kế mục tiêu (`Target Design`) | Mức ưu tiên & Giai đoạn xử lý |
| :--- | :--- | :--- | :--- |
| **Tích hợp `UserDetailsService` Salespoint** | **Đã có:** `SecurityConfig` nạp `userDetailsService` do Salespoint cấu hình từ `UserAccountManagement`. | Giữ nguyên; bổ sung `AccountService` đóng gói thao tác lookup/current user/hỗ trợ `DataInitializer`. | Duy trì |
| **Quy tắc URL theo vai trò (`BR-09`)** | **Thiếu (`GAP-01`):** Dòng 26–27 của `SecurityConfig.java` chỉ cho phép công khai `/`, `/login`, `/error`, tài nguyên tĩnh, `/h2-console/**` và `.anyRequest().authenticated()` — **chưa có** quy tắc cho `/register`, `MANAGER`, `STAFF` hoặc `CUSTOMER`. | Khai báo `/register` trong `permitAll()` (kèm CSRF) và đầy đủ `requestMatchers` theo HTTP method + URL khớp 100% bảng `BR-09` ở Mục 4.1 trước `.anyRequest().authenticated()`. | **Bắt buộc** (Giai đoạn cài đặt) |
| **Bảo mật cấp phương thức (`@PreAuthorize`)** | **Thiếu (`GAP-02`):** `SecurityConfig` chưa gắn `@EnableMethodSecurity`. | Thêm `@EnableMethodSecurity` và gắn `@PreAuthorize` trên các Controller/Service phân hệ `T01`, `T02`, `T03`. | **Bắt buộc** (Giai đoạn cài đặt) |
| **Kiểm tra sở hữu đơn theo từng bản ghi (`A-07`, `D17`)** | **Chưa có (`GAP-03`):** Chưa có `OrderQueryService` và `OrderController`. | Triển khai `OrderQueryService`: `MANAGER` (và `MANAGER + STAFF`) xem toàn cửa hàng (chỉ đọc); `STAFF` thuần và `CUSTOMER` kiểm tra `order.getUserAccountIdentifier()` trên cả danh sách và chi tiết (`403` đơn người khác). | **Bắt buộc** (Giai đoạn cài đặt) |
| **Phạm vi truy cập `/h2-console/**`** | **Cảnh báo (`GAP-04`):** `SecurityConfig` đang mở `permitAll()` và bỏ CSRF cho `/h2-console/**` vô điều kiện (dù `application-mysql.yaml` đã đặt `spring.h2.console.enabled: false`). | Chỉ cho phép `/h2-console/**` khi profile không phải sản xuất/MySQL (hoặc kiểm tra điều kiện cấu hình `spring.h2.console.enabled=true`), giữ `frameOptions(sameOrigin)` riêng cho H2 dev. | **Cao** (Giai đoạn cài đặt) |
| **Bảo vệ CSRF & Đăng xuất `POST`** | **Đã có:** CSRF bật mặc định (chỉ bỏ qua `/h2-console/**`); `layout.html` dòng 19 dùng `<form th:action="@{/logout}" method="post">`. | Giữ nguyên và kiểm thử xác nhận `GET /logout` / thiếu `_csrf` đều bị chặn (`403`/`405`). | Duy trì & Kiểm thử |
| **Điều hướng sau đăng nhập / đăng xuất, đăng ký & chặn lặp `/login`** | **Cơ bản (`GAP-05`):** `SecurityConfig.java` đang đặt `defaultSuccessUrl("/", true)` cố định và `.logoutSuccessUrl("/")` (không kèm `?logout`, trong khi chỉ `login.html:13` có `${param.logout}`, còn `layout.html` và `index.html` không có); `WebMvcConfig` chỉ ánh xạ tĩnh `/login` → `auth/login`; chưa có `templates/auth/register.html` hay banner `${param.registered}`. | Thay bằng `AuthController` (xử lý `GET`/`POST /register` cho khách hàng mới theo `D16`, chuyển hướng người dùng đã đăng nhập khỏi `/login` và `/register`), `templates/auth/register.html`, `AuthenticationSuccessHandler` điều hướng theo vai trò (vẫn tôn trọng `SavedRequest` hợp lệ), `.logoutSuccessUrl("/login?logout")` và banner `${param.registered}` trên `login.html`. | **Bắt buộc** (Giai đoạn cài đặt) |
| **Quản lý hết phiên & lỗi tài khoản vô hiệu hóa** | **Mặc định (`GAP-06`):** `application.yaml` chưa cấu hình `server.servlet.session.timeout`; failure handler mặc định của Spring Security chuyển cả `BadCredentialsException` lẫn `DisabledException` về `/login?error` (`login.html:12` thông báo chung); `login.html` chưa có banner `param.expired` hay `param.disabled`. | Cấu hình `server.servlet.session.timeout: 30m`, cài đặt `AuthenticationFailureHandler` tùy chỉnh chuyển `DisabledException` sang `/login?disabled` (các lỗi sai thông tin/không tồn tại vẫn về `/login?error`), và bổ sung banner `${param.expired}`, `${param.disabled}` trên `login.html`. | Trung bình (Giai đoạn cài đặt) |
| **Trang lỗi `403`/`404`/`500` & `GlobalExceptionHandler`** | **Thiếu (`GAP-07`):** Thư mục `templates/error/` và package `exception/` mới chỉ có `.gitkeep`. | Triển khai `GlobalExceptionHandler` (gồm cả `DuplicateUsernameException` và `DuplicateEmailException` `400` cho `D16` khi đăng ký trùng `username`/`email`) và 03 template lỗi tiếng Việt (`templates/error/403.html`, `404.html`, `500.html`), tuyệt đối không lộ stack trace. Sử dụng `AccessDeniedHandlerImpl` mặc định của Spring Security (forward HTTP `403` tới `/error` để `BasicErrorController` của Spring Boot tự động render `templates/error/403.html`); **không** gọi `.accessDeniedPage("/error/403")` trừ khi khai báo thêm controller/view mapping tường minh cho URL `/error/403` (nếu thiếu mapping sẽ sinh lỗi `404`). | **Bắt buộc** (Giai đoạn cài đặt) |
| **Menu điều hướng theo vai trò** | **Cơ bản (`GAP-08`):** `layout.html` mới chỉ có Trang chủ, Đăng nhập, Đăng xuất. | Bổ sung liên kết **Đăng ký** (`/register`) cho `sec:authorize="isAnonymous()"`, cùng các liên kết `sec:authorize="hasRole('MANAGER')"` và `sec:authorize="hasAnyRole('STAFF','CUSTOMER')"` (cho `/catalog` và `/cart`) tương ứng các route mục tiêu (`D16`, `D17`). | **Bắt buộc** (Giai đoạn cài đặt) |
| **Cấu hình `open-in-view` & múi giờ** | **Lưu ý (`GAP-09`):** `application.yaml` đang để `spring.jpa.open-in-view: true`; chưa ép múi giờ JVM khi khởi động. | **Đổi sang `spring.jpa.open-in-view: false`** (`D13`), ánh xạ DTO đầy đủ bên trong `@Transactional(readOnly = true)` của tầng `service/`; thống nhất duy nhất **`UTC+7` (`Asia/Ho_Chi_Minh`)** và thiết lập `TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"))` ngay trong `BonsaicareApplication`. | **Bắt buộc** (Giai đoạn cài đặt) |

### 3.3. `FR-12` — Tra cứu lịch sử đơn hàng và xem chi tiết đơn hàng

- **Mục đích:** Cho phép Quản lý kiểm tra toàn bộ giao dịch trong cửa hàng (chỉ đọc) và cho Nhân viên (`STAFF` thuần) cùng Khách hàng (`CUSTOMER`) đối chiếu lại các đơn hàng do chính mình thực hiện, bảo đảm mọi dữ liệu giá bán, khuyến mãi, thông tin sản phẩm và chi tiết thanh toán mô phỏng tại thời điểm giao dịch đều hiển thị trung thực, nguyên vẹn (`BR-08`, `EX05-BR07`, `PAY-BR06`).
- **Tác nhân sử dụng:** Quản lý (`ACT-01`, gồm `MANAGER + STAFF`) xem toàn cửa hàng chỉ đọc; Nhân viên (`ACT-02`, `STAFF` thuần) và Khách hàng (`ACT-03`, `CUSTOMER`) chỉ xem đơn do mình lập (`A-07`, `D17`).
- **Chi tiết chức năng:**
  1. **Xem danh sách lịch sử đơn hàng (`GET /orders?status=&keyword=&page=&size=`):**
     - **Phạm vi truy vấn theo vai trò (`BR-09`, `A-07`, `D12`, `D17`):** `OrderQueryService` gọi trực tiếp `OrderManagement<BonsaiOrder>` (không tạo thêm `BonsaiOrderRepository`):
       - **`MANAGER` (gồm `MANAGER + STAFF`):** gọi `orderManagement.findAll(pageable)` (hoặc lọc theo `status`/`keyword`), sắp xếp `dateCreated` giảm dần — đơn mới nhất lên đầu.
       - **`STAFF` thuần hoặc `CUSTOMER`:** gọi `orderManagement.findBy(currentUser)` (chỉ lấy đơn có `userAccountIdentifier == currentUser.id`), sắp xếp mới nhất lên đầu và phân trang ở tầng service.
     - **Thông tin mỗi dòng trong bảng danh sách:**
       - `Mã đơn hàng` (`orderCode` định dạng **`GUID`** — `UUID` 36 ký tự, `D11` — kèm liên kết sang `/orders/{orderId}`)
       - `Thời gian tạo` (`dateCreated`, định dạng **`dd/MM/yyyy HH:mm:ss`**, múi giờ **`UTC+7` / `Asia/Ho_Chi_Minh`** — `D13`)
       - `Người lập đơn` (`creatorUsernameSnapshot` — đặc biệt cần thiết với `MANAGER`)
       - `Phương thức & Trạng thái thanh toán` (`paymentMethodType` — **`CASH`** / `COD` / `CREDIT_CARD` / `BANK_TRANSFER_QR` / `PAY_LATER`; `paymentStatus` — `PAID` / `PENDING_COD` / `DEFERRED` / `FAILED`)
       - `Trạng thái đơn` (`COMPLETED` → *"Hoàn tất"*, `CANCELED` → *"Đã hủy"* kèm tóm tắt lý do; *`OPEN`/`PAID` chỉ là trạng thái trung gian trong transaction*)
       - `Số mặt hàng / Tổng số lượng`
       - `Tạm tính (VND)` (`subtotalAmount`)
       - `Giảm giá (VND)` (`totalDiscountAmount` & mã `appliedVoucherCode` nếu có)
       - `Tổng thanh toán (VND)` (`payableTotal` / `Order.getTotal()`)
       - Thao tác **Xem chi tiết**
     - **Tìm kiếm & lọc trạng thái (`D9`, `D11`, `D17`):**
       - **Ô tìm kiếm (`keyword`):** tìm theo **`orderCode` / `orderId`**; riêng với **`MANAGER` (gồm `MANAGER + STAFF`)** hỗ trợ tìm thêm theo **tên đăng nhập người lập đơn (`creatorUsernameSnapshot`)**.
       - **Bộ lọc trạng thái (`status`):** `Tất cả`, **`COMPLETED`** (*Hoàn tất*), **`CANCELED`** (*Đã hủy*).
     - **Phân trang & trạng thái rỗng:** Mặc định `20` đơn/trang (`page`, `size`). Nếu chưa có đơn hàng nào khớp phạm vi/từ khóa/trạng thái, hiển thị thông báo rõ ràng.
  2. **Xem chi tiết đơn hàng (`GET /orders/{orderId}`):**
     - **Kiểm soát quyền truy cập từng đơn (`A-07`, `D17`):** `OrderQueryService` tải đơn hàng bằng `orderManagement.get(orderId)`:
       - Không tìm thấy đơn (hoặc `orderId` sai định dạng identifier) → trả **`404 Not Found`** (`error/404.html`).
       - Nếu tài khoản không có vai trò `MANAGER` (tức là `STAFF` thuần hoặc `CUSTOMER`) và `order.userAccountIdentifier != currentUser.id`, trả **`403 Forbidden`** (`error/403.html`) và không để lộ dữ liệu đơn hàng.
       - Cho phép xem chi tiết khi tài khoản là chủ đơn hoặc có vai trò `MANAGER`.
     - **Khối 1 — Thông tin chung & Thanh toán mô phỏng (`D15`, `D17`, `PAY-BR03`, `PAY-BR06`):** Mã đơn hiển thị (`orderCode` dạng `GUID`) & `orderId`, thời gian tạo (`dd/MM/yyyy HH:mm:ss`, `UTC+7`), người lập đơn (`creatorUsernameSnapshot`), **phương thức thanh toán (`paymentMethodType`)**, **trạng thái thanh toán (`paymentStatus`: `PAID` / `PENDING_COD` / `DEFERRED` / `FAILED`)**, **mã tham chiếu (`paymentReference` dạng `GUID`)**, **chi tiết bản chụp thanh toán (`paymentDetailsSnapshot` — `CASH` hiển thị `cashReceived`/`changeAmount`; `CREDIT_CARD` chỉ hiển thị `**** **** **** XXXX`, không bao giờ có full số thẻ hoặc CVV)**, **ngày đến hạn (`paymentDueDate`, định dạng `dd/MM/yyyy` nếu `PAY_LATER`)**, trạng thái đơn (`OrderStatus`) và **`cancelReason` (nếu `CANCELED`)**.
     - **Khối 2 — Bảng chi tiết dòng hàng (`OrderItemSnapshot`):** Đọc trực tiếp từ bản chụp bất biến lưu tại thời điểm bán (`BR-08`):
       - `productCode` (Mã sản phẩm lúc bán)
       - `productName` (Tên sản phẩm lúc bán)
       - `packagingSpec` (Quy cách đóng gói lúc bán)
       - `unitPriceAtSale` (Đơn giá tại thời điểm bán — số nguyên `VND`)
       - `quantity` (Số lượng đã bán)
       - `lineTotal` (Thành tiền dòng hàng = `unitPriceAtSale × quantity`)
       - **Nhãn nhận biết sản phẩm ngừng kinh doanh (`discontinuedIndicator`):** Đối chiếu *chỉ đọc* trạng thái hiện tại của `BonsaiProduct` theo mã/ID để gắn nhãn phụ *"Đã ngừng kinh doanh"* nếu mặt hàng hiện đã chuyển sang `INACTIVE` (giải đáp Câu hỏi 11 Mục 18). Tuyệt đối **không** lấy tên, quy cách hay giá bán hiện tại ghi đè lên `OrderItemSnapshot`.
     - **Khối 3 — Tổng hợp tiền & Khuyến mãi / Voucher (`EX-05`, `EX05-BR07`, `BR-04`):**
       - `Tạm tính (subtotalAmount)` — tổng `lineTotal` trước giảm giá.
       - **Các dòng giảm giá âm (`ChargeLine` của Salespoint):** Liệt kê từng dòng điều chỉnh giảm từ `order.getChargeLines()` (`getDescription()`, `getPrice()` mang giá trị âm) đối chiếu nhất quán với `appliedDiscountsSummary` (bao gồm voucher mã giảm giá `PERCENTAGE` có trần tối đa / `FIXED_AMOUNT`, và ưu đãi tự động theo ngưỡng đơn hàng `OrderThresholdPolicy` nếu được áp dụng khi checkout).
       - **Thông tin voucher lịch sử (`appliedVoucherCode`, `appliedVoucherSnapshot`):** Hiển thị mã voucher, loại giảm, mức giảm, trần tối đa (nếu có) và ngưỡng đơn tối thiểu **đúng tại thời điểm bán**. Nếu đối chiếu chỉ đọc thấy voucher hiện tại đã bị Quản lý vô hiệu hóa hoặc thay đổi tham số, hiển thị thêm nhãn ghi chú *"Voucher hiện đã thay đổi/ngừng hiệu lực — số tiền của đơn cũ không bị ảnh hưởng"*.
       - `Tổng giảm giá (totalDiscountAmount)`.
       - `Tổng thanh toán cuối cùng (payableTotal / Order.getTotal())` — luôn `>= 0 VND`.
  3. **Giới hạn thao tác trên màn hình `FR-12`:** Chỉ đọc; không cung cấp thao tác sửa dòng hàng/đơn giá, xóa đơn hàng, hủy đơn (`EX-06`) hay xuất/in hóa đơn (`EX-07`).

---

## 4. Ma trận phân quyền theo vai trò (`BR-09`) & Đối chiếu đánh số quy tắc

### 4.1. Bảng phân quyền chi tiết `BR-09` (bao phủ 100% `FR-01`..`FR-12`, `EX-04`, `EX-05`)

> **Quy ước ký hiệu trong bảng:**
> - **Cho phép**: được phép truy cập và thực thi tại máy chủ.
> - **Từ chối (`302 /login`)**: chưa đăng nhập, chuyển hướng về trang đăng nhập đối với request HTML *(hoặc `401 Unauthorized` nếu sau này có API/AJAX JSON)*.
> - **Từ chối (`403`)**: đã đăng nhập nhưng không đủ vai trò, không phải chủ đơn (`A-07`) hoặc sai token CSRF → HTTP `403 Forbidden` (`error/403.html`).
> - **`MANAGER` thuần**: tài khoản chỉ có `Role.of("MANAGER")`, **chưa** được gán `Role.of("STAFF")`.
> - **`MANAGER + STAFF`**: tài khoản được gán tường minh cả hai vai trò `Role.of("MANAGER")` và `Role.of("STAFF")`.

| Mã YC | Chức năng / Thao tác cụ thể | HTTP Method & Route mục tiêu | Chưa đăng nhập | `ACT-02` (`STAFF`) | `ACT-03` (`CUSTOMER`) | `ACT-01` (`MANAGER` thuần) | `ACT-01` + `STAFF` | Tầng kiểm soát máy chủ (Defense-in-Depth) | Mã HTTP khi từ chối |
| :---: | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :--- | :---: |
| *Nền tảng* | Trang chủ, tài nguyên tĩnh (`/css/**`, `/js/**`, `/images/**`), `/error` | `GET /`, `/css/**`, ... | Cho phép | Cho phép | Cho phép | Cho phép | Cho phép | `SecurityConfig` (`permitAll`) | — |
| *Dev only* | H2 Console *(chỉ khi bật H2 dev; tắt ở profile `mysql`)* | `/h2-console/**` | Cho phép *(chỉ dev)* | Cho phép *(chỉ dev)* | Cho phép *(chỉ dev)* | Cho phép *(chỉ dev)* | Cho phép *(chỉ dev)* | Điều kiện profile dev (`@Profile("!mysql")` / property) | `302 /login` *(chưa đăng nhập)* / `404` *(đã đăng nhập, ở `mysql`)* |
| **`FR-01`** | Tự đăng ký tài khoản khách hàng (`D16`) | `GET /register`, `POST /register` | Cho phép *(kèm CSRF, gán cứng `CUSTOMER`)* | Redirect trang đích *(nếu đã login)* | Redirect trang đích *(nếu đã login)* | Redirect trang đích *(nếu đã login)* | Redirect trang đích *(nếu đã login)* | `SecurityConfig` (`permitAll`) + `AuthController` + `AccountService` (gán cứng `Role.of("CUSTOMER")`) + CSRF | `400` *(lỗi dữ liệu/trùng username/email)* / `403` *(sai CSRF)* |
| **`FR-01`** | Xem form đăng nhập & thực hiện đăng nhập | `GET /login`, `POST /login` | Cho phép | Redirect trang đích *(nếu đã login)* | Redirect trang đích *(nếu đã login)* | Redirect trang đích *(nếu đã login)* | Redirect trang đích *(nếu đã login)* | `SecurityConfig` (`formLogin`, `permitAll`) + `AuthController` + CSRF | `302 /login?error` / `403` *(sai CSRF)* |
| **`FR-01`** | Đăng xuất khỏi hệ thống | `POST /logout` | Redirect `/login?logout` | Cho phép *(kèm CSRF)* | Cho phép *(kèm CSRF)* | Cho phép *(kèm CSRF)* | Cho phép *(kèm CSRF)* | `SecurityConfig` (`logout`, `.logoutSuccessUrl("/login?logout")`, CSRF bắt buộc) | `403` *(sai CSRF)* / `405` *(nếu `GET`)* |
| **`FR-02`** | Toàn bộ kiểm soát phân quyền nền tảng | Mọi route bảo vệ | Từ chối (`302 /login`) | Theo từng dòng dưới | Theo từng dòng dưới | Theo từng dòng dưới | Theo từng dòng dưới | `SecurityConfig` + `@EnableMethodSecurity` + `@PreAuthorize` + Service ownership check | `302 /login` hoặc `403` |
| **`FR-03`** | Xem danh mục, chi tiết & tìm kiếm sản phẩm theo mã/tên **(phạm vi bán hàng — chỉ `ACTIVE`)** | `GET /catalog`, `GET /catalog/{id}` | Từ chối (`302 /login`) | Cho phép *(chỉ `ACTIVE`; `INACTIVE` trả `404`)* | Cho phép *(chỉ `ACTIVE`; `INACTIVE` trả `404`)* | **Từ chối (`403`)** | Cho phép *(chỉ `ACTIVE`; `INACTIVE` trả `404`)* | `SecurityConfig` (`hasAnyRole('STAFF','CUSTOMER')`) + `@PreAuthorize("hasAnyRole('STAFF','CUSTOMER')")` + `ProductService` ép `status=ACTIVE` (`D6`) | `302 /login` / `403` / `404` |
| **`FR-03`** | Xem danh mục, chi tiết & tìm kiếm sản phẩm theo mã/tên **(phạm vi quản lý — `ACTIVE` & `INACTIVE`)** | `GET /products`, `GET /products/{id}` | Từ chối (`302 /login`) | Từ chối (`403`) | Từ chối (`403`) | Cho phép *(tất cả trạng thái)* | Cho phép *(tất cả trạng thái)* | `SecurityConfig` + `@PreAuthorize("hasRole('MANAGER')")` | `302 /login` / `403` |
| **`EX-04`** | Lọc sản phẩm theo *loại cây phù hợp* / *mục đích chăm sóc* / *nhóm hàng* *(kết hợp `FR-03`, `D6`)* | `GET /catalog?keyword&category&plantType&carePurpose` (`STAFF`, `CUSTOMER`)<br>`GET /products?...` (`MANAGER`) | Từ chối (`302 /login`) | Cho phép *(chỉ `ACTIVE` tại `/catalog`)* | Cho phép *(chỉ `ACTIVE` tại `/catalog`)* | Cho phép *(tất cả tại `/products`)* | Cho phép *(cả hai màn hình)* | Theo phạm vi màn hình tương ứng; `ProductService` ép `ACTIVE` cho `STAFF` và `CUSTOMER` (`EX04-BR04`) | `302 /login` / `403` |
| **`FR-04`** | Mở biểu mẫu & **thêm mới sản phẩm** | `GET /products/new`, `POST /products` | Từ chối (`302 /login`) | Từ chối (`403`) | Từ chối (`403`) | Cho phép | Cho phép | `SecurityConfig` (`hasRole('MANAGER')`) + `@PreAuthorize("hasRole('MANAGER')")` + CSRF | `302 /login` / `403` |
| **`FR-04`** | Mở biểu mẫu & **cập nhật thông tin sản phẩm** | `GET /products/{id}/edit`, `POST /products/{id}` | Từ chối (`302 /login`) | Từ chối (`403`) | Từ chối (`403`) | Cho phép | Cho phép | `SecurityConfig` + `@PreAuthorize("hasRole('MANAGER')")` + CSRF | `302 /login` / `403` |
| **`FR-04`** | **Ngừng kinh doanh** / **Mở bán lại** sản phẩm *(không xóa cứng — `BR-PRD-04`)* | `POST /products/{id}/deactivate`, `POST /products/{id}/activate` | Từ chối (`302 /login`) | Từ chối (`403`) | Từ chối (`403`) | Cho phép | Cho phép | `SecurityConfig` + `@PreAuthorize("hasRole('MANAGER')")` + CSRF | `302 /login` / `403` |
| **`FR-05`** | Xem tồn kho hiện tại *(chế độ chỉ đọc tích hợp trên màn hình danh mục)* | `GET /catalog`, `GET /catalog/{id}` (`STAFF`, `CUSTOMER`); `GET /products`, `GET /inventory` (`MANAGER`) | Từ chối (`302 /login`) | Cho phép *(chỉ đọc tại `/catalog`)* | Cho phép *(chỉ đọc tại `/catalog`)* | Cho phép *(tại `/inventory` & `/products`)* | Cho phép *(cả hai)* | Theo route tương ứng (`hasAnyRole('STAFF','CUSTOMER')` cho `/catalog`; `hasRole('MANAGER')` cho `/products`, `/inventory`) | `302 /login` / `403` |
| **`FR-05`** | Xem màn hình **quản lý tồn kho** tổng thể | `GET /inventory` | Từ chối (`302 /login`) | Từ chối (`403`) | Từ chối (`403`) | Cho phép | Cho phép | `SecurityConfig` + `@PreAuthorize("hasRole('MANAGER')")` | `302 /login` / `403` |
| **`FR-06`** | **Nhập thêm hàng** & xem lịch sử phiếu nhập `StockReceipt` | `GET /inventory/receipts`, `GET /inventory/restock`, `POST /inventory/restock` | Từ chối (`302 /login`) | Từ chối (`403`) | Từ chối (`403`) | Cho phép | Cho phép | `SecurityConfig` + `@PreAuthorize("hasRole('MANAGER')")` + CSRF | `302 /login` / `403` |
| **`FR-07`** | Xem giỏ hàng, thêm sản phẩm, sửa số lượng, xóa dòng khỏi giỏ | `GET /cart`, `POST /cart/items`, `POST /cart/items/{id}`, `POST /cart/items/{id}/remove` *(hoặc `DELETE`)* | Từ chối (`302 /login`) | **Cho phép** *(`D17`)* | Cho phép | **Từ chối (`403`)** *(`T00` Bảng 2, `D1`)* | **Cho phép** *(`D17`)* | `SecurityConfig` (`hasAnyRole('STAFF','CUSTOMER')`) + `@PreAuthorize("hasAnyRole('STAFF','CUSTOMER')")` + CSRF | `302 /login` / `403` |
| **`FR-08`** | Tính thành tiền từng dòng & tổng tiền tạm tính / thanh toán ở phía máy chủ | Tích hợp trong `GET /cart` & xác nhận `POST /sales/checkout` | Từ chối (`302 /login`) | **Cho phép** *(máy chủ tự tính)* | Cho phép *(máy chủ tự tính)* | **Từ chối (`403`)** *(`T00` Bảng 2, `D1`)* | **Cho phép** *(máy chủ tự tính)* | **`CartController`** (`hasAnyRole('STAFF','CUSTOMER')`, `D12`, `D17`) + `PriceCalculator` (`BR-04`) | `302 /login` / `403` |
| **`EX-05a`** | **Quản lý Voucher (CRUD) & `OrderThresholdPolicy` (`D8`):** xem, tạo, sửa, bật/tắt voucher và cấu hình ưu đãi tự động theo ngưỡng đơn | `GET /vouchers`, `GET /vouchers/new`, `POST /vouchers`, `GET /vouchers/{id}/edit`, `POST /vouchers/{id}`, `POST /vouchers/{id}/toggle`, **`POST /vouchers/threshold`** | Từ chối (`302 /login`) | **Từ chối (`403`)** | **Từ chối (`403`)** | **Cho phép** | **Cho phép** | `SecurityConfig` (`hasRole('MANAGER')`) + `@PreAuthorize("hasRole('MANAGER')")` + CSRF | `302 /login` / `403` |
| **`EX-05b`** | **Áp dụng / gỡ mã voucher** trên giỏ hàng khi mua/bán *(kết hợp ưu đãi ngưỡng tự động từ DB)* | `POST /cart/voucher`, `POST /cart/voucher/remove` | Từ chối (`302 /login`) | **Cho phép** *(`D17`)* | **Cho phép** | **Từ chối (`403`)** *(`T00` Bảng 2, `D1`)* | **Cho phép** *(`D17`)* | `SecurityConfig` (`hasAnyRole('STAFF','CUSTOMER')`) + `@PreAuthorize("hasAnyRole('STAFF','CUSTOMER')")` + `VoucherService` + CSRF | `302 /login` / `403` |
| **`FR-09`** | **Xác nhận giao dịch** bằng **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (**Strategy Pattern** — `STAFF`: `CASH`/`CREDIT_CARD`/`BANK_TRANSFER_QR`; `CUSTOMER`: `COD`/`CREDIT_CARD`/`BANK_TRANSFER_QR`/`PAY_LATER`, `D17`) | `POST /sales/checkout` *(xử lý bởi `CartController` — `D12`)* | Từ chối (`302 /login`) | **Cho phép** *(03 phương thức tại quầy)* | Cho phép *(04 phương thức tự mua)* | **Từ chối (`403`)** *(`T00` Bảng 2, `D1`)* | **Cho phép** *(03 phương thức tại quầy)* | `SecurityConfig` (`hasAnyRole('STAFF','CUSTOMER')`) + `@PreAuthorize("hasAnyRole('STAFF','CUSTOMER')")` + `SalesService` + `PaymentProcessor` (kiểm tra kênh) + CSRF | `302 /login` / `403` / `400` *(sai kênh/dữ liệu)* |
| **`FR-10`** | Lưu đơn hàng (`COMPLETED`/`CANCELED`), `orderCode`, `OrderItemSnapshot`, `ChargeLine`, bản chụp voucher & bản chụp thanh toán | Nội bộ `SalesService` kích hoạt từ `POST /sales/checkout` | Từ chối (`302 /login`) | Qua `FR-09` | Qua `FR-09` | Từ chối (`403`) | Qua `FR-09` | Không mở endpoint ghi đơn trực tiếp; chỉ ghi trong transaction `SalesService` | `302 /login` / `403` |
| **`FR-11`** | Trừ tồn kho khi `COMPLETED` (`CANCELED` tồn ròng `= 0` — `D9`) | Nội bộ `SalesService` / `InventoryManagement.verifyAndUpdate` | Từ chối (`302 /login`) | Qua `FR-09` | Qua `FR-09` | Từ chối (`403`) | Qua `FR-09` | Không mở endpoint trừ kho trực tiếp; khóa `PESSIMISTIC_WRITE` | `302 /login` / `403` |
| **`FR-12`** | Xem **danh sách lịch sử đơn hàng** *(tìm kiếm `keyword`, lọc `COMPLETED`/`CANCELED` — `D9`, `D11`, `D17`)* | `GET /orders` *(query: `status`, `keyword`, `page`, `size`)* | Từ chối (`302 /login`) | Cho phép **(chỉ đơn của mình — `A-07`)** | Cho phép **(chỉ đơn của mình — `A-07`)** | Cho phép **(toàn cửa hàng)** | Cho phép **(toàn cửa hàng)** | `SecurityConfig` (`hasAnyRole('MANAGER','STAFF','CUSTOMER')`) + `@PreAuthorize` + `OrderQueryService` lọc theo `currentUser` nếu không có `MANAGER` | `302 /login` / `403` |
| **`FR-12`** | Xem **chi tiết đơn hàng** (`OrderItemSnapshot`, đơn giá lúc bán, `ChargeLine`, voucher snapshot, bản chụp thanh toán an toàn) | `GET /orders/{orderId}` | Từ chối (`302 /login`) | Cho phép **chỉ khi là chủ đơn (`A-07`)**; đơn khác → **`403`** | Cho phép **chỉ khi là chủ đơn (`A-07`)**; đơn khác → **`403`** | Cho phép **(mọi đơn)** | Cho phép **(mọi đơn)** | `SecurityConfig` + `@PreAuthorize("hasAnyRole('MANAGER','STAFF','CUSTOMER')")` + `OrderQueryService` kiểm tra sở hữu cho `STAFF` thuần & `CUSTOMER` (`A-07`) | `302 /login` / `403` *(khác chủ)* / `404` *(không tồn tại)* |

> **Ghi chú phân biệt `403` và `404` khi `STAFF` thuần hoặc `CUSTOMER` tra cứu `/orders/{orderId}`:** Nếu `{orderId}` không tồn tại (hoặc sai định dạng UUID/ID) → trả `404 Not Found`. Nếu `{orderId}` tồn tại nhưng thuộc về người dùng khác → trả `403 Forbidden` để khớp `BR-09`, `A-07` và không làm lộ nội dung đơn hàng.

### 4.2. Ghi chú đồng bộ hệ thống đánh số quy tắc nghiệp vụ (`BR`)

Tham chiếu trực tiếp bảng ánh xạ tại [T01 — Mục 4.5](./T01_phan_tich_yeu_cau_va_use_case_san_pham.md#45-bảng-đối-chiếu-ánh-xạ-mã-quy-tắc-nghiệp-vụ-br-giữa-các-tài-liệu), tài liệu `T03` tuân thủ tuyệt đối **hệ mã quy tắc chuẩn (canonical numbering)** dùng chung cho cả `T01`, `T02`, `T03` và các sơ đồ UML ở Giai đoạn 2–3:

- **`BR-01` .. `BR-10`:** Bộ 10 quy tắc nền tảng theo Đề bài gốc (Mục 6) và `ke_hoach_giai_doan_dau.md`.
- **`BR-PRD-01` .. `BR-PRD-08`:** Quy tắc đặc thù sản phẩm cây cảnh (`T01`, `Phân bón` bắt buộc HSD, `Đất trồng` tùy chọn HSD theo `D3`, khóa bất biến 4 trường theo `D4`, múi giờ `UTC+7` / `Asia/Ho_Chi_Minh`).
- **`EX04-BR01` .. `EX04-BR05`:** Quy tắc lọc sản phẩm theo loại cây/mục đích chăm sóc (`T01`).
- **`EX05-BR01` .. `EX05-BR08`:** Quy tắc voucher & ưu đãi giảm giá qua Decorator Pattern (`T02`).

Riêng các quy tắc liên quan trực tiếp đến cụm `T03` đối chiếu với bản nháp cũ của `T00` (`BonsaiCare_Boi-canh-va-pham-vi_Chuan-hoa.docx`) như sau:

| Nội dung quy tắc | Đề bài gốc & Kế hoạch (`T01`/`T02`/`T03`) | Bản nháp `T00` (`Chuan-hoa.docx`) | Chuẩn áp dụng trong `T03` |
| :--- | :--- | :--- | :--- |
| Bảo toàn lịch sử đơn khi sản phẩm/voucher đổi hoặc ngừng bán | `BR-08` | `BR-09` | **`BR-08`** *(kết hợp `EX05-BR07`)* |
| Kiểm soát phân quyền sản phẩm, nhập kho, voucher, đơn hàng ở máy chủ | `BR-09` | `BR-10` | **`BR-09`** *(kèm `A-07`)* |
| Trạng thái đơn tối thiểu & chuyển trạng thái hợp lệ (`OPEN`, `PAID`, `COMPLETED`, `CANCELED`) | `BR-10` | *(mô hình nghiệp vụ chung)* | **`BR-10`** *(theo `T02`)* |

---

## 5. Đặc tả 07 Yêu cầu phi chức năng (`NFR-01` → `NFR-07`)

Các tiêu chí dưới đây cụ thể hóa Mục 7 của đề bài thành yêu cầu **có chỉ tiêu đo lường**, phù hợp trực tiếp với ngăn xếp công nghệ thực tế của **OOSD-BonsaiCare** (`Java 25`, `Spring Boot 4.2.0`, `Salespoint 11.0.0`, `Thymeleaf`, `H2 file ./data/bonsaicare` & profile `mysql`, `JUnit 5` / `MockMvc` / `Spring Boot Test`).

| Mã NFR | Nhóm & Mô tả yêu cầu | Chỉ tiêu đo lường cụ thể (Measurable Criteria) | Cách xác minh (Verification Method) | Trạng thái nền hiện tại |
| :---: | :--- | :--- | :--- | :--- |
| **`NFR-01`** | **Khả dụng & Giao diện rõ ràng**<br>Giao diện tiếng Việt thân thiện bằng **Bootstrap 5** (+ CSS tối thiểu `style.css`, `D13`); phản hồi rõ thành công/thất bại. | - 100% nhãn, menu, thông báo thành công/lỗi và trang lỗi `403`/`404`/`500` hiển thị bằng tiếng Việt rõ nghĩa, **không lộ stack trace / exception kỹ thuật**.<br>- Dùng **Bootstrap 5** (khuyến nghị WebJars hoặc asset cục bộ để chạy offline) kết hợp ghi đè tối thiểu `style.css`; định dạng ngày giờ **`dd/MM/yyyy HH:mm:ss`** (ngày thuần **`dd/MM/yyyy`**).<br>- 100% biểu mẫu lỗi validation giữ nguyên dữ liệu đã nhập hợp lệ và chỉ rõ trường lỗi.<br>- Bố cục responsive dùng tốt ở độ phân giải desktop `>= 1280px` và laptop/tablet `>= 768px` (dùng `.table-responsive`).<br>- Từ trang chủ sau đăng nhập, tối đa `<= 3` thao tác nhấp chuột để vào bất kỳ chức năng chính nào. | Duyệt thủ công kịch bản trình diễn (Mục 10.3) + kiểm thử `MockMvc` kiểm tra view/flash message và trang lỗi `403`/`404`/`500`. | Đã có khung `layout.html`, `login.html`, `style.css`; cần tích hợp **Bootstrap 5**, bổ sung `error/403`, `404`, `500` và menu vai trò. |
| **`NFR-02`** | **Bảo mật xác thực, Mật khẩu & An toàn dữ liệu thẻ**<br>Mật khẩu không lưu văn bản thuần; chống CSRF; chặn leo thang vai trò khi đăng ký; **không lưu số thẻ đầy đủ và CVV (`PAY-BR03`)**. | - **100%** mật khẩu (cả tài khoản seed và khách tự đăng ký `D16`) lưu trong CSDL ở dạng băm **BCrypt**.<br>- **100%** yêu cầu tự đăng ký tại `POST /register` chỉ được gán cứng vai trò `CUSTOMER` ở phía máy chủ (chặn leo thang đặc quyền `MANAGER`/`STAFF`).<br>- **`0`** mật khẩu thật, khóa bí mật, số thẻ đầy đủ 16 số hay mã `CVV` được lưu trong CSDL, log hoặc Git.<br>- **100%** yêu cầu `POST`/`PUT`/`PATCH`/`DELETE` bảo vệ bằng CSRF token (ngoại lệ duy nhất `/h2-console/**` ở dev H2 profile).<br>- Cookie phiên `HttpOnly`; bật *session fixation*; tài khoản `isEnabled() == false` bị chặn đăng nhập 100%; sai mật khẩu không lộ username tồn tại. | Kiểm tra cột password & `payment_details_snapshot` trong H2/MySQL; rà soát Git/log; `MockMvc` gửi request đăng ký kèm tham số vai trò giả mạo, thiếu CSRF (`403`), tài khoản vô hiệu, sai mật khẩu. | Đã có tích hợp Salespoint `UserDetailsService` và CSRF (trừ `/h2-console/**`); cần bổ sung `DataInitializer`, `/register` (`D16`), giới hạn `/h2-console/**` theo profile, banner `expired` và mask thẻ `**** **** **** XXXX`. |
| **`NFR-03`** | **Kiểm soát truy cập phía máy chủ**<br>Mọi chức năng quản lý, kho, voucher, bán hàng và tra cứu đơn phải chặn vượt quyền tại máy chủ. | - **100%** route bảo vệ áp dụng đồng thời phòng thủ 03 lớp: URL rules tại `SecurityConfig` + `@EnableMethodSecurity`/`@PreAuthorize` + kiểm tra sở hữu từng đơn tại `OrderQueryService` (`A-07`).<br>- **`0`** chức năng nghiệp vụ chỉ dựa vào ẩn/hiện nút trên Thymeleaf.<br>- **100%** nỗ lực truy cập trái quyền bằng URL trực tiếp hoặc `POST` thủ công (như `STAFF` gọi `/products/new`, `/inventory/restock`, `/vouchers/new`, `/orders/{idNguoiKhac}`; `MANAGER` thuần gọi `/cart/**`, `/sales/checkout`) bị trả **`403 Forbidden`** và không thay đổi dữ liệu. | Bộ kiểm thử `MockMvc` với `@WithMockUser` / tài khoản Salespoint cho từng vai trò theo toàn bộ ma trận `BR-09` (`TC-AUT-*`, `TC-ORD-*`). | **Chưa đạt** — `SecurityConfig.java` hiện mới có `.anyRequest().authenticated()`, thiếu role rules và `@EnableMethodSecurity`. |
| **`NFR-04`** | **Nhất quán & Bền vững dữ liệu**<br>Bảo toàn dữ liệu đơn hàng, tồn kho và tài khoản sau khi khởi động lại; không sai lệch tiền tệ hay bán vượt kho. | - Lưu trữ bền vững mặc định bằng **H2 file cục bộ (`./data/bonsaicare`)** và hỗ trợ chuyển sang **MySQL 8+** qua profile `mysql` (`application-mysql.yaml`); **100%** dữ liệu còn nguyên sau khi tắt/khởi động lại ứng dụng (`A-09`).<br>- Thao tác xác nhận bán hàng & nhập kho dùng **`PESSIMISTIC_WRITE`** trong `@Transactional` (`D12`): **`0`** trường hợp giảm tồn ròng khi lỗi/thanh toán mô phỏng thất bại (`CANCELED` tồn ròng `= 0`, `BR-07`), **`0`** trường hợp bán vượt đồng thời (`BR-06`).<br>- **100%** giá trị tiền tệ tính bằng `MonetaryAmount` (JavaMoney) / số nguyên `VND` (`0` dùng `float`/`double`), tổng tiền luôn tính phía máy chủ (`BR-04`); đơn cũ giữ nguyên `OrderItemSnapshot` & `ChargeLine` (`BR-08`, `EX05-BR07`).<br>- Múi giờ thống nhất **`UTC+7` (`Asia/Ho_Chi_Minh`)**, ép cố định lúc khởi động ứng dụng (`TimeZone.setDefault(...)` trong `BonsaicareApplication`, `D13`); hiển thị **`dd/MM/yyyy HH:mm:ss`**. | Kiểm thử tích hợp tắt/mở lại context trên H2 file; kiểm thử rollback, `CANCELED` tồn ròng `0`, `PriceChangedException` & đồng thời nhập/bán; rà soát kiểu tiền tệ & múi giờ. | Đã cấu hình H2 file & MySQL profile trong `application*.yaml`; **chưa có** entity/service và ép `TimeZone.setDefault`. |
| **`NFR-05`** | **Kiến trúc MVC tinh gọn & Khả năng bảo trì**<br>Tách rõ trách nhiệm theo tầng; tận dụng đúng Salespoint và tránh lớp phình to. | - Tuân thủ cấu trúc gói `com.oosd.bonsaicare`: `config`, `controller` (**06 Controller** — gộp checkout vào `CartController`), `dto`, `service` (**07 Service** + 02 cụm pattern `service.pricing` & `service.payment`), `repository` (**04 Repository**), `model`, `exception`.<br>- **`0`** logic tính tiền, thanh toán, trừ tồn kho, lọc quy tắc nghiệp vụ hoặc kiểm tra sở hữu đơn đặt trong Controller hay template Thymeleaf.<br>- Tận dụng trực tiếp 04 mô-đun Salespoint (`Catalog`, `Inventory`, `Orders`, `User Accounts`); áp dụng **Decorator Pattern** cho `EX-05` và **Strategy Pattern** cho **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (`D15`, `D17`).<br>- Cấu hình mục tiêu **`spring.jpa.open-in-view: false`** (`D13`) và ánh xạ DTO đầy đủ trong `@Transactional(readOnly = true)` ở `service/`. | Review chéo mã nguồn (`T08` & review PR), đối chiếu Design Class Diagram (`T07`) và Component Diagram (`T06`) với cấu trúc mã nguồn thực tế. | Đã tạo đúng cấu trúc thư mục khung Maven; chưa có lớp nghiệp vụ; `application.yaml` cần tắt `open-in-view`. |
| **`NFR-06`** | **Khả năng cài đặt & Tài liệu hướng dẫn**<br>Có hướng dẫn chạy lại rõ ràng trên máy khác (máy giảng viên) theo môi trường đã công bố. | - `README.md` (và tài liệu bàn giao `D05`) ghi đầy đủ: yêu cầu **JDK 25**, Maven Wrapper (`mvnw.cmd`/`./mvnw`), repository Salespoint (`https://www.st.inf.tu-dresden.de/SalesPoint/repository`), lệnh chạy mặc định H2 file (`http://localhost:8080`), lệnh chạy profile `mysql` qua biến môi trường (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`), lệnh chạy test (`.\mvnw.cmd test`) dùng H2 in-memory và hướng dẫn tài khoản mẫu demo.<br>- Ứng dụng build và khởi chạy sạch trên một máy trống có JDK 25 + Internet (lần đầu tải dependency) mà **không cần sửa mã nguồn**. | Diễn tập clone mới vào thư mục sạch trên máy khác (hoặc máy thành viên khác trong nhóm), chạy đúng lệnh trong `README.md` và xác minh truy cập được ứng dụng. | Đã có `README.md` và `mvnw`/`mvnw.cmd`; cần bổ sung hướng dẫn tài khoản mẫu demo (an toàn) và biến môi trường `BONSAICARE_SEED_*` khi có `DataInitializer`. |
| **`NFR-07`** | **Khả năng kiểm thử & Bao phủ nghiệp vụ**<br>Có kiểm thử tự động cho các chức năng và quy tắc nghiệp vụ cốt lõi. | - Sử dụng **JUnit 5**, **Spring Boot Test** (`@SpringBootTest`), **MockMvc** (`spring-boot-starter-webmvc-test`, `spring-boot-starter-security-test`) và **JPA Test** (`spring-boot-starter-data-jpa-test`) chạy trên H2 in-memory (`src/test/resources/application.yaml`).<br>- Bao phủ **100%** các kịch bản bắt buộc ở Mục 10.2: tính tổng giỏ hàng, kiểm tra số lượng hợp lệ, từ chối bán khi thiếu tồn kho, trừ kho khi thành công, không trừ kho khi thất bại, kiểm soát quyền truy cập chức năng quản lý.<br>- **Mục tiêu định lượng giai đoạn cài đặt:** đạt `>= 75%` bao phủ dòng mã tại tầng `service/` và `100%` kịch bản `TC-AUT-*`, `TC-ORD-*`, `TC-PRD-*`, `TC-SAL-*`, `TC-INV-*`, `TC-VCH-*` vượt qua khi chạy `.\mvnw.cmd test`. *(Lưu ý: đây là mục tiêu kiểm thử, chưa phải kết quả đã thực thi).* | Thực thi `.\mvnw.cmd test` (xuất báo cáo JUnit/Surefire và JaCoCo nếu nhóm tích hợp) + đính kèm nhật ký kết quả vào `D04`. | Hiện mới có **02 smoke test** trong `BonsaicareApplicationTests.java` (`contextLoadsWithSalespoint`, `publicViewsRenderSuccessfully`). |

> **Ghi chú về hiệu năng tối thiểu ở quy mô một cửa hàng (`A-01`):** Trong phạm vi đồ án học phần không đặt SLA tải cao hay kiến trúc microservices (Mục 17), tuy nhiên thiết kế vẫn hỗ trợ phân trang (`Pageable`, mặc định `20` dòng/trang) cho danh sách đơn hàng `FR-12` để tránh nạp toàn bộ lịch sử vào bộ nhớ khi dữ liệu lớn dần.

---

## 6. Đặc tả chi tiết 03 Use Case

### 6.1. `UC-AUT-01` — Đăng nhập, đăng xuất & kiểm soát phân quyền phía máy chủ

| Thành phần | Nội dung đặc tả |
| :--- | :--- |
| **Mã Use Case** | `UC-AUT-01` |
| **Tên Use Case** | Đăng nhập, đăng xuất & kiểm soát phân quyền phía máy chủ |
| **Yêu cầu liên quan** | `FR-01`, `FR-02`, `BR-09`, `NFR-01`, `NFR-02`, `NFR-03` |
| **Tác nhân chính** | Quản lý cửa hàng (`ACT-01`, vai trò `MANAGER`), nhân viên bán hàng (`ACT-02`, vai trò `STAFF`) và khách hàng (`ACT-03`, vai trò `CUSTOMER`) |
| **Tác nhân phụ** | Không có *(Salespoint `UserAccountManagement`, `AuthenticationManagement` và Spring Security là thành phần nội bộ)* |
| **Mô tả tóm tắt** | Cho phép người dùng xác thực vào hệ thống bằng tài khoản được khởi tạo/cấp sẵn, đăng xuất an toàn, hiển thị giao diện phù hợp vai trò và thực thi kiểm soát quyền truy cập ở phía máy chủ trên mọi đường dẫn và thao tác thay đổi dữ liệu. |
| **Tiền điều kiện** | 1. Ứng dụng đã khởi động và `DataInitializer` đã khởi tạo các tài khoản mẫu hợp lệ với mật khẩu băm BCrypt (`A-09`).<br>2. Người dùng chưa đăng nhập (đối với luồng đăng nhập chính) hoặc đã có phiên đăng nhập hợp lệ (đối với luồng đăng xuất / kiểm tra quyền). |
| **Hậu điều kiện** | - **Thành công (Đăng nhập):** Tạo phiên làm việc mới (đã tái sinh session ID), `SecurityContext` chứa đúng authority (`ROLE_CUSTOMER` hoặc các quyền nội bộ `ROLE_MANAGER` và/hoặc `ROLE_STAFF`), giao diện chỉ hiển thị menu đúng vai trò, người dùng được điều hướng tới trang đích phù hợp.<br>- **Thành công (Đăng xuất):** Hủy `HttpSession` máy chủ, xóa `SecurityContext` và cookie `JSESSIONID`, chuyển hướng về `/login?logout` kèm thông báo đăng xuất thành công.<br>- **Thất bại / Bị chặn quyền:** Không tạo phiên (khi lỗi đăng nhập) hoặc không thực hiện thao tác/biến đổi dữ liệu (khi lỗi quyền `403` / lỗi CSRF `403`); hiển thị thông báo tiếng Việt rõ ràng. |

#### Luồng sự kiện chi tiết của `UC-AUT-01`

- **Luồng chính (Đăng nhập, hiển thị theo vai trò & truy cập chức năng hợp lệ):**
  1. Người dùng truy cập `/login` (hoặc truy cập trực tiếp một URL bảo vệ và được chuyển hướng `302` về `/login`).
  2. Hệ thống hiển thị biểu mẫu đăng nhập (`auth/login.html`) kèm token CSRF ẩn (`_csrf`).
  3. Người dùng nhập `username` và `password`, sau đó nhấn **Đăng nhập**.
  4. Máy chủ xác nhận token CSRF hợp lệ và tiếp nhận yêu cầu `POST /login`.
  5. Spring Security phối hợp Salespoint (`UserDetailsService` / `UserAccountManagement`) tìm tài khoản theo `username`, xác minh tài khoản đang hoạt động (`isEnabled() == true`) và đối chiếu mật khẩu nhập vào với mật khẩu băm BCrypt trong CSDL (`NFR-02`).
  6. Xác thực thành công: hệ thống tái sinh mã định danh phiên (`changeSessionId`), lưu `SecurityContext` kèm danh sách `Role` (`ROLE_CUSTOMER` hoặc các quyền nội bộ `ROLE_MANAGER` và/hoặc `ROLE_STAFF`) và cookie phiên `HttpOnly`.
  7. Hệ thống điều hướng người dùng tới trang đích theo vai trò (xem `AF-3`) hoặc `SavedRequest` hợp lệ (xem `AF-4`).
  8. Giao diện (`fragments/layout.html`) hiển thị thanh điều hướng thích ứng theo vai trò qua `sec:authorize`.
  9. Khi người dùng chọn một chức năng trong menu hoặc gửi form thao tác, máy chủ tiếp tục kiểm tra đầy đủ 03 lớp quyền (`SecurityConfig` URL rules → `@PreAuthorize` → kiểm tra sở hữu dữ liệu ở Service nếu có) trước khi xử lý nghiệp vụ và trả kết quả.

- **Luồng thay thế (Alternative Flows):**
  - **`AF-1` — Đăng xuất khỏi hệ thống (khi đã đăng nhập):**
    1. Người dùng nhấn nút **Đăng xuất** trên thanh điều hướng (form `POST /logout` có sẵn token `_csrf`).
    2. Máy chủ xác minh token CSRF, hủy `HttpSession`, xóa `SecurityContext` và xóa cookie `JSESSIONID`.
    3. Hệ thống chuyển hướng về `/login?logout` và hiển thị thông báo *"Bạn đã đăng xuất thành công"* (`login.html:13`).
  - **`AF-2` — Người dùng đã đăng nhập truy cập lại `/login` (tại Bước 1):**
    1. Máy chủ nhận thấy phiên hiện tại đã được xác thực hợp lệ.
    2. `AuthController` tự động chuyển hướng người dùng về trang đích mặc định theo vai trò (không hiển thị lại biểu mẫu đăng nhập).
  - **`AF-3` — Điều hướng trang đích khác nhau theo vai trò (tại Bước 7):**
    1. Nếu tài khoản chỉ có `MANAGER` → điều hướng về `/products` (Quản lý sản phẩm).
    2. Nếu tài khoản chỉ có `STAFF` hoặc `CUSTOMER` → điều hướng về `/catalog` (Danh mục & Bán hàng).
    3. Nếu tài khoản có **cả hai vai trò** `MANAGER` và `STAFF` → điều hướng về **`/`** (`D2`) với đầy đủ liên kết của cả hai cụm trên thanh điều hướng.
  - **`AF-4` — Tiếp tục URL bảo vệ đã yêu cầu trước khi đăng nhập (`SavedRequest`, tại Bước 7):**
    1. Người dùng trước đó truy cập trực tiếp một URL bảo vệ (vd: `/orders`) khi chưa đăng nhập nên bị chuyển về `/login`.
    2. Sau khi đăng nhập thành công, hệ thống kiểm tra URL nội bộ đã lưu và chuyển hướng tới đó. Nếu tài khoản vừa đăng nhập không có quyền với URL đó (vd: `STAFF` quay lại `/products/new`), máy chủ chặn tại Bước 9 và trả `403 Forbidden`.

- **Luồng ngoại lệ (Exception Flows):**
  - **`EF-1` — Sai tên đăng nhập hoặc mật khẩu (tại Bước 5):**
    - Nếu không tìm thấy `username` hoặc mật khẩu băm không khớp, máy chủ không tạo phiên xác thực, chuyển hướng về `/login?error` và hiển thị thông báo chung *"Tên đăng nhập hoặc mật khẩu không chính xác"* (không tiết lộ tài khoản có tồn tại hay không).
  - **`EF-2` — Tài khoản bị vô hiệu hóa (tại Bước 5):**
    - Nếu tìm thấy tài khoản nhưng `UserAccount.isEnabled() == false`, máy chủ từ chối đăng nhập, không tạo phiên; `AuthenticationFailureHandler` tùy chỉnh bắt `DisabledException` và chuyển hướng về `/login?disabled` kèm thông báo *"Tài khoản đã bị vô hiệu hóa, vui lòng liên hệ quản lý cửa hàng"* *(xem `GAP-06` tại Mục 3.2.2)*.
  - **`EF-3` — Bỏ trống tên đăng nhập hoặc mật khẩu (tại Bước 3–4):**
    - Biểu mẫu HTML `required` cảnh báo trên trình duyệt; nếu người dùng bỏ qua kiểm tra client và gửi request rỗng, máy chủ từ chối xác thực, chuyển hướng về `/login?error` (kèm thông báo nhập đầy đủ thông tin) và không gây lỗi `500`.
  - **`EF-4` — Phiên làm việc hết hạn / không hợp lệ (tại Bước 9):**
    - Khi người dùng không thao tác quá `server.servlet.session.timeout` (mục tiêu `30m`) hoặc session bị hủy, request tiếp theo tới URL bảo vệ bị chuyển hướng về `/login?expired` kèm thông báo *"Phiên làm việc đã hết hạn, vui lòng đăng nhập lại"*.
  - **`EF-5` — Truy cập trực tiếp URL hoặc gửi request `POST` vượt quyền (`BR-09`, `NFR-03`, `D17`, tại Bước 9):**
    - Trường hợp **`STAFF`** hoặc **`CUSTOMER`** gửi `GET`/`POST` tới `/products/new`, `/products/{id}/edit`, `/products/{id}/deactivate`, `/inventory`, `/inventory/restock`, `/vouchers/**`; **hoặc** trường hợp **`MANAGER` thuần** gửi `GET`/`POST` tới `/cart/**`, `/sales/checkout`.
    - Lớp `SecurityConfig` và/hoặc `@PreAuthorize` chặn ngay tại máy chủ, trả mã HTTP **`403 Forbidden`**, hiển thị trang lỗi tiếng Việt `error/403.html` và **tuyệt đối không thay đổi dữ liệu**.
  - **`EF-6` — Thiếu hoặc sai token CSRF (tại Bước 4, `AF-1` hoặc Bước 9):**
    - Mọi yêu cầu `POST`/`PUT`/`PATCH`/`DELETE` (kể cả `/login`, `/logout` và thao tác quản trị/bán hàng) thiếu `_csrf` hoặc có token hết hạn/không khớp đều bị Spring Security từ chối với **`403 Forbidden`**, không thực hiện hành động và hiển thị hướng dẫn tải lại trang trước khi thử lại.

---

### 6.2. `UC-AUT-02` — Đăng ký tài khoản khách hàng (`D16`)

| Thành phần | Nội dung đặc tả |
| :--- | :--- |
| **Mã Use Case** | `UC-AUT-02` |
| **Tên Use Case** | Đăng ký tài khoản khách hàng |
| **Yêu cầu liên quan** | `FR-01`, `FR-02`, `BR-09`, `NFR-01`, `NFR-02`, `NFR-03`, `D16` |
| **Tác nhân chính** | Khách hàng mới chưa có tài khoản (khách vãng lai / `ACT-03` chưa đăng nhập) |
| **Tác nhân phụ** | Không có *(Salespoint `UserAccountManagement` và Spring Security là thành phần nội bộ)* |
| **Mô tả tóm tắt** | Cho phép khách hàng mới tự tạo tài khoản có duy nhất vai trò `CUSTOMER` thông qua `/register` để đăng nhập, mua hàng và tra cứu đơn hàng của mình (`A-07`). |
| **Tiền điều kiện** | 1. Người dùng chưa có phiên đăng nhập hợp lệ (`isAnonymous()`).<br>2. Hệ thống đang hoạt động và kết nối được CSDL bền vững (`H2 file` / `MySQL`). |
| **Hậu điều kiện** | - **Thành công:** Tài khoản mới được lưu bền vững với `username` chữ thường duy nhất, `firstname`/`lastname` tách từ `fullName`, `email` chữ thường duy nhất (`<<UK>>`), mật khẩu băm **BCrypt**, duy nhất vai trò `Role.of("CUSTOMER")` và `enabled = true`; chuyển hướng `302 → /login?registered`.<br>- **Thất bại / Bị chặn:** Không tạo bản ghi trong CSDL; hiển thị thông báo lỗi tiếng Việt rõ từng trường, giữ lại dữ liệu không nhạy cảm hợp lệ và xóa trắng hai ô mật khẩu. |

#### Luồng sự kiện chi tiết của `UC-AUT-02`

- **Luồng chính (Đăng ký tài khoản khách hàng thành công):**
  1. Khách hàng chưa đăng nhập chọn liên kết **Đăng ký** trên thanh điều hướng hoặc trên trang đăng nhập (gửi `GET /register`).
  2. Máy chủ xác nhận người dùng chưa đăng nhập và hiển thị biểu mẫu `auth/register.html` kèm token `_csrf`.
  3. Khách hàng nhập `username`, `fullName`, `email`, `password`, `confirmPassword` và nhấn **Đăng ký**.
  4. Máy chủ xác minh token `_csrf` và nhận yêu cầu `POST /register` (`CustomerRegistrationRequest`).
  5. `AuthController` kiểm tra ràng buộc DTO (`@Valid`): `username` dài 4–30 ký tự `[a-z0-9_-]` (sau khi chuẩn hóa chữ thường), `fullName` 2–100 ký tự, `email` đúng định dạng tối đa 150 ký tự, `password` 8–64 ký tự không chỉ khoảng trắng, `confirmPassword` khớp `password`.
  6. `AccountService.registerCustomer(...)` chuẩn hóa `username = trim().toLowerCase()`, `email = trim().toLowerCase()`, kiểm tra `userAccountManagement.findByUsername(normalizedUsername)` chưa tồn tại và kiểm tra `normalizedEmail` chưa tồn tại (duy nhất toàn hệ thống, khớp `USER_ACCOUNT.email <<UK>>`).
  7. `AccountService` tạo tài khoản qua `userAccountManagement.create(normalizedUsername, Password.UnencryptedPassword.of(rawPassword), normalizedEmail, Role.of("CUSTOMER"))` (băm BCrypt, gán cứng vai trò `CUSTOMER`), tách `fullName` gán vào `firstname`/`lastname`, đặt `enabled = true` và lưu qua `userAccountManagement.save(account)`.
  8. `AuthController` thực hiện chuyển hướng PRG **`302 → /login?registered`**; trang `/login` hiển thị thông báo *"Đăng ký tài khoản thành công, vui lòng đăng nhập."* và khách hàng có thể đăng nhập qua `UC-AUT-01`.

- **Luồng thay thế (Alternative Flows):**
  - **`AF-1` — Người dùng đã đăng nhập mở `GET /register` hoặc gửi `POST /register` (tại Bước 1 hoặc Bước 4):**
    - `AuthController` phát hiện phiên đã xác thực và chuyển hướng `302` về trang đích theo vai trò (`/products` cho `MANAGER`, `/catalog` cho `STAFF`/`CUSTOMER`, `/` cho `MANAGER + STAFF`), không hiển thị biểu mẫu và không tạo tài khoản mới.
  - **`AF-2` — Chuyển sang đăng nhập từ trang đăng ký (tại Bước 2):**
    - Khách hàng chọn liên kết *"Đã có tài khoản? Đăng nhập"* và chuyển sang `GET /login` (`UC-AUT-01`).

- **Luồng ngoại lệ (Exception Flows):**
  - **`EF-1` — Tên đăng nhập hoặc email đã tồn tại (kể cả khác hoa/thường hoặc trùng đồng thời, tại Bước 6–7):**
    - `findByUsername(normalizedUsername)` tìm thấy tài khoản (ví dụ `Customer1` trùng `customer1`), `email` đã được dùng bởi tài khoản khác (ví dụ `User@Example.com` trùng `user@example.com`), hoặc CSDL ném `DataIntegrityViolationException` do hai yêu cầu đăng ký song song → `AccountService` ném `DuplicateUsernameException` (nếu trùng `username`) hoặc `DuplicateEmailException` (nếu trùng `email`).
    - Máy chủ trả HTTP **`400`**, hiển thị lại `auth/register.html` kèm lỗi rõ trường tương ứng (*"Tên đăng nhập đã tồn tại, vui lòng chọn tên khác"* hoặc *"Email đã được sử dụng, vui lòng chọn email khác"*), giữ `username`/`fullName`/`email` và xóa trắng 2 ô mật khẩu; không tạo bản ghi trùng.
  - **`EF-2` — Dữ liệu không hợp lệ hoặc mật khẩu xác nhận không khớp (tại Bước 5):**
    - Vi phạm độ dài/định dạng `username`, `fullName`, `email`, `password` hoặc `confirmPassword != password` → máy chủ trả HTTP **`400`**, chỉ rõ từng trường lỗi bằng tiếng Việt, giữ lại dữ liệu không nhạy cảm hợp lệ và xóa trắng 2 ô mật khẩu.
  - **`EF-3` — Client cố chèn tham số leo thang vai trò (tại Bước 4 & Bước 7):**
    - Nếu request chứa tham số giả mạo như `role=MANAGER`, `roles=STAFF` hoặc `enabled=false` → DTO không bind các trường này và `AccountService` luôn gán cứng duy nhất `Role.of("CUSTOMER")` và `enabled = true`.
  - **`EF-4` — Thiếu hoặc sai token CSRF (tại Bước 4):**
    - Spring Security từ chối yêu cầu với HTTP **`403 Forbidden`** (`error/403.html`), không tạo tài khoản và yêu cầu tải lại biểu mẫu để nhận token mới.

---

### 6.3. `UC-ORD-01` — Tra cứu lịch sử & chi tiết đơn hàng

| Thành phần | Nội dung đặc tả |
| :--- | :--- |
| **Mã Use Case** | `UC-ORD-01` |
| **Tên Use Case** | Tra cứu lịch sử & chi tiết đơn hàng |
| **Yêu cầu liên quan** | `FR-12`, `FR-02`, `BR-08`, `BR-09`, `BR-10`, `EX05-BR07`, `A-07`, `NFR-03`, `NFR-04` |
| **Tác nhân chính** | Quản lý (`MANAGER`, gồm `MANAGER + STAFF`) xem toàn bộ (chỉ đọc). Nhân viên (`STAFF` thuần) và Khách hàng (`CUSTOMER`) chỉ xem đơn mình lập (`A-07`, `D17`). |
| **Tác nhân phụ** | Không có *(Salespoint `OrderManagement<BonsaiOrder>` và `BonsaiProduct`/`Voucher` chỉ đọc là thành phần nội bộ)* |
| **Mô tả tóm tắt** | Cho phép người dùng đã xác thực xem danh sách lịch sử đơn hàng đúng phạm vi vai trò và mở xem chi tiết từng đơn hàng, bao gồm bản chụp sản phẩm lúc bán (`OrderItemSnapshot`), đơn giá lúc bán, các dòng giảm giá âm `ChargeLine`, bản chụp voucher đã áp (`EX05-BR07`), trạng thái đơn và nhãn cảnh báo nếu sản phẩm/voucher hiện tại đã thay đổi hoặc ngừng hiệu lực. |
| **Tiền điều kiện** | 1. Người dùng đã đăng nhập hợp lệ với vai trò `MANAGER`, `STAFF` hoặc `CUSTOMER` (`FR-01`).<br>2. Hệ thống có kết nối CSDL bền vững (`H2 file` / `MySQL`) chứa dữ liệu đơn hàng `BonsaiOrder` *(có thể rỗng nếu chưa phát sinh giao dịch)*. |
| **Hậu điều kiện** | - **Thành công:** Hiển thị danh sách đơn hàng đúng phạm vi vai trò hoặc toàn bộ chi tiết bất biến của đơn hàng được chọn; **không** có bất kỳ dữ liệu nào bị chỉnh sửa (thao tác thuần chỉ đọc).<br>- **Thất bại / Bị chặn:** Không làm lộ thông tin đơn hàng thuộc người khác (`403 Forbidden`), trả `404 Not Found` khi không tìm thấy đơn, hoặc chuyển hướng `/login` khi chưa xác thực. |

#### Luồng sự kiện chi tiết của `UC-ORD-01`

- **Luồng chính (Xem danh sách lịch sử & mở xem chi tiết đơn hàng kèm snapshot & voucher):**
  1. Người dùng chọn mục **Lịch sử đơn hàng** (truy cập `GET /orders`).
  2. Máy chủ xác thực phiên đăng nhập và vai trò (`MANAGER`, `STAFF` hoặc `CUSTOMER` — `SecurityConfig` & `@PreAuthorize`).
  3. `OrderQueryService` xác định phạm vi truy vấn theo vai trò (`BR-09`, `A-07`, `D17`):
     - Nếu có vai trò `MANAGER` *(gồm `MANAGER + STAFF`)*: truy vấn toàn bộ đơn hàng (`orderManagement.findAll(pageable)`, mới nhất trước — `AF-1`).
     - Ngược lại (`STAFF` thuần hoặc `CUSTOMER`): truy vấn chỉ các đơn do chính tài khoản hiện tại tạo (`orderManagement.findBy(currentUser)` — `AF-2`).
  4. Hệ thống hiển thị trang danh sách lịch sử đơn hàng gồm **`orderCode`** (`GUID`), thời gian tạo (**`dd/MM/yyyy HH:mm:ss`**, `UTC+7`), người lập đơn (`creatorUsernameSnapshot`), **phương thức & trạng thái thanh toán (`paymentMethodType`, `paymentStatus`)**, trạng thái đơn (`COMPLETED`/`CANCELED`), tạm tính, tổng giảm giá, mã voucher (nếu có), tổng thanh toán cuối cùng, ô tìm kiếm `keyword`, bộ lọc `status` và phân trang (`20` đơn/trang).
  5. Người dùng nhấn **Xem chi tiết** trên một đơn hàng thuộc phạm vi của mình (`GET /orders/{orderId}`).
  6. `OrderQueryService` nạp đơn hàng qua `orderManagement.get(orderId)` và thực thi **kiểm tra quyền truy cập từng đơn (`A-07`, `D17`)**: xác nhận người dùng có vai trò `MANAGER` hoặc có `order.getUserAccountIdentifier().equals(currentUser.getId())`.
  7. Hệ thống dựng DTO chi tiết đơn hàng (chỉ đọc) trong transaction service:
     - Thông tin chung & thanh toán: **`orderCode`** (`GUID`), `orderId`, ngày giờ tạo (`dd/MM/yyyy HH:mm:ss`, `UTC+7`), người lập đơn (`creatorUsernameSnapshot`), **`paymentMethodType`**, **`paymentStatus`**, **`paymentReference`**, **`paymentDetailsSnapshot`** *(`cashReceived`/`changeAmount` cho `CASH`; chỉ 4 số cuối thẻ, không CVV cho `CREDIT_CARD`)*, **`paymentDueDate`** (nếu `PAY_LATER`), trạng thái `OrderStatus` và **`cancelReason`** *(nếu `CANCELED`)*.
     - Toàn bộ dòng hàng từ **`OrderItemSnapshot`** (`productCode`, `productName`, `packagingSpec`, `unitPriceAtSale`, `quantity`, `lineTotal` — `BR-08`), kèm kiểm tra đối chiếu chỉ đọc xem sản phẩm hiện tại còn `ACTIVE` hay đã `INACTIVE`.
     - Khối tổng hợp tiền & giảm giá: `subtotalAmount`, danh sách dòng giảm giá âm `ChargeLine` (`getDescription()`, `getPrice()`), `appliedVoucherCode`, `appliedVoucherSnapshot`, `appliedDiscountsSummary`, `totalDiscountAmount` và `payableTotal` (`Order.getTotal()`).
  8. Hệ thống hiển thị đầy đủ trang chi tiết đơn hàng (`order/detail.html`) kèm nút quay lại danh sách đơn.

- **Luồng thay thế (Alternative Flows):**
  - **`AF-1` — `MANAGER` (gồm `MANAGER + STAFF`) xem toàn bộ đơn hàng cửa hàng (tại Bước 3–4):**
    - Danh sách hiển thị giao dịch của **mọi nhân viên và khách hàng** kèm cột `Người lập đơn` và thông tin thanh toán rõ ràng; Quản lý có thể mở xem chi tiết bất kỳ đơn nào ở chế độ chỉ đọc.
  - **`AF-2` — `STAFF` thuần hoặc `CUSTOMER` xem danh sách đơn hàng của riêng mình (tại Bước 3–4):**
    - Hệ thống luôn lọc theo `currentUser` ở máy chủ; đơn của người khác không bao giờ xuất hiện trong danh sách hoặc bộ đếm phân trang.
  - **`AF-3` — Tìm kiếm từ khóa & lọc trạng thái đơn (`D9`, `D11`, `D17`, tại Bước 4):**
    - Người dùng nhập từ khóa `keyword` (tìm theo `orderCode`/`orderId`; **`MANAGER`** tìm thêm theo `creatorUsernameSnapshot`) và/hoặc chọn trạng thái bền vững (`COMPLETED`, `CANCELED`) qua `GET /orders?status=...&keyword=...`.
    - `OrderQueryService` gọi trực tiếp `OrderManagement<BonsaiOrder>` (cưỡng chế phạm vi `currentUser` đối với `STAFF` thuần và `CUSTOMER`), trả về tập đơn phù hợp và giữ nguyên tiêu chí đã nhập/chọn.
    - *(Ghi chú phạm vi: đây là tiện ích lọc/tìm kiếm cơ bản, **không** phải chức năng mở rộng `EX-01` lọc theo khoảng thời gian.)*
  - **`AF-4` — Xem đơn hàng chứa sản phẩm hiện tại đã đổi tên/giá hoặc đã `Ngừng kinh doanh` (`INACTIVE`) (tại Bước 7–8):**
    - Hệ thống vẫn hiển thị đúng `productCode`, `productName`, `packagingSpec`, `unitPriceAtSale` và `lineTotal` đã chụp trong `OrderItemSnapshot` (`BR-08`), **không** lấy giá/tên mới ghi đè.
    - Nếu đối chiếu thấy `BonsaiProduct` hiện ở trạng thái `INACTIVE`, hiển thị thêm nhãn phụ *"Sản phẩm hiện đã ngừng kinh doanh"*.
  - **`AF-5` — Xem đơn hàng có voucher mà hiện tại voucher đã bị sửa hoặc vô hiệu hóa (tại Bước 7–8):**
    - Hệ thống vẫn giữ nguyên số tiền giảm trong `ChargeLine` âm, `appliedVoucherCode`, `appliedVoucherSnapshot`, `totalDiscountAmount` và `payableTotal` của đơn hàng cũ (`EX05-BR07`).
    - Nếu đối chiếu thấy voucher hiện không còn `active` hoặc thông số đã thay đổi, hiển thị chú thích nhỏ *"Voucher hiện đã thay đổi/ngừng áp dụng — giá trị đơn cũ được bảo toàn"*.
  - **`AF-6` — Chuyển trang danh sách lịch sử đơn hàng (tại Bước 4):**
    - Người dùng nhấn chuyển trang (`?page=...&size=...`); hệ thống giữ nguyên trạng thái lọc `status` (nếu có) và phạm vi quyền vai trò hiện tại.

- **Luồng ngoại lệ (Exception Flows):**
  - **`EF-1` — `STAFF` thuần hoặc `CUSTOMER` cố truy cập chi tiết đơn hàng của người khác (`A-07`, `BR-09`, `D17`, tại Bước 6):**
    - Khi `STAFF` thuần hoặc `CUSTOMER` sửa URL thành `GET /orders/{otherOrderId}`, `OrderQueryService` phát hiện `order.getUserAccountIdentifier()` khác `currentUser.getId()` và ném `AccessDeniedException`.
    - Máy chủ trả **`403 Forbidden`** (`error/403.html`), hiển thị thông báo *"Bạn không có quyền xem đơn hàng này"* và **không để lộ** bất kỳ dữ liệu nào của đơn hàng đó.
  - **`EF-2` — Không tìm thấy đơn hàng hoặc mã đơn sai định dạng (tại Bước 5–6):**
    - Nếu `{orderId}` sai định dạng UUID/identifier hoặc `orderManagement.get(orderId)` trả về rỗng → `GlobalExceptionHandler` trả **`404 Not Found`** (`error/404.html`) kèm thông báo *"Không tìm thấy đơn hàng yêu cầu"*, không gây lỗi hệ thống `500`.
  - **`EF-3` — Người dùng chưa đăng nhập hoặc hết phiên làm việc (tại Bước 2 hoặc Bước 5):**
    - `SecurityConfig` chặn truy cập và chuyển hướng **`302` về `/login`** (hoặc `/login?expired` nếu phiên cũ đã hết hạn; `401 Unauthorized` nếu sau này có API/AJAX JSON).
  - **`EF-4` — Tham số query lọc `status` hoặc phân trang không hợp lệ (tại Bước 3–4 / `AF-3`):**
    - Nếu người dùng sửa URL thành `status=INVALID`, `page=-1` hoặc `size=0`/`9999`, máy chủ xử lý an toàn (quay về giá trị mặc định hợp lệ hoặc thông báo lỗi tham số đầu vào), không phát sinh `500`.
  - **`EF-5` — Không có đơn hàng nào trong phạm vi hoặc ở trạng thái lọc (tại Bước 4):**
    - Hiển thị danh sách trống kèm thông báo tiếng Việt rõ ràng (*"Chưa có đơn hàng nào"* hoặc *"Không có đơn hàng nào ở trạng thái đã chọn"*), giữ nguyên giá trị lọc để người dùng quay lại `"Tất cả"`.

---

## 7. Ma trận truy vết & Kịch bản kiểm thử đề xuất (`TC-AUT-*`, `TC-ORD-*`, `TC-NFR-*`)

> **Lưu ý trung thực về hiện trạng kiểm thử:** Các ca kiểm thử dưới đây là **đặc tả kế hoạch kiểm thử** phục vụ giai đoạn cài đặt và bộ kiểm thử `D04` (chưa phải kết quả đã thực thi). Hiện dự án mới có `02` smoke test nền tảng trong [BonsaicareApplicationTests.java](../../src/test/java/com/oosd/bonsaicare/BonsaicareApplicationTests.java) (`contextLoadsWithSalespoint`, `publicViewsRenderSuccessfully`).

| Mã TC | Loại kiểm thử | Mô tả kịch bản kiểm thử | Yêu cầu / BR / NFR | Use Case / Luồng | Kết quả mong đợi |
| :--- | :---: | :--- | :--- | :--- | :--- |
| **`TC-AUT-01`** | `MockMvc` | Đăng nhập bằng tài khoản `MANAGER` hợp lệ (có CSRF) | `FR-01`, `NFR-02` | `UC-AUT-01` (Chính, `AF-3`) | `302` về trang đích quản lý (`/products`), menu hiển thị mục quản trị, ẩn mục giỏ hàng/bán |
| **`TC-AUT-02`** | `MockMvc` | Đăng nhập bằng tài khoản `STAFF` hợp lệ (có CSRF) | `FR-01`, `NFR-02` | `UC-AUT-01` (Chính, `AF-3`) | `302` về trang đích bán hàng (`/catalog`), menu hiển thị mục bán hàng, ẩn mục quản trị |
| **`TC-AUT-03`** | `MockMvc` | Đăng xuất qua `POST /logout` có CSRF (và thử `GET /logout`) | `FR-01`, `NFR-02` | `UC-AUT-01` (`AF-1`) | `POST /logout` hủy session, redirect `/login?logout` kèm thông báo; `GET /logout` bị từ chối (`405`) |
| **`TC-AUT-04`** | `MockMvc` | Đã đăng nhập và truy cập lại `GET /login` | `FR-01` | `UC-AUT-01` (`AF-2`) | Tự động `302` chuyển hướng về trang đích theo vai trò |
| **`TC-AUT-05`** | `MockMvc` | Đăng nhập sai mật khẩu hoặc tên đăng nhập không tồn tại | `FR-01`, `NFR-02` | `UC-AUT-01` (`EF-1`) | `302 /login?error`, thông báo chung không lộ username tồn tại, không tạo session |
| **`TC-AUT-06`** | `Integration` | Đăng nhập bằng tài khoản bị vô hiệu hóa (`isEnabled() == false`) | `FR-01`, `NFR-02` | `UC-AUT-01` (`EF-2`) | Từ chối đăng nhập, `302 /login?disabled` (qua `AuthenticationFailureHandler` tùy chỉnh), không tạo session, hiển thị thông báo tài khoản bị vô hiệu hóa |
| **`TC-AUT-07`** | `MockMvc` | Gửi `POST /login` với `username` hoặc `password` rỗng | `FR-01`, `NFR-01` | `UC-AUT-01` (`EF-3`) | Từ chối đăng nhập, chuyển hướng `/login?error`, không gây lỗi `500` |
| **`TC-AUT-08`** | `MockMvc` | Gửi request vào `/orders` khi phiên đã hết hạn / chưa đăng nhập | `FR-01`, `FR-02`, `NFR-03` | `UC-AUT-01` (`EF-4`), `UC-ORD-01` (`EF-3`) | `302` chuyển hướng `/login` (hoặc `/login?expired`), không trả dữ liệu đơn |
| **`TC-AUT-09`** | `MockMvc` | **`STAFF`** truy cập trực tiếp `GET /products/new`, `POST /products`, `POST /inventory/restock`, `POST /vouchers` | `FR-02`, `BR-09`, `NFR-03`, M10.2 | `UC-AUT-01` (`EF-5`) | 100% trả **`403 Forbidden`** (`error/403`), dữ liệu sản phẩm/kho/voucher không đổi |
| **`TC-AUT-10`** | `MockMvc` | **`MANAGER` thuần** gửi `GET /cart`, `POST /cart/items`, `POST /cart/voucher`, `POST /sales/checkout` | `FR-02`, `BR-09`, `PAY-BR01`, `D1`, `D17` | `UC-AUT-01` (`EF-5`) | 100% trả **`403 Forbidden`** (`error/403`), không tạo giỏ/đơn hay trừ kho |
| **`TC-AUT-11`** | `MockMvc` | Tài khoản được cấp đồng thời **`MANAGER` + `STAFF`** truy cập chức năng quản trị, `/catalog`, `/cart` (bán tại quầy bằng `CASH`/`CREDIT_CARD`/`BANK_TRANSFER_QR`) và `/orders` (toàn cửa hàng) | `BR-09`, `D17` | `UC-AUT-01` (`AF-3`), `UC-SAL-01` | Được phép quản trị, bán tại quầy (03 phương thức) và xem toàn bộ đơn hàng |
| **`TC-AUT-12`** | `MockMvc` | Gửi `POST /login`, `POST /logout`, `POST /products` thiếu hoặc sai token `_csrf` | `FR-01`, `NFR-02` | `UC-AUT-01` (`EF-6`) | 100% trả **`403 Forbidden`**, không có tác dụng phụ trên dữ liệu |
| **`TC-REG-01`** | `MockMvc` + `Integration` | Khách chưa đăng nhập gửi `POST /register` hợp lệ (kèm CSRF), sau đó đăng nhập và truy cập `/catalog`, `/cart`, `/orders` | `FR-01`, `FR-02`, `NFR-02`, `D16` | `UC-AUT-02` (Chính), `UC-AUT-01` | `302 /login?registered`; lưu `UserAccount` có duy nhất `ROLE_CUSTOMER`, `enabled = true`, password băm BCrypt; đăng nhập vào `/catalog` và chỉ xem đơn của mình (`A-07`) |
| **`TC-REG-02`** | `MockMvc` + `Integration` | Đăng ký trùng `username` (vd `Customer1` trùng `customer1`) hoặc trùng `email` (vd `User@Example.com` trùng `user@example.com`), kể cả 2 yêu cầu gửi đồng thời | `FR-01`, `NFR-04`, `D16` | `UC-AUT-02` (`EF-1`) | HTTP `400`, ném `DuplicateUsernameException` / `DuplicateEmailException`, không tạo bản ghi trùng, báo lỗi đúng trường, giữ `fullName`/`email`/`username`, xóa trắng mật khẩu |
| **`TC-REG-03`** | `MockMvc` | Đăng ký sai định dạng (`username` < 4 ký tự / có ký tự lạ, `fullName` rỗng, `email` sai, `password` < 8 ký tự, `confirmPassword` không khớp) | `FR-01`, `NFR-01`, `D16` | `UC-AUT-02` (`EF-2`) | HTTP `400`, chỉ rõ từng trường lỗi tiếng Việt, giữ trường không nhạy cảm hợp lệ, xóa trắng 2 ô mật khẩu |
| **`TC-REG-04`** | `MockMvc` | Người dùng đã đăng nhập (`CUSTOMER`, `STAFF`, `MANAGER`) gọi `GET /register` hoặc `POST /register` | `FR-01`, `BR-09`, `D16` | `UC-AUT-02` (`AF-1`) | `302` chuyển hướng về trang đích theo vai trò, không tạo tài khoản mới |
| **`TC-REG-05`** | `MockMvc` + `Integration` | Gửi `POST /register` chèn thêm `role=MANAGER` hoặc `roles=ADMIN,MANAGER`, rồi đăng nhập gọi `GET /products` | `FR-01`, `FR-02`, `BR-09`, `NFR-02`, `NFR-03`, `D16` | `UC-AUT-02` (`EF-3`) | Máy chủ bỏ qua tham số giả mạo, chỉ gán duy nhất `ROLE_CUSTOMER`; truy cập `/products` trả **`403 Forbidden`** |
| **`TC-REG-06`** | `MockMvc` | Gửi `POST /register` thiếu hoặc sai token `_csrf` | `FR-01`, `NFR-02`, `D16` | `UC-AUT-02` (`EF-4`) | Trả **`403 Forbidden`**, không tạo tài khoản |
| **`TC-ORD-01`** | `Integration` | **`MANAGER` (và `MANAGER + STAFF`)** truy cập `GET /orders` khi có đơn từ `staff1`, `staff2`, `customer1` và `customer2` | `FR-12`, `BR-09`, `D17` | `UC-ORD-01` (`AF-1`) | Xem đầy đủ đơn của toàn cửa hàng (chỉ đọc) kèm tên người lập và thông tin thanh toán |
| **`TC-ORD-02`** | `Integration` | **`staff1` (`STAFF` thuần)** và **`customer1` (`CUSTOMER`)** truy cập `GET /orders` khi có đơn của nhiều người dùng | `FR-12`, `BR-09`, `A-07`, `D17` | `UC-ORD-01` (`AF-2`) | Chỉ trả về các đơn do chính tài khoản đó tạo; không chứa đơn của người khác |
| **`TC-ORD-03`** | `MockMvc` + `Integration` | **`staff1`** mở `GET /orders/{orderIdCuaStaff2}` hoặc `customer1`; **`customer1`** mở `GET /orders/{orderIdCuaCustomer2}` | `FR-12`, `BR-09`, `A-07`, `NFR-03`, `D17` | `UC-ORD-01` (`EF-1`) | Trả **`403 Forbidden`** (`error/403`), không rò rỉ dữ liệu đơn của người khác |
| **`TC-ORD-04`** | `MockMvc` + `Integration` | **`MANAGER`** truy cập `GET /orders/{orderIdCuaStaff2}` và `GET /orders/{orderIdCuaCustomer2}` | `FR-12`, `BR-09`, `D17` | `UC-ORD-01` (Chính, `AF-1`) | Trả **`200 OK`**, hiển thị đầy đủ thông tin đơn hàng & bản chụp thanh toán (`cashReceived`/`changeAmount` cho `CASH`; chỉ 4 số cuối thẻ, không CVV) |
| **`TC-ORD-05`** | `MockMvc` | Truy cập `GET /orders/{idKhongTonTai}` và `GET /orders/abc-invalid-id` | `FR-12`, `NFR-01` | `UC-ORD-01` (`EF-2`) | Trả **`404 Not Found`** (`error/404`), không phát sinh `500` |
| **`TC-ORD-06`** | `Integration` | Xem chi tiết đơn cũ sau khi sản phẩm đã **đổi tên/giá** và chuyển **`INACTIVE`** | `FR-12`, `BR-08`, Câu 11 M18 | `UC-ORD-01` (`AF-4`) | Vẫn hiển thị đúng `OrderItemSnapshot` lúc bán (tên/quy cách/đơn giá cũ) + nhãn *"Đã ngừng kinh doanh"* |
| **`TC-ORD-07`** | `Integration` | Xem chi tiết đơn cũ có áp dụng voucher sau khi voucher đã bị **sửa tham số / tắt `active`** | `FR-12`, `EX05-BR07`, `BR-08` | `UC-ORD-01` (`AF-5`) | Giữ nguyên `ChargeLine` âm, `appliedVoucherCode`, `appliedVoucherSnapshot`, `payableTotal` + ghi chú thay đổi |
| **`TC-ORD-08`** | `Integration` | Lọc & tìm kiếm `GET /orders?status=CANCELED&keyword=<tiền_tố_GUID>` với `CUSTOMER`, `STAFF` và `MANAGER` (tìm thêm theo username cho `MANAGER`); thử `status=INVALID` & không có đơn | `FR-12`, `BR-09`, `D9`, `D11`, `D17` | `UC-ORD-01` (`AF-3`, `EF-4`, `EF-5`) | Trả đúng đơn `COMPLETED`/`CANCELED` trong phạm vi vai trò, hiện `paymentStatus` & `cancelReason` với đơn `CANCELED`; tham số sai không gây `500` |
| **`TC-CUS-04`** | `MockMvc` + `Integration` | `customer1` tìm đơn của `customer2`, mở trực tiếp đơn đó, truy cập `/products`, `/inventory`, `/vouchers` và thử gửi thay đổi với CSRF hợp lệ; `staff1` mở đơn của `staff2` | `FR-02`, `FR-12`, `A-07`, `BR-09`, `D17` | `UC-AUT-01`, `UC-ORD-01` | Không lộ đơn trong kết quả hay số đếm. Các yêu cầu trái quyền trả `403`, dữ liệu không đổi. Chỉ `MANAGER` xem được toàn bộ đơn |
| **`TC-CUS-05`** | `MockMvc` | Khách đăng nhập, lập giỏ và áp mã. Sau khi đăng xuất hoặc hết phiên, đăng nhập tài khoản khác trên cùng trình duyệt | `FR-01`, `FR-07`, `EX-05` | `UC-AUT-01`, `UC-SAL-01` | Khách vào `/catalog`. Phiên cũ không thể xác nhận mua. Phiên mới không có sản phẩm hoặc voucher từ phiên cũ. |
| **`TC-NFR-01`** | `Manual` + `MockMvc` | Kiểm tra giao diện tiếng Việt, responsive `1280px`/`768px`, số bước điều hướng `<= 3` và trang lỗi `403`/`404`/`500` không lộ stack trace | `NFR-01` | `UC-AUT-01`, `UC-ORD-01` | Đạt toàn bộ chỉ tiêu trải nghiệm và thông báo tiếng Việt thân thiện |
| **`TC-NFR-02`** | `Integration` + `Code Audit` | Kiểm tra cột `password` của bảng `UserAccount`, `payment_details_snapshot` của `BonsaiOrder` trong H2 và quét lịch sử/file Git | `NFR-02`, `PAY-BR03`, Mục 11 | `UC-AUT-01`, `UC-SAL-01` | 100% password băm BCrypt; `0` mật khẩu thật/bí mật/full số thẻ/CVV trong DB, log hoặc Git |
| **`TC-NFR-03`** | `Code Audit` + `MockMvc` | Rà soát `SecurityConfig`, `@EnableMethodSecurity`, `@PreAuthorize` và kiểm thử chéo `BR-09` | `NFR-03`, `BR-09` | Toàn bộ route `T01`–`T03` | 100% endpoint bảo vệ đủ các lớp theo ma trận `BR-09` |
| **`TC-NFR-04`** | `Manual` + `Integration` | Tạo dữ liệu (SP, nhập kho, đơn hàng, voucher), tắt ứng dụng và khởi động lại trên H2 file `./data/bonsaicare`; kiểm tra profile `mysql` | `NFR-04`, `A-09` | Liên phân hệ | 100% dữ liệu còn nguyên vẹn sau khởi động lại; không mất/trùng `DataInitializer`; tiền tệ chính xác |
| **`TC-NFR-05`** | `Code Audit` | Rà soát phân tầng `config/controller/dto/service/repository/model/exception` & `open-in-view` | `NFR-05` | Toàn dự án | Controller không chứa nghiệp vụ tính tiền/tồn kho/quyền dữ liệu; khớp UML `T06`/`T07` |
| **`TC-NFR-06`** | `Manual` | Clone sạch dự án sang thư mục/máy mới có JDK 25, chạy `.\mvnw.cmd spring-boot:run` theo `README.md` | `NFR-06` | Triển khai | Build & chạy sạch tại `http://localhost:8080`, không cần sửa mã nguồn |
| **`TC-NFR-07`** | `Automated Suite` | Chạy `.\mvnw.cmd test` trên toàn bộ test suite (`T01`–`T03`) bằng H2 in-memory | `NFR-07`, Mục 10.2 | Toàn dự án | `0` test thất bại; phủ 100% kịch bản bắt buộc Mục 10.2; mục tiêu `>= 75%` dòng mã tầng `service/` |

---

## 8. Đầu mối bàn giao & Điểm cần đồng bộ ở các Task sau

### 8.1. Bàn giao cho các Task tiếp theo

- **Cho `T04` (Dương — Use Case Diagram & Analysis Class Diagram tổng thể):**
  - Ánh xạ trực tiếp 03 Use Case của `T03`: **`UC-AUT-01`** (Đăng nhập/đăng xuất & phân quyền), **`UC-AUT-02`** (Đăng ký tài khoản khách hàng — `D16`) và **`UC-ORD-01`** (Tra cứu lịch sử & chi tiết đơn hàng).
  - **Ràng buộc quan trọng:** Không vẽ quan hệ tổng quát hóa `StoreManager --|> SalesStaff` trên Use Case Diagram vì theo `T00` Bảng 2 và `BR-09`, `MANAGER` không tự động có quyền `STAFF`. Theo `D17`, cả `SalesStaff` (bán tại quầy) và `Customer` (tự mua) đều nối tới giỏ hàng/checkout (`UC-SAL-01`) và áp voucher khi thanh toán (`EX-05b`); chỉ `StoreManager` thuần không nối tới `UC-SAL-01`. Theo `D16`, `Register Customer Account` (`UC-AUT-02`) chỉ nối riêng với `Customer`.
- **Cho `T06` (Vương — Component Diagram, Sequence Phân quyền – Tra cứu Đơn & tổng hợp Salespoint Mục 9):**
  - Dùng làm đầu vào trực tiếp để vẽ **Component Diagram** bổ sung cụm **`Payment Strategy Pipeline`** (`service.payment`) bên cạnh `Pricing Decorator Pipeline`.
  - Vẽ thêm **Sequence Diagram `UC-AUT-02`** (Đăng ký tài khoản khách hàng `t06_04`, gán cứng `CUSTOMER`, chống trùng & CSRF) và **Sequence Diagram `UC-ORD-01`** (`t06_05`, tra cứu lịch sử/chi tiết đơn hàng theo vai trò: `MANAGER` xem toàn cửa hàng vs `STAFF` thuần & `CUSTOMER` chỉ xem đơn của mình, `403` khi sai chủ sở hữu theo `A-07`).
  - Tổng hợp bảng ranh giới Salespoint (thay `Cash.CASH` bằng `PaymentMethod` & `BonsaiPaymentMethod`).
- **Đối với `T07` (Design Class Diagram tổng thể — đã đồng bộ `D12`, `D15`, `D16`, `D17`):**
  - Bổ sung cụm **Strategy Pattern** (`PaymentProcessor`, `PaymentStrategy`, **05 concrete strategies** gồm `CashPaymentStrategy`, `PaymentRequest` kèm `cashReceived`, `PaymentExecutionResult`, `QrPaymentPreview`, `BonsaiPaymentMethod`, `PaymentMethodType`, `PaymentStatus`, `InvalidPaymentException`), cùng `CustomerRegistrationRequest`, `DuplicateUsernameException`, `AccountService.registerCustomer(...)` và `AuthController.registerPage()`/`register(...)`.
- **Đối với `T08` (Review chéo & Chốt hồ sơ `D01`, `D02` — kết quả `/grill-me`, `D15`, `D16`, `D17` 20–21/12/2026):**
  1. Đã chốt bảng ánh xạ `BR-01..BR-10`, `PAY-BR01..PAY-BR06` và đồng bộ `TASK-1` Markdown.
  2. Đã chốt điều hướng sau đăng nhập: `MANAGER` → `/products`, `STAFF` hoặc `CUSTOMER` → `/catalog`, kiêm 2 vai trò → `/` (`D2`, `D15`, `D17`).
  3. Khởi tạo **06 tài khoản hoạt động mẫu** (`1 MANAGER`, `2 STAFF` `staff1`/`staff2`, `1 MANAGER+STAFF`, `2 CUSTOMER` `customer1`/`customer2`), mật khẩu qua biến môi trường `BONSAICARE_SEED_*_PASSWORD` (`NFR-02`), kết hợp tự đăng ký `CUSTOMER` tại `/register` (`D16`).
  4. Đã chốt giới hạn `/h2-console/**` theo profile dev, `error/403`, `404`, `500`, `session.timeout: 30m`, **`spring.jpa.open-in-view: false`**, **`Bootstrap 5`** + CSS tối thiểu, và thống nhất múi giờ **`UTC+7` (`Asia/Ho_Chi_Minh`)** định dạng **`dd/MM/yyyy HH:mm:ss`** (`D13`).

---

## 9. Bảng kiểm tra Tiêu chí chấp nhận (`T03`)

| STT | Tiêu chí chấp nhận trong Kế hoạch `T03` (`ke_hoach_giai_doan_dau.md`) | Vị trí đáp ứng trong tài liệu | Trạng thái |
| :---: | :--- | :--- | :---: |
| 1 | Đặc tả đầy đủ `FR-01`, `FR-02`, `FR-12`, `BR-09` (gồm phân tích khoảng cách hiện trạng `SecurityConfig.java` vs thiết kế đích) và toàn bộ `NFR-01` → `NFR-07` có chỉ tiêu đo lường | Mục 2, Mục 3.1 – 3.3, Mục 4.1 – 4.2 và Mục 5 | Đạt |
| 2 | Bảng phân quyền `BR-09` phủ đủ **100%** chức năng bắt buộc (`FR-01` → `FR-12`) và **02 chức năng mở rộng** (`EX-04`, `EX-05`), phân định rõ quyền `MANAGER`, `STAFF` và `CUSTOMER` (gồm `EX-05a` CRUD voucher vs `EX-05b` áp voucher, `/register` `D16`, phạm vi xem danh mục, `MANAGER` thuần không mặc định có quyền bán hàng, kiểm tra từng đơn `A-07` và mã lỗi `302`/`401` vs `403`) | Mục 4.1 | Đạt |
| 3 | Có đủ 03 bảng đặc tả Use Case chi tiết (`UC-AUT-01`, `UC-AUT-02`, `UC-ORD-01`) kèm tiền/hậu điều kiện, luồng chính, luồng thay thế và các luồng ngoại lệ *(đăng ký trùng username, sai định dạng, leo thang vai trò, sai thông tin đăng nhập, tài khoản vô hiệu hóa, bỏ trống, hết phiên, truy cập vượt quyền `403`, lỗi CSRF `403`, xem đơn người khác `403`, không tìm thấy đơn `404`, chưa đăng nhập `302 /login`)* | Mục 6.1 (`UC-AUT-01`), Mục 6.2 (`UC-AUT-02`) và Mục 6.3 (`UC-ORD-01`) | Đạt |
| 4 | Có ma trận truy vết kiểm thử (`TC-AUT-*`, `TC-REG-*`, `TC-ORD-*`, `TC-NFR-*`), ghi chú bàn giao (`T04`, `T06`, `T07`, `T08`) và không khẳng định sai về mã nguồn/kiểm thử chưa thực thi | Mục 7 và Mục 8 | Đạt |
