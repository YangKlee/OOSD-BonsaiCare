# OOSD-BonsaiCare — Hệ thống Quản lý Cửa hàng Sản phẩm Chăm sóc Cây cảnh

> **Đồ án môn học:** Phát triển phần mềm hướng đối tượng (Object-Oriented Software Development - OOSD)  
> **Đề tài số 25:** Quản lý cửa hàng sản phẩm chăm sóc cây cảnh  
> **Nền tảng:** Spring Boot MVC & Salespoint Framework

---

## 1. Bối cảnh bài toán

Một cửa hàng kinh doanh sản phẩm chăm sóc cây cảnh nhỏ cần xây dựng ứng dụng hỗ trợ quản lý danh mục sản phẩm, theo dõi tồn kho và xử lý hoạt động bán hàng. Hiện tại, các công việc như quản lý danh mục hàng hóa, ghi nhận nhập kho, lập đơn bán hàng và tra cứu lịch sử giao dịch thường được thực hiện thủ công hoặc bằng các công cụ rời rạc, dễ gây sai sót số lượng tồn kho và khó kiểm soát giao dịch.

Dự án **OOSD-BonsaiCare** được xây dựng nhằm:
- Cho phép **nhân viên bán hàng** (`STAFF`, gồm `MANAGER + STAFF`) bán tại quầy với **03 phương thức mô phỏng** (`CASH` tiền mặt tính tiền thối, `Thẻ tín dụng`, `Chuyển khoản QR`) qua **Strategy Pattern** (`D18`), ghi nhận tùy chọn tên và số điện thoại khách vãng lai trực tiếp trên đơn hàng. `STAFF` thuần chỉ xem đơn do mình lập (`A-07`). Xem [đặc tả yêu cầu](docs/SRS_BonsaiCare.md#use-cases).
- Cung cấp các chức năng quản trị cần thiết cho **người quản lý cửa hàng** (`MANAGER`) (quản lý danh mục sản phẩm, theo dõi và nhập thêm tồn kho kèm lịch sử phiếu nhập, quản lý voucher & chính sách ưu đãi theo ngưỡng đơn, tra cứu lịch sử đơn hàng toàn cửa hàng). Tài khoản `MANAGER` thuần không lập giỏ/thanh toán (`403`).
- Thể hiện đầy đủ quy trình phát triển phần mềm hướng đối tượng: tìm hiểu yêu cầu, phân tích nghiệp vụ, mô hình hóa bằng UML, thiết kế lớp và kiến trúc, cài đặt, kiểm thử và đánh giá sản phẩm.
- Ứng dụng **Salespoint Framework** cho các chức năng nền tảng của hệ thống bán hàng, đồng thời làm rõ phần do framework cung cấp, phần do nhóm tự thiết kế và cách các thành phần tương tác với nhau.

---

## 2. Thông tin đề tài đặc thù (Đề tài 25)

| Hạng mục | Nội dung |
|---|---|
| **Bối cảnh kinh doanh** | Quản lý cửa hàng sản phẩm chăm sóc cây cảnh |
| **Nhóm sản phẩm tiêu biểu** | Phân bón, đất trồng, bình tưới, dụng cụ cắt tỉa |
| **Thuộc tính đặc thù** | Loại cây phù hợp, quy cách đóng gói, hạn sử dụng |
| **Nghiệp vụ đặc thù** | Lọc sản phẩm theo **loại cây phù hợp**, **mục đích chăm sóc** hoặc **nhóm hàng** (`EX-04`); áp dụng **voucher khuyến mãi & ưu đãi tự động theo ngưỡng đơn hàng** bằng **Decorator Pattern** (`EX-05`); **03 phương thức thanh toán mô phỏng tại quầy** (`CASH`, `Thẻ tín dụng`, `Chuyển khoản QR`) bằng **Strategy Pattern** (`D18`) |

---

## 3. Phạm vi hệ thống

### 3.1. Phạm vi chức năng bắt buộc & 02 mở rộng đã chốt
1. **Xác thực và phân quyền** cho 02 vai trò nội bộ `MANAGER` và `STAFF` (hỗ trợ kiêm nhiệm `MANAGER + STAFF` — `D1`, `D18`). Chỉ `STAFF` (gồm `MANAGER + STAFF`) sử dụng giỏ hàng và thanh toán tại quầy; `MANAGER` thuần bị chặn `403` tại `/cart/**` và `POST /sales/checkout`. Theo thiết kế, `DataInitializer` tạo **04 tài khoản nội bộ mẫu** (`manager`, `staff1`, `staff2`, `owner`). Không làm tự đăng ký công khai, giao diện quản trị tài khoản `/users/**` hay xác thực/khôi phục mật khẩu qua email.
2. **Quản lý danh mục sản phẩm** (thêm, sửa, ngừng kinh doanh/mở bán lại có điều kiện, không xóa cứng; tra cứu theo mã/tên và lọc `EX-04` theo loại cây phù hợp, mục đích chăm sóc hoặc nhóm hàng; quản lý dữ liệu dạng chữ — không upload ảnh; hạn sử dụng bắt buộc với `Phân bón`, tùy chọn với `Đất trồng`, không áp dụng với `Bình tưới`/`Dụng cụ cắt tỉa`; khóa sửa `expiryDate`, `category`, `saleUnit`, `packagingSpec` khi đã có tồn kho hoặc giao dịch).
3. **Theo dõi và nhập thêm tồn kho** (ghi nhận phiếu nhập hàng `StockReceipt` số lượng dương kèm mã `GUID` (`UUID`), khóa đồng thời `PESSIMISTIC_WRITE`, xem lịch sử phiếu nhập bất biến; chặn nhập vào sản phẩm `INACTIVE` hoặc đã hết hạn; không làm điều chỉnh giảm tồn thủ công hay cảnh báo tồn kho tối thiểu `EX-03`).
4. **Tạo giỏ hàng, tính tiền và thực hiện giao dịch** (`STAFF`/`MANAGER + STAFF` bán tại quầy: thêm/cập nhật/xóa mặt hàng trong giỏ, chặn cứng khi vượt tồn ở giỏ, phát hiện thay đổi giá giữa chừng `PriceChangedException`, ghi nhận tùy chọn `customerName`/`customerPhone` của khách vãng lai, chọn 1 trong **03 phương thức thanh toán mô phỏng tại quầy** `CASH` / `CREDIT_CARD` / `BANK_TRANSFER_QR` theo **Strategy Pattern** ngay trên `/cart`, chuyển hướng PRG sau khi chốt đơn).
5. **Quản lý và áp dụng khuyến mãi `EX-05`** (`MANAGER` CRUD & bật/tắt `Voucher` + cấu hình trực tiếp chính sách ưu đãi tự động theo ngưỡng `OrderThresholdPolicy` trong CSDL qua `/vouchers`; `STAFF` áp tối đa `01` voucher xếp chồng với tối đa `01` ưu đãi ngưỡng qua **Decorator Pattern**).
6. **Ghi nhận đơn hàng và chi tiết đơn hàng** (mã đơn `GUID` (`UUID`), thông tin nhân viên lập đơn, thông tin khách vãng lai tùy chọn `customerName`/`customerPhone` nếu có, thời gian `UTC+7` định dạng `dd/MM/yyyy HH:mm:ss`, bản chụp dòng hàng bất biến, đơn giá, số lượng, giảm giá, tổng tiền; bản chụp thanh toán gồm `paymentMethodType`, `paymentStatus`, `paymentReference` (dạng `GUID`) và `paymentDetailsSnapshot` — `cashReceived`/`changeAmount` cho `CASH`; chỉ lưu 4 số cuối thẻ, không lưu CVV cho `CREDIT_CARD`; mã và nội dung chuyển khoản cho `BANK_TRANSFER_QR`; đơn thanh toán mô phỏng thất bại được lưu trạng thái `CANCELED`, `paymentStatus = FAILED` kèm `cancelReason` với biến động tồn kho ròng bằng `0`).
7. **Tra cứu lịch sử đơn hàng** (xem danh sách có tìm kiếm mã đơn, riêng `MANAGER` có thể tìm theo tên đăng nhập người lập, lọc trạng thái `COMPLETED`/`CANCELED`, phân trang `20`/trang và xem chi tiết từng đơn; `STAFF` thuần chỉ xem đơn mình lập — `A-07`, `MANAGER` gồm `MANAGER + STAFF` xem toàn cửa hàng chỉ đọc).
8. **Kiểm tra tính hợp lệ của giao dịch**, đặc biệt là kiểm tra **số lượng tồn kho**, **trạng thái kinh doanh**, **hạn sử dụng**, **giá mới nhất** và **voucher** trước khi xác nhận đơn hàng.
9. **Lưu trữ dữ liệu bền vững** để có thể truy xuất lại sau khi khởi động lại ứng dụng.

### 3.2. Giả định
- Hệ thống phục vụ một cửa hàng hoặc một điểm bán duy nhất.
- Sản phẩm có giá bán được quản lý trực tiếp trong hệ thống.
- Đơn hàng được thanh toán mô phỏng (mock) theo **03 phương thức tại quầy** (`CASH`, `Thẻ tín dụng`, `Chuyển khoản QR` — `D18`), không kết nối cổng thanh toán hay vận chuyển thật.
- Dữ liệu được lưu trữ bền vững bằng cơ sở dữ liệu quan hệ (mặc định dùng H2 dạng file cục bộ `./data/bonsaicare`; hỗ trợ chuyển sang MySQL qua profile `mysql`).
- Hệ thống có thể khởi tạo dữ liệu mẫu để phục vụ trình diễn và kiểm thử.
- Các quy trình phức tạp như mua hàng từ nhà cung cấp, vận chuyển, kế toán chuyên sâu hoặc quản lý nhiều chi nhánh không thuộc phạm vi bắt buộc.
- Mọi giả định bổ sung trong quá trình phát triển sẽ được ghi nhận đầy đủ trong báo cáo đồ án; không loại bỏ bất kỳ chức năng bắt buộc nào.

---

## 4. Kiến trúc hệ thống & Vai trò của Salespoint Framework

Ứng dụng tuân theo kiến trúc **Spring Boot MVC** kết hợp **Salespoint Framework** (`@EnableSalespoint`).

### 4.1. Phân tách trách nhiệm: Framework vs. Nhóm phát triển

| Thành phần / Chức năng | Salespoint Framework cung cấp | Nhóm thiết kế & phát triển |
|---|---|---|
| **Tài khoản & Phân quyền** | `UserAccount`, `UserAccountManagement`, `Role`, `Password`, tích hợp Spring Security (`UserDetailsService`, `BCryptPasswordEncoder`) | Định nghĩa 02 vai trò nội bộ `MANAGER` / `STAFF` (`STAFF` gồm `MANAGER + STAFF` bán tại quầy, `MANAGER` thuần bị `403` tại `/cart/**` và xem toàn bộ đơn, `STAFF` thuần chỉ xem đơn mình lập), cấu hình phân quyền 3 lớp (`SecurityConfig`), màn hình đăng nhập & `DataInitializer` (seed 04 tài khoản nội bộ mẫu: `manager`, `staff1`, `staff2`, `owner`; không mở tự đăng ký công khai hay UI CRUD `/users/**`) |
| **Danh mục sản phẩm** | Lớp nền `Product`, repository `Catalog<BonsaiProduct>`, giá tiền kiểu `MonetaryAmount` (JavaMoney) | Thực thể đặc thù `BonsaiProduct` (dữ liệu chữ, không upload ảnh) bổ sung mã SP bất biến, nhóm hàng, đơn vị bán, quy cách, loại cây phù hợp (`GENERAL` độc lập), mục đích chăm sóc, hạn sử dụng (`FERTILIZER` bắt buộc, `SOIL` tùy chọn, dụng cụ `null`); lọc `EX-04` theo loại cây / mục đích / nhóm hàng |
| **Tồn kho** | `UniqueInventory`, `UniqueInventoryItem`, `Quantity`, tự động trừ/hoàn tồn theo sự kiện đơn (`InventoryListeners` → `InventoryManagement`) | Nghiệp vụ nhập thêm hàng số lượng dương (`FR-06`) kèm phiếu `StockReceipt` bất biến (`receiptNumber` dạng `GUID`), khóa đồng thời `PESSIMISTIC_WRITE` cho cả nhập hàng và thanh toán, kiểm tra tồn khả dụng trước checkout; giao diện quản lý kho |
| **Khuyến mãi (`EX-05`)** | `ChargeLine` (dòng giảm giá âm) | Thực thể `Voucher`, `OrderThresholdPolicy` (cấu hình 1 dòng trong DB, mặc định đơn từ `500.000 đ` giảm `20.000 đ`), cụm **Decorator Pattern** (`service.pricing`), giao diện quản lý tại `/vouchers` (`VoucherController` + `VoucherService`) |
| **Thanh toán mô phỏng (`D18`)** | Lớp nền trừu tượng `PaymentMethod` (`Serializable`, `ValueObject`) | `BonsaiPaymentMethod extends PaymentMethod`, enum `PaymentMethodType` (`CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`), `PaymentStatus` (`PAID`, `FAILED`), `InvalidPaymentException`, cụm **Strategy Pattern** (`service.payment`: `PaymentProcessor`, `PaymentStrategy`, 03 concrete strategies gồm `CashPaymentStrategy`, `PaymentRequest` kèm `cashReceived`, `customerName`, `customerPhone`, `PaymentExecutionResult`, `QrPaymentPreview`) |
| **Giỏ hàng & Đơn hàng** | `Cart`, `CartItem`, `Order`, `OrderLine`, `OrderManagement<BonsaiOrder>`, `OrderStatus`, `BusinessTime` (`UTC+7`, `Asia/Ho_Chi_Minh`) | `CartController` gộp xử lý giỏ hàng & `POST /sales/checkout` (`@SessionAttributes({"cart", "appliedVoucherCode", "qrTransferReference"})`, cho `STAFF`), `SalesService` kiểm tra tồn/giá (`PriceChangedException`)/hạn/voucher/thanh toán (`InvalidPaymentException`), PRG redirect sau khi chốt đơn; `BonsaiOrder` (`orderCode` dạng `GUID`, `customerName`/`customerPhone` tùy chọn, `OrderItemSnapshot`, các trường bản chụp thanh toán, lưu `CANCELED` khi thanh toán mô phỏng thất bại với tồn kho ròng `= 0`), `OrderQueryService` tra cứu/tìm kiếm/lọc trạng thái đơn |
| **Giao diện & Luồng MVC** | Tích hợp Spring Web MVC & Thymeleaf | 06 Controller mỏng, 06 Service nghiệp vụ, 04 Repository tùy chỉnh, DTO/Form validation, giao diện Thymeleaf + **Bootstrap 5** + CSS tùy chỉnh tối thiểu (`style.css`) và xử lý ngoại lệ tập trung |

### 4.2. Tương tác giữa các tầng

```text
Browser (Thymeleaf View)
   │  HTTP Request / Form Submit
   ▼
Controller (com.oosd.bonsaicare.controller)   ◄── Validate DTO (dto/)
   │  Gọi nghiệp vụ
   ▼
Service (com.oosd.bonsaicare.service)         ◄── Kiểm tra tồn kho, lọc sản phẩm, xử lý bán hàng
   │  Gọi Repository & API Salespoint
   ▼
Repository & Salespoint Modules
  ├── Custom JPA / Catalog / Inventory Repositories (repository/)
  └── Salespoint Framework (UserAccountManagement, Catalog, UniqueInventory, OrderManagement, Cart)
   │  ORM / JPA (Hibernate)
   ▼
Database (H2 File / MySQL)
```

---

## 5. Công nghệ sử dụng

- **Ngôn ngữ:** Java 25
- **Framework nền tảng:** Spring Boot 4.2.0 (Spring Web MVC, Spring Security, Spring Data JPA, Validation)
- **Domain Framework:** Salespoint Framework 11.0.0 (`de.tudresden.inf.st:salespoint-framework`)
- **View Engine & UI:** Thymeleaf + Thymeleaf Layout Dialect + Thymeleaf Spring Security Extras + **Bootstrap 5** (kèm CSS tùy chỉnh `style.css`; khuyến nghị WebJars hoặc asset cục bộ để chạy offline)
- **Múi giờ & Định dạng thời gian:** **`UTC+7` (`Asia/Ho_Chi_Minh`)** thiết lập ngay khi khởi động ứng dụng; ngày giờ hiển thị **`dd/MM/yyyy HH:mm:ss`**, ngày thuần (hạn sử dụng) **`dd/MM/yyyy`**
- **Cơ sở dữ liệu:** H2 Database (lưu file cục bộ mặc định) & MySQL (`mysql-connector-j`, qua profile `mysql`)
- **Build & Test:** Apache Maven (Maven Wrapper `mvnw`), JUnit 5, Spring Boot Test

---

## 6. Cấu trúc thư mục (Chuẩn Spring Boot MVC)

```text
OOSD-BonsaiCare/
├── pom.xml                                  # Khai báo Maven, repository & dependency Salespoint Framework
├── mvnw / mvnw.cmd                          # Maven Wrapper
├── README.md                                # Tài liệu giới thiệu dự án
├── AGENTS.md                                # Quy tắc tra cứu tài liệu tiết kiệm token cho Agent
├── docs/                                    # Tài liệu quy trình phát triển OOSD
│   ├── README.md                            # Mục lục tài liệu dự án
│   ├── index/                               # Mục lục phân mảnh & CLI lookup tối ưu token cho Agent
│   ├── SRS_BonsaiCare.md                    # Đặc tả yêu cầu phần mềm (SRS) tổng hợp
│   ├── SDD_BonsaiCare.md                    # Tài liệu thiết kế phần mềm (SDD) tổng hợp
│   ├── design/                              # Thiết kế UI/UX Figma (.fig) & prototype HTML ngoại tuyến
│   ├── project/                             # Đề bài gốc & kế hoạch giai đoạn đầu
│   ├── requirements/                        # Phân tích yêu cầu & Use Case (T00–T03)
│   ├── uml/                                 # Sơ đồ UML (T04–T07, entity, images/, srs/)
│   ├── reports/                             # Biên bản rà soát chéo & chốt hồ sơ (T08)
│   └── archive/                             # Lưu trữ bản nháp .docx cũ của T00
└── src/
    ├── main/
    │   ├── java/com/oosd/bonsaicare/
    │   │   ├── BonsaicareApplication.java   # Entry point với @EnableSalespoint
    │   │   ├── config/                      # Cấu hình hệ thống
    │   │   │   ├── SecurityConfig.java      # Cấu hình Spring Security + Salespoint UserDetailsService
    │   │   │   └── WebMvcConfig.java        # Cấu hình view controller & Web MVC
    │   │   ├── controller/                  # Spring MVC Controllers xử lý request & trả về View
    │   │   ├── model/                       # Domain models, entities (kế thừa Salespoint Product...), enums
    │   │   ├── repository/                  # Spring Data JPA & Salespoint Catalog/Inventory repositories
    │   │   ├── service/                     # Tầng nghiệp vụ (bán hàng, tồn kho, lọc sản phẩm, tài khoản)
    │   │   ├── dto/                         # Form objects / DTO & ràng buộc validation
    │   │   └── exception/                   # Ngoại lệ nghiệp vụ & GlobalExceptionHandler
    │   └── resources/
    │       ├── application.yaml             # Cấu hình mặc định (H2 persistent file ./data/bonsaicare)
    │       ├── application-mysql.yaml       # Cấu hình kết nối MySQL (profile mysql)
    │       ├── static/
    │       │   ├── css/                     # Stylesheets (style.css ghi đè tối thiểu trên Bootstrap 5)
    │       │   ├── js/                      # Client-side scripts
    │       │   └── images/                  # Hình ảnh giao diện chung (không hỗ trợ upload ảnh sản phẩm)
    │       └── templates/
    │           ├── index.html               # Trang chủ (hiển thị lối tắt theo vai trò)
    │           ├── fragments/               # Layout & thành phần dùng chung (layout.html, Bootstrap 5)
    │           ├── auth/                    # Giao diện đăng nhập (login.html)
    │           ├── catalog/                 # Quản lý & lọc danh mục sản phẩm (FR-03, FR-04, EX-04)
    │           ├── inventory/               # Theo dõi tồn kho & phiếu nhập (FR-05, FR-06)
    │           ├── voucher/                 # Quản lý Voucher & OrderThresholdPolicy (EX-05)
    │           ├── cart/                    # Giỏ hàng & khối chọn 03 phương thức thanh toán mô phỏng tại quầy (FR-07..FR-11, D18)
    │           ├── order/                   # Lịch sử đơn hàng, tìm kiếm & chi tiết đơn (FR-12)
    │           ├── user/                    # Thư mục dự phòng (không thuộc phạm vi CRUD bắt buộc)
    │           └── error/                   # Trang hiển thị lỗi tiếng Việt (403, 404, 500)
    └── test/
        ├── java/com/oosd/bonsaicare/
        │   ├── BonsaicareApplicationTests.java
        │   ├── controller/                  # Kiểm thử tầng Web MVC (MockMvc)
        │   ├── service/                     # Kiểm thử nghiệp vụ (Unit/Integration test)
        │   └── repository/                  # Kiểm thử truy xuất dữ liệu
        └── resources/
            └── application.yaml             # Cấu hình H2 in-memory dành riêng cho test
```

---

## 7. Hướng dẫn cài đặt và chạy dự án

### 7.1. Yêu cầu môi trường
- **JDK 25** trở lên (`java -version`).
- Kết nối Internet ở lần build đầu tiên để Maven tải dependency từ Maven Central và repository chính thức của Salespoint (`https://www.st.inf.tu-dresden.de/SalesPoint/repository`).
- *(Tùy chọn)* **MySQL 8+** nếu chạy với profile `mysql`.

### 7.2. Chạy ứng dụng (Mặc định dùng H2 lưu file cục bộ)
Trên Windows (PowerShell / CMD):
```powershell
.\mvnw.cmd spring-boot:run
```
Trên macOS / Linux:
```bash
./mvnw spring-boot:run
```
Sau khi khởi động thành công:
- Ứng dụng chạy tại: `http://localhost:8080`
- H2 Console (chỉ bật ở cấu hình mặc định): `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/bonsaicare`, user: `sa`, password rỗng).
- Dữ liệu được lưu tại thư mục `./data/` nên vẫn được giữ nguyên sau khi khởi động lại ứng dụng.

