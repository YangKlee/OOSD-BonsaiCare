# BonsaiCare — Đặc tả yêu cầu phần mềm (SRS)

**Đề tài 25 · Quản lý cửa hàng sản phẩm chăm sóc cây cảnh · D01**

[Ngoài phạm vi](#out-of-scope) · [Bảng thuật ngữ](#glossary) · [Yêu cầu chức năng](#functional-requirements) · [Đặc tả ca sử dụng](#use-cases) · [Sơ đồ phân tích và thiết kế](#uml)

## 1. Giới thiệu

### 1.1. Mục đích

Cửa hàng đang theo dõi hàng hóa, tồn kho và đơn bán bằng các công cụ rời rạc. BonsaiCare tập trung các nghiệp vụ này vào một ứng dụng web để quản lý đối chiếu từng lần nhập, bán hàng, nhân viên tư vấn danh mục và theo dõi đơn hàng, còn khách hàng tự chọn sản phẩm, lập giỏ và thanh toán mô phỏng trên trình duyệt.

Tài liệu này xác định hành vi cần triển khai và kết quả dùng để nghiệm thu. Cấu trúc tham khảo [ISO/IEC/IEEE 29148:2018](https://www.iso.org/standard/72089.html). Các mã FR (chức năng), EX (mở rộng), BR (quy tắc nghiệp vụ) và NFR (phi chức năng) giữ theo hồ sơ dự án.

### 1.2. Phạm vi và giả định

- **Phạm vi** gồm quản lý sản phẩm, nhập kho, khách hàng tự đăng ký tài khoản (`D16`), **nhân viên bán tại quầy (`STAFF`, `MANAGER + STAFF`) song song với khách hàng tự mua (`CUSTOMER`)**, **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (`STAFF`: `CASH` tiền mặt tính tiền thối, `Thẻ tín dụng`, `Chuyển khoản QR`; `CUSTOMER`: `COD`, `Thẻ tín dụng`, `Chuyển khoản QR`, `Trả sau` — theo **Strategy Pattern**, quyết định `D15`, `D17`) và tra cứu đơn. Hai phần mở rộng được chọn là lọc sản phẩm theo đặc tính chăm sóc cây (`EX-04`) và áp dụng khuyến mãi (`EX-05`).
- **Quyền bán hàng và mua hàng (`D1`, `D14`, `D15`, `D17`):** Cả nhân viên (`ACT-02`, `STAFF`, gồm `MANAGER + STAFF`) bán tại quầy và khách hàng (`ACT-03`, `CUSTOMER` — tự đăng ký tại `/register` theo `D16` hoặc dùng tài khoản được cấp) đều lập giỏ hàng, áp voucher, chọn phương thức thanh toán mô phỏng hợp lệ theo kênh và xác nhận giao dịch trong `UC-SAL-01`. Chỉ **`MANAGER` thuần** bị chặn `403 Forbidden` tại `/cart/**` và `POST /sales/checkout`.
- Cửa hàng dùng **một kho** và bán theo đơn vị nguyên như túi, hộp, bao, cái hoặc bộ. Giá tính bằng đồng Việt Nam (VND), không tách thuế hay phụ phí.

<a id="out-of-scope"></a>

### 1.3. Ngoài phạm vi

- **Thanh toán trực tuyến và tích hợp bên thứ ba:** Không kết nối cổng thanh toán trực tuyến thật, ngân hàng, thẻ tín dụng thật, ví điện tử hoặc đơn vị giao hàng/vận chuyển thật. Tiền mặt tại quầy (`CASH`), thông tin người nhận và địa chỉ (`COD`), mã QR (`BANK_TRANSFER_QR`), thông tin thẻ (`CREDIT_CARD`) và hạn mức trả sau (`PAY_LATER`) chỉ vận hành ở mức mô phỏng cục bộ (`D15`, `D17`). Hệ thống chỉ mô phỏng đến bước chốt đơn hoàn tất (`COMPLETED`), **không** có luồng xác nhận đã thu hộ `COD` sau giao hàng hay tất toán khoản trả sau `PAY_LATER`.
- **Mở rộng quy mô và hạ tầng:** Không hỗ trợ nhiều chi nhánh hoặc nhiều kho (`A-01`), ứng dụng di động riêng, kiến trúc microservices hay đồng bộ dữ liệu với hệ thống bên ngoài.
- **Nghiệp vụ kho nâng cao và mua hàng:** Không quản lý nhiều lô/nhiều hạn sử dụng (FEFO) trên cùng một mã sản phẩm (`A-05`), không bán lẻ theo khối lượng tự do (`A-02`), không triển khai quy trình đặt mua từ nhà cung cấp, không hỗ trợ điều chỉnh giảm tồn kho thủ công và không có cảnh báo tồn kho thấp (`EX-03`).
- **Quản trị tài khoản và tương tác nâng cao:** Không hỗ trợ tự đăng ký vai trò nội bộ (`MANAGER`/`STAFF`), xác thực email/OTP thật, khôi phục mật khẩu qua email, đăng nhập mạng xã hội (OAuth2), chỉnh sửa hồ sơ/đổi mật khẩu trên web hay quản trị tài khoản qua giao diện `/users/**` (`D1`; khách hàng được tự đăng ký tài khoản `CUSTOMER` tại `/register` theo `D16`). Không có chương trình tích điểm, giới hạn lượt dùng voucher hay gắn voucher theo từng khách hàng (`EX05-BR08`), và không hỗ trợ tải lên ảnh sản phẩm (`A-12`, dữ liệu sản phẩm thuần chữ).
- **Kế toán, báo cáo và các mở rộng không chọn:** Không triển khai kế toán đầy đủ, thuế/phụ phí tách riêng (`A-04`) và các chức năng mở rộng ngoài `EX-04`, `EX-05` gồm: lọc đơn theo khoảng thời gian (`EX-01`), thống kê/báo cáo doanh thu (`EX-02`), cảnh báo sắp hết hàng (`EX-03`), hủy đơn sau hoàn tất (`EX-06`), in/xuất hóa đơn (`EX-07`) và nhật ký kiểm toán tổng quát (`EX-08`).

Các giới hạn trên không loại bỏ bất kỳ yêu cầu bắt buộc nào (`FR-01`–`FR-12`). Hệ thống vẫn hỗ trợ nhập thêm hàng kèm phiếu nhập đối chiếu (`FR-06`, khác với `EX-08`) và quản lý hạn sử dụng theo từng mã sản phẩm.

<a id="glossary"></a>

### 1.4. Bảng thuật ngữ

| Thuật ngữ / Viết tắt | Định nghĩa trong BonsaiCare |
|---|---|
| Sản phẩm (`BonsaiProduct`) | Một mặt hàng chăm sóc cây cảnh được định danh bằng mã riêng, quy cách đóng gói và đơn vị bán cụ thể. |
| Nhóm hàng (`ProductCategory`) | Phân loại chính của sản phẩm gồm 04 nhóm: phân bón, đất trồng, bình tưới và dụng cụ cắt tỉa. |
| Loại cây phù hợp (`PlantType`) | Danh sách chuẩn hóa (7 giá trị) xác định loại cây phù hợp; giá trị “Dùng chung” (`GENERAL`) khớp mọi loại cây và loại trừ lẫn nhau với các loại cây cụ thể. |
| Mục đích chăm sóc (`CarePurpose`) | Danh sách chuẩn hóa (6 giá trị) mô tả công dụng chăm sóc cây (bón dinh dưỡng, thay đất, tưới nước, cắt tỉa...) dùng cho bộ lọc `EX-04`. |
| Quy cách đóng gói (`packagingSpec`) | Khối lượng, thể tích hoặc kích thước đặc trưng của một đơn vị bán (ví dụ: túi 1 kg, bao 5 lít, bình 1 lít); khác quy cách phải tạo mã sản phẩm mới. |
| Ngừng kinh doanh (`INACTIVE`) | Trạng thái sản phẩm bị loại khỏi danh mục bán hàng và bị chặn nhập kho/thêm vào giỏ nhưng vẫn lưu trữ để bảo toàn lịch sử đơn hàng và phiếu nhập. |
| Tồn kho (`UniqueInventoryItem`) | Số lượng đơn vị nguyên hiện có thể bán của một mã sản phẩm trong kho duy nhất của cửa hàng. |
| Phiếu nhập (`StockReceipt`) | Chứng từ bất biến (mã phiếu `GUID` — chuẩn `UUID` 36 ký tự) ghi nhận một lần nhập thêm hàng gồm sản phẩm, số lượng nhập, tồn trước/sau, người nhập, thời điểm và ghi chú. |
| Giỏ hàng (`Cart`) | Danh sách tạm thời các sản phẩm, số lượng, mã voucher và mã tham chiếu QR (`GUID`) gắn với phiên đăng nhập của `STAFF` (gồm `MANAGER + STAFF`) hoặc `CUSTOMER`; không giữ chỗ tồn kho và tự xóa khi đăng xuất hoặc hết phiên. |
| Tạm tính (`subtotalAmount`) | Tổng thành tiền các dòng hàng (`đơn giá × số lượng`) trước khi áp dụng giảm giá. |
| Voucher (`Voucher`) | Mã giảm giá do quản lý cấu hình (`PERCENTAGE` tỷ lệ nguyên 1–99% có thể kèm trần, hoặc `FIXED_AMOUNT` tiền cố định), áp dụng tối đa 01 mã mỗi đơn hàng. |
| Ưu đãi theo ngưỡng (`OrderThresholdPolicy`) | Chính sách giảm giá tự động khi tạm tính gốc trước voucher đạt mức tối thiểu (mặc định bật: giảm 20.000 đồng từ 500.000 đồng), có thể xếp chồng cùng 01 voucher qua mẫu Decorator. |
| Tổng thanh toán (`payableTotal`) | Số tiền cuối cùng phải trả sau khi trừ các khoản giảm hợp lệ từ tạm tính (không âm, chính xác đến đồng VND). |
| Đơn hàng (`BonsaiOrder`) | Giao dịch bán tại quầy hoặc khách tự mua được lưu bền vững (mã đơn `GUID` — chuẩn `UUID` 36 ký tự), gồm trạng thái đơn (`OrderStatus`), dòng hàng, khuyến mãi và bản chụp thanh toán an toàn tại thời điểm bán. |
| Bản chụp (`Snapshot`) | Dữ liệu sao lưu cố định tại thời điểm lập đơn (mã, tên, quy cách, đơn giá dòng hàng qua `OrderItemSnapshot`; thông tin voucher; bản chụp thanh toán an toàn: `cashReceived`/`changeAmount` với `CASH`, chỉ 4 số cuối thẻ và không lưu CVV với `CREDIT_CARD`) nhằm bảo toàn lịch sử khi dữ liệu hiện tại thay đổi (`BR-08`). |
| Thanh toán mô phỏng (`PaymentStrategy`) | Cơ chế mô phỏng **05 phương thức thanh toán cục bộ tách chặt theo kênh** theo Strategy Pattern (`D15`, `D17`): kênh `STAFF`/`MANAGER + STAFF` gồm `CASH` (tiền mặt tính tiền thối), `CREDIT_CARD`, `BANK_TRANSFER_QR`; kênh `CUSTOMER` gồm `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`. |
| Vai trò (`Role`) | Phân quyền người dùng gồm `MANAGER` (quản lý cửa hàng — xem toàn bộ đơn), `STAFF` (nhân viên bán hàng — bán tại quầy và chỉ xem đơn mình lập) và `CUSTOMER` (khách hàng tự đăng ký qua `/register` theo `D16` — tự mua và chỉ xem đơn mình lập). |
| `FR` / `EX` / `BR` / `NFR` / `UC` / `TC` | Tiền tố mã truy vết trong hồ sơ dự án — lần lượt là Yêu cầu chức năng (*Functional Requirement*), Chức năng mở rộng (*Extension*), Quy tắc nghiệp vụ (*Business Rule*: `BR-*`, `BR-PRD-*`, `EX04-BR*`, `EX05-BR*`, `PAY-BR*`), Yêu cầu phi chức năng (*Non-Functional Requirement*), Ca sử dụng (*Use Case*) và Ca kiểm thử (*Test Case*). |
| `A-*` / `D*` | Mã quy ước cho Giả định hệ thống (`A-01`–`A-12`, xem mục 2.3) và Quyết định thiết kế/nghiệp vụ đã chốt (`D1`–`D17`) trong biên bản `T08`. |
| `CSRF` / `PRG` / `Luhn` | Thuật ngữ kỹ thuật dùng trong đặc tả — *Cross-Site Request Forgery* (mã bảo vệ biểu mẫu chống giả mạo yêu cầu), *Post/Redirect/Get* (chuyển hướng HTTP `302` sau thanh toán thành công để tránh gửi trùng đơn), và thuật toán kiểm tra tính hợp lệ chữ số của số thẻ tín dụng 16 số. |

## 2. Mô tả tổng quan

### 2.1. Tác nhân, mục tiêu và quyền hạn

| Mã | Tác nhân | Mục tiêu chính |
|---|---|---|
| — | Khách chưa đăng nhập (`isAnonymous()`) | Truy cập trang công khai `/`, `/login` và tự đăng ký tài khoản `CUSTOMER` tại `/register` (`UC-AUT-02`, `D16`). |
| `ACT-01` | Quản lý cửa hàng (`MANAGER`) | Quản trị danh mục sản phẩm (cả `ACTIVE` & `INACTIVE`), nhập hàng kèm phiếu nhập đối chiếu, cấu hình voucher & ưu đãi ngưỡng và theo dõi toàn bộ đơn hàng cửa hàng (chỉ đọc). |
| `ACT-02` | Nhân viên bán hàng (`STAFF`) | Tra cứu danh mục `ACTIVE`, lập giỏ, áp voucher, thực hiện bán hàng tại quầy bằng 03 phương thức mô phỏng (`CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`) và tra cứu các đơn do chính mình lập (`A-07`). |
| `ACT-03` | Khách hàng (`CUSTOMER`) | Tra cứu danh mục `ACTIVE`, lập giỏ, áp voucher, tự mua hàng bằng 04 phương thức mô phỏng (`COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`) và tra cứu các đơn do chính mình lập (`A-07`). |

| Nghiệp vụ | Quản lý thuần (`MANAGER`) | Nhân viên bán hàng (`STAFF`) | Khách hàng (`CUSTOMER`) |
|---|---|---|---|
| Tìm, lọc sản phẩm và xem tồn | Toàn bộ danh mục | Chỉ hàng đang kinh doanh | Chỉ hàng đang kinh doanh |
| Sửa danh mục, nhập kho, xem phiếu nhập | Có | Không | Không |
| Quản lý voucher và ưu đãi theo ngưỡng | Có | Không | Không |
| Lập giỏ, áp voucher, thanh toán mô phỏng | Không (`403`) | Bán tại quầy — 03 phương thức (`CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`) | Tự mua — 04 phương thức (`COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`) |
| Xem danh sách và chi tiết đơn | Toàn cửa hàng (chỉ đọc) | Chỉ đơn do mình lập (`A-07`) | Chỉ đơn do mình lập (`A-07`) |

Theo quyết định `D1` và `D17`, `MANAGER` không tự động kế thừa quyền `STAFF`: tài khoản `MANAGER` thuần bị chặn `403 Forbidden` tại `/cart/**` và `POST /sales/checkout`, trong khi tài khoản kiêm `MANAGER + STAFF` có cả quyền quản trị, quyền bán tại quầy (03 phương thức) và quyền xem toàn bộ đơn hàng cửa hàng. Theo quyết định `D16`, khách chưa đăng nhập được tự đăng ký tài khoản tại `/register` và máy chủ luôn gán cứng duy nhất vai trò `CUSTOMER`.

### 2.2. Giao diện và môi trường

Khách chưa đăng nhập thấy lối vào công khai `/login` và `/register` (`auth/register.html`) để đăng ký tài khoản khách hàng (`D16`). Mặc định sau khi đăng nhập, nhân viên và khách hàng vào `/catalog`, quản lý thuần vào `/products`, người kiêm quản lý và nhân viên vào `/`. Nhân viên (`STAFF`, `MANAGER + STAFF`) và khách hàng (`CUSTOMER`) đều thấy nút thêm vào giỏ tại `/catalog`, lối tắt `/cart` và khối chọn phương thức thanh toán mô phỏng hợp lệ theo kênh ngay trên `/cart`. Ứng dụng không kết nối cổng thanh toán bên ngoài.

Ứng dụng dùng Java 25, Spring Boot MVC, Salespoint, Thymeleaf và Bootstrap 5. Dữ liệu mặc định lưu trong tệp H2 tại `./data/bonsaicare`, có thể chuyển sang MySQL 8+. Hệ thống khởi tạo dữ liệu mẫu gồm sản phẩm, khuyến mãi và **sáu tài khoản hoạt động** (**một quản lý, hai nhân viên `staff1`/`staff2`, một kiêm nhiệm `MANAGER+STAFF` và hai khách hàng `customer1`/`customer2`**). Nhánh tài khoản vô hiệu hóa (`enabled = false`) được kiểm thử bằng kiểm thử tự động. Khởi động lại không tạo bản ghi trùng.

### 2.3. Danh mục giả định (`A-01` – `A-12`)

| Mã | Giả định hệ thống | Hệ quả chính |
|---|---|---|
| `A-01` | Một cửa hàng, một kho logic duy nhất | Không phân bổ tồn kho theo chi nhánh |
| `A-02` | Bán theo đơn vị nguyên đóng gói/cái | Không bán lẻ theo khối lượng tự do |
| `A-03` | Khác quy cách đóng gói phải tạo mã sản phẩm khác nhau | Mỗi mã có giá bán và tồn kho riêng |
| `A-04` | Giá bán bằng VND, số nguyên đồng `> 0` | Không tách thuế/phụ phí; không dùng số thực nhị phân |
| `A-05` | `Phân bón` bắt buộc hạn dùng, `Đất trồng` tùy chọn, dụng cụ bền `null`; tối đa 1 hạn/mã | Có tồn hoặc giao dịch thì khóa 4 trường (`D4`); hết hạn phải chuyển `INACTIVE` và tạo mã mới |
| `A-06` | Ngày hạn dùng là ngày cuối được bán theo `UTC+7` (`Asia/Ho_Chi_Minh`) | Quá hạn bị chặn mọi giao dịch nhập/bán; hiển thị `dd/MM/yyyy` |
| `A-07` | `STAFF` thuần và `CUSTOMER` chỉ xem đơn mình lập; `MANAGER` (gồm `MANAGER + STAFF`) xem toàn cửa hàng | Kiểm tra chủ đơn trên từng đơn chi tiết; khác chủ trả `HTTP 403` |
| `A-08` | Thanh toán mô phỏng 05 phương thức tách chặt theo kênh (`D15`, `D17`) | Không kết nối ngân hàng/thẻ/giao hàng thật; giả lập thất bại lưu `CANCELED` (`FAILED`), tồn ròng `= 0` |
| `A-09` | Lưu bền vững bằng H2 file/MySQL kèm bộ mẫu demo lũy đẳng | 06 tài khoản hoạt động mẫu, SP, voucher, `OrderThresholdPolicy` mặc định; tài khoản tự đăng ký lưu song song |
| `A-10` | Không giữ chỗ tồn kho khi chỉ thêm vào giỏ | Luôn kiểm tra lại kèm khóa `PESSIMISTIC_WRITE` khi chốt đơn |
| `A-11` | Không xóa cứng sản phẩm đã phát sinh giao dịch | Dùng ngừng kinh doanh (`INACTIVE`) để bảo toàn lịch sử |
| `A-12` | 7 loại cây (`GENERAL` độc lập), 6 mục đích chăm sóc chuẩn hóa | Dữ liệu sản phẩm thuần chữ (không tải lên ảnh) |

<a id="functional-requirements"></a>

## 3. Yêu cầu chức năng

Các yêu cầu chức năng dưới đây được đặc tả theo chuẩn **ISO/IEC/IEEE 29148:2018**: mỗi yêu cầu được tách đơn nhất (*singular*) với mã phân cấp duy nhất (`FR-XX.Y` hoặc `EX-XX.Y`, bảo toàn truy vết về mã gốc `FR-01`–`FR-12`, `EX-04`, `EX-05`), sử dụng động từ chuẩn tắc **“phải”** (*shall*) cho hành vi bắt buộc và **“không được”** (*shall not*) cho ràng buộc cấm, đồng thời nêu rõ điều kiện kích hoạt, kết quả kiểm chứng được và mã truy vết. Mức ưu tiên là **Bắt buộc** đối với `FR-01`–`FR-12` và **Mở rộng** đối với `EX-04`, `EX-05`.

### 3.1. Truy cập hệ thống và phân quyền (`FR-01`, `FR-02` — Bắt buộc)

| Mã | Tên yêu cầu | Đặc tả yêu cầu | Truy vết |
|---|---|---|---|
| `FR-01.1` | Tiếp nhận và kiểm tra đăng ký khách hàng | Tại `GET`/`POST /register` (kèm mã CSRF) cho khách chưa đăng nhập, hệ thống phải chuẩn hóa `username` và `email` sang chữ thường, kiểm tra định dạng dữ liệu, đối chiếu xác nhận mật khẩu theo mục 4 và kiểm tra tính duy nhất của cả `username` lẫn `email` (không phân biệt hoa thường, kể cả gửi đồng thời); nếu dữ liệu sai hoặc trùng `username`/`email`, hệ thống phải trả `HTTP 400`, báo rõ từng trường lỗi, giữ lại dữ liệu không nhạy cảm hợp lệ và xóa trắng hai ô mật khẩu. | `D16`, `UC-AUT-02`, `TC-REG-02` |
| `FR-01.2` | Tạo tài khoản khách hàng an toàn | Khi dữ liệu tại `POST /register` hợp lệ, hệ thống phải băm mật khẩu bằng BCrypt, tách `fullName` vào `firstname`/`lastname`, gán cứng duy nhất vai trò `CUSTOMER` ở trạng thái hoạt động (`enabled = true`) tại máy chủ (bỏ qua mọi tham số vai trò từ trình duyệt), lưu bền vững tài khoản và chuyển hướng PRG (`HTTP 302`) về `/login?registered`. | `D16`, `NFR-02`, `UC-AUT-02`, `TC-REG-01`, `TC-REG-05` |
| `FR-01.3` | Chuyển hướng người đã đăng nhập | Khi người dùng đã có phiên đăng nhập hợp lệ truy cập `GET`/`POST /register` hoặc `GET /login`, hệ thống phải chuyển hướng về trang đích mặc định theo vai trò tại mục 2.2 và không được tạo tài khoản mới. | `D16`, `UC-AUT-01`, `UC-AUT-02` |
| `FR-01.4` | Đăng nhập hệ thống | Khi người dùng gửi `POST /login` kèm mã CSRF hợp lệ với tên tài khoản và mật khẩu đúng của tài khoản đang hoạt động, hệ thống phải xác thực đối chiếu mật khẩu băm BCrypt, tái sinh phiên đăng nhập và chuyển hướng đến trang bảo vệ trước đó (nếu hợp lệ) hoặc trang đích mặc định theo mục 2.2. | `NFR-02`, `UC-AUT-01` |
| `FR-01.5` | Xử lý lỗi xác thực đăng nhập | Khi tên tài khoản hoặc mật khẩu đăng nhập không đúng, hệ thống phải từ chối tạo phiên và hiển thị thông báo lỗi chung tại `/login?error` mà không tiết lộ trường nào sai; khi thông tin đúng nhưng tài khoản bị vô hiệu hóa (`enabled = false`), hệ thống phải từ chối tạo phiên và hiển thị thông báo riêng tại `/login?disabled`. | `UC-AUT-01` |
| `FR-01.6` | Đăng xuất và kiểm soát hết phiên | Khi người dùng gửi `POST /logout` kèm mã CSRF hợp lệ, hệ thống phải hủy phiên đăng nhập (`HttpSession`), xóa ngữ cảnh xác thực, xóa dữ liệu giỏ phiên (nếu có) và chuyển hướng về `/login?logout`. Khi người dùng chưa đăng nhập hoặc hết phiên truy cập trang bảo vệ, hệ thống phải dừng xử lý nghiệp vụ và chuyển hướng về trang đăng nhập (`/login` hoặc `/login?expired`). | `UC-AUT-01`, `TC-CUS-05` |
| `FR-02.1` | Hiển thị giao diện theo vai trò | Hệ thống phải chỉ hiển thị các liên kết điều hướng và nút thao tác phù hợp với vai trò của tài khoản đang đăng nhập theo bảng quyền tại mục 2.1 và mục 2.2. | `BR-09`, `UC-AUT-01` |
| `FR-02.2` | Kiểm tra phân quyền phía máy chủ | Đối với mọi yêu cầu gửi tới máy chủ, kể cả khi người dùng truy cập trực tiếp bằng đường dẫn hoặc gửi biểu mẫu thủ công, hệ thống phải kiểm tra quyền ở cấp đường dẫn, cấp phương thức nghiệp vụ và quyền sở hữu theo từng đơn hàng theo mục 2.1; nếu tài khoản đã đăng nhập thiếu quyền, hệ thống phải trả `HTTP 403`, không tiết lộ dữ liệu và không được thay đổi trạng thái hệ thống. | `BR-09`, `A-07`, `NFR-03`, `TC-ORD-03`, `TC-CUS-04`, `TC-REG-05` |

### 3.2. Quản lý sản phẩm và tồn kho (`FR-03` – `FR-06` — Bắt buộc)

| Mã | Tên yêu cầu | Đặc tả yêu cầu | Truy vết |
|---|---|---|---|
| `FR-03.1` | Phạm vi xem danh mục theo vai trò | Khi người dùng đã đăng nhập mở danh mục hoặc chi tiết sản phẩm, hệ thống phải hiển thị toàn bộ danh mục (cả `ACTIVE` và `INACTIVE`) cho `MANAGER`, và chỉ hiển thị sản phẩm `ACTIVE` tại `/catalog` cho `STAFF` và `CUSTOMER` (trả `HTTP 404` nếu truy cập trực tiếp sản phẩm `INACTIVE`). | `BR-02`, `BR-09`, `D6`, `UC-PRD-02` |
| `FR-03.2` | Hiển thị thông tin sản phẩm | Đối với mỗi sản phẩm trên danh mục và màn hình chi tiết, hệ thống phải hiển thị mã, tên, nhóm hàng, quy cách đóng gói, đơn vị bán, giá bán (VND), loại cây phù hợp, mục đích chăm sóc, tình trạng hạn sử dụng (kèm nhãn cảnh báo nếu quá hạn) và số lượng tồn kho hiện tại. | `UC-PRD-02` |
| `FR-03.3` | Tìm kiếm sản phẩm theo mã hoặc tên | Khi người dùng nhập từ khóa tìm kiếm sản phẩm, hệ thống phải bỏ khoảng trắng hai đầu (`trim`) và trả về các sản phẩm trong phạm vi quyền có một phần mã hoặc tên trùng khớp không phân biệt hoa thường; nếu từ khóa rỗng, hệ thống phải trả về toàn bộ danh sách trong phạm vi quyền. | `UC-PRD-02`, `TC-CUS-01` |
| `FR-04.1` | Thêm mới sản phẩm | Khi `MANAGER` gửi dữ liệu tạo sản phẩm hợp lệ theo mục 4, hệ thống phải chuẩn hóa mã sản phẩm (bỏ khoảng trắng hai đầu, chuyển chữ hoa), kiểm tra mã duy nhất trên toàn danh mục (kể cả hàng `INACTIVE`), lưu sản phẩm ở trạng thái đang kinh doanh (`ACTIVE`) và khởi tạo tồn kho ban đầu bằng `0`. | `BR-PRD-01`..`08`, `D3`, `UC-PRD-01` |
| `FR-04.2` | Cập nhật thông tin sản phẩm | Khi `MANAGER` cập nhật sản phẩm hiện có, hệ thống phải khóa không cho thay đổi mã sản phẩm, khóa thêm 04 trường (`nhóm hàng`, `đơn vị bán`, `quy cách đóng gói`, `hạn sử dụng`) khi sản phẩm đã có tồn `> 0` hoặc đã phát sinh phiếu nhập/đơn hàng, và lưu thay đổi hợp lệ mà không làm thay đổi tồn kho hay dữ liệu đơn hàng cũ. | `BR-08`, `D4`, `UC-PRD-01` |
| `FR-04.3` | Ngừng kinh doanh và cấm xóa cứng sản phẩm | Khi `MANAGER` xác nhận ngừng kinh doanh một sản phẩm đang bán, hệ thống phải chuyển trạng thái sang `INACTIVE`, ẩn khỏi danh mục bán hàng, chặn nhập kho và chặn thêm vào giỏ/thanh toán, đồng thời giữ nguyên tồn kho và lịch sử giao dịch. Hệ thống không được cho phép xóa bản ghi sản phẩm khỏi cơ sở dữ liệu. | `BR-02`, `BR-08`, `UC-PRD-01` |
| `FR-04.4` | Mở bán lại sản phẩm có điều kiện | Khi `MANAGER` yêu cầu mở bán lại sản phẩm đang ở trạng thái `INACTIVE`, hệ thống phải kiểm tra lại tính hợp lệ và hạn sử dụng theo mục 4 (`expiryDate >= today` theo `UTC+7` nếu có hạn dùng); nếu hợp lệ thì chuyển sang `ACTIVE` và giữ nguyên tồn kho, nếu đã quá hạn thì phải từ chối mở bán lại. | `D3`, `D4`, `UC-PRD-01` |
| `FR-05.1` | Tra cứu và lọc tồn kho cho quản lý | Hệ thống phải cung cấp màn hình quản lý tồn kho cho `MANAGER` để tra cứu số lượng tồn hiện tại theo mã hoặc tên sản phẩm và lọc theo tình trạng `Tất cả`, `Còn hàng` (`tồn > 0`) hoặc `Hết hàng` (`tồn = 0`). | `BR-09`, `UC-INV-01` |
| `FR-05.2` | Hiển thị tồn kho và trạng thái hết hàng ở danh mục | Hệ thống phải hiển thị số lượng tồn hiện tại (chỉ đọc) cho `STAFF` và `CUSTOMER` tại danh mục sản phẩm và trong giỏ hàng. Khi sản phẩm có tồn bằng `0`, hệ thống phải hiển thị nhãn “Hết hàng” và khóa nút thêm vào giỏ đối với cả `STAFF` và `CUSTOMER`. | `UC-PRD-02`, `UC-INV-01`, `D17` |
| `FR-06.1` | Nhập thêm hàng và lưu phiếu nhập nguyên tử | Khi `MANAGER` nhập thêm hàng cho sản phẩm `ACTIVE` chưa quá hạn với số lượng nguyên dương (`> 0`) và ghi chú tối đa `255` ký tự, hệ thống phải khóa bản ghi tồn kho (`PESSIMISTIC_WRITE`), tăng tồn kho đúng bằng số lượng nhập và lưu một phiếu nhập mới (`receiptNumber` dạng `GUID` duy nhất ghi tồn trước, tồn sau, người nhập, thời điểm `UTC+7`, ghi chú) trong cùng một giao dịch. | `BR-01`, `BR-02`, `D5`, `D12`, `UC-INV-01`, `TC-INV-02` |
| `FR-06.2` | Hoàn tác khi nhập hàng lỗi | Khi yêu cầu nhập hàng vi phạm điều kiện kiểm tra (sản phẩm `INACTIVE`, quá hạn, số lượng `<= 0` hoặc ghi chú quá `255` ký tự) hoặc gặp lỗi lưu trữ, hệ thống phải hoàn tác toàn bộ giao dịch, giữ nguyên tồn kho và không được tạo phiếu nhập. | `BR-01`, `NFR-04`, `UC-INV-01` |
| `FR-06.3` | Tra cứu lịch sử phiếu nhập bất biến | Hệ thống phải cho phép `MANAGER` xem danh sách phiếu nhập theo thứ tự mới nhất trước và lọc theo mã (hoặc tên) sản phẩm. Hệ thống không được cho phép chỉnh sửa hoặc xóa phiếu nhập đã lưu. | `BR-09`, `UC-INV-01` |

### 3.3. Giỏ hàng và tính tiền (`FR-07`, `FR-08` — Bắt buộc)

| Mã | Tên yêu cầu | Đặc tả yêu cầu | Truy vết |
|---|---|---|---|
| `FR-07.1` | Quản lý phiên giỏ hàng và giới hạn vai trò | Hệ thống phải lưu giỏ hàng, mã voucher và mã tham chiếu chuyển khoản QR (`GUID`) theo phiên đăng nhập của tài khoản `STAFF` (gồm `MANAGER + STAFF`) hoặc `CUSTOMER`; khi đăng xuất hoặc hết phiên, hệ thống phải xóa toàn bộ dữ liệu này. Hệ thống phải từ chối mọi yêu cầu truy cập `/cart/**` từ **`MANAGER` thuần** với mã `HTTP 403`. | `BR-09`, `D1`, `D17`, `UC-SAL-01`, `TC-CUS-04`, `TC-CUS-05` |
| `FR-07.2` | Thêm sản phẩm và cộng dồn số lượng | Khi `STAFF` hoặc `CUSTOMER` thêm sản phẩm vào giỏ, hệ thống phải kiểm tra sản phẩm đang `ACTIVE`, chưa quá hạn và số lượng thêm nguyên dương (`> 0`); nếu sản phẩm đã có trong giỏ thì phải cộng dồn số lượng, và phải từ chối nếu sản phẩm hết hàng hoặc tổng số lượng sau cộng dồn vượt tồn kho hiện tại. | `BR-01`, `BR-02`, `D10`, `UC-SAL-01`, `TC-CUS-01` |
| `FR-07.3` | Cập nhật số lượng và xóa dòng hàng | Khi `STAFF` hoặc `CUSTOMER` đổi số lượng một dòng trong giỏ, hệ thống phải từ chối và giữ nguyên số lượng cũ nếu số lượng mới không phải số nguyên dương (`> 0`), sản phẩm không đủ điều kiện bán hoặc vượt tồn hiện tại. Khi xóa dòng hàng cuối hoặc làm trống giỏ, hệ thống phải loại bỏ dòng tương ứng và tự động gỡ mã voucher nếu giỏ trở nên rỗng. | `BR-01`, `D10`, `UC-SAL-01`, `TC-CUS-01` |
| `FR-07.4` | Không giữ chỗ tồn kho trong giỏ | Hệ thống không được giữ chỗ tồn kho hoặc làm giảm số lượng tồn trong `UniqueInventory` khi `STAFF` hoặc `CUSTOMER` thêm, cập nhật hoặc xóa sản phẩm trong giỏ hàng. | `A-10`, `BR-05`, `TC-CUS-01` |
| `FR-08.1` | Tính và hiển thị chi tiết giá trên máy chủ | Sau mỗi lần thay đổi giỏ hàng hoặc khuyến mãi của `STAFF` hoặc `CUSTOMER`, hệ thống phải tính lại trên máy chủ thành tiền từng dòng (`đơn giá × số lượng`), tạm tính (tổng các dòng trước giảm giá), từng khoản giảm giá theo mục 3.6 và tổng thanh toán không âm (chính xác đến đồng VND), đồng thời hiển thị tách bạch các khoản này trên giao diện giỏ hàng. | `BR-03`, `BR-04`, `EX-05`, `UC-SAL-01`, `TC-CUS-01` |
| `FR-08.2` | Bỏ qua giá và tổng tiền từ trình duyệt | Trong mọi thao tác tính tiền giỏ hàng và thanh toán, hệ thống phải truy xuất đơn giá hiện hành từ danh mục trên máy chủ và không được sử dụng bất kỳ giá bán, tiền giảm hay tổng tiền nào do trình duyệt gửi lên. | `BR-03`, `BR-04`, `UC-SAL-01` |

### 3.4. Mua hàng, thanh toán mô phỏng và tra cứu đơn (`FR-09` – `FR-12` — Bắt buộc)

| Mã | Tên yêu cầu | Đặc tả yêu cầu | Truy vết |
|---|---|---|---|
| `FR-09.1` | Chọn phương thức thanh toán theo kênh và gửi xác nhận | Trên `/cart`, hệ thống phải chỉ cho phép `STAFF` (gồm `MANAGER + STAFF`) chọn 01 trong **03 phương thức tại quầy** (`CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`) và `CUSTOMER` chọn 01 trong **04 phương thức tự mua** (`COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`), nhập dữ liệu tương ứng theo mục 3.6, chọn kết quả mô phỏng (mặc định thành công, có thể giả lập thất bại) và gửi `POST /sales/checkout` kèm mã CSRF; **`MANAGER` thuần** phải bị từ chối với `HTTP 403`. | `BR-09`, `D15`, `D17`, `UC-SAL-01`, `TC-PAY-08` |
| `FR-09.2` | Kiểm tra lại giỏ, giá và khuyến mãi khi chốt đơn | Khi nhận `POST /sales/checkout`, hệ thống phải kiểm tra lại từ dữ liệu nguồn trên máy chủ: giỏ không rỗng, số lượng từng dòng nguyên dương, sản phẩm còn `ACTIVE` và chưa quá hạn, đơn giá chưa đổi so với lúc thêm vào giỏ (nếu đổi giá thì phải dừng giao dịch, cập nhật giá mới và đánh giá lại ưu đãi để người dùng xác nhận lại), khuyến mãi còn hợp lệ, và tính lại tổng thanh toán. | `BR-01`..`BR-04`, `D10`, `UC-SAL-01` |
| `FR-09.3` | Kiểm tra kênh và dữ liệu thanh toán theo phương thức | Trước khi khóa tồn kho và tạo đơn, hệ thống phải kiểm tra **quyền chọn phương thức theo kênh** và dữ liệu đầu vào qua `PaymentProcessor.validate(...)` theo `PAY-BR01`..`PAY-BR06` tại mục 3.6 (kể cả `cashReceived >= payableTotal` đối với `CASH`, hoặc `STAFF` gửi `COD`/`PAY_LATER`, `CUSTOMER` gửi `CASH`); nếu không hợp lệ, hệ thống phải ném `InvalidPaymentException` (`HTTP 400`), giữ nguyên giỏ hàng cùng các trường hợp lệ trên biểu mẫu, không tạo đơn hàng và không thay đổi tồn kho. | `PAY-BR01`..`06`, `D15`, `D17`, `TC-PAY-02`, `TC-PAY-04`, `TC-PAY-06`, `TC-PAY-09`, `TC-PAY-10` |
| `FR-09.4` | Hoàn tất đơn khi thanh toán mô phỏng thành công | Khi dữ liệu/kênh, tồn kho hợp lệ và kết quả mô phỏng thành công (`simulateSuccess == true`), hệ thống phải chuyển trạng thái đơn `OPEN → PAID → COMPLETED`, ghi nhận trạng thái thanh toán tương ứng (`PAID`, `PENDING_COD` hoặc `DEFERRED`), xóa giỏ hàng, xóa mã voucher, làm mới mã tham chiếu QR phiên (`GUID` mới) và chuyển hướng PRG (`HTTP 302`) đến trang chi tiết đơn hàng vừa tạo. | `BR-10`, `D11`, `D15`, `D17`, `TC-PAY-01`, `TC-PAY-09`, `TC-CUS-02` |
| `FR-09.5` | Lưu đơn hủy khi thanh toán mô phỏng thất bại | Khi dữ liệu/kênh, tồn kho hợp lệ nhưng mô phỏng thanh toán thất bại (`simulateSuccess == false`), hệ thống phải lưu đơn ở trạng thái `CANCELED` (`paymentStatus = FAILED`) kèm lý do hủy, giữ nguyên tồn kho ròng (`= 0`), giữ nguyên giỏ hàng và thông báo thất bại để người dùng có thể thử lại bằng giao dịch mới. | `BR-10`, `D9`, `D15`, `TC-CUS-03` |
| `FR-10.1` | Lưu đơn hàng và bản chụp dòng hàng, khuyến mãi | Khi ghi nhận đơn hàng (`COMPLETED` hoặc `CANCELED`), hệ thống phải lấy người lập từ tài khoản `STAFF` (`MANAGER + STAFF`) hoặc `CUSTOMER` đang đăng nhập (bỏ qua mọi mã tài khoản từ trình duyệt), cấp mã đơn duy nhất dạng `GUID` và lưu bền vững bản chụp bất biến gồm dòng hàng (mã, tên, quy cách, đơn giá lúc bán, số lượng, thành tiền), tạm tính, thông tin voucher, từng khoản giảm và tổng thanh toán theo mục 4. | `BR-08`, `EX05-BR07`, `D11`, `D17`, `UC-SAL-01` |
| `FR-10.2` | Lưu bản chụp thanh toán an toàn | Khi ghi nhận đơn hàng, hệ thống phải lưu bản chụp thanh toán an toàn gồm `paymentMethodType`, `paymentStatus`, `paymentReference` (dạng `GUID`), `paymentDetailsSnapshot` (với `CASH` lưu `cashReceived` và `changeAmount` tính phía máy chủ) và `paymentDueDate` (nếu `PAY_LATER`) theo mục 3.6 và mục 4; đối với `CREDIT_CARD`, hệ thống phải chỉ lưu 4 số cuối dạng `**** **** **** XXXX` và không được lưu số thẻ đầy đủ hoặc mã CVV. | `PAY-BR03`, `PAY-BR06`, `NFR-02`, `D15`, `D17`, `TC-PAY-03`, `TC-PAY-09` |
| `FR-11.1` | Kiểm tra tồn kho toàn đơn (toàn bộ hoặc không gì cả) | Trước khi hoàn tất đơn hàng, hệ thống phải kiểm tra tồn kho khả dụng của toàn bộ dòng hàng trong đơn; nếu bất kỳ dòng nào thiếu tồn, hệ thống phải từ chối cả đơn hàng (kể cả những dòng còn đủ hàng), giữ nguyên giỏ hàng, không lưu đơn và không được trừ tồn kho. | `BR-05`, `BR-06`, `UC-SAL-01` |
| `FR-11.2` | Trừ tồn kho đúng một lần khi hoàn tất | Hệ thống phải trừ đúng số lượng bán của từng sản phẩm đúng một lần trong cùng giao dịch khi đơn hàng hoàn tất (`COMPLETED`), và không được làm giảm tồn kho đối với mọi giao dịch bị lỗi hoặc thanh toán mô phỏng thất bại. | `BR-07`, `NFR-04`, `TC-CUS-02`, `TC-CUS-03` |
| `FR-11.3` | Chống bán vượt khi giao dịch đồng thời | Khi nhiều giao dịch mua/bán hàng hoặc nhập kho tác động đồng thời lên cùng mã sản phẩm, hệ thống phải khóa bi quan (`PESSIMISTIC_WRITE`) các bản ghi tồn kho liên quan trước khi kiểm tra và cập nhật nhằm bảo đảm số lượng tồn kho không bao giờ âm (`>= 0`). | `BR-06`, `D12`, `TC-SAL-07` |
| `FR-12.1` | Xem danh sách đơn hàng theo quyền và phân trang | Hệ thống phải cho phép `MANAGER` (gồm `MANAGER + STAFF`) xem danh sách toàn bộ đơn hàng của cửa hàng (chỉ đọc) và chỉ cho phép **`STAFF` thuần và `CUSTOMER`** xem các đơn do chính tài khoản mình lập (`A-07`). Danh sách đơn phải được sắp xếp mới nhất trước và phân trang mặc định `20` đơn mỗi trang. | `BR-09`, `A-07`, `D17`, `UC-ORD-01` |
| `FR-12.2` | Tìm kiếm và lọc danh sách đơn hàng | Trong phạm vi đơn hàng được phép xem, hệ thống phải cho phép tìm kiếm theo mã đơn hàng và lọc theo trạng thái (`Tất cả`, `COMPLETED`, `CANCELED`); riêng **`MANAGER` (gồm `MANAGER + STAFF`)** phải được tìm kiếm thêm theo tên đăng nhập của người lập đơn. | `D11`, `D17`, `UC-ORD-01` |
| `FR-12.3` | Kiểm soát quyền truy cập chi tiết đơn hàng | Khi người dùng mở đường dẫn chi tiết một đơn hàng, hệ thống phải trả `HTTP 404` nếu mã đơn không tồn tại và phải trả `HTTP 403` (không tiết lộ nội dung đơn) nếu **`STAFF` thuần hoặc `CUSTOMER`** truy cập đơn của người khác. | `BR-09`, `A-07`, `NFR-03`, `D17`, `TC-ORD-03`, `TC-CUS-04` |
| `FR-12.4` | Hiển thị chi tiết đơn hàng chỉ đọc | Khi người dùng có quyền hợp lệ xem chi tiết đơn hàng, hệ thống phải hiển thị ở chế độ chỉ đọc thông tin người lập, thời điểm (`dd/MM/yyyy HH:mm:ss`, `UTC+7`), bản chụp thanh toán an toàn, các dòng hàng bản chụp, từng khoản giảm giá, tổng thanh toán và lý do hủy (nếu đơn ở trạng thái `CANCELED`). | `BR-08`, `PAY-BR06`, `UC-ORD-01` |

### 3.5. Chức năng mở rộng — Lọc sản phẩm và khuyến mãi (`EX-04`, `EX-05` — Mở rộng)

| Mã | Tên yêu cầu | Đặc tả yêu cầu | Truy vết |
|---|---|---|---|
| `EX-04.1` | Lọc sản phẩm kết hợp nhiều tiêu chí | Trên danh mục (`/catalog` và `/products`), hệ thống phải cho phép kết hợp từ khóa (mã/tên) với các bộ lọc `Nhóm hàng`, `Loại cây phù hợp` và `Mục đích chăm sóc` theo phép `AND`, chỉ trả về các sản phẩm trong phạm vi quyền thỏa đồng thời mọi tiêu chí đã chọn. | `EX04-BR01`, `EX04-BR04`, `D6`, `UC-PRD-02`, `TC-PRD-10` |
| `EX-04.2` | Khớp loại cây “Dùng chung” khi lọc | Khi người dùng lọc theo một loại cây cụ thể, hệ thống phải xem sản phẩm gắn loại cây “Dùng chung” (`GENERAL`) là khớp với loại cây đã chọn, nhưng vẫn bắt buộc sản phẩm đó thỏa mãn các tiêu chí còn lại (`Nhóm hàng`, `Mục đích chăm sóc`, từ khóa và phạm vi trạng thái theo vai trò). | `EX04-BR02`, `D6`, `UC-PRD-02`, `TC-PRD-10` |
| `EX-04.3` | Xử lý kết quả lọc rỗng và đặt lại bộ lọc | Khi không có sản phẩm nào khớp tổ hợp tìm kiếm và bộ lọc, hệ thống phải thông báo rõ ràng không có kết quả và giữ nguyên các tiêu chí đang chọn. Hệ thống phải cung cấp thao tác **Đặt lại** để xóa toàn bộ từ khóa và bộ lọc về mặc định theo vai trò. | `EX04-BR03`, `UC-PRD-02` |
| `EX-05.1` | Quản lý cấu hình voucher | Hệ thống phải chỉ cho phép `MANAGER` xem danh sách, tạo mới, sửa thông số (không được sửa mã voucher sau khi tạo) và bật hoặc tắt voucher theo mục 4; mọi thay đổi hợp lệ phải có hiệu lực ngay cho các giao dịch mới và không được làm thay đổi số tiền trên các đơn hàng đã lưu. | `EX05-BR03`, `EX05-BR07`, `BR-09`, `D8`, `UC-VCH-01` |
| `EX-05.2` | Cấu hình ưu đãi tự động theo ngưỡng | Hệ thống phải chỉ cho phép `MANAGER` bật/tắt và chỉnh sửa chính sách ưu đãi tự động theo ngưỡng đơn hàng (`tên`, `ngưỡng tối thiểu >= 0`, `số tiền giảm > 0` khi bật) ngay trên màn hình quản lý khuyến mãi, lưu bền vững và áp dụng ngay cho các lần tính tiền tiếp theo. | `BR-09`, `D8`, `UC-VCH-01` |
| `EX-05.3` | Áp dụng, gỡ và thay thế voucher trong giỏ | Hệ thống phải cho phép `STAFF` (`MANAGER + STAFF`) và `CUSTOMER` áp dụng tối đa `01` mã voucher hợp lệ cho mỗi giỏ hàng, đồng thời xếp chồng tự động với tối đa `01` ưu đãi theo ngưỡng nếu đủ điều kiện theo mục 3.6; hệ thống phải cho phép gỡ mã hoặc thay bằng mã khác trước khi xác nhận giao dịch. | `EX05-BR01`, `EX05-BR05`, `D15`, `D17`, `UC-SAL-01`, `TC-VCH-04` |
| `EX-05.4` | Kiểm tra lại khuyến mãi khi đổi giỏ và thanh toán | Hệ thống phải kiểm tra lại trạng thái bật, thời hạn hiệu lực và ngưỡng đơn tối thiểu của voucher mỗi khi giỏ hàng thay đổi và lúc xác nhận `POST /sales/checkout`; nếu mã không hợp lệ hoặc người dùng nhập thêm mã thứ hai, hệ thống phải nêu rõ lý do và chặn thanh toán cho đến khi khách hàng gỡ mã lỗi hoặc thay bằng mã hợp lệ. | `EX05-BR04`, `EX05-BR06`, `UC-SAL-01` |

### 3.6. Quy tắc nghiệp vụ, tính tiền, thanh toán mô phỏng và chuyển trạng thái

**10 Quy tắc nghiệp vụ nền tảng (`BR-01` – `BR-10`, bám sát Đề bài gốc Mục 6):**

| Mã | Quy tắc nghiệp vụ |
|---|---|
| `BR-01` | Số lượng trong giỏ hàng (`FR-07`) và phiếu nhập kho (`FR-06`) phải là số nguyên dương (`> 0`, `Metric.UNIT`). |
| `BR-02` | Không được bán sản phẩm đã ngừng kinh doanh (`INACTIVE`), kiểm tra tại 03 lớp (danh mục `/catalog`, giỏ hàng, chốt đơn). |
| `BR-03` | Giá bán niêm yết (`> 0`) và số lượng phải được máy chủ đọc lại và kiểm tra trước khi hoàn tất giao dịch (ném `PriceChangedException` `409` nếu giá đổi khi đang trong giỏ). |
| `BR-04` | Tổng tiền, thành tiền dòng, giảm giá và tiền thối (`CASH`) phải tính hoàn toàn ở máy chủ; bỏ qua giá trị từ trình duyệt. |
| `BR-05` | Phải kiểm tra tồn kho khả dụng cho toàn bộ dòng hàng trước khi hoàn tất giao dịch (`A-10`). |
| `BR-06` | Thiếu tồn ở bất kỳ dòng nào phải từ chối toàn đơn; khóa `PESSIMISTIC_WRITE` chống bán vượt đồng thời (`tồn >= 0`). |
| `BR-07` | Chỉ đơn hoàn tất (`COMPLETED`) mới trừ tồn kho 1 lần; lỗi kiểm tra/sai kênh/thanh toán thất bại không làm giảm tồn kho ròng. |
| `BR-08` | Đơn đã lưu giữ bất biến bản chụp dòng hàng, voucher, giảm giá và thanh toán an toàn kể cả khi dữ liệu hiện tại thay đổi. |
| `BR-09` | Kiểm soát phân quyền máy chủ 3 lớp cho toàn bộ chức năng, kể cả quyền sở hữu đơn (`A-07`, `D17`). |
| `BR-10` | Vòng đời đơn hàng dùng `OrderStatus` của Salespoint 11.0.0 (`OPEN → PAID → COMPLETED` hoặc `OPEN → CANCELED`). |

> **Nhóm quy tắc mở rộng theo phân hệ (đặc tả chi tiết tại `T01`–`T02`):** `BR-PRD-01`..`08` (mã SP duy nhất/bất biến, giá nguyên dương, cấm xóa cứng, hạn sử dụng theo nhóm `D3`, khóa 4 trường `D4`, quá hạn `UTC+7`); `EX04-BR01`..`05` (lọc `AND`, `GENERAL` khớp mọi loại cây, `/catalog/{inactiveId}` trả `404`); `EX05-BR01`..`08` (1 voucher + 1 ưu đãi ngưỡng, `%` `1..99` có trần / `FIXED_AMOUNT`, `code` bất biến, `validTo > validFrom`, bỏ dòng `0 đ`); `PAY-BR01`..`06` (05 phương thức tách chặt theo kênh, ràng buộc dữ liệu, không lưu full số thẻ/CVV, tách lỗi `400` khỏi `CANCELED`/`FAILED`).

**Điều kiện nhập và bán (`BR-01`, `BR-02`):** Hệ thống phải yêu cầu số lượng nhập và bán là số nguyên dương (`> 0`). Hệ thống phải chỉ cho phép nhập kho, thêm vào giỏ và xác nhận bán khi sản phẩm đang ở trạng thái `ACTIVE` và chưa quá hạn sử dụng (`expiryDate >= today` theo `UTC+7`, nếu có hạn dùng). Sản phẩm đã quá hạn phải hiển thị nhãn cảnh báo và bị chặn mọi giao dịch dù vẫn còn tồn kho.

**Thứ tự tính tiền (`EX-05`):**

1. **Xét voucher.** Mã phải đang bật, còn hiệu lực tại thời điểm áp dụng (kể cả hai đầu mốc) và tạm tính phải đạt mức tối thiểu. Nếu mã không hợp lệ hoặc có mã thứ hai, hệ thống phải báo lý do và chặn thanh toán đến khi người dùng gỡ hoặc thay mã.
2. **Giảm theo voucher.** Với tỷ lệ nguyên từ `1%` đến `99%`, hệ thống phải tính trên tạm tính, làm tròn xuống đến đồng rồi áp trần nếu có. Với voucher tiền cố định, mức giảm tối đa phải bằng tạm tính.
3. **Giảm theo ngưỡng.** Nếu chính sách đang bật và **tạm tính trước khi trừ voucher** đạt ngưỡng, hệ thống phải giảm thêm tối đa bằng số tiền còn lại. Hệ thống không được ghi khoản giảm bằng `0` và không được hoàn tiền thừa.

> Ví dụ, giỏ 500.000 đồng được giảm 10% bằng voucher, còn 450.000 đồng. Đơn vẫn đạt ngưỡng 500.000 đồng nên được giảm thêm 20.000 đồng. Số phải trả là **430.000 đồng**.

**Quy tắc 05 phương thức thanh toán mô phỏng tách chặt theo kênh (`PAY-BR01`..`PAY-BR06`, `D15`, `D17`):**

Gửi phương thức sai kênh (`STAFF`/`MANAGER + STAFF` gửi `COD`/`PAY_LATER`, hoặc `CUSTOMER` gửi `CASH`) bị máy chủ từ chối bằng `InvalidPaymentException` (`HTTP 400`).

| Phương thức (`PaymentMethodType`) | Kênh áp dụng | Dữ liệu đầu vào & Ràng buộc kiểm tra | Trạng thái thanh toán khi thành công | Bản chụp an toàn lưu trên `BonsaiOrder` |
|---|---|---|---|---|
| `CASH` (Tiền mặt tại quầy) | Chỉ `STAFF` / `MANAGER + STAFF` | `cashReceived` nguyên đồng VND `>= payableTotal` (máy chủ tự tính `changeAmount = cashReceived - payableTotal`) | `PAID` | `paymentReference` (`GUID`), `cashReceived`, `changeAmount` |
| `COD` (Thanh toán khi nhận hàng) | Chỉ `CUSTOMER` | Họ tên nhận (2–100), SĐT (10–11 số bắt đầu `0`), địa chỉ (5–255) | `PENDING_COD` | `paymentReference` (`GUID`), người nhận/SĐT/địa chỉ |
| `CREDIT_CARD` (Thẻ tín dụng) | Cả `STAFF` và `CUSTOMER` | Số thẻ 16 số (Luhn), tên chủ thẻ (2–100 ký tự, không chỉ khoảng trắng), `MM/YY` chưa hết hạn, CVV 3–4 số | `PAID` | `paymentReference` (`GUID`), chỉ **`**** **** **** XXXX`**, tên chủ thẻ, `MM/YY` (**không lưu full số thẻ/CVV**) |
| `BANK_TRANSFER_QR` (Chuyển khoản QR) | Cả `STAFF` và `CUSTOMER` | Hiển thị QR mock (SVG/Canvas cục bộ); xác nhận đã CK và khớp `qrTransferReference` (`GUID`) của phiên | `PAID` | `paymentReference` (`GUID`), mã GD & nội dung chuyển khoản |
| `PAY_LATER` (Mua trước trả sau) | Chỉ `CUSTOMER` | Kỳ hạn `14` hoặc `30` ngày, đồng ý điều khoản, `payableTotal <= 5.000.000 VND` | `DEFERRED` | `paymentReference` (`GUID`), kỳ hạn & `paymentDueDate` (`dd/MM/yyyy`) |

**Trạng thái đơn hàng, thanh toán và tồn kho (`BR-10`):** `OPEN` và `PAID` là trạng thái trung gian bắt buộc của Salespoint 11.0.0 (`Order.complete()` kiểm tra `isPaid()`), không xuất hiện trong lịch sử. `BonsaiOrder.paymentStatus` tách bạch trạng thái thanh toán nghiệp vụ:

| Tình huống | Đơn hàng (`OrderStatus`) | Thanh toán (`PaymentStatus`) | Tồn kho | Giỏ hàng và phản hồi |
|---|---|---|---|---|
| Lỗi kiểm tra / đổi giá / sai kênh hoặc dữ liệu thanh toán (`InvalidPaymentException` `400`) / thiếu tồn | Không lưu đơn | — | Không đổi | Giữ giỏ & trường hợp lệ trên form, báo nguyên nhân |
| Dữ liệu hợp lệ, giả lập thất bại (`simulateSuccess == false`) | `OPEN → CANCELED`, lưu lý do | `FAILED` | Không đổi (tồn ròng `= 0`) | Giữ giỏ, báo thất bại và cho thử lại bằng giao dịch mới |
| Dữ liệu hợp lệ, giả lập thành công (`simulateSuccess == true`) | `OPEN → PAID → COMPLETED` | `PAID` / `PENDING_COD` / `DEFERRED` | Trừ toàn bộ số lượng 1 lần | Xóa giỏ, mã voucher, làm mới mã QR; mở chi tiết đơn (PRG) |

## 4. Dữ liệu và ràng buộc

Mã sản phẩm và mã voucher dài 3–30 ký tự, gồm chữ, số, dấu gạch ngang hoặc gạch dưới. Hệ thống phải bỏ khoảng trắng hai đầu, chuyển thành chữ hoa và kiểm tra tính duy nhất trong từng loại mã. Không được sửa mã sau khi tạo. Các mã chứng từ và giao dịch hệ thống tự sinh (`receiptNumber` phiếu nhập, `orderCode` đơn hàng, `paymentReference` thanh toán và `qrTransferReference` chuyển khoản QR) đều dùng định dạng `GUID` (`UUID` chuẩn RFC 4122, 36 ký tự, duy nhất và bất biến sau khi tạo).

| Dữ liệu | Nội dung và điều kiện |
|---|---|
| Tài khoản khách hàng (`D16`) | `username` dài 4–30 ký tự (`[a-z0-9_-]`), bỏ khoảng trắng hai đầu, chuyển chữ thường và duy nhất toàn hệ thống (không phân biệt hoa thường). `fullName` dài 2–100 ký tự (tách vào `firstname`/`lastname`; nếu chỉ 1 từ thì lưu `firstname = fullName`, `lastname = ""`). `email` đúng định dạng, tối đa 150 ký tự, chuẩn hóa chữ thường và **duy nhất toàn hệ thống** (không phân biệt hoa thường, khớp `USER_ACCOUNT.email <<UK>>` trong ERD; trùng ném `DuplicateEmailException`, `HTTP 400`). `password` dài 8–64 ký tự (không chỉ khoảng trắng), băm BCrypt và khớp `confirmPassword`. Máy chủ luôn gán cứng vai trò `CUSTOMER` và `enabled = true`. |
| Sản phẩm | Mã, tên (2–150 ký tự), nhóm hàng, đơn vị bán, quy cách (2–100 ký tự), giá nguyên dương, trạng thái, ít nhất một loại cây và một mục đích chăm sóc. Nếu chọn “Dùng chung” thì không chọn thêm loại cây cụ thể. |
| Hạn sử dụng | Bắt buộc với phân bón, tùy chọn với đất trồng, không áp dụng cho bình tưới và dụng cụ cắt tỉa. Ngày ghi trên sản phẩm là ngày cuối được phép bán. Không cho tạo ở trạng thái đang bán hoặc mở bán lại hàng quá hạn. |
| Quy cách và lô hàng | Mỗi mã có một quy cách và tối đa một hạn dùng. Khác quy cách hoặc hạn dùng phải tạo mã mới. Khi tồn lớn hơn 0 hoặc đã có phiếu nhập hay đơn hàng, không cho sửa nhóm hàng, đơn vị bán, quy cách và hạn dùng. |
| Phiếu nhập | Mã duy nhất dạng `GUID` (`UUID` 36 ký tự tự sinh phía máy chủ), mã và tên hàng lúc nhập, số lượng nhập, tồn trước và sau, người nhập, thời điểm và ghi chú tùy chọn tối đa 255 ký tự. |
| Khuyến mãi | Voucher có mã, loại và mức giảm, trần tùy chọn cho tỷ lệ, mức đơn tối thiểu, trạng thái và khoảng hiệu lực. Thời điểm kết thúc phải sau thời điểm bắt đầu. Chính sách theo ngưỡng có tên, trạng thái, ngưỡng (`>= 0`) và số tiền giảm (`> 0` khi bật). Mặc định bật mức giảm 20.000 đồng từ 500.000 đồng. Mức giảm cố định và trần (nếu áp dụng) phải dương. |
| Đơn hàng | Mã duy nhất dạng `GUID` (`UUID` 36 ký tự tự sinh phía máy chủ), người lập (`STAFF`/`MANAGER + STAFF` hoặc `CUSTOMER`), thời điểm, trạng thái đơn, **phương thức thanh toán (`CASH`/`COD`/`CREDIT_CARD`/`BANK_TRANSFER_QR`/`PAY_LATER`), trạng thái thanh toán (`PAID`/`PENDING_COD`/`DEFERRED`/`FAILED`), mã tham chiếu (`GUID`), bản chụp thanh toán an toàn (`cashReceived`/`changeAmount` nếu `CASH`; chỉ 4 số cuối thẻ, không CVV nếu `CREDIT_CARD`) và hạn trả sau nếu có**, lý do hủy nếu có, tạm tính, mã và điều kiện voucher đã áp dụng, từng khoản giảm, tổng giảm và số phải trả. Mỗi dòng lưu mã, tên, quy cách, đơn giá lúc bán, số lượng và thành tiền. |

## 5. Yêu cầu phi chức năng

| Mã | Tiêu chí kiểm tra |
|---|---|
| NFR-01 | Giao diện và thông báo bằng tiếng Việt. Biểu mẫu chỉ rõ trường lỗi, giữ dữ liệu hợp lệ. Trang lỗi không lộ chi tiết kỹ thuật. Dùng được ở chiều rộng 768 và 1.280 pixel. Từ trang chủ, vào mỗi chức năng chính trong tối đa 3 lần nhấp. |
| NFR-02 | Băm mật khẩu bằng BCrypt (cả tài khoản mẫu và tài khoản khách tự đăng ký `D16`), gán cứng vai trò `CUSTOMER` khi tự đăng ký để chống leo thang đặc quyền, bảo vệ cookie phiên bằng `HttpOnly`, chống giả mạo yêu cầu (CSRF) cho mọi thao tác thay đổi dữ liệu nghiệp vụ và **không lưu số thẻ đầy đủ/CVV** (`PAY-BR03`). Không lưu mật khẩu thật hoặc khóa bí mật trong Git. |
| NFR-03 | Kiểm tra quyền tại đường dẫn, thao tác nghiệp vụ và từng đơn hàng. Truy cập trái quyền sau đăng nhập phải trả HTTP 403, không tiết lộ dữ liệu hoặc thay đổi hệ thống. Mã đơn không tồn tại trả HTTP 404. |
| NFR-04 | Giữ dữ liệu đã lưu qua lần khởi động lại. Nhập kho và bán hàng phải cập nhật đầy đủ hoặc hoàn tác toàn bộ khi lỗi. Tính tiền chính xác đến đồng. Dùng giờ Việt Nam (UTC+7), hiển thị ngày theo `dd/MM/yyyy` và thời điểm theo `dd/MM/yyyy HH:mm:ss`. |
| NFR-05 | Tách giao diện, xử lý nghiệp vụ và lưu trữ. Dùng các mô-đun danh mục, kho, đơn hàng và tài khoản của Salespoint. Dùng mẫu **Decorator** để kết hợp các khoản giảm giá và mẫu **Strategy** cho **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (`D15`, `D17`). |
| NFR-06 | Trên máy có JDK 25 và kết nối tải thư viện, người dùng phải chạy được ứng dụng và kiểm thử theo README bằng Maven Wrapper, không sửa mã nguồn. Hướng dẫn phải nêu cấu hình H2, MySQL và tài khoản mẫu. |
| NFR-07 | Tự động kiểm thử phân quyền, sản phẩm, số lượng, tính tiền, khuyến mãi, tồn kho và đơn hàng. Mục tiêu là toàn bộ ca kiểm thử nghiệp vụ đạt và bao phủ ít nhất 75% số dòng mã ở tầng dịch vụ. |

## 6. Kiểm chứng và truy vết

Các tình huống sau dùng để nghiệm thu. Mã TC dẫn đến ca kiểm thử chi tiết trong tài liệu nguồn.

| Ca kiểm thử | Thao tác | Kết quả mong đợi |
|---|---|---|
| TC-PRD-10 · EX-04 | Lọc cây bonsai, mục đích cắt tỉa và nhóm dụng cụ cắt tỉa | Kết quả gồm cả dụng cụ “Dùng chung” phù hợp và loại trừ sản phẩm sai nhóm hoặc mục đích. |
| TC-INV-02 · FR-06 | Nhập thêm 50 đơn vị khi tồn là 10 | Tồn mới là 60. Phiếu nhập ghi đúng tồn trước và sau. |
| TC-VCH-04 · EX-05 | Giỏ 600.000 đồng, voucher 10% trần 50.000 đồng, giảm thêm 20.000 đồng từ ngưỡng 500.000 đồng | Tổng giảm 70.000 đồng, phải trả 530.000 đồng. |
| TC-SAL-02 · FR-07, BR-01 | Thêm/sửa số lượng giỏ hàng là `0`, `-1`, `1.5`; hoặc chốt đơn khi giỏ rỗng | Từ chối, giữ nguyên số lượng cũ, báo lỗi số nguyên dương hoặc giỏ rỗng; không tạo đơn, không trừ kho. |
| TC-SAL-05 · FR-09, FR-11, BR-05 | Đơn luồng: thêm `5` khi tồn `3`; hoặc tồn giảm xuống `< 5` sau khi đã thêm vào giỏ | Giỏ chặn cứng vượt tồn; nếu tồn giảm giữa chừng thì từ chối toàn đơn, giữ giỏ và không trừ tồn. |
| TC-SAL-07 · FR-11 | Hai nhân viên (`staff1`, `staff2`) hoặc hai khách hàng (`customer1`, `customer2`) cùng mua/bán đơn vị cuối cùng, cả hai chọn thanh toán thành công | Đúng một đơn hoàn tất, tồn bằng 0. Giỏ còn lại được giữ để sửa. |
| TC-ORD-03 · FR-02, FR-12 | `staff1` (`STAFF` thuần) mở đơn của `staff2`, hoặc `customer1` mở trực tiếp đơn của `customer2` | Trả HTTP 403 và không hiển thị nội dung đơn. |
| TC-PAY-01 · FR-09, D15 | Khách thanh toán `COD` với họ tên, SĐT `0901234567`, địa chỉ hợp lệ | Đơn `COMPLETED`, `paymentStatus = PENDING_COD`, `paymentReference` dạng `GUID`, trừ tồn 1 lần. |
| TC-PAY-03 · FR-09, D15 | `STAFF` hoặc `CUSTOMER` thanh toán `CREDIT_CARD` hợp lệ (Luhn, tên chủ thẻ, còn hạn, CVV) hoặc sai Luhn/hết hạn (`TC-PAY-04`) | Hợp lệ → `COMPLETED`, `PAID`, chỉ lưu `**** **** **** XXXX`; sai → `400`, `0` đơn, `0` trừ tồn. |
| TC-PAY-05 · FR-09, D15 | `STAFF` hoặc `CUSTOMER` thanh toán `BANK_TRANSFER_QR` chưa xác nhận / đúng mã phiên | Chưa xác nhận → `400`; đúng mã phiên → `COMPLETED`, `PAID`, `paymentReference` dạng `GUID`. |
| TC-PAY-06 · FR-09, D15 | Khách thanh toán `PAY_LATER` `300k` (30 ngày) và `5.100k` (> hạn mức `5.000k`) | `300k` → `COMPLETED`, `DEFERRED`, lưu `paymentDueDate`; `5.100k` → `400`, `0` trừ tồn. |
| TC-PAY-08 · FR-02, D17 | `MANAGER` thuần gọi `/cart` hoặc `POST /sales/checkout`; `STAFF` và `MANAGER + STAFF` thực hiện bán tại quầy | `MANAGER` thuần trả `403`; `STAFF` và `MANAGER + STAFF` được phép bán tại quầy. |
| TC-PAY-09 · FR-09, D17 | `STAFF` thanh toán `CASH` đơn `300k` với `cashReceived = 500k` và thử `200k` (thiếu tiền) | `500k` → `COMPLETED`, `PAID`, lưu `cashReceived = 500k`, `changeAmount = 200k`; `200k` → `400`, `0` đơn, `0` trừ tồn. |
| TC-PAY-10 · FR-09, D17 | `STAFF`/`MANAGER + STAFF` gửi `COD`/`PAY_LATER`; `CUSTOMER` gửi `CASH` | 100% trả `InvalidPaymentException` (`400`), `0` đơn, `0` trừ tồn, giữ giỏ. |
| TC-CUS-01 · FR-03, FR-07, FR-08 | `STAFF` hoặc `CUSTOMER` thêm hai lần cùng mã còn hàng, sửa số lượng, xóa một dòng | Giỏ cộng dồn đúng mã, tính lại tổng sau mỗi thao tác và không giữ hàng. |
| TC-CUS-02 · FR-09 đến FR-12 | Khách xác nhận mua và chọn thanh toán mô phỏng thành công | Đơn `COMPLETED` thuộc khách, tồn giảm một lần, giỏ trống và khách xem được chi tiết đơn. |
| TC-CUS-03 · FR-09 đến FR-11 | Người dùng chọn giả lập thất bại rồi thử lại thành công | Đơn đầu `CANCELED` (`FAILED`) có lý do, tồn không đổi, giỏ được giữ. Lần sau tạo đơn mới và chỉ trừ kho một lần. |
| TC-CUS-04 · FR-02, FR-12 | `customer1`/`staff1` mở đơn người khác hoặc trang quản lý kho; `MANAGER` thuần gọi `/cart` hoặc `/sales/checkout` | Đều trả HTTP 403. Chỉ `MANAGER` (gồm `MANAGER + STAFF`) xem được toàn bộ đơn chỉ đọc. |
| TC-CUS-05 · FR-01, FR-07 | Khách đăng xuất rồi tài khoản khác đăng nhập cùng trình duyệt | Tài khoản sau không thấy giỏ hoặc voucher của khách trước. |
| TC-REG-01 · FR-01, D16 | Khách chưa đăng nhập gửi `POST /register` hợp lệ (kèm CSRF), sau đó đăng nhập | Chuyển hướng `/login?registered`, lưu tài khoản duy nhất vai trò `CUSTOMER`, mật khẩu băm BCrypt; đăng nhập vào `/catalog` và chỉ xem đơn của mình (`A-07`). |
| TC-REG-02 · FR-01, D16 | Đăng ký trùng `username` hoặc trùng `email` (kể cả khác hoa/thường hoặc đồng thời) | Trả HTTP 400 (`DuplicateUsernameException` / `DuplicateEmailException`), không tạo bản ghi trùng, báo lỗi đúng trường, giữ dữ liệu hợp lệ và xóa trắng 2 ô mật khẩu. |
| TC-REG-05 · FR-01, FR-02, D16 | Gửi `POST /register` chèn thêm `role=MANAGER` rồi đăng nhập vào `/products` | Máy chủ bỏ qua tham số giả mạo, chỉ gán `CUSTOMER`; truy cập `/products` trả HTTP 403. |

<a id="use-cases"></a>

## 7. Sơ đồ và đặc tả ca sử dụng

<a id="fig-1"></a>

![Ca sử dụng của quản lý, nhân viên và khách hàng](uml/images/t04_01.png)

*Hình 1. Ca sử dụng của quản lý, nhân viên và khách hàng.* [Xem ảnh lớn](uml/images/t04_01.svg) · [Thiết kế và mã PlantUML trong T04](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-01)

`StoreManager` quản lý sản phẩm, nhập hàng, cấu hình khuyến mãi và xem đơn toàn cửa hàng. `SalesStaff` bán hàng tại quầy (03 phương thức: `CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`) và chỉ xem đơn mình lập (`D17`). Khách hàng mới có thể tự đăng ký tài khoản `CUSTOMER` qua `UC-AUT-02` (`D16`), tự mua hàng (04 phương thức: `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`) và chỉ xem đơn mình lập.

Khi xác nhận giao dịch, hệ thống phải tính tiền, kiểm tra sản phẩm và tồn kho, rồi mô phỏng thanh toán (`include`). Áp voucher là tùy chọn (`extend`). Chỉ giao dịch hoàn tất mới làm giảm tồn kho. Quyền xem từng đơn được quy định tại mục 2.1 và minh họa trong [Hình 14](#fig-14).

**Quy tắc chung.** Từ mục 7.3 đến 7.8, người dùng phải có phiên đăng nhập hợp lệ. Máy chủ kiểm tra quyền theo mục 2.1 trước khi thực hiện. Nếu phiên hết hạn, hệ thống yêu cầu đăng nhập lại. Nếu sai quyền, hệ thống trả HTTP 403 và giữ nguyên dữ liệu.

### Đặc tả chi tiết các ca sử dụng

### 7.1. UC-AUT-01 — Đăng nhập và đăng xuất · FR-01, FR-02

Đối chiếu [Hình 11](#fig-11) và [Hình 12](#fig-12).

| ***Tên Use case*** | Đăng nhập và đăng xuất |
|---|---|
| ***Tác nhân (Actor)*** | Quản lý cửa hàng, nhân viên bán hàng, khách hàng |
| ***Level*** | User-goal |
| ***Mô tả ngắn (Brief)*** | Người dùng đăng nhập để sử dụng chức năng theo vai trò và đăng xuất để kết thúc phiên. |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Người dùng có tài khoản (khách hàng tự đăng ký hoặc tài khoản được cấp sẵn).<br>- Để đăng xuất, người dùng phải có phiên đăng nhập còn hiệu lực. |
| ***Kết quả***<br>***(Postconditions)*** | - Khi đăng nhập thành công, người dùng được chuyển đến trang đích và chỉ sử dụng được các chức năng theo quyền.<br>- Khi đăng xuất, phiên cũ hết hiệu lực. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Người dùng mở trang đăng nhập hoặc chọn **Đăng xuất**. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Người dùng mở trang đăng nhập.<br>2. Người dùng nhập tên tài khoản, mật khẩu và gửi biểu mẫu.<br>3. Hệ thống xác thực thông tin và kiểm tra trạng thái tài khoản.<br>4. Hệ thống tạo phiên, xác định vai trò và mở trang đích theo mục 2.2.<br>5. Khi người dùng chọn một chức năng, máy chủ kiểm tra phiên và quyền trước khi thực hiện. |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Người dùng đã đăng nhập<br>1.a.1: Người dùng mở lại trang đăng nhập.<br>1.a.2: Hệ thống kiểm tra phiên hiện tại và xác định vai trò.<br>1.a.3: Nếu phiên còn hiệu lực, hệ thống mở trang đích theo mục 2.2.<br>(Tiếp tục tại bước 5 của luồng sự kiện chính.)<br><br>Tại bước 5:<br>**a)** Người dùng đăng xuất<br>5.a.1: Người dùng chọn **Đăng xuất**.<br>5.a.2: Hệ thống hủy phiên và chuyển về trang đăng nhập.<br>5.a.3: Hệ thống thông báo đăng xuất thành công và kết thúc ca sử dụng. |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 2:<br>**a)** Thiếu tên tài khoản hoặc mật khẩu<br>2.a.1: Hệ thống từ chối biểu mẫu và báo thiếu thông tin.<br>2.a.2: Người dùng bổ sung thông tin và gửi lại ở bước 2.<br><br>**b)** Thiếu hoặc sai mã bảo vệ biểu mẫu (CSRF)<br>2.b.1: Máy chủ từ chối yêu cầu và trả HTTP 403.<br>2.b.2: Người dùng mở lại biểu mẫu để nhận mã bảo vệ mới.<br>(Quay lại bước 1 của luồng sự kiện chính.)<br><br>Tại bước 3:<br>**a)** Sai tên tài khoản hoặc mật khẩu<br>3.a.1: Hệ thống từ chối đăng nhập và không tạo phiên xác thực.<br>3.a.2: Hệ thống báo thông tin đăng nhập không đúng, không chỉ ra trường nào sai.<br>3.a.3: Hệ thống hiển thị lại biểu mẫu đăng nhập.<br>(Quay lại bước 2 của luồng sự kiện chính.)<br><br>**b)** Tài khoản bị vô hiệu hóa<br>3.b.1: Hệ thống dừng xác thực và báo tài khoản đã bị vô hiệu hóa.<br>3.b.2: Ca sử dụng kết thúc mà không cấp phiên đăng nhập.<br><br>Tại bước 5:<br>**a)** Phiên hết hạn<br>5.a.1: Máy chủ dừng yêu cầu, không trả dữ liệu nghiệp vụ.<br>5.a.2: Hệ thống chuyển người dùng về bước 1 để đăng nhập lại.<br><br>**b)** Tài khoản không có quyền thực hiện thao tác<br>5.b.1: Máy chủ từ chối yêu cầu, kể cả khi người dùng truy cập trực tiếp bằng đường dẫn.<br>5.b.2: Hệ thống trả HTTP 403, giữ nguyên dữ liệu và kết thúc yêu cầu. |

