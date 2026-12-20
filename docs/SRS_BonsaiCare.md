# BonsaiCare — Đặc tả yêu cầu phần mềm (SRS)

**Đề tài 25 · Quản lý cửa hàng sản phẩm chăm sóc cây cảnh · D01**

[Đặc tả ca sử dụng](#use-cases) · [Sơ đồ phân tích và thiết kế](#uml)

## 1. Giới thiệu

### 1.1. Mục đích

Cửa hàng đang theo dõi hàng hóa, tồn kho và đơn bán bằng các công cụ rời rạc. BonsaiCare tập trung các nghiệp vụ này vào một ứng dụng web để quản lý đối chiếu từng lần nhập, bán hàng, nhân viên tư vấn danh mục và theo dõi đơn hàng, còn khách hàng tự chọn sản phẩm, lập giỏ và thanh toán mô phỏng trên trình duyệt.

Tài liệu này xác định hành vi cần triển khai và kết quả dùng để nghiệm thu. Cấu trúc tham khảo [ISO/IEC/IEEE 29148:2018](https://www.iso.org/standard/72089.html). Các mã FR (chức năng), EX (mở rộng), BR (quy tắc nghiệp vụ) và NFR (phi chức năng) giữ theo hồ sơ dự án.

### 1.2. Phạm vi và giả định

- **Phạm vi** gồm quản lý sản phẩm, nhập kho, khách hàng tự mua, **04 phương thức thanh toán mô phỏng** (`COD`, `Thẻ tín dụng`, `Chuyển khoản QR`, `Trả sau` — theo **Strategy Pattern**, quyết định `D15`) và tra cứu đơn. Hai phần mở rộng được chọn là lọc sản phẩm theo đặc tính chăm sóc cây và áp dụng khuyến mãi.
- **Khách tự mua** (`ACT-03`, `CUSTOMER`) dùng tài khoản được cấp để lập giỏ hàng, áp voucher, chọn 1 trong 04 phương thức thanh toán mô phỏng và xác nhận mua trong `UC-SAL-01` (`D14`, `D15`). Nhân viên (`ACT-02`, `STAFF`) tra cứu danh mục để tư vấn và xem toàn bộ đơn hàng ở chế độ chỉ đọc; **không** dùng giỏ hàng và **không** thanh toán.
- Cửa hàng dùng **một kho** và bán theo đơn vị nguyên như túi, hộp, bao, cái hoặc bộ. Giá tính bằng đồng Việt Nam (VND), không tách thuế hay phụ phí.
- Bản này **không hỗ trợ** thanh toán trực tuyến thật, kết nối ngân hàng/ví điện tử/dịch vụ giao hàng thật (địa chỉ `COD`, mã QR `BANK_TRANSFER_QR`, thẻ tín dụng và hạn mức `PAY_LATER` đều chỉ ở mức mô phỏng mock — `D15`), quản lý nhiều chi nhánh hoặc nhiều lô trên cùng mã, mua hàng từ nhà cung cấp, điều chỉnh giảm kho thủ công, cảnh báo tồn thấp, báo cáo doanh thu, tự đăng ký tài khoản và quản trị tài khoản qua giao diện.

## 2. Mô tả tổng quan

### 2.1. Người dùng và quyền hạn

| Nghiệp vụ | Quản lý (`MANAGER`) | Nhân viên bán hàng (`STAFF`) | Khách hàng (`CUSTOMER`) |
|---|---|---|---|
| Tìm, lọc sản phẩm và xem tồn | Toàn bộ danh mục | Chỉ hàng đang kinh doanh | Chỉ hàng đang kinh doanh |
| Sửa danh mục, nhập kho, xem phiếu nhập | Có | Không | Không |
| Quản lý voucher và ưu đãi theo ngưỡng | Có | Không | Không |
| Lập giỏ, áp voucher, thanh toán mô phỏng (4 phương thức) | Không | Không | Tự mua hàng (`D15`) |
| Xem danh sách và chi tiết đơn | Toàn cửa hàng | Toàn cửa hàng (chỉ đọc) | Chỉ đơn do mình lập (`A-07`) |

Theo quyết định `D15`, chỉ `CUSTOMER` thực hiện lập giỏ hàng, áp voucher và thanh toán; `STAFF`, `MANAGER` thuần và `MANAGER + STAFF` đều bị chặn `403 Forbidden` tại `/cart/**` và `POST /sales/checkout`.

### 2.2. Giao diện và môi trường

Mặc định sau khi đăng nhập, khách hàng và nhân viên vào `/catalog`, quản lý vào `/products`, người kiêm quản lý và nhân viên vào `/`. Chỉ khách hàng (`CUSTOMER`) thấy lối tắt `/cart` và xác nhận thanh toán mô phỏng ngay trên `/cart`. Ứng dụng không kết nối cổng thanh toán bên ngoài.

Ứng dụng dùng Java 25, Spring Boot MVC, Salespoint, Thymeleaf và Bootstrap 5. Dữ liệu mặc định lưu trong tệp H2 tại `./data/bonsaicare`, có thể chuyển sang MySQL 8+. Hệ thống khởi tạo dữ liệu mẫu gồm sản phẩm, khuyến mãi và năm tài khoản (**một quản lý, một nhân viên, một kiêm nhiệm `MANAGER+STAFF` và hai khách hàng `customer1`, `customer2`**). Khởi động lại không tạo bản ghi trùng.

## 3. Yêu cầu chức năng

### 3.1. Truy cập hệ thống

| Mã | Yêu cầu |
|---|---|
| FR-01 | Cho phép đăng nhập bằng tên tài khoản và mật khẩu. Báo lỗi chung khi sai thông tin, báo riêng khi tài khoản bị vô hiệu hóa. Đăng xuất phải hủy phiên. Khi chưa đăng nhập hoặc hết phiên, chuyển người dùng về trang đăng nhập. |
| FR-02 | Hiển thị chức năng theo bảng quyền ở mục 2.1. Kiểm tra quyền trên máy chủ cho từng yêu cầu và từng đơn hàng, kể cả khi người dùng truy cập trực tiếp bằng đường dẫn (BR-09). |

### 3.2. Sản phẩm và tồn kho

| Mã | Yêu cầu |
|---|---|
| FR-03 | Tìm theo một phần mã hoặc tên, bỏ khoảng trắng ở hai đầu và không phân biệt hoa thường. Hiển thị giá, quy cách, đơn vị bán, tình trạng hạn dùng và số lượng tồn. |
| EX-04 | Kết hợp từ khóa, nhóm hàng, loại cây và mục đích chăm sóc. Sản phẩm phải thỏa mọi tiêu chí đã chọn. “Dùng chung” khớp mọi loại cây nhưng vẫn phải thỏa các tiêu chí khác. Khi không có kết quả, báo rõ và giữ bộ lọc. Cho phép đặt lại bộ lọc. |
| FR-04 | Cho quản lý thêm, sửa, ngừng kinh doanh và mở bán lại sản phẩm hợp lệ. Sản phẩm mới mặc định đang kinh doanh, tồn bằng 0. Không cho xóa sản phẩm khỏi cơ sở dữ liệu. |
| FR-05 | Cho quản lý tra cứu tồn theo mã hoặc tên hàng và lọc theo còn hàng, hết hàng hoặc tất cả. Khách hàng và nhân viên chỉ xem tồn ở danh mục (khách xem thêm trong giỏ). Khi tồn bằng 0, hiển thị “Hết hàng” và khóa nút thêm vào giỏ đối với khách hàng. |
| FR-06 | Khi nhập hàng hợp lệ, tăng tồn và lưu phiếu nhập trong cùng giao dịch. Nếu lỗi, giữ nguyên tồn và không tạo phiếu. Cho quản lý lọc lịch sử theo mã sản phẩm, xem phiếu mới nhất trước và không cho sửa phiếu đã lưu. |

**Điều kiện nhập và bán** (BR-01, BR-02) yêu cầu số lượng là số nguyên dương. Chỉ cho nhập kho, thêm vào giỏ và xác nhận bán khi sản phẩm đang kinh doanh và chưa quá hạn (nếu có hạn dùng). Hàng hết hạn phải có nhãn cảnh báo và bị chặn giao dịch dù vẫn còn tồn.

### 3.3. Giỏ hàng và khuyến mãi

| Mã | Yêu cầu |
|---|---|
| FR-07 | Hệ thống lưu giỏ, mã voucher và mã tham chiếu chuyển khoản QR theo phiên đăng nhập (`CUSTOMER`). Khi đăng xuất hoặc hết phiên, hệ thống xóa toàn bộ. Cho khách hàng thêm, đổi số lượng hoặc xóa mặt hàng. Cộng dồn khi thêm cùng mã. Từ chối thay đổi nếu số lượng mới không hợp lệ hoặc vượt tồn. Giỏ hàng không giữ chỗ và không làm giảm tồn. `STAFF` và `MANAGER` bị chặn `403`. |
| FR-08 | Máy chủ tính thành tiền từng dòng bằng đơn giá nhân số lượng. Tạm tính là tổng các dòng trước giảm giá. Hiển thị tạm tính, từng khoản giảm và số phải trả sau mỗi lần thay đổi giỏ. Bỏ qua giá và tổng tiền do trình duyệt gửi lên (BR-03, BR-04). |
| EX-05 | Cho quản lý xem, tạo, sửa, bật hoặc tắt voucher và cấu hình một ưu đãi tự động theo ngưỡng, có hiệu lực ngay. Mỗi giỏ được dùng tối đa một voucher cùng một ưu đãi theo ngưỡng. Khách hàng (`CUSTOMER`) có thể áp dụng, gỡ hoặc thay mã. Kiểm tra lại ưu đãi khi giỏ thay đổi và lúc xác nhận giao dịch. |

**Thứ tự tính tiền** (EX-05)

1. **Xét voucher.** Mã phải đang bật, còn hiệu lực tại thời điểm áp dụng (kể cả hai đầu mốc) và tạm tính phải đạt mức tối thiểu. Nếu mã không hợp lệ hoặc có mã thứ hai, báo lý do và chặn thanh toán đến khi người dùng gỡ hoặc thay mã.
2. **Giảm theo voucher.** Với tỷ lệ nguyên từ 1% đến 99%, tính trên tạm tính, làm tròn xuống đến đồng rồi áp trần nếu có. Với voucher tiền cố định, giảm tối đa bằng tạm tính.
3. **Giảm theo ngưỡng.** Nếu chính sách đang bật và **tạm tính trước khi trừ voucher** đạt ngưỡng, giảm thêm tối đa bằng số tiền còn lại. Không ghi khoản giảm bằng 0 và không hoàn tiền thừa.

> Ví dụ, giỏ 500.000 đồng được giảm 10% bằng voucher, còn 450.000 đồng. Đơn vẫn đạt ngưỡng 500.000 đồng nên được giảm thêm 20.000 đồng. Khách trả **430.000 đồng**.

### 3.4. Xác nhận mua hàng, thanh toán mô phỏng (`D15`) và tra cứu đơn

| Mã | Yêu cầu |
|---|---|
| FR-09 | Chỉ khách hàng (`CUSTOMER`) chọn 01 trong **04 phương thức thanh toán mô phỏng** (`COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER` — **Strategy Pattern**), nhập/xác nhận dữ liệu tương ứng, chọn kết quả mô phỏng (mặc định thành công, có thể giả lập thất bại) và nhấn **Xác nhận mua hàng**. Máy chủ kiểm tra giỏ rỗng, số lượng, trạng thái, hạn dùng, giá, khuyến mãi, dữ liệu thanh toán (`InvalidPaymentException` `400` nếu sai) và tồn từng dòng; tính lại tổng tiền. |
| FR-10 | Lấy người lập từ tài khoản `CUSTOMER` đang đăng nhập. Lưu đơn, bản chụp dòng hàng và **bản chụp thanh toán an toàn** (`paymentMethodType`, `paymentStatus`, `paymentReference`, `paymentDetailsSnapshot` — chỉ 4 số cuối thẻ, không CVV — và `paymentDueDate` cho `PAY_LATER`) theo mục 4 (`BR-08`, `PAY-BR06`). |
| FR-11 | Kiểm tra tồn của toàn bộ đơn trước khi hoàn tất. Chỉ trừ đúng số lượng bán một lần khi đơn thành công (`COMPLETED`). Nếu thiếu một dòng, từ chối cả đơn. Các giao dịch đồng thời không được làm âm tồn (BR-05 đến BR-07). |
| FR-12 | Quản lý và nhân viên xem mọi đơn (chỉ đọc); khách hàng chỉ xem đơn mình lập (`A-07`). Liệt kê đơn mới nhất trước, mặc định 20 đơn mỗi trang. Cho tìm theo mã đơn, lọc theo trạng thái và xem chi tiết (gồm thông tin thanh toán an toàn). Quản lý và nhân viên được tìm thêm theo tên đăng nhập của người lập. Đơn hủy phải hiển thị lý do. |

**Quy tắc 04 phương thức thanh toán mô phỏng (`PAY-BR01`..`PAY-BR06`, `D15`)**

| Phương thức (`PaymentMethodType`) | Dữ liệu đầu vào & Ràng buộc kiểm tra | Trạng thái thanh toán khi thành công | Bản chụp an toàn lưu trên `BonsaiOrder` |
|---|---|---|---|
| `COD` (Thanh toán khi nhận hàng) | Họ tên nhận (2–100), SĐT (10–11 số bắt đầu `0`), địa chỉ (5–255) | `PENDING_COD` | Mã `COD-...`, người nhận/SĐT/địa chỉ |
| `CREDIT_CARD` (Thẻ tín dụng) | Số thẻ 16 số (kiểm tra Luhn), tên chủ thẻ, `MM/YY` chưa hết hạn, CVV 3–4 số | `PAID` | Mã `CC-...`, chỉ **`**** **** **** XXXX`**, tên chủ thẻ, `MM/YY` (**không lưu full số thẻ/CVV**) |
| `BANK_TRANSFER_QR` (Chuyển khoản QR) | Hiển thị QR mock (SVG/Canvas cục bộ); xác nhận đã CK và khớp `qrTransferReference` của phiên | `PAID` | Mã `QR-...`, mã GD & nội dung chuyển khoản |
| `PAY_LATER` (Mua trước trả sau) | Kỳ hạn `14` hoặc `30` ngày, đồng ý điều khoản, `payableTotal <= 5.000.000 VND` | `DEFERRED` | Mã `PL-...`, kỳ hạn & `paymentDueDate` (`dd/MM/yyyy`) |

Theo **BR-10**, `OPEN` và `PAID` là trạng thái trung gian bắt buộc của Salespoint 11.0.0 (`Order.complete()` kiểm tra `isPaid()`), không xuất hiện trong lịch sử. `BonsaiOrder.paymentStatus` tách bạch trạng thái thanh toán nghiệp vụ:

| Tình huống | Đơn hàng (`OrderStatus`) | Thanh toán (`PaymentStatus`) | Tồn kho | Giỏ hàng và phản hồi |
|---|---|---|---|---|
| Lỗi kiểm tra / đổi giá / dữ liệu thanh toán (`InvalidPaymentException` `400`) / thiếu tồn | Không lưu đơn | — | Không đổi | Giữ giỏ & trường hợp lệ trên form, báo nguyên nhân |
| Dữ liệu hợp lệ, giả lập thất bại (`simulateSuccess == false`) | `OPEN → CANCELED`, lưu lý do | `FAILED` | Không đổi (tồn ròng `= 0`) | Giữ giỏ, báo thất bại và cho thử lại bằng giao dịch mới |
| Dữ liệu hợp lệ, giả lập thành công (`simulateSuccess == true`) | `OPEN → PAID → COMPLETED` | `PAID` / `PENDING_COD` / `DEFERRED` | Trừ toàn bộ số lượng 1 lần | Xóa giỏ, mã voucher, làm mới mã QR; mở chi tiết đơn (PRG) |

## 4. Dữ liệu và ràng buộc

Mã sản phẩm và mã voucher dài 3–30 ký tự, gồm chữ, số, dấu gạch ngang hoặc gạch dưới. Hệ thống phải bỏ khoảng trắng hai đầu, chuyển thành chữ hoa và kiểm tra tính duy nhất trong từng loại mã. Không được sửa mã sau khi tạo.

| Dữ liệu | Nội dung và điều kiện |
|---|---|
| Sản phẩm | Mã, tên (2–150 ký tự), nhóm hàng, đơn vị bán, quy cách (2–100 ký tự), giá nguyên dương, trạng thái, ít nhất một loại cây và một mục đích chăm sóc. Nếu chọn “Dùng chung” thì không chọn thêm loại cây cụ thể. |
| Hạn sử dụng | Bắt buộc với phân bón, tùy chọn với đất trồng, không áp dụng cho bình tưới và dụng cụ cắt tỉa. Ngày ghi trên sản phẩm là ngày cuối được phép bán. Không cho tạo ở trạng thái đang bán hoặc mở bán lại hàng quá hạn. |
| Quy cách và lô hàng | Mỗi mã có một quy cách và tối đa một hạn dùng. Khác quy cách hoặc hạn dùng phải tạo mã mới. Khi tồn lớn hơn 0 hoặc đã có phiếu nhập hay đơn hàng, không cho sửa nhóm hàng, đơn vị bán, quy cách và hạn dùng. |
| Phiếu nhập | Mã duy nhất `PN-YYYYMMDD-NNNN`, mã và tên hàng lúc nhập, số lượng nhập, tồn trước và sau, người nhập, thời điểm và ghi chú tùy chọn tối đa 255 ký tự. |
| Khuyến mãi | Voucher có mã, loại và mức giảm, trần tùy chọn cho tỷ lệ, mức đơn tối thiểu, trạng thái và khoảng hiệu lực. Thời điểm kết thúc phải sau thời điểm bắt đầu. Chính sách theo ngưỡng có tên, trạng thái, ngưỡng và số tiền giảm. Mặc định bật mức giảm 20.000 đồng từ 500.000 đồng. Ngưỡng không âm, mức giảm cố định và trần nếu áp dụng phải dương. |
| Đơn hàng | Mã duy nhất `BC-YYYYMMDD-NNNN`, người lập (`CUSTOMER`), thời điểm, trạng thái đơn, **phương thức thanh toán (`COD`/`CREDIT_CARD`/`BANK_TRANSFER_QR`/`PAY_LATER`), trạng thái thanh toán (`PAID`/`PENDING_COD`/`DEFERRED`/`FAILED`), mã tham chiếu, bản chụp thanh toán an toàn (chỉ 4 số cuối thẻ, không CVV) và hạn trả sau nếu có**, lý do hủy nếu có, tạm tính, mã và điều kiện voucher đã áp dụng, từng khoản giảm, tổng giảm và số phải trả. Mỗi dòng lưu mã, tên, quy cách, đơn giá lúc bán, số lượng và thành tiền. |

## 5. Yêu cầu phi chức năng

| Mã | Tiêu chí kiểm tra |
|---|---|
| NFR-01 | Giao diện và thông báo bằng tiếng Việt. Biểu mẫu chỉ rõ trường lỗi, giữ dữ liệu hợp lệ. Trang lỗi không lộ chi tiết kỹ thuật. Dùng được ở chiều rộng 768 và 1.280 pixel. Từ trang chủ, vào mỗi chức năng chính trong tối đa 3 lần nhấp. |
| NFR-02 | Băm mật khẩu bằng BCrypt, bảo vệ cookie phiên bằng `HttpOnly`, chống giả mạo yêu cầu (CSRF) cho mọi thao tác thay đổi dữ liệu nghiệp vụ và **không lưu số thẻ đầy đủ/CVV** (`PAY-BR03`). Không lưu mật khẩu thật hoặc khóa bí mật trong Git. |
| NFR-03 | Kiểm tra quyền tại đường dẫn, thao tác nghiệp vụ và từng đơn hàng. Truy cập trái quyền sau đăng nhập phải trả HTTP 403, không tiết lộ dữ liệu hoặc thay đổi hệ thống. Mã đơn không tồn tại trả HTTP 404. |
| NFR-04 | Giữ dữ liệu đã lưu qua lần khởi động lại. Nhập kho và bán hàng phải cập nhật đầy đủ hoặc hoàn tác toàn bộ khi lỗi. Tính tiền chính xác đến đồng. Dùng giờ Việt Nam (UTC+7), hiển thị ngày theo `dd/MM/yyyy` và thời điểm theo `dd/MM/yyyy HH:mm:ss`. |
| NFR-05 | Tách giao diện, xử lý nghiệp vụ và lưu trữ. Dùng các mô-đun danh mục, kho, đơn hàng và tài khoản của Salespoint. Dùng mẫu **Decorator** để kết hợp các khoản giảm giá và mẫu **Strategy** cho 04 phương thức thanh toán mô phỏng (`D15`). |
| NFR-06 | Trên máy có JDK 25 và kết nối tải thư viện, người dùng phải chạy được ứng dụng và kiểm thử theo README bằng Maven Wrapper, không sửa mã nguồn. Hướng dẫn phải nêu cấu hình H2, MySQL và tài khoản mẫu. |
| NFR-07 | Tự động kiểm thử phân quyền, sản phẩm, số lượng, tính tiền, khuyến mãi, tồn kho và đơn hàng. Mục tiêu là toàn bộ ca kiểm thử nghiệp vụ đạt và bao phủ ít nhất 75% số dòng mã ở tầng dịch vụ. |

## 6. Kiểm chứng và truy vết

Các tình huống sau dùng để nghiệm thu. Mã TC dẫn đến ca kiểm thử chi tiết trong tài liệu nguồn.

| Ca kiểm thử | Thao tác | Kết quả mong đợi |
|---|---|---|
| TC-PRD-10 · EX-04 | Lọc cây bonsai, mục đích cắt tỉa và nhóm dụng cụ cắt tỉa | Kết quả gồm cả dụng cụ “Dùng chung” phù hợp và loại trừ sản phẩm sai nhóm hoặc mục đích. |
| TC-INV-02 · FR-06 | Nhập thêm 50 đơn vị khi tồn là 10 | Tồn mới là 60. Phiếu nhập ghi đúng tồn trước và sau. |
| TC-VCH-04 · EX-05 | Giỏ 600.000 đồng, voucher 10% trần 50.000 đồng, giảm thêm 20.000 đồng từ ngưỡng 500.000 đồng | Tổng giảm 70.000 đồng, phải trả 530.000 đồng. |
| TC-SAL-07 · FR-11 | Hai khách hàng (`customer1`, `customer2`) cùng mua đơn vị cuối cùng, cả hai chọn thanh toán thành công | Đúng một đơn hoàn tất, tồn bằng 0. Giỏ còn lại được giữ để sửa. |
| TC-ORD-03 · FR-02, FR-12 | Khách hàng mở trực tiếp đơn của khách hàng khác | Trả HTTP 403 và không hiển thị nội dung đơn. |
| TC-PAY-01 · FR-09, D15 | Khách thanh toán `COD` với họ tên, SĐT `0901234567`, địa chỉ hợp lệ | Đơn `COMPLETED`, `paymentStatus = PENDING_COD`, mã `COD-...`, trừ tồn 1 lần. |
| TC-PAY-02 · FR-09, D15 | Khách thanh toán `CREDIT_CARD` hợp lệ (Luhn, còn hạn, CVV) hoặc sai Luhn/hết hạn | Hợp lệ → `COMPLETED`, `PAID`, chỉ lưu `**** **** **** XXXX`; sai → `400`, `0` đơn, `0` trừ tồn. |
| TC-PAY-04 · FR-09, D15 | Khách thanh toán `BANK_TRANSFER_QR` chưa xác nhận / đúng mã phiên | Chưa xác nhận → `400`; đúng mã phiên → `COMPLETED`, `PAID`, mã `QR-...`. |
| TC-PAY-06 · FR-09, D15 | Khách thanh toán `PAY_LATER` `300k` (30 ngày) và `5.100k` (> hạn mức `5.000k`) | `300k` → `COMPLETED`, `DEFERRED`, lưu `paymentDueDate`; `5.100k` → `400`, `0` trừ tồn. |
| TC-CUS-01 · FR-03, FR-07, FR-08 | Khách thêm hai lần cùng mã còn hàng, sửa số lượng, xóa một dòng | Giỏ cộng dồn đúng mã, tính lại tổng sau mỗi thao tác và không giữ hàng. |
| TC-CUS-02 · FR-09 đến FR-12 | Khách xác nhận mua và chọn thanh toán mô phỏng thành công | Đơn `COMPLETED` thuộc khách, tồn giảm một lần, giỏ trống và khách xem được chi tiết đơn. |
| TC-CUS-03 · FR-09 đến FR-11 | Khách chọn giả lập thất bại rồi thử lại thành công | Đơn đầu `CANCELED` (`FAILED`) có lý do, tồn không đổi, giỏ được giữ. Lần sau tạo đơn mới và chỉ trừ kho một lần. |
| TC-CUS-04 · FR-02, FR-12 | Khách mở đơn khách khác hoặc trang quản lý kho; nhân viên gọi `/cart` hoặc `/sales/checkout` | Đều trả HTTP 403. Nhân viên và quản lý xem được toàn bộ đơn chỉ đọc. |
| TC-CUS-05 · FR-01, FR-07 | Khách đăng xuất rồi tài khoản khác đăng nhập cùng trình duyệt | Tài khoản sau không thấy giỏ hoặc voucher của khách trước. |

<a id="use-cases"></a>

## 7. Sơ đồ và đặc tả ca sử dụng

<a id="fig-1"></a>

![Ca sử dụng của quản lý, nhân viên và khách hàng](uml/images/t04_01.png)

*Hình 1. Ca sử dụng của quản lý, nhân viên và khách hàng.* [Xem ảnh lớn](uml/images/t04_01.svg) · [Thiết kế và mã PlantUML trong T04](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-01)

`StoreManager` quản lý sản phẩm, nhập hàng, cấu hình khuyến mãi và xem đơn toàn cửa hàng. `SalesStaff` tra cứu danh mục để tư vấn và xem toàn bộ đơn hàng chỉ đọc (`D15`). Chỉ `Customer` thực hiện `UC-SAL-01` (lập giỏ hàng, áp voucher và thanh toán mô phỏng 04 phương thức).

Khi xác nhận giao dịch, hệ thống phải tính tiền, kiểm tra sản phẩm và tồn kho, rồi mô phỏng thanh toán (`include`). Áp voucher là tùy chọn (`extend`). Chỉ giao dịch hoàn tất mới làm giảm tồn kho. Quyền xem từng đơn được quy định tại mục 2.1 và minh họa trong [Hình 13](#fig-13).

**Quy tắc chung.** Từ mục 7.2 đến 7.7, người dùng phải có phiên đăng nhập hợp lệ. Máy chủ kiểm tra quyền theo mục 2.1 trước khi thực hiện. Nếu phiên hết hạn, hệ thống yêu cầu đăng nhập lại. Nếu sai quyền, hệ thống trả HTTP 403 và giữ nguyên dữ liệu.

**I. ĐẶC TẢ CHI TIẾT USECASE:**

### 7.1. UC-AUT-01 — Đăng nhập và đăng xuất · FR-01, FR-02

Đối chiếu [Hình 11](#fig-11) và [Hình 12](#fig-12).

| ***Tên Use case*** | Đăng nhập và đăng xuất |
|---|---|
| ***Tác nhân (Actor)*** | Quản lý cửa hàng, nhân viên bán hàng, khách hàng |
| ***Level*** |  |
| ***Mô tả ngắn (Brief)*** | Người dùng đăng nhập để sử dụng chức năng theo vai trò và đăng xuất để kết thúc phiên. |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Người dùng có tài khoản được cấp.<br>- Để đăng xuất, người dùng phải có phiên đăng nhập còn hiệu lực. |
| ***Kết quả***<br>***(Postconditions)*** | - Khi đăng nhập thành công, người dùng được chuyển đến trang đích và chỉ sử dụng được các chức năng theo quyền.<br>- Khi đăng xuất, phiên cũ hết hiệu lực. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Người dùng mở trang đăng nhập hoặc chọn **Đăng xuất**. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Người dùng mở trang đăng nhập.<br>2. Người dùng nhập tên tài khoản, mật khẩu và gửi biểu mẫu.<br>3. Hệ thống xác thực thông tin và kiểm tra trạng thái tài khoản.<br>4. Hệ thống tạo phiên, xác định vai trò và mở trang đích theo mục 2.2.<br>5. Khi người dùng chọn một chức năng, máy chủ kiểm tra phiên và quyền trước khi thực hiện. |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Người dùng đã đăng nhập<br>1.a.1: Người dùng mở lại trang đăng nhập.<br>1.a.2: Hệ thống kiểm tra phiên hiện tại và xác định vai trò.<br>1.a.3: Nếu phiên còn hiệu lực, hệ thống mở trang đích theo mục 2.2.<br>(Tiếp tục tại bước 5 của luồng sự kiện chính.)<br><br>Tại bước 5:<br>**a)** Người dùng đăng xuất<br>5.a.1: Người dùng chọn **Đăng xuất**.<br>5.a.2: Hệ thống hủy phiên và chuyển về trang đăng nhập.<br>5.a.3: Hệ thống thông báo đăng xuất thành công và kết thúc ca sử dụng. |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 2:<br>**a)** Thiếu tên tài khoản hoặc mật khẩu<br>2.a.1: Hệ thống từ chối biểu mẫu và báo thiếu thông tin.<br>2.a.2: Người dùng bổ sung thông tin và gửi lại ở bước 2.<br><br>**b)** Thiếu hoặc sai mã bảo vệ biểu mẫu (CSRF)<br>2.b.1: Máy chủ từ chối yêu cầu và trả HTTP 403.<br>2.b.2: Người dùng mở lại biểu mẫu để nhận mã bảo vệ mới.<br>(Quay lại bước 1 của luồng sự kiện chính.)<br><br>Tại bước 3:<br>**a)** Sai tên tài khoản hoặc mật khẩu<br>3.a.1: Hệ thống từ chối đăng nhập và không tạo phiên xác thực.<br>3.a.2: Hệ thống báo thông tin đăng nhập không đúng, không chỉ ra trường nào sai.<br>3.a.3: Hệ thống hiển thị lại biểu mẫu đăng nhập.<br>(Quay lại bước 2 của luồng sự kiện chính.)<br><br>**b)** Tài khoản bị vô hiệu hóa<br>3.b.1: Hệ thống dừng xác thực và báo tài khoản đã bị vô hiệu hóa.<br>3.b.2: Ca sử dụng kết thúc mà không cấp phiên đăng nhập.<br><br>Tại bước 5:<br>**a)** Phiên hết hạn<br>5.a.1: Máy chủ dừng yêu cầu, không trả dữ liệu nghiệp vụ.<br>5.a.2: Hệ thống chuyển người dùng về bước 1 để đăng nhập lại.<br><br>**b)** Tài khoản không có quyền thực hiện thao tác<br>5.b.1: Máy chủ từ chối yêu cầu, kể cả khi người dùng truy cập trực tiếp bằng đường dẫn.<br>5.b.2: Hệ thống trả HTTP 403, giữ nguyên dữ liệu và kết thúc yêu cầu. |

