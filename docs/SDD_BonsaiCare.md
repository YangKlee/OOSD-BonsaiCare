# BonsaiCare — Tài liệu Thiết kế Phần mềm (SDD)

**Đề tài 25 · Quản lý cửa hàng sản phẩm chăm sóc cây cảnh · `OOSD-BonsaiCare`**

| Thuộc tính | Chi tiết |
| :--- | :--- |
| **Dự án / Đề tài** | `OOSD-BonsaiCare` — Đề tài 25: Quản lý cửa hàng sản phẩm chăm sóc cây cảnh |
| **Phiên bản tài liệu** | `1.0` — Thiết kế mục tiêu (*Target Design*) cho giai đoạn cài đặt `D03` (đồng bộ `D1`–`D17` & chuẩn hóa `USER_ACCOUNT.email <<UK>>`) |
| **Trạng thái mã nguồn** | Hiện tại `src/` là khung khởi tạo nền Spring Boot; bảng đối chiếu khoảng cách (`GAP-01`..`GAP-09`) nằm ở [Mục 7.1](#71-constraints) |
| **Ngăn xếp công nghệ** | Java 25 · Spring Boot 4.2.0 · Salespoint Framework 11.0.0 · Thymeleaf + Bootstrap 5 · H2 File / MySQL 8+ · JUnit 5 / MockMvc |
| **Ngày lập** | 21/12/2026 |
| **Tài liệu đầu vào** | [SRS_BonsaiCare.md](SRS_BonsaiCare.md) (`D01`) · [T01](requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md)–[T03](requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md) · [T04](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md)–[T07](uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md) (`D02`) · [T08](reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md) |

**Mục lục nhanh:** [1. Giới thiệu](#1-introduction) · [2. Tổng quan & Kiến trúc](#2-architecture) · [3. Thiết kế Dữ liệu](#3-data-design) · [4. Thiết kế Chi tiết](#4-detailed-design) ([4.2. Mẫu thiết kế](#42-design-patterns)) · [5. Giao tiếp & Giao diện](#5-interface-api) · [6. Phi chức năng & Dùng chung](#6-nfr-cross-cutting) · [7. Quyết định & Ràng buộc](#7-decisions-constraints)

---

<a id="1-introduction"></a>

## 1. Giới thiệu (Introduction)

### 1.1. Mục đích (Purpose)

Tài liệu **Software Design Document (SDD)** chuyển hóa toàn bộ yêu cầu đã chốt trong [SRS_BonsaiCare.md](SRS_BonsaiCare.md) (`D01`) thành bản thiết kế kỹ thuật thống nhất phục vụ giai đoạn cài đặt (`D03`), kiểm thử (`D04`) và bảo vệ đồ án. Cụ thể, tài liệu làm rõ:

- Kiến trúc phân tầng, ranh giới phân hệ, góc nhìn triển khai và cơ chế tái sử dụng **Salespoint Framework 11.0.0**.
- Thiết kế cơ sở dữ liệu quan hệ (13 thực thể/bảng), chỉ mục và lược đồ trạng thái phiên `HttpSession`.
- Cấu trúc hướng đối tượng, các mẫu thiết kế (**Decorator**, **Template Method**, **Simple Factory**, **Strategy**, cùng nhóm mẫu kiến trúc/dữ liệu **Repository**, **DTO / Value Object & Immutable Snapshot**, **Domain Events / Observer**, **Layered MVC / PRG** tại [Mục 4.2](#42-design-patterns)), luồng tương tác tuần tự và vòng đời trạng thái.
- Đặc tả tường minh **Interface – Hook – Slot** xuyên suốt cả tầng Backend (OOP / Spring Boot / Salespoint) lẫn tầng Frontend (Thymeleaf + Layout Dialect + Spring Security Extras + Bootstrap 5).
- Hợp đồng tuyến HTTP MVC, tham chiếu UI/UX từ bộ thiết kế `docs/design/`, bảo mật, xử lý lỗi và các quyết định kiến trúc (`ADR-01`..`ADR-09`).

**Đối tượng sử dụng:** Nhóm phát triển (`Dương`, `Hùng`, `Vương`), thành viên kiểm thử/review chéo và giảng viên hướng dẫn/đánh giá học phần.

### 1.2. Phạm vi (Scope)

**Trong phạm vi phiên bản `1.0`:**

- **Truy cập & phân quyền (`FR-01`, `FR-02`, `D16`, `D17`):** Đăng nhập, đăng xuất (`POST /logout`), bảo vệ CSRF, kiểm soát quyền 03 lớp (`MANAGER`, `STAFF`, `CUSTOMER`, và tài khoản kiêm `MANAGER + STAFF`). Khách hàng chưa đăng nhập tự đăng ký tài khoản `CUSTOMER` tại `/register` với cả **`username` và `email` duy nhất** (đồng bộ `USER_ACCOUNT.email <<UK>>`).
- **Sản phẩm & bộ lọc đặc thù (`FR-03`, `FR-04`, `EX-04`, `D3`, `D4`, `D6`):** CRUD danh mục (không xóa cứng, dùng ngừng kinh doanh `INACTIVE`/mở bán lại có điều kiện), quản lý hạn sử dụng theo nhóm hàng (`FERTILIZER` bắt buộc, `SOIL` tùy chọn, dụng cụ bền `null`), khóa bất biến 04 trường khi có tồn/giao dịch, tìm kiếm và lọc `AND` theo nhóm hàng/loại cây (`GENERAL` độc lập)/mục đích chăm sóc.
- **Tồn kho & nhập hàng (`FR-05`, `FR-06`, `D5`, `D12`):** Theo dõi tồn kho khả dụng (`UniqueInventory`), nhập thêm hàng số lượng dương kèm khóa bi quan `PESSIMISTIC_WRITE` và lưu chứng từ bất biến `StockReceipt` (`receiptNumber` dạng `GUID`).
- **Giỏ hàng, tính tiền & khuyến mãi (`FR-07`, `FR-08`, `EX-05`, `D7`, `D8`, `D10`):** Giỏ hàng theo phiên cho `STAFF` (`MANAGER + STAFF`) và `CUSTOMER` (chặn `MANAGER` thuần `403`), không giữ chỗ tồn kho (`A-10`), `MANAGER` cấu hình CRUD `Voucher` và `OrderThresholdPolicy` (singleton trong DB), xếp chồng tối đa `01` voucher + `01` ưu đãi ngưỡng qua **Decorator Pattern**.
- **Thanh toán mô phỏng & đơn hàng (`FR-09`–`FR-12`, `D9`, `D11`, `D15`, `D17`):** **05 phương thức thanh toán mô phỏng tách chặt theo kênh** qua **Strategy Pattern** (`STAFF`: `CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`; `CUSTOMER`: `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`), chuyển hướng PRG (`302 → GET /orders/{orderId}`), lưu `CANCELED` (`paymentStatus = FAILED`, tồn ròng `= 0`) khi giả lập thất bại, đóng băng bản chụp lịch sử (`OrderItemSnapshot`, `ChargeLine`, Payment Snapshot), tra cứu đơn có phân trang (`20`/trang) và kiểm tra quyền sở hữu `A-07`.

**Ngoài phạm vi phiên bản `1.0` (khớp [SRS §1.3](SRS_BonsaiCare.md#out-of-scope)):**

- Cổng thanh toán trực tuyến thật, ngân hàng, ví điện tử, đơn vị vận chuyển thật; không có luồng xác nhận đã thu hộ `COD` sau giao hàng hay tất toán khoản trả sau `PAY_LATER` sau khi đơn đạt `COMPLETED`.
- Nhiều chi nhánh/nhiều kho (`A-01`), ứng dụng di động riêng, kiến trúc Microservices, Message Queue, Distributed Cache (Redis) hay REST JSON API / OpenAPI-Swagger công khai.
- Quản lý nhiều lô hạn sử dụng (FEFO, `A-05`), bán lẻ theo khối lượng tự do (`A-02`), đơn đặt mua nhà cung cấp (PO), điều chỉnh giảm tồn thủ công, tải lên ảnh sản phẩm (`A-12`, dữ liệu thuần chữ).
- Tự đăng ký vai trò nội bộ (`MANAGER`/`STAFF`), xác thực email/OTP, quên mật khẩu qua email, đăng nhập OAuth2, chỉnh sửa hồ sơ/đổi mật khẩu, quản trị tài khoản `/users/**` (`D1`), tích điểm, giới hạn lượt dùng voucher (`EX05-BR08`), kế toán/thuế (`A-04`).
- Các mở rộng không chọn: `EX-01` (lọc đơn theo khoảng thời gian), `EX-02` (thống kê doanh thu), `EX-03` (cảnh báo tồn thấp), `EX-06` (hủy đơn sau hoàn tất), `EX-07` (in/xuất hóa đơn), `EX-08` (nhật ký kiểm toán tổng quát).

### 1.3. Thuật ngữ, Từ viết tắt & Quy ước Slot / Hook / Interface (Definitions & Acronyms)

#### A. Thuật ngữ miền và kỹ thuật

| Thuật ngữ / Ký hiệu | Giải thích trong `OOSD-BonsaiCare` |
| :--- | :--- |
| `BonsaiProduct` | Thực thể sản phẩm kế thừa `org.salespointframework.catalog.Product`, bổ sung mã SP, nhóm hàng, quy cách, đơn vị bán, loại cây, mục đích chăm sóc, hạn dùng và trạng thái kinh doanh. |
| `StockReceipt` | Chứng từ nhập thêm hàng bất biến (*append-only*), mang mã `receiptNumber` dạng `GUID` (`UUID` 36 ký tự), ghi tồn trước/sau, người nhập, thời điểm `UTC+7` và ghi chú. |
| `BonsaiOrder` | Thực thể đơn hàng kế thừa `org.salespointframework.order.Order`, bổ sung `orderCode` (`GUID`), `creatorUsernameSnapshot`, bản chụp khuyến mãi/thanh toán và danh sách `OrderItemSnapshot`. |
| `OrderItemSnapshot` | Lớp `@Embeddable` đóng băng thông tin dòng hàng (`productCode`, `productName`, `packagingSpec`, `saleUnit`, `unitPriceAtSale`, `quantity`, `lineTotal`) tại thời điểm bán (`BR-08`). |
| `BonsaiPaymentMethod` | Lớp giá trị kế thừa `org.salespointframework.payment.PaymentMethod`, lưu `@Lob` trên bảng `ORDERS`, chỉ chứa `methodType`, `description` và `maskedSummary` an toàn. |
| `OrderThresholdPolicy` | Bản ghi cấu hình duy nhất (*singleton row*) lưu chính sách ưu đãi tự động theo ngưỡng tạm tính gốc (mặc định bật: từ `500.000 đ` giảm `20.000 đ`). |
| `GUID` (`UUID`) | Chuỗi định danh duy nhất RFC 4122 (36 ký tự) do máy chủ sinh cho `orderCode`, `receiptNumber`, `paymentReference` và `qrTransferReference`. |
| `PRG` | *Post / Redirect / Get* — trả `HTTP 302` sau thao tác `POST` thành công nhằm ngăn nhấn F5 gửi trùng đơn hàng hoặc tài khoản. |
| `CSRF` | *Cross-Site Request Forgery* — cơ chế token đồng bộ `_csrf` bắt buộc trên mọi request thay đổi trạng thái (trừ `/h2-console/**` ở dev H2). |
| `Luhn` | Thuật toán kiểm tra chữ số kiểm tra hợp lệ của số thẻ tín dụng 16 chữ số trong `CreditCardPaymentStrategy`. |
| `PESSIMISTIC_WRITE` | Chế độ khóa ghi bi quan JPA (`SELECT ... FOR UPDATE`) trên `UniqueInventoryItem` để chống bán vượt tồn và sai lệch `stockBefore`/`stockAfter`. |
| `FR` / `EX` / `BR` / `NFR` / `UC` / `TC` / `ADR` / `GAP` / `D*` / `A-*` | Tiền tố truy vết lần lượt: Yêu cầu chức năng, Mở rộng, Quy tắc nghiệp vụ, Phi chức năng, Ca sử dụng, Ca kiểm thử, Quyết định kiến trúc, Khoảng cách cài đặt so với `src/`, Quyết định biên bản `T08`, Giả định hệ thống. |

#### B. Quy ước chuẩn 03 khái niệm **Interface · Hook · Slot** dùng xuyên suốt SDD

Để chỉ rõ cách mã nguồn mở rộng linh hoạt mà không phá vỡ lõi nghiệp vụ hay viết lại chức năng của Salespoint/Spring, tài liệu sử dụng nhất quán 03 định nghĩa sau:

| Khái niệm | Định nghĩa chuẩn trong kiến trúc Spring Boot MVC + Salespoint + Thymeleaf | Ví dụ tiêu biểu trong BonsaiCare |
| :--- | :--- | :--- |
| **Interface** *(Hợp đồng giao tiếp)* | Tập chữ ký công khai mà các tầng/module phụ thuộc vào nhau: Java `interface`, Salespoint API/SPI, Spring Security/MVC contract, hoặc hợp đồng HTTP route + Form DTO giữa trình duyệt và máy chủ. | `PriceCalculator`, `PaymentStrategy`, `BonsaiCatalog`, `StockReceiptRepository`, `VoucherRepository`, `OrderThresholdPolicyRepository`, `OrderManagement<BonsaiOrder>`, `UniqueInventory<UniqueInventoryItem>`, `UserAccountManagement`, các route MVC (`/sales/checkout`, `/register`, `/orders/{orderId}`). |
| **Hook** *(Điểm móc thực thi)* | Điểm mở rộng hành vi theo cơ chế *Inversion of Control* (IoC), nơi framework hoặc lớp cha gọi ngược lại mã tùy biến tại một thời điểm xác định trong vòng đời thực thi. | Template Method `PricingDecorator.applyDiscount(...)`; Salespoint Domain Events `OrderCompleted`/`OrderCanceled` kích hoạt `InventoryListeners`; Spring Security callbacks (`AuthenticationSuccessHandler`, `AuthenticationFailureHandler`, `AccessDeniedHandlerImpl`); `@PreAuthorize`, `@LoggedIn`, `@ControllerAdvice` (`GlobalExceptionHandler`), `DataInitializer`; Thymeleaf `th:action` (CSRF hook), `sec:authorize`, banner `${param.*}` và `th:errors`. |
| **Slot** *(Điểm cắm thành phần / bố cục)* | Vị trí chứa trừu tượng cho phép cắm, thay thế hoặc bổ sung cài đặt cụ thể mà không phải sửa lớp chứa hay khung bố cục bao ngoài. | Backend DI/Composition slots: `PaymentProcessor.strategies` (`List<PaymentStrategy>`), `PricingDecorator.wrappedCalculator`, cột đa hình `@Lob Order.paymentMethod`, điểm kế thừa thực thể Salespoint (`Product`, `Order`, `PaymentMethod`), Spring Datasource Profile slot (`default` H2 / `mysql`), biến môi trường `BONSAICARE_SEED_*_PASSWORD`. Frontend Thymeleaf slots: `layout:fragment="content"`, `layout:title-pattern`, navbar theo vai trò, khối biểu mẫu thanh toán động theo kênh trên `cart/`, và các template lỗi `templates/error/{403,404,500}.html`. |

### 1.4. Tài liệu tham chiếu (References)

| Tài liệu | Mô tả | Liên kết |
| :--- | :--- | :--- |
| **SRS (`D01`)** | Đặc tả yêu cầu phần mềm tổng hợp, ca sử dụng và 16 hình UML | [SRS_BonsaiCare.md](SRS_BonsaiCare.md) |
| **Đề bài & Kế hoạch** | Yêu cầu học phần, Mục 8–9, 15 câu hỏi bảo vệ, phân công `T00`–`T08` | [do_an_quan_ly_ban_hang_salespoint.md](project/do_an_quan_ly_ban_hang_salespoint.md) · [ke_hoach_giai_doan_dau.md](project/ke_hoach_giai_doan_dau.md) |
| **Phân tích (`T00`–`T03`)** | Bối cảnh, sản phẩm/lọc `EX-04`, kho/bán hàng/voucher `EX-05`, tài khoản/NFR | [T00](requirements/T00_boi_canh_va_pham_vi.md) · [T01](requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md) · [T02](requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md) · [T03](requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md) |
| **Thiết kế UML (`D02`)** | Bộ 5 sơ đồ kiến trúc, 16 sơ đồ `T04`–`T07`, sơ đồ JPA Entity và `srs/` | [uml/README.md](uml/README.md) · [uml/architecture/README.md](uml/architecture/README.md) · [T04](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md) · [T05](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md) · [T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md) · [T07](uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md) |
| **Biên bản chốt (`T08`)** | Review chéo, nhật ký quyết định `D1`–`D17`, ma trận truy vết & 15 câu hỏi bảo vệ | [T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md](reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md) |
| **Thiết kế UI/UX** | Tệp Figma gốc, prototype HTML ngoại tuyến (11 section) và hướng dẫn | [design/BonsaiCare.fig](design/BonsaiCare.fig) · [design/index.html](design/index.html) · [design/README.md](design/README.md) |
| **Mã nguồn & Build** | Khai báo Maven (`Java 25`, `Spring Boot 4.2.0`, `Salespoint 11.0.0`), README | [pom.xml](../pom.xml) · [README.md](../README.md) · [docs/README.md](README.md) |
| **Kho mã nguồn (Git)** | Repository GitHub chính thức của dự án | <https://github.com/YangKlee/OOSD-BonsaiCare> |

---

<a id="2-architecture"></a>

## 2. Tổng quan Hệ thống & Kiến trúc (System Overview & Architecture)

### 2.1. Ngữ cảnh hệ thống (System Context)

![Ngữ cảnh hệ thống BonsaiCare](uml/architecture/context.png)

*Hình 1. Sơ đồ ngữ cảnh hệ thống BonsaiCare (Context Diagram).* [Xem ảnh lớn (SVG)](uml/architecture/context.svg) · [Mã PlantUML](uml/architecture/context.puml)

BonsaiCare là ứng dụng web tập trung phục vụ **một cửa hàng, một kho logic duy nhất (`A-01`)** kinh doanh 04 nhóm sản phẩm chăm sóc cây cảnh (phân bón, đất trồng, bình tưới, dụng cụ cắt tỉa). Ranh giới hệ thống bao gồm **04 tác nhân** tương tác qua trình duyệt web:

| Tác nhân | Vai trò Salespoint | Tương tác chính với BonsaiCare | Giới hạn kênh & phạm vi |
| :--- | :--- | :--- | :--- |
| **Visitor** *(Khách chưa đăng nhập)* | `isAnonymous()` | Xem trang chủ `/`, đăng nhập `/login`, tự đăng ký tài khoản `CUSTOMER` tại `/register` (`UC-AUT-02`, `D16`). | Không truy cập được dữ liệu nghiệp vụ bảo vệ. |
| **Store Manager** (`ACT-01`) | `MANAGER` *(thuần)* | Quản trị sản phẩm (`ACTIVE` & `INACTIVE`), nhập hàng & xem phiếu nhập `StockReceipt`, cấu hình `Voucher` & `OrderThresholdPolicy`, xem toàn bộ đơn hàng cửa hàng (chỉ đọc). | Không kế thừa quyền `STAFF`; bị chặn `403` tại `/cart/**` và `POST /sales/checkout` (`D1`, `D17`). |
| **Sales Staff** (`ACT-02`) | `STAFF` *(hoặc `MANAGER + STAFF`)* | Duyệt/lọc `/catalog` (`ACTIVE`), lập giỏ, áp voucher, bán hàng tại quầy bằng **03 phương thức mô phỏng** (`CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`), xem đơn do mình lập (`A-07`). | Cấm `COD`/`PAY_LATER` (`400 InvalidPaymentException`). Tài khoản kiêm `MANAGER + STAFF` có thêm quyền quản trị và xem toàn bộ đơn. |
| **Customer** (`ACT-03`) | `CUSTOMER` | Duyệt/lọc `/catalog` (`ACTIVE`), lập giỏ, áp voucher, tự mua hàng bằng **04 phương thức mô phỏng** (`COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`), xem đơn của mình (`A-07`). | Cấm `CASH` (`400 InvalidPaymentException`); không truy cập chức năng quản trị. |

**Tương tác với dịch vụ bên ngoài:** Không có. Toàn bộ 05 phương thức thanh toán, sinh mã QR (SVG/Canvas nội bộ), kiểm tra Luhn và hạn mức trả sau đều vận hành mô phỏng cục bộ bên trong ứng dụng (`A-08`).

### 2.2. Mô hình kiến trúc (Architecture Pattern)

Hệ thống áp dụng **Layered Modular Monolith trên Spring Boot MVC + Salespoint Framework 11.0.0**, kết hợp **Internal Domain Events / Observer** (`OrderCompleted`/`OrderCanceled`) và các mẫu thiết kế hướng đối tượng (**Decorator**, **Template Method**, **Simple Factory**, **Strategy**, **Repository**, **DTO / Value Object & Snapshot** — chi tiết tại [Mục 4.2](#42-design-patterns)).

Luồng phụ thuộc đi một chiều từ trên xuống:

```text
Client (Web Browser / Thymeleaf + Bootstrap 5 Views)
   │  HTTP Request / Form POST (+ _csrf token)
   ▼
Security & Configuration (SecurityConfig, WebMvcConfig, DataInitializer)
   │  Authorize (URL rules) + Route + @LoggedIn
   ▼
Web Controllers (06 Thin Controllers + GlobalExceptionHandler)
   │  @Valid DTO / PRG 302 / View Model
   ▼
Business Services (07 Services + service.pricing + service.payment)
   │  @Transactional / PESSIMISTIC_WRITE / Ownership Check (A-07)
   ▼
Custom Repositories (04) & Salespoint 11.0.0 Modules (04 + BusinessTime)
   │  Domain Events: Orders ──► InventoryListeners ──► InventoryManagement
   ▼
Persistence Layer (Spring Data JPA / Hibernate, open-in-view: false)
   │  JDBC
   ▼
Relational Database (H2 File ./data/bonsaicare  {xor}  MySQL 8+)
```

**Lý do lựa chọn:**

1. **Khớp quy mô và giả định (`A-01`, `NFR-06`):** Một cửa hàng, một kho duy nhất không cần chi phí vận hành của Microservices, API Gateway hay Message Broker; giảng viên có thể chạy trực tiếp bằng Maven Wrapper (`mvnw`) trên JDK 25 mà không cần dựng hạ tầng ngoài.
2. **Bảo đảm tính toàn vẹn giao dịch ACID (`NFR-04`, `BR-06`, `D9`):** Toàn bộ chuỗi kiểm tra giá → xác thực thanh toán → khóa `PESSIMISTIC_WRITE` → tạo đơn → trừ/hoàn kho nằm gọn trong **một database transaction cục bộ**, triệt tiêu rủi ro bất nhất phân tán (2PC/Saga).
3. **Tách trách nhiệm rõ ràng (`NFR-05`):** Modular Monolith phân chia thành 07 phân hệ nghiệp vụ độc lập bên trong cùng JAR, sẵn sàng tách dịch vụ trong tương lai nếu phạm vi phát triển lên đa chi nhánh.

### 2.3. Ngăn xếp công nghệ (Tech Stack)

Đối chiếu trực tiếp từ [pom.xml](../pom.xml), [application.yaml](../src/main/resources/application.yaml) và [application-mysql.yaml](../src/main/resources/application-mysql.yaml):

| Tầng / Mục đích | Công nghệ / Thư viện | Phiên bản / Cấu hình | Vai trò chính |
| :--- | :--- | :--- | :--- |
| **Ngôn ngữ & Build** | Java JDK · Apache Maven Wrapper | **Java 25** (`maven.compiler.proc=full`) · `mvnw`/`mvnw.cmd` | Nền tảng biên dịch và đóng gói JAR độc lập (`bonsaicare-0.0.1-SNAPSHOT.jar`). |
| **Web & Core Framework** | Spring Boot (`spring-boot-starter-parent`) | **4.2.0** | Spring Web MVC, Dependency Injection, Validation (`spring-boot-starter-validation`), `hiddenmethod` filter. |
| **Domain Framework** | Salespoint Framework (`de.tudresden.inf.st:salespoint-framework`) | **11.0.0** | Cung cấp 04 mô-đun `Catalog`, `Inventory`, `Orders`, `User Accounts`, `PaymentMethod`, `BusinessTime`, JavaMoney. |
| **View Engine & UI** | Thymeleaf · `thymeleaf-layout-dialect` · `thymeleaf-extras-springsecurity6` · **Bootstrap 5** (+ `style.css`) | Tích hợp từ Spring Boot / Salespoint *(mục tiêu bổ sung Bootstrap 5 cục bộ/WebJars)* | Kết xuất HTML phía máy chủ (`SSR`), bố cục dùng chung `layout.html`, kiểm tra quyền giao diện `sec:authorize`, responsive `768px`/`1280px`. |
| **Bảo mật** | Spring Security (tích hợp Salespoint `UserDetailsService`) | BCrypt · CSRF · `@EnableMethodSecurity` | Xác thực, băm mật khẩu BCrypt, chống CSRF, session fixation (`changeSessionId`), phân quyền URL + method. |
| **Tiền tệ & Thời gian** | JavaMoney (`javax.money.MonetaryAmount` / `Money`) · `BusinessTime` | `VND` (số nguyên đồng, `A-04`) · **`UTC+7` (`Asia/Ho_Chi_Minh`)** | Triệt tiêu sai số số thực nhị phân; thống nhất định dạng `dd/MM/yyyy` và `dd/MM/yyyy HH:mm:ss` (`D13`). |
| **ORM & Lưu trữ** | Spring Data JPA / Hibernate · **H2** (mặc định) · **MySQL 8+** (`mysql-connector-j`) | `ddl-auto: update` · **`open-in-view: false`** (`D13`, mục tiêu) | Lưu trữ bền vững `./data/bonsaicare.mv.db` hoặc MySQL qua profile `mysql`. |
| **Dev Tools & Test** | `spring-boot-devtools` · JUnit 5 · `spring-boot-starter-test`, `-webmvc-test`, `-data-jpa-test`, `-security-test` | H2 in-memory (`src/test/resources/application.yaml`) | Unit test, JPA test, MockMvc & Security integration test (`NFR-07`, mục tiêu `>= 75%` dòng mã tầng `service/`). |

> **Ghi chú:** Dự án **không sử dụng** Redis, Elasticsearch, Message Queue (RabbitMQ/Kafka), REST/OpenAPI hay SPA frontend framework (React/Angular/Vue).

### 2.4. Thiết kế Thành phần, Phân hệ & Bản đồ Slot – Hook – Interface (Component / Package Design)

![Phụ thuộc giữa các phân hệ nghiệp vụ](uml/architecture/subsystem.png)

*Hình 2. Sơ đồ phụ thuộc giữa 07 phân hệ nghiệp vụ và mô-đun Orders của Salespoint.* [Xem ảnh lớn (SVG)](uml/architecture/subsystem.svg) · [Mã PlantUML](uml/architecture/subsystem.puml)

![Kiến trúc thành phần kỹ thuật của BonsaiCare](uml/images/t06_01.png)

*Hình 3. Kiến trúc thành phần phân tầng của BonsaiCare (Component Diagram).* [Xem ảnh lớn (SVG)](uml/images/t06_01.svg) · [Thiết kế & mã PlantUML trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-01)

#### A. Cấu trúc gói mã nguồn (`com.oosd.bonsaicare`) & 07 phân hệ nghiệp vụ

| Phân hệ | Package chính | Lớp cốt lõi | Trách nhiệm |
| :--- | :--- | :--- | :--- |
| **1. Accounts & Access** | `config`, `controller`, `service`, `dto`, `exception` | `SecurityConfig`, `WebMvcConfig`, `DataInitializer`, `AuthController`, `AccountService`, `CustomerRegistrationRequest`, `DuplicateUsernameException`, **`DuplicateEmailException`** | Xác thực, phân quyền 03 lớp (`BR-09`), seed lũy đẳng 06 tài khoản hoạt động (`BONSAICARE_SEED_*_PASSWORD`), tự đăng ký `CUSTOMER` (duy nhất `username` & `email`), điều hướng theo vai trò. |
| **2. Product Catalog** | `controller`, `service`, `repository`, `model` | `ProductController`, `ProductService`, `BonsaiCatalog`, `BonsaiProduct`, 06 enum sản phẩm | CRUD sản phẩm, kiểm soát HSD theo nhóm (`D3`), khóa 04 trường bất biến (`D4`), xóa mềm `INACTIVE`/mở bán lại có điều kiện, tìm kiếm & lọc `EX-04` (`GENERAL` độc lập). |
| **3. Inventory & Receipts** | `controller`, `service`, `repository`, `model` | `InventoryController`, `InventoryService`, `StockReceiptRepository`, `StockReceipt` | Theo dõi tồn kho (`UniqueInventory`), nhập thêm hàng số lượng dương (`BR-01`) kèm khóa `PESSIMISTIC_WRITE`, ghi & tra cứu phiếu nhập bất biến `StockReceipt` (`GUID`). |
| **4. Promotions & Pricing** | `controller`, `service`, `service.pricing`, `repository`, `model` | `VoucherController`, `VoucherService`, `VoucherRepository`, `OrderThresholdPolicyRepository`, `Voucher`, `OrderThresholdPolicy`, cụm **Decorator** | Quản lý CRUD `Voucher` & `OrderThresholdPolicy` (singleton DB, `D8`); lắp ghép chuỗi Decorator tính tiền động theo thứ tự gốc → voucher → ngưỡng (bỏ dòng `0 đ`). |
| **5. Cart & Checkout** | `controller`, `service`, `dto`, `exception` | `CartController` *(gộp `/sales/checkout`)*, `CartService`, `SalesService`, `CheckoutResult`, `PriceChangedException`, `InsufficientStockException`, `ProductNotSellableException` | Quản lý giỏ phiên (`@SessionAttributes`), chặn cứng vượt tồn, phát hiện đổi giá (`409`), điều phối kiểm tra giá + khuyến mãi + thanh toán + khóa tồn + vòng đời đơn trong 01 `@Transactional`. |
| **6. Simulated Payments** | `service.payment`, `model`, `exception` | `PaymentProcessor`, `PaymentStrategy`, 05 concrete strategies, `PaymentRequest`, `PaymentExecutionResult`, `QrPaymentPreview`, `BonsaiPaymentMethod`, `InvalidPaymentException` | Lọc phương thức theo kênh (`STAFF`: 3, `CUSTOMER`: 4), kiểm tra đầu vào (Luhn, `cashReceived`, QR ref, hạn mức trả sau), thực thi mô phỏng & tạo bản chụp an toàn PCI. |
| **7. Order History** | `controller`, `service`, `model` | `OrderController`, `OrderQueryService`, `BonsaiOrder`, `OrderItemSnapshot`, `OrderSummaryView`, `OrderDetailView` | Truy vấn chỉ đọc qua `OrderManagement<BonsaiOrder>` (phân trang `20`/trang, tìm `orderCode` / `creatorUsernameSnapshot`), kiểm tra quyền sở hữu `A-07` (`403` khác chủ), gắn cờ sản phẩm `INACTIVE`. |
| **Hỗ trợ xuyên tầng** | `exception` | `GlobalExceptionHandler`, `BusinessRuleException` | Ánh xạ toàn bộ ngoại lệ nghiệp vụ và lỗi web sang mã HTTP/thông báo tiếng Việt thân thiện, không lộ stack trace (`NFR-01`). |

#### B. Phân định trách nhiệm: Salespoint 11.0.0 vs. Nhóm phát triển

| Mô-đun Salespoint 11.0.0 | Thành phần tái sử dụng trực tiếp | Phần nhóm tự mở rộng | Cơ chế tương tác OOP |
| :--- | :--- | :--- | :--- |
| **`Catalog`** | `Product`, `Catalog<T>` (`save`, `findById`, `findAll`, `findByCategory`, `findByName`), `ProductIdentifier`, JavaMoney `MonetaryAmount` | `BonsaiProduct extends Product`, `BonsaiCatalog extends Catalog<BonsaiProduct>`, lọc `EX-04`, 06 enum | **Inheritance** + Custom Spring Data query methods |
| **`Inventory`** | `UniqueInventory<UniqueInventoryItem>`, `UniqueInventoryItem`, `Quantity`, `Metric.UNIT`, `InventoryManagement` *(package-private)*, `InventoryListeners` | `StockReceipt`, `StockReceiptRepository`, `InventoryService` (`acquirePessimisticLock` với `PESSIMISTIC_WRITE`) | **Composition / Delegation** + **Domain Events** (`OrderCompleted`/`OrderCanceled`) |
| **`Orders`** | `Cart`, `CartItem`, `Order`, `OrderLine`, `ChargeLine`, `OrderManagement<BonsaiOrder>`, `OrderStatus`, `OrderCompletionFailure`, `PaymentMethod` | `BonsaiOrder extends Order`, `BonsaiPaymentMethod extends PaymentMethod`, `OrderItemSnapshot`, cụm Decorator & Strategy, `CartService`, `SalesService`, `OrderQueryService` | **Inheritance** + **Composition / Delegation** + `@Lob` polymorphic field |
| **`User Accounts`** | `UserAccount`, `UserAccountManagement`, `AuthenticationManagement`, `Role`, `Password`, `@LoggedIn` | `AccountService` (`registerCustomer`), `CustomerRegistrationRequest`, `DuplicateUsernameException`, `DuplicateEmailException`, `SecurityConfig`, `DataInitializer` | **Composition / Delegation** + **Spring Security Adapter** (`UserDetailsService`, `Role.toAuthority()`) |
| **Tiện ích** | `BusinessTime` (`getTime(): LocalDateTime`) | Ép `TimeZone.setDefault("Asia/Ho_Chi_Minh")` tại `BonsaicareApplication` (`D13`) | **Dependency Injection** |

#### C. Bản đồ tổng hợp **Slot – Hook – Interface** toàn hệ thống (Backend & Frontend)

| Lớp | Loại | Tên thành phần | Vị trí / Tệp | Vai trò & Cách mở rộng không sửa lõi |
| :--- | :---: | :--- | :--- | :--- |
| **Backend (OOP Pattern)** | **Interface** | `PriceCalculator` | `service.pricing` | Hợp đồng `calculate(PricingContext): PriceBreakdown` cho mọi bước tính giá & khuyến mãi. |
| **Backend (OOP Pattern)** | **Slot** | `PricingDecorator.wrappedCalculator` | `service.pricing` | Điểm cắm đối tượng `PriceCalculator` bên trong; `PricingPipelineFactory` ghép động 0..n tầng ưu đãi lúc runtime. |
| **Backend (OOP Pattern)** | **Hook** | `PricingDecorator.applyDiscount(...)` | `service.pricing` | *Template Method hook* được gọi cố định bên trong `PricingDecorator.calculate(...)` sau khi tầng trong hoàn tất; mỗi decorator chỉ viết công thức giảm riêng. |
| **Backend (OOP Pattern)** | **Interface** | `PaymentStrategy` | `service.payment` | Hợp đồng `supports()`, `validate(req, total, now)`, `execute(req, total, orderCode, now)` cho từng phương thức thanh toán. |
| **Backend (OOP Pattern)** | **Slot** | `PaymentProcessor.strategies` (`Map<PaymentMethodType, PaymentStrategy>`) | `service.payment` | *Spring DI plugin slot*: tự nạp mọi bean `@Component implements PaymentStrategy`; thêm phương thức thứ 6 không cần sửa `SalesService` hay `BonsaiOrder`. |
| **Backend (OOP Pattern)** | **Hook** | `PaymentProcessor.allowedMethodsFor(user)` & `validate(...)` | `service.payment` | Hook lọc danh sách phương thức theo kênh (`STAFF`/`CUSTOMER`) và chặn gửi sai kênh (`400`) trước khi khóa tồn kho. |
| **Backend (Data / Salespoint)** | **Interface** | `BonsaiCatalog`, `StockReceiptRepository`, `VoucherRepository`, `OrderThresholdPolicyRepository`, `OrderManagement<BonsaiOrder>`, `UniqueInventory<UniqueInventoryItem>`, `UserAccountManagement` | `repository/` & Salespoint | Hợp đồng truy xuất dữ liệu; tầng `Controller` và `View` không được gọi trực tiếp. |
| **Backend (Data / Salespoint)** | **Slot** | `BonsaiProduct`, `BonsaiOrder`, `BonsaiPaymentMethod` (`@Lob Order.paymentMethod`), `OrderThresholdPolicy` | `model/` | Điểm cắm mở rộng đa hình vào mô hình `Product`, `Order`, `PaymentMethod` của Salespoint và cấu hình ngưỡng động trong DB (`D8`). |
| **Backend (Data / Salespoint)** | **Hook** | `OrderEvents.OrderCompleted` / `OrderCanceled` → `InventoryListeners` | Salespoint `Orders` → `Inventory` | Hook sự kiện miền nội bộ: `completeOrder()` tự trừ kho, `cancelOrder()` phát `OrderCompleted` rồi `OrderCanceled` giữ tồn ròng `= 0` (`D9`). |
| **Backend (Spring Framework)** | **Hook** | `AuthenticationSuccessHandler`, `AuthenticationFailureHandler`, `AccessDeniedHandlerImpl` | `config/SecurityConfig.java` | Hook vòng đời xác thực/phân quyền: điều hướng trang đích theo vai trò, tách `DisabledException` → `/login?disabled`, forward `403` về `/error`. |
| **Backend (Spring Framework)** | **Hook** | `@EnableMethodSecurity` + `@PreAuthorize`, `@LoggedIn`, `GlobalExceptionHandler` (`@ControllerAdvice`), `DataInitializer` (`ApplicationRunner` / `DataInitializer`) | `config/`, `controller/`, `exception/` | Hook kiểm tra quyền lớp 2, tiêm tài khoản đăng nhập hiện tại, bắt lỗi tập trung thành view tiếng Việt, và seed dữ liệu lũy đẳng khi khởi động. |
| **Backend (Spring Config)** | **Slot** | Spring Datasource Profile (`default` H2 / `mysql`) & env-var `BONSAICARE_SEED_*_PASSWORD` | `src/main/resources/application*.yaml` | Điểm cắm thay thế CSDL (`H2 file` ↔ `MySQL 8+`) và mật khẩu seed bên ngoài mã nguồn Git (`NFR-02`). |
| **Frontend (Thymeleaf)** | **Slot** | `layout:decorate="~{fragments/layout}"`, `layout:fragment="content"`, `layout:title-pattern="$CONTENT_TITLE - BonsaiCare"` | `templates/fragments/layout.html` | *Master Layout slot*: mọi trang con cắm nội dung chính và tiêu đề riêng vào khung header/footer Bootstrap 5 thống nhất. |
| **Frontend (Thymeleaf)** | **Slot** | Role-aware Navbar Slot (`sec:authorize`) | `templates/fragments/layout.html` | Hiển thị menu khác nhau cho `isAnonymous()`, `MANAGER`, `STAFF`, `CUSTOMER`, và `MANAGER + STAFF`. |
| **Frontend (Thymeleaf)** | **Slot** | Dynamic Payment Channel Form Slot | `templates/cart/` | Kết xuất đúng khối nhập liệu theo `allowedMethods` (`CASH`/`CARD`/`QR` cho `STAFF`; `COD`/`CARD`/`QR`/`PAY_LATER` cho `CUSTOMER`) kèm khối SVG/Canvas QR preview nội bộ. |
| **Frontend (Thymeleaf)** | **Slot** | Status/Error View Slots (`403.html`, `404.html`, `500.html`) & Banner Slot (`${param.*}`, `flash*`) | `templates/error/`, `auth/login.html`, `cart/`, `order/` | Vị trí cắm trang lỗi tiếng Việt từ `BasicErrorController` / `GlobalExceptionHandler` và thông báo trạng thái (`error`, `logout`, `registered`, `disabled`, `expired`). |
| **Frontend (Thymeleaf)** | **Hook** | `th:action` (CSRF hidden field), `th:object`/`th:field`/`th:errors` (Bean Validation binding) | Tất cả form Thymeleaf | Tự động gắn token `_csrf`, ánh xạ trường DTO và hiển thị lỗi từng trường khi trả `HTTP 400` mà vẫn giữ dữ liệu không nhạy cảm. |

### 2.5. Góc nhìn triển khai (Deployment View)

![Sơ đồ triển khai BonsaiCare](uml/architecture/deployment.png)

*Hình 4. Sơ đồ triển khai ứng dụng BonsaiCare (Deployment Diagram).* [Xem ảnh lớn (SVG)](uml/architecture/deployment.svg) · [Mã PlantUML](uml/architecture/deployment.puml)

Hệ thống chạy dưới dạng **một tệp JAR thực thi duy nhất** trên máy chủ cục bộ hoặc máy trình diễn (không yêu cầu Docker/container trong phạm vi đồ án):

- **Client Device (`Web browser`):** Trình duyệt hiện đại (Chrome/Edge/Firefox) giao tiếp HTTP/TCP cổng `8080` gửi HTML form kèm cookie phiên `JSESSIONID` (`HttpOnly`) và token `_csrf`.
- **Application Host (`Java 25 JVM`):** Thực thi `bonsaicare-0.0.1-SNAPSHOT.jar` (Spring Boot 4.2.0 + Salespoint 11.0.0 + Tomcat nhúng).
- **Lựa chọn CSDL `{xor}` khi khởi động:**

| Profile Spring | Chuỗi kết nối mặc định | Nơi lưu dữ liệu | H2 Console | Lệnh khởi chạy (PowerShell) |
| :--- | :--- | :--- | :---: | :--- |
| **`default`** *(mặc định)* | `jdbc:h2:file:./data/bonsaicare;DB_CLOSE_ON_EXIT=FALSE` | Tệp cục bộ `./data/bonsaicare.mv.db` | Bật tại `/h2-console` *(chỉ dev)* | `.\mvnw.cmd spring-boot:run` |
| **`mysql`** | `${DB_URL:jdbc:mysql://localhost:3306/bonsaicare?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh}` | Dịch vụ `MySQL 8+` (Schema `bonsaicare`, `Connector/J`) | **Tắt** (`enabled: false`) | `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=mysql"` |
| **`test`** *(JUnit)* | H2 in-memory (`src/test/resources/application.yaml`) | RAM (hủy sau khi chạy xong test) | Tắt | `.\mvnw.cmd test` |

**Biến môi trường cấu hình (Slot cấu hình ngoài Git):**

| Biến môi trường | Áp dụng | Giá trị mặc định / Ghi chú |
| :--- | :---: | :--- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Profile `mysql` | `localhost:3306/bonsaicare`, `root`, chuỗi rỗng (cấu hình ngoài khi triển khai). |
| `BONSAICARE_SEED_*_PASSWORD` | `DataInitializer` | Mật khẩu demo cho 06 tài khoản hoạt động mẫu (đọc qua môi trường, không lưu mật khẩu thật vào Git theo `NFR-02`). |

---

<a id="3-data-design"></a>

## 3. Thiết kế Dữ liệu (Data Design)

### 3.1. Sơ đồ ERD & Mô hình thực thể JPA (ERD & JPA Entity Model)

![Sơ đồ thực thể và quan hệ logic (ERD)](uml/architecture/erd.png)

*Hình 5. Sơ đồ thực thể và quan hệ logic của BonsaiCare (13 thực thể).* [Xem ảnh lớn (SVG)](uml/architecture/erd.svg) · [Mã PlantUML](uml/architecture/erd.puml)

![Sơ đồ lớp thực thể và quan hệ JPA](uml/entity_class_diagram.png)

*Hình 6. Sơ đồ lớp thực thể và quan hệ JPA (Salespoint 11.0.0 & BonsaiCare).* [Xem ảnh lớn (SVG)](uml/entity_class_diagram.svg) · [Mã PlantUML](uml/entity_class_diagram.puml)

**Quy ước mô hình dữ liệu:**

- **`PK`:** Khóa chính · **`UK`:** Khóa duy nhất · **`FK`:** Khóa ngoại quan hệ · **`ref`:** Mã định danh tham chiếu xuyên ranh giới *aggregate* của Salespoint (`userAccountIdentifier`, `productIdentifier`, `productId`) — không tạo ràng buộc FK cứng gây phụ thuộc vòng · **`snapshot`:** Giá trị sao chép bất biến tại thời điểm giao dịch (`BR-08`).
- **Đồng bộ quy tắc `email` duy nhất:** Cột `USER_ACCOUNT.email` mang ràng buộc **`<<UK>>`** trong Hình 5 (`erd.puml`), đã được đồng bộ 100% với [SRS_BonsaiCare.md](SRS_BonsaiCare.md), [T03](requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md) và [T08](reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md) (chuẩn hóa `trim().toLowerCase()`, trùng ném `DuplicateEmailException`, `HTTP 400`).
- **Tên bảng vật lý:** Hibernate tự sinh/cập nhật lược đồ qua `ddl-auto: update` trên H2 và MySQL; `BonsaiProduct`/`BonsaiOrder` kế thừa bảng nền `PRODUCT`/`ORDERS` của Salespoint (`SINGLE_TABLE` hoặc theo cấu hình JPA mặc định của Salespoint 11.0.0).

<a id="32-data-dictionary"></a>

### 3.2. Từ điển Dữ liệu (Data Dictionary)

#### 1. `USER_ACCOUNT` *(Salespoint `UserAccount`)*

| Tên cột | Kiểu dữ liệu (SQL/JPA) | Null | Khóa | Ràng buộc & Ghi chú nghiệp vụ |
| :--- | :--- | :---: | :---: | :--- |
| `account_id` | `UUID` / `UserAccountIdentifier` | NO | **PK** | Định danh duy nhất tài khoản Salespoint. |
| `username` | `VARCHAR(30)` | NO | **UK** | `trim().toLowerCase()`, 4–30 ký tự `[a-z0-9_-]`, duy nhất toàn hệ thống (không phân biệt hoa thường). |
| `password` | `VARCHAR(100)` (`EncryptedPassword`) | NO | — | Băm một chiều **BCrypt**; tuyệt đối không lưu văn bản thuần (`NFR-02`). |
| `firstname` | `VARCHAR(100)` | NO | — | Tách từ `fullName` (nếu 1 từ thì lưu toàn bộ vào `firstname`). |
| `lastname` | `VARCHAR(100)` | YES | — | Tách từ `fullName` (nếu 1 từ thì lưu `""`). |
| `email` | `VARCHAR(150)` | NO | **UK** | `trim().toLowerCase()`, đúng định dạng `@Email`, **duy nhất toàn hệ thống** (`DuplicateEmailException` khi trùng). |
| `enabled` | `BOOLEAN` | NO | — | Mặc định `true` khi tự đăng ký (`D16`); `false` bị chặn tại `/login?disabled`. |

#### 2. `ACCOUNT_ROLE` *(Salespoint `@ElementCollection` của `Role`)*

| Tên cột | Kiểu dữ liệu (SQL/JPA) | Null | Khóa | Ràng buộc & Ghi chú nghiệp vụ |
| :--- | :--- | :---: | :---: | :--- |
| `account_id` | `UUID` | NO | **PK, FK** | Tham chiếu `USER_ACCOUNT.account_id`. |
| `role_name` | `VARCHAR(32)` | NO | **PK** | `MANAGER`, `STAFF`, `CUSTOMER` (`Role.toAuthority()` tự thêm tiền tố `ROLE_`). |

#### 3. `PRODUCT` (`BonsaiProduct extends Product`)

| Tên cột | Kiểu dữ liệu (SQL/JPA) | Null | Khóa | Ràng buộc & Ghi chú nghiệp vụ |
| :--- | :--- | :---: | :---: | :--- |
| `product_id` | `UUID` / `ProductIdentifier` | NO | **PK** | Định danh kỹ thuật Salespoint. |
| `product_code` | `VARCHAR(30)` | NO | **UK** | `trim().toUpperCase()`, 3–30 ký tự `[A-Z0-9_-]`, **bất biến sau khi tạo** (`BR-PRD-01`). |
| `name` | `VARCHAR(150)` | NO | — | Dài 2–150 ký tự, không chỉ khoảng trắng. |
| `price` | `DECIMAL / MonetaryAmount` (`BIGINT` VND) | NO | — | Số nguyên đồng `VND > 0`, không dùng `float`/`double` (`A-04`, `BR-PRD-02`). |
| `business_status` | `VARCHAR(20)` (`ProductStatus`) | NO | — | `ACTIVE` \| `INACTIVE` (mặc định `ACTIVE`; cấm xóa cứng `BR-PRD-04`). |
| `category` | `VARCHAR(30)` (`ProductCategory`) | NO | — | `FERTILIZER`, `SOIL`, `WATERING_CAN`, `PRUNING_TOOL`. **Khóa sửa khi có tồn/giao dịch (`D4`).** |
| `sale_unit` | `VARCHAR(20)` (`SaleUnit`) | NO | — | `BAG`, `BOX`, `SACK`, `PIECE`, `SET` (`A-02`). **Khóa sửa (`D4`).** |
| `packaging_spec` | `VARCHAR(100)` | NO | — | Dài 2–100 ký tự (vd: `"Túi 1 kg"`). **Khóa sửa (`D4`).** |
| `expiry_date` | `DATE` (`LocalDate`) | YES | — | `FERTILIZER` bắt buộc; `SOIL` tùy chọn (`D3`); dụng cụ bền luôn `NULL`. **Khóa sửa (`D4`).** |
| `description` | `VARCHAR(500)` | YES | — | Mô tả thuần chữ, tối đa 500 ký tự (không upload ảnh, `A-12`). |

#### 4. `PRODUCT_PLANT_TYPE` (`@ElementCollection` của `PlantType`)

| Tên cột | Kiểu dữ liệu (SQL/JPA) | Null | Khóa | Ràng buộc & Ghi chú nghiệp vụ |
| :--- | :--- | :---: | :---: | :--- |
| `product_id` | `UUID` | NO | **PK, FK** | Tham chiếu `PRODUCT.product_id`. |
| `plant_type` | `VARCHAR(40)` (`PlantType`) | NO | **PK** | Tối thiểu 1 giá trị; nếu chứa `GENERAL` thì cấm chọn thêm loại cây khác (`D6`). |

#### 5. `PRODUCT_CARE_PURPOSE` (`@ElementCollection` của `CarePurpose`)

| Tên cột | Kiểu dữ liệu (SQL/JPA) | Null | Khóa | Ràng buộc & Ghi chú nghiệp vụ |
| :--- | :--- | :---: | :---: | :--- |
| `product_id` | `UUID` | NO | **PK, FK** | Tham chiếu `PRODUCT.product_id`. |
| `care_purpose` | `VARCHAR(40)` (`CarePurpose`) | NO | **PK** | Tối thiểu 1 giá trị từ 06 mục đích chăm sóc chuẩn hóa. |

#### 6. `UNIQUE_INVENTORY_ITEM` *(Salespoint `UniqueInventoryItem`)*

| Tên cột | Kiểu dữ liệu (SQL/JPA) | Null | Khóa | Ràng buộc & Ghi chú nghiệp vụ |
| :--- | :--- | :---: | :---: | :--- |
| `inventory_item_id` | `UUID` / `InventoryItemIdentifier` | NO | **PK** | Khóa kỹ thuật Salespoint. |
| `product_id` | `UUID` | NO | **FK, UK** | Quan hệ `1–1` với `PRODUCT`; khởi tạo tồn `= 0` khi tạo SP mới. |
| `quantity` | `INTEGER / Quantity (Metric.UNIT)` | NO | — | Số nguyên `>= 0`; khóa `PESSIMISTIC_WRITE` khi checkout và restock (`D12`). |

#### 7. `STOCK_RECEIPT` *(Chứng từ nhập kho `append-only`)*

| Tên cột | Kiểu dữ liệu (SQL/JPA) | Null | Khóa | Ràng buộc & Ghi chú nghiệp vụ |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `BIGINT` (`Long`, auto) | NO | **PK** | Khóa kỹ thuật nội bộ. |
| `receipt_number` | `VARCHAR(36)` (`UUID`) | NO | **UK** | Mã phiếu `GUID` 36 ký tự tự sinh phía máy chủ, bất biến (`D11`). |
| `product_id` | `UUID` | NO | **FK** | Tham chiếu `PRODUCT.product_id` (`@ManyToOne`). |
| `product_code` | `VARCHAR(30)` | NO | — | Bản chụp mã SP lúc nhập. |
| `product_name` | `VARCHAR(150)` | NO | — | Bản chụp tên SP lúc nhập. |
| `quantity` | `INTEGER` | NO | — | Số nguyên dương `> 0` (`BR-01`). |
| `stock_before` | `INTEGER` | NO | — | Tồn ngay trước khi cộng (sau khi khóa `PESSIMISTIC_WRITE`, `>= 0`). |
| `stock_after` | `INTEGER` | NO | — | Luôn thỏa `stock_after = stock_before + quantity`. |
| `performed_by` | `VARCHAR(30)` | NO | — | Bản chụp `username` của `MANAGER` từ phiên đăng nhập. |
| `received_at` | `TIMESTAMP` (`LocalDateTime`) | NO | — | Thời điểm `BusinessTime.getTime()` theo `UTC+7` (`D13`). |
| `receipt_note` | `VARCHAR(255)` | YES | — | Ghi chú tùy chọn, tối đa 255 ký tự. |

#### 8. `ORDERS` (`BonsaiOrder extends Order`)

| Tên cột | Kiểu dữ liệu (SQL/JPA) | Null | Khóa | Ràng buộc & Ghi chú nghiệp vụ |
| :--- | :--- | :---: | :---: | :--- |
| `order_id` | `UUID` / `OrderIdentifier` | NO | **PK** | Khóa chính kỹ thuật Salespoint. |
| `order_code` | `VARCHAR(36)` (`UUID`) | NO | **UK** | Mã đơn `GUID` 36 ký tự hiển thị/tìm kiếm ở `FR-12` (`D11`). |
| `account_id` | `UUID` (`UserAccountIdentifier`) | NO | `ref` | ID chủ đơn (`STAFF`/`MANAGER + STAFF`/`CUSTOMER`) để kiểm tra quyền `A-07`. |
| `creator_username_snapshot` | `VARCHAR(30)` | NO | — | Bản chụp `username` người lập đơn (cho `MANAGER` tìm kiếm ở `FR-12`). |
| `date_created` | `TIMESTAMP` (`LocalDateTime`) | NO | — | Thời điểm tạo từ `BusinessTime` (`UTC+7`, hiển thị `dd/MM/yyyy HH:mm:ss`). |
| `order_status` | `VARCHAR(20)` (`OrderStatus`) | NO | — | `OPEN`, `PAID`, `COMPLETED`, `CANCELED` (`OPEN`/`PAID` chỉ là trung gian). |
| `completed_at` | `TIMESTAMP` (`LocalDateTime`) | YES | — | Ghi khi đạt `COMPLETED`; `NULL` nếu `CANCELED`. |
| `cancel_reason` | `VARCHAR(255)` | YES | — | Lý do thất bại mô phỏng khi `order_status = CANCELED` (`D9`). |
| `subtotal_amount` | `BIGINT` (`VND`) | NO | — | Tổng `line_total` gốc trước giảm giá (`>= 0`). |
| `applied_voucher_code` | `VARCHAR(30)` | YES | `snapshot` | Mã voucher đã áp (`NULL` nếu không dùng mã). |
| `applied_voucher_snapshot` | `VARCHAR(500)` | YES | — | Bản chụp chuỗi cấu hình voucher tại thời điểm bán (`D12`, `EX05-BR07`). |
| `total_discount_amount` | `BIGINT` (`VND`) | NO | — | Tổng giảm giá tuyệt đối (`0 <= total_discount_amount <= subtotal_amount`). |
| `applied_discounts_summary` | `VARCHAR(500)` | YES | `snapshot` | Tóm tắt từng khoản giảm giá (`Voucher ...; Ưu đãi ngưỡng ...`). |
| `payment_method` | `BLOB / LOB` (`BonsaiPaymentMethod`) | NO | — | Giá trị tuần tự hóa `@Lob` của Salespoint (chỉ `methodType`, `description`, `maskedSummary`). |
| `payment_method_type` | `VARCHAR(30)` (`PaymentMethodType`) | NO | — | `CASH`, `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`. |
| `payment_status` | `VARCHAR(20)` (`PaymentStatus`) | NO | — | `PAID`, `PENDING_COD`, `DEFERRED`, `FAILED`. |
| `payment_reference` | `VARCHAR(36)` (`UUID`) | NO | — | Mã tham chiếu giao dịch thanh toán mô phỏng dạng `GUID`. |
| `payment_details_snapshot` | `VARCHAR(1000)` | NO | — | Bản chụp an toàn: `cashReceived`/`changeAmount` (`CASH`); người nhận/SĐT/địa chỉ (`COD`); chỉ `**** **** **** XXXX`, chủ thẻ, `MM/YY` (`CREDIT_CARD`); mã GD/nội dung CK (`QR`); kỳ hạn/hạn trả (`PAY_LATER`). **Cấm lưu full số thẻ & CVV (`PAY-BR03`).** |
| `payment_due_date` | `DATE` (`LocalDate`) | YES | — | Chỉ có giá trị khi `PAY_LATER` (`today + 14/30` ngày). |

#### 9. `ORDER_LINE` *(Salespoint `OrderLine`)*

| Tên cột | Kiểu dữ liệu (SQL/JPA) | Null | Khóa | Ràng buộc & Ghi chú nghiệp vụ |
| :--- | :--- | :---: | :---: | :--- |
| `order_line_id` | `UUID` / `OrderLineIdentifier` | NO | **PK** | Khóa kỹ thuật Salespoint. |
| `order_id` | `UUID` | NO | **FK** | Tham chiếu `ORDERS.order_id`. |
| `product_id` | `UUID` (`ProductIdentifier`) | NO | `ref` | Phục vụ `InventoryManagement.verifyAndUpdate(order)`. |
| `product_name` | `VARCHAR(150)` | NO | — | Tên dòng hàng Salespoint. |
| `quantity` | `INTEGER / Quantity` | NO | — | Số nguyên dương `> 0`. |
| `price` | `MonetaryAmount` (`VND`) | NO | — | Thành tiền/giá dòng do Salespoint quản lý. |

#### 10. `ORDER_ITEM_SNAPSHOT` (`@ElementCollection` / `@Embeddable`)

| Tên cột | Kiểu dữ liệu (SQL/JPA) | Null | Khóa | Ràng buộc & Ghi chú nghiệp vụ |
| :--- | :--- | :---: | :---: | :--- |
| `order_id` | `UUID` | NO | **PK, FK** | Tham chiếu `ORDERS.order_id`. |
| `product_id` | `UUID` (`ProductIdentifier`) | NO | **PK, ref** | Khóa kép `(order_id, product_id)` do giỏ cộng dồn SP trùng (`T02`); chỉ dùng đối chiếu cờ `INACTIVE` ở `FR-12`. |
| `product_code` | `VARCHAR(30)` | NO | — | Bản chụp mã SP lúc bán. |
| `product_name` | `VARCHAR(150)` | NO | — | Bản chụp tên SP lúc bán. |
| `packaging_spec` | `VARCHAR(100)` | NO | — | Bản chụp quy cách đóng gói lúc bán. |
| `sale_unit` | `VARCHAR(20)` | NO | — | Bản chụp đơn vị bán lúc bán. |
| `unit_price_at_sale` | `BIGINT` (`VND`) | NO | — | Đơn giá tại đúng thời điểm bán (`> 0`). |
| `quantity` | `INTEGER` | NO | — | Số lượng mua (`> 0`, `BR-01`). |
| `line_total` | `BIGINT` (`VND`) | NO | — | `unit_price_at_sale × quantity` (tính ở máy chủ, `BR-04`). |

#### 11. `CHARGE_LINE` *(Salespoint `ChargeLine`)*

| Tên cột | Kiểu dữ liệu (SQL/JPA) | Null | Khóa | Ràng buộc & Ghi chú nghiệp vụ |
| :--- | :--- | :---: | :---: | :--- |
| `charge_line_id` | `UUID` / `ChargeLineIdentifier` | NO | **PK** | Khóa kỹ thuật Salespoint. |
| `order_id` | `UUID` | NO | **FK** | Tham chiếu `ORDERS.order_id`. |
| `description` | `VARCHAR(200)` | NO | — | Diễn giải khoản giảm (vd: `"Voucher BONSAI10 (-10%)"`). |
| `price` | `MonetaryAmount` (`VND`) | NO | — | **Giá trị âm** (chỉ ghi khi thực giảm `> 0 đ`, `D8`); đảm bảo `Order.getTotal() == payableTotal`. |

#### 12. `VOUCHER`

| Tên cột | Kiểu dữ liệu (SQL/JPA) | Null | Khóa | Ràng buộc & Ghi chú nghiệp vụ |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `BIGINT` (`Long`, auto) | NO | **PK** | Khóa kỹ thuật. |
| `code` | `VARCHAR(30)` | NO | **UK** | `trim().toUpperCase()`, 3–30 ký tự `[A-Z0-9_-]`, **bất biến sau khi tạo** (`D8`). |
| `description` | `VARCHAR(200)` | NO | — | Mô tả điều kiện voucher (2–200 ký tự). |
| `discount_type` | `VARCHAR(20)` (`DiscountType`) | NO | — | `PERCENTAGE` \| `FIXED_AMOUNT`. |
| `discount_value` | `BIGINT` (`Long`) | NO | — | `PERCENTAGE`: số nguyên `1..99` (`D8`); `FIXED_AMOUNT`: `> 0` VND. |
| `max_discount_amount` | `BIGINT` (`Long`) | YES | — | Trần giảm giá `> 0` VND (chỉ cho `PERCENTAGE`; `FIXED_AMOUNT` luôn `NULL`). |
| `min_order_amount` | `BIGINT` (`Long`) | NO | — | Ngưỡng tạm tính tối thiểu `>= 0` VND (mặc định `0`). |
| `valid_from` | `TIMESTAMP` (`LocalDateTime`) | NO | — | Bắt đầu hiệu lực (`UTC+7`, bao gồm biên `valid_from <= now`). |
| `valid_to` | `TIMESTAMP` (`LocalDateTime`) | NO | — | Kết thúc hiệu lực (`UTC+7`, bao gồm biên `now <= valid_to`); bắt buộc **`valid_to > valid_from`** (`D8`). |
| `active` | `BOOLEAN` | NO | — | Bật/tắt mềm (không xóa cứng voucher). |

#### 13. `ORDER_THRESHOLD_POLICY` *(Singleton Row — `D8`)*

| Tên cột | Kiểu dữ liệu (SQL/JPA) | Null | Khóa | Ràng buộc & Ghi chú nghiệp vụ |
| :--- | :--- | :---: | :---: | :--- |
| `id` | `BIGINT` (`Long`) | NO | **PK** | 01 bản ghi duy nhất seed lũy đẳng nếu bảng rỗng. |
| `enabled` | `BOOLEAN` | NO | — | Mặc định `true`. |
| `min_order_amount` | `BIGINT` (`Long`) | NO | — | Ngưỡng tạm tính gốc `>= 0` VND (mặc định `500_000`). |
| `discount_amount` | `BIGINT` (`Long`) | NO | — | Số tiền giảm `> 0` VND khi `enabled = true` (mặc định `20_000`). |
| `label` | `VARCHAR(150)` | NO | — | Nhãn hiển thị (mặc định `"Ưu đãi đơn từ 500.000 VND"`). |
| `updated_at` | `TIMESTAMP` (`LocalDateTime`) | NO | — | Lần cập nhật cuối từ `BusinessTime.getTime()` (`UTC+7`). |

#### Tổng hợp Chỉ mục (Indexes) đề xuất & 09 Enum miền nghiệp vụ

| Bảng | Tên Index | Cột | Loại | Mục đích truy vấn |
| :--- | :--- | :--- | :---: | :--- |
| `USER_ACCOUNT` | `uk_user_account_username` | `(username)` | UNIQUE | Đăng nhập & chặn trùng `username` đồng thời (`D16`). |
| `USER_ACCOUNT` | `uk_user_account_email` | `(email)` | UNIQUE | Chặn trùng `email` đồng thời (đồng bộ `erd.puml`). |
| `PRODUCT` | `uk_product_code` | `(product_code)` | UNIQUE | Kiểm tra mã SP duy nhất toàn danh mục (`BR-PRD-01`). |
| `PRODUCT` | `idx_product_status_category` | `(business_status, category)` | B-TREE | Lọc danh mục `/catalog` (`ACTIVE`) và `EX-04`. |
| `UNIQUE_INVENTORY_ITEM` | `uk_inventory_product_id` | `(product_id)` | UNIQUE | Tra cứu và khóa `PESSIMISTIC_WRITE` theo `product_id`. |
| `STOCK_RECEIPT` | `uk_stock_receipt_number` | `(receipt_number)` | UNIQUE | Đối chiếu mã phiếu `GUID`. |
| `STOCK_RECEIPT` | `idx_stock_receipt_product_received_at` | `(product_id, received_at DESC)` | B-TREE | `existsByProduct` (`D4`) & lọc lịch sử nhập mới nhất trước. |
| `ORDERS` | `uk_orders_order_code` | `(order_code)` | UNIQUE | Tìm đơn hàng theo `orderCode` (`FR-12`). |
| `ORDERS` | `idx_orders_account_created` | `(account_id, date_created DESC)` | B-TREE | Danh sách đơn riêng của `STAFF`/`CUSTOMER` (`A-07`). |
| `ORDERS` | `idx_orders_status_created` | `(order_status, date_created DESC)` | B-TREE | Danh sách đơn `MANAGER` lọc `COMPLETED`/`CANCELED`. |
| `VOUCHER` | `uk_voucher_code` | `(code)` | UNIQUE | Xác thực & chống trùng mã voucher (`EX05-BR03`). |

**09 Enum miền (`com.oosd.bonsaicare.model`):** `ProductCategory` (4), `SaleUnit` (5), `ProductStatus` (2), `ExpiryStatus` (3 — dẫn xuất), `PlantType` (7, `GENERAL` độc lập), `CarePurpose` (6), `DiscountType` (2), `PaymentMethodType` (`CASH`, `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`), `PaymentStatus` (`PAID`, `PENDING_COD`, `DEFERRED`, `FAILED`).

### 3.3. Lược đồ Trạng thái Phiên & Bộ nhớ (Session & In-Memory State Schema — Không dùng Redis/NoSQL)

Hệ thống **không sử dụng Redis hay NoSQL**. Ở quy mô một cửa hàng, một tiến trình JVM (`A-01`), lưu trạng thái giỏ và xác thực trực tiếp trong **`HttpSession` phía máy chủ** giúp loại bỏ độ trễ mạng, tránh phụ thuộc dịch vụ ngoài (`NFR-06`) và đảm bảo tự động cô lập dữ liệu giữa các tài khoản (`TC-CUS-05`).

| Key trong `HttpSession` / Cookie | Kiểu dữ liệu | Quản lý bởi | Vòng đời & Cơ chế dọn dẹp | Ghi chú bảo mật |
| :--- | :--- | :--- | :--- | :--- |
| Cookie **`JSESSIONID`** | `String` (opaque ID) | Servlet Container (Tomcat) | Tạo/tái sinh khi đăng nhập (`changeSessionId()`); `server.servlet.session.timeout: 30m`; xóa khi `POST /logout`. | `HttpOnly`, `SameSite=Lax`, bật `Secure` khi chạy sau HTTPS (`NFR-02`). |
| **`SPRING_SECURITY_CONTEXT`** | `SecurityContext` | Spring Security | Tạo sau xác thực `POST /login`; xóa khi `POST /logout` hoặc hết phiên `30m`. | Chứa `UserDetails` và authorities `ROLE_MANAGER` / `ROLE_STAFF` / `ROLE_CUSTOMER`. |
| **`cart`** | `org.salespointframework.order.Cart` | `@SessionAttributes` (`CartController`) | Khởi tạo rỗng khi vào `/cart`; xóa sạch (`cart.clear()`) khi checkout `COMPLETED`; hủy cùng phiên khi logout/timeout. | **Không giữ chỗ tồn kho (`A-10`)**; không tin giá lưu cũ khi checkout (`PriceChangedException`). |
| **`appliedVoucherCode`** | `String` (nullable) | `@SessionAttributes` (`CartController`) | Gán khi áp mã hợp lệ; tự gỡ khi giỏ rỗng, bấm **Gỡ mã**, checkout `COMPLETED`, hoặc hủy phiên. | Tối đa `01` mã; luôn được kiểm tra lại mỗi lần đổi giỏ và khi checkout (`EX05-BR06`). |
| **`qrTransferReference`** | `String` (`GUID` 36 ký tự) | `@SessionAttributes` (`CartController`) | Sinh tự động khi dựng preview giỏ hàng; đối chiếu khớp trong `BankTransferQrPaymentStrategy`; **xoay vòng `GUID` mới** ngay sau checkout `COMPLETED`. | Ngăn dùng lại mã tham chiếu QR của giao dịch trước. |

> **Chú ý bảo mật:** Không bao giờ lưu `password`, `confirmPassword`, `cardNumber` hay `cardCvv` vào `HttpSession`.

---

<a id="4-detailed-design"></a>

## 4. Thiết kế Chi tiết (Detailed Design)

### 4.1. Sơ đồ Lớp tổng thể & Đặc tả Slot – Hook – Interface theo 07 phân hệ (Class Diagram)

![Sơ đồ lớp thiết kế tổng thể](uml/architecture/class.png)

*Hình 7. Sơ đồ lớp thiết kế tổng thể (Design Class Diagram — 47 lớp, 10 interface).* [Phóng to bản SVG](uml/architecture/class.svg) · [Mã PlantUML](uml/architecture/class.puml) · [Master DCD đầy đủ DTO/Exception/Config (`T07`)](uml/images/t07_01.svg) · [Zoom View miền lõi (`T07`)](uml/images/t07_02.svg)

| Phân hệ | Interfaces / Contracts | Hooks | Slots | Phương thức & Ranh giới Transaction trọng yếu |
| :--- | :--- | :--- | :--- | :--- |
| **1. Accounts & Access** | `UserAccountManagement`, `AuthenticationManagement`, `UserDetailsService` | `AuthenticationSuccessHandler`, `AuthenticationFailureHandler` (`DisabledException`), `AccessDeniedHandlerImpl`, `DataInitializer` | `SecurityFilterChain`, `BONSAICARE_SEED_*_PASSWORD` | `AccountService.registerCustomer(req)` (`@Transactional`): chuẩn hóa chữ thường `username` & `email`, kiểm tra trùng cả hai → `DuplicateUsernameException` / `DuplicateEmailException` (`400`), bắt `DataIntegrityViolationException`, gán cứng `Role.of("CUSTOMER")`. |
| **2. Product Catalog** | `BonsaiCatalog extends Catalog<BonsaiProduct>` | `@PreAuthorize("hasRole('MANAGER')")` (`/products/**`), `hasAnyRole('STAFF','CUSTOMER')` (`/catalog/**`), `BusinessTime.getTime()` | `BonsaiProduct extends Product` (chứa tập `PlantType`, `CarePurpose`) | `ProductService.createProduct` (`@Transactional`): lưu SP `ACTIVE` + khởi tạo `UniqueInventoryItem` tồn `0`. `updateProduct`: khóa mã SP + khóa 04 trường (`D4`). `discontinueProduct` / `reactivateProduct` (`expiryDate >= today`). `searchActiveCatalog` ép `ACTIVE`. |
| **3. Inventory & Receipts** | `UniqueInventory<UniqueInventoryItem>`, `StockReceiptRepository` | `OrderEvents` listener (giảm/hoàn kho từ `Orders`), `@PreAuthorize("hasRole('MANAGER')")` | Custom JPQL `LockModeType.PESSIMISTIC_WRITE` (`acquirePessimisticLock`) | `InventoryService.restock(productId, qty, note, performer)` (`@Transactional`): kiểm tra `ACTIVE`, chưa quá hạn (`D3`/`D5`), `qty > 0`, `note <= 255`, khóa `PESSIMISTIC_WRITE`, cộng tồn và lưu `StockReceipt` (`GUID`) nguyên tử. |
| **4. Promotions & Pricing** | `VoucherRepository`, `OrderThresholdPolicyRepository`, `PriceCalculator` | `PricingDecorator.applyDiscount(...)` (Template Method) | `PricingDecorator.wrappedCalculator`, bảng DB `OrderThresholdPolicy` | `VoucherService.validateAndGet(code, subtotal, now)`, `createVoucher`/`updateVoucher` (khóa `code`, `1..99%`, `validTo > validFrom`), `toggleActive`, `updateThresholdPolicy`. |
| **5. Cart & Checkout** | `Cart`, `OrderManagement<BonsaiOrder>` | `@SessionAttributes`, `@LoggedIn`, `@Transactional(rollbackFor = OrderCompletionFailure.class)` | `PricingPipelineFactory`, `PaymentProcessor`, `CartController` (gộp `/sales/checkout`) | `CartService.addItem`/`updateItemQuantity` (chặn vượt tồn `D10`), `recalculate` (dựng `QrPaymentPreview`). `SalesService.checkout`: kiểm tra đổi giá (`409`), voucher, thanh toán (`400`), khóa `PESSIMISTIC_WRITE` theo `productId` tăng dần, xử lý `COMPLETED` hoặc `cancelOrder` trong cùng transaction (`D9`). |
| **6. Simulated Payments** | `PaymentStrategy` | `PaymentProcessor.allowedMethodsFor`, `validate` (chặn kênh `400`) | `PaymentProcessor.strategies` (`List<PaymentStrategy>`), `Order.paymentMethod` (`@Lob`) | `PaymentProcessor.resolve`, `validate`, `process`, `generateQrPreview`. |
| **7. Order History** | `OrderManagement<BonsaiOrder>` | `@PreAuthorize("hasAnyRole('MANAGER','STAFF','CUSTOMER')")`, kiểm tra chủ đơn `A-07` | DTO độc lập `OrderSummaryView`, `OrderDetailView` (không lộ entity Hibernate) | `OrderQueryService.findOrders` & `getOrderDetail` (`@Transactional(readOnly = true)`, `open-in-view: false`): `MANAGER` xem toàn cửa hàng, `STAFF` thuần & `CUSTOMER` chỉ đơn mình (`403` khác chủ, `404` không tồn tại). |

> **Đồng bộ UML & mã nguồn:** Cả sơ đồ tuần tự `t06_04` (Hình 14) và Master DCD `t07_01` đều đã đồng bộ đầy đủ cả `DuplicateUsernameException` lẫn `DuplicateEmailException` (khớp `USER_ACCOUNT.email <<UK>>` trong `erd.puml`), làm chuẩn thống nhất cho giai đoạn cài đặt `D03`.

<a id="42-design-patterns"></a>

### 4.2. Mẫu Thiết kế áp dụng (Design Patterns — Lựa chọn, Lý do & Lợi ích)

Tuân thủ đúng tinh thần Mục 8.4 của đề bài, BonsaiCare **chỉ áp dụng các mẫu thiết kế giải quyết trực tiếp bài toán kỹ thuật và nghiệp vụ thực tế** — không áp dụng mẫu cho đủ số lượng, và **không tự xây dựng lại** các cơ chế mà Spring Boot hay Salespoint Framework 11.0.0 đã cung cấp sẵn. Toàn bộ các mẫu được phân tách rõ thành 02 nhóm: **04 mẫu GoF do nhóm tự thiết kế & cài đặt** và **04 nhóm mẫu Kiến trúc, Dữ liệu & Tích hợp Framework**.

| STT | Mẫu thiết kế | Phân loại | Vị trí áp dụng | Vấn đề cốt lõi giải quyết | Cấp độ cài đặt |
| :-: | :--- | :---: | :--- | :--- | :--- |
| 1 | **Decorator** | GoF — Structural | `service.pricing` (`PriceCalculator`, `PricingDecorator`, 03 concrete decorators) | Xếp chồng linh hoạt `0..1` voucher (`%` có trần hoặc tiền cố định) + `0..1` ưu đãi tự động theo ngưỡng (`EX-05`, `D8`). | Nhóm tự thiết kế & cài đặt |
| 2 | **Template Method** | GoF — Behavioral | `PricingDecorator.calculate()` + hook `applyDiscount()` | Cố định thứ tự gọi tầng trong trước khi áp công thức giảm giá của từng decorator (`EX-05`). | Nhóm tự thiết kế & cài đặt |
| 3 | **Simple Factory** | GoF — Creational | `PricingPipelineFactory.buildCalculator(Voucher)` | Đóng gói việc đọc `OrderThresholdPolicy` từ DB và lắp ráp nhất quán chuỗi Decorator (`EX-05`, `D8`). | Nhóm tự thiết kế & cài đặt |
| 4 | **Strategy** | GoF — Behavioral | `service.payment` (`PaymentProcessor`, `PaymentStrategy`, 05 concrete strategies) | Tách biệt quy tắc kênh, xác thực, che thẻ PCI và tạo snapshot cho 05 phương thức thanh toán mô phỏng (`FR-09`, `D15`, `D17`, `PAY-BR01`..`06`). | Nhóm tự thiết kế & cài đặt |
| 5 | **Repository** | Data Access / DDD | `repository/` (04 custom repos) + Salespoint (`UniqueInventory`, `OrderManagement`, `UserAccountManagement`) | Tách logic nghiệp vụ khỏi SQL/JPA và CSDL vật lý (`H2 File` ↔ `MySQL 8+`) (`NFR-05`, `ADR-01`). | Mở rộng từ Spring Data & Salespoint |
| 6 | **DTO, Value Object & Immutable Snapshot** | Enterprise / DDD | `dto/`, `service.pricing`, `service.payment`, `OrderItemSnapshot` (`@Embeddable`), `*Snapshot` | An toàn khi tắt `open-in-view`, chống mass-assignment (`D16`) và đóng băng lịch sử giá/voucher/thanh toán (`BR-08`, `D13`, `EX05-BR07`, `PAY-BR03`/`06`). | Nhóm tự thiết kế & cài đặt |
| 7 | **Domain Event / Observer** | Behavioral (Event) | `OrderEvents.OrderCompleted` / `OrderCanceled` → `InventoryListeners` → `InventoryManagement` | Tự động trừ kho khi `COMPLETED` và hoàn kho giữ tồn ròng `= 0` khi `cancelOrder` trong cùng transaction (`FR-11`, `BR-07`, `D9`). | Tái sử dụng từ Salespoint 11.0.0 |
| 8 | **Layered MVC / Front Controller, `@ControllerAdvice`, Composite View & PRG** | Architectural / Web | `DispatcherServlet`, 06 Thin Controllers, `GlobalExceptionHandler`, `layout.html`, `302 Redirect` | Tách tầng HTTP/nghiệp vụ (`NFR-05`), chuẩn hóa lỗi tiếng Việt không lộ stack trace (`NFR-01`), dùng chung khung UI Bootstrap 5 và chặn F5 gửi trùng đơn (`D11`). | Tích hợp Spring Boot MVC & Thymeleaf |

#### 4.2.1. Decorator Pattern — Xếp chồng Khuyến mãi & Tính tiền động (`service.pricing`)

![Cụm Decorator Pattern tính giá và khuyến mãi](uml/images/t05_03.png)

*Hình 8. Sơ đồ lớp cụm Decorator Pattern tính giá và khuyến mãi (`EX-05`).* [Xem ảnh lớn (SVG)](uml/images/t05_03.svg) · [Đặc tả chi tiết trong T05](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-03)

- **Vấn đề thiết kế & Vì sao sử dụng:** Chức năng mở rộng `EX-05` yêu cầu tính tổng thanh toán linh hoạt cho 0, 1 hoặc nhiều tầng giảm giá xếp chồng: tạm tính gốc → tối đa `01` mã voucher (`PERCENTAGE` nguyên `1..99%` có thể kèm trần `maxDiscountAmount`, hoặc `FIXED_AMOUNT`) → tối đa `01` ưu đãi tự động đạt ngưỡng từ `OrderThresholdPolicy` trong DB (`D8`), đồng thời đảm bảo `payableTotal = max(0, subtotal − totalDiscount)` và xuất từng khoản giảm tách bạch (`AppliedDiscount` → `ChargeLine` âm). Salespoint 11.0.0 không có sẵn pipeline xếp chồng khuyến mãi này. Hai phương án thay thế đều bị loại bỏ:
  - *Chuỗi `if-else` nguyên khối trong `SalesService` / `CartService`:* làm phình to lớp điều phối, trộn công thức làm tròn/cắt trần/kẹp không âm với giao dịch kho, khó kiểm thử đơn lẻ và vi phạm nguyên tắc Đóng–Mở (OCP).
  - *Kế thừa tĩnh tổ hợp* (ví dụ `PercentageWithThresholdCalculator`, `FixedWithThresholdCalculator`...): gây bùng nổ lớp con theo cấp số nhân (`2^n`) mỗi khi cửa hàng thêm một loại ưu đãi mới.
- **Cấu trúc thành phần, Slot – Hook – Interface & Quy tắc số học:**

| Vai trò trong Pattern | Lớp / Interface | Vai trò OOP (`Interface` / `Slot` / `Hook`) & Trách nhiệm |
| :--- | :--- | :--- |
| **Component** | `PriceCalculator` | **Interface:** hợp đồng `calculate(PricingContext): PriceBreakdown` dùng chung cho lõi và mọi tầng bọc. |
| **Concrete Component** | `BaseOrderPriceCalculator` | Khởi tạo `PriceBreakdown` gốc với `subtotalAmount = context.subtotalAmount`, `totalDiscountAmount = 0`, `payableTotal = subtotalAmount`. |
| **Abstract Decorator** | `PricingDecorator` | **Slot:** giữ tham chiếu kết tập `wrappedCalculator: PriceCalculator` (`o-->`); định nghĩa khung gọi tầng trong trước khi giảm giá. |
| **Concrete Decorator** | `PercentageVoucherDecorator` | Áp công thức `raw = floor(subtotal × rate / 100)`, cắt trần `min(raw, maxDiscountAmount)` nếu có, chặn cuối `min(discount, current.payableTotal)`; tạo `AppliedDiscount` (`sourceType = "VOUCHER_PERCENTAGE"`). |
| **Concrete Decorator** | `FixedAmountVoucherDecorator` | Áp công thức `discount = min(voucher.discountValue, current.payableTotal)`; tạo `AppliedDiscount` (`sourceType = "VOUCHER_FIXED"`). |
| **Concrete Decorator** | `OrderThresholdDiscountDecorator` | Xét ngưỡng trên **tạm tính gốc** (`context.subtotalAmount >= minOrderAmount`), tính `discount = min(discountAmount, current.payableTotal)`; **chỉ thêm `AppliedDiscount`/`ChargeLine` khi `discount > 0 VND`** (`D8`, `sourceType = "ORDER_THRESHOLD"`). |
| **Value Objects** | `PricingContext`, `PriceBreakdown`, `AppliedDiscount` | Dữ liệu bất biến (`PricingContext` mang tạm tính gốc & mốc thời gian; `PriceBreakdown.withDiscount(...)` tự kẹp `max(0, subtotal − totalDiscount)`; `AppliedDiscount` ánh xạ `1–1` sang `ChargeLine` âm của Salespoint). |

- **Quy tắc số học nguyên `VND`:** Mọi phép tính dùng `long` (`floor(subtotal × rate / 100)`), tuyệt đối không dùng `float`/`double` (`A-04`), xét ngưỡng ưu đãi trên `context.subtotalAmount` gốc, kẹp không âm `max(0, subtotal − totalDiscount)` và bỏ qua không tạo `AppliedDiscount`/`ChargeLine` nếu khoản giảm `== 0 VND` (`D8`).
- **Lợi ích cụ thể:**
  1. **Lắp ghép động lúc chạy (*Runtime Composition*):** tự do bật/tắt 0, 1 hay nhiều tầng ưu đãi tùy voucher và cấu hình `OrderThresholdPolicy` trong DB.
  2. **Tuân thủ nguyên tắc Đóng–Mở (OCP):** bổ sung ưu đãi mới (giảm dịp lễ, giảm riêng nhóm `FERTILIZER`) chỉ cần thêm `01` lớp con kế thừa `PricingDecorator`, không sửa `BaseOrderPriceCalculator` hay các decorator hiện hữu.
  3. **Đơn trách nhiệm (SRP) & dễ kiểm thử đơn vị (`NFR-07`):** mỗi decorator thuần toán học số nguyên, tách khỏi DB, Security và Inventory, giúp kiểm thử độc lập các biên làm tròn/cắt trần/kẹp `0 đ` (`TC-VCH-01`..`11`).
  4. **Đồng nhất nghiệp vụ (`BR-04`):** cả `CartService` (hiển thị giỏ) và `SalesService` (tính lại quyết định ở máy chủ khi checkout) tái sử dụng cùng một cơ chế tính giá.

#### 4.2.2. Template Method Pattern — Chuẩn hóa khung áp dụng Giảm giá (`PricingDecorator`)

- **Vấn đề thiết kế & Vì sao sử dụng:** Mọi lớp decorator trong cụm tính giá đều phải tuân thủ đúng một trình tự bất biến: gọi tầng trong `wrappedCalculator.calculate(context)` trước → nhận `PriceBreakdown` đã tính → áp công thức giảm giá riêng trên kết quả đó. Nếu để từng lớp con tự cài đặt lại toàn bộ `calculate(PricingContext)`, rất dễ phát sinh lặp mã khung, quên gọi tầng trong hoặc gọi sai thứ tự.
- **Cấu trúc & Cơ chế Hook:** Phương thức `PricingDecorator.calculate(PricingContext)` đóng vai trò **Template Method** cố định luồng ủy quyền `PriceBreakdown current = wrappedCalculator.calculate(context)` rồi kích hoạt **abstract hook** `# applyDiscount(PriceBreakdown current, PricingContext context)`. Ba lớp con (`PercentageVoucherDecorator`, `FixedAmountVoucherDecorator`, `OrderThresholdDiscountDecorator`) chỉ cần cài đặt duy nhất phần công thức giảm giá bên trong `applyDiscount(...)`.
- **Lợi ích cụ thể:**
  1. **Bảo toàn bất biến thứ tự tính toán (IoC ở cấp lớp):** mọi khoản giảm luôn cộng dồn đúng trên `PriceBreakdown` của bước trước và đi qua cơ chế kẹp không âm tại `PriceBreakdown.withDiscount(...)`.
  2. **Loại bỏ lặp mã (DRY) & giảm lỗi khi mở rộng:** khi viết thêm decorator mới, lập trình viên chỉ cần override đúng `01` phương thức `applyDiscount(...)`, không phải lặp lại mã gọi `wrappedCalculator`.

#### 4.2.3. Simple Factory Pattern — Đóng gói lắp ráp Chuỗi tính giá động (`PricingPipelineFactory`)

- **Vấn đề thiết kế & Vì sao sử dụng:** Thứ tự bọc chuỗi Decorator (`BaseOrderPriceCalculator` → `PercentageVoucherDecorator` | `FixedAmountVoucherDecorator` theo `DiscountType` → `OrderThresholdDiscountDecorator` nếu `OrderThresholdPolicy.enabled == true`) phải nhất quán tuyệt đối giữa màn hình giỏ hàng (`CartService`) và lúc chốt đơn (`SalesService`). Nếu để từng Service tự `new` trực tiếp các concrete decorator sẽ phát sinh trùng lặp logic khởi tạo, rủi ro lệch giá giữa lúc xem trước và lúc thanh toán, và tạo phụ thuộc chặt vào các lớp cụ thể.
- **Cấu trúc & Cơ chế hoạt động:** `PricingPipelineFactory.buildCalculator(Voucher): PriceCalculator` đóng gói toàn bộ logic lựa chọn và khởi tạo decorator, đọc trực tiếp bản ghi singleton `OrderThresholdPolicy` qua `OrderThresholdPolicyRepository` (`D8`), rồi trả về kiểu trừu tượng duy nhất là interface `PriceCalculator`.
- **Lợi ích cụ thể:**
  1. **Một nguồn sự thật duy nhất (*Single Source of Truth*):** đảm bảo quy tắc *"áp voucher trước, xét ưu đãi ngưỡng sau"* luôn đồng bộ ở cả `CartService` và `SalesService`.
  2. **Giảm ghép nối theo *Dependency Inversion Principle* (DIP):** tầng Service chỉ phụ thuộc `PricingPipelineFactory` và interface `PriceCalculator`, không phụ thuộc trực tiếp vào bất kỳ concrete decorator nào.
  3. **Cập nhật chính sách động tức thì (`D8`):** do Factory đọc `OrderThresholdPolicyRepository` tại thời điểm dựng chuỗi, mọi chỉnh sửa của `MANAGER` qua `POST /vouchers/threshold` có hiệu lực ngay ở lượt tính tiếp theo mà không cần khởi động lại ứng dụng.

#### 4.2.4. Strategy Pattern — 05 Phương thức Thanh toán Mô phỏng tách chặt theo kênh (`service.payment`)

![Cụm Strategy Pattern thanh toán mô phỏng](uml/images/t05_04.png)

*Hình 9. Sơ đồ lớp cụm Strategy Pattern thanh toán mô phỏng (05 phương thức tách chặt theo kênh).* [Xem ảnh lớn (SVG)](uml/images/t05_04.svg) · [Đặc tả chi tiết trong T05](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-04)

- **Vấn đề thiết kế & Vì sao sử dụng:** Sản phẩm cần hỗ trợ **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (`STAFF`/`MANAGER + STAFF`: `CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`; `CUSTOMER`: `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`). Mỗi phương thức có tập trường dữ liệu form, luật kiểm tra nghiệp vụ (`cashReceived >= payableTotal` & tự tính `changeAmount`, SĐT/địa chỉ giao hàng, Luhn + `MM/YY` + CVV & che số thẻ PCI, đối chiếu `qrTransferReference` phiên, kỳ hạn `14`/`30` ngày & hạn mức `5.000.000 VND`), trạng thái `PaymentStatus` và cấu trúc `paymentDetailsSnapshot` khác nhau. Hai phương án bị loại bỏ:
  - *Dồn `switch-case` / `if-else` vào `SalesService`:* khiến lớp điều phối chốt đơn phình to, vi phạm SRP/OCP, khó cô lập kiểm thử từng phương thức và dễ gây lỗi dây chuyền khi thêm hoặc sửa một phương thức.
  - *Chỉ dùng duy nhất `Cash.CASH` có sẵn của Salespoint:* không đáp ứng được 05 phương thức mô phỏng tách kênh, kiểm tra Luhn/QR/trả sau và yêu cầu lưu bản chụp an toàn PCI.
- **Cấu trúc thành phần, Slot – Hook – Interface:**

| Vai trò trong Pattern | Lớp / Interface | Vai trò OOP (`Interface` / `Slot` / `Hook`) & Trách nhiệm |
| :--- | :--- | :--- |
| **Context** | `PaymentProcessor` | **Slot:** `strategies` (`Map<PaymentMethodType, PaymentStrategy>`) tự nạp qua Spring DI `List<PaymentStrategy>`. **Hook:** `allowedMethodsFor(currentUser)` lọc phương thức theo kênh; `validate(...)` kiểm tra kênh trước khi ủy quyền `strategy.validate(...)` (`400`, chạy **trước khi khóa kho**); `process(...)` ủy quyền thực thi; `generateQrPreview(...)` dựng payload QR cục bộ. |
| **Strategy** | `PaymentStrategy` | **Interface:** hợp đồng `supports()`, `validate(req, payableTotal, now)`, `execute(req, payableTotal, orderCode, now)` cho từng phương thức thanh toán. |
| **Concrete Strategy** *(×5)* | 05 bean `@Component` *(bảng dưới)* | Đóng gói trọn vẹn quy tắc kiểm tra dữ liệu, mô phỏng kết quả và dựng bản chụp an toàn riêng của từng phương thức. |
| **Salespoint Integration** | `BonsaiPaymentMethod extends PaymentMethod` | **Slot đa hình:** giá trị `@Lob` lưu trực tiếp trên cột `Order.paymentMethod` của Salespoint (chỉ chứa `methodType`, `description`, `maskedSummary` an toàn). |
| **Value Objects & Exception** | `PaymentRequest`, `PaymentExecutionResult`, `QrPaymentPreview`, `InvalidPaymentException` | Truyền dữ liệu đầu vào/kết quả an toàn tách khỏi entity; tách bạch lỗi nhập liệu/sai kênh (`HTTP 400`, `0` khóa kho) với nhánh giả lập thất bại (`simulateSuccess == false` → `CANCELED`, `FAILED`, tồn ròng `= 0`). |

| Concrete Strategy | Kênh hợp lệ | Quy tắc kiểm tra (`validate`) | Trạng thái khi thành công | Bản chụp an toàn (`paymentDetailsSnapshot`) |
| :--- | :---: | :--- | :---: | :--- |
| `CashPaymentStrategy` | Chỉ `STAFF` / `MANAGER + STAFF` | `cashReceived` nguyên VND `>= payableTotal` (máy chủ tự tính `changeAmount = cashReceived - payableTotal`) | `PAID` | `paymentReference` (`GUID`), `cashReceived`, `changeAmount` |
| `CodPaymentStrategy` | Chỉ `CUSTOMER` | Họ tên (2–100), SĐT (10–11 số, bắt đầu `0`), địa chỉ (5–255) | `PENDING_COD` | `paymentReference` (`GUID`), người nhận, SĐT, địa chỉ |
| `CreditCardPaymentStrategy` | Cả hai kênh | Số thẻ 16 số (Luhn), tên chủ thẻ (2–100, không toàn khoảng trắng), `MM/YY` chưa hết hạn, CVV 3–4 số | `PAID` | `paymentReference` (`GUID`), chỉ `**** **** **** XXXX`, chủ thẻ, `MM/YY` (**cấm lưu full số thẻ & CVV**) |
| `BankTransferQrPaymentStrategy` | Cả hai kênh | Đã xác nhận đã chuyển khoản & khớp `qrTransferReference` (`GUID`) phiên | `PAID` | `paymentReference` (`GUID`), mã GD & nội dung chuyển khoản |
| `PayLaterPaymentStrategy` | Chỉ `CUSTOMER` | Kỳ hạn `14`/`30` ngày, đồng ý điều khoản, `payableTotal <= 5.000.000 VND` | `DEFERRED` | `paymentReference` (`GUID`), kỳ hạn & `paymentDueDate` (`dd/MM/yyyy`) |

- **Lợi ích cụ thể:**
  1. **Cô lập thuật toán thanh toán khỏi luồng chốt đơn (SRP):** `SalesService` chỉ gọi `PaymentProcessor`, hoàn toàn không chứa logic tiền thối, Luhn, QR hay hạn mức trả sau.
  2. **Mở rộng theo OCP kết hợp Spring DI (Câu hỏi bảo vệ 10):** để bổ sung phương thức thứ 6 (ví dụ ví điện tử mô phỏng), chỉ cần thêm `01` giá trị `PaymentMethodType`, `01` lớp `@Component implements PaymentStrategy` (Spring tự inject vào `PaymentProcessor`), đăng ký kênh trong `allowedMethodsFor` và thêm nhánh form trên `templates/cart/` — **không sửa** `SalesService`, `BonsaiOrder` hay 05 strategy hiện hữu.
  3. **An toàn PCI & kiểm thử đơn vị độc lập:** logic che số thẻ (`maskCardNumber` chỉ giữ `**** **** **** XXXX`, cấm lưu full số thẻ/CVV — `PAY-BR03`) và từng quy tắc nghiệp vụ được cô lập hoàn toàn để kiểm thử nhanh (`TC-PAY-01`..`10`).
  4. **Tích hợp chuẩn Salespoint 11.0.0:** mọi strategy xuất `BonsaiPaymentMethod extends PaymentMethod`, tận dụng trực tiếp cột đa hình `@Lob paymentMethod` của `Order`.

#### 4.2.5. Các mẫu thiết kế Kiến trúc, Dữ liệu & Tích hợp Framework

Ngoài 04 mẫu GoF cốt lõi do nhóm trực tiếp thiết kế, sản phẩm áp dụng có chủ đích 04 nhóm mẫu kiến trúc, dữ liệu và tích hợp sau:

| Mẫu thiết kế | Thành phần áp dụng trong BonsaiCare | Vì sao sử dụng | Lợi ích cụ thể |
| :--- | :--- | :--- | :--- |
| **Repository Pattern** *(Data Access / DDD)* | 04 custom repositories (`BonsaiCatalog extends Catalog<BonsaiProduct>`, `StockReceiptRepository`, `VoucherRepository`, `OrderThresholdPolicyRepository`) + Salespoint (`UniqueInventory<UniqueInventoryItem>`, `OrderManagement<BonsaiOrder>`, `UserAccountManagement`) | Tách tầng dịch vụ nghiệp vụ khỏi truy vấn SQL/JPA và chi tiết CSDL vật lý (`H2 File` ↔ `MySQL 8+`), đồng thời tuân thủ khuyến nghị tái sử dụng Salespoint (`ADR-01`). | Loại bỏ mã CRUD lặp lại; dễ thay thế CSDL theo Spring profile mà không đổi Service; dễ mock khi viết unit test tầng `service/` (`NFR-07`). |
| **DTO, Value Object & Immutable Snapshot Pattern** *(Enterprise / DDD)* | Form/View DTO (`CustomerRegistrationRequest`, `ProductCreateRequest`/`ProductUpdateRequest`, `VoucherRequest`, `ThresholdPolicyRequest`, `CartView`, `OrderSummaryView`, `OrderDetailView`); Value Objects (`PricingContext`, `PriceBreakdown`, `AppliedDiscount`, `PaymentRequest`, `PaymentExecutionResult`, `QrPaymentPreview`, `BonsaiPaymentMethod`); Snapshot (`OrderItemSnapshot` `@Embeddable` và các cột `*Snapshot` trên `BonsaiOrder`/`StockReceipt`) | Tránh lộ thực thể Hibernate khi tắt `spring.jpa.open-in-view: false` (`D13`); tách dữ liệu form nhập liệu khỏi entity để chặn nhận trường nhạy cảm (`role`/`enabled`); ngăn thay đổi giá/tên SP hoặc voucher làm sai lệch đơn cũ (`BR-08`). | Triệt tiêu `LazyInitializationException`; chống *mass-assignment* bảo vệ gán cứng vai trò `CUSTOMER` khi đăng ký (`D16`); đảm bảo toàn vẹn lịch sử giao dịch, voucher và bản chụp thanh toán an toàn PCI (`EX05-BR07`, `PAY-BR03`/`06`). |
| **Domain Event / Observer Pattern** *(tái sử dụng từ Salespoint 11.0.0)* | `OrderManagement.completeOrder` / `cancelOrder` phát `OrderEvents.OrderCompleted` và `OrderEvents.OrderCanceled` → `InventoryListeners.InventoryOrderEventListener` kích hoạt `InventoryManagement` *(package-private)* | `InventoryManagement` trong Salespoint 11.0.0 là lớp package-private nên tầng ứng dụng không gọi trực tiếp; giao tiếp qua sự kiện giúp tôn trọng đóng gói của framework (`FR-11`, `BR-07`). | Giảm ghép nối trực tiếp giữa mô-đun `Orders` và `Inventory`; tự động trừ tồn khi `COMPLETED` và phát cặp `OrderCompleted` (`-qty`) → `OrderCanceled` (`+qty`) giữ tồn ròng `= 0` khi `cancelOrder` trong cùng transaction (`D9`). |
| **Layered MVC / Front Controller, `@ControllerAdvice`, Composite View & Post-Redirect-Get (PRG)** | `DispatcherServlet`, 06 Thin Controllers (`Auth`, `Product`, `Inventory`, `Cart`, `Voucher`, `Order`), `GlobalExceptionHandler` (`@ControllerAdvice`), Thymeleaf Layout Dialect (`layout:decorate="~{fragments/layout}"`), và chuyển hướng `302 Redirect` sau các thao tác `POST` | Phân tách rõ trách nhiệm biên HTTP, điều phối nghiệp vụ và hiển thị HTML SSR (`NFR-05`); cần thông báo lỗi tiếng Việt đồng nhất (`NFR-01`); tránh nhân bản khung header/footer/navbar và chặn người dùng nhấn F5 gửi trùng giao dịch (`D11`). | Giữ Controller mỏng, dễ bảo trì và phân quyền theo lớp; che toàn bộ stack trace trước người dùng; tái sử dụng bố cục Bootstrap 5 thống nhất; triệt tiêu lỗi đặt trùng đơn hàng, nhập trùng kho hoặc đăng ký trùng tài khoản khi reload trang. |

#### 4.2.6. Nguyên tắc không lạm dụng Mẫu thiết kế (Anti-Over-Engineering — Mục 8.4)

| Mẫu thiết kế không tự cài đặt | Lý do loại trừ | Cơ chế thay thế phù hợp trong BonsaiCare |
| :--- | :--- | :--- |
| **Singleton thủ công (`static getInstance()`)** | Tạo trạng thái toàn cục cứng, khó kiểm thử độc lập/mocking và vi phạm tinh thần Dependency Injection. | Spring IoC Container quản lý bean theo phạm vi Singleton mặc định; cấu hình ưu đãi ngưỡng dùng *singleton row* trong bảng `ORDER_THRESHOLD_POLICY` để `MANAGER` chỉnh động không cần khởi động lại (`D8`). |
| **State Pattern tự viết cho `OrderStatus`** | Vòng đời đơn hàng gồm đúng 4 trạng thái cố định (`OPEN`, `PAID`, `COMPLETED`, `CANCELED`) đã được Salespoint `Order` và `OrderManagement` đóng gói chặt (`payOrder`, `completeOrder`, `cancelOrder`); tự bọc lại sẽ trùng lặp và dễ xung đột quy tắc framework. | Tái sử dụng trực tiếp máy trạng thái nội tại của Salespoint `OrderManagement` kết hợp bảng ràng buộc chuyển trạng thái ở [Mục 4.4](#44-state-machine). |
| **Abstract Factory / Builder phức tạp / CQRS tách CSDL** | Quy mô bài toán là một cửa hàng, một kho duy nhất (`A-01`) với họ sản phẩm và mô hình đơn hàng ổn định; áp dụng thêm các mẫu nặng sẽ tăng số lượng lớp không cần thiết và làm khó đọc mã nguồn. | Dùng `Simple Factory` (`PricingPipelineFactory`) và tách nhẹ dịch vụ đọc `OrderQueryService` (`@Transactional(readOnly = true)`) khỏi `SalesService` ghi đơn — vừa đủ đáp ứng `NFR-05` và dễ bảo vệ đồ án. |

### 4.3. Sơ đồ Tuần tự (Sequence Diagrams)

#### A. Luồng bán hàng / mua hàng áp Voucher, Payment Strategy & Khóa tồn kho (`UC-SAL-01`)

![Trình tự bán hàng áp voucher và thanh toán Strategy](uml/images/t05_02.png)

*Hình 10. Trình tự bán tại quầy / khách hàng mua hàng (`UC-SAL-01`).* [Xem ảnh lớn (SVG)](uml/images/t05_02.svg) · [Đặc tả chi tiết trong T05](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-02)

- **Điểm kiểm chứng:** Kiểm tra đổi giá DB so với `CartItem` (`PriceChangedException` `409`) → xác thực voucher → gọi chuỗi Decorator (`PricingPipelineFactory` → `PriceCalculator`) → **gọi `PaymentProcessor.validate` trước khi khóa kho** (`InvalidPaymentException` `400`) → khóa `PESSIMISTIC_WRITE` theo `productId` tăng dần → `PaymentProcessor.process` → `save(OPEN)`. Nếu `simulateSuccess == false`, gọi `cancelOrder` **trong cùng transaction** (`OrderCompleted` rồi `OrderCanceled`, tồn ròng `= 0`). Nếu thành công, `payOrder` → `completeOrder` (trừ tồn 1 lần) → xóa giỏ, xoay mã QR phiên → PRG `302 → /orders/{orderId}`.

#### B. Luồng nhập thêm hàng & Lưu phiếu nhập nguyên tử (`UC-INV-01`)

![Trình tự nhập thêm hàng và lưu phiếu nhập](uml/srs/restock.png)

*Hình 11. Trình tự quản lý nhập thêm hàng và lưu phiếu nhập bất biến (`UC-INV-01`).* [Xem ảnh lớn (SVG)](uml/srs/restock.svg) · [Mã PlantUML](uml/srs/restock.puml)

- **Điểm kiểm chứng:** Xác minh quyền `MANAGER`, sản phẩm tồn tại, `ACTIVE`, chưa quá hạn (`D3`/`D5`), `quantity > 0`, `note <= 255`. Trong cùng một transaction, `InventoryService` khóa `PESSIMISTIC_WRITE` trên `UniqueInventoryItem`, đọc `stockBefore`, tăng tồn kho và lưu `StockReceipt` (`receiptNumber` dạng `GUID`, `stockAfter = stockBefore + quantity`). Mọi lỗi đều rollback toàn bộ.

#### C. Luồng đăng nhập, phân nhánh xác thực & tạo phiên (`UC-AUT-01a`)

![Trình tự đăng nhập và tạo phiên](uml/images/t06_02.png)

*Hình 12. Trình tự đăng nhập và tạo phiên (`UC-AUT-01a`).* [Xem ảnh lớn (SVG)](uml/images/t06_02.svg) · [Đặc tả chi tiết trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-02)

- **Điểm kiểm chứng:** Người đã đăng nhập gọi `GET /login` bị redirect về trang đích. `POST /login` kiểm tra CSRF → `UserDetailsService` → BCrypt → tách `BadCredentialsException` (`/login?error`, không lộ username) khỏi `DisabledException` (`/login?disabled`) → tái sinh session ID (`changeSessionId()`) → hook `AuthenticationSuccessHandler` chuyển `/products` (`MANAGER` thuần), `/catalog` (`STAFF`/`CUSTOMER`), hoặc `/` (`MANAGER + STAFF`).

#### D. Kiểm soát phân quyền 03 lớp phía máy chủ (`UC-AUT-01b` / `BR-09`)

![Trình tự kiểm tra quyền truy cập trên máy chủ](uml/images/t06_03.png)

*Hình 13. Trình tự kiểm soát phân quyền phía máy chủ (`UC-AUT-01b`).* [Xem ảnh lớn (SVG)](uml/images/t06_03.svg) · [Đặc tả chi tiết trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-03)

- **Điểm kiểm chứng:** Chưa đăng nhập → `302 /login` (hoặc `/login?expired`); thiếu/sai `_csrf` hoặc thiếu `ROLE_MANAGER` → `AccessDeniedHandlerImpl` forward `/error` → `BasicErrorController` render `templates/error/403.html`. Lớp nghiệp vụ (`ProductService`) **không bao giờ được gọi**. Tương tự áp dụng khi `MANAGER` thuần gửi `/cart/**` hoặc `POST /sales/checkout`.

#### E. Đăng ký tài khoản khách hàng (`UC-AUT-02`, `D16`)

![Trình tự đăng ký tài khoản khách hàng](uml/images/t06_04.png)

*Hình 14. Trình tự đăng ký tài khoản khách hàng (`UC-AUT-02`).* [Xem ảnh lớn (SVG)](uml/images/t06_04.svg) · [Đặc tả chi tiết trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-04)

> **Ghi chú đồng bộ `email <<UK>>`:** Ở bước kiểm tra trùng phía máy chủ trong `AccountService.registerCustomer(...)` (cả kiểm tra trước khi gọi `create(...)` lẫn bắt `DataIntegrityViolationException` khi hai request đồng thời), thiết kế mục tiêu kiểm tra **cả `username` (`DuplicateUsernameException`) lẫn `email` (`DuplicateEmailException`)** sau khi chuẩn hóa chữ thường. Cả hai đều trả `HTTP 400`, chỉ rõ trường lỗi, giữ lại `username`/`fullName`/`email` và xóa trắng 2 ô mật khẩu.

#### F. Tra cứu lịch sử & chi tiết đơn hàng theo vai trò (`UC-ORD-01`, `A-07`)

![Trình tự tra cứu lịch sử và chi tiết đơn hàng](uml/images/t06_05.png)

*Hình 15. Trình tự tra cứu lịch sử và chi tiết đơn hàng theo vai trò (`UC-ORD-01`).* [Xem ảnh lớn (SVG)](uml/images/t06_05.svg) · [Đặc tả chi tiết trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-05)

- **Điểm kiểm chứng:** `MANAGER` (`MANAGER + STAFF`) đọc toàn bộ qua `findAll`/`findBy(status)`; `STAFF` thuần & `CUSTOMER` luôn lọc qua `findBy(currentUser)`. Khi mở chi tiết `/orders/{orderId}`: không tìm thấy → `404`; khác chủ và không phải `MANAGER` → `403`; hợp lệ → đọc 100% từ bản chụp `BonsaiOrder` + `OrderItemSnapshot` + `ChargeLine` (truy vấn `BonsaiCatalog.findById` chỉ để gắn cờ phụ *đã ngừng kinh doanh*).

#### G. Liên kết đối chiếu 03 sơ đồ tuần tự phụ (Cụm Sản phẩm — `T04`)

| Sơ đồ tuần tự phụ | Use Case | Tệp ảnh & Tài liệu nguồn |
| :--- | :---: | :--- |
| Tạo sản phẩm và khởi tạo tồn kho `= 0` | `UC-PRD-01` | [PNG](uml/images/t04_03.png) · [SVG](uml/images/t04_03.svg) · [T04](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-03) |
| Ngừng kinh doanh sản phẩm (xóa mềm) | `UC-PRD-01` | [PNG](uml/images/t04_04.png) · [SVG](uml/images/t04_04.svg) · [T04](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-04) |
| Tìm kiếm và lọc sản phẩm (`EX-04`) | `UC-PRD-02` | [PNG](uml/images/t04_05.png) · [SVG](uml/images/t04_05.svg) · [T04](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-05) |

<a id="44-state-machine"></a>

### 4.4. Sơ đồ Trạng thái (State Machine Diagram)

#### A. Vòng đời đơn hàng (`OrderStatus` Salespoint 11.0.0 × `PaymentStatus`)

![Sơ đồ trạng thái vòng đời đơn hàng](uml/images/t05_01.png)

*Hình 16. Sơ đồ trạng thái vòng đời đơn hàng (`BR-10`).* [Xem ảnh lớn (SVG)](uml/images/t05_01.svg) · [Đặc tả chi tiết trong T05](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-01)

| Chuyển trạng thái | API / Sự kiện | Điều kiện bảo vệ (`Guard`) | `PaymentStatus` | Tác động tồn kho & Giao dịch |
| :--- | :--- | :--- | :---: | :--- |
| `[*]` → `OPEN` | `orderManagement.save(order)` | Giỏ hợp lệ, không đổi giá, voucher & dữ liệu/kênh thanh toán hợp lệ | — | Trạng thái trung gian trong transaction; chưa commit. |
| `OPEN` → `PAID` | `orderManagement.payOrder(order)` | `simulateSuccess == true` | `PAID` / `PENDING_COD` / `DEFERRED` | Bắt buộc của Salespoint trước `Order.complete()`. |
| `PAID` → `COMPLETED` | `orderManagement.completeOrder(order)` → `OrderCompleted` | Đủ tồn dưới khóa `PESSIMISTIC_WRITE` | giữ nguyên | **Trừ tồn kho 1 lần**, ghi `completedAt`, xóa giỏ, xoay QR ref, commit & PRG `302`. |
| `OPEN` → `CANCELED` | `orderManagement.cancelOrder(order, reason)` *(cùng tx, `D9`)* | Dữ liệu/kênh hợp lệ, đủ tồn nhưng `simulateSuccess == false` | `FAILED` | Phát `OrderCompleted` (`-qty`) rồi `OrderCanceled` (`+qty`) → **tồn ròng `= 0`**, commit kèm `cancelReason`, giữ giỏ. |
| `OPEN`/`PAID` → `[*]` | Rollback `@Transactional` | Lỗi kiểm tra / `PriceChangedException` / `InvalidPaymentException` / `OrderCompletionFailure` | — | **0 đơn lưu, 0 trừ tồn**, giữ giỏ. |

**Chuyển trạng thái bị cấm:** `OPEN → COMPLETED` (bỏ qua `PAID`), `COMPLETED → OPEN/PAID/CANCELED` (ngoài phạm vi `EX-06`), `CANCELED → OPEN/PAID/COMPLETED` (phải tạo giao dịch mới từ giỏ). Cấm dùng `Propagation.REQUIRES_NEW` khi gọi `cancelOrder` vì gây *self-deadlock* với khóa `PESSIMISTIC_WRITE` đang giữ (`D9`).

#### B. Vòng đời trạng thái sản phẩm (`ProductStatus` × `ExpiryStatus`)

| Trạng thái lưu (`ProductStatus`) | Chuyển đổi hợp lệ | Điều kiện / Hành động | Trạng thái dẫn xuất `ExpiryStatus` (`UTC+7`) |
| :---: | :--- | :--- | :--- |
| `ACTIVE` | `[*]` → `ACTIVE` | Thêm mới hợp lệ (`FERTILIZER` hoặc `SOIL` có hạn phải `expiryDate >= today`), tồn `= 0`. | `expiryDate == null` → **`NOT_APPLICABLE`** |
| `INACTIVE` | `ACTIVE` → `INACTIVE` | `discontinue()`: ẩn khỏi `/catalog` (`/catalog/{id}` trả `404`), chặn nhập & bán; giữ nguyên tồn và đơn cũ (`BR-08`). | `expiryDate >= today` → **`VALID`** |
| `ACTIVE` | `INACTIVE` → `ACTIVE` | `reactivate(today)`: chỉ cho phép khi `expiryDate == null` hoặc `expiryDate >= today`; cấm mở bán hàng quá hạn (`D4`). | `expiryDate < today` → **`EXPIRED`** *(chặn nhập/bán/mở bán lại)* |

---

<a id="5-interface-api"></a>

## 5. Thiết kế Giao tiếp & Giao diện (Interface & API Design)

### 5.1. Đặc tả Hợp đồng HTTP MVC, Form DTO & View (HTTP MVC Interface Specification)

> **Lưu ý kiến trúc:** BonsaiCare là ứng dụng **Server-Side Rendered Spring Boot MVC + Thymeleaf** (giao tiếp HTML Form + PRG `302`). Phiên bản hiện tại **không** cung cấp REST JSON API hay tài liệu Swagger/OpenAPI. Toàn bộ request `POST` (trừ `/h2-console/**` ở dev H2) **bắt buộc token `_csrf`** (thiếu/sai trả `HTTP 403`).

#### 1. `AuthController` & Tuyến Spring Security / Công khai

| Method & URL | Quyền (`BR-09`) | CSRF | Params / Form DTO | Status Code | View / Redirect & Model Attributes |
| :--- | :---: | :---: | :--- | :---: | :--- |
| `GET /` | `permitAll` | — | — | `200` | `index.html` (hiển thị lối tắt theo vai trò; trang chủ chính của `MANAGER + STAFF`) |
| `GET /login` | `permitAll` *(đã login → `302`)* | — | `?error`, `?logout`, `?registered`, `?disabled`, `?expired` | `200` / `302` | `auth/login.html` (banner theo param) |
| `POST /login` | `permitAll` | **Có** | `username`, `password` | `302` / `403` | Thành công → `/products` (`MANAGER`), `/catalog` (`STAFF`/`CUSTOMER`), `/` (`MANAGER + STAFF`) hoặc `SavedRequest`; sai → `/login?error`; khóa → `/login?disabled` |
| `POST /logout` | Đã đăng nhập | **Có** | — | `302` / `403` / `405` | Hủy session + giỏ → `/login?logout` (`GET /logout` → `405`) |
| `GET /register` | `isAnonymous()` *(đã login → `302`)* | — | — | `200` / `302` | `auth/register.html` (`form: CustomerRegistrationRequest`) |
| `POST /register` | `isAnonymous()` *(đã login → `302`)* | **Có** | `CustomerRegistrationRequest` | `302` / `400` / `403` | Hợp lệ → `302 /login?registered`; lỗi validation/trùng `username`/`email` → `400` render lại `auth/register.html` (xóa trắng 2 ô mật khẩu) |
| `/h2-console/**` | Dev only (`!mysql`) | Bỏ qua (dev) | — | `200` / `404` | Ở profile `mysql`: `302 /login` (chưa đăng nhập) hoặc `404` (đã đăng nhập) |

#### 2. `ProductController`

| Method & URL | Quyền (`BR-09`) | CSRF | Params / Form DTO | Status Code | View / Redirect & Model Attributes |
| :--- | :---: | :---: | :--- | :---: | :--- |
| `GET /catalog` | `STAFF`, `CUSTOMER` | — | `keyword`, `category`, `plantType`, `carePurpose` | `200` / `302` / `403` | `catalog/list.html` (ép `status=ACTIVE`, `result: CatalogSearchResult`, `criteria`, nút Thêm vào giỏ) |
| `GET /catalog/{id}` | `STAFF`, `CUSTOMER` | — | `{id}: ProductIdentifier` | `200` / `404` / `403` | `catalog/detail.html` (`INACTIVE` hoặc không tồn tại → `404`) |
| `GET /products` | `MANAGER` | — | `keyword`, `category`, `plantType`, `carePurpose`, `status` | `200` / `403` | `catalog/manage.html` (cả `ACTIVE` & `INACTIVE`) |
| `GET /products/{id}` | `MANAGER` | — | `{id}: ProductIdentifier` | `200` / `404` / `403` | `catalog/detail.html` (kèm cờ khóa 04 trường & tồn kho) |
| `GET /products/new` | `MANAGER` | — | — | `200` / `403` | `catalog/form.html` (`form: ProductCreateRequest`, danh mục enum) |
| `POST /products` | `MANAGER` | **Có** | `ProductCreateRequest` | `302` / `400` / `403` | Hợp lệ → `302 /products` (tồn `= 0`, `flashSuccess`); trùng mã/lỗi HSD/validation → `400` render lại `catalog/form.html` |
| `GET /products/{id}/edit` | `MANAGER` | — | `{id}: ProductIdentifier` | `200` / `404` / `403` | `catalog/form.html` (`form: ProductUpdateRequest`, `fieldsLocked` theo `D4`) |
| `POST /products/{id}` | `MANAGER` | **Có** | `ProductUpdateRequest` | `302` / `400` / `404` / `403` | Hợp lệ → `302 /products/{id}`; cố sửa mã/4 trường khóa hoặc lỗi → `400` |
| `POST /products/{id}/deactivate` | `MANAGER` | **Có** | `{id}: ProductIdentifier` | `302` / `404` / `409` / `403` | Hợp lệ → `302 /products`; đã `INACTIVE` → `409` |
| `POST /products/{id}/activate` | `MANAGER` | **Có** | `{id}: ProductIdentifier` | `302` / `400` / `404` / `403` | Hợp lệ → `302 /products`; quá hạn → `400` |

#### 3. `InventoryController`

| Method & URL | Quyền (`BR-09`) | CSRF | Params / Form DTO | Status Code | View / Redirect & Model Attributes |
| :--- | :---: | :---: | :--- | :---: | :--- |
| `GET /inventory` | `MANAGER` | — | `filter` (`all`/`in_stock`/`out_of_stock`), `keyword` | `200` / `403` | `inventory/list.html` (`items: List<InventoryStockView>`) |
| `GET /inventory/restock` | `MANAGER` | — | `productId` (tùy chọn) | `200` / `404` / `403` | `inventory/restock.html` (form nhập hàng) |
| `POST /inventory/restock` | `MANAGER` | **Có** | `productId`, `quantity` (`> 0`), `note` (`<= 255`) | `302` / `400` / `404` / `403` | Hợp lệ → `302 /inventory` (`flashSuccess` kèm `receiptNumber` `GUID`); SP `INACTIVE`/hết hạn/lỗi → `400` (rollback) |
| `GET /inventory/receipts` | `MANAGER` | — | `keyword` (mã/tên SP) | `200` / `403` | `inventory/receipts.html` (`receipts: List<StockReceipt>`, mới nhất trước) |

#### 4. `CartController` *(gộp Checkout — `@SessionAttributes({"cart", "appliedVoucherCode", "qrTransferReference"})`)*

| Method & URL | Quyền (`BR-09`) | CSRF | Params / Form DTO | Status Code | View / Redirect & Model Attributes |
| :--- | :---: | :---: | :--- | :---: | :--- |
| `GET /cart` | `STAFF`, `CUSTOMER` | — | — | `200` / `403` | `cart/index.html` (`cartView`, `allowedMethods`, `qrPreview`, `paymentRequest`) |
| `POST /cart/items` | `STAFF`, `CUSTOMER` | **Có** | `productId`, `quantity` (`> 0`) | `302` / `400` / `409` / `403` | Hợp lệ → `302 /cart`; SP `INACTIVE`/hết hạn/`qty <= 0` → `400`; vượt tồn → `409` |
| `POST /cart/items/{id}` | `STAFF`, `CUSTOMER` | **Có** | `{id}` (`CartItem.id`), `quantity` (`> 0`) | `302` / `400` / `409` / `403` | Cập nhật số lượng, tính lại giá & voucher; lỗi giữ số lượng cũ |
| `POST /cart/items/{id}/remove` | `STAFF`, `CUSTOMER` | **Có** | `{id}` (`CartItem.id`) | `302` / `403` | Xóa dòng; nếu giỏ rỗng thì tự gỡ `appliedVoucherCode` |
| `POST /cart/clear` | `STAFF`, `CUSTOMER` | **Có** | — | `302` / `403` | Làm trống giỏ & gỡ `appliedVoucherCode` |
| `POST /cart/voucher` | `STAFF`, `CUSTOMER` | **Có** | `voucherCode` | `302` / `400` / `403` | Chuẩn hóa hoa; hợp lệ → `302 /cart`; sai/mã thứ 2 → `400` chặn checkout |
| `POST /cart/voucher/remove` | `STAFF`, `CUSTOMER` | **Có** | — | `302` / `403` | Gỡ mã voucher & tính lại ưu đãi ngưỡng |
| `POST /sales/checkout` | `STAFF`, `CUSTOMER` | **Có** | `PaymentRequest` (kèm `simulateSuccess`) | `302` / `200` / `400` / `409` / `403` | Thành công → `302 /orders/{orderId}` (PRG); giả lập thất bại → `200` `cart/index.html` (đơn `CANCELED`, `FAILED`, tồn ròng `= 0`, giữ giỏ); sai dữ liệu/kênh/voucher → `400`; đổi giá/thiếu tồn → `409` |

#### 5. `VoucherController` *(gộp `OrderThresholdPolicy`)*

| Method & URL | Quyền (`BR-09`) | CSRF | Params / Form DTO | Status Code | View / Redirect & Model Attributes |
| :--- | :---: | :---: | :--- | :---: | :--- |
| `GET /vouchers` | `MANAGER` | — | — | `200` / `403` | `voucher/list.html` (`vouchers`, `thresholdPolicy`) |
| `GET /vouchers/new` | `MANAGER` | — | — | `200` / `403` | `voucher/form.html` (`form: VoucherRequest`) |
| `POST /vouchers` | `MANAGER` | **Có** | `VoucherRequest` | `302` / `400` / `403` | Hợp lệ → `302 /vouchers`; trùng mã / sai biên (`1..99%`, `validTo <= validFrom`) → `400` |
| `GET /vouchers/{id}/edit` | `MANAGER` | — | `{id}: Long` | `200` / `404` / `403` | `voucher/form.html` (`code` khóa chỉ đọc) |
| `POST /vouchers/{id}` | `MANAGER` | **Có** | `VoucherRequest` (không sửa `code`) | `302` / `400` / `404` / `403` | Hợp lệ → `302 /vouchers`; cố đổi `code` / lỗi biên → `400` |
| `POST /vouchers/{id}/toggle` | `MANAGER` | **Có** | `{id}: Long` | `302` / `404` / `403` | Đảo trạng thái `active` |
| `POST /vouchers/threshold` | `MANAGER` | **Có** | `ThresholdPolicyRequest` | `302` / `400` / `403` | Lưu singleton DB, hiệu lực ngay; `enabled=true` mà `discountAmount <= 0` → `400` |

#### 6. `OrderController`

| Method & URL | Quyền (`BR-09`) | CSRF | Params / Form DTO | Status Code | View / Redirect & Model Attributes |
| :--- | :---: | :---: | :--- | :---: | :--- |
| `GET /orders` | `MANAGER`, `STAFF`, `CUSTOMER` | — | `status` (`COMPLETED`/`CANCELED`), `keyword`, `page`, `size` (mặc định `20`) | `200` / `302` / `403` | `order/list.html` (`orders: Page<OrderSummaryView>`; `STAFF`/`CUSTOMER` chỉ đơn mình; `MANAGER` tìm thêm theo username) |
| `GET /orders/{orderId}` | `MANAGER` hoặc chủ đơn (`A-07`) | — | `{orderId}: OrderIdentifier` | `200` / `403` / `404` | `order/detail.html` (`detail: OrderDetailView` chỉ đọc; khác chủ → `403`; sai ID/không có → `404`) |

#### Đặc tả tóm tắt các Form DTO cốt lõi (`com.oosd.bonsaicare.dto` & `service.payment`)

| Form DTO | Các trường & Ràng buộc chính |
| :--- | :--- |
| **`CustomerRegistrationRequest`** | `username` (4–30, `[a-z0-9_-]`, lowercase, unique) · `fullName` (2–100) · `email` (`@Email`, ≤ 150, lowercase, unique) · `password` (8–64, không chỉ khoảng trắng) · `confirmPassword` (khớp `password`). Không chứa trường `role`/`enabled`. |
| **`ProductCreateRequest` / `ProductUpdateRequest`** | `productCode` (3–30, `[A-Z0-9_-]`, chỉ tạo) · `name` (2–150) · `price` (nguyên `> 0` VND) · `category` · `saleUnit` · `packagingSpec` (2–100) · `suitablePlantTypes` (≥ 1, `GENERAL` độc lập) · `carePurposes` (≥ 1) · `expiryDate` (tùy `category`, `D3`) · `description` (≤ 500). |
| **`VoucherRequest`** | `code` (3–30, `[A-Z0-9_-]`, bất biến khi sửa) · `description` (2–200) · `discountType` · `discountValue` (`1..99` cho `%` / `> 0` cho tiền cố định) · `maxDiscountAmount` (`null` hoặc `> 0`) · `minOrderAmount` (`>= 0`) · `validFrom`, `validTo` (`validTo > validFrom`) · `active`. |
| **`ThresholdPolicyRequest`** | `enabled` (`boolean`) · `minOrderAmount` (`>= 0` VND) · `discountAmount` (`> 0` VND khi `enabled = true`) · `label` (2–150). |
| **`PaymentRequest`** | `methodType` (`PaymentMethodType`) · `simulateSuccess` (`boolean`, mặc định `true`) · `cashReceived` (`Long`, `CASH`) · `recipientName`/`recipientPhone`/`shippingAddress` (`COD`) · `cardNumber`/`cardHolderName`/`cardExpiry`/`cardCvv` (`CREDIT_CARD`) · `qrTransferReference`/`qrTransferConfirmed` (`BANK_TRANSFER_QR`) · `payLaterTermDays`/`payLaterTermsAccepted` (`PAY_LATER`). |

### 5.2. Tham chiếu UI/UX & Thiết kế Slot/Hook Giao diện Thymeleaf (UI/UX Reference & View Slots)

Bộ thiết kế desktop nằm ngay trong thư mục [`docs/design/`](design/):

- **Tệp Figma gốc:** [design/BonsaiCare.fig](design/BonsaiCare.fig) (có thể mở/chỉnh sửa trực tiếp trong Figma Desktop).
- **Prototype HTML ngoại tuyến:** [design/index.html](design/index.html) (chạy cùng `design/desktop.js`, phím mũi tên trái/phải chuyển frame) — chi tiết quy ước xem [design/README.md](design/README.md).
- **Quy chuẩn thị giác:** Font `Inter`, nền trắng, màu nhấn `#64B37C`, nền trạng thái `#DCEFC4`, nút chính `#457A4C`; khung desktop `1.280 px` (vùng nội dung `1.140 px`, lưới Bootstrap 5 12 cột, gutter `24 px`), đáp ứng tốt từ `768 px` (`.table-responsive`); tối đa `<= 3` lần nhấp từ trang chủ tới mọi chức năng chính (`NFR-01`).

#### Ánh xạ 11 Section thiết kế (`docs/design/index.html`) ↔ Template Thymeleaf mục tiêu

| Nhóm | Màn hình / Trạng thái trong `design/index.html` | Yêu cầu | Template Thymeleaf (`src/main/resources/templates/`) |
| :---: | :--- | :---: | :--- |
| `00` | [Mục lục](design/index.html#guide), [thành phần](design/index.html#kit), [nhận diện](design/index.html#identity), [trạng thái & lỗi](design/index.html#states) | `NFR-01` | `fragments/layout.html` + `static/css/style.css` (ghi đè tối thiểu trên Bootstrap 5) |
| `01` | [Trang chủ](design/index.html#home), đăng nhập, đăng ký, thông báo phiên | `FR-01`, `FR-02` | `index.html`, `auth/login.html`, `auth/register.html` |
| `02` | [Danh mục khách hàng](design/index.html#catalog), tìm/lọc, chi tiết SP | `FR-03`, `FR-05`, `EX-04` | `catalog/list.html`, `catalog/detail.html` |
| `03` | [Giỏ hàng khách](design/index.html#cod) (COD, thẻ, QR, trả sau, voucher, lỗi) | `FR-07`–`FR-11`, `EX-05` | `cart/index.html` *(nhánh `CUSTOMER`: 04 phương thức)* |
| `04` | [Bán tại quầy](design/index.html#counter) (tiền mặt, thẻ, QR) | `FR-07`–`FR-11`, `EX-05` | `cart/index.html` *(nhánh `STAFF`: 03 phương thức)* |
| `05` | [Đơn của khách](design/index.html#mine) & [đơn của nhân viên](design/index.html#staffOrders) | `FR-12` | `order/list.html`, `order/detail.html` *(lọc `A-07`)* |
| `06` | [Trang chủ kiêm nhiệm](design/index.html#hub), [danh sách SP](design/index.html#products), thêm/sửa/ngừng/mở bán | `FR-02`–`FR-05`, `EX-04` | `index.html`, `catalog/manage.html`, `catalog/form.html` |
| `07` | [Tồn kho](design/index.html#stock), nhập hàng & phiếu nhập | `FR-05`, `FR-06` | `inventory/list.html`, `inventory/restock.html`, `inventory/receipts.html` |
| `08` | [Voucher & ưu đãi ngưỡng](design/index.html#promos) | `EX-05` | `voucher/list.html`, `voucher/form.html` |
| `09` | [Đơn toàn cửa hàng](design/index.html#orders), tìm theo người lập, lọc & chi tiết | `FR-12` | `order/list.html`, `order/detail.html` *(chế độ `MANAGER`)* |
| `10` | [403](design/index.html#error403), [404](design/index.html#error404), [500](design/index.html#error500) | `FR-02`, `NFR-01`, `NFR-03` | `error/403.html`, `error/404.html`, `error/500.html` |

#### Thiết kế **Slot & Hook** tầng View Thymeleaf

| Loại | Khai báo / Cơ chế Thymeleaf | Mục đích |
| :---: | :--- | :--- |
| **Layout Slot** | `layout:decorate="~{fragments/layout}"` · `layout:title-pattern="$CONTENT_TITLE - BonsaiCare"` · `layout:fragment="content"` | Khung dùng chung chứa `<header>`, `<main>`, `<footer>`, Bootstrap 5 CSS/JS; từng trang chỉ cung cấp tiêu đề và nội dung chính. |
| **Navbar Role Slot** | `sec:authorize="isAnonymous()"`, `sec:authorize="hasRole('MANAGER')"`, `sec:authorize="hasAnyRole('STAFF','CUSTOMER')"` | Ẩn/hiện liên kết điều hướng theo vai trò (chỉ phục vụ UX `NFR-01`, không thay thế kiểm soát server `NFR-03`). |
| **Banner / Flash Slot** | `${param.error}`, `${param.logout}`, `${param.registered}`, `${param.disabled}`, `${param.expired}`, `${flashSuccess}`, `${flashError}` | Hiển thị thông báo trạng thái nhất quán bằng tiếng Việt mà không cần lặp mã markup. |
| **Payment Channel Slot** | `th:each="method : ${allowedMethods}"` + `th:switch="${method}"` trên `cart/index.html` | Chỉ render 03 form tại quầy cho `STAFF`/`MANAGER + STAFF` và 04 form tự mua cho `CUSTOMER`, kèm khối SVG/Canvas QR preview nội bộ. |
| **Error View Slot** | `templates/error/403.html`, `404.html`, `500.html` | Tự động được Spring Boot `BasicErrorController` / `GlobalExceptionHandler` nạp theo mã lỗi HTTP, che toàn bộ stack trace. |
| **CSRF & Validation Hook** | `th:action="@{...}"`, `th:object="${form}"`, `th:field="*{...}"`, `th:errors="*{...}"` | Tự chèn `_csrf` hidden input; khi `HTTP 400` giữ lại các trường hợp lệ và **chủ động xóa trắng trường nhạy cảm** (`password`, `confirmPassword`, `cardNumber`, `cardCvv`). |

---

<a id="6-nfr-cross-cutting"></a>

## 6. Yếu tố Phi chức năng & Dùng chung (Non-Functional & Cross-Cutting Concerns)

### 6.1. Bảo mật (Security — `NFR-02`, `NFR-03`, `BR-09`)

1. **Phòng thủ 03 lớp độc lập (Defense-in-Depth):**
   - *Lớp 1 — URL Rules (`SecurityConfig`):* Ánh xạ chặt chẽ route ↔ vai trò theo ma trận `BR-09` ([T03 §4.1](requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md#41-bảng-phân-quyền-chi tiết-br-09-bao-phủ-100-fr-01fr-12-ex-04-ex-05)), kết thúc bằng `.anyRequest().authenticated()` (*deny-by-default*).
   - *Lớp 2 — Method Security (`@EnableMethodSecurity` + `@PreAuthorize`):* Chặn trực tiếp trên phương thức Controller/Service phòng trường hợp đổi route hoặc gọi nội bộ.
   - *Lớp 3 — Ownership / Scope Check (`A-07`, `D6`, `D17`):* `OrderQueryService` cưỡng chế `order.userAccountIdentifier == currentUser.id` với `STAFF` thuần & `CUSTOMER` (`403` nếu khác chủ); `ProductService` cưỡng chế `status == ACTIVE` trên `/catalog`; `SalesService` luôn lấy người lập từ `@LoggedIn` (bỏ qua ID client).
2. **Xác thực & Quản lý phiên:** Mật khẩu băm **BCrypt** qua Salespoint `UserAccountManagement`; tái sinh ID phiên (`changeSessionId()`) khi đăng nhập; cookie `JSESSIONID` `HttpOnly` (`timeout: 30m`); tách `/login?error` (thông báo chung không lộ username) và `/login?disabled` (chỉ sau khi khớp mật khẩu đúng); `POST /logout` bắt buộc `_csrf`.
3. **Chống leo thang đặc quyền & toàn vẹn đăng ký (`D16`):** `CustomerRegistrationRequest` không có trường `role`/`enabled`; `AccountService.registerCustomer` gán cứng `Role.of("CUSTOMER")`, `enabled = true`, chuẩn hóa chữ thường và cưỡng chế **duy nhất cả `username` lẫn `email`** ở tầng Service lẫn DB `<<UK>>`.
4. **An toàn dữ liệu thẻ (PCI hygiene — `PAY-BR03`):** Cấm tuyệt đối lưu/ghi log số thẻ 16 số đầy đủ hoặc mã `CVV` vào CSDL, `HttpSession`, HTML trả về hay tệp log. Chỉ lưu `**** **** **** XXXX`, tên chủ thẻ và `MM/YY`.
5. **An toàn môi trường & Git:** Giới hạn `/h2-console/**` theo profile dev (tắt ở `mysql`), mật khẩu seed đọc từ biến môi trường `BONSAICARE_SEED_*_PASSWORD` (`0` bí mật thật trong Git).

### 6.2. Hiệu năng, Đồng thời & Khả năng mở rộng (Performance, Concurrency & Scalability)

- **Tắt `spring.jpa.open-in-view: false` (`D13`):** Toàn bộ dữ liệu được ánh xạ sang DTO (`OrderSummaryView`, `OrderDetailView`, `CartView`, `CatalogSearchResult`) ngay trong `@Transactional(readOnly = true)` ở tầng Service, tránh mở kết nối DB kéo dài trong lúc render Thymeleaf và tránh lỗi `LazyInitializationException`.
- **Phân trang & Chỉ mục:** `GET /orders` mặc định `20` đơn/trang (`Pageable`) kèm bộ 11 chỉ mục tại [Mục 3.2](#32-data-dictionary) tránh nạp toàn bộ lịch sử giao dịch vào RAM.
- **Chống bán vượt & chống Deadlock (`BR-06`, `D12`):** Khóa `LockModeType.PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) trên `UniqueInventoryItem` trong **cả `SalesService.checkout`** (luôn sắp xếp `CartItem` theo **`productId` tăng dần** để phá điều kiện chờ vòng tròn) **lẫn `InventoryService.restock`**.
- **Định hướng quy mô (`A-01`):** Phiên bản hiện tại phục vụ một cửa hàng nên **chủ đích không triển khai** Redis Distributed Cache, Message Queue hay Rate Limiting ứng dụng. Nếu mở rộng đa chi nhánh/lưu lượng cao sau này, điểm cắm mở rộng là: (1) thêm Spring Session + Redis cho `HttpSession`, (2) bật Rate Limiting tại Reverse Proxy (Nginx/Caddy) cho `/login`, `/register`, `/sales/checkout`.

### 6.3. Xử lý Lỗi & Ghi Log (Error Handling & Logging)

#### A. Cây ngoại lệ `BusinessRuleException` & Quy chuẩn mã lỗi HTTP

Tất cả ngoại lệ nghiệp vụ kế thừa `BusinessRuleException` (mang `errorCode` + thông báo tiếng Việt thân thiện), được xử lý bởi `GlobalExceptionHandler` (`@ControllerAdvice`) hoặc bắt tại Controller để giữ lại dữ liệu biểu mẫu/giỏ hàng.

| Lớp ngoại lệ / Tình huống | `errorCode` chuẩn | HTTP Status | Phản hồi UX & Template | Tác động tồn kho / Giỏ |
| :--- | :--- | :---: | :--- | :--- |
| `ProductNotSellableException` *(gồm `DuplicateProductCodeException`, `InvalidExpiryDateException`, `InvalidProductException`, `ProductAlreadyInactiveException`)* | `PRODUCT_NOT_SELLABLE` / `DUPLICATE_PRODUCT_CODE` / `INVALID_EXPIRY_DATE` / `PRODUCT_ALREADY_INACTIVE` | `400` *(lặp ngừng bán: `409`)* | Giữ nguyên form/giỏ; báo rõ từng trường lỗi (`D3`/`D4`/`BR-02`) | **0 trừ tồn**; giữ `Cart` |
| `InvalidVoucherException` | `INVALID_VOUCHER` | `400` | Nêu rõ lý do & chặn checkout cho đến khi gỡ/thay mã (`EX05-BR01`..`06`) | **0 trừ tồn**; giữ `Cart` |
| `InvalidPaymentException` | `INVALID_PAYMENT` | `400` | Giữ `Cart` & trường hợp lệ trên form; báo sai kênh, thiếu `cashReceived`, sai Luhn/QR/hạn mức (`PAY-BR01`..`04`) | **0 khóa kho, 0 đơn, 0 trừ tồn** |
| `DuplicateUsernameException` | `DUPLICATE_USERNAME` | `400` | Render `auth/register.html`, báo lỗi tại trường `username`, giữ `username`/`fullName`/`email`, **xóa trắng 2 ô mật khẩu** | Không tạo tài khoản trùng |
| **`DuplicateEmailException`** *(đồng bộ `erd.puml`)* | **`DUPLICATE_EMAIL`** | **`400`** | Render `auth/register.html`, báo lỗi tại trường `email`, giữ `username`/`fullName`/`email`, **xóa trắng 2 ô mật khẩu** | Không tạo tài khoản trùng |
| `PriceChangedException` | `PRICE_CHANGED` | `409` | Rollback tx, cập nhật giá mới vào giỏ & đánh giá lại ưu đãi, hiện giá cũ → mới để xác nhận lại (`D10`) | **0 đơn, 0 trừ tồn**; giữ `Cart` giá mới |
| `InsufficientStockException` *(hoặc `OrderCompletionFailure`)* | `INSUFFICIENT_STOCK` | `409` | Liệt kê mặt hàng thiếu (`hiện còn X / đặt Y`) (`BR-05`/`06`) | **Rollback toàn bộ**; giữ `Cart` |
| `CheckoutResult.paymentFailed` (`simulateSuccess == false`) | `PAYMENT_SIMULATED_FAILED` | `200` *(view `/cart`)* | Báo thanh toán thất bại kèm `orderCode` đơn **`CANCELED`** (`FAILED`) để tra cứu tại `FR-12` (`D9`) | **Tồn ròng `= 0`**; giữ `Cart` |
| `AccessDeniedException` / `InvalidCsrfTokenException` | `ACCESS_DENIED` / `INVALID_CSRF` | `403` | `AccessDeniedHandlerImpl` forward `/error` → `error/403.html` | **0 thay đổi dữ liệu** |
| `ProductNotFoundException` / `OrderNotFoundException` | `PRODUCT_NOT_FOUND` / `ORDER_NOT_FOUND` | `404` | Render `error/404.html` (kể cả `/catalog/{inactiveId}` với `STAFF`/`CUSTOMER`) | **0 thay đổi dữ liệu** |
| Ngoại lệ không mong đợi | `INTERNAL_ERROR` | `500` | Render `error/500.html` với thông báo chung, **không lộ stack trace** (`NFR-01`) | Rollback tx hiện tại |

#### B. Quy chuẩn ghi Log (SLF4J / Logback)

- **Định dạng chuẩn:** `[dd/MM/yyyy HH:mm:ss.SSS +07:00] [LEVEL] [trace/request] [logger] - message` (đồng bộ múi giờ `Asia/Ho_Chi_Minh`).
- **Phân mức log:**
  - `INFO`: Sự kiện khởi động (`DataInitializer`), đăng ký khách thành công (chỉ ghi `username`), nhập kho (`receiptNumber`, `productCode`, `quantity`, `performedBy`), chốt đơn `COMPLETED`/`CANCELED` (`orderCode`, `paymentMethodType`, `paymentStatus`, `payableTotal`).
  - `WARN`: Truy cập vượt quyền `403`, sai kênh thanh toán, đổi giá `PriceChangedException`, thiếu tồn kho đồng thời, trùng `username`/`email`.
  - `ERROR`: Lỗi hạ tầng CSDL hoặc ngoại lệ `500` (kèm stack trace chỉ ở log máy chủ, không trả ra HTML).
- **Danh sách cấm ghi log (Redaction policy — `NFR-02`, `PAY-BR03`):** Tuyệt đối không ghi `password`, `confirmPassword`, full `cardNumber`, `cardCvv`, `JSESSIONID` hay chuỗi `BONSAICARE_SEED_*_PASSWORD`.

---

<a id="7-decisions-constraints"></a>

## 7. Quyết định Thiết kế & Ràng buộc (Design Decisions & Constraints)

<a id="71-constraints"></a>

### 7.1. Ràng buộc hệ thống & Khoảng cách Hiện trạng (`Baseline` → `Target`)

#### A. Ràng buộc kỹ thuật và nghiệp vụ chính

- **Môi trường (`NFR-06`):** Yêu cầu JDK 25, Internet ở lần tải Maven đầu tiên (Maven Central + `https://www.st.inf.tu-dresden.de/SalesPoint/repository`).
- **Ràng buộc thực tế từ bytecode `salespoint-framework-11.0.0-sources.jar` (đã xác minh ở `T07`/`T08`):**
  - `InventoryManagement` là **package-private** → ứng dụng không gọi trực tiếp mà đi qua `orderManagement.completeOrder(order)` → `OrderEvents.OrderCompleted` → `InventoryListeners`.
  - `UniqueInventory` **không có** `findByProductForUpdate` → tầng Service tự thực thi truy vấn `LockModeType.PESSIMISTIC_WRITE`.
  - `BusinessTime.getTime()` trả `LocalDateTime` (không có `Instant`), nên cần ép `TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"))` khi khởi động (`D13`).
  - `Order.complete()` bắt buộc `isPaid()` (`OrderStatus.PAID`), nên cả `COD` và `PAY_LATER` đều đi qua `OPEN → PAID → COMPLETED` và phân biệt bằng `BonsaiOrder.paymentStatus`.
- **Ràng buộc nghiệp vụ:** Tuân thủ toàn bộ `A-01`–`A-12` (1 kho, đơn vị nguyên, VND nguyên, tối đa 1 hạn/mã, không upload ảnh, không kết nối cổng thật).

#### B. Bảng khoảng cách so với khung mã nguồn `src/` hiện có (`GAP-01`..`GAP-09`, đối chiếu `T03`/`T06`)

Hiện tại `src/` mới có nền khởi tạo (`BonsaicareApplication.java`, `SecurityConfig.java`, `WebMvcConfig.java`, `application*.yaml`, `layout.html`, `index.html`, `auth/login.html`, `style.css` và 02 smoke test `BonsaicareApplicationTests.java`). Giai đoạn cài đặt `D03` cần hoàn thiện 09 khoảng cách sau:

| Mã | Hiện trạng (`Baseline` trong `src/`) | Thiết kế mục tiêu (`Target Design`) | Tệp cần sửa / tạo mới |
| :---: | :--- | :--- | :--- |
| **`GAP-01`** | `SecurityConfig` chỉ có `.anyRequest().authenticated()`, thiếu rule `/register` và vai trò `BR-09`. | Thêm `/register` vào `permitAll()` (kèm CSRF) và đủ `requestMatchers` theo ma trận `BR-09`. | `config/SecurityConfig.java` |
| **`GAP-02`** | Chưa có `@EnableMethodSecurity` / `@PreAuthorize`. | Bật `@EnableMethodSecurity` và gắn `@PreAuthorize` tại Controller/Service trọng yếu. | `config/SecurityConfig.java`, `controller/*`, `service/*` |
| **`GAP-03`** | Chưa có `OrderController` và `OrderQueryService`. | Cài đặt `OrderQueryService` kiểm tra quyền sở hữu `A-07` cho `STAFF` thuần & `CUSTOMER`. | `controller/OrderController.java`, `service/OrderQueryService.java` |
| **`GAP-04`** | `/h2-console/**` mở `permitAll()` & bỏ CSRF vô điều kiện trong `SecurityConfig`. | Giới hạn `/h2-console/**` chỉ khi profile dev H2 (`!mysql` / property `h2.console.enabled=true`). | `config/SecurityConfig.java` |
| **`GAP-05`** | `defaultSuccessUrl("/", true)` cố định; `logoutSuccessUrl("/")` thiếu `?logout`; chưa có `/register` & `auth/register.html`. | Thêm `AuthController`, `auth/register.html`, `AuthenticationSuccessHandler` theo vai trò, `.logoutSuccessUrl("/login?logout")`, banner `${param.registered}`. | `SecurityConfig.java`, `AuthController.java`, `templates/auth/*` |
| **`GAP-06`** | Chưa cấu hình `session.timeout`; `DisabledException` bị gộp về `/login?error`; thiếu banner `expired`/`disabled`. | Đặt `server.servlet.session.timeout: 30m`, `AuthenticationFailureHandler` → `/login?disabled`, thêm banner trên `login.html`. | `application.yaml`, `SecurityConfig.java`, `login.html` |
| **`GAP-07`** | `exception/` và `templates/error/` chỉ có `.gitkeep`. | Cài đặt `BusinessRuleException`, toàn bộ ngoại lệ (gồm `DuplicateUsernameException`, `DuplicateEmailException`), `GlobalExceptionHandler` và `error/{403,404,500}.html` (giữ `AccessDeniedHandlerImpl` forward `/error`). | `exception/*`, `templates/error/*` |
| **`GAP-08`** | `layout.html` chưa tích hợp Bootstrap 5 và chưa có menu vai trò. | Tích hợp Bootstrap 5 (+ `style.css` tối thiểu), thêm menu `sec:authorize` (gồm Đăng ký, `/catalog`, `/cart`, `/products`, `/inventory`, `/vouchers`, `/orders`). | `templates/fragments/layout.html`, `static/css/style.css` |
| **`GAP-09`** | `application.yaml` đang đặt `spring.jpa.open-in-view: true`; `BonsaicareApplication` chưa ép múi giờ JVM. | Đổi sang `open-in-view: false`; gọi `TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"))` trước `SpringApplication.run(...)`. | `application.yaml`, `BonsaicareApplication.java` |

### 7.2. Hồ sơ Quyết định Kiến trúc — ADR (Architecture Decision Records)

Tổng hợp đầy đủ `D1`–`D17`, chuẩn hóa `email <<UK>>` và 04 nhóm quyết định từ [T07 §5](uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#5-giải-thích-các-quyết-định-thiết-kế-đáng-chú-ý-mục-83--mục-18) thành **09 ADR**:

| Mã ADR | Quyết định | Bối cảnh & Phương án lựa chọn | Phương án bị loại / Đánh đổi | Truy vết |
| :---: | :--- | :--- | :--- | :---: |
| **`ADR-01`** | **Modular Monolith Spring Boot MVC + Tái sử dụng 04 mô-đun Salespoint** | Quy mô 1 cửa hàng (`A-01`), yêu cầu tận dụng Salespoint Mục 9. Giữ kiến trúc tinh gọn: **06 Controller** (`CartController` gộp checkout), **07 Service**, **04 Repository** (dùng thẳng `OrderManagement`, không thêm `BonsaiOrderRepository`). | *Loại:* Microservices, SPA REST tách biệt (phức tạp quá mức, mất giao dịch DB đơn lẻ). *Đánh đổi:* Không tách scale độc lập từng phân hệ. | `D12`, `NFR-05`, `NFR-06` |
| **`ADR-02`** | **Tách chặt vai trò `MANAGER` / `STAFF` / `CUSTOMER` & Phòng thủ 03 lớp** | Cần đúng nghiệp vụ bán tại quầy (`STAFF`, `MANAGER + STAFF`) song song khách tự mua (`CUSTOMER`), nhưng chặn `MANAGER` thuần (`403`). Cô lập quyền xem đơn `A-07` cho cả `STAFF` thuần & `CUSTOMER`. | *Loại:* Cho `MANAGER` kế thừa `STAFF` (vi phạm `T00` Bảng 2); chỉ ẩn nút ở UI (`NFR-03`). *Đánh đổi:* `DataInitializer` cần 06 tài khoản hoạt động để demo đủ kịch bản. | `D1`, `D2`, `D14`, `D17`, `A-07` |
| **`ADR-03`** | **Tự đăng ký `CUSTOMER` gán cứng vai trò & Duy nhất cả `username` lẫn `email`** | Khách mới cần tự tạo tài khoản qua `/register` mà không leo thang đặc quyền (`MANAGER`/`STAFF`). Khớp `USER_ACCOUNT.email <<UK>>` trong `erd.puml`. Bắt cả kiểm tra ứng dụng lẫn `DataIntegrityViolationException` → `DuplicateUsernameException`/`DuplicateEmailException` (`400`). | *Loại:* Cho phép trùng `email` (lệch `erd.puml`); nhận `role` từ form. *Đánh đổi:* Không có xác thực sở hữu email/OTP (ngoài phạm vi). | `D16`, `erd.puml`, `NFR-02` |
| **`ADR-04`** | **Xóa mềm `INACTIVE`, Hạn dùng theo nhóm & Khóa bất biến 04 trường** | Sản phẩm chăm sóc cây có vật tư tiêu hao (`FERTILIZER`, đất hữu cơ) lẫn dụng cụ bền; giữ toàn vẹn tham chiếu đơn cũ (`BR-08`) và tránh trộn lẫn lô hạn (`A-05`). | *Loại:* Xóa cứng `DELETE`; gán ngày giả `2099-12-31`; cho sửa hạn trên mã đã có tồn/đơn. *Đánh đổi:* Lô hạn mới phải tạo mã SP mới (`A-03`). | `D3`, `D4`, `D5`, `D6` |
| **`ADR-05`** | **Khuyến mãi `EX-05` bằng Decorator + Template Method + Factory & Singleton DB** | Cần xếp chồng linh hoạt `0..1` voucher + `0..1` ưu đãi ngưỡng, cho `MANAGER` chỉnh sửa ngưỡng không cần restart. Bỏ `ChargeLine` `0 VND`. | *Loại:* `if-else` nguyên khối trong `SalesService`; đọc ngưỡng cố định từ `application.yaml` (phải khởi động lại). *Đánh đổi:* Thêm một số lớp nhỏ trong `service.pricing`. | `D7`, `D8`, `T05` |
| **`ADR-06`** | **05 Phương thức thanh toán mô phỏng tách kênh bằng Strategy Pattern & PCI Hygiene** | Mỗi phương thức (`CASH`, `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`) có kênh, kiểm tra và snapshot khác nhau. Spring DI tự nạp `List<PaymentStrategy>`; chỉ lưu 4 số cuối thẻ, cấm CVV. | *Loại:* `switch-case` trong `SalesService`; dùng duy nhất `Cash.CASH` của Salespoint; lưu full số thẻ. *Đánh đổi:* Cần duy trì bảng `allowedMethodsFor` khi thêm phương thức thứ 6. | `D15`, `D17`, `PAY-BR01`..`06` |
| **`ADR-07`** | **Single Transaction, `PESSIMISTIC_WRITE` có thứ tự & `cancelOrder` tồn ròng `= 0`** | Tránh bán vượt đồng thời (`BR-06`), race nhập–xuất, *self-deadlock* khi lưu đơn `CANCELED` (`D9`). Khóa theo `productId` tăng dần cho cả checkout lẫn restock; phát hiện đổi giá (`409`). | *Loại:* `Propagation.REQUIRES_NEW` (gây *self-deadlock* với khóa đang giữ); khóa lạc quan dễ fail hàng loạt ở flash sale. *Đánh đổi:* Tăng chờ khóa khi nhiều luồng mua cùng SKU. | `D9`, `D10`, `D12`, `BR-06` |
| **`ADR-08`** | **Bản chụp bất biến (`OrderItemSnapshot`, `ChargeLine`, Payment Snapshot), `GUID` & PRG** | Đổi tên/giá/ngừng bán SP hoặc tắt voucher về sau không làm sai lệch đơn cũ (`BR-08`, `EX05-BR07`). Dùng `GUID` 36 ký tự cho mọi mã tự sinh; PRG `302` tránh F5 gửi trùng đơn. | *Loại:* JOIN trực tiếp `PRODUCT`/`VOUCHER` để hiển thị đơn cũ; sinh mã tuần tự dễ đoán. *Đánh đổi:* Tăng nhẹ dung lượng lưu trữ do nhân bản snapshot. | `D11`, `BR-08`, `EX05-BR07` |
| **`ADR-09`** | **H2 File / MySQL 8+, tắt `open-in-view`, `UTC+7`, số nguyên `VND` & Bootstrap 5** | Đảm bảo bền vững qua khởi động lại (`NFR-04`), không sai số tiền tệ (`A-04`), không lệch ngày hạn dùng (`UTC+7`), tránh `LazyInitializationException` khi render view và responsive sạch (`NFR-01`). | *Loại:* H2 in-memory làm mặc định (mất dữ liệu khi restart); `float`/`double` cho tiền tệ; giữ `open-in-view: true`. *Đánh đổi:* Tầng Service phải map đầy đủ sang DTO trong transaction. | `D13`, `A-04`, `A-09` |
