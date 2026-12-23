# BonsaiCare trên desktop

[Duyệt 109 ảnh PNG theo từng trang](anh.html). Tên ảnh bắt đầu bằng số frame trong Figma. Các trạng thái của cùng một trang được lưu chung thư mục.

Mở [BonsaiCare.fig](BonsaiCare.fig) trong Figma để chỉnh sửa hoặc mở [index.html](index.html) bằng trình duyệt để xem ngoại tuyến. Bản HTML cần tệp `desktop.js` trong cùng thư mục.

> **Trạng thái chuyển tiếp (`D18` — Giai đoạn 5, Mức 2):** Bộ `BonsaiCare.fig`, `index.html`, `anh.html` và 109 ảnh PNG hiện tại là bản thiết kế trước `D18`. Các màn hình đăng ký và luồng khách hàng ngoài phạm vi bán tại quầy nội bộ sẽ được gỡ khỏi Figma và xuất lại đồng bộ ở Giai đoạn 5.

## Xem thiết kế

Trang **BonsaiCare · Desktop** gồm 11 section. Mỗi màn hình hoặc trạng thái có một frame riêng. Chọn **00.01 Mục lục thiết kế** và nhấn **Present** để bắt đầu. Trong bản xem ngoại tuyến, dùng danh sách ở đầu trang hoặc phím mũi tên trái và phải để chuyển frame.

| Nhóm | Nội dung | Yêu cầu trong [SRS](../SRS_BonsaiCare.md) |
|---|---|---|
| 00 | [Mục lục](index.html#guide), [thành phần](index.html#kit), [nhận diện](index.html#identity), [trạng thái và lỗi](index.html#states) | NFR-01 |
| 01 | [Trang chủ](index.html#home), đăng nhập, thông báo phiên *(màn hình đăng ký cũ chờ gỡ ở Giai đoạn 5)* | FR-01, FR-02 |
| 02 | [Danh mục](index.html#catalog), tìm và lọc, chi tiết sản phẩm *(hợp nhất luồng nhân viên tại quầy ở Giai đoạn 5)* | FR-03, FR-05, EX-04 |
| 03 | *Nhóm màn hình cũ chờ gỡ ở Giai đoạn 5 (thay thế bằng nhóm 04 bán tại quầy)* | — |
| 04 | [Bán tại quầy](index.html#counter), tiền mặt, thẻ và QR | FR-07 đến FR-11, EX-05 |
| 05 | [Đơn của nhân viên](index.html#staffOrders) *(màn hình đơn khách cũ chờ gỡ ở Giai đoạn 5)* | FR-12 |
| 06 | [Trang chủ kiêm nhiệm](index.html#hub), [danh sách sản phẩm](index.html#products), thêm, sửa, ngừng và mở bán | FR-02 đến FR-05, EX-04 |
| 07 | [Tồn kho](index.html#stock), nhập hàng và phiếu nhập | FR-05, FR-06 |
| 08 | [Voucher và giảm tự động theo ngưỡng](index.html#promos) | EX-05 |
| 09 | [Đơn hàng toàn cửa hàng](index.html#orders), tìm theo người lập, lọc trạng thái và xem chi tiết | FR-12 |
| 10 | [Từ chối truy cập](index.html#error403), [không tìm thấy](index.html#error404), [lỗi hệ thống](index.html#error500) | FR-02, NFR-01, NFR-03 |

## Quy ước

- Khung desktop rộng 1.280 px, vùng nội dung 1.140 px, lưới Bootstrap 5 gồm 12 cột và khoảng cách 24 px. Chiều cao thay đổi theo nội dung.
- Dùng Inter, nền trắng, màu nhấn `#64B37C`, nền trạng thái `#DCEFC4` và nút chính `#457A4C`. Chữ dùng tông tối, cảnh báo lỗi dùng đỏ kèm thông báo bằng chữ.
- Đây là prototype chuyển giữa các trạng thái mẫu. Các biểu mẫu, bộ lọc, giỏ, mã QR và giao dịch minh họa không xử lý dữ liệu thật. Chọn luồng tương ứng trong mục lục để xem từng vai trò.
- Bản Figma có sẵn các lớp chữ, vector và component. Không cần plugin để xem hoặc sửa. `manifest.json` và `desktop.js` là nguồn tạo bản thiết kế bằng chế độ Development của Figma Desktop. Bản HTML và tệp đã xuất không tự đồng bộ với các chỉnh sửa mới trên Figma.