### 7.2. UC-PRD-01 — Quản lý sản phẩm · FR-04

Đối chiếu [Hình 3](#fig-3) và [Hình 4](#fig-4).

| ***Tên Use case*** | Quản lý sản phẩm |
|---|---|
| ***Tác nhân (Actor)*** | Quản lý cửa hàng |
| ***Level*** |  |
| ***Mô tả ngắn (Brief)*** | Quản lý tạo, sửa, ngừng kinh doanh hoặc mở bán lại sản phẩm trong danh mục. |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Quản lý đã đăng nhập với vai trò `MANAGER`.<br>- Hệ thống đã có danh sách nhóm hàng, đơn vị bán, loại cây và mục đích chăm sóc.<br>- Khi sửa hoặc đổi trạng thái, sản phẩm phải có trong danh mục. |
| ***Kết quả***<br>***(Postconditions)*** | - Sản phẩm mới có tồn kho bằng 0.<br>- Khi sửa hoặc đổi trạng thái, hệ thống giữ nguyên số tồn và thông tin trên các đơn cũ.<br>- Nếu dữ liệu không hợp lệ, hệ thống không lưu thay đổi. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Quản lý chọn **Thêm sản phẩm**, **Sửa**, **Ngừng kinh doanh** hoặc **Mở bán lại**. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Quản lý mở danh mục và chọn **Thêm sản phẩm**.<br>2. Quản lý nhập thông tin sản phẩm theo mục 4 rồi chọn **Lưu**.<br>3. Hệ thống chuẩn hóa mã, kiểm tra tính duy nhất, các trường bắt buộc, giá và hạn dùng.<br>4. Hệ thống tạo sản phẩm ở trạng thái đang kinh doanh, khởi tạo tồn bằng 0 và hiển thị sản phẩm vừa tạo. |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Sửa thông tin sản phẩm<br>1.a.1: Quản lý chọn sản phẩm và nhấn **Sửa**.<br>1.a.2: Hệ thống hiển thị thông tin hiện có và khóa các trường không được phép sửa theo mục 4.<br>1.a.3: Quản lý sửa thông tin và chọn **Lưu**. Hệ thống kiểm tra dữ liệu như bước 3.<br>1.a.4: Nếu hợp lệ, hệ thống cập nhật sản phẩm, giữ nguyên tồn kho và kết thúc thao tác.<br><br>**b)** Ngừng kinh doanh<br>1.b.1: Quản lý chọn sản phẩm đang bán và nhấn **Ngừng kinh doanh**.<br>1.b.2: Quản lý xác nhận thao tác.<br>1.b.3: Hệ thống chuyển sản phẩm sang trạng thái ngừng kinh doanh, loại khỏi danh mục bán hàng và giữ nguyên số tồn cùng lịch sử giao dịch.<br><br>**c)** Mở bán lại<br>1.c.1: Quản lý chọn sản phẩm đã ngừng kinh doanh và nhấn **Mở bán lại**.<br>1.c.2: Hệ thống kiểm tra thông tin sản phẩm và hạn dùng như bước 3.<br>1.c.3: Nếu hợp lệ, hệ thống chuyển sản phẩm sang trạng thái đang kinh doanh, giữ nguyên tồn kho và hiển thị lại trong danh mục bán hàng. |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 1:<br>**a)** Không tìm thấy sản phẩm cần sửa hoặc đổi trạng thái<br>1.a.1: Hệ thống trả HTTP 404 và dừng thao tác.<br>1.a.2: Quản lý tải lại danh mục và chọn lại sản phẩm ở bước 1.<br><br>**b)** Sản phẩm đã ngừng kinh doanh<br>1.b.1: Hệ thống từ chối yêu cầu ngừng bán lặp lại.<br>1.b.2: Hệ thống hiển thị trạng thái hiện tại và kết thúc thao tác.<br><br>Tại bước 3:<br>**a)** Mã sản phẩm mới bị trùng<br>3.a.1: Hệ thống đánh dấu trường mã, kể cả khi mã đã thuộc về sản phẩm ngừng bán.<br>3.a.2: Quản lý nhập mã khác tại bước 2 và lưu lại.<br><br>**b)** Thiếu thuộc tính bắt buộc hoặc giá không phải số nguyên dương<br>3.b.1: Hệ thống chỉ rõ trường sai và giữ lại các giá trị hợp lệ.<br>3.b.2: Quản lý sửa dữ liệu ở bước 2 rồi gửi lại.<br><br>**c)** Hạn sử dụng không hợp lệ<br>3.c.1: Hệ thống từ chối phân bón thiếu hạn hoặc sản phẩm có hạn sai định dạng hay đã quá hạn khi tạo hoặc mở bán lại.<br>3.c.2: Quản lý sửa hạn tại bước 2 nếu trường còn được phép sửa. Lô mới có hạn khác phải tạo mã mới từ bước 1.<br><br>**d)** Yêu cầu đổi mã, sửa trường đã khóa hoặc xóa hẳn sản phẩm<br>3.d.1: Hệ thống từ chối yêu cầu và giữ nguyên bản ghi.<br>3.d.2: Hệ thống nêu trường bị khóa hoặc lý do không thể xóa. Quản lý quay lại bước 1 để chọn thao tác phù hợp. |