### 7.2. UC-AUT-02 — Đăng ký tài khoản khách hàng · FR-01, FR-02, D16

Đối chiếu [Hình 13](#fig-13).

| ***Tên Use case*** | Đăng ký tài khoản khách hàng |
|---|---|
| ***Tác nhân (Actor)*** | Khách hàng mới chưa có tài khoản (`isAnonymous()`) |
| ***Level*** | User-goal |
| ***Mô tả ngắn (Brief)*** | Khách hàng chưa đăng nhập tự đăng ký tài khoản `CUSTOMER` tại `/register` để đăng nhập, mua hàng và tra cứu đơn của mình. |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Người dùng chưa đăng nhập.<br>- Hệ thống kết nối được cơ sở dữ liệu bền vững. |
| ***Kết quả***<br>***(Postconditions)*** | - Khi thành công, hệ thống lưu bền vững tài khoản mới có mật khẩu băm BCrypt, duy nhất vai trò `CUSTOMER`, trạng thái hoạt động (`enabled = true`) và chuyển hướng về `/login?registered`.<br>- Khi thất bại hoặc bị chặn, hệ thống không tạo bản ghi mới. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Khách chưa đăng nhập chọn **Đăng ký** trên thanh điều hướng hoặc trên trang đăng nhập. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Khách hàng mở `/register`.<br>2. Hệ thống hiển thị biểu mẫu đăng ký kèm mã bảo vệ CSRF.<br>3. Khách hàng nhập `username`, `fullName`, `email`, `password`, `confirmPassword` và nhấn **Đăng ký**.<br>4. Máy chủ kiểm tra mã CSRF, định dạng dữ liệu và đối chiếu xác nhận mật khẩu.<br>5. Hệ thống chuẩn hóa `username` và `email` sang chữ thường, kiểm tra cả `username` lẫn `email` chưa tồn tại.<br>6. Hệ thống băm mật khẩu bằng BCrypt, tách `fullName` vào `firstname`/`lastname`, gán cứng vai trò `CUSTOMER`, lưu tài khoản và chuyển hướng PRG về `/login?registered`. |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1 hoặc bước 4:<br>**a)** Người dùng đã đăng nhập<br>1.a.1: Hệ thống phát hiện phiên đăng nhập còn hiệu lực.<br>1.a.2: Hệ thống chuyển hướng về trang đích theo vai trò (mục 2.2) và không tạo tài khoản mới.<br><br>Tại bước 2:<br>**a)** Chuyển sang đăng nhập<br>2.a.1: Người dùng chọn liên kết **Đăng nhập**.<br>2.a.2: Hệ thống chuyển sang `/login` (UC-AUT-01). |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 4:<br>**a)** Thiếu hoặc sai mã bảo vệ biểu mẫu (CSRF)<br>4.a.1: Máy chủ từ chối yêu cầu và trả HTTP 403.<br>4.a.2: Người dùng tải lại biểu mẫu để nhận mã mới.<br><br>**b)** Dữ liệu sai định dạng hoặc mật khẩu xác nhận không khớp<br>4.b.1: Hệ thống trả HTTP 400, chỉ rõ từng trường lỗi, giữ các trường không nhạy cảm hợp lệ và xóa trắng 2 ô mật khẩu.<br>4.b.2: Người dùng chỉnh sửa và gửi lại ở bước 3.<br><br>**c)** Client cố chèn tham số vai trò (`role`/`roles`)<br>4.c.1: Hệ thống bỏ qua tham số giả mạo và luôn gán cứng duy nhất `CUSTOMER` ở bước 6.<br><br>Tại bước 5 hoặc bước 6:<br>**a)** Tên đăng nhập hoặc email đã tồn tại (kể cả khác hoa/thường hoặc trùng đồng thời)<br>5.a.1: Hệ thống ném `DuplicateUsernameException` (nếu trùng `username`) hoặc `DuplicateEmailException` (nếu trùng `email`), trả HTTP 400, báo lỗi tại trường tương ứng, giữ dữ liệu hợp lệ và xóa trắng 2 ô mật khẩu.<br>5.a.2: Người dùng chọn tên đăng nhập hoặc email khác và gửi lại ở bước 3. |

