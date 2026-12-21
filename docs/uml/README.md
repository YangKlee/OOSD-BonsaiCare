# Sơ đồ UML của BonsaiCare

[Mục lục tài liệu](../README.md) · [SRS](../SRS_BonsaiCare.md#use-cases) dùng **16 hình**: riêng [Hình 2](../SRS_BonsaiCare.md#fig-2) dùng sơ đồ lớp mức yêu cầu tại `srs/requirements-class`, 15 hình còn lại dùng trực tiếp từ `T04`–`T07`; sơ đồ lớp phân tích `t04_02` trong `T04` được giữ nguyên để đưa vào tài liệu phân tích (`D02`). Chọn số hình để mở phần giải thích trong SRS hoặc chọn mã tài liệu để xem thiết kế và mã PlantUML. Bản SVG cho phép phóng to các sơ đồ nhiều lớp.

## Sơ đồ kiến trúc và thiết kế

[Xem cả 5 sơ đồ, chú giải và mã PlantUML](architecture/README.md) · [ERD](architecture/erd.svg) · [Context](architecture/context.svg) · [Class](architecture/class.svg) · [Deployment](architecture/deployment.svg) · [Sub-system](architecture/subsystem.svg)

## Sơ đồ phân tích và thiết kế

| Hình trong SRS | Thiết kế | Nội dung | Ảnh |
|---|---|---|---|
| [1](../SRS_BonsaiCare.md#fig-1) | [T04](T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-01) | Ca sử dụng của quản lý, nhân viên và khách hàng | [PNG](images/t04_01.png) · [SVG](images/t04_01.svg) |
| — (D02) | [T04](T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-02) | Mô hình lớp phân tích miền nghiệp vụ (giữ cho tài liệu phân tích D02; SRS Hình 2 dùng `srs/requirements-class`) | [PNG](images/t04_02.png) · [SVG](images/t04_02.svg) |
| [3](../SRS_BonsaiCare.md#fig-3) | [T04](T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-03) | Tạo sản phẩm và khởi tạo tồn kho | [PNG](images/t04_03.png) · [SVG](images/t04_03.svg) |
| [4](../SRS_BonsaiCare.md#fig-4) | [T04](T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-04) | Ngừng kinh doanh sản phẩm | [PNG](images/t04_04.png) · [SVG](images/t04_04.svg) |
| [5](../SRS_BonsaiCare.md#fig-5) | [T04](T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-05) | Tìm kiếm và lọc sản phẩm trong danh mục | [PNG](images/t04_05.png) · [SVG](images/t04_05.svg) |
| [6](../SRS_BonsaiCare.md#fig-6) | [T05](T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-01) | Vòng đời đơn hàng | [PNG](images/t05_01.png) · [SVG](images/t05_01.svg) |
| [7](../SRS_BonsaiCare.md#fig-7) | [T05](T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-02) | Xác nhận giao dịch có áp dụng voucher và kiểm tra tồn kho | [PNG](images/t05_02.png) · [SVG](images/t05_02.svg) |
| [8](../SRS_BonsaiCare.md#fig-8) | [T05](T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-03) | Tính giá và áp dụng khuyến mãi theo mẫu Decorator | [PNG](images/t05_03.png) · [SVG](images/t05_03.svg) |
| [9](../SRS_BonsaiCare.md#fig-9) | [T05](T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-04) | Thanh toán mô phỏng theo mẫu Strategy (05 phương thức tách kênh — `D15`, `D17`) | [PNG](images/t05_04.png) · [SVG](images/t05_04.svg) |
| [10](../SRS_BonsaiCare.md#fig-10) | [T06](T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-01) | Kiến trúc thành phần của BonsaiCare | [PNG](images/t06_01.png) · [SVG](images/t06_01.svg) |
| [11](../SRS_BonsaiCare.md#fig-11) | [T06](T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-02) | Đăng nhập và tạo phiên | [PNG](images/t06_02.png) · [SVG](images/t06_02.svg) |
| [12](../SRS_BonsaiCare.md#fig-12) | [T06](T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-03) | Kiểm tra quyền truy cập trên máy chủ | [PNG](images/t06_03.png) · [SVG](images/t06_03.svg) |
| [13](../SRS_BonsaiCare.md#fig-13) | [T06](T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-04) | Đăng ký tài khoản khách hàng (`UC-AUT-02`, `D16`) | [PNG](images/t06_04.png) · [SVG](images/t06_04.svg) |
| [14](../SRS_BonsaiCare.md#fig-14) | [T06](T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-05) | Tra cứu lịch sử và chi tiết đơn hàng theo vai trò | [PNG](images/t06_05.png) · [SVG](images/t06_05.svg) |
| [15](../SRS_BonsaiCare.md#fig-15) | [T07](T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#t07-01) | Sơ đồ lớp thiết kế toàn hệ thống | [PNG](images/t07_01.png) · [SVG](images/t07_01.svg) |
| [16](../SRS_BonsaiCare.md#fig-16) | [T07](T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#t07-02) | Quan hệ giữa các lớp nghiệp vụ, Salespoint, Decorator và Strategy | [PNG](images/t07_02.png) · [SVG](images/t07_02.svg) |

<a id="entity"></a>

## Sơ đồ lớp thực thể và quan hệ JPA

Như ở Hình 15 và 16, nhãn `<<Salespoint>>` nằm ngay trên tên các kiểu do framework cung cấp. Các nhãn như `<<Entity>>` và `<<Embeddable>>` cho biết vai trò của lớp trong mô hình JPA.

![Các thực thể BonsaiCare và Salespoint](entity_class_diagram.png)

[Xem PNG gốc](entity_class_diagram.png) · [Phóng to bản SVG](entity_class_diagram.svg) · [Mã PlantUML](entity_class_diagram.puml)

<a id="srs"></a>

## Sơ đồ tóm tắt độc lập cho SRS (`srs/`)

Các tệp dưới đây là **08 sơ đồ** PlantUML rút gọn độc lập (mỗi sơ đồ gồm mã nguồn `.puml`, ảnh `.png` và `.svg`). Trong đó, `requirements-class` được nhúng làm [Hình 2](../SRS_BonsaiCare.md#fig-2) trong SRS (`D01`); 07 sơ đồ còn lại được giữ để tra cứu nhanh hoặc chèn vào slide/báo cáo tóm tắt.

| Tên sơ đồ | Nội dung | Tệp |
|---|---|---|
| `requirements-class` | Sơ đồ lớp mức yêu cầu — mô hình khái niệm miền nghiệp vụ ([Hình 2](../SRS_BonsaiCare.md#fig-2) trong SRS) | [PNG](srs/requirements-class.png) · [SVG](srs/requirements-class.svg) · [Mã PlantUML](srs/requirements-class.puml) |
| `use-case` | Ca sử dụng tổng quan (Quản lý, Nhân viên, Khách hàng và 5 chiến lược thanh toán) | [PNG](srs/use-case.png) · [SVG](srs/use-case.svg) · [Mã PlantUML](srs/use-case.puml) |
| `domain` | Mô hình lớp miền nghiệp vụ | [PNG](srs/domain.png) · [SVG](srs/domain.svg) · [Mã PlantUML](srs/domain.puml) |
| `design` | Sơ đồ lớp thiết kế rút gọn (Salespoint, Decorator và Payment Strategy) | [PNG](srs/design.png) · [SVG](srs/design.svg) · [Mã PlantUML](srs/design.puml) |
| `order-state` | Vòng đời trạng thái đơn hàng (`OPEN`, `PAID`, `COMPLETED`, `CANCELED`) | [PNG](srs/order-state.png) · [SVG](srs/order-state.svg) · [Mã PlantUML](srs/order-state.puml) |
| `checkout` | Trình tự nhân viên/khách hàng xác nhận giao dịch và thanh toán mô phỏng | [PNG](srs/checkout.png) · [SVG](srs/checkout.svg) · [Mã PlantUML](srs/checkout.puml) |
| `restock` | Trình tự quản lý nhập thêm tồn kho và lưu phiếu nhập (`UC-INV-01`) | [PNG](srs/restock.png) · [SVG](srs/restock.svg) · [Mã PlantUML](srs/restock.puml) |
| `pricing` | Cụm Decorator Pattern tính giá và khuyến mãi (`EX-05`) | [PNG](srs/pricing.png) · [SVG](srs/pricing.svg) · [Mã PlantUML](srs/pricing.puml) |

## Cập nhật ảnh

Sau khi sửa mã nguồn, chạy [lệnh xuất ảnh ở mục 4 của T08](../reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md#export-uml) để đồng bộ các tệp PNG và SVG cho `architecture/`, `T04`–`T07` (`images/`), `entity_class_diagram.*` và `srs/`.