### 7.3. UC-PRD-02 — Tìm và lọc sản phẩm · FR-03, FR-05, EX-04

Đối chiếu [Hình 5](#fig-5).

| ***Tên Use case*** | Tìm và lọc sản phẩm |
|---|---|
| ***Tác nhân (Actor)*** | Quản lý cửa hàng, nhân viên bán hàng, khách hàng |
| ***Level*** |  |
| ***Mô tả ngắn (Brief)*** | Người dùng tìm sản phẩm theo mã, tên hoặc đặc tính chăm sóc cây và kiểm tra khả năng bán. |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Người dùng đã đăng nhập với vai trò `MANAGER`, `STAFF` hoặc `CUSTOMER`.<br>- Người dùng đang ở màn hình danh mục. |
| ***Kết quả***<br>***(Postconditions)*** | - Hệ thống hiển thị những sản phẩm phù hợp trong phạm vi quyền hoặc thông báo không có kết quả.<br>- Việc tra cứu không làm thay đổi giỏ hàng hoặc tồn kho. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Người dùng chọn **Tìm kiếm**, áp dụng bộ lọc hoặc chọn **Đặt lại** trên màn hình danh mục. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Người dùng nhập một phần mã hoặc tên, chọn bộ lọc và nhấn **Tìm kiếm**.<br>2. Hệ thống kiểm tra tiêu chí, giới hạn danh mục theo vai trò rồi tìm các sản phẩm thỏa mọi điều kiện đã chọn.<br>3. Hệ thống hiển thị giá, quy cách, tình trạng hạn dùng và số lượng tồn của từng sản phẩm.<br>4. Người dùng xem mặt hàng phù hợp. Khách hàng hoặc nhân viên có thể chuyển sang UC-SAL-01. |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Chỉ tìm theo từ khóa<br>1.a.1: Người dùng nhập một phần mã hoặc tên sản phẩm và để trống các bộ lọc.<br>1.a.2: Người dùng chọn **Tìm kiếm**.<br>(Tiếp tục tại bước 2 của luồng sự kiện chính với từ khóa đã nhập.)<br><br>**b)** Chỉ lọc theo thuộc tính<br>1.b.1: Người dùng để trống từ khóa và chọn một hoặc nhiều tiêu chí về nhóm hàng, loại cây hoặc mục đích chăm sóc.<br>1.b.2: Người dùng áp dụng bộ lọc.<br>(Tiếp tục tại bước 2 của luồng sự kiện chính với các tiêu chí đã chọn.)<br><br>**c)** Đặt lại điều kiện tìm kiếm<br>1.c.1: Người dùng chọn **Đặt lại**.<br>1.c.2: Hệ thống xóa từ khóa và các tiêu chí lọc.<br>1.c.3: Hệ thống tiếp tục ở bước 2 với toàn bộ danh mục trong phạm vi quyền của người dùng. |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 2:<br>**a)** Giá trị lọc nằm ngoài danh mục cho phép<br>2.a.1: Hệ thống báo tiêu chí không hợp lệ và không áp dụng giá trị đó.<br>2.a.2: Người dùng chọn lại tiêu chí ở bước 1.<br><br>**b)** Không có sản phẩm phù hợp<br>2.b.1: Hệ thống hiển thị danh sách trống và giữ nguyên tiêu chí. Hàng ngừng kinh doanh không xuất hiện trong danh mục bán hàng kể cả khi nhập đúng mã.<br>2.b.2: Người dùng đổi tiêu chí hoặc đặt lại bộ lọc ở bước 1.<br><br>Tại bước 3:<br>**a)** Sản phẩm hết hàng hoặc quá hạn<br>3.a.1: Hệ thống gắn nhãn tương ứng và khóa thao tác thêm vào giỏ.<br>3.a.2: Máy chủ từ chối cả yêu cầu thêm trực tiếp. Khách hàng hoặc nhân viên có thể chọn sản phẩm khác ở bước 4. |

