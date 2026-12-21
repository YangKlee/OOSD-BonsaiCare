# TASK-1 — Bối cảnh, phạm vi, tác nhân và giả định

**Đề tài 25:** Quản lý cửa hàng sản phẩm chăm sóc cây cảnh  
**Tên hệ thống:** BonsaiCare (OOSD-BonsaiCare)  
**Ngày soạn:** 13/12/2026 *(cập nhật thống nhất khách hàng `/grill-me`, `D15`, `D16`: 20/12/2026; đồng bộ `D17`: 21/12/2026)*  
**Phiên bản:** 2.4 — Khôi phục quyền bán hàng tại quầy cho `STAFF` kết hợp `CUSTOMER` tự mua, bổ sung `CASH` (tổng 05 phương thức thanh toán mô phỏng tách chặt theo kênh qua Strategy Pattern), 06 tài khoản mẫu (`D17`).
**Ticket:** https://bonsaicare.atlassian.net/browse/TASK-1

Phạm vi gồm `FR-01`–`FR-12`, hai mở rộng `EX-04`, `EX-05`, tác nhân khách hàng mua hàng (`D14`), **05 phương thức thanh toán mô phỏng tách chặt theo kênh** qua Strategy Pattern (`D15`, `D17`: `STAFF` bán tại quầy với `CASH`/`CREDIT_CARD`/`BANK_TRANSFER_QR`; `CUSTOMER` tự mua với `COD`/`CREDIT_CARD`/`BANK_TRANSFER_QR`/`PAY_LATER`) và chức năng khách hàng tự đăng ký tài khoản `CUSTOMER` (`D16`). Xem [SRS](../SRS_BonsaiCare.md) và [nhật ký quyết định](../reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md).

## 1. Bối cảnh và mục tiêu

### 1.1. Bối cảnh kinh doanh

BonsaiCare phục vụ một cửa hàng bán phân bón, đất trồng, bình tưới và dụng cụ cắt tỉa. Nhân viên bán hàng (`STAFF`) phục vụ bán hàng tại quầy bằng **03 phương thức mô phỏng** (`Tiền mặt tại quầy — CASH`, `Thẻ tín dụng`, `Chuyển khoản QR`). Khách hàng (`CUSTOMER`) tự mua trên ứng dụng bằng tài khoản tự đăng ký (`D16`) hoặc tài khoản mẫu được cấp sẵn và chọn 01 trong **04 phương thức mô phỏng** (`COD`, `Thẻ tín dụng`, `Chuyển khoản QR`, `Trả sau`). Toàn bộ **05 phương thức** được điều phối qua **Strategy Pattern** (`D15`, `D17`).

**Bối cảnh hiện trạng giả định:** cửa hàng quản lý danh mục và số lượng hàng bằng sổ hoặc bảng tính; nhân viên tra cứu giá, kiểm tra số lượng và ghi giao dịch bằng thao tác rời rạc. Cách làm này có thể gây chậm tra cứu, nhầm giá hoặc số lượng, khó đối chiếu tồn kho và khó tìm lại lịch sử bán hàng. Đây là tình huống mô phỏng phục vụ đồ án, không phải kết quả khảo sát một cửa hàng có thật.

Quản lý khai báo sản phẩm và nhập hàng. Nhân viên bán hàng (tại quầy) và khách hàng (tự mua) đăng nhập, tìm sản phẩm, thêm vào giỏ, chọn phương thức thanh toán mô phỏng hợp lệ theo kênh và xác nhận giao dịch. Hệ thống kiểm tra từng dòng, lưu đơn theo tài khoản người lập và cập nhật tồn kho. Quản lý xem toàn bộ đơn hàng cửa hàng; nhân viên và khách hàng chỉ xem các đơn do chính mình lập (`A-07`).

### 1.2. Mục tiêu

- Tập trung thông tin sản phẩm, giá bán, trạng thái kinh doanh và số lượng tồn.
- Hỗ trợ giao dịch bán hàng hoàn chỉnh, từ chọn hàng đến lưu đơn và tra cứu.
- Ngăn giao dịch không hợp lệ, đặc biệt bán vượt tồn kho hoặc truy cập trái quyền.
- Giữ dữ liệu lịch sử và dữ liệu sau khi khởi động lại ứng dụng.
- Thể hiện quá trình phân tích, thiết kế và cài đặt hướng đối tượng bằng Java, Spring Boot, Salespoint và UML nhất quán với sản phẩm.

### 1.3. Đặc thù sản phẩm

| Nhóm sản phẩm | Ví dụ minh họa | Đơn vị bán đề xuất | Thông tin riêng |
|---|---|---|---|
| Phân bón | Phân hữu cơ túi 1 kg | Túi | Loại cây phù hợp, mục đích bón, quy cách, **bắt buộc** hạn sử dụng |
| Đất trồng | Đất trộn hữu cơ bao 5 lít / Đất Akadama hạt trung | Bao | Loại cây phù hợp, mục đích sử dụng, quy cách, **tùy chọn** hạn sử dụng (bắt buộc kiểm tra nếu có nhập; để trống/`null` `"Không áp dụng"` cho giá thể vô cơ như Akadama, Perlite, Pumice) |
| Bình tưới | Bình tưới dung tích 1 lít | Cái | Loại cây phù hợp hoặc dùng chung, tưới nước, dung tích (luôn `"Không áp dụng"` hạn sử dụng) |
| Dụng cụ cắt tỉa | Kéo tỉa cành | Cái | Loại cây phù hợp hoặc dùng chung, cắt tỉa, quy cách/kích thước (luôn `"Không áp dụng"` hạn sử dụng) |