### 7.3. UC-PRD-01 — Quản lý sản phẩm · FR-04

Đối chiếu [Hình 3](#fig-3) và [Hình 4](#fig-4).

| ***Tên Use case*** | Quản lý sản phẩm |
|---|---|
| ***Tác nhân (Actor)*** | Quản lý cửa hàng |
| ***Level*** | User-goal |
| ***Mô tả ngắn (Brief)*** | Quản lý tạo, sửa, ngừng kinh doanh hoặc mở bán lại sản phẩm trong danh mục. |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Quản lý đã đăng nhập với vai trò `MANAGER`.<br>- Hệ thống đã có danh sách nhóm hàng, đơn vị bán, loại cây và mục đích chăm sóc.<br>- Khi sửa hoặc đổi trạng thái, sản phẩm phải có trong danh mục. |
| ***Kết quả***<br>***(Postconditions)*** | - Sản phẩm mới có tồn kho bằng 0.<br>- Khi sửa hoặc đổi trạng thái, hệ thống giữ nguyên số tồn và thông tin trên các đơn cũ.<br>- Nếu dữ liệu không hợp lệ, hệ thống không lưu thay đổi. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Quản lý chọn **Thêm sản phẩm**, **Sửa**, **Ngừng kinh doanh** hoặc **Mở bán lại**. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Quản lý mở danh mục và chọn **Thêm sản phẩm**.<br>2. Quản lý nhập thông tin sản phẩm theo mục 4 rồi chọn **Lưu**.<br>3. Hệ thống chuẩn hóa mã, kiểm tra tính duy nhất, các trường bắt buộc, giá và hạn dùng.<br>4. Hệ thống tạo sản phẩm ở trạng thái đang kinh doanh, khởi tạo tồn bằng 0 và hiển thị sản phẩm vừa tạo. |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Sửa thông tin sản phẩm<br>1.a.1: Quản lý chọn sản phẩm và nhấn **Sửa**.<br>1.a.2: Hệ thống hiển thị thông tin hiện có và khóa các trường không được phép sửa theo mục 4.<br>1.a.3: Quản lý sửa thông tin và chọn **Lưu**. Hệ thống kiểm tra dữ liệu như bước 3.<br>1.a.4: Nếu hợp lệ, hệ thống cập nhật sản phẩm, giữ nguyên tồn kho và kết thúc thao tác.<br><br>**b)** Ngừng kinh doanh<br>1.b.1: Quản lý chọn sản phẩm đang bán và nhấn **Ngừng kinh doanh**.<br>1.b.2: Quản lý xác nhận thao tác.<br>1.b.3: Hệ thống chuyển sản phẩm sang trạng thái ngừng kinh doanh, loại khỏi danh mục bán hàng và giữ nguyên số tồn cùng lịch sử giao dịch.<br><br>**c)** Mở bán lại<br>1.c.1: Quản lý chọn sản phẩm đã ngừng kinh doanh và nhấn **Mở bán lại**.<br>1.c.2: Hệ thống kiểm tra thông tin sản phẩm và hạn dùng như bước 3.<br>1.c.3: Nếu hợp lệ, hệ thống chuyển sản phẩm sang trạng thái đang kinh doanh, giữ nguyên tồn kho và hiển thị lại trong danh mục bán hàng. |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 1:<br>**a)** Không tìm thấy sản phẩm cần sửa hoặc đổi trạng thái<br>1.a.1: Hệ thống trả HTTP 404 và dừng thao tác.<br>1.a.2: Quản lý tải lại danh mục và chọn lại sản phẩm ở bước 1.<br><br>**b)** Sản phẩm đã ngừng kinh doanh<br>1.b.1: Hệ thống từ chối yêu cầu ngừng bán lặp lại.<br>1.b.2: Hệ thống hiển thị trạng thái hiện tại và kết thúc thao tác.<br><br>Tại bước 3:<br>**a)** Mã sản phẩm mới bị trùng<br>3.a.1: Hệ thống đánh dấu trường mã, kể cả khi mã đã thuộc về sản phẩm ngừng bán.<br>3.a.2: Quản lý nhập mã khác tại bước 2 và lưu lại.<br><br>**b)** Thiếu thuộc tính bắt buộc hoặc giá không phải số nguyên dương<br>3.b.1: Hệ thống chỉ rõ trường sai và giữ lại các giá trị hợp lệ.<br>3.b.2: Quản lý sửa dữ liệu ở bước 2 rồi gửi lại.<br><br>**c)** Hạn sử dụng không hợp lệ<br>3.c.1: Hệ thống từ chối phân bón thiếu hạn hoặc sản phẩm có hạn sai định dạng hay đã quá hạn khi tạo hoặc mở bán lại.<br>3.c.2: Quản lý sửa hạn tại bước 2 nếu trường còn được phép sửa. Lô mới có hạn khác phải tạo mã mới từ bước 1.<br><br>**d)** Yêu cầu đổi mã, sửa trường đã khóa hoặc xóa hẳn sản phẩm<br>3.d.1: Hệ thống từ chối yêu cầu và giữ nguyên bản ghi.<br>3.d.2: Hệ thống nêu trường bị khóa hoặc lý do không thể xóa. Quản lý quay lại bước 1 để chọn thao tác phù hợp. |

