# [T06] Thiết kế Component Diagram, Sequence Phân quyền – Tra cứu Đơn & Tổng hợp sử dụng Salespoint Framework

## 1. Thông tin tài liệu, Phạm vi & Đối chiếu hiện trạng

### 1.1. Thông tin chung

| Hạng mục | Chi tiết |
| :--- | :--- |
| **Mã nhiệm vụ** | `T06` |
| **Tên nhiệm vụ** | Thiết kế Component Diagram, Sequence Phân quyền – Tra cứu Đơn & tổng hợp sử dụng Salespoint |
| **Giai đoạn** | Giai đoạn 2 — Mô hình phân tích & Thiết kế UML *(Bước 4, Mục 8.3 & Mục 9)* |
| **Đề tài** | Đề tài 25 — Quản lý cửa hàng sản phẩm chăm sóc cây cảnh (`OOSD-BonsaiCare`) |
| **Phụ trách** | Vương |
| **Task phụ thuộc đầu vào** | [`T03`](../requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md) *(trọng tâm)*; đối chiếu hợp đồng nghiệp vụ & lớp với [`T01`](../requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md) và [`T02`](../requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md) |
| **Sản phẩm đầu ra** | Component Diagram kiến trúc hệ thống (`NFR-05`); 03 cụm Sequence Diagram (`UC-AUT-01` gồm xác thực & kiểm soát phân quyền, `UC-AUT-02` đăng ký tài khoản khách hàng, `UC-ORD-01` tra cứu lịch sử/chi tiết đơn); bảng phân định trách nhiệm Salespoint `User Accounts`; bản tổng hợp **05 nội dung bắt buộc sử dụng Salespoint Framework (Mục 9)** |
| **Ngày lập** | 21/12/2026 |
| **Phiên bản** | 1.5 — Đồng bộ `D17`: cập nhật `DataInitializer` (06 tài khoản hoạt động), `CartController` cho `STAFF`/`CUSTOMER`, `OrderQueryService` (`MANAGER` toàn cửa hàng; `STAFF` thuần & `CUSTOMER` chỉ đơn mình lập `A-07`) trong `t06_05`, và 05 chiến lược thanh toán tách chặt theo kênh. |
| **Tài liệu tham chiếu** | - [Đề án quản lý bán hàng Salespoint](../project/do_an_quan_ly_ban_hang_salespoint.md) *(Mục 8.3, 9, 17, 18)*<br>- [Kế hoạch giai đoạn đầu](../project/ke_hoach_giai_doan_dau.md) *(Chi tiết `T06`, đầu mối `T07`, `T08`)*<br>- [SecurityConfig.java](../../src/main/java/com/oosd/bonsaicare/config/SecurityConfig.java) *(hiện trạng cấu hình)*<br>- [WebMvcConfig.java](../../src/main/java/com/oosd/bonsaicare/config/WebMvcConfig.java)<br>- [pom.xml](../../pom.xml) *(Java 25, Spring Boot 4.2.0, Salespoint 11.0.0)*<br>- [README.md](../../README.md) |

### 1.2. Ghi chú nhất quán giữa Hiện trạng (`Baseline`) và Kiến trúc mục tiêu (`Target Architecture`)

Toàn bộ các sơ đồ UML trong `T06` mô tả **kiến trúc mục tiêu** khớp 100% với đặc tả `T01`, `T02`, `T03` và sẽ dùng làm cơ sở trực tiếp cho Design Class Diagram (`T07`) cũng như giai đoạn cài đặt (`D03`). So với khung mã nguồn hiện có trong `src/`:

- **Đã có nền tảng:** `BonsaicareApplication` (`@EnableSalespoint`), `SecurityConfig` (nạp `UserDetailsService` Salespoint, bật CSRF trừ `/h2-console/**`, `formLogin`, `logout`), `WebMvcConfig`, cấu hình `H2 file ./data/bonsaicare` + profile `mysql`, giao diện `index.html`, `auth/login.html`, `fragments/layout.html` và 02 smoke test nền.
- **Khoảng cách sẽ hoàn thiện khi cài đặt (`GAP-01`..`GAP-09` đã phân tích tại [`T03` Mục 3.2.2](../requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md)):**
  - Chưa có quy tắc URL theo vai trò (`MANAGER` / `STAFF` / `CUSTOMER`), quyền công khai `/register` kèm CSRF (`D16`) và `@EnableMethodSecurity` / `@PreAuthorize` trong `SecurityConfig`.
  - Chưa có `AuthenticationSuccessHandler` điều hướng theo vai trò, `AuthenticationFailureHandler` bắt `DisabledException` → `/login?disabled`, `templates/auth/register.html` kèm banner `${param.registered}`, và `.logoutSuccessUrl("/login?logout")` (hiện tại `SecurityConfig.java:36` chuyển về `/`).
  - Chưa có các `Controller`, `Service`, `Repository`, `DataInitializer`, `GlobalExceptionHandler` (gồm `DuplicateUsernameException`, `DuplicateEmailException`), trang lỗi `templates/error/403.html`, `404.html`, `500.html` và giới hạn `/h2-console/**` theo profile dev.

---

## 2. Sơ đồ kiến trúc hệ thống — Component Diagram (`NFR-05`)

Sơ đồ dưới đây thể hiện kiến trúc phân tầng chuẩn Spring Boot MVC tích hợp **Salespoint Framework 11.0.0**, tách rõ giao diện, lớp bảo mật, điều phối HTTP (`Controller`), nghiệp vụ (`Service`), truy cập dữ liệu tùy chỉnh (`Repository`), 04 mô-đun Salespoint (`Catalog`, `Inventory`, `Orders`, `User Accounts`) cùng `BusinessTime` và tầng lưu trữ bền vững (`H2 File / MySQL`).

<a id="t06-01"></a>

![Kiến trúc thành phần của BonsaiCare](images/t06_01.png)