<a id="uc-inv-01"></a>

### 7.4. UC-INV-01 — Nhập hàng và xem phiếu nhập · FR-05, FR-06

Đối chiếu [Hình 10](#fig-10) và [Hình 14](#fig-14).

| ***Tên Use case*** | Nhập hàng và xem phiếu nhập |
|---|---|
| ***Tác nhân (Actor)*** | Quản lý cửa hàng |
| ***Level*** |  |
| ***Mô tả ngắn (Brief)*** | Quản lý theo dõi số lượng tồn, ghi nhận hàng nhập và đối chiếu các phiếu nhập đã lưu. |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Quản lý đã đăng nhập với vai trò `MANAGER`.<br>- Sản phẩm cần nhập đã có trong danh mục. |
| ***Kết quả***<br>***(Postconditions)*** | - Khi nhập thành công, hệ thống tạo một phiếu và tăng tồn đúng bằng số lượng nhập.<br>- Khi nhập thất bại hoặc chỉ tra cứu, hệ thống không tạo phiếu và không thay đổi tồn kho. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Quản lý mở màn hình tồn kho để tra cứu, chọn **Nhập thêm hàng** hoặc mở **Lịch sử phiếu nhập**. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Quản lý tìm sản phẩm trong kho và chọn **Nhập thêm hàng**.<br>2. Quản lý nhập số lượng, ghi chú nếu cần và xác nhận.<br>3. Hệ thống kiểm tra sản phẩm, trạng thái kinh doanh, hạn dùng, số lượng và độ dài ghi chú.<br>4. Hệ thống khóa bản ghi tồn, đọc số tồn hiện tại, tăng số lượng và lưu phiếu trong cùng giao dịch.<br>5. Hệ thống hiển thị mã phiếu và số tồn mới. |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Xem tồn kho theo sản phẩm<br>1.a.1: Quản lý nhập mã hoặc tên sản phẩm cần tra cứu.<br>1.a.2: Hệ thống hiển thị sản phẩm phù hợp và số lượng tồn hiện tại.<br>1.a.3: Quản lý kết thúc tra cứu mà không lập phiếu nhập.<br><br>**b)** Lọc theo tình trạng tồn kho<br>1.b.1: Quản lý chọn **Còn hàng** hoặc **Hết hàng**.<br>1.b.2: Hệ thống chỉ hiển thị sản phẩm có tồn lớn hơn 0 hoặc bằng 0 tương ứng.<br>1.b.3: Quản lý chọn **Tất cả** để bỏ điều kiện lọc hoặc kết thúc tra cứu.<br><br>**c)** Xem lịch sử phiếu nhập<br>1.c.1: Quản lý mở **Lịch sử phiếu nhập** và nhập mã sản phẩm.<br>1.c.2: Hệ thống liệt kê các phiếu tương ứng, mới nhất trước.<br>1.c.3: Quản lý đối chiếu số lượng nhập, tồn trước và tồn sau trên từng phiếu rồi kết thúc tra cứu. |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 3:<br>**a)** Không tìm thấy sản phẩm<br>3.a.1: Hệ thống trả HTTP 404 và không tạo phiếu.<br>3.a.2: Quản lý trở lại bước 1 để cập nhật danh sách.<br><br>**b)** Sản phẩm ngừng kinh doanh hoặc hết hạn<br>3.b.1: Hệ thống từ chối nhập và nêu rõ trạng thái của sản phẩm.<br>3.b.2: Quản lý mở bán lại nếu sản phẩm còn hợp lệ hoặc tạo mã mới cho lô có hạn khác qua UC-PRD-01.<br>3.b.3: Quản lý quay lại bước 1 để chọn đúng mã hàng.<br><br>**c)** Số lượng không phải số nguyên dương hoặc ghi chú vượt 255 ký tự<br>3.c.1: Hệ thống đánh dấu trường sai, giữ các trường hợp lệ và chưa cập nhật tồn.<br>3.c.2: Quản lý sửa thông tin và xác nhận lại ở bước 2.<br><br>Tại bước 4:<br>**a)** Không thể cập nhật kho hoặc lưu phiếu<br>4.a.1: Hệ thống hoàn tác giao dịch, kể cả phần tăng tồn đã thực hiện.<br>4.a.2: Hệ thống báo nhập hàng thất bại. Quản lý có thể tải lại tồn ở bước 1 trước khi thử lại. |