### 7.4. UC-PRD-02 — Tìm và lọc sản phẩm · FR-03, FR-05, EX-04

Đối chiếu [Hình 5](#fig-5).

| ***Tên Use case*** | Tìm và lọc sản phẩm |
|---|---|
| ***Tác nhân (Actor)*** | Quản lý cửa hàng, nhân viên bán hàng, khách hàng |
| ***Level*** | User-goal |
| ***Mô tả ngắn (Brief)*** | Người dùng tìm sản phẩm theo mã, tên hoặc đặc tính chăm sóc cây và kiểm tra khả năng bán. |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Người dùng đã đăng nhập với vai trò `MANAGER`, `STAFF` hoặc `CUSTOMER`.<br>- Người dùng đang ở màn hình danh mục. |
| ***Kết quả***<br>***(Postconditions)*** | - Hệ thống hiển thị những sản phẩm phù hợp trong phạm vi quyền hoặc thông báo không có kết quả.<br>- Việc tra cứu không làm thay đổi giỏ hàng hoặc tồn kho. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Người dùng chọn **Tìm kiếm**, áp dụng bộ lọc hoặc chọn **Đặt lại** trên màn hình danh mục. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Người dùng nhập một phần mã hoặc tên, chọn bộ lọc và nhấn **Tìm kiếm**.<br>2. Hệ thống kiểm tra tiêu chí, giới hạn danh mục theo vai trò rồi tìm các sản phẩm thỏa mọi điều kiện đã chọn.<br>3. Hệ thống hiển thị giá, quy cách, tình trạng hạn dùng và số lượng tồn của từng sản phẩm.<br>4. Người dùng xem mặt hàng phù hợp. Khách hàng hoặc nhân viên có thể chuyển sang UC-SAL-01. |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Chỉ tìm theo từ khóa<br>1.a.1: Người dùng nhập một phần mã hoặc tên sản phẩm và để trống các bộ lọc.<br>1.a.2: Người dùng chọn **Tìm kiếm**.<br>(Tiếp tục tại bước 2 của luồng sự kiện chính với từ khóa đã nhập.)<br><br>**b)** Chỉ lọc theo thuộc tính<br>1.b.1: Người dùng để trống từ khóa và chọn một hoặc nhiều tiêu chí về nhóm hàng, loại cây hoặc mục đích chăm sóc.<br>1.b.2: Người dùng áp dụng bộ lọc.<br>(Tiếp tục tại bước 2 của luồng sự kiện chính với các tiêu chí đã chọn.)<br><br>**c)** Đặt lại điều kiện tìm kiếm<br>1.c.1: Người dùng chọn **Đặt lại**.<br>1.c.2: Hệ thống xóa từ khóa và các tiêu chí lọc.<br>1.c.3: Hệ thống tiếp tục ở bước 2 với toàn bộ danh mục trong phạm vi quyền của người dùng. |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 2:<br>**a)** Giá trị lọc nằm ngoài danh mục cho phép<br>2.a.1: Hệ thống báo tiêu chí không hợp lệ và không áp dụng giá trị đó.<br>2.a.2: Người dùng chọn lại tiêu chí ở bước 1.<br><br>**b)** Không có sản phẩm phù hợp<br>2.b.1: Hệ thống hiển thị danh sách trống và giữ nguyên tiêu chí. Hàng ngừng kinh doanh không xuất hiện trong danh mục bán hàng kể cả khi nhập đúng mã.<br>2.b.2: Người dùng đổi tiêu chí hoặc đặt lại bộ lọc ở bước 1.<br><br>Tại bước 3:<br>**a)** Sản phẩm hết hàng hoặc quá hạn<br>3.a.1: Hệ thống gắn nhãn tương ứng và khóa thao tác thêm vào giỏ.<br>3.a.2: Máy chủ từ chối cả yêu cầu thêm trực tiếp. Khách hàng hoặc nhân viên có thể chọn sản phẩm khác ở bước 4. |