Các ví dụ trên là dữ liệu đề xuất, không phải danh mục đã tồn tại. Một sản phẩm có mã riêng, tên, nhóm hàng, giá, đơn vị bán và trạng thái kinh doanh; bổ sung loại cây phù hợp, quy cách đóng gói, hạn sử dụng và mục đích chăm sóc theo loại sản phẩm. Không suy diễn công dụng hay hướng dẫn sử dụng hóa chất từ dữ liệu minh họa.

## 2. Tác nhân và mục tiêu

| Mã | Tác nhân | Mục tiêu và thao tác | Giới hạn |
|---|---|---|---|
| ACT-01 | Quản lý cửa hàng | Đăng nhập/đăng xuất; xem, tìm, lọc, thêm, sửa, ngừng kinh doanh/mở bán lại sản phẩm; xem kho, nhập thêm hàng; quản lý CRUD Voucher & cấu hình `OrderThresholdPolicy`; tra cứu đơn toàn cửa hàng | **Không** có quyền lập giỏ hàng/áp voucher thanh toán/xác nhận mua hàng (`403 Forbidden`) khi chỉ có vai trò `MANAGER` thuần (được phép bán tại quầy nếu được gán đồng thời `MANAGER + STAFF` — `D1`, `D17`). Mọi thao tác quản lý được kiểm tra quyền tại máy chủ |
| ACT-02 | Nhân viên bán hàng | Đăng nhập/đăng xuất; xem/tìm/lọc sản phẩm đang kinh doanh (`/catalog`, gồm xem tồn kho); lập giỏ hàng, sửa số lượng, xóa dòng, áp/gỡ voucher, chọn 1 trong **03 phương thức tại quầy** (`CASH` — tiền mặt tính tiền thối, `Thẻ tín dụng`, `Chuyển khoản QR`), xác nhận bán hàng tại quầy (`UC-SAL-01`); tra cứu lịch sử và chi tiết **chỉ các đơn do mình lập** (`A-07`) | **Không** được dùng `COD`/`PAY_LATER` (`400 InvalidPaymentException`), không sửa danh mục, giá, tồn kho, voucher hoặc thực hiện chức năng quản lý; không xem đơn do nhân viên/khách hàng khác lập (`403 Forbidden` — `A-07`, `D17`) |
| ACT-03 | Khách hàng (`CUSTOMER`) | Tự đăng ký tài khoản `CUSTOMER` tại `/register` (`UC-AUT-02`, `D16`), đăng nhập, tìm và lọc sản phẩm đang kinh doanh, xem tồn, thêm hàng, sửa số lượng, xóa dòng, áp hoặc gỡ voucher, chọn 1 trong **04 phương thức tự mua** (`COD`, `Thẻ tín dụng`, `Chuyển khoản QR`, `Trả sau`), xác nhận mua hàng, xem lại **chỉ đơn của mình** (`A-07`), đăng xuất | Chỉ được tự đăng ký vai trò `CUSTOMER` (không tự cấp `MANAGER`/`STAFF`). **Không** được dùng `CASH` (`400 InvalidPaymentException`). Không truy cập chức năng quản trị hay xem đơn do người khác lập (`A-07`, `403 Forbidden`) |

Theo `D14`, `D15` và `D17`, `DataInitializer` khởi tạo **06 tài khoản hoạt động**: một quản lý (`MANAGER`, trang đích `/products`), **hai nhân viên (`staff1`, `staff2`, vai trò `STAFF`, trang đích `/catalog`)**, một tài khoản kiêm `MANAGER + STAFF` (trang đích `/`) và **hai khách hàng (`customer1`, `customer2`, vai trò `CUSTOMER`, trang đích `/catalog`)** — đủ kiểm thử cô lập đơn hàng `A-07` và bán đồng thời `BR-06` cho cả cặp nhân viên lẫn cặp khách hàng. Giỏ và voucher gắn với phiên đăng nhập. Khách hàng có thể tự đăng ký tài khoản `CUSTOMER` trên giao diện (`/register`); hệ thống vẫn không hỗ trợ tự đăng ký vai trò nội bộ, xác thực/khôi phục mật khẩu qua email hay quản trị tài khoản qua giao diện (`/users/**`).

Salespoint, cơ sở dữ liệu và cơ chế thanh toán mô phỏng là thành phần kỹ thuật nội bộ, không được liệt kê như người dùng nghiệp vụ. Nhà cung cấp và đơn vị vận chuyển không tương tác trực tiếp trong phạm vi này.

## 3. Phạm vi hệ thống

### 3.1. Đầy đủ chức năng bắt buộc

Giữ mã FR của mô tả đồ án để truy vết xuyên suốt tài liệu, UML và kiểm thử.

