# BonsaiCare trên desktop

[Duyệt 75 ảnh PNG theo 25 nhóm trang](anh.html). Tên ảnh bắt đầu bằng số frame trong Figma. Các trạng thái của cùng một trang được lưu chung thư mục.

Mở [BonsaiCare.fig](BonsaiCare.fig) trong Figma để chỉnh sửa hoặc mở [index.html](index.html) bằng trình duyệt để xem ngoại tuyến. Bản HTML cần tệp `desktop.js` trong cùng thư mục.

> **Trạng thái đồng bộ (`D18`, `Q1 = B` — Mức 2 phối hợp):** Nguồn plugin Figma (`desktop.js`), prototype ngoại tuyến (`index.html`) và `anh.html` đã được cập nhật sang mô hình bán tại quầy nội bộ (**09 section / 81 khung**); 6 thư mục PNG thuần khách và 6 ảnh đăng ký/khách hàng lẻ đã được xóa (còn **25 thư mục / 75 PNG**). Tệp nhị phân `BonsaiCare.fig` và bộ PNG xuất mới sẽ được đồng bộ khi chạy lại plugin `manifest.json` trên Figma Desktop theo hướng dẫn bên dưới.

## Xem thiết kế

Trang **BonsaiCare · Desktop** trong `desktop.js` và `index.html` gồm **09 section (`00`–`08`, 81 khung)**. Mỗi màn hình hoặc trạng thái có một frame riêng. Chọn **00.01 Mục lục thiết kế** và nhấn **Present** để bắt đầu. Trong bản xem ngoại tuyến, dùng danh sách ở đầu trang hoặc phím mũi tên trái và phải để chuyển frame.

| Nhóm | Nội dung | Yêu cầu trong [SRS](../SRS_BonsaiCare.md) |
|---|---|---|
| 00 | [Mục lục](index.html#guide), [thành phần](index.html#kit), [nhận diện](index.html#identity), [trạng thái và lỗi](index.html#states) | NFR-01 |
| 01 | [Trang chủ](index.html#home), đăng nhập và thông báo phiên | FR-01, FR-02 |
| 02 | [Bán tại quầy](index.html#counter): danh mục, lọc, chi tiết sản phẩm, giỏ hàng, thông tin khách vãng lai tùy chọn, tiền mặt, thẻ, QR, voucher và lỗi | FR-03, FR-05, FR-07 đến FR-11, EX-04, EX-05 |
| 03 | [Đơn hàng nhân viên](index.html#staffOrders) và chi tiết đơn tại quầy | FR-12 |
| 04 | [Trang chủ kiêm nhiệm](index.html#hub), [danh sách sản phẩm](index.html#products), thêm, sửa, ngừng và mở bán | FR-02 đến FR-05, EX-04 |
| 05 | [Tồn kho](index.html#stock), nhập hàng và phiếu nhập | FR-05, FR-06 |
| 06 | [Voucher và giảm tự động theo ngưỡng](index.html#promos) | EX-05 |
| 07 | [Đơn hàng toàn cửa hàng](index.html#orders), tìm theo người lập, lọc trạng thái và xem chi tiết | FR-12 |
| 08 | [Từ chối truy cập](index.html#error403), [không tìm thấy](index.html#error404), [lỗi hệ thống](index.html#error500) | FR-02, NFR-01, NFR-03 |

## Đồng bộ lại `BonsaiCare.fig` và PNG trên Figma Desktop

1. Mở Figma Desktop, tạo một tệp mới hoặc mở một **trang trống** để plugin `desktop.js` vẽ lại toàn bộ **09 section / 81 khung** (plugin sẽ dừng nếu trang hiện tại đã có bản thiết kế cũ).
2. Vào **Plugins → Development → Import plugin from manifest...** và chọn tệp `docs/design/manifest.json`.
3. Chạy plugin **BonsaiCare Desktop**, kiểm tra **09 section** và **05 flow starting points** (`guide`, `home`, `counter`, `products`, `hub`), sau đó lưu đè thành `docs/design/BonsaiCare.fig`.
4. Xuất lại toàn bộ frame PNG theo kích thước gốc `1×` (`1.280 px`), cập nhật các thư mục PNG và trang [anh.html](anh.html) tương ứng.

## Quy ước

- Khung desktop rộng 1.280 px, vùng nội dung 1.140 px, lưới Bootstrap 5 gồm 12 cột và khoảng cách 24 px. Chiều cao thay đổi theo nội dung.
- Dùng Inter, nền trắng, màu nhấn `#64B37C`, nền trạng thái `#DCEFC4` và nút chính `#457A4C`. Chữ dùng tông tối, cảnh báo lỗi dùng đỏ kèm thông báo bằng chữ.
- Đây là prototype chuyển giữa các trạng thái mẫu. Các biểu mẫu, bộ lọc, giỏ, mã QR và giao dịch minh họa không xử lý dữ liệu thật. Chọn luồng tương ứng trong mục lục để xem từng vai trò.
- Bản Figma có sẵn các lớp chữ, vector và component. Không cần plugin để xem hoặc sửa. `manifest.json` và `desktop.js` là nguồn tạo bản thiết kế bằng chế độ Development của Figma Desktop. Bản HTML và tệp đã xuất không tự đồng bộ với các chỉnh sửa mới trên Figma.

