# [T04] Use Case Diagram, Analysis Class Diagram, Sequence Sản phẩm & Định hướng Salespoint `Catalog`

## 1. Thông tin tài liệu, Phạm vi & Quy ước UML 2.5

### 1.1. Thông tin chung

| Hạng mục | Chi tiết |
| :--- | :--- |
| **Mã nhiệm vụ** | `T04` |
| **Tên nhiệm vụ** | Xây dựng Use Case Diagram, Analysis Class Diagram, Sequence Sản phẩm & định hướng Salespoint `Catalog` |
| **Giai đoạn** | Giai đoạn 2 — Mô hình phân tích & Thiết kế UML *(Bước 3–4, Mục 8.1, 8.2, 8.3, 8.4 & Mục 9)* |
| **Đề tài** | Đề tài 25 — Quản lý cửa hàng sản phẩm chăm sóc cây cảnh (`OOSD-BonsaiCare`) |
| **Phụ trách** | Dương |
| **Task phụ thuộc đầu vào** | [`T01`](../requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md), [`T02`](../requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md), [`T03`](../requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md) |
| **Sản phẩm đầu ra** | 05 sơ đồ PlantUML (01 Use Case tổng thể, 01 Analysis Class tổng thể gồm mô hình miền và các mẫu thiết kế tính giá, 02 Sequence cho `UC-PRD-01` — tách `3a`/`3b` để xuất PDF rõ nét, 01 Sequence cho `UC-PRD-02`/`EX-04`), các bảng ánh xạ/giải thích trách nhiệm lớp phân tích và bảng phân định trách nhiệm Salespoint `Catalog` (Mục 9) |
| **Ngày lập** | 20/12/2026 |
| **Phiên bản** | 1.4 — Bổ sung ca sử dụng khách hàng tự đăng ký tài khoản `CUSTOMER` (`D16`, `UC-AUT-02`), 04 phương thức thanh toán mô phỏng theo Strategy Pattern (`COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`) và tách vai trò `STAFF` không thanh toán (`D15`). |
| **Tài liệu tham chiếu** | - [Đề án quản lý bán hàng Salespoint](../project/do_an_quan_ly_ban_hang_salespoint.md) *(Mục 4, 5, 6, 8.1, 8.2, 8.3, 8.4, 9, 11, 18)*<br>- [Kế hoạch giai đoạn đầu](../project/ke_hoach_giai_doan_dau.md) *(Chi tiết `T04`, phụ thuộc `T07`–`T08`)*<br>- [T00 — TASK-1 Bối cảnh và phạm vi](../requirements/T00_boi_canh_va_pham_vi.md)<br>- [T01 Đặc tả Sản phẩm – Danh mục](../requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md)<br>- [T02 Đặc tả Tồn kho – Bán hàng – Voucher](../requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md)<br>- [T03 Đặc tả Tài khoản – Phân quyền – Tra cứu đơn – NFR](../requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md) |

### 1.2. Phạm vi & Quy ước biểu diễn UML / PlantUML

Tài liệu `T04` chuyển hóa toàn bộ đặc tả yêu cầu của cả 03 phân hệ (`T01`, `T02`, `T03`) sang mô hình phân tích tổng thể và thiết kế tương tác cho cụm **Sản phẩm – Danh mục**, đồng thời chốt ranh giới tái sử dụng mô-đun **Salespoint `Catalog` (phiên bản 11.0.0)** làm đầu vào trực tiếp cho `T06` (tổng hợp Salespoint Mục 9) và `T07` (Design Class Diagram tổng thể).

**Quy ước kỹ thuật nghiêm ngặt áp dụng cho mọi sơ đồ trong tài liệu:**
1. **Công cụ:** 100% sơ đồ vẽ bằng cú pháp **PlantUML** trong khối mã `plantuml` (`@startuml` .. `@enduml`), sẵn sàng kiểm tra cú pháp và xuất PDF (Mục 11).
2. **Ngôn ngữ trong sơ đồ:** 100% nhãn, tên tác nhân, tên lớp, thuộc tính, phương thức, thông điệp, guard condition và tiêu đề bên trong khối `@startuml...@enduml` sử dụng **tiếng Anh chuẩn ASCII** (không dùng dấu tiếng Việt). Mọi giải thích nghiệp vụ chi tiết được đặt trong văn bản tiếng Việt bên ngoài sơ đồ.
3. **Chuẩn UML 2.5 & độ sạch trình bày:** Không sử dụng chỉ thị `note` bên trong bất kỳ khối PlantUML nào; tuân thủ đúng ký hiệu quan hệ (`<<include>>`, `<<extend>>`, bản số hai đầu, composition `*--`, kích hoạt/kết thúc `activate`/`deactivate`, gọi đồng bộ mũi tên liền, trả về nét đứt `-->`, điều kiện bảo vệ `[...]`).
4. **Nhất quán hệ mã quy tắc nghiệp vụ:** Tài liệu tuân thủ hệ mã chuẩn đã thống nhất giữa `T01`–`T03`: `BR-01`..`BR-10` (Đề bài gốc Mục 6), `BR-PRD-01`..`BR-PRD-08` (đặc thù sản phẩm cây cảnh), `EX04-BR01`..`EX04-BR05` (lọc sản phẩm) và `EX05-BR01`..`EX05-BR08` (voucher & ưu đãi ngưỡng).
5. **Tách bạch vai trò tác nhân (`T00` Bảng 2, `T03` `BR-09`, `D15`):** Trên Use Case Diagram **không** vẽ quan hệ tổng quát hóa `StoreManager --|> SalesStaff`. Đồng thời, cả `StoreManager` lẫn `SalesStaff` đều **không** nối tới `Manage Shopping Cart` hay `Checkout Sale` — chỉ `Customer` thực hiện mua hàng và thanh toán.
6. **Khách hàng tự đăng ký và mua hàng (`D14`, `D15`, `D16`).** Khách chưa có tài khoản có thể tự đăng ký vai trò `CUSTOMER` tại `/register` (`UC-AUT-02`). `Customer` (`ACT-03`) đăng nhập, chọn sản phẩm, quản lý giỏ, áp voucher, chọn 1 trong 4 phương thức thanh toán mô phỏng (Strategy Pattern) và xem đơn của mình. `SalesStaff` (`ACT-02`) tra cứu `/catalog` để tư vấn và xem toàn bộ `/orders` ở chế độ chỉ đọc.

---

## 2. Sơ đồ 1 — System Use Case Diagram (Tổng thể hệ thống)

### 2.1. Biểu diễn PlantUML

<a id="t04-01"></a>

![Ca sử dụng của quản lý, nhân viên và khách hàng](images/t04_01.png)