### 7.3. Chạy ứng dụng với MySQL 8+
Đảm bảo dịch vụ **MySQL 8+** đang chạy và thiết lập thông tin kết nối qua biến môi trường (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`; mặc định `localhost:3306/BonsaiCare`, user `root`, mật khẩu rỗng). Khi chạy profile `mysql`, H2 Console bị tắt tự động (`spring.h2.console.enabled=false`) và `DataInitializer` yêu cầu đặt biến môi trường mật khẩu khởi tạo tài khoản mẫu (`BONSAICARE_SEED_*_PASSWORD`) — hoặc bật tường minh `BONSAICARE_SEED_ALLOW_DEMO_PASSWORDS=true` khi chạy demo cục bộ:

```powershell
# Thiết lập mật khẩu seed riêng (khuyến nghị)
$env:DB_URL = "jdbc:mysql://localhost:3306/BonsaiCare?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh&characterEncoding=UTF-8"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "<your-mysql-password>"
$env:BONSAICARE_SEED_MANAGER_PASSWORD = "<strong-manager-password>"
$env:BONSAICARE_SEED_STAFF1_PASSWORD = "<strong-staff1-password>"
$env:BONSAICARE_SEED_STAFF2_PASSWORD = "<strong-staff2-password>"
$env:BONSAICARE_SEED_OWNER_PASSWORD = "<strong-owner-password>"

.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=mysql"
```

*(Hoặc chỉ cho môi trường demo cục bộ trên máy cá nhân: đặt `$env:BONSAICARE_SEED_ALLOW_DEMO_PASSWORDS = "true"` để dùng chuỗi giả lập `<username>-dev-only`.)*

### 7.4. Tài khoản mẫu khởi tạo & Biến môi trường (`A-09`, `NFR-02`, `NFR-06`)
Khi khởi động lần đầu (lũy đẳng — không tạo trùng khi khởi động lại), `DataInitializer` tạo **04 tài khoản nội bộ mẫu** băm BCrypt qua Salespoint `UserAccountManagement`:

| Tên đăng nhập | Vai trò | Phạm vi thao tác | Biến môi trường mật khẩu | Mật khẩu giả lập (chỉ profile cục bộ `h2`/`dev`/`test`) |
| :--- | :--- | :--- | :--- | :--- |
| `manager` | `MANAGER` | Quản trị SP, kho hàng, khuyến mãi, xem toàn bộ đơn (`403` tại `/catalog`, `/cart`, `/sales/checkout`) | `BONSAICARE_SEED_MANAGER_PASSWORD` | `manager-dev-only` |
| `staff1` | `STAFF` | Bán tại quầy (03 PT thanh toán), chỉ xem đơn do `staff1` lập (`403` tại khu vực quản trị) | `BONSAICARE_SEED_STAFF1_PASSWORD` | `staff1-dev-only` |
| `staff2` | `STAFF` | Bán tại quầy (03 PT thanh toán), chỉ xem đơn do `staff2` lập (dùng kiểm chứng chéo `A-07`) | `BONSAICARE_SEED_STAFF2_PASSWORD` | `staff2-dev-only` |
| `owner` | `MANAGER`, `STAFF` | Kiêm nhiệm đầy đủ cả quản trị, bán tại quầy và xem toàn bộ đơn hàng | `BONSAICARE_SEED_OWNER_PASSWORD` | `owner-dev-only` |

> **Lưu ý bảo mật (`NFR-02`):** Chuỗi `<username>-dev-only` chỉ tự động kích hoạt trên profile cục bộ (`h2`, `dev`, `test`, `local`, `demo`). Không bao giờ dùng mật khẩu mẫu hoặc lưu mật khẩu thật trong Git.

### 7.5. Chạy kiểm thử
- **Unit Test** (Surefire — `*Test`, `*Tests`, `Test*`, `*TestCase`, loại trừ `*IT*` và `*IntegrationTest*`):
```powershell
.\mvnw.cmd test
```
- **Integration Test** (Failsafe — `*IT`, `*ITCase`, `IT*`, `*IntegrationTest`, `*IntegrationTests`):
```powershell
.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify
```
- **Chạy đầy đủ cả Unit Test, Integration Test và đóng gói**:
```powershell
.\mvnw.cmd verify
```
*(Test sử dụng H2 in-memory trong `src/test/resources/application.yaml` nên không ảnh hưởng dữ liệu chạy thực tế. GitHub Actions CI tại `.github/workflows/ci.yml` chạy job `verify` — *Tests and coverage* thực thi `./mvnw -B verify` gồm Surefire, Failsafe, kiểm tra cổng độ phủ JaCoCo `>= 75%` tầng `service/` và tải lên artifact báo cáo `surefire-reports`, `failsafe-reports`, `jacoco` cho mọi Pull Request và mỗi lần push/merge vào nhánh `main` và `develop`.)*

---

## 8. Tài liệu OOSD trong dự án

Toàn bộ tài liệu phân tích, thiết kế và đánh giá của đồ án được lưu trữ tập trung trong thư mục `docs/` (xem [mục lục tài liệu](docs/README.md)):
- [AGENTS.md](AGENTS.md) & [docs/index/INDEX.md](docs/index/INDEX.md): Hệ thống mục lục phân mảnh & CLI tra cứu tiết kiệm token cho AI agent (`node docs/index/docs-index.mjs lookup "<mã|từ khóa>"`).
- [docs/SRS_BonsaiCare.md](docs/SRS_BonsaiCare.md): Đặc tả yêu cầu phần mềm (SRS) tổng hợp (`D01`).
- [docs/SDD_BonsaiCare.md](docs/SDD_BonsaiCare.md): Tài liệu thiết kế phần mềm (SDD) tổng hợp (`D02` → `D03`, 08 nhóm Design Patterns — lý do & lợi ích, Slot–Hook–Interface, 13 bảng dữ liệu, HTTP MVC, `ADR-01`..`ADR-09`).
- [docs/design/](docs/design/README.md): Thiết kế UI/UX desktop (`BonsaiCare.fig` và prototype HTML ngoại tuyến `index.html`).
- [docs/project/](docs/project/): Đề bài kết thúc học phần và kế hoạch giai đoạn đầu (`T00`–`T08`).
- [docs/requirements/](docs/requirements/): Đặc tả bối cảnh, yêu cầu chức năng, phi chức năng và quy tắc nghiệp vụ (`T00`–`T03`).
- [docs/uml/](docs/uml/README.md): Tài liệu `T04`–`T07`, sơ đồ thực thể JPA, 15 ảnh dùng chung (`images/`) và 08 sơ đồ tóm tắt độc lập (`srs/`).
- [docs/reports/](docs/reports/): Biên bản review chéo, nhật ký quyết định `D1`–`D18` (`T08`) và [báo cáo nghiệm thu kiểm thử tổng thể `D04`](docs/reports/D04_bao_cao_nghiem_thu_kiem_thu.md) (kèm [bảng truy vết 73 kịch bản `TC-*`](docs/TEST_TRACEABILITY_73_TC.md)).
- [docs/archive/](docs/archive/): Lưu trữ các bản nháp `.docx` cũ của `T00` để đối chiếu lịch sử.