| Mã | Chức năng | Kết quả cần có |
|---|---|---|
| FR-01 | Đăng ký khách hàng, đăng nhập, đăng xuất | Cho phép khách hàng tự đăng ký tài khoản `CUSTOMER` (`D16`), xác thực người dùng và kết thúc phiên truy cập |
| FR-02 | Phân quyền | Quản lý, nhân viên và khách hàng. Máy chủ từ chối thao tác trái quyền |
| FR-03 | Xem và tìm kiếm sản phẩm | Tra cứu danh mục theo mã hoặc tên |
| FR-04 | Quản lý thông tin sản phẩm | Thêm/sửa/ngừng kinh doanh; bảo toàn dữ liệu đơn hàng cũ |
| FR-05 | Xem tồn kho | Hiển thị số lượng hiện tại theo quyền |
| FR-06 | Nhập thêm hàng | Tăng kho hợp lệ; lưu sản phẩm, số lượng, thời điểm, người thực hiện và thông tin cần đối chiếu |
| FR-07 | Tạo và cập nhật giỏ | Nhân viên (`STAFF`, `MANAGER + STAFF`) bán tại quầy và khách hàng (`CUSTOMER`) tự mua thêm sản phẩm, đổi số lượng và xóa dòng trong giỏ riêng theo phiên (`D17`). `MANAGER` thuần bị chặn `403` |
| FR-08 | Tính tiền | Tính tiền từng dòng và tổng giỏ từ giá, số lượng hợp lệ |
| FR-09 | Xác nhận giao dịch | Nhân viên tại quầy (`CASH`, `Thẻ tín dụng`, `Chuyển khoản QR`) và khách hàng tự mua (`COD`, `Thẻ tín dụng`, `Chuyển khoản QR`, `Trả sau`) xác nhận bằng **05 phương thức thanh toán mô phỏng** tách chặt theo kênh (**Strategy Pattern**, `D17`). Máy chủ kiểm tra giỏ, giá, trạng thái, hạn dùng, voucher, kênh/dữ liệu thanh toán và tồn kho |
| FR-10 | Lưu đơn hàng | Lưu tài khoản người lập (`STAFF` hoặc `CUSTOMER`), đơn, dòng hàng, đơn giá và bản chụp thanh toán an toàn tại thời điểm giao dịch để tra cứu |
| FR-11 | Cập nhật tồn kho | Giảm kho theo giao dịch thành công; không cho hoàn tất thành công khi thiếu kho |
| FR-12 | Tra cứu lịch sử đơn hàng | `MANAGER` (và `MANAGER + STAFF`) xem toàn bộ đơn cửa hàng (chỉ đọc); `STAFF` thuần và `CUSTOMER` chỉ xem đơn mình lập (`A-07`, `D17`) |

### 3.2. Quy tắc nền tảng cần giữ (đồng bộ mã chuẩn `BR-01`–`BR-10` & `BR-PRD-01`–`08`)

1. **`BR-01`:** Số lượng trong giỏ và số lượng nhập thêm hàng phải là số nguyên dương theo đơn vị bán (`Metric.UNIT`).
2. **`BR-02`:** Sản phẩm ngừng kinh doanh không được bán; kiểm tra lại ở 03 lớp (hiển thị `/catalog`, thêm/sửa giỏ, xác nhận bán hàng).
3. **`BR-03` & `BR-04`:** Giá và số lượng được kiểm tra ở máy chủ; phát hiện thay đổi giá giữa chừng khi đang trong giỏ (`PriceChangedException`, bắt người dùng xác nhận lại). Tổng tiền và giảm giá phải tính lại hoàn toàn phía máy chủ, không tin dữ liệu trình duyệt.
4. **`BR-05` & `BR-06`:** Chặn cứng ngay ở giỏ hàng khi vượt tồn hiện tại và kiểm tra lại kèm khóa `PESSIMISTIC_WRITE` khi xác nhận đơn/nhập hàng để chống bán vượt đồng thời và chống tranh chấp nhập – xuất kho.
5. **`BR-07`:** Chỉ đơn `COMPLETED` mới trừ kho (áp dụng cả **05 phương thức** khi xác nhận mô phỏng thành công, phân biệt tiếp bằng `paymentStatus`: `PAID` / `PENDING_COD` / `DEFERRED`). Lỗi kiểm tra dữ liệu/đổi giá/dữ liệu thanh toán hoặc sai kênh (`InvalidPaymentException`)/thiếu tồn thì rollback sạch (không lưu đơn, không trừ kho). Thanh toán mô phỏng thất bại (`simulateSuccess == false`) lưu đơn trạng thái **`CANCELED`** (`paymentStatus = FAILED`) kèm `cancelReason` (biến động tồn kho ròng `= 0` trong cùng giao dịch qua `orderManagement.cancelOrder`) và giữ nguyên giỏ để người dùng điều chỉnh/thử lại.
6. **`BR-08`:** Thông tin lịch sử đơn (mã đơn `GUID`, `OrderItemSnapshot`, `appliedVoucherSnapshot`, dòng `ChargeLine` âm, `paymentMethodType`, `paymentStatus`, `paymentReference` (`GUID`), `paymentDetailsSnapshot` — `cashReceived`/`changeAmount` cho `CASH`, chỉ 4 số cuối thẻ và không CVV cho `CREDIT_CARD` — và `paymentDueDate`) còn đọc được nguyên vẹn khi giá, tên, voucher hoặc trạng thái kinh doanh hiện tại thay đổi.
7. **`BR-09`:** Quyền phải kiểm tra tại máy chủ 3 lớp cho cả truy cập trang, gửi yêu cầu thao tác và quyền sở hữu từng đơn (`A-07`, `D17`: `STAFF`, `MANAGER + STAFF` và `CUSTOMER` dùng giỏ hàng & checkout, chỉ `MANAGER` thuần bị `403`; chỉ `MANAGER` xem toàn bộ đơn hàng cửa hàng, còn `STAFF` thuần và `CUSTOMER` chỉ xem đơn mình lập).
8. **`BR-10`:** Vòng đời trạng thái đơn bám sát `OrderStatus` của Salespoint 11.0.0: `OPEN` (tạm trong transaction) → `PAID` (tạm — bắt buộc trước `complete()` của Salespoint) → `COMPLETED` (lưu bền vững, trừ kho; kết hợp `paymentStatus` = `PAID`/`PENDING_COD`/`DEFERRED`) hoặc `OPEN` → `CANCELED` (lưu bền vững khi thanh toán mô phỏng thất bại, `paymentStatus = FAILED`, tồn ròng `= 0`).
9. Quy tắc sản phẩm đặc thù cây cảnh được tách riêng sang dãy **`BR-PRD-01`–`BR-PRD-08`** (tại `T01`), lọc sang **`EX04-BR01`–`EX04-BR05`**, khuyến mãi sang **`EX05-BR01`–`EX05-BR08`** và thanh toán mô phỏng sang **`PAY-BR01`–`PAY-BR06`** (tại `T02`).