<a id="uc-inv-01"></a>

### 7.5. UC-INV-01 — Nhập hàng và xem phiếu nhập · FR-05, FR-06

Đối chiếu [Hình 10](#fig-10) và [Hình 15](#fig-15).

| ***Tên Use case*** | Nhập hàng và xem phiếu nhập |
|---|---|
| ***Tác nhân (Actor)*** | Quản lý cửa hàng |
| ***Level*** | User-goal |
| ***Mô tả ngắn (Brief)*** | Quản lý theo dõi số lượng tồn, ghi nhận hàng nhập và đối chiếu các phiếu nhập đã lưu. |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Quản lý đã đăng nhập với vai trò `MANAGER`.<br>- Sản phẩm cần nhập đã có trong danh mục. |
| ***Kết quả***<br>***(Postconditions)*** | - Khi nhập thành công, hệ thống tạo một phiếu và tăng tồn đúng bằng số lượng nhập.<br>- Khi nhập thất bại hoặc chỉ tra cứu, hệ thống không tạo phiếu và không thay đổi tồn kho. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Quản lý mở màn hình tồn kho để tra cứu, chọn **Nhập thêm hàng** hoặc mở **Lịch sử phiếu nhập**. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Quản lý tìm sản phẩm trong kho và chọn **Nhập thêm hàng**.<br>2. Quản lý nhập số lượng, ghi chú nếu cần và xác nhận.<br>3. Hệ thống kiểm tra sản phẩm, trạng thái kinh doanh, hạn dùng, số lượng và độ dài ghi chú.<br>4. Hệ thống khóa bản ghi tồn, đọc số tồn hiện tại, tăng số lượng và lưu phiếu trong cùng giao dịch.<br>5. Hệ thống hiển thị mã phiếu và số tồn mới. |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Xem tồn kho theo sản phẩm<br>1.a.1: Quản lý nhập mã hoặc tên sản phẩm cần tra cứu.<br>1.a.2: Hệ thống hiển thị sản phẩm phù hợp và số lượng tồn hiện tại.<br>1.a.3: Quản lý kết thúc tra cứu mà không lập phiếu nhập.<br><br>**b)** Lọc theo tình trạng tồn kho<br>1.b.1: Quản lý chọn **Còn hàng** hoặc **Hết hàng**.<br>1.b.2: Hệ thống chỉ hiển thị sản phẩm có tồn lớn hơn 0 hoặc bằng 0 tương ứng.<br>1.b.3: Quản lý chọn **Tất cả** để bỏ điều kiện lọc hoặc kết thúc tra cứu.<br><br>**c)** Xem lịch sử phiếu nhập<br>1.c.1: Quản lý mở **Lịch sử phiếu nhập** và nhập mã sản phẩm.<br>1.c.2: Hệ thống liệt kê các phiếu tương ứng, mới nhất trước.<br>1.c.3: Quản lý đối chiếu số lượng nhập, tồn trước và tồn sau trên từng phiếu rồi kết thúc tra cứu. |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 3:<br>**a)** Không tìm thấy sản phẩm<br>3.a.1: Hệ thống trả HTTP 404 và không tạo phiếu.<br>3.a.2: Quản lý trở lại bước 1 để cập nhật danh sách.<br><br>**b)** Sản phẩm ngừng kinh doanh hoặc hết hạn<br>3.b.1: Hệ thống từ chối nhập và nêu rõ trạng thái của sản phẩm.<br>3.b.2: Quản lý mở bán lại nếu sản phẩm còn hợp lệ hoặc tạo mã mới cho lô có hạn khác qua UC-PRD-01.<br>3.b.3: Quản lý quay lại bước 1 để chọn đúng mã hàng.<br><br>**c)** Số lượng không phải số nguyên dương hoặc ghi chú vượt 255 ký tự<br>3.c.1: Hệ thống đánh dấu trường sai, giữ các trường hợp lệ và chưa cập nhật tồn.<br>3.c.2: Quản lý sửa thông tin và xác nhận lại ở bước 2.<br><br>Tại bước 4:<br>**a)** Không thể cập nhật kho hoặc lưu phiếu<br>4.a.1: Hệ thống hoàn tác giao dịch, kể cả phần tăng tồn đã thực hiện.<br>4.a.2: Hệ thống báo nhập hàng thất bại. Quản lý có thể tải lại tồn ở bước 1 trước khi thử lại. |