### 7.5. UC-VCH-01 — Quản lý khuyến mãi · EX-05, phần cấu hình

Đối chiếu [Hình 1](#fig-1) và [Hình 14](#fig-14).

| ***Tên Use case*** | Quản lý khuyến mãi |
|---|---|
| ***Tác nhân (Actor)*** | Quản lý cửa hàng |
| ***Level*** |  |
| ***Mô tả ngắn (Brief)*** | Quản lý thiết lập voucher và chính sách giảm giá tự động theo giá trị đơn hàng. |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Quản lý đã đăng nhập với vai trò `MANAGER`.<br>- Quản lý đang ở màn hình khuyến mãi. |
| ***Kết quả***<br>***(Postconditions)*** | - Cấu hình hợp lệ được áp dụng ngay khi tính lại giỏ hoặc xác nhận bán.<br>- Nếu cấu hình bị từ chối, hệ thống giữ nguyên cấu hình cũ.<br>- Số tiền trên các đơn đã lưu không thay đổi. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Quản lý chọn một thao tác trên voucher hoặc mở phần **Ưu đãi theo ngưỡng**. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Quản lý chọn **Tạo voucher**.<br>2. Quản lý nhập mã, loại giảm, mức giảm, trần nếu áp dụng, giá trị đơn tối thiểu, khoảng hiệu lực và trạng thái rồi chọn **Lưu**.<br>3. Hệ thống chuẩn hóa mã và kiểm tra cấu hình theo mục 3.3 và 4.<br>4. Hệ thống lưu cấu hình và cập nhật danh sách khuyến mãi. |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Sửa voucher<br>1.a.1: Quản lý chọn voucher hiện có và nhấn **Sửa**.<br>1.a.2: Hệ thống hiển thị thông tin và khóa trường mã voucher.<br>1.a.3: Quản lý sửa các thông số được phép và chọn **Lưu**.<br>(Tiếp tục tại bước 3 của luồng sự kiện chính.)<br><br>**b)** Bật hoặc tắt voucher<br>1.b.1: Quản lý chọn voucher và nhấn **Bật** hoặc **Tắt** theo trạng thái hiện tại.<br>1.b.2: Hệ thống kiểm tra yêu cầu thay đổi trạng thái của voucher đã chọn.<br>1.b.3: Hệ thống lưu trạng thái mới và cập nhật danh sách như bước 4.<br><br>**c)** Cấu hình ưu đãi theo ngưỡng<br>1.c.1: Quản lý chọn **Ưu đãi theo ngưỡng**.<br>1.c.2: Quản lý nhập tên, giá trị đơn tối thiểu, số tiền giảm và chọn trạng thái bật hoặc tắt.<br>1.c.3: Quản lý chọn **Lưu**. Hệ thống kiểm tra chính sách theo bước 3 và cập nhật cấu hình tại bước 4. |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 3:<br>**a)** Mã trùng, sai định dạng hoặc bị sửa sau khi tạo<br>3.a.1: Hệ thống từ chối lưu và nêu lý do tại trường mã.<br>3.a.2: Quản lý nhập mã mới hợp lệ hoặc giữ nguyên mã cũ khi chỉnh sửa, sau đó gửi lại biểu mẫu.<br><br>**b)** Thời điểm kết thúc không sau thời điểm bắt đầu<br>3.b.1: Hệ thống đánh dấu khoảng hiệu lực và giữ dữ liệu đã nhập.<br>3.b.2: Quản lý sửa thời gian ở bước 2 và gửi lại.<br><br>**c)** Tỷ lệ, trần, số tiền giảm hoặc ngưỡng không hợp lệ<br>3.c.1: Hệ thống chỉ rõ giới hạn bị vi phạm. Tỷ lệ phải là số nguyên từ 1% đến 99%, trần và số tiền giảm phải dương khi áp dụng, ngưỡng không được âm.<br>3.c.2: Quản lý sửa trường bị đánh dấu trên biểu mẫu tương ứng rồi tiếp tục ở bước 3. |