> **Ghi chú đồng bộ phạm vi với đề bài gốc (`D17`):** Quyết định **`D17`** khôi phục đầy đủ quyền lập giỏ và bán hàng tại quầy cho `STAFF` (và `MANAGER + STAFF`) song song với `CUSTOMER` tự mua, đáp ứng trọn vẹn Mục 1, 4, 5.4, 6 và 10.3 của đề bài gốc, đồng thời giữ nguyên **Strategy Pattern** với 05 phương thức mô phỏng tách chặt theo kênh (`CASH`, `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`).

### 3.3. Yêu cầu chất lượng và ràng buộc

- NFR-01: giao diện dễ dùng bằng **Bootstrap 5** (+ CSS tùy chỉnh tối thiểu `style.css`), thông báo rõ kết quả và lỗi bằng tiếng Việt, định dạng thời gian `dd/MM/yyyy HH:mm:ss` (`dd/MM/yyyy` cho hạn sử dụng).
- NFR-02: mật khẩu không lưu dưới dạng văn bản thuần; dùng cơ chế xác thực phù hợp.
- NFR-03: kiểm soát quyền tại máy chủ.
- NFR-04: đơn hàng, thanh toán mô phỏng và tồn kho phải nhất quán.
- NFR-05: tách trách nhiệm giao diện, điều phối nghiệp vụ và lưu trữ; không dồn nghiệp vụ vào controller.
- NFR-06: có hướng dẫn môi trường, cấu hình và chạy trên máy khác.
- NFR-07: có kiểm thử các chức năng và quy tắc quan trọng.
- Công nghệ bắt buộc: Java, Spring Boot, Salespoint; phiên bản cụ thể chờ đối chiếu môi trường giảng viên cung cấp. Tận dụng Catalog, Inventory, Orders, User Accounts khi phù hợp, giải thích phần framework và phần tự phát triển.
- UML bằng PlantUML; tối thiểu Use Case, Analysis Class, hai Sequence (bán hàng và một nghiệp vụ quản lý), Design Class, Component/kiến trúc tương đương; mô tả vòng đời đơn. Các sơ đồ và mã phải nhất quán.

### 3.4. Giới hạn phạm vi

Không đưa vào phạm vi triển khai hiện tại: thanh toán trực tuyến thật, kết nối cổng ngân hàng/thẻ/ví điện tử thật, dịch vụ vận chuyển/giao hàng thật (thông tin người nhận/địa chỉ ở `COD`, mã QR ở `BANK_TRANSFER_QR`, tiền mặt tại quầy `CASH`, thẻ tín dụng và hạn mức `PAY_LATER` đều chỉ ở mức mô phỏng mock — `D15`, `D17`), luồng xác nhận đã thu hộ COD sau giao hàng hay tất toán khoản trả sau `PAY_LATER` sau khi chốt đơn, nhiều chi nhánh, ứng dụng di động riêng, microservices, kế toán đầy đủ, mua hàng/nhà cung cấp phức tạp, đồng bộ hệ thống ngoài. Về tài khoản, **không** hỗ trợ tự đăng ký vai trò nội bộ (`MANAGER`/`STAFF`), xác thực email/OTP thật, quên/đặt lại mật khẩu qua email, đăng nhập mạng xã hội (OAuth2), chỉnh sửa hồ sơ/đổi mật khẩu trên web hay quản trị tài khoản qua giao diện (`/users/**`, `D1`); khách hàng chỉ được tự đăng ký tài khoản `CUSTOMER` tại `/register` (`D16`). Không triển khai chương trình tích điểm, quản lý lô/FEFO, báo cáo doanh thu, cảnh báo kho hoặc các mở rộng khác ngoài EX-04 và EX-05 trong bản đề xuất này.

Các giới hạn trên không loại bỏ FR-01–FR-12. Việc nhập thêm hàng đơn giản vẫn phải làm và có thông tin đối chiếu; việc lưu lịch sử nhập bắt buộc không đồng nghĩa triển khai mô-đun audit tổng quát EX-08. Thuộc tính hạn sử dụng vẫn phải được mô hình hóa dù không triển khai quản lý nhiều lô.

## 4. Giả định và thuật ngữ dùng chung

### 4.1. Danh sách giả định đề xuất