### 7.6. UC-VCH-01 — Quản lý khuyến mãi · EX-05, phần cấu hình

Đối chiếu [Hình 1](#fig-1) và [Hình 15](#fig-15).

| ***Tên Use case*** | Quản lý khuyến mãi |
|---|---|
| ***Tác nhân (Actor)*** | Quản lý cửa hàng |
| ***Level*** | User-goal |
| ***Mô tả ngắn (Brief)*** | Quản lý thiết lập voucher và chính sách giảm giá tự động theo giá trị đơn hàng. |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Quản lý đã đăng nhập với vai trò `MANAGER`.<br>- Quản lý đang ở màn hình khuyến mãi. |
| ***Kết quả***<br>***(Postconditions)*** | - Cấu hình hợp lệ được áp dụng ngay khi tính lại giỏ hoặc xác nhận bán.<br>- Nếu cấu hình bị từ chối, hệ thống giữ nguyên cấu hình cũ.<br>- Số tiền trên các đơn đã lưu không thay đổi. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Quản lý chọn một thao tác trên voucher hoặc mở phần **Ưu đãi theo ngưỡng**. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Quản lý chọn **Tạo voucher**.<br>2. Quản lý nhập mã, loại giảm, mức giảm, trần nếu áp dụng, giá trị đơn tối thiểu, khoảng hiệu lực và trạng thái rồi chọn **Lưu**.<br>3. Hệ thống chuẩn hóa mã và kiểm tra cấu hình theo mục 3 và 4.<br>4. Hệ thống lưu cấu hình và cập nhật danh sách khuyến mãi. |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Sửa voucher<br>1.a.1: Quản lý chọn voucher hiện có và nhấn **Sửa**.<br>1.a.2: Hệ thống hiển thị thông tin và khóa trường mã voucher.<br>1.a.3: Quản lý sửa các thông số được phép và chọn **Lưu**.<br>(Tiếp tục tại bước 3 của luồng sự kiện chính.)<br><br>**b)** Bật hoặc tắt voucher<br>1.b.1: Quản lý chọn voucher và nhấn **Bật** hoặc **Tắt** theo trạng thái hiện tại.<br>1.b.2: Hệ thống kiểm tra yêu cầu thay đổi trạng thái của voucher đã chọn.<br>1.b.3: Hệ thống lưu trạng thái mới và cập nhật danh sách như bước 4.<br><br>**c)** Cấu hình ưu đãi theo ngưỡng<br>1.c.1: Quản lý chọn **Ưu đãi theo ngưỡng**.<br>1.c.2: Quản lý nhập tên, giá trị đơn tối thiểu, số tiền giảm và chọn trạng thái bật hoặc tắt.<br>1.c.3: Quản lý chọn **Lưu**. Hệ thống kiểm tra chính sách theo bước 3 và cập nhật cấu hình tại bước 4. |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 3:<br>**a)** Mã trùng, sai định dạng hoặc bị sửa sau khi tạo<br>3.a.1: Hệ thống từ chối lưu và nêu lý do tại trường mã.<br>3.a.2: Quản lý nhập mã mới hợp lệ hoặc giữ nguyên mã cũ khi chỉnh sửa, sau đó gửi lại biểu mẫu.<br><br>**b)** Thời điểm kết thúc không sau thời điểm bắt đầu<br>3.b.1: Hệ thống đánh dấu khoảng hiệu lực và giữ dữ liệu đã nhập.<br>3.b.2: Quản lý sửa thời gian ở bước 2 và gửi lại.<br><br>**c)** Tỷ lệ, trần, số tiền giảm hoặc ngưỡng không hợp lệ<br>3.c.1: Hệ thống chỉ rõ giới hạn bị vi phạm. Tỷ lệ phải là số nguyên từ 1% đến 99%, trần và số tiền giảm phải dương khi áp dụng, ngưỡng không được âm.<br>3.c.2: Quản lý sửa trường bị đánh dấu trên biểu mẫu tương ứng rồi tiếp tục ở bước 3. |

### 7.7. UC-SAL-01 — Bán hàng tại quầy / Khách hàng mua hàng và thanh toán mô phỏng · FR-07 đến FR-11, EX-05, D15, D17

Đối chiếu [Hình 6](#fig-6), [Hình 7](#fig-7), [Hình 8](#fig-8) và [Hình 9](#fig-9).

| ***Tên Use case*** | Bán hàng tại quầy / Khách hàng mua hàng và thanh toán mô phỏng |
|---|---|
| ***Tác nhân (Actor)*** | Nhân viên bán hàng (`STAFF`, gồm `MANAGER + STAFF`) hoặc Khách hàng (`CUSTOMER`) |
| ***Level*** | User-goal |
| ***Mô tả ngắn (Brief)*** | Nhân viên hoặc khách hàng dùng giỏ của phiên hiện tại để chọn hàng, áp khuyến mãi, chọn 01 trong **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (**Strategy Pattern**) và xác nhận giao dịch. |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Người dùng đã đăng nhập với vai trò `STAFF` (gồm `MANAGER + STAFF`) hoặc `CUSTOMER`.<br>- Người dùng đã chọn sản phẩm qua UC-PRD-02. |
| ***Kết quả***<br>***(Postconditions)*** | - Khi thanh toán thành công, hệ thống lưu đơn `COMPLETED` (`paymentStatus` = `PAID` / `PENDING_COD` / `DEFERRED`), trừ tồn một lần, xóa giỏ và hiển thị chi tiết đơn.<br>- Khi dữ liệu/kênh hợp lệ nhưng thanh toán mô phỏng thất bại, hệ thống lưu đơn `CANCELED` (`paymentStatus = FAILED`) kèm lý do, giữ giỏ và không giảm tồn.<br>- Khi kiểm tra, dữ liệu hoặc kênh thanh toán sai, hệ thống không lưu đơn, không giảm tồn và giữ giỏ. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Nhân viên hoặc khách hàng chọn **Thêm vào giỏ** trong danh mục. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Người dùng chọn sản phẩm, nhập số lượng và thêm vào giỏ.<br>2. Hệ thống kiểm tra trạng thái, hạn dùng và tổng số lượng sau cộng dồn. Nếu hợp lệ, cập nhật giỏ và hiển thị tạm tính.<br>3. Người dùng tùy chọn nhập một voucher. Hệ thống kiểm tra mã, tính giảm qua Decorator và sinh `QrPaymentPreview`.<br>4. Tại `/cart`, người dùng kiểm tra số tiền, chọn phương thức đúng kênh (`STAFF`/`MANAGER + STAFF`: **`CASH`**, `CREDIT_CARD`, `BANK_TRANSFER_QR`; `CUSTOMER`: `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`), nhập/xác nhận dữ liệu thanh toán, chọn kết quả mô phỏng và nhấn **Xác nhận mua hàng / Thanh toán** (`POST /sales/checkout`).<br>5. Máy chủ kiểm tra lại quyền `STAFF`/`CUSTOMER`, giỏ, trạng thái, hạn dùng, giá, khuyến mãi, tính lại tổng tiền, kiểm tra kênh và dữ liệu thanh toán qua **`PaymentProcessor.validate(paymentRequest, payableTotal, currentUser, now)`** (`400` nếu sai), khóa bản ghi tồn và kiểm tra từng dòng.<br>6. `PaymentProcessor.process(...)` thực thi chiến lược. Hệ thống tạo đơn `OPEN` cho tài khoản đăng nhập, lưu bản chụp dòng hàng và thanh toán an toàn (`cashReceived`/`changeAmount` cho `CASH`); nếu thành công chuyển sang `PAID`.<br>7. Hệ thống hoàn tất đơn `COMPLETED` (`paymentStatus` = `PAID`/`PENDING_COD`/`DEFERRED`) và trừ tồn một lần trong cùng giao dịch.<br>8. Sau khi lưu thành công, hệ thống xóa giỏ, voucher, làm mới mã QR phiên và mở trang chi tiết đơn (PRG). |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Sửa số lượng trong giỏ<br>1.a.1: Người dùng chọn dòng hàng và nhập số lượng mới.<br>1.a.2: Hệ thống tiếp tục ở bước 2 để kiểm tra số lượng thay thế và tính lại giỏ.<br><br>**b)** Xóa một dòng hàng<br>1.b.1: Người dùng chọn dòng hàng và nhấn **Xóa**.<br>1.b.2: Hệ thống loại bỏ dòng đã chọn, tự động gỡ mã voucher nếu giỏ trở nên rỗng, và tính lại tạm tính.<br>1.b.3: Nếu giỏ còn hàng, hệ thống tiếp tục ở bước 3. Nếu giỏ rỗng, người dùng quay lại bước 1 để thêm hàng hoặc dừng giao dịch.<br><br>**c)** Làm trống giỏ hàng<br>1.c.1: Người dùng chọn **Làm trống giỏ**.<br>1.c.2: Hệ thống xóa toàn bộ dòng hàng, tự động gỡ mã voucher đang áp dụng (nếu có) và đưa tổng tiền về `0 VND`.<br><br>Tại bước 3:<br>**a)** Không sử dụng voucher<br>3.a.1: Người dùng bỏ qua ô nhập mã.<br>3.a.2: Hệ thống xét ưu đãi tự động theo tạm tính và hiển thị số phải trả.<br>3.a.3: Người dùng kiểm tra tổng tiền.<br>(Tiếp tục tại bước 4 của luồng sự kiện chính.)<br><br>**b)** Gỡ voucher đang áp dụng<br>3.b.1: Người dùng chọn **Gỡ mã**.<br>3.b.2: Hệ thống bỏ khoản giảm của voucher, xét lại ưu đãi theo ngưỡng và cập nhật tổng tiền.<br>3.b.3: Người dùng kiểm tra tổng tiền.<br>(Tiếp tục tại bước 4 của luồng sự kiện chính.)<br><br>**c)** Thay voucher<br>3.c.1: Người dùng gỡ mã hiện tại và nhập mã mới.<br>3.c.2: Hệ thống kiểm tra mã mới theo bước 3. Nếu mã không hợp lệ, hệ thống xử lý theo luồng lỗi tại bước 3.<br>3.c.3: Nếu mã hợp lệ, hệ thống tính lại các khoản giảm và hiển thị số phải trả.<br>(Tiếp tục tại bước 4 của luồng sự kiện chính.) |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 2:<br>**a)** Số lượng không phải số nguyên dương<br>2.a.1: Hệ thống từ chối cập nhật và giữ số lượng cũ nếu dòng hàng đã có trong giỏ.<br>2.a.2: Người dùng quay lại bước 1 để nhập lại hoặc xóa dòng.<br><br>**b)** Hàng đã ngừng bán hoặc quá hạn<br>2.b.1: Hệ thống báo mã hàng và lý do không thể bán, từ chối thêm hoặc tăng số lượng.<br>2.b.2: Người dùng loại bỏ dòng không hợp lệ nếu có rồi chọn sản phẩm khác ở bước 1.<br><br>**c)** Tổng số lượng cùng mã vượt tồn<br>2.c.1: Hệ thống báo số lượng còn có thể bán và giữ giỏ như trước khi sửa.<br>2.c.2: Người dùng giảm số lượng hoặc bỏ mặt hàng tại bước 1.<br><br>Tại bước 3:<br>**a)** Voucher không tồn tại, bị tắt, ngoài thời gian hiệu lực hoặc chưa đạt mức đơn tối thiểu<br>3.a.1: Hệ thống nêu lý do và chặn thanh toán khi mã không hợp lệ còn trong giỏ.<br>3.a.2: Người dùng gỡ mã, thay mã hoặc sửa giỏ ở bước 1.<br>3.a.3: Hệ thống tính lại các khoản giảm ở bước 3.<br><br>**b)** Người dùng nhập thêm mã thứ hai<br>3.b.1: Hệ thống từ chối cộng dồn, giữ mã thứ nhất và chặn xác nhận cho đến khi xử lý mã thứ hai.<br>3.b.2: Người dùng bỏ mã vừa nhập hoặc gỡ mã cũ trước khi áp mã mới ở bước 3.<br><br>Tại bước 5:<br>**a)** Giỏ rỗng hoặc có dòng hàng không còn hợp lệ<br>5.a.1: Hệ thống dừng xác nhận, nêu nguyên nhân và chỉ rõ mặt hàng bị ảnh hưởng nếu có.<br>5.a.2: Người dùng quay lại bước 1 để thêm hàng, sửa số lượng hoặc xóa dòng lỗi.<br><br>**b)** Đơn giá thay đổi sau khi thêm hàng<br>5.b.1: Hệ thống dừng giao dịch và cập nhật đơn giá mới vào giỏ.<br>5.b.2: Hệ thống tính lại tổng tiền và các ưu đãi ở bước 3.<br>5.b.3: Người dùng kiểm tra số tiền mới.<br>(Quay lại bước 4 của luồng sự kiện chính để xác nhận lại.)<br><br>**c)** Voucher mất hiệu lực sau khi đã áp dụng<br>5.c.1: Hệ thống dừng xác nhận, giữ giỏ và báo điều kiện không còn thỏa mãn.<br>5.c.2: Người dùng trở lại bước 3 để gỡ hoặc thay mã rồi xác nhận lại.<br><br>**d)** Thiếu tồn, kể cả khi người khác vừa mua/bán đơn vị cuối<br>5.d.1: Hệ thống từ chối toàn bộ đơn, kể cả những dòng còn đủ hàng.<br>5.d.2: Hệ thống thông báo từng mặt hàng thiếu và số lượng còn lại.<br>5.d.3: Người dùng chọn mặt hàng cần điều chỉnh.<br>(Quay lại bước 1 của luồng sự kiện chính.)<br><br>**e)** Dữ liệu thanh toán không hợp lệ hoặc sai kênh (`InvalidPaymentException` — `HTTP 400`)<br>5.e.1: Hệ thống từ chối khi sai kênh (`STAFF`/`MANAGER + STAFF` gửi `COD`/`PAY_LATER`; `CUSTOMER` gửi `CASH`), thiếu `cashReceived` hoặc `< payableTotal`, sai định dạng `COD`, lỗi Luhn/tên chủ thẻ/hết hạn/CVV `CREDIT_CARD`, chưa xác nhận/sai mã phiên QR, hoặc vượt hạn mức `PAY_LATER`.<br>5.e.2: Hệ thống không khóa kho, không tạo đơn, giữ giỏ cùng các trường hợp lệ trên biểu mẫu và yêu cầu sửa ở bước 4.<br><br>Tại bước 6:<br>**a)** Thanh toán mô phỏng thất bại<br>6.a.1: Hệ thống chuyển đơn từ `OPEN` sang `CANCELED` (`paymentStatus = FAILED`) và lưu lý do hủy.<br>6.a.2: Hệ thống giữ nguyên giỏ, không làm giảm tồn ròng và thông báo thanh toán thất bại.<br>6.a.3: Ca sử dụng kết thúc. Người dùng có thể xem đơn hủy qua UC-ORD-01 hoặc thử lại từ bước 4 để tạo đơn mới.<br><br>**b)** Không lưu được đơn hoặc bản chụp dòng hàng<br>6.b.1: Hệ thống hoàn tác giao dịch, không lưu đơn dở dang và không trừ tồn.<br>6.b.2: Hệ thống báo lỗi và giữ giỏ để người dùng kiểm tra trước khi thử lại từ bước 4.<br><br>Tại bước 7:<br>**a)** Không thể hoàn tất đơn hoặc trừ đủ hàng<br>7.a.1: Hệ thống hoàn tác cả đơn và mọi thay đổi tồn đã thực hiện trong giao dịch.<br>7.a.2: Hệ thống báo thất bại và giữ giỏ. Không có đơn `PAID` hoặc `CANCELED` phát sinh từ lỗi này.<br>7.a.3: Người dùng kiểm tra lại các dòng hàng.<br>(Quay lại bước 1 của luồng sự kiện chính.) |

