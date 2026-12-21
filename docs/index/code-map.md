<!-- Tự sinh bởi docs/index/docs-index.mjs — không sửa tay. Chạy `node docs/index/docs-index.mjs build` sau khi cập nhật tài liệu. -->
# Bản đồ kỹ thuật phục vụ cài đặt (`code-map.md`)

Ánh xạ trực tiếp: **13 bảng SQL · 06 Controller/HTTP routes · Phân hệ & Design Patterns · 30 sơ đồ UML · 31 thư mục UI**. Quay lại [INDEX.md](INDEX.md).

## 1. 13 Bảng Cơ sở dữ liệu (`database.sql` ↔ `SDD §3.2`)

| # | Bảng | `database.sql` | `SDD §3.2` |
| :-: | :--- | :--- | :--- |
| 1 | `USER_ACCOUNT` | [DDL:L39-53](../../database.sql#L39) | [SDD:L274-285](../../docs/SDD_BonsaiCare.md#L274) |
| 2 | `ACCOUNT_ROLE` | [DDL:L56-66](../../database.sql#L56) | [SDD:L286-292](../../docs/SDD_BonsaiCare.md#L286) |
| 3 | `PRODUCT` | [DDL:L69-94](../../database.sql#L69) | [SDD:L293-307](../../docs/SDD_BonsaiCare.md#L293) |
| 4 | `PRODUCT_PLANT_TYPE` | [DDL:L97-115](../../database.sql#L97) | [SDD:L308-314](../../docs/SDD_BonsaiCare.md#L308) |
| 5 | `PRODUCT_CARE_PURPOSE` | [DDL:L118-135](../../database.sql#L118) | [SDD:L315-321](../../docs/SDD_BonsaiCare.md#L315) |
| 6 | `UNIQUE_INVENTORY_ITEM` | [DDL:L138-150](../../database.sql#L138) | [SDD:L322-329](../../docs/SDD_BonsaiCare.md#L322) |
| 7 | `STOCK_RECEIPT` | [DDL:L153-175](../../database.sql#L153) | [SDD:L330-345](../../docs/SDD_BonsaiCare.md#L330) |
| 8 | `ORDERS` | [DDL:L178-222](../../database.sql#L178) | [SDD:L346-369](../../docs/SDD_BonsaiCare.md#L346) |
| 9 | `ORDER_LINE` | [DDL:L225-240](../../database.sql#L225) | [SDD:L370-380](../../docs/SDD_BonsaiCare.md#L370) |
| 10 | `ORDER_ITEM_SNAPSHOT` | [DDL:L243-262](../../database.sql#L243) | [SDD:L381-394](../../docs/SDD_BonsaiCare.md#L381) |
| 11 | `CHARGE_LINE` | [DDL:L265-276](../../database.sql#L265) | [SDD:L395-403](../../docs/SDD_BonsaiCare.md#L395) |
| 12 | `VOUCHER` | [DDL:L279-304](../../database.sql#L279) | [SDD:L404-418](../../docs/SDD_BonsaiCare.md#L404) |
| 13 | `ORDER_THRESHOLD_POLICY` | [DDL:L307-320](../../database.sql#L307) | [SDD:L419-429](../../docs/SDD_BonsaiCare.md#L419) |

## 2. 06 Controller & Tuyến HTTP MVC (`SDD §5.1`)

| Controller | `SDD §5.1` | Tuyến chính | Template |
| :--- | :--- | :--- | :--- |
| `AuthController` | [SDD:L696-707](../../docs/SDD_BonsaiCare.md#L696) | `GET /`, `GET /login`, `POST /login`, `POST /logout`, `GET /register`, `POST /register`, `ANY /h2-console/**` | `index`, `auth/login`, `auth/register` |
| `ProductController` | [SDD:L708-722](../../docs/SDD_BonsaiCare.md#L708) | `GET /catalog`, `GET /catalog/{id}`, `GET /products`, `GET /products/{id}`, `GET /products/new`, `POST /products`, `GET /products/{id}/edit`, `POST /products/{id}`, `POST /products/{id}/deactivate`, `POST /products/{id}/activate` | `catalog/{list,detail,manage,form}` |
| `InventoryController` | [SDD:L723-731](../../docs/SDD_BonsaiCare.md#L723) | `GET /inventory`, `GET /inventory/restock`, `POST /inventory/restock`, `GET /inventory/receipts` | `inventory/{list,restock,receipts}` |
| `CartController` | [SDD:L732-744](../../docs/SDD_BonsaiCare.md#L732) | `GET /cart`, `POST /cart/items`, `POST /cart/items/{id}`, `POST /cart/items/{id}/remove`, `POST /cart/clear`, `POST /cart/voucher`, `POST /cart/voucher/remove`, `POST /sales/checkout` | `cart/index` (gộp `/sales/checkout`) |
| `VoucherController` | [SDD:L745-756](../../docs/SDD_BonsaiCare.md#L745) | `GET /vouchers`, `GET /vouchers/new`, `POST /vouchers`, `GET /vouchers/{id}/edit`, `POST /vouchers/{id}`, `POST /vouchers/{id}/toggle`, `POST /vouchers/threshold` | `voucher/{list,form}` (gộp threshold) |
| `OrderController` | [SDD:L757-763](../../docs/SDD_BonsaiCare.md#L757) | `GET /orders`, `GET /orders/{orderId}` | `order/{list,detail}` |

> **Form DTO cốt lõi:** [SDD:L764-773](../../docs/SDD_BonsaiCare.md#L764) · **Bảo mật:** [SDD §6.1:L815-825](../../docs/SDD_BonsaiCare.md#L815) · **Xử lý lỗi & Log:** [SDD §6.3:L833-865](../../docs/SDD_BonsaiCare.md#L833) · **State Machine:** [SDD §4.4:L660-689](../../docs/SDD_BonsaiCare.md#L660).

## 3. Phân hệ & Mẫu thiết kế (`SDD §2.4`, `§4.2`)

| Chủ đề | Tham chiếu chính | Tham chiếu bổ sung |
| :--- | :--- | :--- |
| 07 phân hệ, Salespoint vs nhóm, Slot-Hook-Interface | [SDD §2.4:L168-222](../../docs/SDD_BonsaiCare.md#L168) | [class.puml](../../docs/uml/architecture/class.puml), [T07](../../docs/uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#L1) |
| 4.2.1. Decorator Pattern — Xếp chồng Khuyến mãi & Tính tiền đ… | [SDD:L503-530](../../docs/SDD_BonsaiCare.md#L503) | [T05 §5:L447-490](../../docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#L447) |
| 4.2.2. Template Method Pattern — Chuẩn hóa khung áp dụng Giảm… | [SDD:L531-538](../../docs/SDD_BonsaiCare.md#L531) | — |
| 4.2.3. Simple Factory Pattern — Đóng gói lắp ráp Chuỗi tính g… | [SDD:L539-547](../../docs/SDD_BonsaiCare.md#L539) | — |
| 4.2.4. Strategy Pattern — 05 Phương thức Thanh toán Mô phỏng… | [SDD:L548-580](../../docs/SDD_BonsaiCare.md#L548) | [T05 §6.1:L668-691](../../docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#L668) |
| 4.2.5. Các mẫu thiết kế Kiến trúc, Dữ liệu & Tích hợp Framewo… | [SDD:L581-591](../../docs/SDD_BonsaiCare.md#L581) | — |
| 4.2.6. Nguyên tắc không lạm dụng Mẫu thiết kế (Anti-Over-Engi… | [SDD:L592-599](../../docs/SDD_BonsaiCare.md#L592) | — |

## 4. 30 Sơ đồ UML (14 tệp `.puml` độc lập + 16 sơ đồ `T04`–`T07`)

### 4.1. Sơ đồ `.puml` độc lập (`architecture/`, `entity`, `srs/`)

| Tệp | Nhóm | Dòng | Tiêu đề |
| :--- | :---: | :-: | :--- |
| [class.puml](../../docs/uml/architecture/class.puml) | architecture | 407 | BonsaiCare / Design class diagram |
| [context.puml](../../docs/uml/architecture/context.puml) | architecture | 39 | BonsaiCare / System context |
| [deployment.puml](../../docs/uml/architecture/deployment.puml) | architecture | 45 | BonsaiCare / Deployment |
| [erd.puml](../../docs/uml/architecture/erd.puml) | architecture | 177 | BonsaiCare / Logical entity-relationship diagram |
| [subsystem.puml](../../docs/uml/architecture/subsystem.puml) | architecture | 49 | BonsaiCare / Subsystem dependencies |
| [entity_class_diagram.puml](../../docs/uml/entity_class_diagram.puml) | entity | 319 | Entity Class Diagram - OOSD-BonsaiCare (Salespoint 11.0.0 & J… |
| [checkout.puml](../../docs/uml/srs/checkout.puml) | srs | 87 | checkout |
| [design.puml](../../docs/uml/srs/design.puml) | srs | 101 | design |
| [domain.puml](../../docs/uml/srs/domain.puml) | srs | 92 | domain |
| [order-state.puml](../../docs/uml/srs/order-state.puml) | srs | 32 | order-state |
| [pricing.puml](../../docs/uml/srs/pricing.puml) | srs | 58 | pricing |
| [requirements-class.puml](../../docs/uml/srs/requirements-class.puml) | srs | 123 | Requirements-Level Domain Class Diagram - BonsaiCare |
| [restock.puml](../../docs/uml/srs/restock.puml) | srs | 53 | restock |
| [use-case.puml](../../docs/uml/srs/use-case.puml) | srs | 62 | use-case |

### 4.2. 16 Sơ đồ nhúng trong `T04`–`T07`

| # | SRS | Tiêu đề | PlantUML (`T04`–`T07`) |
| :-: | :--- | :--- | :--- |
| 1 | [#fig-1](../../docs/SRS_BonsaiCare.md#L290) | System Use Case Diagram - BonsaiCare | [T04:L47-153](../../docs/uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#L47) |
| 2 | *(D02)* | Analysis Class Diagram - BonsaiCare Core Domain Model | [T04:L214-457](../../docs/uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#L214) |
| 3 | [#fig-3](../../docs/SRS_BonsaiCare.md#L465) | Sequence Diagram 3a - Create Product (UC-PRD-01) | [T04:L523-603](../../docs/uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#L523) |
| 4 | [#fig-4](../../docs/SRS_BonsaiCare.md#L473) | Sequence Diagram 3b - Discontinue Product (UC-PRD-01) | [T04:L628-679](../../docs/uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#L628) |
| 5 | [#fig-5](../../docs/SRS_BonsaiCare.md#L483) | Sequence Diagram 4 - Browse, Search & Filter Products (… | [T04:L704-772](../../docs/uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#L704) |
| 6 | [#fig-6](../../docs/SRS_BonsaiCare.md#L497) | BonsaiCare Order State Machine (Salespoint 11.0.0 Order… | [T05:L52-78](../../docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#L52) |
| 7 | [#fig-7](../../docs/SRS_BonsaiCare.md#L507) | Sales Checkout with Voucher and Payment Strategy (UC-SA… | [T05:L109-279](../../docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#L109) |
| 8 | [#fig-8](../../docs/SRS_BonsaiCare.md#L517) | BonsaiCare Decorator Pattern - Pricing & Voucher Pipeli… | [T05:L306-441](../../docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#L306) |
| 9 | [#fig-9](../../docs/SRS_BonsaiCare.md#L543) | BonsaiCare Strategy Pattern - Simulated Payment Pipeline | [T05:L504-664](../../docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#L504) |
| 10 | [#fig-10](../../docs/SRS_BonsaiCare.md#L570) | OOSD-BonsaiCare System Component Diagram (Target Archit… | [T06:L45-182](../../docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#L45) |
| 11 | [#fig-11](../../docs/SRS_BonsaiCare.md#L580) | UC-AUT-01a Authentication Flow (Login and Session Creat… | [T06:L215-281](../../docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#L215) |
| 12 | [#fig-12](../../docs/SRS_BonsaiCare.md#L588) | UC-AUT-01b Server-Side Authorization Enforcement (BR-09) | [T06:L298-348](../../docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#L298) |
| 13 | [#fig-13](../../docs/SRS_BonsaiCare.md#L596) | UC-AUT-02 Customer Account Registration Flow | [T06:L371-452](../../docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#L371) |
| 14 | [#fig-14](../../docs/SRS_BonsaiCare.md#L606) | UC-ORD-01 Role-Based Order History and Detail Lookup | [T06:L471-555](../../docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#L471) |
| 15 | [#fig-15](../../docs/SRS_BonsaiCare.md#L622) | Master Design Class Diagram - OOSD-BonsaiCare (Target A… | [T07:L48-788](../../docs/uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#L48) |
| 16 | [#fig-16](../../docs/SRS_BonsaiCare.md#L634) | Core Domain, Salespoint Integration, Decorator and Paym… | [T07:L807-1070](../../docs/uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#L807) |

## 5. 31 Thư mục Màn hình UI (`docs/design/00..30/`)

Ánh xạ tổng quan 11 section: [SDD §5.2:L774-812](../../docs/SDD_BonsaiCare.md#L774). Không đọc `desktop.js`/`anh.html`.

| Thư mục | PNG | Frames | Template Thymeleaf mục tiêu |
| :--- | :-: | :--- | :--- |
| `00-tai-lieu-thiet-ke` | 4 | 00.01, 00.02, 00.03, 00.04 | fragments/layout.html, static/css/style.css |
| `01-trang-chu` | 1 | 01.01 | index.html |
| `02-dang-nhap` | 6 | 01.02..01.09 | auth/login.html |
| `03-dang-ky` | 2 | 01.03, 01.05 | auth/register.html |
| `04-danh-muc-san-pham` | 3 | 02.01, 02.02, 02.03 | catalog/list.html |
| `05-chi-tiet-san-pham` | 2 | 02.04, 02.05 | catalog/detail.html |
| `06-gio-hang-khach-hang` | 12 | 02.06..03.11 | cart/index.html (CUSTOMER) |
| `07-danh-muc-tai-quay` | 2 | 04.01, 04.02 | catalog/list.html (STAFF) |
| `08-chi-tiet-san-pham-tai-quay` | 2 | 04.03, 04.04 | catalog/detail.html (STAFF) |
| `09-gio-hang-tai-quay` | 9 | 04.05..04.13 | cart/index.html (STAFF) |
| `10-don-hang-cua-toi` | 2 | 05.01, 05.02 | order/list.html (CUSTOMER) |
| `11-chi-tiet-don-khach-hang` | 7 | 05.05..05.16 | order/detail.html (CUSTOMER) |
| `12-don-hang-nhan-vien` | 2 | 05.03, 05.04 | order/list.html (STAFF) |
| `13-chi-tiet-don-tai-quay` | 5 | 05.07..05.15 | order/detail.html (STAFF) |
| `14-trang-chu-kiem-nhiem` | 1 | 06.01 | index.html (MANAGER+STAFF) |
| `15-quan-ly-san-pham` | 3 | 06.02, 06.03, 06.11 | catalog/manage.html |
| `16-chi-tiet-san-pham-quan-ly` | 4 | 06.04, 06.05, 06.06, 06.10 | catalog/detail.html (MANAGER) |
| `17-them-san-pham` | 2 | 06.07, 06.09 | catalog/form.html (new) |
| `18-chinh-sua-san-pham` | 1 | 06.08 | catalog/form.html (edit) |
| `19-ton-kho` | 3 | 07.01, 07.02, 07.03 | inventory/list.html |
| `20-nhap-hang` | 6 | 07.04..07.09 | inventory/restock.html |
| `21-lich-su-phieu-nhap` | 2 | 07.15, 07.16 | inventory/receipts.html |
| `22-chi-tiet-phieu-nhap` | 5 | 07.10..07.14 | inventory/receipts.html (detail) |
| `23-quan-ly-khuyen-mai` | 3 | 08.01, 08.02, 08.03 | voucher/list.html |
| `24-tao-voucher` | 2 | 08.04, 08.09 | voucher/form.html (new) |
| `25-chinh-sua-voucher` | 4 | 08.05, 08.06, 08.07, 08.08 | voucher/form.html (edit) |
| `26-don-hang-toan-cua-hang` | 2 | 09.01, 09.02 | order/list.html (MANAGER) |
| `27-chi-tiet-don-quan-ly` | 9 | 09.03..09.11 | order/detail.html (MANAGER) |
| `28-loi-403` | 1 | 10.01 | error/403.html |
| `29-loi-404` | 1 | 10.02 | error/404.html |
| `30-loi-500` | 1 | 10.03 | error/500.html |