| Mã | Giả định | Hệ quả đối với phạm vi |
|---|---|---|
| A-01 | Hệ thống phục vụ một cửa hàng và một kho logic | Chưa phân bổ tồn theo chi nhánh |
| A-02 | Bán theo đơn vị đóng gói/cái, không bán lẻ khối lượng | Mỗi mã có một quy cách; mua 2 túi là số lượng 2, không phải 2 kg |
| A-03 | Quy cách khác nhau có mã sản phẩm khác nhau | Túi phân 1 kg và túi 5 kg có giá và tồn riêng |
| A-04 | Giá niêm yết bằng VND, số nguyên đồng và lớn hơn 0 | Không phát sinh quy tắc thuế/phụ phí riêng trong phiên bản đồ án; dùng kiểu tiền phù hợp, tránh số thực nhị phân cho tính tiền |
| A-05 | **Hạn sử dụng & khóa thuộc tính cốt lõi (`D3`, `D4`):** `Phân bón` bắt buộc có `expiryDate`; `Đất trồng` **tùy chọn** (`null` = `"Không áp dụng"` cho giá thể vô cơ như Akadama, nếu có nhập thì kiểm tra hạn nghiêm ngặt); `Bình tưới`/`Dụng cụ cắt tỉa` luôn `null` (`"Không áp dụng"`). Mỗi mã tối đa 01 hạn dùng; khi sản phẩm đã có tồn `> 0` hoặc đã phát sinh `StockReceipt`/`BonsaiOrder` thì **khóa không cho sửa `expiryDate`, `category`, `saleUnit`, `packagingSpec`** | Hàng hết hạn còn tồn thì chuyển `INACTIVE` (giữ tồn chỉ đọc kiểm kê) và tạo **mã SP mới** cho lô mới; không gán ngày giả |
| A-06 | Sản phẩm có hạn dùng mà hết hạn không được bán (`D13`) | Ngày hết hạn là ngày cuối được bán theo **`UTC+7` (`Asia/Ho_Chi_Minh`)** — thiết lập cố định khi khởi động ứng dụng; hiển thị ngày `dd/MM/yyyy` và ngày giờ `dd/MM/yyyy HH:mm:ss` |
| A-07 | Nhân viên (`STAFF` thuần) và Khách hàng (`CUSTOMER`) chỉ xem đơn do chính mình lập; Quản lý (`MANAGER` và `MANAGER + STAFF`) xem toàn bộ đơn hàng cửa hàng chỉ đọc (`D2`, `D14`, `D17`) | Lọc danh sách và kiểm tra tài khoản trên từng đơn đối với `STAFF` thuần và `CUSTOMER`. Trả `403` nếu xem đơn của người khác |
| A-08 | Thanh toán mô phỏng **05 phương thức tách chặt theo kênh** (`STAFF`: `CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`; `CUSTOMER`: `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER` — Strategy Pattern) có kết quả thành công/thất bại (`D9`, `D15`, `D17`) | Không kết nối ngân hàng/cổng thẻ thật. Chỉ lưu 4 số cuối thẻ, không lưu CVV; `CASH` lưu `cashReceived` & `changeAmount` tính phía máy chủ. Không có luồng thu hộ COD/tất toán trả sau sau chốt đơn. Khi giả lập thất bại, lưu đơn `CANCELED` (`paymentStatus = FAILED`) kèm `cancelReason` (trong cùng transaction bằng `orderManagement.cancelOrder`, tồn ròng `= 0`), giữ nguyên `Cart` |
| A-09 | Dữ liệu được lưu bền vững và có bộ mẫu demo (`D2`, `D8`, `D14`, `D15`, `D16`, `D17`) | Seed lũy đẳng **06 tài khoản hoạt động mẫu** (`1 MANAGER`, `2 STAFF` `staff1`/`staff2`, `1 MANAGER+STAFF`, `2 CUSTOMER` `customer1`/`customer2`), sản phẩm mẫu, voucher mẫu và `OrderThresholdPolicy` mặc định (`500.000 đ` giảm `20.000 đ`, bật); nhánh tài khoản bị vô hiệu hóa (`enabled = false`) kiểm thử bằng test tự động; các tài khoản `CUSTOMER` do khách tự đăng ký (`D16`) được lưu bền vững song song trong bảng `UserAccount` và không mất khi khởi động lại |
| A-10 | Không giữ chỗ tồn kho khi chỉ thêm vào giỏ (`D10`) | Giỏ hàng chặn cứng sớm khi vượt tồn; luôn kiểm tra lại kèm khóa `PESSIMISTIC_WRITE` khi xác nhận đơn |
| A-11 | Không xóa cứng sản phẩm đã xuất hiện trong giao dịch | Dùng ngừng kinh doanh và giữ thông tin lịch sử cần thiết |
| A-12 | Loại cây và mục đích chăm sóc lấy từ danh sách chuẩn hóa (`D6` — đã chốt) | 7 loại cây, 6 mục đích; `"Dùng chung"` (`GENERAL`) **loại trừ lẫn nhau** với các loại cây cụ thể khi gán cho sản phẩm; dữ liệu sản phẩm thuần chữ (không upload ảnh) |

A-05 là cách giới hạn độ phức tạp trong đồ án, không khẳng định mô hình này phù hợp mọi cửa hàng thực tế. Nếu nhóm cần nhiều lô khác hạn cho cùng một mã, phải đánh giá lại thiết kế trước khi cài đặt.

### 4.2. Thuật ngữ thống nhất