### 7.6. UC-SAL-01 — Khách hàng mua hàng và thanh toán mô phỏng · FR-07 đến FR-11, EX-05, D15

Đối chiếu [Hình 6](#fig-6), [Hình 7](#fig-7), [Hình 8](#fig-8) và [Hình 9](#fig-9).

| ***Tên Use case*** | Khách hàng mua hàng và thanh toán mô phỏng |
|---|---|
| ***Tác nhân (Actor)*** | Khách hàng (`CUSTOMER`) |
| ***Level*** |  |
| ***Mô tả ngắn (Brief)*** | Khách hàng dùng giỏ của phiên hiện tại để chọn hàng, áp khuyến mãi, chọn 01 trong 04 phương thức thanh toán mô phỏng (**Strategy Pattern**) và xác nhận mua hàng. |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Người dùng đã đăng nhập với vai trò `CUSTOMER`.<br>- Người dùng đã chọn sản phẩm qua UC-PRD-02. |
| ***Kết quả***<br>***(Postconditions)*** | - Khi thanh toán thành công, hệ thống lưu đơn `COMPLETED` (`paymentStatus` = `PAID` / `PENDING_COD` / `DEFERRED`), trừ tồn một lần, xóa giỏ và hiển thị chi tiết đơn.<br>- Khi dữ liệu hợp lệ nhưng thanh toán mô phỏng thất bại, hệ thống lưu đơn `CANCELED` (`paymentStatus = FAILED`) kèm lý do, giữ giỏ và không giảm tồn.<br>- Khi kiểm tra hoặc dữ liệu thanh toán sai, hệ thống không lưu đơn, không giảm tồn và giữ giỏ. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Khách hàng chọn **Thêm vào giỏ** trong danh mục. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Khách hàng chọn sản phẩm, nhập số lượng và thêm vào giỏ.<br>2. Hệ thống kiểm tra trạng thái, hạn dùng và tổng số lượng sau cộng dồn. Nếu hợp lệ, cập nhật giỏ và hiển thị tạm tính.<br>3. Khách hàng tùy chọn nhập một voucher. Hệ thống kiểm tra mã, tính giảm qua Decorator và sinh `QrPaymentPreview`.<br>4. Tại `/cart`, khách hàng kiểm tra số tiền, chọn **01 trong 04 phương thức** (`COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`), nhập/xác nhận dữ liệu thanh toán, chọn kết quả mô phỏng và nhấn **Xác nhận mua hàng** (`POST /sales/checkout`).<br>5. Máy chủ kiểm tra lại quyền `CUSTOMER`, giỏ, trạng thái, hạn dùng, giá, khuyến mãi, tính lại tổng tiền, kiểm tra dữ liệu thanh toán qua **`PaymentProcessor.validate(...)`** (`400` nếu sai), khóa bản ghi tồn và kiểm tra từng dòng.<br>6. `PaymentProcessor.process(...)` thực thi chiến lược. Hệ thống tạo đơn `OPEN` cho `CUSTOMER`, lưu bản chụp dòng hàng và thanh toán an toàn; nếu thành công chuyển sang `PAID`.<br>7. Hệ thống hoàn tất đơn `COMPLETED` (`paymentStatus` = `PAID`/`PENDING_COD`/`DEFERRED`) và trừ tồn một lần trong cùng giao dịch.<br>8. Sau khi lưu thành công, hệ thống xóa giỏ, voucher, làm mới mã QR phiên và mở trang chi tiết đơn (PRG). |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Sửa số lượng trong giỏ<br>1.a.1: Người dùng chọn dòng hàng và nhập số lượng mới.<br>1.a.2: Hệ thống tiếp tục ở bước 2 để kiểm tra số lượng thay thế và tính lại giỏ.<br><br>**b)** Xóa một dòng hàng<br>1.b.1: Người dùng chọn dòng hàng và nhấn **Xóa**.<br>1.b.2: Hệ thống loại bỏ dòng đã chọn và tính lại tạm tính.<br>1.b.3: Nếu giỏ còn hàng, hệ thống tiếp tục ở bước 3. Nếu giỏ rỗng, người dùng quay lại bước 1 để thêm hàng hoặc dừng giao dịch.<br><br>Tại bước 3:<br>**a)** Không sử dụng voucher<br>3.a.1: Người dùng bỏ qua ô nhập mã.<br>3.a.2: Hệ thống xét ưu đãi tự động theo tạm tính và hiển thị số phải trả.<br>3.a.3: Người dùng kiểm tra tổng tiền.<br>(Tiếp tục tại bước 4 của luồng sự kiện chính.)<br><br>**b)** Gỡ voucher đang áp dụng<br>3.b.1: Người dùng chọn **Gỡ mã**.<br>3.b.2: Hệ thống bỏ khoản giảm của voucher, xét lại ưu đãi theo ngưỡng và cập nhật tổng tiền.<br>3.b.3: Người dùng kiểm tra tổng tiền.<br>(Tiếp tục tại bước 4 của luồng sự kiện chính.)<br><br>**c)** Thay voucher<br>3.c.1: Người dùng gỡ mã hiện tại và nhập mã mới.<br>3.c.2: Hệ thống kiểm tra mã mới theo bước 3. Nếu mã không hợp lệ, hệ thống xử lý theo luồng lỗi tại bước 3.<br>3.c.3: Nếu mã hợp lệ, hệ thống tính lại các khoản giảm và hiển thị số phải trả.<br>(Tiếp tục tại bước 4 của luồng sự kiện chính.) |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 2:<br>**a)** Số lượng không phải số nguyên dương<br>2.a.1: Hệ thống từ chối cập nhật và giữ số lượng cũ nếu dòng hàng đã có trong giỏ.<br>2.a.2: Người dùng quay lại bước 1 để nhập lại hoặc xóa dòng.<br><br>**b)** Hàng đã ngừng bán hoặc quá hạn<br>2.b.1: Hệ thống báo mã hàng và lý do không thể bán, từ chối thêm hoặc tăng số lượng.<br>2.b.2: Người dùng loại bỏ dòng không hợp lệ nếu có rồi chọn sản phẩm khác ở bước 1.<br><br>**c)** Tổng số lượng cùng mã vượt tồn<br>2.c.1: Hệ thống báo số lượng còn có thể bán và giữ giỏ như trước khi sửa.<br>2.c.2: Người dùng giảm số lượng hoặc bỏ mặt hàng tại bước 1.<br><br>Tại bước 3:<br>**a)** Voucher không tồn tại, bị tắt, ngoài thời gian hiệu lực hoặc chưa đạt mức đơn tối thiểu<br>3.a.1: Hệ thống nêu lý do và chặn thanh toán khi mã không hợp lệ còn trong giỏ.<br>3.a.2: Người dùng gỡ mã, thay mã hoặc sửa giỏ ở bước 1.<br>3.a.3: Hệ thống tính lại các khoản giảm ở bước 3.<br><br>**b)** Người dùng nhập thêm mã thứ hai<br>3.b.1: Hệ thống từ chối cộng dồn, giữ mã thứ nhất và chặn xác nhận cho đến khi xử lý mã thứ hai.<br>3.b.2: Người dùng bỏ mã vừa nhập hoặc gỡ mã cũ trước khi áp mã mới ở bước 3.<br><br>Tại bước 5:<br>**a)** Giỏ rỗng hoặc có dòng hàng không còn hợp lệ<br>5.a.1: Hệ thống dừng xác nhận, nêu nguyên nhân và chỉ rõ mặt hàng bị ảnh hưởng nếu có.<br>5.a.2: Người dùng quay lại bước 1 để thêm hàng, sửa số lượng hoặc xóa dòng lỗi.<br><br>**b)** Đơn giá thay đổi sau khi thêm hàng<br>5.b.1: Hệ thống dừng giao dịch và cập nhật đơn giá mới vào giỏ.<br>5.b.2: Hệ thống tính lại tổng tiền và các ưu đãi ở bước 3.<br>5.b.3: Người dùng kiểm tra số tiền mới.<br>(Quay lại bước 4 của luồng sự kiện chính để xác nhận lại.)<br><br>**c)** Voucher mất hiệu lực sau khi đã áp dụng<br>5.c.1: Hệ thống dừng xác nhận, giữ giỏ và báo điều kiện không còn thỏa mãn.<br>5.c.2: Người dùng trở lại bước 3 để gỡ hoặc thay mã rồi xác nhận lại.<br><br>**d)** Thiếu tồn, kể cả khi người khác vừa mua đơn vị cuối<br>5.d.1: Hệ thống từ chối toàn bộ đơn, kể cả những dòng còn đủ hàng.<br>5.d.2: Hệ thống thông báo từng mặt hàng thiếu và số lượng còn lại.<br>5.d.3: Người dùng chọn mặt hàng cần điều chỉnh.<br>(Quay lại bước 1 của luồng sự kiện chính.)<br><br>Tại bước 6:<br>**a)** Thanh toán mô phỏng thất bại<br>6.a.1: Hệ thống chuyển đơn từ `OPEN` sang `CANCELED` và lưu lý do hủy.<br>6.a.2: Hệ thống giữ nguyên giỏ, không làm giảm tồn và thông báo thanh toán thất bại.<br>6.a.3: Ca sử dụng kết thúc. Người dùng có thể xem đơn hủy qua UC-ORD-01 hoặc thử lại từ bước 4 để tạo đơn mới.<br><br>**b)** Không lưu được đơn hoặc bản chụp dòng hàng<br>6.b.1: Hệ thống hoàn tác giao dịch, không lưu đơn dở dang và không trừ tồn.<br>6.b.2: Hệ thống báo lỗi và giữ giỏ để người dùng kiểm tra trước khi thử lại từ bước 4.<br><br>Tại bước 7:<br>**a)** Không thể hoàn tất đơn hoặc trừ đủ hàng<br>7.a.1: Hệ thống hoàn tác cả đơn và mọi thay đổi tồn đã thực hiện trong giao dịch.<br>7.a.2: Hệ thống báo thất bại và giữ giỏ. Không có đơn `PAID` hoặc `CANCELED` phát sinh từ lỗi này.<br>7.a.3: Người dùng kiểm tra lại các dòng hàng.<br>(Quay lại bước 1 của luồng sự kiện chính.) |