[Xem PNG gốc](images/t04_01.png) · [Phóng to bản SVG](images/t04_01.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title System Use Case Diagram - BonsaiCare

left to right direction
skinparam shadowing false
skinparam packageStyle rectangle
skinparam actorStyle awesome

actor StoreManager
actor SalesStaff
actor Customer

rectangle "BonsaiCare System" {
    package "Authentication & Authorization" {
        usecase "Register Customer Account" as UC_REGISTER
        usecase "Log In" as UC_LOGIN
        usecase "Log Out" as UC_LOGOUT
        usecase "Enforce Server-Side Authorization" as UC_AUTHZ
    }

    package "Product & Catalog" {
        usecase "Manage Products" as UC_PRD_MGR
        usecase "Discontinue Product" as UC_PRD_DISC
        usecase "Reactivate Product" as UC_PRD_REACT
        usecase "Browse & Search Products" as UC_PRD_BROWSE
        usecase "Filter by Plant Type, Care Purpose or Category" as UC_PRD_FILTER
    }

    package "Inventory & Promotions" {
        usecase "View Inventory Stock" as UC_INV_VIEW
        usecase "Restock Inventory" as UC_INV_RESTOCK
        usecase "View Restock Receipt History" as UC_INV_HIST
        usecase "Manage Promotional Vouchers" as UC_VCH_MGR
        usecase "Configure Order Threshold Policy" as UC_THR_MGR
    }

    package "Cart & Sales Checkout" {
        usecase "Manage Shopping Cart" as UC_CART
        usecase "Calculate Cart Total" as UC_CALC
        usecase "Checkout Sale" as UC_CHECKOUT
        usecase "Apply Promotional Voucher" as UC_APPLY_VCH
        usecase "Verify Stock & Product Validity" as UC_VERIFY
        usecase "Simulate Payment" as UC_PAY
        usecase "Save Order Snapshot" as UC_SAVE_ORD
        usecase "Deduct Inventory Stock" as UC_DEDUCT_STK
    }

    package "Order History" {
        usecase "Lookup Order History" as UC_ORD_LIST
        usecase "View Order Details" as UC_ORD_DETAIL
    }
}

StoreManager -- UC_LOGIN
StoreManager -- UC_LOGOUT
StoreManager -- UC_PRD_MGR
StoreManager -- UC_PRD_BROWSE
StoreManager -- UC_INV_VIEW
StoreManager -- UC_INV_RESTOCK
StoreManager -- UC_INV_HIST
StoreManager -- UC_VCH_MGR
StoreManager -- UC_THR_MGR
StoreManager -- UC_ORD_LIST

UC_LOGIN -- SalesStaff
UC_LOGOUT -- SalesStaff
UC_PRD_BROWSE -- SalesStaff
UC_INV_VIEW -- SalesStaff
UC_ORD_LIST -- SalesStaff

UC_REGISTER -- Customer
UC_LOGIN -- Customer
UC_LOGOUT -- Customer
UC_PRD_BROWSE -- Customer
UC_INV_VIEW -- Customer
UC_CART -- Customer
UC_CHECKOUT -- Customer
UC_ORD_LIST -- Customer

UC_PRD_DISC ..> UC_PRD_MGR : <<extend>>
UC_PRD_REACT ..> UC_PRD_MGR : <<extend>>
UC_PRD_FILTER ..> UC_PRD_BROWSE : <<extend>>
UC_APPLY_VCH ..> UC_CHECKOUT : <<extend>>
UC_ORD_DETAIL ..> UC_ORD_LIST : <<extend>>

UC_CART ..> UC_CALC : <<include>>
UC_CHECKOUT ..> UC_CALC : <<include>>
UC_CHECKOUT ..> UC_VERIFY : <<include>>
UC_CHECKOUT ..> UC_PAY : <<include>>
UC_CHECKOUT ..> UC_SAVE_ORD : <<include>>
UC_CHECKOUT ..> UC_DEDUCT_STK : <<include>>

UC_PRD_MGR ..> UC_AUTHZ : <<include>>
UC_PRD_BROWSE ..> UC_AUTHZ : <<include>>
UC_INV_VIEW ..> UC_AUTHZ : <<include>>
UC_INV_RESTOCK ..> UC_AUTHZ : <<include>>
UC_INV_HIST ..> UC_AUTHZ : <<include>>
UC_VCH_MGR ..> UC_AUTHZ : <<include>>
UC_THR_MGR ..> UC_AUTHZ : <<include>>
UC_CART ..> UC_AUTHZ : <<include>>
UC_CHECKOUT ..> UC_AUTHZ : <<include>>
UC_ORD_LIST ..> UC_AUTHZ : <<include>>
@enduml
```

</details>

### 2.2. Bảng ánh xạ Use Case Diagram với `FR-*`, `EX-*`, `UC-*` và Phân quyền (`BR-09`)

Bảng sau nối chính xác 1-1 mọi Use Case tiếng Anh trong Sơ đồ 1 với đặc tả tại `T01`, `T02` và `T03`:

| Tên Use Case trong sơ đồ (EN) | Tên nghiệp vụ (VI) | Mã YC (`FR`/`EX`) | Mã đặc tả UC | Vai trò được phép (`BR-09`) | Ghi chú phạm vi & Quan hệ UML |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `Register Customer Account` | Đăng ký tài khoản khách hàng | `FR-01`, `FR-02` | `UC-AUT-02` | Khách chưa đăng nhập (`isAnonymous()`) | `D16`; mở công khai tại `/register` (có CSRF), máy chủ gán cứng duy nhất `Role.of("CUSTOMER")`; không nối `UC_AUTHZ` và không cho `StoreManager`/`SalesStaff` |
| `Log In` | Đăng nhập hệ thống | `FR-01` | `UC-AUT-01` | `MANAGER`, `STAFF`, `CUSTOMER` *(người dùng hợp lệ)* | Xác thực BCrypt, tạo phiên `HttpOnly`, điều hướng theo vai trò |
| `Log Out` | Đăng xuất hệ thống | `FR-01` | `UC-AUT-01` | `MANAGER`, `STAFF`, `CUSTOMER` | Hủy `HttpSession` qua `POST /logout` có CSRF |
| `Enforce Server-Side Authorization` | Kiểm soát phân quyền phía máy chủ | `FR-02` | `UC-AUT-01` | Nội bộ *(mọi yêu cầu bảo vệ)* | `<<include>>` bởi các UC nghiệp vụ; phòng thủ 03 lớp (`SecurityConfig`, `@PreAuthorize`, ownership check) |
| `Manage Products` | Thêm & cập nhật sản phẩm | `FR-04` | `UC-PRD-01` | Chỉ `MANAGER` | Thêm mới (khởi tạo tồn `= 0`), sửa thông tin (giữ bất biến `productCode`) |
| `Discontinue Product` | Ngừng kinh doanh sản phẩm | `FR-04` | `UC-PRD-01` | Chỉ `MANAGER` | `<<extend>>` `Manage Products`; chuyển `ACTIVE -> INACTIVE`, cấm xóa cứng (`BR-PRD-04`) |
| `Reactivate Product` | Mở bán lại sản phẩm | `FR-04` | `UC-PRD-01` | Chỉ `MANAGER` | `<<extend>>` `Manage Products`; kiểm tra lại HSD còn hạn với `FERTILIZER` hoặc `SOIL` có nhập hạn (`D3`, `BR-PRD-06`) |
| `Browse & Search Products` | Xem danh mục & tìm kiếm theo mã/tên | `FR-03` | `UC-PRD-02` | `MANAGER` *(mọi trạng thái)*<br>`STAFF` hoặc `CUSTOMER` *(chỉ `ACTIVE`; `INACTIVE` `/catalog/{id}` → `404`)* | Máy chủ cưỡng chế phạm vi trạng thái theo vai trò (`EX04-BR04`, `D6`) |
| `Filter by Plant Type, Care Purpose or Category` | Lọc theo loại cây phù hợp, mục đích chăm sóc hoặc nhóm hàng | `EX-04` | `UC-PRD-02` | `MANAGER` tại `/products`, `STAFF` hoặc `CUSTOMER` tại `/catalog` | `<<extend>>` `Browse & Search Products`; phép giao `AND`, `GENERAL` độc lập khớp mọi loại cây (`D6`, `EX04-BR01..05`) |
| `View Inventory Stock` | Xem số lượng tồn kho hiện tại | `FR-05` | `UC-INV-01` / `UC-PRD-02` | `MANAGER` *(màn hình kho `/inventory`)*<br>`STAFF` hoặc `CUSTOMER` *(chỉ đọc tại `/catalog`)* | `STAFF` hoặc `CUSTOMER` không truy cập route quản trị kho (`403 Forbidden`) |
| `Restock Inventory` | Nhập thêm hàng & cập nhật tồn kho | `FR-06` | `UC-INV-01` | Chỉ `MANAGER` | Số nguyên dương (`BR-01`), khóa `PESSIMISTIC_WRITE`, từ chối sản phẩm `INACTIVE` hoặc hết hạn (`SOIL` `expiryDate == null` vẫn nhập được — `D3`, `D5`) |
| `View Restock Receipt History` | Xem lịch sử phiếu nhập hàng | `FR-06` | `UC-INV-01` | Chỉ `MANAGER` | Chỉ đọc, phiếu nhập bất biến `append-only` kèm mã `PN-YYYYMMDD-NNNN` (`D11`) |
| `Manage Promotional Vouchers` | Quản lý cấu hình voucher (CRUD & bật/tắt) | `EX-05` (`EX-05a`) | `T02` Mục 3.5.A | Chỉ `MANAGER` | Tạo, sửa, bật/tắt voucher (`PERCENTAGE` `1..99%` có trần hoặc `FIXED_AMOUNT`, `code` bất biến, `validTo > validFrom`) |
| `Configure Order Threshold Policy` | Cấu hình ưu đãi tự động theo ngưỡng đơn | `EX-05` (`EX-05a`) | `T02` Mục 2.2 & 3.5.A | Chỉ `MANAGER` | Gộp ngay trên `/vouchers` (`POST /vouchers/threshold`, lưu 1 dòng DB `OrderThresholdPolicy` — `D8`) |
| `Manage Shopping Cart` | Tạo và cập nhật giỏ hàng | `FR-07` | `UC-SAL-01` | Chỉ `CUSTOMER` (`D15`) | Thêm/sửa/xóa dòng hàng; không giữ chỗ tồn kho (`A-10`); `<<include>>` `Calculate Cart Total` |
| `Calculate Cart Total` | Tính thành tiền, giảm giá & tổng thanh toán | `FR-08` | `UC-SAL-01` | Nội bộ *(máy chủ tự tính)* | `<<include>>` bởi `Manage Shopping Cart` & `Checkout Sale`; chạy chuỗi Decorator (`BR-04`, `EX-05`) |
| `Checkout Sale` | Xác nhận mua hàng | `FR-09` | `UC-SAL-01` | Chỉ `CUSTOMER` (`D15`) | Bao hàm 05 `<<include>>`: tính tiền, kiểm tra hợp lệ/tồn, thanh toán mô phỏng 4 phương thức, lưu đơn, trừ tồn |
| `Apply Promotional Voucher` | Áp dụng / gỡ mã voucher khi thanh toán | `EX-05` (`EX-05b`) | `UC-SAL-01` | Chỉ `CUSTOMER` (`D15`) | `<<extend>>` `Checkout Sale`; tối đa `01` mã voucher + `01` ưu đãi ngưỡng tự động (`EX05-BR01`) |
| `Verify Stock & Product Validity` | Kiểm tra tồn kho, trạng thái & hạn dùng | `FR-09`, `FR-11` | `UC-SAL-01` | Nội bộ *(khi xác nhận đơn)* | Thực thi `BR-01`..`BR-06`, lớp 3 `BR-02`, `BR-PRD-08`, `EX05-BR04` |
| `Simulate Payment` | Thanh toán mô phỏng 04 phương thức (**Strategy Pattern**) | `FR-09` | `UC-SAL-01` | Nội bộ *(khi xác nhận đơn)* | `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER` (`D15`); lỗi nhập liệu `400`; thất bại mô phỏng lưu `CANCELED` (`FAILED`, tồn ròng `= 0` — `D9`) |
| `Save Order Snapshot` | Lưu đơn hàng & bản chụp giá/giảm giá/thanh toán | `FR-10` | `UC-SAL-01` | Nội bộ *(khi thanh toán hợp lệ)* | Lưu bất biến `OrderItemSnapshot`, `ChargeLine` âm, `appliedVoucherSnapshot` & bản chụp thanh toán an toàn (`BR-08`, `PAY-BR06`) |
| `Deduct Inventory Stock` | Trừ tồn kho nguyên tử | `FR-11` | `UC-SAL-01` | Nội bộ *(khi đơn `COMPLETED`)* | Chỉ chạy khi giao dịch thành công (`BR-07`), chống bán vượt đồng thời (`BR-06`) |
| `Lookup Order History` | Tra cứu danh sách lịch sử đơn hàng | `FR-12` | `UC-ORD-01` | `MANAGER`, `STAFF` *(toàn cửa hàng — chỉ đọc)*<br>`CUSTOMER` *(chỉ đơn của mình)* | Máy chủ lọc theo `currentUser` đối với `CUSTOMER` (`A-07`, `D15`); hỗ trợ lọc `OrderStatus` *(không phải `EX-01`)* |
| `View Order Details` | Xem chi tiết đơn hàng & bản chụp lịch sử | `FR-12` | `UC-ORD-01` | `MANAGER`, `STAFF` *(mọi đơn — chỉ đọc)*<br>`CUSTOMER` *(chỉ chủ đơn, khác chủ -> `403`)* | `<<extend>>` `Lookup Order History`; hiển thị thông tin thanh toán an toàn & nhãn nếu SP/voucher ngừng hiệu lực |

### 2.3. Giải thích các quan hệ `<<include>>`, `<<extend>>` & Quy tắc tách vai trò

- **Tách bạch vai trò `StoreManager`, `SalesStaff` và `Customer` (`D15`, `D16`):** Trên Use Case Diagram **không** vẽ `StoreManager --|> SalesStaff`. Đồng thời, cả `StoreManager` lẫn `SalesStaff` đều **không** nối tới `Manage Shopping Cart` hay `Checkout Sale`; chỉ `Customer` thực hiện mua hàng và thanh toán. `Register Customer Account` (`UC-AUT-02`) chỉ nối riêng với `Customer` và **không** `<<include>>` `Enforce Server-Side Authorization` vì đây là luồng công khai dành cho khách chưa đăng nhập (vẫn bắt buộc CSRF và gán cứng `Role.of("CUSTOMER")` ở máy chủ). `SalesStaff` giữ quyền tư vấn `/catalog` (chỉ đọc) và xem toàn bộ `/orders` (chỉ đọc).
- **Chiều mũi tên chuẩn UML 2.5:**
  - `<<include>>` hướng từ **Use Case cơ sở → Use Case bắt buộc được bao hàm** (ví dụ `Checkout Sale ..> Simulate Payment : <<include>>` nghĩa là mỗi lần thực hiện thanh toán đều bắt buộc đi qua bước thanh toán mô phỏng, kiểm tra tồn/hợp lệ, tính tiền máy chủ, lưu đơn snapshot và trừ tồn khi thành công).
  - `<<extend>>` hướng từ **Use Case mở rộng → Use Case cơ sở** (ví dụ `Filter by Plant Type, Care Purpose or Category ..> Browse & Search Products : <<extend>>` vì người dùng có thể chỉ xem/tìm kiếm theo từ khóa mà không bật bộ lọc `EX-04`; `Apply Promotional Voucher ..> Checkout Sale : <<extend>>` vì việc áp mã voucher là tùy chọn khi thanh toán).
- **Bao phủ phạm vi bắt buộc & mở rộng:** Đầy đủ `FR-01` → `FR-12` cùng đúng `02` chức năng mở rộng đã phê duyệt (`EX-04`, `EX-05` gồm cả `EX-05a` quản trị và `EX-05b` áp dụng); tuyệt đối không đưa các mở rộng ngoài phạm vi (`EX-01`, `EX-02`, `EX-03`, `EX-06`, `EX-07`, `EX-08`).
- **Ngoài phạm vi sơ đồ.** Khách nhờ nhân viên lập đơn tại quầy không trực tiếp thao tác. Nhà cung cấp, đơn vị vận chuyển và các thành phần kỹ thuật nội bộ không phải tác nhân của ứng dụng.

---

## 3. Sơ đồ 2 — Analysis Class Diagram (Miền nghiệp vụ và các mẫu thiết kế tính giá)

Sơ đồ nối các lớp nghiệp vụ với cách tính tiền khi xem giỏ và khi xác nhận thanh toán (`FR-08`, `FR-09`, `EX-05`). `ShoppingCart` cung cấp số tiền tạm tính. Các lớp tính giá kết hợp voucher với ưu đãi theo ngưỡng. `Order` ghi lại kết quả tại thời điểm giao dịch.

Các lớp màu xanh lá tham gia mẫu **Decorator**. Lớp màu vàng tạo bộ tính giá (**Factory**). Các lớp màu xanh lam nhạt biểu diễn đối tượng giá trị (**Value Object**). Nhãn **Template Method** đánh dấu phương thức quy định thứ tự tính. Cụm **Strategy Pattern** cho thanh toán mô phỏng (`PaymentProcessor` màu cam nhạt, `PaymentStrategy` và 04 lớp chiến lược màu xanh dương nhạt) xử lý 04 phương thức `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`. [Sơ đồ 3 của T05](T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-03) và [Sơ đồ 4 của T05](T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-04) trình bày chi tiết từng mẫu thiết kế.

### 3.1. Biểu diễn PlantUML

<a id="t04-02"></a>

![Các lớp nghiệp vụ và các mẫu thiết kế tính giá đơn hàng](images/t04_02.png)

[Xem PNG gốc](images/t04_02.png) · [Phóng to bản SVG](images/t04_02.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title Analysis Class Diagram - BonsaiCare Domain, Pricing and Payment Patterns

skinparam classAttributeIconSize 0
skinparam shadowing false
hide circle
hide empty members
skinparam nodesep 32
skinparam ranksep 38
skinparam class {
    BackgroundColor<<Component>> #E4F4F1
    BorderColor<<Component>> #26746B
    BackgroundColor<<ConcreteComponent>> #F0FAF7
    BorderColor<<ConcreteComponent>> #26746B
    BackgroundColor<<Decorator>> #E4F4F1
    BorderColor<<Decorator>> #26746B
    BackgroundColor<<ConcreteDecorator>> #F0FAF7
    BorderColor<<ConcreteDecorator>> #26746B
    BackgroundColor<<Factory>> #FFF5DD
    BorderColor<<Factory>> #A36B19
    BackgroundColor<<ValueObject>> #F0F5FD
    BorderColor<<ValueObject>> #436B9C
    BackgroundColor<<Context>> #FDEEE8
    BorderColor<<Context>> #A84A24
    BackgroundColor<<Strategy>> #EBF3FF
    BorderColor<<Strategy>> #2E5FA3
    BackgroundColor<<ConcreteStrategy>> #F4F8FF
    BorderColor<<ConcreteStrategy>> #2E5FA3
}

enum RoleType <<enumeration>> {
    MANAGER
    STAFF
    CUSTOMER
}

enum ProductCategory <<enumeration>> {
    FERTILIZER
    SOIL
    WATERING_CAN
    PRUNING_TOOL
}

enum SaleUnit <<enumeration>> {
    BAG
    BOX
    SACK
    PIECE
    SET
}

enum ProductStatus <<enumeration>> {
    ACTIVE
    INACTIVE
}

enum ExpiryStatus <<enumeration>> {
    VALID
    EXPIRED
    NOT_APPLICABLE
}

enum PlantType <<enumeration>> {
    BONSAI
    INDOOR_PLANT
    ORCHID
    SUCCULENT_CACTUS
    ORNAMENTAL_FRUIT
    GARDEN_PLANT
    GENERAL
}

enum CarePurpose <<enumeration>> {
    NUTRITION
    ROOT_FLOWER_BOOST
    REPOTTING_SOIL
    WATERING_MISTING
    PRUNING_SHAPING
    BASIC_PEST_CONTROL
}

enum DiscountType <<enumeration>> {
    PERCENTAGE
    FIXED_AMOUNT
}

enum OrderStatus <<enumeration>> {
    OPEN
    PAID
    COMPLETED
    CANCELED
}

enum PaymentMethodType <<enumeration>> {
    COD
    CREDIT_CARD
    BANK_TRANSFER_QR
    PAY_LATER
}

enum PaymentStatus <<enumeration>> {
    PAID
    PENDING_COD
    DEFERRED
    FAILED
}

class UserAccount {
    username : Text
    fullName : Text
    email : Text
    roles : RoleType [*]
    enabled : Boolean
}

class BonsaiProduct {
    productCode : Text
    name : Text
    price : Money
    category : ProductCategory
    saleUnit : SaleUnit
    packagingSpec : Text
    suitablePlantTypes : PlantType [1..*]
    carePurposes : CarePurpose [1..*]
    expiryDate : Date [0..1]
    description : Text [0..1]
    businessStatus : ProductStatus
    + discontinue()
    + reactivate(today : Date)
    + getExpiryStatus(today : Date) : ExpiryStatus
}

class InventoryRecord {
    quantityOnHand : Integer
    + hasSufficient(requested : Integer) : Boolean
    + increase(quantity : Integer)
    + decrease(quantity : Integer)
}

class StockReceipt {
    receiptNumber : Text
    productCodeSnapshot : Text
    productNameSnapshot : Text
    quantityAdded : Integer
    stockBefore : Integer
    stockAfter : Integer
    receivedAt : DateTime
    receiptNote : Text [0..1]
}

class ShoppingCart {
    appliedVoucherCode : Text [0..1]
    + calculateSubtotal() : Money
    + clear()
}

class CartItem {
    quantity : Integer
    + calculateLineTotal() : Money
}

class Voucher {
    code : Text
    description : Text
    discountType : DiscountType
    discountValue : Integer
    maxDiscountAmount : Money [0..1]
    minOrderAmount : Money
    validFrom : DateTime
    validTo : DateTime
    active : Boolean
    + isEligible(subtotal : Money, now : DateTime) : Boolean
}

class OrderThresholdPolicy {
    label : Text
    minOrderAmount : Money
    discountAmount : Money
    enabled : Boolean
    updatedAt : DateTime
    + qualifies(subtotal : Money) : Boolean
}

class Order {
    orderCode : Text
    createdAt : DateTime
    completedAt : DateTime [0..1]
    status : OrderStatus
    subtotalAmount : Money
    appliedVoucherCode : Text [0..1]
    appliedVoucherSnapshot : Text [0..1]
    totalDiscountAmount : Money
    appliedDiscountsSummary : Text [0..1]
    payableTotal : Money
    cancelReason : Text [0..1]
}

class OrderLine {
    quantity : Integer
    lineTotal : Money
}

class OrderItemSnapshot {
    productCodeAtSale : Text
    productNameAtSale : Text
    packagingSpecAtSale : Text
    saleUnitAtSale : Text
    unitPriceAtSale : Money
    quantity : Integer
    lineTotal : Money
}

class Payment {
    methodType : PaymentMethodType
    amount : Money
    status : PaymentStatus
    reference : Text
    detailsSnapshot : Text
    dueDate : Date [0..1]
    simulatedResult : Boolean
    processedAt : DateTime [0..1]
}

class PaymentProcessor <<Context>> {
    + validate(request, payableTotal, now)
    + process(request, payableTotal, orderCode, now) : Payment
}

interface PaymentStrategy <<interface>> <<Strategy>> {
    + supports() : PaymentMethodType
    + validate(request, payableTotal, now)
    + execute(request, payableTotal, orderCode, now) : Payment
}

class CodPaymentStrategy <<ConcreteStrategy>> {
    + supports() : PaymentMethodType
}

class CreditCardPaymentStrategy <<ConcreteStrategy>> {
    + supports() : PaymentMethodType
}

class BankTransferQrPaymentStrategy <<ConcreteStrategy>> {
    + supports() : PaymentMethodType
}

class PayLaterPaymentStrategy <<ConcreteStrategy>> {
    + supports() : PaymentMethodType
}

interface PriceCalculator <<interface>> <<Component>> {
    + calculate(context : PricingContext) : PriceBreakdown
}

class BaseOrderPriceCalculator <<ConcreteComponent>> {
    + calculate(context : PricingContext) : PriceBreakdown
}

abstract class PricingDecorator <<abstract>> <<Decorator>> {
    + calculate(context : PricingContext) : PriceBreakdown <<Template Method>>
    # {abstract} applyDiscount(current, context) : PriceBreakdown
}

class PercentageVoucherDecorator <<ConcreteDecorator>> {
    # applyDiscount(current, context) : PriceBreakdown
}

class FixedAmountVoucherDecorator <<ConcreteDecorator>> {
    # applyDiscount(current, context) : PriceBreakdown
}

class OrderThresholdDiscountDecorator <<ConcreteDecorator>> {
    # applyDiscount(current, context) : PriceBreakdown
}

class PricingPipelineFactory <<Factory>> {
    + buildCalculator(voucher : Voucher [0..1]) : PriceCalculator
}

class PricingContext <<ValueObject>> {
    subtotalAmount : Money
    evaluatedAt : DateTime
}

class PriceBreakdown <<ValueObject>> {
    subtotalAmount : Money
    totalDiscountAmount : Money
    payableTotal : Money
    + withDiscount(discount : AppliedDiscount) : PriceBreakdown
}

class AppliedDiscount <<ValueObject>> {
    code : Text
    label : Text
    amount : Money
    sourceType : Text
}

UserAccount "1" -- "0..1" ShoppingCart : operates
ShoppingCart "1" *-- "0..*" CartItem : contains
CartItem "0..*" -- "1" BonsaiProduct : selects
ShoppingCart "0..*" -- "0..1" Voucher : selects

BonsaiProduct "1" *-- "1" InventoryRecord : tracks stock
UserAccount "1" -- "0..*" StockReceipt : records
BonsaiProduct "1" -- "0..*" StockReceipt : restocked by

UserAccount "1" -- "0..*" Order : creates
Order "1" *-- "1..*" OrderLine : contains
OrderLine "0..*" -- "1" BonsaiProduct : refers to
OrderLine "1" *-- "1" OrderItemSnapshot : freezes
Order "1" *-- "0..1" Payment : settled by
Order "0..*" -- "0..1" Voucher : applies
Order "0..*" -- "0..1" OrderThresholdPolicy : qualifies for

BaseOrderPriceCalculator ..|> PriceCalculator
PricingDecorator ..|> PriceCalculator
PricingDecorator "0..1" o--> "1" PriceCalculator : wrappedCalculator
PercentageVoucherDecorator --|> PricingDecorator
FixedAmountVoucherDecorator --|> PricingDecorator
OrderThresholdDiscountDecorator --|> PricingDecorator

PercentageVoucherDecorator "0..*" --> "1" Voucher
FixedAmountVoucherDecorator "0..*" --> "1" Voucher
PricingPipelineFactory ..> OrderThresholdPolicy : reads
PricingPipelineFactory ..> BaseOrderPriceCalculator : <<creates>>
PricingPipelineFactory ..> PercentageVoucherDecorator : <<creates>>
PricingPipelineFactory ..> FixedAmountVoucherDecorator : <<creates>>
PricingPipelineFactory ..> OrderThresholdDiscountDecorator : <<creates>>

PricingContext ..> ShoppingCart : subtotal from
PriceCalculator ..> PricingContext : uses
PriceCalculator ..> PriceBreakdown : returns
PriceBreakdown "1" *-- "0..*" AppliedDiscount : includes
Order .up.> PriceBreakdown : records totals from

PaymentProcessor "1" o--> "1..*" PaymentStrategy : delegates to
CodPaymentStrategy ..|> PaymentStrategy
CreditCardPaymentStrategy ..|> PaymentStrategy
BankTransferQrPaymentStrategy ..|> PaymentStrategy
PayLaterPaymentStrategy ..|> PaymentStrategy
PaymentProcessor ..> Payment : creates result for
Payment --> "1" PaymentMethodType
Payment --> "1" PaymentStatus

' Align the enumerations without a package frame.
RoleType -[hidden]down- ProductCategory
ProductCategory -[hidden]down- SaleUnit
SaleUnit -[hidden]down- ProductStatus
ProductStatus -[hidden]down- ExpiryStatus
ExpiryStatus -[hidden]down- PlantType
PlantType -[hidden]down- CarePurpose
CarePurpose -[hidden]down- DiscountType
DiscountType -[hidden]down- OrderStatus
OrderStatus -[hidden]down- PaymentMethodType
PaymentMethodType -[hidden]down- PaymentStatus

@enduml
```

</details>

### 3.2. Trách nhiệm của các lớp và mẫu thiết kế (Mục 8.2 và 8.4)

#### 3.2.1. Các lớp nghiệp vụ

| Lớp phân tích | Trách nhiệm nghiệp vụ cốt lõi | Quy tắc liên quan | Quan hệ & Bản số đáng chú ý |
| :--- | :--- | :--- | :--- |
| **`UserAccount`** | Tài khoản quản lý, nhân viên hoặc khách hàng. Lưu danh tính đăng nhập, họ tên, email, trạng thái kích hoạt và vai trò. Khách hàng có thể tự tạo tài khoản `CUSTOMER` qua `UC-AUT-02` (`D16`). | `FR-01`, `FR-02`, `BR-09`, `A-07`, `D15`, `D16` | Trong một phiên, chỉ `CUSTOMER` có `0..1` giỏ và lập `0..*` đơn. `MANAGER` và `STAFF` xem toàn bộ đơn (chỉ đọc). Chỉ `MANAGER` lập phiếu nhập. |
| **`BonsaiProduct`** | Khái niệm trung tâm của miền sản phẩm chăm sóc cây cảnh: quản lý mã duy nhất bất biến, tên, giá bán niêm yết (`VND`), nhóm hàng, đơn vị bán, quy cách đóng gói, danh sách loại cây phù hợp/mục đích chăm sóc, hạn sử dụng có điều kiện và vòng đời kinh doanh (`ACTIVE` / `INACTIVE`). | `FR-03`, `FR-04`, `EX-04`, `BR-02`, `BR-PRD-01..08` | Sở hữu composition `1..1` bản ghi tồn kho (`InventoryRecord`); tham chiếu bởi `CartItem`, `StockReceipt` và `OrderLine` (không xóa cứng để bảo toàn liên kết). |
| **`InventoryRecord`** | Đại diện cho trạng thái tồn kho hiện tại của đúng một mặt hàng (`quantityOnHand >= 0`), kiểm tra đủ hàng trước khi bán và ghi nhận tăng/giảm số lượng theo giao dịch hợp lệ. | `FR-05`, `FR-06`, `FR-11`, `BR-05..07` | Phụ thuộc vòng đời `1..1` vào `BonsaiProduct`; khởi tạo bằng `0` khi thêm mới sản phẩm và chỉ biến đổi qua `StockReceipt` hoặc đơn hàng hoàn tất. |
| **`StockReceipt`** | Chứng từ nhập hàng bất biến (`append-only`), ghi nhận số lượng nhập thêm, ảnh chụp mã/tên sản phẩm, tồn kho trước và sau khi nhập, người thực hiện, thời điểm nhập và ghi chú tùy chọn (`receiptNote` — ánh xạ sang trường `note` trong [`T02`](../requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md) Mục 2.1). | `FR-06`, `BR-01`, `BR-09` | Liên kết `0..*` với `BonsaiProduct` và `1` `UserAccount` (`MANAGER`) thực hiện thao tác. |
| **`ShoppingCart`** | Giỏ hàng tạm thời trong phiên làm việc bán hàng, gom các mặt hàng được chọn, ghi nhớ tối đa `01` mã voucher ứng viên, tính tạm tính và làm trống sau khi thanh toán thành công. Không giữ chỗ tồn kho. | `FR-07`, `FR-08`, `EX-05`, `A-10`, `EX05-BR01` | Thuộc quyền thao tác của `1` `UserAccount` (`STAFF` hoặc `CUSTOMER`); sở hữu composition `0..*` `CartItem`; chọn tối đa `0..1` `Voucher`. |
| **`CartItem`** | Một dòng hàng tạm trong giỏ, biểu diễn mặt hàng được chọn và số lượng mua nguyên dương, phục vụ tính thành tiền dòng hàng ở phía máy chủ. | `FR-07`, `FR-08`, `BR-01`, `BR-04` | Vòng đời lệ thuộc hoàn toàn vào `ShoppingCart` (composition `*--`); tham chiếu `1` `BonsaiProduct`. |
| **`Voucher`** | Khái niệm chương trình mã giảm giá do Quản lý cấu hình (`PERCENTAGE` kèm trần tối đa tùy chọn hoặc `FIXED_AMOUNT`), lưu điều kiện đơn tối thiểu, thời gian hiệu lực và trạng thái bật/tắt. | `EX-05`, `EX05-BR01..08` | Liên kết truy vết `0..*` với `Order` và `ShoppingCart`; việc sửa/tắt `Voucher` về sau không làm đổi đơn hàng đã hoàn tất. |
| **`OrderThresholdPolicy`** | Chính sách ưu đãi tự động theo ngưỡng giá trị đơn toàn cửa hàng (01 bản ghi đơn trong CSDL, `MANAGER` chỉnh trực tiếp trên `/vouchers` — `D8`), xếp chồng cùng tối đa `01` mã `Voucher`. | `EX-05`, `EX05-BR01`, `EX05-BR05` | Áp dụng `0..1` cho mỗi `Order` đủ điều kiện ngưỡng `subtotal >= minOrderAmount` (xét trên tạm tính gốc). |
| **`Order`** | Chứng từ giao dịch bán hàng chính thức của cửa hàng (mã `orderCode` `BC-YYYYMMDD-NNNN`), quản lý vòng đời trạng thái (`OPEN`, `PAID`, `COMPLETED`, `CANCELED`), thời điểm tạo/hoàn tất (`UTC+7`, `dd/MM/yyyy HH:mm:ss`), các giá trị tiền tổng hợp (`subtotal`, `totalDiscount`, `payableTotal`), `cancelReason` (khi `CANCELED`) và bản chụp giảm giá/voucher. | `FR-09`, `FR-10`, `FR-12`, `BR-04`, `BR-08`, `BR-10`, `EX05-BR07` | Do `1` `UserAccount` tạo; sở hữu composition `1..*` `OrderLine` và `0..1` `Payment`. |
| **`OrderLine`** | Một dòng chi tiết thuộc một đơn hàng, giữ số lượng bán, thành tiền và liên kết tham chiếu tới `BonsaiProduct` gốc *(phục vụ gắn nhãn nhận biết nếu sản phẩm hiện tại đã `INACTIVE` khi tra cứu `FR-12`)*. | `FR-10`, `FR-12`, `BR-08` | Sở hữu composition bởi `Order`; sở hữu composition `1..1` `OrderItemSnapshot` để tách dữ liệu lịch sử khỏi biến động danh mục. |
| **`OrderItemSnapshot`** | Bản chụp bất biến của từng dòng hàng tại đúng thời điểm hoàn tất giao dịch (`productCodeAtSale`, `productNameAtSale`, `packagingSpecAtSale`, `saleUnitAtSale`, `unitPriceAtSale`, `quantity`, `lineTotal`), đảm bảo lịch sử hóa đơn tự đầy đủ và không bị sai lệch khi sản phẩm đổi tên/giá hoặc ngừng kinh doanh *(chủ đích lưu lặp `quantity`/`lineTotal` để khớp hợp đồng dữ liệu [`T02`](../requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md) Mục 2.4)*. | `FR-10`, `FR-12`, `BR-08`, Câu hỏi 7 & 11 M18 | Vòng đời lệ thuộc hoàn toàn vào `OrderLine` (`1..1` composition); ở pha thiết kế/cài đặt (`T02`, `T05`, `T07`) sẽ được ánh xạ thành thực thể riêng thuộc `BonsaiOrder`. |
| **`Payment`** | Khái niệm thanh toán mô phỏng cho luồng mua hàng của `CUSTOMER` (`methodType`, `amount`, `status`, `reference`, `detailsSnapshot`, `dueDate`, `simulatedResult`, `processedAt`). | `FR-09`, `BR-07`, `A-08`, `PAY-BR01`..`06` | Thuộc composition `0..1` của `Order`; `COD` → `PENDING_COD`, `CREDIT_CARD`/`BANK_TRANSFER_QR` → `PAID`, `PAY_LATER` → `DEFERRED`, giả lập thất bại → `FAILED` (đơn `CANCELED`, tồn ròng `= 0`). |

#### 3.2.2. Các lớp tính giá và khuyến mãi (`EX-05`)

| Vai trò trên sơ đồ | Lớp hoặc phương thức | Trách nhiệm |
|---|---|---|
| Factory | `PricingPipelineFactory` | Đọc `OrderThresholdPolicy`, tạo bộ tính gốc, bọc tối đa một lớp voucher hợp lệ rồi bọc lớp ưu đãi theo ngưỡng nếu chính sách đang bật. |
| Component | `PriceCalculator` | Quy định phép tính chung `calculate(context)` trả về `PriceBreakdown`. |
| Concrete Component | `BaseOrderPriceCalculator` | Khởi tạo số tiền phải trả bằng tạm tính của giỏ, với tổng giảm bằng 0. |
| Decorator | `PricingDecorator` | Triển khai `PriceCalculator` và giữ đúng một bộ tính bên trong qua `wrappedCalculator`. Mỗi lớp bọc thêm một quy tắc giảm giá. |
| Template Method | `PricingDecorator.calculate()` | Gọi bộ tính bên trong trước, sau đó chuyển kết quả và ngữ cảnh cho `applyDiscount()` của lớp con. |
| Concrete Decorator | `PercentageVoucherDecorator` | Tính phần trăm trên tạm tính gốc, làm tròn xuống và áp trần nếu có. |
| Concrete Decorator | `FixedAmountVoucherDecorator` | Trừ số tiền cố định theo voucher. Một đơn dùng tối đa một trong hai loại voucher. |
| Concrete Decorator | `OrderThresholdDiscountDecorator` | Xét ngưỡng trên tạm tính gốc và áp dụng mức giảm sau khi tính voucher. |
| Value Object | `PricingContext` | Giữ tạm tính gốc từ `ShoppingCart` và thời điểm xét ưu đãi. |
| Value Object | `PriceBreakdown`, `AppliedDiscount` | Mỗi kết quả gồm tạm tính, tổng giảm, số phải trả và các khoản giảm thực tế. Mỗi `AppliedDiscount` ghi nguồn, mã, nhãn và số tiền được giảm. |

Theo `EX05-BR01` và `EX05-BR05`, mỗi khoản giảm tối đa bằng số tiền còn phải trả. Quan hệ `0..*` giữa `PriceBreakdown` và `AppliedDiscount` cho phép lưu danh sách khoản giảm. Hệ thống chỉ ghi các khoản giảm lớn hơn 0. Một đơn có tối đa hai khoản giảm, gồm một voucher và một ưu đãi theo ngưỡng.

#### 3.2.3. Các lớp thanh toán mô phỏng (`D15` — Strategy Pattern)

| Vai trò trên sơ đồ | Lớp / Interface | Trách nhiệm |
| :--- | :--- | :--- |
| Context | `PaymentProcessor` | Chọn chiến lược tương ứng theo `PaymentMethodType`, ủy quyền `validate` và `execute`, tạo kết quả thanh toán cho `Order`. |
| Strategy | `PaymentStrategy` | Định nghĩa hợp đồng chung (`supports`, `validate`, `execute`) cho mọi phương thức thanh toán mô phỏng. |
| Concrete Strategy | `CodPaymentStrategy` | Kiểm tra người nhận, SĐT (`0...`), địa chỉ giao nhận; sinh trạng thái `PENDING_COD` và mã `COD-...`. |
| Concrete Strategy | `CreditCardPaymentStrategy` | Kiểm tra số thẻ 16 số (Luhn), tên chủ thẻ, `MM/YY`, CVV; chỉ lưu `**** **** **** XXXX` (không lưu full số thẻ/CVV); sinh trạng thái `PAID` và mã `CC-...`. |
| Concrete Strategy | `BankTransferQrPaymentStrategy` | Kiểm tra mã `qrTransferReference` khớp phiên và khách đã xác nhận chuyển khoản; sinh trạng thái `PAID` và mã `QR-...`. |
| Concrete Strategy | `PayLaterPaymentStrategy` | Kiểm tra kỳ hạn `14`/`30` ngày, chấp nhận điều khoản và `payableTotal <= 5.000.000 VND`; tính `dueDate`; sinh trạng thái `DEFERRED` và mã `PL-...`. |

### 3.3. Bảng ánh xạ Enum khái niệm (EN ↔ VI theo `T01` Mục 2.2)

| Enum trong sơ đồ | Giá trị tiếng Anh trong UML | Giá trị nghiệp vụ tiếng Việt (`T01`–`T03`) |
| :--- | :--- | :--- |
| `ProductCategory` | `FERTILIZER`, `SOIL`, `WATERING_CAN`, `PRUNING_TOOL` | `Phân bón`, `Đất trồng`, `Bình tưới`, `Dụng cụ cắt tỉa` |
| `SaleUnit` | `BAG`, `BOX`, `SACK`, `PIECE`, `SET` | `Túi`, `Hộp`, `Bao`, `Cái`, `Bộ` |
| `ProductStatus` | `ACTIVE`, `INACTIVE` | `Đang kinh doanh`, `Ngừng kinh doanh` |
| `ExpiryStatus` | `VALID`, `EXPIRED`, `NOT_APPLICABLE` | `Còn hạn`, `Đã hết hạn`, `Không áp dụng` |
| `PlantType` | `BONSAI`, `INDOOR_PLANT`, `ORCHID`, `SUCCULENT_CACTUS`, `ORNAMENTAL_FRUIT`, `GARDEN_PLANT`, `GENERAL` | `Bonsai`, `Cây nội thất`, `Hoa lan`, `Sen đá & Xương rồng`, `Cây ăn trái cảnh`, `Cây sân vườn / Công trình`, `Dùng chung` |
| `CarePurpose` | `NUTRITION`, `ROOT_FLOWER_BOOST`, `REPOTTING_SOIL`, `WATERING_MISTING`, `PRUNING_SHAPING`, `BASIC_PEST_CONTROL` | `Bón dinh dưỡng`, `Kích rễ / Kích hoa`, `Thay đất & Cải tạo giá thể`, `Tưới nước & Phun sương`, `Cắt tỉa & Tạo dáng`, `Phòng trừ sâu bệnh cơ bản` |
| `DiscountType` | `PERCENTAGE`, `FIXED_AMOUNT` | Giảm theo `%` (có trần tối đa tùy chọn), giảm số tiền cố định |
| `OrderStatus` | `OPEN`, `PAID`, `COMPLETED`, `CANCELED` | Đang mở, Đã thanh toán, Hoàn tất, Đã hủy *(ánh xạ `OrderStatus` Salespoint 11.0.0)* |
| `RoleType` | `MANAGER`, `STAFF`, `CUSTOMER` | Quản lý cửa hàng (`ACT-01`), Nhân viên bán hàng (`ACT-02`), Khách hàng (`ACT-03`) |
| `PaymentMethodType` | `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER` | Thanh toán khi nhận hàng, Thẻ tín dụng, Chuyển khoản QR, Mua trước trả sau (`D15`) |
| `PaymentStatus` | `PAID`, `PENDING_COD`, `DEFERRED`, `FAILED` | Đã thanh toán ngay, Chờ thu COD, Ghi nhận trả sau, Thất bại mô phỏng (`D15`) |

> **Đối chiếu với thiết kế.** Trong [T07](T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#t07-01), `CartService` và `SalesService` dùng chung `PricingPipelineFactory`. `ShoppingCart` tương ứng với `Cart` của Salespoint, còn `InventoryRecord` tương ứng với `UniqueInventoryItem` do `UniqueInventory` quản lý. `BonsaiProduct` kế thừa `Product` và `BonsaiOrder` kế thừa `Order` của Salespoint.

---

## 4. Sơ đồ 3 — Sequence Diagrams: Quản lý & Ngừng kinh doanh sản phẩm (`UC-PRD-01`)

Để bảo đảm sơ đồ sắc nét và dễ đọc khi xuất PDF (Mục 11), `UC-PRD-01` được tách thành **02 sơ đồ tuần tự** cùng bộ 06 lifeline chuẩn: `StoreManager`, `:ProductController`, `:ProductService`, `:BonsaiCatalog`, `:UniqueInventory`, `:BusinessTime`.

> **Tiền điều kiện xác thực chung cho cả Sơ đồ 3a và 3b:** Mọi request `POST /products` và `POST /products/{id}/deactivate` đều đã đi qua lớp bảo vệ phía máy chủ của `SecurityConfig` và `@PreAuthorize("hasRole('MANAGER')")` (`FR-02`, `BR-09`, `NFR-03`). Người dùng vai trò `STAFF` hoặc `CUSTOMER` bị chặn ngay với HTTP `403 Forbidden` trước khi vào `ProductController` *(luồng chặn quyền chi tiết được mô hình hóa ở `T06`)*.

### 4.1. Sơ đồ 3a — Tạo mới sản phẩm (`UC-PRD-01`: Luồng chính, `AF-4`, `EF-2`..`EF-4`)

<a id="t04-03"></a>

![Tạo sản phẩm và khởi tạo tồn kho](images/t04_03.png)

[Xem PNG gốc](images/t04_03.png) · [Phóng to bản SVG](images/t04_03.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title Sequence Diagram 3a - Create Product (UC-PRD-01)

skinparam shadowing false
skinparam responseMessageBelowArrow true

actor StoreManager
participant ":ProductController" as Ctrl
participant ":ProductService" as Svc
participant ":BonsaiCatalog" as Cat
participant ":UniqueInventory" as Inv
participant ":BusinessTime" as Time

StoreManager -> Ctrl : POST /products (ProductCreateRequest)
activate Ctrl
Ctrl -> Svc : createProduct(request)
activate Svc

Svc -> Svc : normalizeCode(request.productCode)
activate Svc
deactivate Svc

Svc -> Cat : existsByProductCode(normalizedCode)
activate Cat
Cat --> Svc : exists
deactivate Cat

alt exists == true
    Svc --> Ctrl : throw DuplicateProductCodeException
    Ctrl --> StoreManager : 400 form view (duplicate code error)
else exists == false
    Svc -> Svc : validatePriceAndAttributes(request)
    activate Svc
    deactivate Svc

    opt category == FERTILIZER or (category == SOIL and expiryDate != null)
        Svc -> Time : getTime()
        activate Time
        Time --> Svc : now (UTC+7 Asia/Ho_Chi_Minh)
        deactivate Time
        Svc -> Svc : today = now.toLocalDate()
        activate Svc
        deactivate Svc
    end

    alt price <= 0 or missing fields or GENERAL mixed with specific PlantType
        Svc --> Ctrl : throw InvalidProductException
        Ctrl --> StoreManager : 400 form view (field validation errors)
    else category == FERTILIZER and (expiryDate == null or expiryDate < today)
        Svc --> Ctrl : throw InvalidExpiryDateException
        Ctrl --> StoreManager : 400 form view (mandatory expiry error)
    else category == SOIL and expiryDate != null and expiryDate < today
        Svc --> Ctrl : throw InvalidExpiryDateException
        Ctrl --> StoreManager : 400 form view (expired soil error)
    else all validation rules satisfied
        opt category in {WATERING_CAN, PRUNING_TOOL}
            Svc -> Svc : request.expiryDate = null
            activate Svc
            deactivate Svc
        end

        Svc -> Cat : save(new BonsaiProduct)
        activate Cat
        Cat --> Svc : savedProduct
        deactivate Cat

        Svc -> Inv : save(new UniqueInventoryItem(savedProduct, Quantity.of(0)))
        activate Inv
        Inv --> Svc : savedInventoryItem
        deactivate Inv

        Svc --> Ctrl : ProductDetailView (ACTIVE, stock = 0)
        Ctrl --> StoreManager : 302 redirect /products (success message)
    end
end

deactivate Svc
deactivate Ctrl
@enduml
```

</details>

**Diễn giải luồng thực thi Sơ đồ 3a:**
- **Chuẩn hóa & kiểm tra trùng mã (`BR-PRD-01`, `EF-2`):** `ProductService` thực hiện `trim().toUpperCase()` trên `productCode`, sau đó gọi truy vấn mở rộng `existsByProductCode(normalizedCode)` trên `BonsaiCatalog` *(so sánh cả sản phẩm `ACTIVE` lẫn `INACTIVE`)*. Nếu trùng, ném `DuplicateProductCodeException` và giữ nguyên dữ liệu form để Quản lý chỉnh sửa.
- **Kiểm tra giá & thuộc tính đặc thù (`BR-PRD-02`, `BR-PRD-03`, `EF-3`):** Đảm bảo `price` là số nguyên dương `> 0 VND`, đủ `name`, `category`, `saleUnit`, `packagingSpec`, tối thiểu `01` `PlantType` và `01` `CarePurpose`.
- **Quy tắc hạn sử dụng theo nhóm hàng (`D3`, `BR-PRD-05`..`BR-PRD-07`, `AF-4`, `EF-4`):**
  - Với **`FERTILIZER`**: bắt buộc gọi `BusinessTime.getTime()` theo múi giờ **`UTC+7` (`Asia/Ho_Chi_Minh`)**; từ chối nếu thiếu `expiryDate` hoặc `expiryDate < today`.
  - Với **`SOIL`**: `expiryDate` **tùy chọn**; nếu có nhập thì kiểm tra `expiryDate >= today` như `FERTILIZER`, nếu bỏ trống (`null`) thì xem là `NOT_APPLICABLE` (giá thể vô cơ như Akadama).
  - Với `WATERING_CAN` / `PRUNING_TOOL`: gán bắt buộc `expiryDate = null` (hiển thị `"Không áp dụng"`, tuyệt đối không gán ngày giả).
- **Tính nguyên tử (`@Transactional`):** Cả hai lời gọi `BonsaiCatalog.save(product)` và `UniqueInventory.save(new UniqueInventoryItem(savedProduct, Quantity.of(0)))` nằm trong cùng một transaction; nếu khởi tạo tồn kho bằng `0` thất bại thì thao tác tạo sản phẩm cũng rollback để không tồn tại sản phẩm thiếu bản ghi kho.
- **Luồng cập nhật & mở bán lại (`AF-1`, `AF-3`, `D4`):** Cập nhật khóa bất biến `productCode`, và khi đã có `stock > 0` hoặc phát sinh `StockReceipt`/`BonsaiOrder` thì **khóa thêm 04 trường `expiryDate`, `category`, `saleUnit`, `packagingSpec`**; mở bán lại (`INACTIVE -> ACTIVE`) bắt buộc kiểm tra `expiryDate >= today` nếu `expiryDate != null`.

### 4.2. Sơ đồ 3b — Ngừng kinh doanh sản phẩm (`UC-PRD-01`: `AF-2`, `EF-5`)

<a id="t04-04"></a>

![Ngừng kinh doanh sản phẩm](images/t04_04.png)

[Xem PNG gốc](images/t04_04.png) · [Phóng to bản SVG](images/t04_04.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title Sequence Diagram 3b - Discontinue Product (UC-PRD-01)

skinparam shadowing false
skinparam responseMessageBelowArrow true

actor StoreManager
participant ":ProductController" as Ctrl
participant ":ProductService" as Svc
participant ":BonsaiCatalog" as Cat
participant ":UniqueInventory" as Inv

StoreManager -> Ctrl : POST /products/{id}/deactivate
activate Ctrl
Ctrl -> Svc : discontinueProduct(id)
activate Svc

Svc -> Cat : findById(id)
activate Cat
Cat --> Svc : Optional<BonsaiProduct>
deactivate Cat

alt product not found
    Svc --> Ctrl : throw ProductNotFoundException
    Ctrl --> StoreManager : 404 Not Found (product missing)
else product.businessStatus == INACTIVE
    Svc --> Ctrl : throw ProductAlreadyInactiveException
    Ctrl --> StoreManager : 409 conflict view (already discontinued)
else product.businessStatus == ACTIVE
    Svc -> Svc : product.discontinue() (ACTIVE -> INACTIVE)
    activate Svc
    deactivate Svc

    Svc -> Cat : save(product)
    activate Cat
    Cat --> Svc : savedProduct
    deactivate Cat

    Svc -> Inv : findByProduct(savedProduct)
    activate Inv
    Inv --> Svc : Optional<UniqueInventoryItem> (stock preserved)
    deactivate Inv

    Svc --> Ctrl : ProductDetailView (INACTIVE, stock preserved)
    Ctrl --> StoreManager : 302 redirect /products (discontinued notice)
end

deactivate Svc
deactivate Ctrl
@enduml
```

</details>

**Diễn giải luồng thực thi Sơ đồ 3b:**
- **Xóa mềm thay cho xóa cứng (`FR-04`, `BR-PRD-04`, `D12`):** `ProductService` tuyệt đối **không** gọi lệnh xóa vật lý khỏi `BonsaiCatalog`. Phương thức miền `product.discontinue()` chuyển `businessStatus` từ `ACTIVE` sang `INACTIVE` rồi lưu lại qua `BonsaiCatalog.save(product)` *(thiết kế tinh gọn `D12`: không lưu cột thời gian ngừng bán, bỏ lời gọi `BusinessTime` không dùng tới)*.
- **Bảo toàn dữ liệu lịch sử & tồn kho:** Bản ghi `BonsaiProduct`, toàn bộ `StockReceipt` trước đó và các `OrderLine`/`OrderItemSnapshot` trong đơn hàng cũ giữ nguyên vẹn (`BR-08`). Lời gọi `UniqueInventory.findByProduct(savedProduct)` chỉ đọc nhằm trả lại số lượng tồn hiện còn để Quản lý theo dõi kiểm kê, không trừ hay đặt lại về `0`.
- **Chặn bán mới (`BR-02`):** Sau khi commit, sản phẩm ngay lập tức bị loại khỏi kết quả tìm kiếm/lọc của `STAFF` hoặc `CUSTOMER` (`/catalog`), đồng thời bị lớp 2 (`CartService`) và lớp 3 (`SalesService`) chặn đưa vào giỏ hàng hoặc hoàn tất thanh toán.
- **Xử lý ngoại lệ (`EF-5`):** Trường hợp mã sản phẩm không tồn tại trả `404 Not Found`; trường hợp Quản lý mở hai tab hoặc bấm lặp cho sản phẩm đã `INACTIVE` thì ném `ProductAlreadyInactiveException` và thông báo rõ trạng thái hiện tại.

---

## 5. Sơ đồ 4 — Sequence Diagram: Xem, Tìm kiếm & Lọc sản phẩm (`UC-PRD-02` / `EX-04`)

### 5.1. Biểu diễn PlantUML

<a id="t04-05"></a>

![Tìm kiếm và lọc sản phẩm trong danh mục](images/t04_05.png)

[Xem PNG gốc](images/t04_05.png) · [Phóng to bản SVG](images/t04_05.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title Sequence Diagram 4 - Browse, Search & Filter Products (UC-PRD-02 / EX-04)

skinparam shadowing false
skinparam responseMessageBelowArrow true

actor "Customer or Sales Staff" as Shopper
participant ":ProductController" as Ctrl
participant ":ProductService" as Svc
participant ":BonsaiCatalog" as Cat
participant ":UniqueInventory" as Inv
participant ":BusinessTime" as Time

Shopper -> Ctrl : GET /catalog?keyword&category&plantType&carePurpose
activate Ctrl
Ctrl -> Svc : searchActiveCatalog(criteria)
activate Svc

Svc -> Svc : normalizeAndValidateCriteria(criteria)
activate Svc
deactivate Svc

alt invalid category, plantType or carePurpose parameter
    Svc --> Ctrl : throw InvalidFilterCriteriaException
    Ctrl --> Shopper : 400 Bad Request (invalid filter message)
else valid search and filter parameters
    Svc -> Cat : findByBusinessStatus(ProductStatus.ACTIVE)
    activate Cat
    Cat --> Svc : activeProducts
    deactivate Cat

    Svc -> Svc : filterByKeywordAndAttributes(activeProducts, keyword, category, plantType, carePurpose)
    activate Svc
    deactivate Svc

    alt filteredProducts is empty
        Svc --> Ctrl : CatalogSearchResult (emptyList, preservedCriteria)
        Ctrl --> Shopper : 200 OK (empty notice, criteria preserved)
    else filteredProducts not empty
        Svc -> Time : getTime()
        activate Time
        Time --> Svc : now (UTC+7 Asia/Ho_Chi_Minh)
        deactivate Time

        Svc -> Svc : today = now.toLocalDate()
        activate Svc
        deactivate Svc

        loop for each product in filteredProducts
            Svc -> Inv : findByProduct(product)
            activate Inv
            Inv --> Svc : Optional<UniqueInventoryItem> (read-only)
            deactivate Inv

            Svc -> Svc : status = product.getExpiryStatus(today)
            activate Svc
            deactivate Svc
        end

        Svc --> Ctrl : CatalogSearchResult (productViews, preservedCriteria)
        Ctrl --> Shopper : 200 OK (catalog list with stock & expiry badges)
    end
end

deactivate Svc
deactivate Ctrl
@enduml
```

</details>

### 5.2. Diễn giải nghiệp vụ Sơ đồ 4

- **Phạm vi dữ liệu cưỡng chế theo vai trò phía máy chủ (`EX04-BR04`, `BR-09`):** `ProductController` tại route `/catalog` (yêu cầu `ROLE_STAFF` hoặc `ROLE_CUSTOMER`) gọi `searchActiveCatalog(criteria)`. `ProductService` **bỏ qua mọi tham số `status` do client tự truyền** và luôn gọi `findByBusinessStatus(ProductStatus.ACTIVE)` để bảo đảm sản phẩm `INACTIVE` không bao giờ lộ ra trên màn hình bán hàng (`BR-02` lớp 1). Đối với `MANAGER` tra cứu tại `/products` (`AF-4` của `UC-PRD-02`), phương thức quản trị riêng cho phép xem cả `ACTIVE` lẫn `INACTIVE` kèm bộ lọc phụ `ProductCategory` và `ProductStatus`.
- **Logic tìm kiếm & lọc kết hợp (`EX04-BR01`, `EX04-BR02`, `EX04-BR05`, `D6`):** Trong bước `filterByKeywordAndAttributes(...)`, hệ thống kết hợp các tiêu chí dropdown đơn đang chọn theo **phép giao (`AND`)**:
  - `keyword` (sau `trim()`): đối khớp chuỗi con không phân biệt hoa/thường trên `productCode` hoặc `name`.
  - `category`: khớp đúng `ProductCategory` (áp dụng trên **cả `/catalog` và `/products`**).
  - `plantType`: khớp khi tập `suitablePlantTypes` chứa đúng loại cây được chọn **HOẶC** chứa **`PlantType.GENERAL`** (`"Dùng chung"`, loại trừ lẫn nhau khi khai báo sản phẩm).
  - `carePurpose`: khớp khi tập `carePurposes` chứa đúng mục đích chăm sóc được chọn.
  - Truy cập trực tiếp `GET /catalog/{id}` của sản phẩm `INACTIVE` bởi `STAFF` hoặc `CUSTOMER` trả **`404 Not Found`** (`D6`).
- **Xử lý tham số lỗi & trạng thái rỗng (`EF-1`, `EF-4`, `EX04-BR03`):** Tham số URL sai enum trả `400 Bad Request` kèm thông báo an toàn (không gây `500`). Khi danh sách khớp rỗng, hệ thống trả về thông báo rõ ràng nhưng **giữ nguyên `preservedCriteria`** (từ khóa, nhóm hàng, loại cây, mục đích đã chọn) để người dùng tự nới lỏng hoặc bấm Đặt lại.
- **Đọc tồn kho & tính động hạn sử dụng (`FR-05`, `BR-PRD-07`, `BR-PRD-08`, `D13`, `D15`):** Số lượng tồn kho chỉ đọc từ `UniqueInventory`. Tình trạng hạn sử dụng `getExpiryStatus(today)` tính động theo ngày **`UTC+7` (`Asia/Ho_Chi_Minh`)** (`VALID`, `EXPIRED` hoặc `NOT_APPLICABLE`); đối với `CUSTOMER`, sản phẩm `EXPIRED` hoặc `stockQuantity == 0` bị gắn nhãn cảnh báo và khóa nút thêm vào giỏ (`EF-3`). Đối với `STAFF`, toàn bộ màn hình `/catalog` ở chế độ chỉ đọc để tư vấn khách (ẩn nút Thêm vào giỏ — `D15`).

---

## 6. Phân định trách nhiệm thiết kế với Salespoint `Catalog` (Mục 9)

### 6.1. Bảng ranh giới Salespoint Framework 11.0.0 `Catalog` vs Phần nhóm mở rộng

Các API dưới đây của gói `org.salespointframework.catalog` thuộc **Salespoint Framework 11.0.0** (chỉ giữ đúng các API đã xác minh). Các phương thức truy vấn đặc thù của BonsaiCare được tách bạch rõ ở cột phần mở rộng:

| Thành phần | Thuộc Salespoint `Catalog` 11.0.0 *(Tái sử dụng)* | Thuộc BonsaiCare *(Nhóm tự thiết kế / mở rộng)* | Lý do phân định & Quy tắc liên quan |
| :--- | :--- | :--- | :--- |
| **Thực thể sản phẩm** | **`Product`**:<br>- `getId()` *(sinh `Product.ProductIdentifier`)*<br>- `getName()`, `setName(String)`<br>- `getPrice()`, `setPrice(MonetaryAmount)`<br>- `getCategories()`, `addCategory(String)`, `removeCategory(String)`<br>- `createQuantity(long)` | **`BonsaiProduct extends Product`**:<br>- `productCode` (`String`, duy nhất, chuẩn hóa, bất biến)<br>- `category` (`ProductCategory`) — đồng bộ thêm vào `Product.addCategory(category.name())` để tận dụng tìm theo danh mục nền<br>- `saleUnit` (`SaleUnit`)<br>- `packagingSpec` (`String`, 2–100 ký tự)<br>- `suitablePlantTypes` (`Set<PlantType>`, có `GENERAL`)<br>- `carePurposes` (`Set<CarePurpose>`)<br>- `expiryDate` (`LocalDate`, nullable)<br>- `description` (`String`, tối đa 500 ký tự)<br>- `businessStatus` (`ProductStatus`: `ACTIVE`/`INACTIVE`)<br>- Phương thức miền: `discontinue()`, `reactivate(LocalDate)`, `getExpiryStatus(LocalDate)`, `isExpiredOn(LocalDate)`, `isSellableOn(LocalDate)` | Kế thừa trực tiếp `Product` giúp `BonsaiProduct` dùng ngay với `Cart`, `OrderLine`, `UniqueInventoryItem` và JavaMoney (`MonetaryAmount`) mà không phải viết lớp chuyển đổi. Nhóm chỉ bổ sung các thuộc tính đặc thù của ngành chăm sóc cây cảnh (Đề tài 25) và xóa mềm (`BR-PRD-01`..`BR-PRD-08`). |
| **Kho lưu trữ danh mục** | **`Catalog<T>`** *(mở rộng Spring Data `Repository`)*:<br>- `save(T)`<br>- `findById(ProductIdentifier)`<br>- `findAll()`<br>- `findByCategory(String)`<br>- `findByName(String)` | **`BonsaiCatalog extends Catalog<BonsaiProduct>`** *(custom derived/JPQL queries)*:<br>- `existsByProductCode(String)` *(cả `ACTIVE` & `INACTIVE`)*<br>- `findByProductCode(String)`<br>- `findByBusinessStatus(ProductStatus)` | Tái sử dụng 100% hạ tầng CRUD, định danh và tìm theo tên/danh mục của `Catalog<T>`; chỉ khai báo thêm truy vấn theo mã sản phẩm nghiệp vụ và trạng thái kinh doanh để phục vụ `BR-PRD-01`, `EX04-BR04` và tìm kiếm kết hợp. |
| **Tầng nghiệp vụ (`Service`)** | Không có sẵn logic nghiệp vụ đặc thù ngành cây cảnh hay kiểm tra hạn dùng **`UTC+7` (`Asia/Ho_Chi_Minh`)**. | **`ProductService`**:<br>- Chuẩn hóa & kiểm tra trùng `productCode`<br>- Validate giá nguyên dương `VND`, đủ thuộc tính (`GENERAL` độc lập), quy tắc `expiryDate` (`FERTILIZER` bắt buộc, `SOIL` tùy chọn, dụng cụ bền `null` — `D3`)<br>- Khóa bất biến `expiryDate`, `category`, `saleUnit`, `packagingSpec` khi đã có `stock > 0` hoặc giao dịch (`D4`)<br>- Điều phối `@Transactional` tạo `BonsaiProduct` + khởi tạo `UniqueInventoryItem(product, Quantity.of(0))`<br>- Cưỡng chế `ACTIVE`-only cho `STAFF` hoặc `CUSTOMER` (`searchActiveCatalog`; `404` khi `INACTIVE`) vs toàn bộ trạng thái cho `MANAGER`<br>- Lọc `AND` (`EX-04`: `category` + `plantType` + `carePurpose`) hỗ trợ `PlantType.GENERAL` | Tách biệt hoàn toàn nghiệp vụ khỏi Controller (`NFR-05`), đảm bảo `BusinessTime` (`UTC+7` / `Asia/Ho_Chi_Minh`) và tính nhất quán `Catalog` – `Inventory`. |
| **Tầng điều khiển Web (`Controller`)** | Không cung cấp controller MVC quản lý sản phẩm. | **`ProductController`**:<br>- Tuyến quản trị `/products/**` (`MANAGER`: thêm, sửa, ngừng bán, mở bán lại, tìm/lọc quản lý)<br>- Tuyến bán hàng `/catalog/**` (`STAFF` hoặc `CUSTOMER`: xem, tìm, lọc sản phẩm `ACTIVE`)<br>- Kiểm tra `@Valid`, gắn thông báo lỗi tiếng Việt (`NFR-01`), giữ nguyên tiêu chí lọc (`EX04-BR03`), không chứa nghiệp vụ tính tiền/tồn kho | Đóng vai trò biên HTTP/MVC mỏng, phối hợp `SecurityConfig`/`@PreAuthorize` (`BR-09`) và Thymeleaf views. |

### 6.2. Lý do không xây dựng lại mô-đun `Catalog`

1. **Tuân thủ yêu cầu đồ án (Mục 9 & tiêu chí 20 điểm Salespoint Mục 15):** Salespoint 11.0.0 đã giải quyết trọn vẹn định danh `Product.ProductIdentifier`, lưu trữ JPA (`Catalog<T>`), gắn danh mục nền (`addCategory`/`findByCategory`), định giá tiền tệ `MonetaryAmount` (tránh sai số `float`/`double` theo `A-04`) và liên kết chuẩn với `UniqueInventory` / `Cart` / `Orders`.
2. **Tránh trùng lặp & lỗi tích hợp:** Nếu tự xây dựng một bảng sản phẩm độc lập không kế thừa `Product`, nhóm sẽ phải tự viết lại toàn bộ cơ chế giỏ hàng, `OrderLine`, kiểm tra tồn kho `InventoryManagement.verifyAndUpdate(Order)` và quy đổi đơn vị `Quantity`/`Metric`.
3. **Khả năng mở rộng linh hoạt (Câu hỏi 14 Mục 18):** Khi cửa hàng cần thêm một nhóm sản phẩm mới có thuộc tính riêng (ví dụ *chậu gốm* với thuộc tính chất liệu/kích thước), nhóm chỉ cần mở rộng giá trị `ProductCategory` hoặc phân lớp con từ `BonsaiProduct` mà không phá vỡ hợp đồng API của `Catalog<T>`, `UniqueInventory` hay `Orders`.

### 6.3. Cách `BonsaiProduct` lưu trữ thuộc tính đặc thù & tương tác liên phân hệ

| Thuộc tính trên `BonsaiProduct` | Chiến lược ánh xạ / lưu trữ dự kiến (`T07`) | Quy tắc đảm bảo toàn vẹn |
| :--- | :--- | :--- |
| `productCode` | Cột `UNIQUE`, `NOT NULL`, độ dài `3–30` ký tự | Chuẩn hóa `trim().toUpperCase()`, không cho sửa sau khi tạo (`BR-PRD-01`). |
| `packagingSpec` | Cột `NOT NULL`, độ dài `2–100` ký tự | Mô tả đúng định lượng `01` đơn vị bán (`A-02`, `A-03`); được sao chép vào `OrderItemSnapshot`. |
| `suitablePlantTypes` | `@ElementCollection` bảng phụ (`Set<PlantType>`, `@Enumerated(STRING)`) | Bắt buộc tối thiểu `01` phần tử; chứa `PlantType.GENERAL` thì khớp mọi lựa chọn lọc loại cây (`EX04-BR02`). |
| `carePurposes` | `@ElementCollection` bảng phụ (`Set<CarePurpose>`, `@Enumerated(STRING)`) | Bắt buộc tối thiểu `01` phần tử; lọc `AND` với loại cây và từ khóa (`EX04-BR01`, `EX04-BR05`). |
| `expiryDate` | Cột `LocalDate` **cho phép `NULL`** | Bắt buộc khác `NULL` và `>= today` (`UTC+7`, `Asia/Ho_Chi_Minh`) khi mở bán `FERTILIZER`; **tùy chọn** với `SOIL` (nếu nhập thì kiểm tra hạn, `null` = `"Không áp dụng"` cho giá thể vô cơ); bắt buộc `NULL` cho `WATERING_CAN`/`PRUNING_TOOL` (`D3`, `BR-PRD-05`..`BR-PRD-08`). |
| `businessStatus` | Cột `@Enumerated(STRING)` (`ProductStatus`), mặc định `ACTIVE` | Cấm xóa cứng (`BR-PRD-04`); ngừng bán chỉ gọi `discontinue()`, giữ nguyên lịch sử đơn (`BR-08`) và tồn kho. |

**Tương tác với các phân hệ khác:**
- **Với `Inventory` (`T02`/`T05`):** `ProductService.createProduct` chỉ khởi tạo bản ghi `UniqueInventoryItem` bằng `0`; `ProductController` không có form sửa tồn kho. Mọi thao tác cộng tồn qua `StockReceipt` (`InventoryService`) và trừ tồn qua `SalesService`/`InventoryManagement.verifyAndUpdate`.
- **Với `Orders` (`T02`/`T05`) & Tra cứu đơn (`T03`/`T06`):** `BonsaiOrder` lưu `OrderItemSnapshot` độc lập với dữ liệu hiện tại của `BonsaiProduct`; màn hình `FR-12` chỉ đối chiếu *chỉ đọc* `businessStatus` để hiển thị nhãn *"Đã ngừng kinh doanh"* mà không bao giờ ghi đè tên/giá lúc bán.
- **Kết quả đồng bộ sau `/grill-me` (20/12/2026):** Đã chốt `SOIL` tùy chọn hạn dùng (`D3`), khóa bất biến 4 trường khi có tồn/giao dịch (`D4`), thêm lọc `ProductCategory` trên `/catalog` & trả `404` cho `INACTIVE` (`D6`), `OrderThresholdPolicy` lưu DB (`D8`), bỏ `discontinuedAt` (`D12`), múi giờ **`UTC+7` (`Asia/Ho_Chi_Minh`)** & định dạng **`dd/MM/yyyy HH:mm:ss`** (`D13`).

---

## 7. Bảng kiểm tra Tiêu chí chấp nhận (`T04` — theo `ke_hoach_giai_doan_dau.md`)

| STT | Tiêu chí chấp nhận trong Kế hoạch `T04` | Vị trí đáp ứng trong tài liệu | Trạng thái |
| :---: | :--- | :--- | :---: |
| 1 | Toàn bộ sơ đồ (Use Case, Analysis Class, Sequence Sản phẩm `3a`/`3b`, Sequence Tìm kiếm & Lọc `4`) vẽ bằng **PlantUML**, 100% tiếng Anh ASCII, không có `note`, biên dịch `-checkonly` sạch không lỗi cú pháp | Mục 2.1, Mục 3.1, Mục 4.1, Mục 4.2, Mục 5.1 *(đã kiểm chứng bằng `plantuml.jar -checkonly -charset UTF-8`)* | Đạt |
| 2 | Use Case Diagram khớp 100% đặc tả `T01`–`T03` (bao phủ `FR-01`..`FR-12`, `EX-04`, `EX-05a`/`EX-05b`), đúng hướng `<<include>>`/`<<extend>>`, thể hiện đủ ba tác nhân và không cho quản lý mặc định kế thừa quyền nhân viên | Mục 2.1, Mục 2.2 (bảng ánh xạ 1-1) & Mục 2.3 | Đạt |
| 3 | Sơ đồ lớp phân tích thể hiện các lớp miền, bản số, quan hệ hợp thành và các vai trò tính giá của `EX-05`. Phần giải thích đối chiếu Decorator, Factory, Template Method và các đối tượng giá trị với T05 và T07. | Mục 3.1–3.3 | Đạt |
| 4 | Sequence Diagrams `UC-PRD-01` (`3a` tạo mới, `3b` ngừng kinh doanh) & `UC-PRD-02`/`EX-04` (`4` tìm kiếm & lọc) đúng bộ lifeline chuẩn, cân bằng `activate`/`deactivate`, đầy đủ nhánh `alt`/`opt`/`loop` | Mục 4.1, Mục 4.2 & Mục 5.1 | Đạt |
| 5 | Phân định rõ ranh giới trách nhiệm giữa Salespoint 11.0.0 `Catalog` (`Product`, `Catalog<T>`) và phần mở rộng của BonsaiCare (`BonsaiProduct`, `BonsaiCatalog`, `ProductService`, `ProductController`), không xây dựng lại chức năng nền tảng | Mục 6.1, Mục 6.2 & Mục 6.3 | Đạt |