| Thuật ngữ | Cách hiểu trong BonsaiCare |
|---|---|
| Sản phẩm / Product | Một mặt hàng theo mã và quy cách cụ thể |
| Nhóm hàng / Product Category | Phân bón, đất trồng, bình tưới, dụng cụ cắt tỉa |
| Loại cây phù hợp / Plant Type | Thuộc tính phục vụ tra cứu phù hợp, có thể nhiều giá trị |
| Mục đích chăm sóc / Care Purpose | Ví dụ bón dinh dưỡng, thay đất, tưới nước, cắt tỉa |
| Quy cách đóng gói / Packaging | Khối lượng, thể tích hoặc quy cách của một đơn vị bán |
| Tồn kho / Stock | Số đơn vị có thể bán theo mã sản phẩm |
| Nhập hàng / Stock Receipt | Ghi nhận tăng tồn có người thực hiện, số lượng và thời điểm |
| Giỏ hàng / Cart | Danh sách sản phẩm, số lượng của giao dịch chưa hoàn tất |
| Đơn hàng / Order | Giao dịch được ghi nhận và có trạng thái xác định |
| Dòng hàng / Order Line | Sản phẩm, số lượng và đơn giá lịch sử trong đơn |
| Tạm tính / Subtotal | Tổng số lượng × đơn giá trước giảm |
| Voucher | Mã giảm giá được máy chủ kiểm tra theo EX-05 |
| Tổng thanh toán / Payable Total | Tạm tính trừ giảm giá hợp lệ |
| Ngừng kinh doanh / Inactive | Không nhận bán mới; vẫn bảo toàn lịch sử |

## 5. Hai chức năng mở rộng theo TASK-1

Hai lựa chọn đã được ghi trong mô tả ticket: **EX-04 và EX-05**. Tài liệu giữ hai lựa chọn này để nhóm rà soát; chưa xác nhận chúng đã được cả ba thành viên thông qua. Chỉ triển khai sau khi luồng bán hàng bắt buộc hoàn chỉnh.

### 5.1. EX-04 — Lọc sản phẩm theo loại cây phù hợp, mục đích chăm sóc hoặc nhóm hàng

**Mục tiêu:** khách hàng và nhân viên tìm nhanh nhóm sản phẩm liên quan đến nhu cầu chăm sóc. Quản lý dùng cùng bộ lọc khi quản trị danh mục.

**Quy tắc đã chốt (`D6`):**

- EX04-BR01: hỗ trợ dropdown chọn đơn cho **Loại cây phù hợp**, **Mục đích chăm sóc** và **Nhóm hàng** (`ProductCategory`) trên **cả `/catalog` (`STAFF` hoặc `CUSTOMER`) lẫn `/products` (`MANAGER`)**; khi chọn nhiều tiêu chí, kết hợp bằng phép `AND`.
- EX04-BR02: sản phẩm “Dùng chung” (`GENERAL`, loại trừ lẫn nhau với các loại cây cụ thể khi khai báo SP) được xem là phù hợp mọi loại cây; vẫn phải thỏa mục đích, nhóm hàng và từ khóa nếu có chọn/nhập.
- EX04-BR03: bỏ bộ lọc trả về danh sách theo quyền và màn hình hiện hành; không có kết quả thì hiển thị thông báo, giữ nguyên tiêu chí đã chọn.
- EX04-BR04: danh sách dùng để bán (`/catalog`) chỉ cung cấp sản phẩm đang kinh doanh; `STAFF` hoặc `CUSTOMER` truy cập trực tiếp `/catalog/{id}` của sản phẩm `INACTIVE` nhận **`404 Not Found`**. Bộ lọc không thay thế kiểm tra quyền/trạng thái/tồn/hạn.
- EX04-BR05: kết hợp `AND` giữa bộ lọc `EX-04` và tìm kiếm từ khóa `FR-03`.

**Ví dụ:** lọc “bonsai” và “cắt tỉa” trả về kéo có loại cây “bonsai” hoặc “Dùng chung” và có mục đích “cắt tỉa”; không trả về phân bón chỉ có mục đích “bón dinh dưỡng”.

**Ca kiểm thử dự kiến:** lọc từng thuộc tính (gồm cả nhóm hàng); kết hợp AND; sản phẩm dùng chung; không có kết quả; xóa điều kiện; sản phẩm ngừng kinh doanh không xuất hiện trong danh sách bán và trả `404` khi truy cập trực tiếp.

### 5.2. EX-05 — Quản lý & Áp dụng Voucher + Chính sách ưu đãi theo ngưỡng đơn (`OrderThresholdPolicy`)

**Mục tiêu:** đồng bộ đầy đủ theo thiết kế `T02`/`T05`/`T07` và quyết định `D7`/`D8`/`D15`/`D17`: `MANAGER` có giao diện quản trị CRUD & bật/tắt `Voucher` cùng cấu hình **chính sách ưu đãi tự động theo ngưỡng đơn hàng (`OrderThresholdPolicy`, 1 dòng trong CSDL)** ngay trên `/vouchers` (không phải sửa file cấu hình hay khởi động lại ứng dụng). Nhân viên (`STAFF`, `MANAGER + STAFF`) và khách hàng (`CUSTOMER`) áp dụng tối đa `01` voucher xếp chồng với tối đa `01` ưu đãi ngưỡng tự động qua **Decorator Pattern**.

**Bộ quy tắc đã chốt (`D7`, `D8`):**