### 7.7. UC-ORD-01 — Tra cứu đơn hàng · FR-02, FR-12

Đối chiếu [Hình 13](#fig-13).

| ***Tên Use case*** | Tra cứu đơn hàng |
|---|---|
| ***Tác nhân (Actor)*** | Quản lý cửa hàng (`MANAGER`), nhân viên bán hàng (`STAFF`), khách hàng (`CUSTOMER`) |
| ***Level*** |  |
| ***Mô tả ngắn (Brief)*** | Quản lý và nhân viên tra cứu đơn của toàn cửa hàng (chỉ đọc). Khách hàng chỉ tra cứu các đơn do mình lập (`A-07`, `D15`). |
| ***Tiền điều kiện***<br>***(Preconditions)*** | - Người dùng đã đăng nhập với vai trò `MANAGER`, `STAFF` hoặc `CUSTOMER`. |
| ***Kết quả***<br>***(Postconditions)*** | - Người dùng xem được danh sách và chi tiết đơn trong phạm vi quyền.<br>- Thông tin sản phẩm, giá bán, khuyến mãi và bản chụp thanh toán an toàn phản ánh thời điểm lập đơn.<br>- Việc tra cứu không làm thay đổi đơn, giỏ hàng hoặc tồn kho. |
| ***Điều kiện kích hoạt use case***<br>***(Triggers – specific business event)*** | - Người dùng mở lịch sử đơn hàng hoặc truy cập đường dẫn chi tiết của một đơn. |
| ***Luồng sự kiện chính***<br>***(Main scenario, basic flow)*** | 1. Người dùng mở lịch sử đơn hàng.<br>2. Người dùng nhập mã đơn hoặc chọn trạng thái, sau đó gửi yêu cầu tìm kiếm.<br>3. Hệ thống kiểm tra bộ lọc và giới hạn kết quả theo quyền. Quản lý và nhân viên xem toàn cửa hàng, khách hàng chỉ xem đơn mình lập.<br>4. Hệ thống hiển thị đơn mới nhất trước, mặc định 20 đơn mỗi trang.<br>5. Người dùng chọn một đơn. Hệ thống kiểm tra mã định danh và quyền xem đơn đó.<br>6. Hệ thống hiển thị người lập, thời gian, phương thức/trạng thái thanh toán, mã tham chiếu, bản chụp thanh toán (không CVV/full card), từng dòng hàng, các khoản giảm và tổng tiền tại thời điểm bán. |
| ***Luồng thay thế***<br>***(Alternative Flow)*** | Tại bước 1:<br>**a)** Mở trực tiếp đường dẫn chi tiết đơn<br>1.a.1: Người dùng mở đường dẫn của đơn cần xem.<br>1.a.2: Hệ thống chuyển đến bước 5 để kiểm tra mã định danh và quyền truy cập trước khi hiển thị chi tiết.<br><br>Tại bước 2:<br>**a)** Tìm theo người lập đơn<br>2.a.1: Quản lý nhập tên đăng nhập của người lập đơn.<br>2.a.2: Quản lý chọn trạng thái nếu cần rồi nhấn **Tìm kiếm**.<br>2.a.3: Hệ thống tiếp tục ở bước 3 với các điều kiện vừa nhập.<br><br>Tại bước 6:<br>**a)** Xem đơn đã hủy<br>6.a.1: Hệ thống xác định đơn có trạng thái `CANCELED`.<br>6.a.2: Hệ thống hiển thị lý do hủy cùng thông tin đơn tại thời điểm giao dịch.<br>6.a.3: Người dùng xem thông tin và kết thúc tra cứu. |
| ***Luồng lỗi***<br>***(Exception flow)*** | Tại bước 3:<br>**a)** Trạng thái hoặc tham số phân trang không hợp lệ<br>3.a.1: Hệ thống báo tham số sai và không áp dụng yêu cầu lọc đó.<br>3.a.2: Người dùng chọn lại bộ lọc hoặc trang hợp lệ.<br>(Quay lại bước 2 của luồng sự kiện chính.)<br><br>Tại bước 4:<br>**a)** Không có đơn phù hợp<br>4.a.1: Hệ thống báo danh sách trống và giữ tiêu chí đã chọn.<br>4.a.2: Người dùng đổi điều kiện hoặc chọn **Tất cả** ở bước 2.<br><br>Tại bước 5:<br>**a)** Khách hàng hoặc nhân viên yêu cầu xem đơn của người khác<br>5.a.1: Máy chủ từ chối truy cập và trả HTTP 403.<br>5.a.2: Hệ thống không hiển thị nội dung đơn. Người dùng có thể trở về danh sách ở bước 1.<br><br>**b)** Mã định danh sai định dạng hoặc đơn không tồn tại<br>5.b.1: Hệ thống trả HTTP 404 và thông báo không tìm thấy đơn.<br>5.b.2: Người dùng có thể trở về bước 2 để tìm lại theo mã đơn. |

<a id="uml"></a>

## 8. Sơ đồ phân tích và thiết kế