[Xem PNG gốc](images/t06_01.png) · [Phóng to bản SVG](images/t06_01.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title OOSD-BonsaiCare System Component Diagram (Target Architecture)

skinparam componentStyle uml2
skinparam shadowing false
skinparam linetype ortho
top to bottom direction

package "Client & View Layer" {
    component "Web Browser" as browser
    component "Thymeleaf + Bootstrap 5 Views" as views
}

package "Security & Configuration" {
    component "SecurityConfig" as sec
    component "WebMvcConfig" as mvc
    component "DataInitializer" as init
}

package "Web Controllers" {
    component "AuthController" as authCtrl
    component "ProductController" as prodCtrl
    component "InventoryController" as invCtrl
    component "CartController" as cartCtrl
    component "VoucherController" as vchCtrl
    component "OrderController" as ordCtrl
    component "GlobalExceptionHandler" as errHandler
}

package "Business Services" {
    component "AccountService" as accSvc
    component "ProductService" as prodSvc
    component "InventoryService" as invSvc
    component "VoucherService" as vchSvc
    component "CartService" as cartSvc
    component "SalesService" as salesSvc
    component "OrderQueryService" as ordQSvc
    component "Pricing Decorator Pipeline" as pricing
    component "Payment Strategy Pipeline" as payment
}

package "Custom Repositories" {
    component "BonsaiCatalog" as catRepo
    component "StockReceiptRepository" as recRepo
    component "VoucherRepository" as vchRepo
    component "OrderThresholdPolicyRepository" as thrRepo
}

package "Salespoint Framework 11.0.0" {
    component "Catalog Module" as spCat
    component "Inventory Module" as spInv
    component "Orders Module" as spOrd
    component "User Accounts Module" as spAcc
    component "BusinessTime" as spTime
}

package "Persistence Layer" {
    component "Spring Data JPA / Hibernate" as jpa
    database "H2 File / MySQL" as db
}

browser ..> sec : <<HTTP/HTML>>
sec ..> authCtrl : <<authorize>>
sec ..> prodCtrl : <<authorize>>
sec ..> invCtrl : <<authorize>>
sec ..> cartCtrl : <<authorize>>
sec ..> vchCtrl : <<authorize>>
sec ..> ordCtrl : <<authorize>>
sec ..> spAcc : <<authenticate>>
mvc ..> views : <<route>>

authCtrl ..> views : <<renders>>
prodCtrl ..> views : <<renders>>
invCtrl ..> views : <<renders>>
cartCtrl ..> views : <<renders>>
vchCtrl ..> views : <<renders>>
ordCtrl ..> views : <<renders>>
errHandler ..> views : <<renders>>

init ..> accSvc : <<seed>>
init ..> prodSvc : <<seed>>
init ..> invSvc : <<seed>>
init ..> vchSvc : <<seed>>

authCtrl ..> accSvc : <<uses>>
prodCtrl ..> prodSvc : <<uses>>
invCtrl ..> invSvc : <<uses>>
cartCtrl ..> cartSvc : <<uses>>
cartCtrl ..> salesSvc : <<uses>>
vchCtrl ..> vchSvc : <<uses>>
ordCtrl ..> ordQSvc : <<uses>>

accSvc ..> spAcc : <<uses>>
prodSvc ..> catRepo : <<uses>>
prodSvc ..> spInv : <<uses>>
prodSvc ..> spTime : <<uses>>
invSvc ..> catRepo : <<uses>>
invSvc ..> recRepo : <<uses>>
invSvc ..> spInv : <<uses>>
invSvc ..> spTime : <<uses>>
vchSvc ..> vchRepo : <<uses>>
vchSvc ..> thrRepo : <<uses>>
vchSvc ..> spTime : <<uses>>
cartSvc ..> catRepo : <<uses>>
cartSvc ..> vchSvc : <<uses>>
cartSvc ..> spInv : <<uses>>
cartSvc ..> spOrd : <<uses>>
cartSvc ..> pricing : <<uses>>
cartSvc ..> payment : <<uses>>
cartSvc ..> spTime : <<uses>>
salesSvc ..> catRepo : <<uses>>
salesSvc ..> vchSvc : <<uses>>
salesSvc ..> pricing : <<uses>>
salesSvc ..> payment : <<uses>>
salesSvc ..> spInv : <<uses>>
salesSvc ..> spOrd : <<uses>>
salesSvc ..> spTime : <<uses>>
pricing ..> thrRepo : <<uses>>
ordQSvc ..> spOrd : <<uses>>
ordQSvc ..> catRepo : <<uses>>
ordQSvc ..> spAcc : <<uses>>

spOrd ..> spInv : <<events>>

catRepo ..> spCat : <<extends>>
catRepo ..> jpa : <<persists>>
recRepo ..> jpa : <<persists>>
vchRepo ..> jpa : <<persists>>
thrRepo ..> jpa : <<persists>>
spCat ..> jpa : <<persists>>
spInv ..> jpa : <<persists>>
spOrd ..> jpa : <<persists>>
spAcc ..> jpa : <<persists>>
jpa --> db : <<JDBC>>

@enduml
```

</details>

### 2.1. Giải thích phân tách trách nhiệm các tầng kiến trúc (`NFR-05`)

| Tầng kiến trúc | Thành phần chính | Trách nhiệm cốt lõi | Quy tắc ranh giới (`NFR-05`) |
| :--- | :--- | :--- | :--- |
| **Client & View Layer** | `Web Browser`, `Thymeleaf + Bootstrap 5 Views` | Gửi HTTP request/form kèm token `_csrf`; kết xuất HTML tiếng Việt bằng **Bootstrap 5** (+ CSS tối thiểu `style.css`, `D13`), định dạng **`dd/MM/yyyy HH:mm:ss`**, thích ứng vai trò qua `sec:authorize`. | Tuyệt đối không chứa logic nghiệp vụ tính tiền/tồn kho; không tin tổng tiền hoặc trạng thái từ client (`BR-04`). |
| **Security & Configuration** | `SecurityConfig`, `WebMvcConfig`, `DataInitializer` | Cấu hình `SecurityFilterChain` (cho phép công khai `/register` có CSRF — `D16`), `@EnableMethodSecurity`, CSRF, session timeout `30m`, handler đăng nhập/đăng xuất/lỗi `403`, ánh xạ tài nguyên tĩnh và seed lũy đẳng **06 tài khoản hoạt động mẫu** (`1 MANAGER`, `2 STAFF` `staff1`/`staff2`, `1 MANAGER+STAFF`, `2 CUSTOMER` `customer1`/`customer2`), SP, voucher và `OrderThresholdPolicy` mặc định (`A-09`, `D2`, `D8`, `D14`, `D17`). | Đứng trước toàn bộ `Controller` theo nguyên tắc *deny-by-default*; không bỏ qua kiểm soát quyền với request giả mạo. |
| **Web Controllers** | **`06 Controller`**: `AuthController` *(gồm `GET`/`POST /register` — `D16`)*, `ProductController`, `InventoryController`, **`CartController`** *(gộp checkout, cho `STAFF` và `CUSTOMER` — `D12`, `D17`)*, `VoucherController` *(gộp `OrderThresholdPolicy` — `D8`)*, `OrderController`, kèm `GlobalExceptionHandler` | Nhận HTTP request, kiểm tra `@Valid` DTO (`CustomerRegistrationRequest`, ...), chuyển hướng PRG (`302 → /login?registered`, `302 → GET /orders/{orderId}`) và chuyển đổi ngoại lệ thành trang lỗi tiếng Việt `400`/`403`/`404`/`500`. | Mỏng (thin controller): **0** logic tính giá, thanh toán, trừ tồn kho hay lọc quyền sở hữu từng đơn bên trong Controller. |
| **Business Services** | **`07 Service`**: `AccountService` *(gồm `registerCustomer` — `D16`)*, `ProductService`, `InventoryService`, `VoucherService`, `CartService`, `SalesService`, `OrderQueryService`, cùng **`Pricing Decorator Pipeline`** (`service.pricing`) và **`Payment Strategy Pipeline`** (`service.payment`) | Trung tâm toàn bộ quy tắc nghiệp vụ (`BR-01`..`BR-10`, `BR-PRD-*`, `EX04-BR*`, `EX05-BR*`, `PAY-BR01`..`06`), gán cứng vai trò `CUSTOMER` khi tự đăng ký, kiểm tra sở hữu từng đơn cho `STAFF` thuần và `CUSTOMER` (`A-07`), khóa `PESSIMISTIC_WRITE`, thực thi chuỗi **Decorator** và **Strategy Pattern**. | Chạy với **`spring.jpa.open-in-view: false`** (`D13`); ánh xạ DTO đầy đủ bên trong `@Transactional(readOnly = true)`. |
| **Custom Repositories** | **`04 Repository`**: `BonsaiCatalog`, `StockReceiptRepository`, `VoucherRepository`, **`OrderThresholdPolicyRepository`** (`D8`) | `BonsaiCatalog` mở rộng Salespoint `Catalog<BonsaiProduct>`; `StockReceiptRepository` (`existsByProduct`), `VoucherRepository` và `OrderThresholdPolicyRepository` lưu trữ thực thể miền *(không tạo `BonsaiOrderRepository`, `D12`)*. | Không truy cập trực tiếp từ `Controller` hay `View`. |
| **Salespoint Framework 11.0.0** | `Catalog Module`, `Inventory Module`, `Orders Module`, `User Accounts Module`, `BusinessTime` | Cung cấp các cơ chế nền tảng đã kiểm chứng của framework; giao tiếp `Orders` → `Inventory` thông qua sự kiện miền (`OrderEvents.OrderCompleted` / `InventoryListeners.InventoryOrderEventListener`). | Tái sử dụng trực tiếp, không tự xây dựng lại. |
| **Persistence Layer** | `Spring Data JPA / Hibernate`, `H2 File / MySQL` | Ánh xạ ORM và lưu trữ bền vững dữ liệu (`./data/bonsaicare` mặc định hoặc MySQL qua profile `mysql`). | Toàn bộ dữ liệu bảo toàn qua các lần khởi động lại (`A-09`, `NFR-04`). |

---

## 3. Sequence Diagrams — Xác thực, Đăng ký khách hàng & Kiểm soát phân quyền (`UC-AUT-01`, `UC-AUT-02`)

Cụm `UC-AUT-01` và `UC-AUT-02` được tách thành **03 sơ đồ tuần tự** để đảm bảo độ rõ ràng khi xuất PDF (Mục 11) mà vẫn thể hiện trọn vẹn từng nhánh lỗi và lớp kiểm soát máy chủ.

### 3.1. Sơ đồ 2a — Đăng nhập & Phân nhánh kết quả xác thực (`UC-AUT-01`)

<a id="t06-02"></a>

![Đăng nhập và tạo phiên](images/t06_02.png)

[Xem PNG gốc](images/t06_02.png) · [Phóng to bản SVG](images/t06_02.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title UC-AUT-01a Authentication Flow (Login and Session Creation)

skinparam shadowing false
autonumber

actor "User" as user
participant ":AuthController" as auth
participant ":SecurityFilterChain" as sec
participant ":UserDetailsService" as uds
participant ":UserAccountManagement" as uam
participant ":AuthenticationFailureHandler" as fail
participant ":AuthenticationSuccessHandler" as ok

user -> auth : GET /login
activate auth
alt already authenticated
    auth --> user : 302 Redirect (role home)
else not authenticated
    auth --> user : 200 OK (auth/login.html with _csrf)
end
deactivate auth

user -> sec : POST /login (username, password, _csrf)
activate sec

alt CSRF token missing or invalid
    sec --> user : 403 Forbidden (error/403.html)
else CSRF token valid
    sec -> uds : loadUserByUsername(username)
    activate uds
    uds -> uam : findByUsername(username)
    activate uam
    uam --> uds : Optional<UserAccount>
    deactivate uam
    uds --> sec : UserDetails or UsernameNotFoundException
    deactivate uds

    alt account not found or password mismatch
        sec -> fail : onAuthenticationFailure(BadCredentialsException)
        activate fail
        fail --> user : 302 Redirect /login?error
        deactivate fail
    else account disabled: isEnabled == false
        sec -> fail : onAuthenticationFailure(DisabledException)
        activate fail
        fail --> user : 302 Redirect /login?disabled
        deactivate fail
    else valid credentials and enabled
        sec -> sec : changeSessionId()
        sec -> ok : onAuthenticationSuccess(authentication)
        activate ok
        alt has MANAGER role only
            ok --> user : 302 Redirect /products
        else has CUSTOMER or STAFF role only
            ok --> user : 302 Redirect /catalog
        else has MANAGER and STAFF roles
            ok --> user : 302 Redirect /
        end
        deactivate ok
    end
end
deactivate sec

@enduml
```

</details>

### 3.2. Sơ đồ 2b — Kiểm soát phân quyền phía máy chủ (`UC-AUT-01` / `BR-09`)

Sơ đồ minh họa kịch bản một yêu cầu thay đổi dữ liệu quản trị (`POST /products`) được gửi trực tiếp từ trình duyệt hoặc công cụ HTTP: máy chủ chặn đứng các truy cập chưa đăng nhập (`302 /login`), sai CSRF (`403`), hoặc thiếu vai trò `ROLE_MANAGER` (ví dụ `SalesStaff` gọi trực tiếp `POST /products` → `403 Forbidden` qua `AccessDeniedHandlerImpl` forward tới `/error` → `BasicErrorController` render `templates/error/403.html`), **không gọi tới `ProductService`**.

<a id="t06-03"></a>

![Kiểm tra quyền truy cập trên máy chủ](images/t06_03.png)

[Xem PNG gốc](images/t06_03.png) · [Phóng to bản SVG](images/t06_03.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title UC-AUT-01b Server-Side Authorization Enforcement (BR-09)

skinparam shadowing false
autonumber

actor "User" as user
participant ":SecurityFilterChain" as sec
participant ":AccessDeniedHandlerImpl" as adh
participant ":BasicErrorController" as err
participant ":ProductController" as pc
participant ":ProductService" as ps

user -> sec : POST /products (productForm, _csrf)
activate sec

alt unauthenticated or session expired
    sec --> user : 302 Redirect /login?expired or /login
else authenticated
    alt CSRF token missing or invalid
        sec -> adh : handle(InvalidCsrfTokenException)
        activate adh
        adh -> err : forward /error (HTTP 403)
        activate err
        err --> user : 403 Forbidden (error/403.html)
        deactivate err
        deactivate adh
    else lacks ROLE_MANAGER (e.g. Customer or SalesStaff)
        sec -> adh : handle(AccessDeniedException)
        activate adh
        adh -> err : forward /error (HTTP 403)
        activate err
        err --> user : 403 Forbidden (error/403.html)
        deactivate err
        deactivate adh
    else has ROLE_MANAGER (StoreManager)
        sec -> pc : createProduct(productForm)
        activate pc
        pc -> ps : createProduct(productForm)
        activate ps
        ps --> pc : BonsaiProduct
        deactivate ps
        pc --> user : 302 Redirect /products
        deactivate pc
    end
end
deactivate sec

@enduml
```

</details>

> **Ghi chú kỹ thuật khớp `T03`:**
> - **Lớp 1 (`SecurityFilterChain`)** chặn ngay từ URL rule (`requestMatchers`). **Lớp 2 (`@EnableMethodSecurity` + `@PreAuthorize("hasRole('MANAGER')")`)** bảo vệ bổ sung ngay trước phương thức `ProductController.createProduct` / `ProductService.createProduct` phòng trường hợp thay đổi đường dẫn hoặc gọi chéo nội bộ.
> - Trong nhánh `SalesStaff` gửi `POST /products`, `ProductService` hoàn toàn **không được kích hoạt**; cơ chế `AccessDeniedHandlerImpl` mặc định forward HTTP `403` tới `/error` để Spring Boot `BasicErrorController` tự động trả `templates/error/403.html` *(không dùng `.accessDeniedPage("/error/403")` chưa khai báo mapping)*.
> - Tương tự, **`MANAGER` thuần** gọi `POST /cart/items` hoặc `POST /sales/checkout` (do **`CartController`** phụ trách — `hasAnyRole('STAFF','CUSTOMER')`, `D12`, `D17`), hay `STAFF` hoặc `CUSTOMER` gọi `POST /vouchers/threshold` (`D8`), đều bị chặn **`403 Forbidden`**; riêng `STAFF` hoặc `CUSTOMER` truy cập trực tiếp `GET /catalog/{inactiveId}` trả **`404 Not Found`** (`D6`).
> - Tương tự, `DisabledException` ở Sơ đồ 2a được bắt bởi `AuthenticationFailureHandler` tùy chỉnh (`GAP-06` ở `T03`), còn đăng xuất `POST /logout` (có `_csrf`) chuyển hướng về `/login?logout` để tái sử dụng banner `${param.logout}` đã có trong `templates/auth/login.html`.

### 3.3. Sơ đồ 2c — Đăng ký tài khoản khách hàng (`UC-AUT-02` / `D16`)

Sơ đồ mô tả luồng khách hàng mới tự đăng ký tài khoản tại `/register`: kiểm tra trạng thái chưa đăng nhập, token CSRF, xác thực dữ liệu `CustomerRegistrationRequest`, kiểm tra trùng `username` và `email` (chuẩn hóa chữ thường, kể cả trùng đồng thời), băm mật khẩu BCrypt và gán cứng duy nhất vai trò `CUSTOMER` qua Salespoint `UserAccountManagement` trước khi chuyển hướng PRG `/login?registered`.

<a id="t06-04"></a>

![Đăng ký tài khoản khách hàng](images/t06_04.png)

[Xem PNG gốc](images/t06_04.png) · [Phóng to bản SVG](images/t06_04.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title UC-AUT-02 Customer Account Registration Flow

skinparam shadowing false
autonumber

actor "Guest" as guest
participant ":SecurityFilterChain" as sec
participant ":AuthController" as auth
participant ":AccountService" as acc
participant ":UserAccountManagement" as uam

guest -> sec : GET /register
activate sec
sec -> auth : registerPage()
activate auth
alt already authenticated
    auth --> guest : 302 Redirect (role home)
else not authenticated
    auth --> guest : 200 OK (auth/register.html with _csrf)
end
deactivate auth
deactivate sec

guest -> sec : POST /register (registrationForm, _csrf)
activate sec

alt CSRF token missing or invalid
    sec --> guest : 403 Forbidden (error/403.html)
else CSRF token valid
    sec -> auth : register(CustomerRegistrationRequest)
    activate auth
    alt already authenticated
        auth --> guest : 302 Redirect (role home)
    else DTO validation failed or password mismatch
        auth --> guest : 400 Bad Request (auth/register.html, clear passwords)
    else DTO valid
        auth -> acc : registerCustomer(request)
        activate acc
        acc -> uam : findByUsername(normalizedUsername)
        activate uam
        uam --> acc : Optional<UserAccount>
        deactivate uam
        alt username already exists
            acc --> auth : throw DuplicateUsernameException
            auth --> guest : 400 Bad Request (auth/register.html, clear passwords)
        else username available
            acc -> uam : findAll()
            activate uam
            uam --> acc : Streamable<UserAccount>
            deactivate uam
            alt email already exists
                acc --> auth : throw DuplicateEmailException
                auth --> guest : 400 Bad Request (auth/register.html, clear passwords)
            else username and email available
                acc -> uam : create(normalizedUsername, rawPassword, normalizedEmail, Role.CUSTOMER)
                activate uam
                uam --> acc : UserAccount
                deactivate uam
                acc -> uam : save(account with firstname, lastname, enabled=true)
                activate uam
                alt concurrent duplicate constraint violated
                    uam --> acc : throw DataIntegrityViolationException
                    acc --> auth : throw DuplicateUsernameException or DuplicateEmailException
                    auth --> guest : 400 Bad Request (auth/register.html, clear passwords)
                else persisted cleanly
                    uam --> acc : UserAccount
                    acc --> auth : UserAccount
                    auth --> guest : 302 Redirect /login?registered
                end
                deactivate uam
            end
        end
        deactivate acc
    end
    deactivate auth
end
deactivate sec

@enduml
```

</details>

---

## 4. Sequence Diagram — Tra cứu lịch sử & chi tiết đơn hàng theo vai trò (`UC-ORD-01`)

Sơ đồ dưới đây mô tả đầy đủ hai luồng con của `FR-12`: **(1) Xem danh sách lịch sử đơn hàng** (`MANAGER` và `MANAGER + STAFF` xem toàn cửa hàng chỉ đọc; `STAFF` thuần và `CUSTOMER` chỉ xem đơn mình lập — `A-07`, `D17`) và **(2) Xem chi tiết từng đơn hàng** (kiểm tra sở hữu đối với `STAFF` thuần và `CUSTOMER` theo `A-07`, trả `404` nếu không tồn tại, trả `403` nếu xem đơn của người khác, hoặc dựng DTO chi tiết từ `OrderItemSnapshot`, `ChargeLine` âm, `appliedVoucherSnapshot`, bản chụp thanh toán an toàn và cờ trạng thái `ACTIVE`/`INACTIVE` chỉ đọc).

<a id="t06-05"></a>

![Tra cứu lịch sử và chi tiết đơn hàng theo vai trò](images/t06_05.png)

[Xem PNG gốc](images/t06_05.png) · [Phóng to bản SVG](images/t06_05.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title UC-ORD-01 Role-Based Order History and Detail Lookup

skinparam shadowing false
autonumber

actor "User" as user
participant ":OrderController" as oc
participant ":AuthenticationManagement" as auth
participant ":OrderQueryService" as oqs
participant ":OrderManagement" as om
participant ":BonsaiCatalog" as cat

group Order History List (GET /orders)
    user -> oc : GET /orders?status&keyword&page&size
    activate oc
    oc -> auth : getCurrentUser()
    activate auth
    auth --> oc : Optional<UserAccount>
    deactivate auth
    oc -> oqs : findOrders(currentUser, status, keyword, pageable)
    activate oqs
    alt currentUser hasRole MANAGER
        alt status filter provided (COMPLETED or CANCELED)
            oqs -> om : findBy(status)
            activate om
            om --> oqs : Streamable<BonsaiOrder>
            deactivate om
            oqs -> oqs : filterByKeywordAndPage(keyword, pageable)
        else no status filter
            oqs -> om : findAll(pageable)
            activate om
            om --> oqs : Page<BonsaiOrder>
            deactivate om
            oqs -> oqs : filterByKeywordIfPresent(keyword)
        end
    else STAFF or CUSTOMER role
        oqs -> om : findBy(currentUser)
        activate om
        om --> oqs : Streamable<BonsaiOrder>
        deactivate om
        oqs -> oqs : filterByStatusKeywordAndPage(status, keyword, pageable)
    end
    oqs --> oc : Page<OrderSummaryView>
    deactivate oqs
    oc --> user : 200 OK (order/list.html)
    deactivate oc
end

group Order Detail Lookup (GET /orders/{orderId})
    user -> oc : GET /orders/{orderId}
    activate oc
    oc -> auth : getCurrentUser()
    activate auth
    auth --> oc : Optional<UserAccount>
    deactivate auth
    oc -> oqs : getOrderDetail(orderId, currentUser)
    activate oqs
    oqs -> om : get(orderId)
    activate om
    om --> oqs : Optional<BonsaiOrder>
    deactivate om
    alt order not found
        oqs --> oc : throw OrderNotFoundException
        oc --> user : 404 Not Found (error/404.html)
    else not MANAGER and orderOwner != currentUser.id
        oqs --> oc : throw AccessDeniedException
        oc --> user : 403 Forbidden (error/403.html)
    else MANAGER or orderOwner == currentUser.id
        loop for each OrderItemSnapshot
            oqs -> cat : findById(snapshot.productId)
            activate cat
            cat --> oqs : Optional<BonsaiProduct>
            deactivate cat
        end
        oqs --> oc : OrderDetailView (orderCode, paymentSnapshot, cancelReason, snapshots, ChargeLines, voucherSnapshot, discontinuedFlags)
        oc --> user : 200 OK (order/detail.html)
    end
    deactivate oqs
    deactivate oc
end

@enduml
```

</details>

> **Lưu ý kiểm chứng ranh giới:**
> - **Kiểm tra quyền sở hữu `A-07` (`D17`):** Dù `OrderController` gắn `@PreAuthorize("hasAnyRole('MANAGER','STAFF','CUSTOMER')")`, việc kiểm tra từng đơn hàng cụ thể (`MANAGER` hoặc `MANAGER + STAFF` xem mọi đơn chỉ đọc; `STAFF` thuần và `CUSTOMER` phải khớp `order.getUserAccountIdentifier().equals(currentUser.getId())`) luôn nằm ở `OrderQueryService`.
> - **Bảo toàn lịch sử (`BR-08`, `EX05-BR07`, `PAY-BR06`):** Vòng lặp `findById(snapshot.productId)` chỉ để xác định cờ phụ *discontinuedIndicator*. Mọi thông tin dòng hàng, giảm giá và bản chụp thanh toán (`paymentMethodType`, `paymentStatus`, `paymentReference`, `paymentDetailsSnapshot` — `cashReceived`/`changeAmount` cho `CASH`; chỉ 4 số cuối thẻ, không CVV cho `CREDIT_CARD` — và `paymentDueDate`) đều lấy **100% từ dữ liệu đã chụp trong `BonsaiOrder`**.
> - **Người lập đơn.** `OrderQueryService` kiểm tra quyền sở hữu bằng `userAccountIdentifier`. Chi tiết đơn hiển thị tên đăng nhập đã lưu trong `creatorUsernameSnapshot` của nhân viên hoặc khách hàng. `UserAccountManagement` chỉ bổ sung thông tin hiện hành nếu cần, không ghi đè bản chụp.
> - **Ranh giới phạm vi:** Tham số tùy chọn `status` dùng lại API `OrderManagement.findBy(OrderStatus)` có sẵn của Salespoint; **không** bổ sung lọc khoảng thời gian `EX-01` ngoài phạm vi đã chốt.

---

## 5. Phân định trách nhiệm với Salespoint `User Accounts`

| Hạng mục | Salespoint 11.0.0 `User Accounts` cung cấp | Nhóm tự thiết kế & phát triển | Lý do không tự xây dựng lại framework |
| :--- | :--- | :--- | :--- |
| **Thực thể & vai trò** | `UserAccount` (`id`, `username`, `password`, `firstname`, `lastname`, `email`, `enabled`, `roles`, `hasRole`, `add`, `remove`); `Role` (`Role.of("MANAGER")`, `Role.of("STAFF")`, `Role.of("CUSTOMER")`, `toAuthority()` tự thêm tiền tố `ROLE_`). | Quy ước 03 vai trò nghiệp vụ `MANAGER` (`ACT-01`) cùng `STAFF` (`ACT-02`) và `CUSTOMER` (`ACT-03`) kèm nguyên tắc phân tách nhiệm vụ (`MANAGER` không mặc định có quyền `STAFF`). | `UserAccount` và `Role` đã tích hợp chặt chẽ với JPA và Spring Security `GrantedAuthority`. |
| **Lưu trữ & mã hóa mật khẩu** | `Password.UnencryptedPassword.of(String)`, `Password.EncryptedPassword`, `UserAccountManagement` (`create(..., Role...)`, `create(..., email, Role...)`, `get`, `save`, `enable`, `disable`, `changePassword`, `findByUsername`, `findAll`, `findEnabled`, `findDisabled`, `delete`). | `AccountService` (bọc các thao tác lookup/tạo tài khoản an toàn, `registerCustomer` gán cứng `CUSTOMER` theo `D16`, lấy tài khoản hiện tại), `CustomerRegistrationRequest`, `DuplicateUsernameException`, `DuplicateEmailException` và `DataInitializer` (seed lũy đẳng qua biến môi trường, không lưu mật khẩu thật vào Git). | Tránh rủi ro tự cài băm mật khẩu hoặc quản lý bảng người dùng kém an toàn. |
| **Xác thực & tích hợp web** | `AuthenticationManagement` (`getCurrentUser`, `matches`, `updateAuthentication`, `getCurrentlyLoggedInUserAccounts`), `UserDetailsService` tích hợp Spring Security, annotation `@LoggedIn` (`LoggedInUserAccountArgumentResolver`). | `SecurityConfig` (`SecurityFilterChain`, `/register` công khai kèm CSRF, URL rules `BR-09`, `@EnableMethodSecurity`, CSRF, session timeout, `AuthenticationSuccessHandler`, `AuthenticationFailureHandler` cho `DisabledException`), `WebMvcConfig`, `AuthController`, `GlobalExceptionHandler`, các view Thymeleaf (`auth/login.html`, `auth/register.html`, `error/403.html`, `404.html`, `500.html`). | Tận dụng hoàn toàn cơ chế xác thực, băm BCrypt và phiên làm việc chuẩn của Spring Security + Salespoint. |

---

## 6. Tổng hợp 05 nội dung bắt buộc sử dụng Salespoint Framework (Mục 9)

Phần này hợp nhất cả 04 phân hệ (`Catalog` từ [`T01`](../requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md)/`T04`, `Inventory` & `Orders` từ [`T02`](../requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md)/`T05`, và `User Accounts` từ [`T03`](../requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md)/`T06`) để trả lời trọn vẹn **05 yêu cầu bắt buộc tại Mục 9** của đề bài.

> **Khẳng định nguyên tắc cốt lõi:** Nhóm **tận dụng tối đa 04 mô-đun nền tảng của Salespoint Framework 11.0.0** (`Catalog`, `Inventory`, `Orders`, `User Accounts`) cùng các tiện ích kèm theo (`BusinessTime`, lớp trừu tượng `PaymentMethod`, JavaMoney `MonetaryAmount`); **không tự xây dựng lại** bất kỳ mô-đun nền tảng tương đương nào.

### 6.1. (1) Những thành phần Salespoint được sử dụng

| Mô-đun / Tiện ích Salespoint 11.0.0 | Lớp / Interface đã xác minh từ JAR | Mục đích sử dụng trong **OOSD-BonsaiCare** |
| :--- | :--- | :--- |
| **`Catalog`** | `Product`, `Catalog<T>` (`save`, `findById`, `findAll`, `findByCategory`, `findByName`) | Lưu trữ, định danh (`ProductIdentifier`), quản lý giá (`MonetaryAmount`), đơn vị (`Metric`) và truy vấn nền tảng danh mục sản phẩm. |
| **`Inventory`** | `UniqueInventory<UniqueInventoryItem>`, `UniqueInventoryItem` (`hasSufficientQuantity`, `increaseQuantity`, `decreaseQuantity`), `InventoryManagement` *(nội bộ qua `InventoryListeners.InventoryOrderEventListener`)*, `Quantity`, `Metric.UNIT` | Theo dõi tồn kho duy nhất theo mã sản phẩm, cộng tồn khi nhập hàng (`FR-06`) và kiểm tra/trừ tồn tự động khi hoàn tất đơn (`FR-11`). |
| **`Orders`** | `Cart`, `CartItem`, `Order`, `OrderLine`, `ChargeLine`, `OrderManagement<BonsaiOrder>` (`save`, `get`, `findBy(UserAccount)`, `findBy(OrderStatus)`, `findAll(Pageable)`, `payOrder`, `completeOrder`, `cancelOrder`), `OrderStatus` (`OPEN`, `PAID`, `COMPLETED`, `CANCELED`), `OrderCompletionFailure`, `OrderEvents` | Quản lý giỏ hàng theo phiên, vòng đời đơn hàng, dòng hàng nền, dòng điều chỉnh giảm giá âm (`ChargeLine`) và tra cứu lịch sử đơn (`FR-07`..`FR-12`). |
| **`User Accounts`** | `UserAccount`, `UserAccountManagement`, `AuthenticationManagement`, `Role`, `Password` (`UnencryptedPassword`, `EncryptedPassword`), `@LoggedIn` | Lưu tài khoản, mã hóa mật khẩu BCrypt qua Spring Security, xác thực, phân vai trò `MANAGER`/`STAFF`/`CUSTOMER` và lấy người dùng đăng nhập hiện tại (`FR-01`, `FR-02`). |
| **Hỗ trợ miền** | `PaymentMethod` (abstract `ValueObject`, `@Lob` trên `Order`), `BusinessTime` (`LocalDateTime getTime()`), `MonetaryAmount` (JavaMoney) | Lớp nền cho `BonsaiPaymentMethod` (**05 chiến lược thanh toán mô phỏng tách chặt theo kênh** — `D15`, `D17`), mốc thời gian **`UTC+7` (`Asia/Ho_Chi_Minh`)** (`dd/MM/yyyy HH:mm:ss` — `D13`), và tiền tệ `VND` (`A-04`). |

### 6.2. (2) Những lớp / dịch vụ nghiệp vụ nhóm tự phát triển

| Nhóm lớp (Package dự kiến) | Danh sách lớp chuẩn (Canonical Registry) | Trách nhiệm chính |
| :--- | :--- | :--- |
| **Cấu hình & Khởi tạo (`config`)** | `SecurityConfig`, `WebMvcConfig`, `DataInitializer` | Cấu hình phân quyền 03 lớp (`BR-09`), CSRF, handler đăng nhập/đăng xuất/lỗi `403`, view tĩnh và seed lũy đẳng **06 tài khoản hoạt động mẫu** (`1 MANAGER`, `2 STAFF` `staff1`/`staff2`, `1 MANAGER+STAFF`, `2 CUSTOMER` `customer1`/`customer2`), SP, voucher và `OrderThresholdPolicy` mặc định (`A-09`, `D2`, `D8`, `D14`, `D17`). |
| **Điều phối Web (`controller`, `exception`, `dto`)** | **`06 Controller`**: `AuthController` *(gồm `/register` — `D16`)*, `ProductController`, `InventoryController`, **`CartController`** *(gộp checkout, cho `STAFF` và `CUSTOMER` — `D12`, `D17`)*, `VoucherController` *(gộp `OrderThresholdPolicy` — `D8`)*, `OrderController`, kèm `GlobalExceptionHandler`, **`InvalidPaymentException`**, **`DuplicateUsernameException`**, **`DuplicateEmailException`** và **`CustomerRegistrationRequest`** | Nhận request, validate DTO, chuyển hướng PRG (`302 → /login?registered`, `302 → /orders/{orderId}`) và xử lý lỗi nghiệp vụ (`DuplicateUsernameException`, `DuplicateEmailException`, `PriceChangedException`, `InvalidPaymentException`, v.v.)/`403`/`404`/`500` bằng tiếng Việt. |
| **Dịch vụ nghiệp vụ (`service`)** | **`07 Service`**: `AccountService` *(gồm `registerCustomer` — `D16`)*, `ProductService`, `InventoryService`, `VoucherService`, `CartService`, `SalesService`, `OrderQueryService` | Thực thi toàn bộ quy tắc nghiệp vụ (`BR-01`..`BR-10`, `BR-PRD-*`, `EX04-BR*`, `EX05-BR*`, `PAY-BR*`), kiểm tra quyền đơn cho `STAFF` thuần & `CUSTOMER` (`A-07`) và khóa `PESSIMISTIC_WRITE` cho cả nhập kho & checkout. |
| **Cụm Decorator Pattern (`service.pricing`)** | `PriceCalculator`, `BaseOrderPriceCalculator`, `PricingDecorator`, `PercentageVoucherDecorator`, `FixedAmountVoucherDecorator`, `OrderThresholdDiscountDecorator`, `PricingPipelineFactory`, `PricingContext`, `PriceBreakdown`, `AppliedDiscount` | Tính tiền nhiều tầng linh hoạt (`EX-05`): giá gốc → tối đa `01` voucher (`PERCENTAGE` `1..99%` có trần hoặc `FIXED_AMOUNT`) → tối đa `01` ưu đãi tự động `OrderThresholdPolicy` đọc từ DB (bỏ dòng `0 đ`). |
| **Cụm Strategy Pattern (`service.payment`, `D15`, `D17`)** | `PaymentProcessor`, `PaymentStrategy`, **`CashPaymentStrategy`**, `CodPaymentStrategy`, `CreditCardPaymentStrategy`, `BankTransferQrPaymentStrategy`, `PayLaterPaymentStrategy`, `PaymentRequest` *(kèm `cashReceived`)*, `PaymentExecutionResult`, `QrPaymentPreview` | Kiểm tra kênh và đầu vào đặc thù, tính tiền thối `changeAmount` (`CASH`), che số thẻ (không lưu full card/CVV), đối chiếu mã phiên QR, kiểm tra hạn mức trả sau `5.000.000 VND`, tạo `BonsaiPaymentMethod` và `PaymentExecutionResult`. |
| **Mô hình miền & Enum (`model`)** | `BonsaiProduct`, `StockReceipt` (`receiptNumber`), `Voucher`, `OrderThresholdPolicy`, `BonsaiOrder` (`orderCode`), `BonsaiPaymentMethod`, `OrderItemSnapshot` (`@Embeddable`), `ProductCategory`, `SaleUnit`, `ProductStatus`, `ExpiryStatus`, `PlantType`, `CarePurpose`, `DiscountType`, **`PaymentMethodType`**, **`PaymentStatus`** | Mô hình hóa thuộc tính đặc thù sản phẩm cây cảnh, phiếu nhập `append-only`, cấu hình voucher & ưu đãi ngưỡng DB, và bản chụp bất biến đơn hàng/dòng hàng/thanh toán. |
| **Truy cập dữ liệu (`repository`)** | **`04 Repository`**: `BonsaiCatalog`, `StockReceiptRepository`, `VoucherRepository`, **`OrderThresholdPolicyRepository`** | Truy vấn/lọc sản phẩm đặc thù (`FR-03`, `EX-04`), lịch sử nhập kho (`FR-06`), voucher và `OrderThresholdPolicy` (`EX-05`). |

### 6.3. (3) Cách các lớp tự phát triển tương tác với Salespoint

Hệ thống sử dụng **04 cơ chế tích hợp chuẩn OOP**, không ép mọi lớp đều kế thừa từ framework:

1. **Kế thừa mở rộng thực thể / repository (`Inheritance`):**
   - `BonsaiProduct extends Product` (tái sử dụng `id`, `name`, `price`, `metric`, `categories` và bổ sung thuộc tính cây cảnh).
   - `BonsaiCatalog extends Catalog<BonsaiProduct>` (giữ nguyên CRUD/truy vấn nền và thêm truy vấn tìm kiếm/lọc `EX-04`).
   - `BonsaiOrder extends Order` (tái sử dụng `orderLines`, `chargeLines`, `orderStatus`, `paymentMethod`, `userAccountIdentifier`, `dateCreated` và bổ sung bản chụp `OrderItemSnapshot`, voucher và thanh toán).
   - `BonsaiPaymentMethod extends PaymentMethod` (lưu `methodType`, `description`, `maskedSummary` an toàn vào cột `@Lob paymentMethod` của `Order`).
2. **Kết tập & Bọc dịch vụ (`Composition / Delegation`):**
   - `AccountService` ủy quyền cho `UserAccountManagement` và `AuthenticationManagement`.
   - `InventoryService` kết hợp `UniqueInventory<UniqueInventoryItem>` (cập nhật tồn) với `StockReceiptRepository` (ghi phiếu nhập `append-only`).
   - `CartService` và `SalesService` điều phối `Cart`, `OrderManagement<BonsaiOrder>`, `UniqueInventory`, `VoucherService`, chuỗi **Decorator** (`PricingPipelineFactory` → `PriceCalculator`) và cụm **Strategy** (`PaymentProcessor` → `PaymentStrategy`).
   - `OrderQueryService` gọi `OrderManagement<BonsaiOrder>` và đối chiếu chỉ đọc `BonsaiCatalog` để gắn nhãn sản phẩm ngừng kinh doanh.
3. **Tích hợp dựa trên sự kiện miền (`Domain Events`):**
   - Khi `SalesService` gọi `orderManagement.completeOrder(order)`, Salespoint phát `OrderEvents.OrderCompleted`; `InventoryListeners.InventoryOrderEventListener` của Salespoint tự động kích hoạt `InventoryManagement.verifyAndUpdate(order)` để kiểm tra và trừ `UniqueInventoryItem`.
4. **Tích hợp bảo mật & web (`Spring Security Adapter`):**
   - `SecurityConfig` sử dụng `UserDetailsService` của Salespoint kết hợp `Role.toAuthority()` (`ROLE_MANAGER`, `ROLE_STAFF`, `ROLE_CUSTOMER`), và Controller dùng `@LoggedIn Optional<UserAccount>` để nhận diện người dùng an toàn.

### 6.4. (4) Những điểm mở rộng / điều chỉnh cho bối cảnh Quản lý cửa hàng sản phẩm chăm sóc cây cảnh (Đề tài 25)

1. **Mô hình sản phẩm đặc thù (`BonsaiProduct`):** Bổ sung `productCode` duy nhất/bất biến, `category` (`FERTILIZER`, `SOIL`, `WATERING_CAN`, `PRUNING_TOOL`), `saleUnit` (`SaleUnit`), `packagingSpec`, đa giá trị `suitablePlantTypes` (`"GENERAL"` loại trừ lẫn nhau — `D6`), đa giá trị `carePurposes`, `expiryDate` (**`FERTILIZER` bắt buộc, `SOIL` tùy chọn, dụng cụ bền `null` — `D3`**), và trạng thái `ACTIVE`/`INACTIVE` thay cho xóa cứng (`BR-PRD-04`); khóa bất biến 4 trường khi có tồn/giao dịch (`D4`).
2. **Tìm kiếm & lọc `EX-04` (`D6`):** Kết hợp phép `AND` giữa từ khóa `FR-03`, **`ProductCategory`**, `PlantType` (khớp `"GENERAL"` với mọi loại cây) và `CarePurpose` trên cả `/catalog` và `/products`; `STAFF` hoặc `CUSTOMER` truy cập trực tiếp `GET /catalog/{inactiveId}` nhận `404 Not Found`.
3. **Quản lý hạn sử dụng theo `BusinessTime` (`UTC+7`, `Asia/Ho_Chi_Minh` — `D13`):** Dẫn xuất `ExpiryStatus` (`VALID`, `EXPIRED`, `NOT_APPLICABLE`); ép `TimeZone.setDefault(...)` khi khởi động; hiển thị **`dd/MM/yyyy HH:mm:ss`**; chặn thêm giỏ, thanh toán và nhập thêm hàng vào mã đã hết hạn.
4. **Phiếu nhập hàng `StockReceipt` (`FR-06`):** Salespoint `Inventory` chỉ lưu số tồn hiện tại; nhóm bổ sung thực thể `StockReceipt` bất biến (`receiptNumber`: `GUID`, `stockBefore`, `stockAfter`, `quantity`, `performedBy`, `receivedAt`, `receiptNote`) kèm khóa `PESSIMISTIC_WRITE` khi nhập hàng (`D12`).
5. **Khuyến mãi `EX-05` & Decorator Pattern (`D8`):** Thiết kế `Voucher`, **`OrderThresholdPolicy` (1 dòng trong DB, UI quản lý trên `/vouchers`)** và chuỗi Decorator (`PercentageVoucherDecorator`, `FixedAmountVoucherDecorator`, `OrderThresholdDiscountDecorator`), bỏ qua `ChargeLine` `0 VND`, chuyển các khoản giảm `> 0` thành `ChargeLine` âm để `Order.getTotal() == payableTotal`.
6. **Quy tắc phân tách vai trò & tiền tệ (`D15`, `D17`):** Tiền tệ dùng `VND` số nguyên đồng (`MonetaryAmount`, không `float`/`double`); `STAFF`, `MANAGER + STAFF` và `CUSTOMER` thực hiện giỏ hàng/checkout với **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (chỉ `MANAGER` thuần nhận `403`); `MANAGER` (và `MANAGER + STAFF`) xem toàn bộ đơn hàng chỉ đọc, `STAFF` thuần và `CUSTOMER` chỉ xem đơn mình lập (`A-07`).

### 6.5. (5) Cách xử lý vòng đời đơn hàng và cập nhật tồn kho tránh giao dịch không hợp lệ

1. **Ba lớp chặn trước khi hoàn tất (`FR-07`, `FR-09`, `BR-01`..`BR-05`, `PAY-BR01`..`02`, `D10`):** Giỏ hàng chặn cứng vượt tồn; tại `POST /sales/checkout` (`CartController`), `SalesService` kiểm tra lại toàn bộ `quantity > 0`, `status == ACTIVE`, **đổi giá giữa chừng (`PriceChangedException` `409`)**, còn hạn `UTC+7`, voucher còn hiệu lực, tính lại tiền qua `PricingPipelineFactory` và kiểm tra kênh + dữ liệu thanh toán qua **`PaymentProcessor.validate(paymentRequest, payableTotal, currentUser, now)` (`InvalidPaymentException` `400`)**.
2. **Vòng đời `OrderStatus` (`BR-10`, `D9`, `D15`):** `OPEN` → `PAID` → `COMPLETED` (trừ kho 1 lần, kèm `BonsaiOrder.paymentStatus` = `PAID` / `PENDING_COD` / `DEFERRED`) hoặc `OPEN` → **`CANCELED`** (khi dữ liệu hợp lệ nhưng `simulateSuccess == false`, `paymentStatus = FAILED`, tồn ròng `= 0`). Lỗi kiểm tra/đổi giá/thanh toán sai/thiếu tồn → rollback sạch.
3. **Giao dịch nguyên tử & tránh self-deadlock (`D9`, `@Transactional(rollbackFor = OrderCompletionFailure.class)`):** Toàn bộ thao tác nằm trong 1 transaction duy nhất. Khi `simulateSuccess == false`, gọi `orderManagement.cancelOrder(savedOrder, reason)` **trong cùng transaction** (không dùng `REQUIRES_NEW`) → Salespoint phát `OrderCompleted` (`-qty`) rồi `OrderCanceled` (`+qty`), tồn ròng `= 0`, commit đơn `CANCELED` kèm `cancelReason` và giữ nguyên `Cart`.
4. **Chống bán vượt & tranh chấp nhập–bán đồng thời (`BR-06`, `D12`, `D15`):** Cả `SalesService.checkout` (sắp xếp `productId` tăng dần chống deadlock) lẫn `InventoryService.restock` đều dùng khóa bi quan **`PESSIMISTIC_WRITE`** trên `UniqueInventoryItem`.
5. **Bất biến chứng từ lịch sử (`BR-08`, `EX05-BR07`, `PAY-BR06`):** Mọi đơn lưu trữ (`COMPLETED`/`CANCELED`) chụp độc lập `orderCode`, `OrderItemSnapshot` (`@Embeddable`), `appliedVoucherSnapshot` (`String`) và bản chụp thanh toán an toàn (chỉ 4 số cuối thẻ, không CVV).

---

## 7. Đầu mối bàn giao & Kiểm tra Tiêu chí chấp nhận (`T06`)

### 7.1. Bàn giao cho `T07` và `T08`

- **Đã đồng bộ qua `/grill-me`, `D15`, `D16` và `D17` (20–21/12/2026):** Đã bổ sung luồng khách hàng tự đăng ký tài khoản `CUSTOMER` (`UC-AUT-02`, `GET`/`POST /register`, `CustomerRegistrationRequest`, `DuplicateUsernameException`, `DuplicateEmailException`, `auth/register.html`), giữ gộp `POST /sales/checkout` vào `CartController` (06 Controller, cho `STAFF`/`MANAGER + STAFF`/`CUSTOMER`), `OrderThresholdPolicy` + `OrderThresholdPolicyRepository` (04 Repository), cụm **Strategy Pattern (`service.payment`)** cho **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (bổ sung `CashPaymentStrategy` với `cashReceived`/`changeAmount`), `06` tài khoản hoạt động mẫu, `A-07` cho `STAFF` thuần & `CUSTOMER`, dùng `Bootstrap 5`, `spring.jpa.open-in-view: false`, múi giờ **`UTC+7` (`Asia/Ho_Chi_Minh`)** và định dạng **`dd/MM/yyyy HH:mm:ss`**.

### 7.2. Bảng kiểm tra Tiêu chí chấp nhận (`T06`)

| STT | Tiêu chí chấp nhận trong Kế hoạch `T06` (`ke_hoach_giai_doan_dau.md`) | Vị trí đáp ứng trong tài liệu | Trạng thái |
| :---: | :--- | :--- | :---: |
| 1 | Cả các sơ đồ **PlantUML** (Component Diagram & Sequence Phân quyền / Đăng ký / Tra cứu đơn) viết hoàn toàn bằng tiếng Anh, tuân thủ UML 2.5, **không có `note`**, biên dịch sạch không lỗi cú pháp (`exit code 0`) | Mục 2 (1 sơ đồ), Mục 3 (3 sơ đồ `2a`/`2b`/`2c`), Mục 4 (1 sơ đồ) — đã kiểm tra tự động `plantuml.jar -checkonly` | Đạt |
| 2 | Component Diagram thể hiện rõ sự phân tách trách nhiệm giữa các tầng (`NFR-05`) và ranh giới rõ ràng với 04 mô-đun Salespoint (`Catalog`, `Inventory`, `Orders`, `User Accounts`) + `BusinessTime` | Mục 2 & Mục 2.1 | Đạt |
| 3 | Sequence Diagram thể hiện đầy đủ luồng đăng nhập/chặn truy cập trái quyền phía máy chủ (`403 Forbidden`), luồng đăng ký khách hàng (`UC-AUT-02`, `D16`) và luồng tra cứu lịch sử/chi tiết đơn hàng theo vai trò (`MANAGER` toàn cửa hàng, `STAFF` thuần & `CUSTOMER` chỉ đơn mình lập, `A-07`, `403`/`404`) | Mục 3.1, Mục 3.2, Mục 3.3 & Mục 4 | Đạt |
| 4 | Phân định rõ trách nhiệm Salespoint `User Accounts` và bản tổng hợp trả lời đầy đủ **05 yêu cầu của Mục 9**, khẳng định không xây dựng lại mô-đun nền tảng Salespoint đã cung cấp | Mục 5 & Mục 6 (`6.1`–`6.5`) | Đạt |