- EX05-BR01: mỗi đơn dùng tối đa `01` mã voucher (không cộng dồn nhiều voucher), xếp chồng được với tối đa `01` ưu đãi tự động `OrderThresholdPolicy` (đơn đạt ngưỡng tự động trừ thêm).
- EX05-BR02: hỗ trợ cả **`PERCENTAGE`** (phần trăm nguyên **`1..99`**, tùy chọn mức giảm trần tối đa `maxDiscountAmount > 0`) và **`FIXED_AMOUNT`** (tiền cố định `> 0` VND).
- EX05-BR03: voucher có mã duy nhất bất biến sau khi tạo (`trim().toUpperCase()`), trạng thái `active`, khoảng hiệu lực `validFrom < validTo` (`UTC+7`, hiển thị `dd/MM/yyyy HH:mm:ss`) và `minOrderAmount >= 0`. `MANAGER` có CRUD đầy đủ và bật/tắt (`/vouchers/**`); seed sẵn các voucher mẫu và `OrderThresholdPolicy` mặc định (`enabled = true`, đơn từ `500.000 đ` giảm `20.000 đ`).
- EX05-BR04: voucher chỉ hợp lệ khi `active = true`, `validFrom <= now <= validTo` (`UTC+7`), và tạm tính đạt `minOrderAmount`. Kiểm tra lại tại lúc xác nhận bằng dữ liệu máy chủ.
- EX05-BR05: `PERCENTAGE` = `min(floor(subtotal × rate / 100), maxDiscountAmount)` (nếu có trần); `OrderThresholdPolicy` xét ngưỡng trên **tạm tính gốc trước voucher** (`subtotal >= minOrderAmount`) và kẹp không âm; tổng thanh toán `= max(0, subtotal − totalDiscount)`. **Bỏ qua** không tạo `AppliedDiscount`/`ChargeLine` nếu khoản giảm sau khi kẹp bằng `0 VND`.
- EX05-BR06: mã không hợp lệ phải báo rõ lý do và chặn hoàn tất cho đến khi người dùng gỡ hoặc thay mã. Đổi giỏ hàng phải tính lại giá và điều kiện voucher.
- EX05-BR07: đơn `COMPLETED`/`CANCELED` lưu `subtotalAmount`, `appliedVoucherCode`, `appliedVoucherSnapshot` (`String`), `totalDiscountAmount`, `appliedDiscountsSummary` và các `ChargeLine` âm; thay đổi voucher hoặc `OrderThresholdPolicy` về sau không sửa đơn cũ.
- EX05-BR08: chưa giới hạn số lượt dùng, không gắn khách hàng và không quy đổi tiền mặt.

**Ví dụ kiểm chứng:** voucher `BONSAI10` giảm `10%`, ngưỡng `200.000 đ`, kèm `OrderThresholdPolicy` mặc định (`>= 500.000 đ` giảm `20.000 đ`). Giỏ `220.000 đ` + `BONSAI10` → giảm `22.000 đ`, thanh toán `198.000 đ`. Giỏ `600.000 đ` + `BONSAI10` → giảm `60.000 đ` (voucher) + `20.000 đ` (ngưỡng) = `80.000 đ`, thanh toán `520.000 đ`.

**Định hướng Decorator Pattern:** gói `com.oosd.bonsaicare.service.pricing` gồm `PriceCalculator`, `BaseOrderPriceCalculator`, `PricingDecorator`, `PercentageVoucherDecorator`, `FixedAmountVoucherDecorator`, `OrderThresholdDiscountDecorator` và `PricingPipelineFactory` (đọc `OrderThresholdPolicy` từ `OrderThresholdPolicyRepository`).

**Ca kiểm thử dự kiến:** đủ/thiếu ngưỡng; trần tối đa `maxDiscountAmount`; mã không tồn tại; hết/chưa đến hạn; vô hiệu; thay giỏ làm mất điều kiện; làm tròn xuống; xếp chồng `Voucher` + `OrderThresholdPolicy`; bỏ `ChargeLine` khi giảm `= 0 đ`; sửa `OrderThresholdPolicy` trực tiếp trên UI có hiệu lực ngay; bảo toàn đơn cũ; thanh toán thất bại lưu `CANCELED` tồn ròng `= 0`.

## 6. Luồng minh họa thống nhất