### 7.8. UC-ORD-01 — Tra cứu đơn hàng · FR-02, FR-12

Đối chiếu [Hình 14](#fig-14).

| ***Tên Use case*** | Tra cứu đơn hàng |
|---|---|
| ***Tác nhân (Actor)*** | Quản lý cửa hàng (`MANAGER`, gồm `MANAGER + STAFF`), nhân viên bán hàng (`STAFF` thuần), khách hàng (`CUSTOMER`) |
| ***Level*** | User-goal |
| ***Mô tả ngắn (Brief)*** | Quản lý xem đơn toàn cửa hàng (chỉ đọc). Nhân viên (`STAFF` thuần) và khách hàng (`CUSTOMER`) chỉ tra cứu các đơn do mình lập (`A-07`, `D17`). |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Người dùng đã đăng nhập với vai trò `MANAGER`, `STAFF` hoặc `CUSTOMER`. |
| ***Kết quả***<br>***(Postconditions)*** | - Người dùng xem được danh sách và chi tiết đơn trong phạm vi quyền.<br>- Thông tin sản phẩm, giá bán, khuyến mãi và bản chụp thanh toán an toàn phản ánh thời điểm lập đơn.<br>- Việc tra cứu không làm thay đổi đơn, giỏ hàng hoặc tồn kho. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Người dùng mở lịch sử đơn hàng hoặc truy cập đường dẫn chi tiết của một đơn. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Người dùng mở lịch sử đơn hàng.<br>2. Người dùng nhập mã đơn hoặc chọn trạng thái, sau đó gửi yêu cầu tìm kiếm.<br>3. Hệ thống kiểm tra bộ lọc và giới hạn kết quả theo quyền. Quản lý xem toàn cửa hàng, nhân viên thuần và khách hàng chỉ xem đơn mình lập.<br>4. Hệ thống hiển thị đơn mới nhất trước, mặc định 20 đơn mỗi trang.<br>5. Người dùng chọn một đơn. Hệ thống kiểm tra mã định danh và quyền xem đơn đó.<br>6. Hệ thống hiển thị người lập, thời gian, phương thức/trạng thái thanh toán, mã tham chiếu, bản chụp thanh toán (`cashReceived`/`changeAmount` với `CASH`; không CVV/full card với `CREDIT_CARD`), từng dòng hàng, các khoản giảm và tổng tiền tại thời điểm bán. |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Mở trực tiếp đường dẫn chi tiết đơn<br>1.a.1: Người dùng mở đường dẫn của đơn cần xem.<br>1.a.2: Hệ thống chuyển đến bước 5 để kiểm tra mã định danh và quyền truy cập trước khi hiển thị chi tiết.<br><br>Tại bước 2:<br>**a)** Tìm theo người lập đơn<br>2.a.1: Quản lý (`MANAGER` / `MANAGER + STAFF`) nhập tên đăng nhập của người lập đơn.<br>2.a.2: Quản lý chọn trạng thái nếu cần rồi nhấn **Tìm kiếm**.<br>2.a.3: Hệ thống tiếp tục ở bước 3 với các điều kiện vừa nhập.<br><br>Tại bước 6:<br>**a)** Xem đơn đã hủy<br>6.a.1: Hệ thống xác định đơn có trạng thái `CANCELED`.<br>6.a.2: Hệ thống hiển thị lý do hủy cùng thông tin đơn tại thời điểm giao dịch.<br>6.a.3: Người dùng xem thông tin và kết thúc tra cứu. |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 3:<br>**a)** Trạng thái hoặc tham số phân trang không hợp lệ<br>3.a.1: Hệ thống báo tham số sai và không áp dụng yêu cầu lọc đó.<br>3.a.2: Người dùng chọn lại bộ lọc hoặc trang hợp lệ.<br>(Quay lại bước 2 của luồng sự kiện chính.)<br><br>Tại bước 4:<br>**a)** Không có đơn phù hợp<br>4.a.1: Hệ thống báo danh sách trống và giữ tiêu chí đã chọn.<br>4.a.2: Người dùng đổi điều kiện hoặc chọn **Tất cả** ở bước 2.<br><br>Tại bước 5:<br>**a)** Nhân viên thuần (`STAFF`) hoặc khách hàng (`CUSTOMER`) yêu cầu xem đơn của người khác<br>5.a.1: Máy chủ từ chối truy cập và trả HTTP 403.<br>5.a.2: Hệ thống không hiển thị nội dung đơn. Người dùng có thể trở về danh sách ở bước 1.<br><br>**b)** Mã định danh sai định dạng hoặc đơn không tồn tại<br>5.b.1: Hệ thống trả HTTP 404 và thông báo không tìm thấy đơn.<br>5.b.2: Người dùng có thể trở về bước 2 để tìm lại theo mã đơn. |

<a id="uml"></a>

## 8. Sơ đồ phân tích và thiết kế