Các hình trong mục 7 và 8 dùng chung tệp ảnh với T04–T07. Số hình theo [bảng kiểm sơ đồ trong T08](reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md#uml-review). Mở **Xem ảnh lớn** dưới mỗi hình để phóng to bản SVG.

[Lớp phân tích](#analysis) · [Sản phẩm](#products) · [Đơn hàng và thanh toán](#sales) · [Kiến trúc và phân quyền](#architecture) · [Lớp thiết kế](#design)

<a id="analysis"></a>

### 8.1. Sơ đồ lớp phân tích · T04

<a id="fig-2"></a>

![Các lớp nghiệp vụ và các mẫu thiết kế tính giá đơn hàng](uml/images/t04_02.png)

*Hình 2. Các lớp nghiệp vụ và các mẫu thiết kế tính giá đơn hàng.* [Xem ảnh lớn](uml/images/t04_02.svg) · [Thiết kế và mã PlantUML trong T04](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-02)

- `UserAccount` xác định người lập đơn (khách hoặc nhân viên) và người nhập hàng (quản lý). `ShoppingCart` chứa các dòng `CartItem` có thể sửa trước khi xác nhận.
- `BonsaiProduct` lưu thông tin hàng hóa. Mỗi mã có một `InventoryRecord` lưu số tồn hiện tại và có thể xuất hiện trên nhiều phiếu `StockReceipt`.
- `Order` chứa ít nhất một `OrderLine`. Mỗi dòng giữ một `OrderItemSnapshot` để việc đổi tên hoặc giá sản phẩm không làm thay đổi đơn cũ.
- `PricingContext` giữ tạm tính gốc của giỏ và thời điểm xét ưu đãi. `PriceBreakdown` tổng hợp các khoản giảm `AppliedDiscount` và số tiền phải trả. Khi thanh toán, hệ thống tính lại và lưu kết quả vào `Order`.

`PricingPipelineFactory` đóng vai trò **Factory**. Lớp này tạo bộ tính gốc rồi dùng mẫu **Decorator** để kết hợp tối đa một voucher và một ưu đãi theo ngưỡng. `PricingDecorator.calculate()` dùng **Template Method** để gọi bộ tính bên trong trước khi áp dụng quy tắc của lớp con. Cụm `PaymentProcessor` và `PaymentStrategy` dùng mẫu **Strategy** để đóng gói 04 phương thức thanh toán mô phỏng (`D15`). [Hình 8](#fig-8) và [Hình 9](#fig-9) mô tả chi tiết cách thiết kế hai mẫu này.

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

Theo mục 3.4, `OPEN` và `PAID` chỉ tồn tại trong lúc xử lý. Thanh toán thành công dẫn đến `COMPLETED`. Nếu thanh toán mô phỏng thất bại, hệ thống lưu đơn `CANCELED` kèm lý do và giữ giỏ. Các nhánh hoàn tác do lỗi kiểm tra hoặc lỗi hoàn tất không tạo đơn trong lịch sử.

#### 8.3.2. Trình tự khách hàng mua hàng · UC-SAL-01

<a id="fig-7"></a>

![Xác nhận giao dịch có áp dụng voucher, thanh toán Strategy và kiểm tra tồn kho](uml/images/t05_02.png)

*Hình 7. Xác nhận giao dịch có áp dụng voucher, thanh toán Strategy và kiểm tra tồn kho.* [Xem ảnh lớn](uml/images/t05_02.svg) · [Thiết kế và mã PlantUML trong T05](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-02)

Thêm vào giỏ không giữ hàng. Khi hai khách hàng cùng đặt mua đơn vị cuối, giao dịch kiểm tra sau phải đọc lại tồn và dừng nếu hàng đã bán hết. Trước khi khóa kho, hệ thống kiểm tra dữ liệu thanh toán qua `PaymentProcessor.validate(...)` (`400` nếu sai). Nếu lỗi xảy ra trong lúc hoàn tất đơn, hệ thống hoàn tác cả đơn lẫn thay đổi tồn theo FR-11.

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

#### 8.3.4. Strategy Pattern trong thanh toán mô phỏng · FR-09, D15

<a id="fig-9"></a>

![Thanh toán mô phỏng theo mẫu Strategy](uml/images/t05_04.png)

*Hình 9. Thanh toán mô phỏng theo mẫu Strategy.* [Xem ảnh lớn](uml/images/t05_04.svg) · [Thiết kế và mã PlantUML trong T05](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-04)

**Vấn đề và lý do chọn mẫu.** Mỗi phương thức thanh toán (`COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`) có dữ liệu đầu vào, quy tắc kiểm tra, trạng thái thanh toán và bản chụp lịch sử khác nhau. **Strategy Pattern** tách riêng từng thuật toán thanh toán khỏi `SalesService`, giúp kiểm thử độc lập và mở rộng phương thức mới bằng cách thêm một lớp `implements PaymentStrategy` mà không sửa luồng checkout hiện có.

| Vai trò | Lớp hoặc Interface | Trách nhiệm |
|---|---|---|
| Context | `PaymentProcessor` | Tự đăng ký các `PaymentStrategy` từ Spring, chọn chiến lược theo `PaymentMethodType`, điều phối `validate`/`process` và tạo `QrPaymentPreview`. |
| Strategy | `PaymentStrategy` | Định nghĩa hợp đồng `supports()`, `validate(...)` và `execute(...)`. |
| Concrete Strategy | `CodPaymentStrategy` | Kiểm tra tên, SĐT (`0...`), địa chỉ nhận; trả trạng thái `PENDING_COD` (`COD-...`). |
| Concrete Strategy | `CreditCardPaymentStrategy` | Kiểm tra 16 số thẻ (Luhn), tên chủ thẻ, `MM/YY` chưa hết hạn, CVV; chỉ lưu `**** **** **** XXXX`, không lưu full số thẻ/CVV; trả `PAID` (`CC-...`). |
| Concrete Strategy | `BankTransferQrPaymentStrategy` | Kiểm tra mã `qrTransferReference` khớp phiên và khách đã xác nhận chuyển khoản; trả `PAID` (`QR-...`). |
| Concrete Strategy | `PayLaterPaymentStrategy` | Kiểm tra kỳ hạn `14`/`30` ngày, chấp nhận điều khoản và `payableTotal <= 5.000.000 VND`; tính `paymentDueDate`; trả `DEFERRED` (`PL-...`). |
| Salespoint / Value Object | `BonsaiPaymentMethod` *(extends `PaymentMethod`)*, `PaymentRequest`, `PaymentExecutionResult`, `QrPaymentPreview` | Mang dữ liệu thanh toán an toàn và tích hợp với cột `@Lob paymentMethod` trên `Order` của Salespoint. |

**Vị trí dự kiến** · Gói `com.oosd.bonsaicare.service.payment` theo T05 và T07 (`BonsaiPaymentMethod`, `PaymentMethodType`, `PaymentStatus` ở `model`; `InvalidPaymentException` ở `exception`).

<a id="architecture"></a>

### 8.4. Kiến trúc, phân quyền và tra cứu đơn · T06

#### 8.4.1. Các thành phần hệ thống · NFR-05

<a id="fig-10"></a>

![Kiến trúc thành phần của BonsaiCare](uml/images/t06_01.png)

*Hình 10. Kiến trúc thành phần của BonsaiCare.* [Xem ảnh lớn](uml/images/t06_01.svg) · [Thiết kế và mã PlantUML trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-01)

Với [nghiệp vụ nhập hàng](#uc-inv-01), `InventoryController` chuyển yêu cầu của quản lý cho `InventoryService`. Dịch vụ khóa bản ghi tồn trước khi đọc số lượng hiện có. Việc tăng tồn và lưu phiếu qua `StockReceiptRepository` phải cùng thành công hoặc cùng được hoàn tác. [Hình 14](#fig-14) thể hiện các lớp và phương thức liên quan.

#### 8.4.2. Đăng nhập và kiểm tra quyền · UC-AUT-01, BR-09

<a id="fig-11"></a>

![Đăng nhập và tạo phiên](uml/images/t06_02.png)

*Hình 11. Đăng nhập và tạo phiên.* [Xem ảnh lớn](uml/images/t06_02.svg) · [Thiết kế và mã PlantUML trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-02)

Sau khi xác thực thành công, hệ thống tạo phiên và xác định trang đích theo quyền của tài khoản như mục 2.2.

<a id="fig-12"></a>

![Kiểm tra quyền truy cập trên máy chủ](uml/images/t06_03.png)

*Hình 12. Kiểm tra quyền truy cập trên máy chủ.* [Xem ảnh lớn](uml/images/t06_03.svg) · [Thiết kế và mã PlantUML trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-03)

Sơ đồ lấy thao tác tạo sản phẩm làm ví dụ. Máy chủ kiểm tra phiên, mã CSRF và quyền quản lý trước khi chuyển yêu cầu tới `ProductController`. Người đã đăng nhập nhưng thiếu quyền nhận HTTP 403.

#### 8.4.3. Lịch sử và chi tiết đơn hàng · UC-ORD-01, A-07

<a id="fig-13"></a>

![Tra cứu lịch sử và chi tiết đơn hàng theo vai trò](uml/images/t06_04.png)

*Hình 13. Tra cứu lịch sử và chi tiết đơn hàng theo vai trò.* [Xem ảnh lớn](uml/images/t06_04.svg) · [Thiết kế và mã PlantUML trong T06](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#t06-04)

Quản lý và nhân viên xem đơn toàn cửa hàng (chỉ đọc). Với khách hàng (`CUSTOMER`), `OrderQueryService` lọc danh sách theo tài khoản đăng nhập và kiểm tra lại chủ đơn khi mở chi tiết. Đơn không tồn tại trả HTTP 404. Đơn thuộc khách hàng khác trả HTTP 403.

<a id="design"></a>

### 8.5. Sơ đồ lớp thiết kế · T07

Trong Hình 14 và 15, nhãn `<<Salespoint>>` ngay trên tên lớp, interface hoặc enum cho biết kiểu đó do Salespoint cung cấp. Ví dụ, `Product` và `PaymentMethod` mang nhãn này, còn `BonsaiProduct`, `BonsaiOrder` và `BonsaiPaymentMethod` là các lớp con do BonsaiCare định nghĩa.

#### 8.5.1. Toàn hệ thống

<a id="fig-14"></a>

![Sơ đồ lớp thiết kế toàn hệ thống](uml/images/t07_01.png)

*Hình 14. Sơ đồ lớp thiết kế toàn hệ thống.* [Xem ảnh lớn](uml/images/t07_01.svg) · [Thiết kế và mã PlantUML trong T07](uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#t07-01)

`CartController` (chỉ `CUSTOMER`) chuyển thao tác sửa giỏ cho `CartService` và yêu cầu xác nhận mua hàng cho `SalesService`. Cả hai dịch vụ dùng `PricingPipelineFactory` (Decorator) và `PaymentProcessor` (Strategy). Khi xác nhận giao dịch, `SalesService` kiểm tra lại giá, khuyến mãi và dữ liệu thanh toán trước khi khóa tồn và lưu kết quả vào đơn.

`InventoryService` và `SalesService` cùng tra cứu sản phẩm qua `BonsaiCatalog` và dùng dữ liệu tồn của `UniqueInventory`. `StockReceiptRepository` lưu phiếu nhập. Khi thành công, `OrderManagement` kích hoạt trừ kho một lần lúc hoàn tất đơn. Nếu thanh toán mô phỏng thất bại, các sự kiện trừ và hoàn kho trong cùng giao dịch giữ nguyên số tồn sau cùng. `BonsaiProduct`, `BonsaiOrder` và `BonsaiPaymentMethod` kế thừa các lớp tương ứng của Salespoint.

#### 8.5.2. Miền nghiệp vụ, Salespoint, Decorator và Payment Strategy

<a id="fig-15"></a>

![Quan hệ giữa các lớp nghiệp vụ, Salespoint, Decorator và Payment Strategy](uml/images/t07_02.png)

*Hình 15. Quan hệ giữa các lớp nghiệp vụ, Salespoint, Decorator và Payment Strategy.* [Xem ảnh lớn](uml/images/t07_02.svg) · [Thiết kế và mã PlantUML trong T07](uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#t07-02)

Trong thiết kế, `ShoppingCart` và `InventoryRecord` ở [Hình 2](#fig-2) tương ứng với `Cart` và `UniqueInventoryItem` của Salespoint. `BonsaiOrder` lưu bản chụp thông tin từng dòng hàng, các khoản giảm và bản chụp thanh toán an toàn tại thời điểm giao dịch. [Hình 8](#fig-8) mô tả Decorator tính giá và [Hình 9](#fig-9) mô tả Strategy thanh toán.

## 9. Tài liệu đối chiếu

- [Danh mục sơ đồ UML và ảnh xuất từ PlantUML](uml/README.md).
- [Đề bài và tiêu chí D01](project/do_an_quan_ly_ban_hang_salespoint.md) và [T00 — Bối cảnh, phạm vi và giả định](requirements/T00_boi_canh_va_pham_vi.md).
- [T01 — Sản phẩm và bộ lọc](requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md) và [T02 — Tồn kho, bán hàng và voucher](requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md).
- [T03 — Tài khoản, phân quyền, tra cứu và chất lượng](requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md) và [T08 — Quyết định thống nhất và ma trận truy vết](reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md).
- [T04 — Ca sử dụng và lớp phân tích](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md) và [T05 — Trạng thái đơn, trình tự bán hàng và khuyến mãi](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md).
- [T06 — Xác thực, phân quyền và tra cứu đơn](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md) và [T07 — Sơ đồ lớp thiết kế đầy đủ](uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md).
