# BonsaiCare · Năm sơ đồ kiến trúc và thiết kế

[Danh mục UML](../README.md) · [Đặc tả yêu cầu](../../SRS_BonsaiCare.md) · [Thiết kế lớp T07](../T07_design_class_diagram_va_quyet_dinh_thiet_ke.md)

Bộ sơ đồ mô tả thiết kế mục tiêu theo SRS và T04–T07. Sơ đồ triển khai bám theo cấu hình chạy hiện có. Các lớp nghiệp vụ trong thiết kế chưa được cài đặt đầy đủ trong `src/`. Nhãn bên trong hình dùng tiếng Anh theo quy ước của T07.

| Sơ đồ | Nội dung | Xem hoặc chỉnh sửa |
|---|---|---|
| [ERD](#erd) | 13 thực thể, khóa và bội số quan hệ | [SVG](erd.svg) · [PNG](erd.png) · [PlantUML](erd.puml) |
| [Context Diagram](#context) | Ranh giới hệ thống và tương tác của bốn tác nhân | [SVG](context.svg) · [PNG](context.png) · [PlantUML](context.puml) |
| [Class Diagram](#class) | 47 lớp, 10 interface và các mẫu thiết kế | [SVG](class.svg) · [PNG](class.png) · [PlantUML](class.puml) |
| [Deployment Diagram](#deployment) | Máy khách, JVM, gói JAR và hai cấu hình lưu trữ | [SVG](deployment.svg) · [PNG](deployment.png) · [PlantUML](deployment.puml) |
| [Sub-system Diagram](#subsystem) | Phụ thuộc giữa các phân hệ và sự kiện của Salespoint | [SVG](subsystem.svg) · [PNG](subsystem.png) · [PlantUML](subsystem.puml) |

<a id="erd"></a>

## 1. ERD · Mô hình dữ liệu logic

[![Sơ đồ thực thể và quan hệ của BonsaiCare](erd.png)](erd.svg)

Đọc bội số ở đầu đường nối gần thực thể cần đếm. Ví dụ, mỗi sản phẩm có đúng một bản ghi tồn kho, có thể chưa có phiếu nhập và có ít nhất một loại cây phù hợp. Mỗi đơn chứa ít nhất một dòng hàng và có thể có nhiều dòng giảm giá.

- **Khóa và tham chiếu.** `PK` là khóa chính, `UK` là khóa duy nhất, `FK` là khóa ngoại logic. `ref` chỉ mã định danh do ứng dụng dùng để tra cứu. Tên cột và kiểu dữ liệu thể hiện ý nghĩa nghiệp vụ. Hibernate có thể dùng bảng nối hoặc kiểu lưu trữ khác khi sinh lược đồ vật lý.
- **Lịch sử.** Tên người nhập, voucher, ưu đãi ngưỡng và chi tiết thanh toán được chụp lại tại thời điểm giao dịch. Các quan hệ này không yêu cầu khóa ngoại đến cấu hình hiện tại. Đơn hàng giữ riêng trạng thái đơn và trạng thái thanh toán.
- **Dòng hàng.** Mô hình chọn cặp `(order_id, product_id)` làm khóa logic của `ORDER_ITEM_SNAPSHOT` vì [T02](../../requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md) quy định cộng dồn sản phẩm trùng trong giỏ. `Cart` và `CartItem` chỉ tồn tại trong phiên.

<a id="context"></a>

## 2. Context Diagram · Ngữ cảnh hệ thống

[![BonsaiCare và bốn tác nhân bên ngoài](context.png)](context.svg)

Hình dùng tác nhân UML và một khối `«system»` đại diện cho toàn bộ BonsaiCare. Khách chưa đăng nhập có thể tự đăng ký tài khoản `CUSTOMER`. Quản lý được xem mọi đơn. Nhân viên và khách hàng chỉ được xem đơn mình lập. Tài khoản kiêm `MANAGER + STAFF` có thêm quyền bán tại quầy. Cả năm cách thanh toán đều được mô phỏng trong ứng dụng.

<a id="class"></a>

## 3. Class Diagram · Thiết kế hướng đối tượng

**[Mở SVG để phóng to và tìm tên lớp](class.svg)** · [Xem mã PlantUML](class.puml)

[![Các lớp, interface, thuộc tính, phương thức và mẫu thiết kế](class.png)](class.svg)

Bắt đầu từ `CartController` ở hàng trên. `CartService` tính lại giỏ, còn `SalesService.checkout()` xác nhận giao dịch. Cả hai dùng chung bộ tính giá và bộ xử lý thanh toán ở hàng dưới. Sơ đồ chọn các thuộc tính, phương thức và quan hệ chính. [T07](../T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#t07-01) trình bày thêm DTO, ngoại lệ và cấu hình.

| Mẫu thiết kế | Cách áp dụng |
|---|---|
| Factory | `PricingPipelineFactory.buildCalculator()` chọn bộ tính giá dựa trên voucher và cấu hình ưu đãi ngưỡng. |
| Decorator | `PricingDecorator` bọc một `PriceCalculator`. Bộ tính cơ sở có thể được bọc bởi một bộ giảm theo tỷ lệ hoặc số tiền, rồi đến bộ giảm theo ngưỡng. |
| Template Method | `PricingDecorator.calculate()` gọi bộ tính bên trong rồi gọi `applyDiscount()`. Mỗi lớp con cài đặt bước giảm giá riêng. |
| Strategy | `PaymentProcessor` giới hạn phương thức theo vai trò và ủy quyền kiểm tra, thực thi cho một trong năm lớp hiện thực `PaymentStrategy`. |
| Repository | `BonsaiCatalog` mở rộng `Catalog<BonsaiProduct>`. Các repository còn lại quản lý phiếu nhập, voucher và chính sách theo ngưỡng. |

Dấu `+`, `-`, `#` lần lượt biểu thị `public`, `private`, `protected`. Tam giác rỗng hướng về kiểu cha, với nét liền cho kế thừa và nét đứt cho hiện thực interface. Hình thoi đặc chỉ hợp thành, hình thoi rỗng chỉ kết tập. Mũi tên nét đứt với đầu mở chỉ quan hệ phụ thuộc.

<a id="deployment"></a>

## 4. Deployment Diagram · Triển khai

[![Triển khai BonsaiCare với H2 hoặc MySQL](deployment.png)](deployment.svg)

Trình duyệt kết nối HTTP đến cổng `8080`. [Gói ứng dụng](../../../pom.xml) chạy trong JVM Java 25. Mỗi lần khởi động dùng một trong hai cấu hình.

| Cấu hình | Nơi lưu dữ liệu |
|---|---|
| [Mặc định](../../../src/main/resources/application.yaml) | H2 nhúng trong JVM, ghi tệp `./data/bonsaicare.mv.db` trên máy chạy ứng dụng. |
| [Profile mysql](../../../src/main/resources/application-mysql.yaml) | JDBC qua Connector/J đến MySQL. Hình dùng giá trị mặc định `localhost:3306/bonsaicare`. Có thể đổi máy chủ bằng `DB_URL`. |

<a id="subsystem"></a>

## 5. Sub-system Diagram · Phân hệ

[![Các phân hệ nghiệp vụ của BonsaiCare và mô-đun Orders của Salespoint](subsystem.png)](subsystem.svg)

Bảy thành phần `«subsystem»` cùng chạy trong một ứng dụng. Mũi tên phụ thuộc đi từ bên sử dụng đến bên cung cấp chức năng. Ví dụ, phân hệ danh mục khởi tạo tồn kho, còn phân hệ kho tra cứu thông tin sản phẩm khi nhập hàng. Mũi tên `«flow»` biểu diễn sự kiện `OrderCompleted` và `OrderCanceled` từ Salespoint Orders đến bộ lắng nghe cập nhật tồn kho. [T06](../T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-01) trình bày chi tiết các tầng kỹ thuật.

## Xuất lại ảnh

Mỗi tệp `.puml` có thể kết xuất độc lập. Sau khi sửa, chạy [lệnh PowerShell trong T08](../../reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md#export-uml) từ thư mục gốc dự án. Lệnh kiểm tra cú pháp và xuất lại cả SVG lẫn PNG với giới hạn kích thước đủ cho sơ đồ lớp.