Riêng [Hình 2](#fig-2) dùng sơ đồ lớp mức yêu cầu tại `uml/srs/requirements-class.*` (sơ đồ lớp phân tích đầy đủ `t04_02` được giữ nguyên trong T04 để đưa vào tài liệu phân tích sau); 15 hình còn lại dùng chung tệp ảnh với T04–T07. Số hình theo [bảng kiểm sơ đồ trong T08](reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md#uml-review). Mở **Xem ảnh lớn** dưới mỗi hình để phóng to bản SVG.

[Lớp mức yêu cầu](#analysis) · [Sản phẩm](#products) · [Đơn hàng và thanh toán](#sales) · [Kiến trúc và phân quyền](#architecture) · [Lớp thiết kế](#design)

<a id="analysis"></a>

### 8.1. Sơ đồ lớp mức yêu cầu (Mô hình khái niệm miền) · SRS

<a id="fig-2"></a>

![Sơ đồ lớp mức yêu cầu — Mô hình khái niệm miền nghiệp vụ của BonsaiCare](uml/srs/requirements-class.png)

*Hình 2. Sơ đồ lớp mức yêu cầu — Mô hình khái niệm miền nghiệp vụ của BonsaiCare.* [Xem ảnh lớn](uml/srs/requirements-class.svg) · [Mã PlantUML](uml/srs/requirements-class.puml) · [Sơ đồ lớp phân tích chi tiết trong T04 (dùng cho tài liệu phân tích)](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-02)

- `UserAccount` đại diện tài khoản người dùng (`MANAGER`, `STAFF`, `CUSTOMER`) tạo đơn bán/mua hoặc lập phiếu nhập; `ShoppingCart` chứa các dòng `CartItem` và áp tối đa một `Voucher` trước khi xác nhận giao dịch.
- `BonsaiProduct` lưu thông tin đặc thù sản phẩm chăm sóc cây cảnh (nhóm hàng, quy cách, loại cây phù hợp, mục đích chăm sóc, hạn dùng, giá bán, trạng thái); mỗi mã có đúng một bản ghi tồn `Inventory` và có thể xuất hiện trên nhiều phiếu nhập `StockReceipt`.
- `Order` chứa ít nhất một `OrderLine` (ghi nhận trực tiếp mã, tên, quy cách và đơn giá tại thời điểm bán để bảo toàn lịch sử theo `BR-08`) và gắn với `Payment` mô phỏng an toàn theo 05 phương thức tách kênh (`D15`, `D17`).
- `Voucher` và `OrderThresholdPolicy` mô hình hóa hai nguồn ưu đãi chính của `EX-05`.

Hình 2 dừng ở **mức yêu cầu** (mô hình khái niệm miền: các khái niệm nghiệp vụ và thuộc tính cốt lõi, không ghi kiểu dữ liệu, phương thức, enum hay lớp chụp kỹ thuật) để làm rõ phạm vi miền dữ liệu trong SRS (`D01`). **Sơ đồ lớp phân tích** chi tiết ([`t04_02` trong T04](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-02) — bổ sung kiểu dữ liệu, 11 enum, phương thức và tách lớp `OrderItemSnapshot`) được giữ nguyên để đưa vào tài liệu phân tích (`D02`), còn các mẫu thiết kế và lớp cài đặt nằm ở [Hình 8](#fig-8) (**Decorator**), [Hình 9](#fig-9) (**Strategy**) và [Hình 15–16](#fig-15) (Design Class Diagram).

<a id="products"></a>

### 8.2. Trình tự quản lý và tra cứu sản phẩm · T04

#### 8.2.1. Tạo và ngừng kinh doanh sản phẩm · UC-PRD-01

<a id="fig-3"></a>

![Tạo sản phẩm và khởi tạo tồn kho](uml/images/t04_03.png)

*Hình 3. Tạo sản phẩm và khởi tạo tồn kho.* [Xem ảnh lớn](uml/images/t04_03.svg) · [Thiết kế và mã PlantUML trong T04](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-03)

Khi quản lý tạo sản phẩm, hệ thống kiểm tra mã và thuộc tính trước khi lưu sản phẩm cùng bản ghi tồn ban đầu bằng 0. Số lượng nhập thực tế được ghi nhận qua [UC-INV-01](#uc-inv-01).

<a id="fig-4"></a>

![Ngừng kinh doanh sản phẩm](uml/images/t04_04.png)

*Hình 4. Ngừng kinh doanh sản phẩm.* [Xem ảnh lớn](uml/images/t04_04.svg) · [Thiết kế và mã PlantUML trong T04](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-04)

Sản phẩm ngừng kinh doanh không còn xuất hiện trong danh mục bán hàng. Đơn hàng và phiếu nhập đã lập vẫn giữ nguyên thông tin để tra cứu.

#### 8.2.2. Tìm kiếm và lọc sản phẩm · UC-PRD-02, EX-04

<a id="fig-5"></a>

![Tìm kiếm và lọc sản phẩm trong danh mục](uml/images/t04_05.png)

*Hình 5. Tìm kiếm và lọc sản phẩm trong danh mục.* [Xem ảnh lớn](uml/images/t04_05.svg) · [Thiết kế và mã PlantUML trong T04](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-05)

Tại `/catalog`, khách hàng và nhân viên chỉ xem sản phẩm đang kinh doanh. Máy chủ kết hợp từ khóa với các bộ lọc đã chọn và kiểm tra trạng thái sản phẩm kể cả khi người dùng truy cập trực tiếp bằng mã định danh.

<a id="sales"></a>

### 8.3. Đơn hàng, thanh toán và khuyến mãi · T05

#### 8.3.1. Trạng thái đơn hàng · BR-10

<a id="fig-6"></a>

![Vòng đời đơn hàng](uml/images/t05_01.png)

*Hình 6. Vòng đời đơn hàng.* [Xem ảnh lớn](uml/images/t05_01.svg) · [Thiết kế và mã PlantUML trong T05](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-01)

Theo mục 3, `OPEN` và `PAID` chỉ tồn tại trong lúc xử lý. Thanh toán thành công dẫn đến `COMPLETED`. Nếu thanh toán mô phỏng thất bại, hệ thống lưu đơn `CANCELED` kèm lý do và giữ giỏ. Các nhánh hoàn tác do lỗi kiểm tra hoặc lỗi hoàn tất không tạo đơn trong lịch sử.

#### 8.3.2. Trình tự bán tại quầy / khách hàng mua hàng · UC-SAL-01

<a id="fig-7"></a>

![Xác nhận giao dịch có áp dụng voucher, thanh toán Strategy và kiểm tra tồn kho](uml/images/t05_02.png)

*Hình 7. Xác nhận giao dịch có áp dụng voucher, thanh toán Strategy và kiểm tra tồn kho.* [Xem ảnh lớn](uml/images/t05_02.svg) · [Thiết kế và mã PlantUML trong T05](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-02)

Thêm vào giỏ không giữ hàng. Khi hai nhân viên hoặc hai khách hàng cùng chốt đơn vị cuối, giao dịch kiểm tra sau phải đọc lại tồn và dừng nếu hàng đã bán hết. Trước khi khóa kho, hệ thống kiểm tra kênh và dữ liệu thanh toán qua `PaymentProcessor.validate(paymentRequest, payableTotal, currentUser, now)` (`400` nếu sai). Nếu lỗi xảy ra trong lúc hoàn tất đơn, hệ thống hoàn tác cả đơn lẫn thay đổi tồn theo FR-11.

#### 8.3.3. Decorator trong tính tiền và khuyến mãi · FR-08, FR-09, EX-05

<a id="fig-8"></a>

![Tính giá và áp dụng khuyến mãi theo mẫu Decorator](uml/images/t05_03.png)

*Hình 8. Tính giá và áp dụng khuyến mãi theo mẫu Decorator.* [Xem ảnh lớn](uml/images/t05_03.svg) · [Thiết kế và mã PlantUML trong T05](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-03)

**Vấn đề và lý do chọn mẫu.** Một đơn có thể không có ưu đãi, dùng một voucher, được giảm theo ngưỡng hoặc kết hợp cả hai. Decorator cho phép ghép từng quy tắc giảm giá vào phép tính gốc mà không phải viết một lớp riêng cho mỗi tổ hợp.

| Vai trò | Lớp hoặc phương thức | Trách nhiệm |
|---|---|---|
| Component | `PriceCalculator` | Định nghĩa phép tính `calculate(context)` trả về `PriceBreakdown`, gồm tạm tính, các khoản giảm và tổng phải trả. |
| Concrete Component | `BaseOrderPriceCalculator` | Tính kết quả ban đầu trước khuyến mãi. |
| Decorator | `PricingDecorator` | Triển khai `PriceCalculator` và giữ tham chiếu `wrappedCalculator` đến một bộ tính cùng kiểu. |
| Template Method | `PricingDecorator.calculate()` | Giữ thứ tự gọi bộ tính bên trong rồi gọi `applyDiscount` của lớp con. Mỗi ưu đãi chỉ cần định nghĩa quy tắc giảm riêng. |
| Concrete Decorator | `PercentageVoucherDecorator` | Giảm theo tỷ lệ, làm tròn xuống và áp trần nếu có. |
| Concrete Decorator | `FixedAmountVoucherDecorator` | Giảm số tiền cố định, tối đa bằng số còn phải trả. |
| Concrete Decorator | `OrderThresholdDiscountDecorator` | Xét ngưỡng trên tạm tính gốc và giới hạn mức giảm theo số tiền còn lại sau voucher. |
| Factory | `PricingPipelineFactory` | Đọc chính sách từ `OrderThresholdPolicyRepository`, khởi tạo bộ tính gốc, bọc tối đa một lớp voucher rồi bọc lớp ưu đãi ngưỡng nếu bật. |
| Value Object | `PricingContext`, `PriceBreakdown`, `AppliedDiscount` | Giữ dữ liệu đầu vào và kết quả của từng bước tính để tra lại nguồn và số tiền của mỗi khoản giảm. |

**Ví dụ tại UC-SAL-01, bước 3 và 5.** Với đơn 500.000 đồng, voucher 10% và ưu đãi 20.000 đồng từ ngưỡng 500.000 đồng, thứ tự tính là `BaseOrderPriceCalculator` (500.000) → `PercentageVoucherDecorator` (450.000) → `OrderThresholdDiscountDecorator` (430.000). Kết quả vẫn đạt ngưỡng vì hệ thống xét trên 500.000 đồng ban đầu.

**Vị trí dự kiến** · Gói `com.oosd.bonsaicare.service.pricing` theo T05 và T07. `CartService.recalculate()` dùng kết quả để hiển thị giỏ. `SalesService.checkout()` tính lại và ghi các khoản giảm lớn hơn 0 thành các dòng tiền âm trên đơn.

#### 8.3.4. Strategy Pattern trong thanh toán mô phỏng · FR-09, D15, D17

<a id="fig-9"></a>

![Thanh toán mô phỏng theo mẫu Strategy](uml/images/t05_04.png)

*Hình 9. Thanh toán mô phỏng theo mẫu Strategy.* [Xem ảnh lớn](uml/images/t05_04.svg) · [Thiết kế và mã PlantUML trong T05](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-04)

**Vấn đề và lý do chọn mẫu.** Mỗi phương thức thanh toán (`CASH`, `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`) có kênh áp dụng, dữ liệu đầu vào, quy tắc kiểm tra, trạng thái thanh toán và bản chụp lịch sử khác nhau. **Strategy Pattern** tách riêng từng thuật toán thanh toán khỏi `SalesService`, giúp kiểm thử độc lập và mở rộng phương thức mới bằng cách thêm một lớp `implements PaymentStrategy` mà không sửa luồng checkout hiện có.

| Vai trò | Lớp hoặc Interface | Trách nhiệm |
|---|---|---|
| Context | `PaymentProcessor` | Tự đăng ký các `PaymentStrategy` từ Spring, lọc phương thức theo kênh (`allowedMethodsFor`), kiểm tra quyền chọn kênh trong `validate`, điều phối `process` và tạo `QrPaymentPreview`. |
| Strategy | `PaymentStrategy` | Định nghĩa hợp đồng `supports()`, `validate(...)` và `execute(...)`. |
| Concrete Strategy | `CashPaymentStrategy` | *(Kênh `STAFF`/`MANAGER + STAFF`)* Kiểm tra `cashReceived >= payableTotal`, tự tính `changeAmount = cashReceived - payableTotal`; lưu cả hai vào bản chụp; trả `PAID` kèm `paymentReference` dạng `GUID`. |
| Concrete Strategy | `CodPaymentStrategy` | *(Kênh `CUSTOMER`)* Kiểm tra tên, SĐT (`0...`), địa chỉ nhận; trả trạng thái `PENDING_COD` kèm `paymentReference` dạng `GUID`. |
| Concrete Strategy | `CreditCardPaymentStrategy` | *(Cả hai kênh)* Kiểm tra 16 số thẻ (Luhn), tên chủ thẻ (2–100 ký tự, không chỉ khoảng trắng), `MM/YY` chưa hết hạn, CVV; chỉ lưu `**** **** **** XXXX`, không lưu full số thẻ/CVV; trả `PAID` kèm `paymentReference` dạng `GUID`. |
| Concrete Strategy | `BankTransferQrPaymentStrategy` | *(Cả hai kênh)* Kiểm tra mã `qrTransferReference` khớp phiên và đã xác nhận chuyển khoản; trả `PAID` kèm `paymentReference` dạng `GUID`. |
| Concrete Strategy | `PayLaterPaymentStrategy` | *(Kênh `CUSTOMER`)* Kiểm tra kỳ hạn `14`/`30` ngày, chấp nhận điều khoản và `payableTotal <= 5.000.000 VND`; tính `paymentDueDate`; trả `DEFERRED` kèm `paymentReference` dạng `GUID`. |
| Salespoint / Value Object | `BonsaiPaymentMethod` *(extends `PaymentMethod`)*, `PaymentRequest`, `PaymentExecutionResult`, `QrPaymentPreview` | Mang dữ liệu thanh toán an toàn và tích hợp với cột `@Lob paymentMethod` trên `Order` của Salespoint. |

**Vị trí dự kiến** · Gói `com.oosd.bonsaicare.service.payment` theo T05 và T07 (`BonsaiPaymentMethod`, `PaymentMethodType`, `PaymentStatus` ở `model`; `InvalidPaymentException` ở `exception`).

<a id="architecture"></a>

### 8.4. Kiến trúc, phân quyền và tra cứu đơn · T06

#### 8.4.1. Các thành phần hệ thống · NFR-05

<a id="fig-10"></a>

![Kiến trúc thành phần của BonsaiCare](uml/images/t06_01.png)

*Hình 10. Kiến trúc thành phần của BonsaiCare.* [Xem ảnh lớn](uml/images/t06_01.svg) · [Thiết kế và mã PlantUML trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-01)

Với [nghiệp vụ nhập hàng](#uc-inv-01), `InventoryController` chuyển yêu cầu của quản lý cho `InventoryService`. Dịch vụ khóa bản ghi tồn trước khi đọc số lượng hiện có. Việc tăng tồn và lưu phiếu qua `StockReceiptRepository` phải cùng thành công hoặc cùng được hoàn tác. [Hình 15](#fig-15) thể hiện các lớp và phương thức liên quan.

#### 8.4.2. Đăng nhập, đăng ký khách hàng và kiểm tra quyền · UC-AUT-01, UC-AUT-02, BR-09

<a id="fig-11"></a>

![Đăng nhập và tạo phiên](uml/images/t06_02.png)

*Hình 11. Đăng nhập và tạo phiên.* [Xem ảnh lớn](uml/images/t06_02.svg) · [Thiết kế và mã PlantUML trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-02)

Sau khi xác thực thành công, hệ thống tạo phiên và xác định trang đích theo quyền của tài khoản như mục 2.2.

<a id="fig-12"></a>

![Kiểm tra quyền truy cập trên máy chủ](uml/images/t06_03.png)

*Hình 12. Kiểm tra quyền truy cập trên máy chủ.* [Xem ảnh lớn](uml/images/t06_03.svg) · [Thiết kế và mã PlantUML trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-03)

Sơ đồ lấy thao tác tạo sản phẩm làm ví dụ. Máy chủ kiểm tra phiên, mã CSRF và quyền quản lý trước khi chuyển yêu cầu tới `ProductController`. Người đã đăng nhập nhưng thiếu quyền nhận HTTP 403.

<a id="fig-13"></a>

![Đăng ký tài khoản khách hàng](uml/images/t06_04.png)

*Hình 13. Đăng ký tài khoản khách hàng.* [Xem ảnh lớn](uml/images/t06_04.svg) · [Thiết kế và mã PlantUML trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-04)

`AuthController` mở `/register` cho khách chưa đăng nhập và chuyển hướng người đã đăng nhập về trang đích. `AccountService.registerCustomer(...)` kiểm tra trùng tên đăng nhập (kể cả trùng đồng thời), băm BCrypt và gán cứng vai trò `CUSTOMER` qua Salespoint `UserAccountManagement` trước khi chuyển hướng PRG `/login?registered`.

#### 8.4.3. Lịch sử và chi tiết đơn hàng · UC-ORD-01, A-07

<a id="fig-14"></a>

![Tra cứu lịch sử và chi tiết đơn hàng theo vai trò](uml/images/t06_05.png)

*Hình 14. Tra cứu lịch sử và chi tiết đơn hàng theo vai trò.* [Xem ảnh lớn](uml/images/t06_05.svg) · [Thiết kế và mã PlantUML trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-05)

Quản lý (`MANAGER`, gồm `MANAGER + STAFF`) xem đơn toàn cửa hàng (chỉ đọc). Với **`STAFF` thuần và `CUSTOMER`**, `OrderQueryService` lọc danh sách theo tài khoản đăng nhập và kiểm tra lại chủ đơn khi mở chi tiết. Đơn không tồn tại trả HTTP 404. Đơn thuộc người khác trả HTTP 403.

<a id="design"></a>

### 8.5. Sơ đồ lớp thiết kế · T07

Trong Hình 15 và 16, nhãn `<<Salespoint>>` ngay trên tên lớp, interface hoặc enum cho biết kiểu đó do Salespoint cung cấp. Ví dụ, `Product` và `PaymentMethod` mang nhãn này, còn `BonsaiProduct`, `BonsaiOrder` và `BonsaiPaymentMethod` là các lớp con do BonsaiCare định nghĩa.

#### 8.5.1. Toàn hệ thống

<a id="fig-15"></a>

![Sơ đồ lớp thiết kế toàn hệ thống](uml/images/t07_01.png)

*Hình 15. Sơ đồ lớp thiết kế toàn hệ thống.* [Xem ảnh lớn](uml/images/t07_01.svg) · [Thiết kế và mã PlantUML trong T07](uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#t07-01)

`CartController` (`STAFF`, `MANAGER + STAFF` và `CUSTOMER`; chặn `MANAGER` thuần `403`) chuyển thao tác sửa giỏ cho `CartService` và yêu cầu xác nhận giao dịch cho `SalesService`. Cả hai dịch vụ dùng `PricingPipelineFactory` (Decorator) và `PaymentProcessor` (Strategy). Khi xác nhận giao dịch, `SalesService` kiểm tra lại giá, khuyến mãi, kênh và dữ liệu thanh toán trước khi khóa tồn và lưu kết quả vào đơn.

`InventoryService` và `SalesService` cùng tra cứu sản phẩm qua `BonsaiCatalog` và dùng dữ liệu tồn của `UniqueInventory`. `StockReceiptRepository` lưu phiếu nhập. Khi thành công, `OrderManagement` kích hoạt trừ kho một lần lúc hoàn tất đơn. Nếu thanh toán mô phỏng thất bại, các sự kiện trừ và hoàn kho trong cùng giao dịch giữ nguyên số tồn sau cùng. `BonsaiProduct`, `BonsaiOrder` và `BonsaiPaymentMethod` kế thừa các lớp tương ứng của Salespoint.

#### 8.5.2. Miền nghiệp vụ, Salespoint, Decorator và Payment Strategy

<a id="fig-16"></a>

![Quan hệ giữa các lớp nghiệp vụ, Salespoint, Decorator và Payment Strategy](uml/images/t07_02.png)

*Hình 16. Quan hệ giữa các lớp nghiệp vụ, Salespoint, Decorator và Payment Strategy.* [Xem ảnh lớn](uml/images/t07_02.svg) · [Thiết kế và mã PlantUML trong T07](uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#t07-02)

Trong thiết kế, `ShoppingCart` và `Inventory` ở [Hình 2](#fig-2) (tương ứng `ShoppingCart` và `InventoryRecord` ở sơ đồ lớp phân tích T04) ánh xạ sang `Cart` và `UniqueInventoryItem` của Salespoint. `BonsaiOrder` lưu bản chụp thông tin từng dòng hàng, các khoản giảm và bản chụp thanh toán an toàn tại thời điểm giao dịch. [Hình 8](#fig-8) mô tả Decorator tính giá và [Hình 9](#fig-9) mô tả Strategy thanh toán.

### 8.6. Tổng hợp sử dụng Salespoint Framework (Mục 9 đề bài)

| Nội dung Mục 9 | Tóm tắt trong BonsaiCare *(chi tiết đầy đủ xem [T06 Mục 6](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#6-tổng-hợp-05-nội-dung-bắt-buộc-sử-dụng-salespoint-framework-mục-9))* |
|---|---|
| 1. Thành phần Salespoint dùng lại | `Catalog` (`Product`, `Catalog<T>`), `Inventory` (`UniqueInventory`, `UniqueInventoryItem`, `Quantity`, `InventoryListeners`), `Orders` (`Cart`, `CartItem`, `Order`, `OrderLine`, `ChargeLine`, `OrderManagement`, `OrderStatus`), `User Accounts` (`UserAccount`, `UserAccountManagement`, `AuthenticationManagement`, `Role`, `Password`, `@LoggedIn`), kèm `PaymentMethod`, `BusinessTime` (`UTC+7`), `MonetaryAmount`. |
| 2. Lớp nhóm tự phát triển | 06 Controller mỏng (`Auth`, `Product`, `Inventory`, `Cart` gộp checkout, `Voucher` gộp threshold, `Order`), 07 Service, 04 Repository tùy chỉnh, thực thể/enum mở rộng (`BonsaiProduct`, `StockReceipt`, `Voucher`, `OrderThresholdPolicy`, `BonsaiOrder`, `BonsaiPaymentMethod`, `OrderItemSnapshot`), cụm **Decorator** (`service.pricing`) và cụm **Strategy** (`service.payment` — 05 chiến lược). |
| 3. Cơ chế tương tác OOP | (a) Kế thừa `Product`, `Catalog`, `Order`, `PaymentMethod`; (b) Kết tập/ủy quyền trong tầng Service; (c) Sự kiện miền `OrderCompleted`/`OrderCanceled` để `InventoryListeners` trừ/hoàn kho; (d) Adapter Spring Security qua `UserDetailsService` và `@LoggedIn`. |
| 4. Mở rộng Đề tài 25 | Hạn sử dụng theo nhóm (`D3`), khóa bất biến 4 trường (`D4`), lọc `EX-04` (`GENERAL` độc lập — `D6`), `StockReceipt` bất biến (`GUID`), `EX-05` Decorator + `OrderThresholdPolicy` trong DB (`D8`), 05 phương thức thanh toán mô phỏng tách chặt theo kênh (`D15`, `D17`). |
| 5. Nhất quán đơn & tồn kho | Một `@Transactional(rollbackFor = OrderCompletionFailure.class)` duy nhất; khóa `PESSIMISTIC_WRITE` theo `productId` tăng dần cho cả checkout và restock (`D12`); thất bại mô phỏng gọi `cancelOrder` cùng transaction (`tồn ròng = 0`, `D9`); `OrderItemSnapshot` và bản chụp thanh toán bất biến (`BR-08`). |

## 9. Tài liệu đối chiếu

- [Danh mục sơ đồ UML và ảnh xuất từ PlantUML](uml/README.md).
- [Đề bài và tiêu chí D01](project/do_an_quan_ly_ban_hang_salespoint.md) và [T00 — Bối cảnh, phạm vi và giả định](requirements/T00_boi_canh_va_pham_vi.md).
- [T01 — Sản phẩm và bộ lọc](requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md) và [T02 — Tồn kho, bán hàng và voucher](requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md).
- [T03 — Tài khoản, phân quyền, tra cứu và chất lượng](requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md) và [T08 — Quyết định thống nhất và ma trận truy vết](reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md).
- [T04 — Ca sử dụng và lớp phân tích](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md) và [T05 — Trạng thái đơn, trình tự bán hàng và khuyến mãi](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md).
- [T06 — Xác thực, phân quyền và tra cứu đơn](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md) và [T07 — Sơ đồ lớp thiết kế đầy đủ](uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md).