1. Quản lý đăng nhập, khai báo sản phẩm, ghi nhận nhập thêm số lượng hợp lệ (mã phiếu `GUID`), và quản lý Voucher / `OrderThresholdPolicy` tại `/vouchers`.
2. Nhân viên bán hàng đăng nhập, hoặc khách hàng mới tự đăng ký tài khoản `CUSTOMER` tại `/register` (`UC-AUT-02`, `D16`) rồi đăng nhập; tìm theo mã/tên hoặc dùng `EX-04` (loại cây / mục đích / nhóm hàng), xem giá và tồn.
3. Nhân viên (tại quầy) hoặc khách hàng (tự mua) thêm sản phẩm, sửa số lượng hoặc xóa dòng trong giỏ. Hệ thống chặn số lượng vượt tồn hiện tại, tính lại tạm tính và ưu đãi ngưỡng tự động.
4. Nếu sử dụng `EX-05`, hệ thống kiểm tra voucher và hiển thị tách bạch tạm tính, giảm voucher, giảm ngưỡng và tổng thanh toán.
5. Ngay tại `/cart`, người dùng chọn phương thức hợp lệ theo kênh (**`STAFF`/`MANAGER + STAFF`:** `CASH` nhập tiền khách đưa để tính tiền thối, `Thẻ tín dụng`, `Chuyển khoản QR`; **`CUSTOMER`:** `COD`, `Thẻ tín dụng`, `Chuyển khoản QR`, `Trả sau`), nhập/xác nhận dữ liệu tương ứng, chọn kết quả mô phỏng (Thành công mặc định / Giả lập thất bại) và nhấn xác nhận (`POST /sales/checkout` do `CartController` điều phối); máy chủ kiểm tra lại quyền (`STAFF` hoặc `CUSTOMER`), biến động giá (`PriceChangedException`), sản phẩm, số lượng, voucher, kênh & dữ liệu thanh toán (`PaymentProcessor` — Strategy Pattern, ném `InvalidPaymentException` `400` nếu sai) và khóa tồn `PESSIMISTIC_WRITE`.
6. Nếu hợp lệ và thanh toán mô phỏng thành công: lưu đơn `COMPLETED` (mã đơn `GUID`) kèm bản chụp thanh toán (`paymentMethodType`, `paymentStatus = PAID / PENDING_COD / DEFERRED`, `paymentReference`, `paymentDetailsSnapshot` — có `cashReceived`/`changeAmount` nếu `CASH`, `paymentDueDate` nếu `PAY_LATER`), giảm kho nhất quán, xóa giỏ và **chuyển hướng PRG (`302 → GET /orders/{orderId}`)** kèm thông báo thành công.
7. Nếu thanh toán mô phỏng thất bại (`simulateSuccess == false`): gọi `orderManagement.cancelOrder` trong cùng giao dịch (`OPEN → CANCELED`, biến động tồn ròng `= 0`), lưu đơn `CANCELED` (`paymentStatus = FAILED`) kèm `cancelReason`, giữ nguyên giỏ để người dùng thử lại.
8. Nhân viên (`STAFF` thuần) và khách hàng (`CUSTOMER`) tra cứu đơn của mình theo mã đơn hoặc trạng thái `COMPLETED`/`CANCELED`. Quản lý (`MANAGER` và `MANAGER + STAFF`) tra cứu toàn cửa hàng (chỉ đọc) và có thể tìm thêm theo tên đăng nhập người lập.
9. Nhánh lỗi kiểm tra/tồn kho/thanh toán: thiếu kho, hết hạn, ngừng kinh doanh, đổi giá giữa chừng, voucher không hợp lệ, lỗi nhập liệu hoặc sai kênh thanh toán → rollback nguyên tử, không lưu đơn, không trừ kho, giữ giỏ để điều chỉnh.

## 7. Đối chiếu đầu ra và bàn giao

| Tiêu chí TASK-1 | Nội dung đáp ứng | Trạng thái |
|---|---|---|
| Bối cảnh đúng đề tài 25 | Mục 1 | Đã soạn; hiện trạng được ghi là giả định |
| Tác nhân và mục tiêu | Mục 2 | Đã soạn |
| Giữ đủ FR-01–FR-12 | Mục 3.1 | Đã liệt kê đầy đủ |
| Giới hạn phạm vi | Mục 3.4 | Đã xác định |
| Giả định bổ sung | Mục 4.1 | Đã xác nhận khách hàng (`D1`–`D13`, 20/12/2026) |
| Thống nhất thuật ngữ | Mục 4.2 | Đã thống nhất cùng `T01`–`T08` |
| Hai mở rộng EX-04, EX-05 | Mục 5 | Đã chốt phạm vi đầy đủ (gồm `OrderThresholdPolicy` trong DB) |
| Thống nhất khách hàng (`/grill-me`) | Phiên 20/12/2026 & 21/12/2026 | Đã hoàn tất `D1`–`D13`; `D14` (khách tự mua), `D15` *(lịch sử: 04 phương thức Strategy Pattern, `STAFF` không thanh toán)*, `D16` (khách hàng tự đăng ký tài khoản `CUSTOMER`) và **`D17`** *(21/12/2026, cập nhật `D15`: khôi phục `STAFF` bán tại quầy, bổ sung `CASH` thành 05 phương thức tách theo kênh, 06 tài khoản seed hoạt động, `A-07` cho `STAFF` thuần & `CUSTOMER`, `t04_02` thuần miền nghiệp vụ và `SRS_BonsaiCare.md` tự đầy đủ nộp `D01`)* |

**Đối chiếu phạm vi.** Các bản Word tóm tắt bối cảnh. Khi triển khai và kiểm thử, dùng `T01`–`T03` cho quy tắc chi tiết và `T08` để truy vết yêu cầu.

## 8. Nguồn đối chiếu

1. “Đồ án kết thúc học phần - Salespoint Framework.pdf”, 14 trang: mục 3–10 về phạm vi, yêu cầu, UML và kiểm thử; mục 11–12 về sản phẩm nộp và mở rộng; mục 17 về giới hạn; mục 19, dòng 25 về bối cảnh cây cảnh.
2. “Báo cáo Đồ án Kết thúc Học phần - Phát triển Phần mềm Hướng đối tượng.pdf”, 10 trang: bố cục báo cáo và nội dung từng chương.
3. “Phiếu Đánh Giá Tổng Hợp Đồ Án Học Phần.pdf”, 4 trang: tiêu chí báo cáo, phần mềm, trình diễn và bảo vệ cá nhân.
4. Mô tả hiện tại của TASK-1 đã đọc ngày 13/12/2026: đầu ra, EX-04, EX-05, định hướng Decorator và yêu cầu cả ba thành viên thống nhất.

Tài liệu nguồn quy định tối đa hai mở rộng; lựa chọn cụ thể EX-04/EX-05 và định hướng Decorator đến từ ticket. Các quy tắc chi tiết bổ sung trong bản này là đề xuất của bản soạn, không gán thành yêu cầu nguyên văn của giảng viên.
