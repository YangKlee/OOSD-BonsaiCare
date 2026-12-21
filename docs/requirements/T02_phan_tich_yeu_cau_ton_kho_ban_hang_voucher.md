# [T02] Phân tích yêu cầu, Quy tắc nghiệp vụ & Đặc tả Use Case cụm Tồn kho – Bán hàng – Voucher

## 1. Thông tin tài liệu & Phạm vi nhiệm vụ `T02`

### 1.1. Thông tin chung

| Hạng mục | Chi tiết |
| :--- | :--- |
| **Mã nhiệm vụ** | `T02` *(liên kết backlog: `TASK-3`)* |
| **Tên nhiệm vụ** | Phân tích yêu cầu, quy tắc nghiệp vụ & đặc tả Use Case cụm Tồn kho – Bán hàng – Voucher |
| **Giai đoạn** | Giai đoạn 1 — Thu thập & Phân tích yêu cầu *(Bước 2, Mục 8.1 & Mục 13)* |
| **Đề tài** | Đề tài 25 — Quản lý cửa hàng sản phẩm chăm sóc cây cảnh (`OOSD-BonsaiCare`) |
| **Phụ trách** | Hùng |
| **Task phụ thuộc đầu vào** | `T00` *(Bối cảnh cửa hàng, giả định thanh toán mô phỏng, chốt `EX-05`)*; đối chiếu thuộc tính sản phẩm, ngừng kinh doanh & hạn sử dụng từ [`T01`](./T01_phan_tich_yeu_cau_va_use_case_san_pham.md) |
| **Sản phẩm đầu ra** | Đặc tả `FR-05` → `FR-11`, `EX-05`; bộ quy tắc nghiệp vụ `BR-01`..`BR-08`, `BR-10`, `EX05-BR01`..`EX05-BR08`; luồng bán hàng 9 bước; bảng trạng thái đơn hàng Salespoint 11.0.0; 02 bảng đặc tả Use Case chi tiết (`UC-SAL-01`, `UC-INV-01`); ma trận kiểm thử (`TC-INV-*`, `TC-SAL-*`, `TC-VCH-*`) |
| **Ngày lập** | 21/12/2026 |
| **Phiên bản** | 1.4 — Đồng bộ quyết định `D17`: khôi phục quyền bán hàng tại quầy cho `STAFF` (và `MANAGER + STAFF`) cùng `CUSTOMER` tự mua; bổ sung `CASH` (tính `changeAmount` phía máy chủ) thành **05 phương thức thanh toán mô phỏng tách chặt theo kênh** qua Strategy Pattern. |
| **Tài liệu tham chiếu** | - [Đề án quản lý bán hàng Salespoint](../project/do_an_quan_ly_ban_hang_salespoint.md) *(Mục 5.3, 5.4, 6, 8.1, 8.4, 9, 10.2, 12.2, 18)*<br>- [Kế hoạch giai đoạn đầu](../project/ke_hoach_giai_doan_dau.md) *(Chi tiết `T02`, phụ thuộc `T05`–`T08`)*<br>- [T00 — TASK-1 Bối cảnh và phạm vi](./T00_boi_canh_va_pham_vi.md)<br>- `docs/archive/BonsaiCare_Boi-canh-va-pham-vi_Chuan-hoa.docx` *(bản nháp lưu trữ của `T00`)*<br>- [T01 Đặc tả Sản phẩm – Danh mục](./T01_phan_tich_yeu_cau_va_use_case_san_pham.md)<br>- [Giới thiệu hệ thống](../../README.md) |

### 1.2. Phạm vi cụm Tồn kho – Bán hàng – Voucher & Ranh giới trách nhiệm

Cụm **Tồn kho – Bán hàng – Voucher** bao gồm giao dịch bán hàng tại quầy của nhân viên (`STAFF`, `MANAGER + STAFF`) và tự mua của khách hàng (`CUSTOMER`), thanh toán mô phỏng đa phương thức theo **Strategy Pattern** (`D15`, `D17`) và việc kiểm soát biến động tồn kho trong `OOSD-BonsaiCare`.
- Theo dõi số lượng tồn kho hiện tại (`FR-05`) và ghi nhận phiếu nhập thêm hàng (`FR-06`) do **Quản lý cửa hàng** (`ACT-01`, `MANAGER`) thực hiện.
- Quản lý giỏ hàng theo phiên làm việc (`FR-07`), tính toán tiền hàng và giảm giá hoàn toàn phía máy chủ (`FR-08`) — dành cho **`STAFF`, `MANAGER + STAFF` và `CUSTOMER`** (`MANAGER` thuần bị chặn `403`, `D1`, `D17`).
- Chức năng mở rộng **`EX-05`**: Quản lý CRUD cấu hình voucher khuyến mãi và **chính sách ưu đãi tự động theo ngưỡng đơn (`OrderThresholdPolicy`, 1 dòng trong CSDL tại `/vouchers`)** cho `MANAGER`, và `STAFF`/`CUSTOMER` áp dụng tối đa `01` mã voucher xếp chồng với tối đa `01` ưu đãi ngưỡng thông qua **Decorator Pattern**.
- Xác nhận giao dịch bằng **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (`FR-09`, **Strategy Pattern**, `D15`, `D17`: **`STAFF`/`MANAGER + STAFF`:** `CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`; **`CUSTOMER`:** `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`) ngay trên `/cart` (do `CartController` gộp xử lý `POST /sales/checkout`, **chuyển hướng PRG** khi thành công), phát hiện đổi giá giữa chừng (`PriceChangedException`), kiểm tra kênh & dữ liệu thanh toán (`InvalidPaymentException` `400`), lưu trữ bất biến đơn hàng (`orderCode` dạng `GUID`, `OrderItemSnapshot`, `appliedVoucherSnapshot` dạng `String`, bản chụp thanh toán an toàn kèm `cashReceived`/`changeAmount` cho `CASH`, không lưu full card/CVV cho `CREDIT_CARD`); lưu trạng thái **`CANCELED`** (`paymentStatus = FAILED`) kèm `cancelReason` (tồn ròng `= 0`) khi thanh toán mô phỏng thất bại; trừ tồn kho nguyên tử khi `COMPLETED` (`FR-11`, phân biệt `paymentStatus` = `PAID` / `PENDING_COD` / `DEFERRED`).

#### Ranh giới phối hợp với `T01` và `T03`

- **Với cụm Sản phẩm – Danh mục (`T01` — Dương):**
  - `T02` **không** định nghĩa lại thuộc tính sản phẩm hay luồng thêm/sửa/ngừng kinh doanh (`FR-04`, `EX-04`). `T02` tái sử dụng thực thể `BonsaiProduct` và thực thi các ràng buộc do `T01` bàn giao:
    - Khi tạo mới sản phẩm ở `FR-04`, tồn kho ban đầu được khởi tạo bằng `0` trong `UniqueInventory<UniqueInventoryItem>`; mọi lần tăng tồn thực hiện qua phiếu nhập `StockReceipt` (`FR-06`).
    - Trước khi thêm vào giỏ (`FR-07`) và trước khi xác nhận đơn (`FR-09`), `T02` kiểm tra lại `status == ACTIVE` (`BR-02`), quy tắc hạn sử dụng theo **`D3`** (`Phân bón` bắt buộc `expiryDate != null`, `Đất trồng` tùy chọn `expiryDate`, dụng cụ bền `null`), và nếu `expiryDate != null` thì kiểm tra `expiryDate >= today` theo múi giờ **`UTC+7` (`Asia/Ho_Chi_Minh`)** (`BR-PRD-07`, `BR-PRD-08`).
    - `T02` **không** cho phép xóa cứng sản phẩm hoặc sửa trực tiếp số lượng tồn trên biểu mẫu sản phẩm (`BR-PRD-04`).
- **Với cụm Tài khoản – Phân quyền – Tra cứu Đơn (`T03` — Vương):**
  - `T03` sở hữu `FR-01` (đăng nhập/đăng xuất), `FR-02` (phân quyền máy chủ), `FR-12` (tra cứu lịch sử & chi tiết đơn hàng), ma trận `BR-09` và `NFR-01`..`NFR-07`.
  - Mọi endpoint thuộc `T02` (xem kho, nhập hàng, quản lý voucher, giỏ hàng, thanh toán) đều chịu kiểm soát phân quyền phía máy chủ (`BR-09`, `NFR-03`). Riêng phạm vi đơn hàng ở `FR-12` (`D17`): `MANAGER` (và `MANAGER + STAFF`) xem toàn bộ đơn hàng cửa hàng (chỉ đọc); **`STAFF` thuần và `CUSTOMER` chỉ xem đơn do chính mình tạo** và phải kiểm tra quyền trên từng đơn (`A-07`).
  - `T02` cung cấp dữ liệu đầu ra chuẩn (`BonsaiOrder`, `OrderItemSnapshot`, các `ChargeLine` âm, `appliedVoucherSnapshot`, bản chụp thanh toán, `OrderStatus`, `PaymentStatus`) để `FR-12` hiển thị nguyên vẹn lịch sử ngay cả khi sản phẩm ngừng kinh doanh hoặc voucher đã sửa/tắt sau này (`BR-08`, `EX05-BR07`, `PAY-BR06`).
- **Ngoài phạm vi của `T02` (theo Mục 17 và `T00` Mục 3.4):**
  - Không tích hợp cổng thanh toán trực tuyến thật, giao hàng, nhiều chi nhánh, quản lý nhà cung cấp/đơn mua hàng (PO), kế toán chuyên sâu, quản lý nhiều lô hạn dùng (`FEFO`), giới hạn số lượt dùng voucher theo khách hàng, hay chương trình tích điểm; **không** có luồng xác nhận đã thu hộ `COD` sau giao hàng hay tất toán khoản trả sau `PAY_LATER` sau khi chốt đơn.
  - Không cài đặt chức năng hủy đơn sau hoàn tất (`EX-06`), cảnh báo sắp hết hàng tự động (`EX-03`), thống kê doanh thu (`EX-02`), hoặc audit tổng quát (`EX-08`) — lưu lịch sử phiếu nhập `StockReceipt` là một phần bắt buộc của `FR-06`, không phải `EX-08`.

### 1.3. Ánh xạ công nghệ & Lớp thiết kế cốt lõi (Salespoint 11.0.0)

Để đảm bảo nhất quán từ giai đoạn Phân tích (`T02`) đến Thiết kế UML (`T05`, `T07`) và Cài đặt (`D03`), tài liệu sử dụng thống nhất tên lớp nghiệp vụ và API đã xác minh của **Salespoint Framework 11.0.0**:

| Nhóm | Thành phần / Lớp | Nguồn gốc | Vai trò trong cụm `T02` |
| :--- | :--- | :--- | :--- |
| **Tồn kho** | `UniqueInventory<UniqueInventoryItem>`, `UniqueInventoryItem` (`hasSufficientQuantity`, `increaseQuantity`, `decreaseQuantity`), `InventoryManagement` (`verifyAndUpdate(Order)`, `updateStockForCanceledOrder(Order)`), `Quantity`, `Metric.UNIT` | Salespoint 11.0.0 | Lưu trữ, kiểm tra đủ số lượng và tăng/giảm tồn kho đơn vị theo mã sản phẩm |
| **Giỏ hàng & Đơn hàng** | `Cart`, `CartItem`, `Order`, `OrderLine`, `ChargeLine`, `OrderManagement<BonsaiOrder>` (`save`, `get`, `payOrder`, `completeOrder`, `cancelOrder`), `OrderStatus` (`OPEN`, `PAID`, `COMPLETED`, `CANCELED`), `OrderCompletionFailure`, `PaymentMethod` (lớp trừu tượng), `BusinessTime` | Salespoint 11.0.0 | Giỏ hàng theo phiên, đối tượng đơn hàng nền, dòng phụ thu/giảm giá âm, nền `PaymentMethod` (`@Lob` trên `Order`) và vòng đời đơn |
| **Thực thể & Enum miền** | `BonsaiProduct` *(kế thừa `Product` từ `T01`)*, `StockReceipt` (`receiptNumber`), `Voucher`, **`OrderThresholdPolicy`** (1 dòng DB), `BonsaiOrder` *(kế thừa `Order`, `orderCode`)*, `OrderItemSnapshot` (`@Embeddable`), **`BonsaiPaymentMethod`** *(kế thừa `PaymentMethod`)*, `DiscountType` (`PERCENTAGE`, `FIXED_AMOUNT`), **`PaymentMethodType`** (`CASH`, `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`), **`PaymentStatus`** (`PAID`, `PENDING_COD`, `DEFERRED`, `FAILED`) | Nhóm tự thiết kế | Bổ sung lịch sử nhập kho, cấu hình voucher & ưu đãi ngưỡng trực tiếp trên web, bản chụp bất biến đơn hàng/dòng hàng và thanh toán |
| **Repository tùy chỉnh** | `BonsaiCatalog`, `StockReceiptRepository`, `VoucherRepository`, **`OrderThresholdPolicyRepository`** | Nhóm tự thiết kế | Truy vấn sản phẩm, phiếu nhập, voucher và chính sách ưu đãi ngưỡng đơn |
| **Cụm Decorator (`EX-05`)** | `PriceCalculator`, `BaseOrderPriceCalculator`, `PricingDecorator`, `PercentageVoucherDecorator`, `FixedAmountVoucherDecorator`, `OrderThresholdDiscountDecorator`, `PricingPipelineFactory`, `PricingContext`, `PriceBreakdown`, `AppliedDiscount` | Nhóm tự thiết kế | Tính tiền nhiều tầng động (giá gốc → voucher `%` hoặc tiền cố định → ưu đãi ngưỡng đọc từ DB) và trả kết quả tách bạch (bỏ qua khoản giảm `0 đ`) |
| **Cụm Strategy (`service.payment`, `D15`, `D17`)** | `PaymentProcessor`, `PaymentStrategy`, **`CashPaymentStrategy`**, `CodPaymentStrategy`, `CreditCardPaymentStrategy`, `BankTransferQrPaymentStrategy`, `PayLaterPaymentStrategy`, `PaymentRequest` *(kèm `cashReceived`)*, `PaymentExecutionResult`, `QrPaymentPreview`, `InvalidPaymentException` | Nhóm tự thiết kế | Đóng gói kiểm tra kênh/đầu vào, xử lý mô phỏng và sinh bản chụp an toàn cho **05 phương thức thanh toán** tách chặt theo kênh (tự đăng ký qua Spring `List<PaymentStrategy>`) |
| **Tầng dịch vụ & Controller** | `InventoryService`, `VoucherService` *(gồm `OrderThresholdPolicy`)*, `CartService`, `SalesService`; **`CartController`** *(gộp xử lý giỏ & `POST /sales/checkout`, dùng `@SessionAttributes({"cart", "appliedVoucherCode", "qrTransferReference"})`, cho `STAFF` và `CUSTOMER`, bỏ `SalesController`)* | Nhóm tự thiết kế | Kiến trúc tinh gọn (`D12`, `D17`), tách biệt trách nhiệm khỏi Controller (`NFR-05`), đảm bảo giao dịch và khóa `PESSIMISTIC_WRITE` cho cả nhập hàng lẫn checkout |

> **Lưu ý về đơn vị tiền tệ (`A-04`):** Giá bán, ngưỡng đơn tối thiểu, số tiền giảm và tổng thanh toán dùng đơn vị **`VND` (số nguyên đồng)**; không sử dụng kiểu số thực nhị phân (`float`/`double`) trong tính toán để tránh sai số làm tròn (tương thích `MonetaryAmount` / JavaMoney của Salespoint và kiểu `long`/`BigDecimal` ở bước cài đặt).

---

## 2. Mô hình dữ liệu nghiệp vụ & Từ điển thuộc tính

Phần này đặc tả ở mức phân tích (khái niệm miền và ràng buộc nghiệp vụ) cho 04 thực thể cốt lõi thuộc phạm vi `T02` cùng enum `DiscountType`. Chi tiết khóa ngoại, chỉ mục và annotation JPA sẽ được chốt ở `T05` và `T07`.

### 2.1. Thực thể `StockReceipt` — Phiếu ghi nhận nhập thêm hàng (`FR-06`)

Mỗi lần Quản lý nhập thêm hàng cho một mã sản phẩm tạo ra một bản ghi `StockReceipt` bất biến để phục vụ đối chiếu và kiểm tra lại.

| STT | Thuộc tính | Định danh | Kiểu dữ liệu / Miền giá trị | Bắt buộc | Quy tắc ràng buộc & Ghi chú nghiệp vụ |
| :-: | :--- | :--- | :--- | :---: | :--- |
| 1 | **Mã phiếu nhập** | `id` / `receiptNumber` | `Long` (khóa chính) + `String` **duy nhất** định dạng **`GUID`** (`UUID` 36 ký tự chuẩn RFC 4122, tự sinh phía máy chủ — `D11`) | Có | Khóa kỹ thuật và mã hiển thị thân thiện phục vụ tra cứu/đối chiếu. |
| 2 | **Mã sản phẩm tham chiếu** | `product` (`productId` / `productCode`) | Tham chiếu `BonsaiProduct` + ảnh chụp `productCode`, `productName` | Có | Xác định mặt hàng được nhập; lưu kèm mã/tên chụp tại thời điểm nhập để dễ đối chiếu lịch sử kể cả khi tên sản phẩm sửa về sau. |
| 3 | **Số lượng nhập** | `quantity` | Số nguyên dương (`int`, `> 0`) | Có | Tuân thủ `BR-01` và `A-02`: số nguyên dương theo đơn vị bán (`Metric.UNIT`), ví dụ `50` túi, không chấp nhận `0`, số âm hoặc số thập phân. |
| 4 | **Tồn trước nhập** | `stockBefore` | Số nguyên `>= 0` | Có | Ảnh chụp số lượng tồn trong `UniqueInventoryItem` (sau khi khóa `PESSIMISTIC_WRITE`) ngay trước khi cộng thêm. |
| 5 | **Tồn sau nhập** | `stockAfter` | Số nguyên `> 0` | Có | Luôn thỏa `stockAfter = stockBefore + quantity`. |
| 6 | **Người thực hiện** | `performedBy` | `String` (`username`) | Có | Tài khoản vai trò `MANAGER` đang đăng nhập thực hiện nhập hàng (lấy từ phiên xác thực máy chủ, không nhận từ form client). |
| 7 | **Thời điểm nhập** | `receivedAt` | `LocalDateTime` *(múi giờ **`UTC+7` / `Asia/Ho_Chi_Minh`**, hiển thị **`dd/MM/yyyy HH:mm:ss`**)* | Có | Ghi nhận từ `BusinessTime.getTime()` phía máy chủ tại thời điểm lưu thành công (`D13`). |
| 8 | **Ghi chú nhập hàng** | `receiptNote` | `String` (tối đa `255` ký tự) | Không | Ghi chú tùy chọn (ví dụ số hóa đơn giấy, tình trạng kiện hàng). Vượt quá `255` ký tự bị từ chối. |

> **Ràng buộc bất biến:** `StockReceipt` là chứng từ lịch sử **chỉ thêm mới (`append-only`)**, không hỗ trợ sửa hoặc xóa trong phạm vi đồ án để đảm bảo khả năng đối chiếu tồn kho.

### 2.2. Thực thể `Voucher` & Enum `DiscountType` — Cấu hình mã giảm giá (`EX-05`)

Hỗ trợ cả voucher mẫu khởi tạo sẵn (`A-09`) lẫn màn hình quản lý CRUD của `MANAGER` (`EX05-BR03`).

**Enum `DiscountType`:**
- `PERCENTAGE`: Giảm theo tỷ lệ phần trăm (`0 < discountValue < 100`), có thể kèm trần giảm tối đa `maxDiscountAmount`.
- `FIXED_AMOUNT`: Giảm theo số tiền cố định (`discountValue > 0`, số nguyên đồng `VND`).

| STT | Thuộc tính | Định danh | Kiểu dữ liệu / Miền giá trị | Bắt buộc | Quy tắc ràng buộc & Ghi chú nghiệp vụ |
| :-: | :--- | :--- | :--- | :---: | :--- |
| 1 | **Định danh nội bộ** | `id` | `Long` / `UUID` (tự sinh) | Có | Khóa chính kỹ thuật. |
| 2 | **Mã voucher** | `code` | `String` (`3–30` ký tự, chữ/số/`-`/`_`) | Có | Duy nhất toàn hệ thống sau khi chuẩn hóa `trim().toUpperCase()` (`EX05-BR03`). **Bất biến tuyệt đối** sau khi tạo (`D8`) — không cho sửa hoặc trùng mã đã tồn tại (kể cả đang tắt `active = false`). |
| 3 | **Tên / Mô tả chương trình** | `description` | `String` (`2–200` ký tự) | Có | Hiển thị ngắn gọn cho người dùng hiểu điều kiện áp dụng (ví dụ: *"Giảm 10% tối đa 50.000đ cho đơn từ 200.000đ"*). |
| 4 | **Loại giảm giá** | `discountType` | Enum `DiscountType` (`PERCENTAGE` \| `FIXED_AMOUNT`) | Có | Quyết định công thức tính ở `PercentageVoucherDecorator` hoặc `FixedAmountVoucherDecorator` (`EX05-BR02`). |
| 5 | **Giá trị giảm** | `discountValue` | Số nguyên dương (`long`) | Có | - Nếu `PERCENTAGE`: **số nguyên `1..99`** (`D8`).<br>- Nếu `FIXED_AMOUNT`: `discountValue > 0` (số nguyên đồng `VND`). |
| 6 | **Mức giảm tối đa (trần)** | `maxDiscountAmount` | Số nguyên `> 0` (`VND`) hoặc `null` | Không | Chỉ áp dụng cho `PERCENTAGE` (`EX05-BR02`); nếu `null` thì không giới hạn trần (ngoài giới hạn không âm của đơn). Với `FIXED_AMOUNT`, hệ thống lưu `null`. |
| 7 | **Giá trị đơn tối thiểu** | `minOrderAmount` | Số nguyên `>= 0` (`VND`) | Có | Mặc định `0`. Đơn hàng phải đạt `subtotal >= minOrderAmount` mới đủ điều kiện áp dụng (`EX05-BR03`, `EX05-BR04`). |
| 8 | **Thời điểm bắt đầu hiệu lực** | `validFrom` | `LocalDateTime` (`UTC+7` / `Asia/Ho_Chi_Minh`, hiển thị `dd/MM/yyyy HH:mm:ss`) | Có | Bao gồm mốc bắt đầu (`validFrom <= now`). |
| 9 | **Thời điểm kết thúc hiệu lực** | `validTo` | `LocalDateTime` (`UTC+7` / `Asia/Ho_Chi_Minh`, hiển thị `dd/MM/yyyy HH:mm:ss`) | Có | Bao gồm mốc kết thúc (`now <= validTo`). Bắt buộc thỏa **`validTo > validFrom`** (lớn hơn hẳn — `D8`). |
| 10 | **Trạng thái kích hoạt** | `active` | `boolean` (`true` / `false`) | Có | Cho phép `MANAGER` bật/tắt voucher thay vì xóa cứng để giữ khả năng kiểm soát và truy vết (`EX05-BR03`, `EX05-BR07`). |
| 11 | **Người tạo / Cập nhật cuối** | `createdBy` / `updatedAt` | `username`, `LocalDateTime` | Không *(khuyến nghị)* | Thông tin truy vết thao tác cấu hình ở tầng quản trị. |

#### Thực thể `OrderThresholdPolicy` — Chính sách ưu đãi tự động theo ngưỡng đơn (`EX-05`, `D8`)

Cấu hình **01 bản ghi duy nhất (singleton row)** lưu trong CSDL (quản lý qua **`OrderThresholdPolicyRepository`** và tích hợp trực tiếp trong **`VoucherController` / `VoucherService`** — không cần thêm Controller/Service mới), giúp `MANAGER` tự bật/tắt và chỉnh sửa ngưỡng trên giao diện `/vouchers` mà không cần khởi động lại ứng dụng:

| STT | Thuộc tính | Định danh | Kiểu dữ liệu / Miền giá trị | Bắt buộc | Quy tắc ràng buộc & Giá trị seed mặc định (`DataInitializer`) |
| :-: | :--- | :--- | :--- | :---: | :--- |
| 1 | **Định danh** | `id` | `Long` (bản ghi đơn duy nhất) | Có | Seed idempotent nếu bảng trống. |
| 2 | **Trạng thái bật** | `enabled` | `boolean` | Có | Mặc định **`true`** (`D8`). |
| 3 | **Ngưỡng tạm tính tối thiểu** | `minOrderAmount` | `long` (`>= 0` VND) | Có | Mặc định **`500.000 VND`** (`D8`). So sánh với **tạm tính gốc trước voucher** (`subtotal >= minOrderAmount`). |
| 4 | **Số tiền giảm tự động** | `discountAmount` | `long` (`> 0` VND khi `enabled = true`) | Có | Mặc định **`20.000 VND`** (`D8`). Kẹp không âm theo `currentPayable`; bỏ qua `ChargeLine` nếu thực giảm `== 0 đ`. |
| 5 | **Nhãn hiển thị** | `label` | `String` (`2–150` ký tự) | Có | Mặc định **`"Ưu đãi đơn từ 500.000 VND"`**. |
| 6 | **Thời điểm cập nhật cuối** | `updatedAt` | `LocalDateTime` (`UTC+7`, `dd/MM/yyyy HH:mm:ss`) | Có | Ghi từ `BusinessTime.getTime()`. Thay đổi chỉ áp dụng cho đơn mới, **không** sửa đơn cũ (`EX05-BR07`). |

### 2.3. Thực thể `BonsaiOrder` — Đơn hàng *(kế thừa Salespoint `Order`)* (`FR-10`, `BR-08`, `BR-10`)

`BonsaiOrder` kế thừa trực tiếp `org.salespointframework.order.Order` *(xác minh từ `salespoint-framework-11.0.0.jar`)* để tái sử dụng `OrderLine`, `ChargeLine`, `OrderStatus`, `UserAccount.UserAccountIdentifier`, `PaymentMethod` (qua lớp con **`BonsaiPaymentMethod`**) và `OrderManagement<BonsaiOrder>`, đồng thời bổ sung các trường bản chụp nghiệp vụ & thanh toán cho BonsaiCare:

| STT | Thuộc tính | Định danh | Kiểu dữ liệu / Miền giá trị | Nguồn | Quy tắc ràng buộc & Ghi chú nghiệp vụ |
| :-: | :--- | :--- | :--- | :---: | :--- |
| 1 | **Mã định danh đơn hàng** | `id` *(OrderIdentifier)* / **`orderCode`** | `Order.OrderIdentifier` + `String` **duy nhất** định dạng **`GUID`** (`UUID` 36 ký tự chuẩn RFC 4122, tự sinh phía máy chủ — `D11`) | Salespoint / Nhóm | Khóa chính kỹ thuật (`id`) kèm mã hiển thị thân thiện (`orderCode`) phục vụ tra cứu và tìm kiếm ở `FR-12`. |
| 2 | **Người lập đơn** | `userAccountIdentifier` / `creatorUsernameSnapshot` | `UserAccount.UserAccountIdentifier` + `String` | Salespoint / Nhóm | Máy chủ lấy tài khoản `STAFF` (bán tại quầy) hoặc `CUSTOMER` (tự mua) đang đăng nhập khi xác nhận (`D17`). Kiểm tra quyền sở hữu `STAFF` thuần / `CUSTOMER` bằng ID (`A-07`), dùng bản chụp tên đăng nhập để hiển thị. |
| 3 | **Thời điểm tạo / hoàn tất** | `dateCreated` / `completedAt` | `LocalDateTime` (**`UTC+7` / `Asia/Ho_Chi_Minh`**, **`dd/MM/yyyy HH:mm:ss`**) | Salespoint / Nhóm | `dateCreated` do Salespoint gán qua `BusinessTime`; `completedAt` lưu lúc chuyển sang `COMPLETED` (`null` nếu `CANCELED`). |
| 4 | **Trạng thái đơn hàng** | `orderStatus` | `OrderStatus`: `OPEN` \| `PAID` \| `COMPLETED` \| `CANCELED` | Salespoint | Chuyển đổi theo bảng vòng đời `BR-10` tại Mục 5.2. |
| 5 | **Phương thức thanh toán (Salespoint)** | `paymentMethod` | `BonsaiPaymentMethod` *(kế thừa `PaymentMethod`)* | Salespoint / Nhóm | Lưu `@Lob` trên bảng `ORDERS`; chỉ giữ `methodType`, `description` và `maskedSummary` (**tuyệt đối không lưu full số thẻ hoặc CVV** — `PAY-BR03`). |
| 6 | **Loại phương thức thanh toán** | `paymentMethodType` | Enum `PaymentMethodType`: **`CASH`** \| `COD` \| `CREDIT_CARD` \| `BANK_TRANSFER_QR` \| `PAY_LATER` | Nhóm (`D15`, `D17`) | `@Enumerated(EnumType.STRING)`. Tách chặt theo kênh (`STAFF`: `CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`; `CUSTOMER`: `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`). |
| 7 | **Trạng thái thanh toán nghiệp vụ** | `paymentStatus` | Enum `PaymentStatus`: `PAID` \| `PENDING_COD` \| `DEFERRED` \| `FAILED` | Nhóm (`D15`, `D17`) | `@Enumerated(EnumType.STRING)`. `PAID` (Tiền mặt/Thẻ/QR thành công), `PENDING_COD` (COD thành công), `DEFERRED` (Trả sau thành công), `FAILED` (`simulateSuccess == false`, đơn `CANCELED`). |
| 8 | **Mã tham chiếu thanh toán** | `paymentReference` | `String` (**`GUID`**, `UUID` 36 ký tự chuẩn RFC 4122) | Nhóm (`D15`) | Định danh giao dịch mock để đối chiếu tại `FR-12`. |
| 9 | **Bản chụp chi tiết thanh toán** | `paymentDetailsSnapshot` | `String` | Nhóm (`D15`, `D17`) | Bản chụp bất biến an toàn (`BR-08`, `PAY-BR03`, `PAY-BR06`): **`cashReceived` và `changeAmount` tính phía máy chủ (`CASH`)**; người nhận/SĐT/địa chỉ (`COD`); `**** **** **** XXXX`, tên chủ thẻ, `MM/YY` (`CREDIT_CARD`); mã GD & nội dung CK (`BANK_TRANSFER_QR`); kỳ hạn 14/30 ngày & ngày đến hạn (`PAY_LATER`). |
| 10 | **Ngày đến hạn trả sau** | `paymentDueDate` | `LocalDate` (nullable) | Nhóm (`D15`) | Chỉ có giá trị khi `paymentMethodType == PAY_LATER` (`today + 14/30 ngày`, hiển thị `dd/MM/yyyy`). |
| 6 | **Các dòng hàng nền** | `orderLines` | `Totalable<OrderLine>` | Salespoint | Phục vụ `InventoryManagement.verifyAndUpdate(Order)` của Salespoint. |
| 7 | **Các dòng điều chỉnh giảm giá** | `chargeLines` | `Totalable<ChargeLine>` *(giá trị âm)* | Salespoint | Mỗi tầng giảm giá thực tế sinh `01` `ChargeLine` âm qua `addChargeLine(MonetaryAmount, String)` (ví dụ: `"Voucher BONSAI10 (-10%)"`: `-22.000 VND`; `"Ưu đãi đơn từ 500.000 VND"`: `-20.000 VND`) để tổng của `Order.getTotal()` khớp tuyệt đối `payableTotal`. |
| 8 | **Danh sách bản chụp dòng hàng** | `itemSnapshots` | `List<OrderItemSnapshot>` | Nhóm | Lưu bất biến mã/tên/quy cách/đơn giá tại thời điểm bán (`BR-08`, tách biệt khỏi `BonsaiProduct` hiện tại). |
| 9 | **Tổng tạm tính trước giảm** | `subtotalAmount` | `MonetaryAmount` / số nguyên `>= 0` (`VND`) | Nhóm | Tổng `lineTotal` của tất cả dòng hàng trước khi áp bất kỳ tầng giảm giá nào (`EX05-BR07`). |
| 10 | **Mã voucher đã áp dụng** | `appliedVoucherCode` | `String` (đã chuẩn hóa) hoặc `null` | Nhóm | `null` nếu đơn không dùng mã voucher (`EX05-BR07`). |
| 11 | **Bản chụp cấu hình voucher** | `appliedVoucherSnapshot` | `String` hoặc `null` | Nhóm | Lưu chuỗi cố định tại thời điểm bán (mã, `discountType`, `discountValue`, `maxDiscountAmount`, `minOrderAmount`, `validFrom`..`validTo`, số tiền thực giảm — thiết kế tinh gọn `D12`, `EX05-BR07`). Sửa/tắt voucher sau này tuyệt đối **không** làm đổi trường này. |
| 12 | **Tổng số tiền giảm** | `totalDiscountAmount` | `MonetaryAmount` / số nguyên `>= 0` (`VND`) | Nhóm | Tổng tuyệt đối của voucher + ưu đãi ngưỡng tự động (luôn `<= subtotalAmount`). |
| 13 | **Tóm tắt các tầng giảm giá** | `appliedDiscountsSummary` | `String` hoặc danh sách mô tả | Nhóm | Ví dụ: `"Voucher BONSAI10: -50.000 VND; Ưu đãi đơn từ 500.000 VND: -20.000 VND"` — giúp tra cứu `FR-12` hiển thị minh bạch (`EX05-BR07`). |
| 14 | **Tổng thanh toán cuối cùng** | `payableTotal` | `MonetaryAmount` / số nguyên `>= 0` (`VND`) | Nhóm / Salespoint | `payableTotal = max(0, subtotalAmount − totalDiscountAmount)` (`EX05-BR05`), khớp với `Order.getTotal()`. |
| 15 | **Lý do hủy / thất bại** | `cancelReason` | `String` (nullable) | Nhóm | Lưu nguyên nhân từ chiến lược thanh toán khi đơn được ghi nhận ở trạng thái **`CANCELED`** (`simulateSuccess == false`, `D9`, `D15`). |

### 2.4. Thực thể `OrderItemSnapshot` — Bản chụp chi tiết dòng đơn hàng (`BR-08`)

`OrderItemSnapshot` đảm bảo mọi hóa đơn lịch sử độc lập với các thay đổi tên, giá bán, quy cách hoặc trạng thái `INACTIVE` của `BonsaiProduct` về sau (`BR-08`, Câu hỏi 7 & Câu hỏi 11 Mục 18).

| STT | Thuộc tính | Định danh | Kiểu dữ liệu / Miền giá trị | Bắt buộc | Quy tắc ràng buộc & Ghi chú nghiệp vụ |
| :-: | :--- | :--- | :--- | :---: | :--- |
| 1 | **Định danh dòng chụp** | `id` | `Long` / `UUID` (tự sinh) | Có | Thuộc sở hữu (composition) của `BonsaiOrder`. |
| 2 | **Tham chiếu sản phẩm gốc** | `productId` *(hoặc `productRef`)* | `Product.ProductIdentifier` | Có | Dùng để liên kết đối chiếu nội bộ *(ví dụ màn hình `FR-12` gắn nhãn phụ nếu sản phẩm hiện tại đã `INACTIVE`)*; **không** dùng để đọc lại giá/tên hiện tại thay cho bản chụp. |
| 3 | **Mã sản phẩm lúc bán** | `productCode` | `String` | Có | Ảnh chụp bất biến từ `BonsaiProduct.productCode` (`BR-08`). |
| 4 | **Tên sản phẩm lúc bán** | `productName` | `String` | Có | Ảnh chụp bất biến từ `BonsaiProduct.name`. |
| 5 | **Quy cách đóng gói lúc bán** | `packagingSpec` | `String` | Có | Ảnh chụp bất biến từ `BonsaiProduct.packagingSpec` (ví dụ `"Túi 1 kg"`). |
| 6 | **Đơn vị bán lúc bán** | `unit` | `String` | Không *(khuyến nghị)* | Ví dụ `"Túi"`, `"Bao"`, `"Cái"` để hóa đơn đầy đủ ngữ nghĩa. |
| 7 | **Đơn giá tại thời điểm bán** | `unitPriceAtSale` | `MonetaryAmount` / số nguyên `> 0` (`VND`) | Có | Lấy từ máy chủ (`BonsaiProduct.getPrice()`) lúc xác nhận giao dịch (`BR-03`, `BR-04`, `BR-08`). |
| 8 | **Số lượng mua** | `quantity` | Số nguyên dương (`int`/`long`, `> 0`) | Có | Tuân thủ `BR-01`. |
| 9 | **Thành tiền dòng hàng** | `lineTotal` | `MonetaryAmount` / số nguyên `> 0` (`VND`) | Có | Luôn thỏa `lineTotal = unitPriceAtSale × quantity` (tính phía máy chủ, `BR-04`). |

---

## 3. Đặc tả chi tiết Yêu cầu chức năng (`FR-05` → `FR-11`, `EX-05`)

### 3.1. `FR-05` — Xem số lượng tồn kho hiện tại

- **Mục đích:** Cho phép người dùng có quyền theo dõi số lượng tồn kho khả dụng (`stockQuantity >= 0`) của từng mã sản phẩm theo đơn vị bán để phục vụ kiểm kê, nhập hàng và tư vấn bán hàng.
- **Tác nhân sử dụng:** Quản lý cửa hàng (`ACT-01`, `MANAGER`) — màn hình Quản lý tồn kho đầy đủ; Nhân viên bán hàng (`ACT-02`, `STAFF`) và khách hàng (`ACT-03`, `CUSTOMER`) — xem số lượng tồn ở chế độ **chỉ đọc** khi duyệt/tìm kiếm sản phẩm (`FR-03`) và khi lập giỏ (`FR-07`).
- **Yêu cầu chi tiết:**
  1. Dữ liệu tồn kho được truy xuất trực tiếp từ `UniqueInventory<UniqueInventoryItem>` (thông qua `InventoryService`).
  2. Màn hình **Quản lý tồn kho (`MANAGER`)** hiển thị: `Mã sản phẩm`, `Tên sản phẩm`, `Nhóm hàng`, `Quy cách đóng gói`, `Đơn vị bán`, `Trạng thái kinh doanh` (`ACTIVE`/`INACTIVE`), `Tình trạng hạn sử dụng` (`Còn hạn` / `Đã hết hạn` / `Không áp dụng` theo **`UTC+7` / `Asia/Ho_Chi_Minh`**), **`Số lượng tồn hiện tại`**, và nút thao tác **Nhập thêm hàng** *(chỉ khả dụng khi sản phẩm đủ điều kiện nhập)*.
  3. Hỗ trợ **bộ lọc nhanh tồn kho**: `Tất cả`, `Còn hàng (stock > 0)`, `Hết hàng (stock == 0)`, và tìm kiếm theo mã/tên sản phẩm. *(Lưu ý: chỉ là bộ lọc tra cứu thủ công trên danh sách kho; không tự động tạo hệ thống cảnh báo tồn kho tối thiểu `EX-03`.)*
  4. Đối với `STAFF` hoặc `CUSTOMER`: không được truy cập các route nhập hàng/lịch sử phiếu nhập quản trị (`403 Forbidden`, `BR-09`), nhưng nhìn thấy rõ số lượng tồn hiện tại cạnh sản phẩm đang kinh doanh để biết mặt hàng nào còn hàng hay hết hàng (`stockQuantity == 0` thì gắn nhãn *"Hết hàng"* và vô hiệu hóa thêm vào giỏ).

### 3.2. `FR-06` — Nhập thêm hàng, cập nhật tồn kho & lưu lịch sử phiếu nhập

- **Mục đích:** Cho phép Quản lý ghi nhận việc nhập thêm số lượng hàng cho sản phẩm hiện có, tự động cộng tồn kho an toàn và lưu lịch sử phiếu nhập (`StockReceipt`) để tra cứu, kiểm tra lại.
- **Tác nhân sử dụng:** **Chỉ Quản lý cửa hàng (`ACT-01`, `MANAGER`)**. Mọi request tới chức năng nhập hàng và xem lịch sử phiếu nhập phải được kiểm tra vai trò `MANAGER` ở máy chủ (`BR-09`, `NFR-03`).
- **Yêu cầu chi tiết:**
  1. Quản lý chọn sản phẩm từ màn hình Tồn kho và nhập `quantity` (số lượng nhập thêm) cùng `note` (ghi chú tùy chọn, tối đa `255` ký tự).
  2. **Kiểm tra hợp lệ phía máy chủ (`InventoryService`):**
     - `BonsaiProduct` tồn tại trong `Catalog`.
     - `quantity` phải là **số nguyên dương** (`> 0`, `BR-01`) theo đơn vị bán (`Metric.UNIT`). Từ chối `0`, số âm, số thập phân, chuỗi không hợp lệ.
     - `note` không vượt quá `255` ký tự (nếu có nhập).
     - **Kiểm tra trạng thái sản phẩm & hạn sử dụng khi nhập hàng (`D3`, `D4`, `D5`):**
       - Nếu sản phẩm đang `INACTIVE` (`Ngừng kinh doanh`): **từ chối nhập thêm hàng** và thông báo *"Sản phẩm [Mã – Tên] đã ngừng kinh doanh. Vui lòng mở bán lại sản phẩm (đáp ứng điều kiện hạn sử dụng) trước khi nhập thêm hàng"*.
       - Nếu sản phẩm có **`expiryDate != null` và `expiryDate < today`** (`UTC+7`, `Asia/Ho_Chi_Minh`, `BR-PRD-08`): **từ chối nhập thêm hàng** vào mã đã hết hạn và hướng dẫn *"Sản phẩm đã hết hạn sử dụng ([dd/MM/yyyy]). Vui lòng chuyển ngừng kinh doanh mã này và tạo mã sản phẩm mới cho lô hạn mới theo quy tắc A-05"* (không sửa đè hạn dùng trên mã đã có tồn/giao dịch — `D4`).
       - **`Đất trồng` có `expiryDate == null`** (giá thể vô cơ như Akadama, `D3`) và dụng cụ bền **được phép nhập thêm hàng** bình thường khi `ACTIVE`.
       - *(Ghi chú: mỗi mã sản phẩm chỉ quản lý tối đa `01` hạn sử dụng hiện hành theo `A-05`/`BR-PRD-07`.)*
  3. **Cập nhật nguyên tử (`@Transactional` + khóa `PESSIMISTIC_WRITE` — `D12`):**
     - **Khóa bi quan (`PESSIMISTIC_WRITE`)** bản ghi `UniqueInventoryItem` trước khi đọc `stockBefore` để chống tranh chấp đồng thời giữa Quản lý nhập hàng và khách hàng hoặc nhân viên xác nhận giao dịch (tránh ghi đè tồn kho hoặc sai `stockBefore`/`stockAfter`).
     - Ghi nhận `stockBefore`, gọi `UniqueInventoryItem.increaseQuantity(Quantity.of(quantity, Metric.UNIT))`, lưu lại `UniqueInventory`, tính `stockAfter = stockBefore + quantity`.
     - Tạo và lưu bản ghi `StockReceipt` (`receiptNumber` = `GUID` (`UUID.randomUUID()`), `product`, `quantity`, `stockBefore`, `stockAfter`, `performedBy` từ phiên đăng nhập, `receivedAt` từ `BusinessTime`, `receiptNote`).
  4. **Tra cứu lịch sử nhập hàng:** Quản lý xem được danh sách phiếu nhập (mới nhất lên đầu), hỗ trợ lọc theo mã/tên sản phẩm để đối chiếu biến động kho. Phiếu nhập không cho phép sửa hoặc xóa.

### 3.3. `FR-07` — Tạo và cập nhật giỏ hàng

- **Mục đích:** Nhân viên bán tại quầy (`STAFF`, `MANAGER + STAFF`) và khách hàng tự mua (`CUSTOMER`) có thể thêm sản phẩm, sửa số lượng, xóa từng dòng hoặc làm trống giỏ.
- **Tác nhân sử dụng:** **Nhân viên bán hàng (`ACT-02`, `STAFF`, gồm `MANAGER + STAFF`) và Khách hàng (`ACT-03`, `CUSTOMER`)**. *(Chỉ **`MANAGER` thuần** bị chặn `403 Forbidden` tại `/cart/**` và `POST /sales/checkout` — `D1`, `D17`.)*
- **Yêu cầu chi tiết:**
  1. Giỏ hàng sử dụng đối tượng **`Cart`** (và **`CartItem`**) của Salespoint 11.0.0 cùng **`appliedVoucherCode`** và **`qrTransferReference`** (mã tham chiếu chuyển khoản QR dạng `GUID` theo phiên do máy chủ sinh) quản lý bằng **`@SessionAttributes({"cart", "appliedVoucherCode", "qrTransferReference"})` trên `CartController`** (`D12`, `D17`). Giỏ, mã voucher và mã QR chỉ dùng trong phiên của người đang đăng nhập; khi đăng xuất hoặc hết phiên sẽ hủy toàn bộ.
  2. **Không giữ chỗ tồn kho (`A-10`):** Việc thêm sản phẩm vào giỏ **chưa trừ tồn kho** và không khóa hàng khỏi người dùng khác; tồn kho phải luôn được kiểm tra lại tại thời điểm xác nhận giao dịch (`FR-09`, `BR-05`, `BR-06`).
  3. **Thêm sản phẩm vào giỏ:**
     - Máy chủ truy vấn lại `BonsaiProduct` mới nhất từ `Catalog` (không tin dữ liệu tên/giá/trạng thái gửi từ trình duyệt).
     - Kiểm tra **lớp 2 của `BR-02`**: từ chối nếu sản phẩm `INACTIVE` (`Ngừng kinh doanh`).
     - Kiểm tra **hạn sử dụng (`D3`, `BR-PRD-05`, `BR-PRD-07`, `BR-PRD-08`)**: từ chối nếu `Phân bón` thiếu hạn hoặc sản phẩm có `expiryDate != null && expiryDate < today` (`UTC+7`, `Asia/Ho_Chi_Minh`).
     - Kiểm tra `quantity` là **số nguyên dương (`> 0`, `BR-01`)**.
     - Nếu sản phẩm đã có trong giỏ thì cộng dồn số lượng (`newQty = existingQty + addedQty`), đồng thời **chặn cứng (`D10`)** nếu `newQty > currentStock` kèm thông báo *"Sản phẩm [Mã – Tên] chỉ còn [X] trong kho, không thể thêm vượt tồn"*.
     - Nếu tồn hiện tại `== 0`: từ chối thêm vào giỏ kèm thông báo *"Sản phẩm [Mã – Tên] hiện đã hết hàng"*.
  4. **Cập nhật số lượng dòng hàng:**
     - Chỉ chấp nhận số nguyên dương (`> 0`, `BR-01`). Nhập `0`, số âm hoặc không phải số nguyên bị từ chối, giữ nguyên số lượng cũ và báo lỗi rõ *(muốn bỏ mặt hàng thì dùng thao tác Xóa)*.
     - Kiểm tra lại `status == ACTIVE`, hạn sử dụng và **chặn cứng (`D10`)** nếu số lượng mới vượt tồn hiện tại.
     - Mọi thay đổi giỏ hàng (thêm/sửa/xóa) **bắt buộc kích hoạt tính lại toàn bộ giá và kiểm tra lại điều kiện voucher đang gắn trên giỏ** phía máy chủ (`EX05-BR06`, `FR-08`).
  5. **Xóa dòng hàng / Làm trống giỏ:** Cho phép xóa một `CartItem` hoặc xóa toàn bộ giỏ; nếu giỏ rỗng thì tự động gỡ mã voucher đang áp dụng (nếu có) và đưa tổng tiền về `0 VND`.

### 3.4. `FR-08` — Tính thành tiền dòng hàng, tạm tính, giảm giá và tổng thanh toán

- **Mục đích:** Đảm bảo mọi con số tiền tệ hiển thị trong giỏ hàng và dùng để thanh toán đều được tính toán chính xác, minh bạch và hoàn toàn ở phía máy chủ.
- **Tác nhân sử dụng:** Hệ thống thực hiện tự động theo yêu cầu của tài khoản **`STAFF` (`MANAGER + STAFF`) hoặc `CUSTOMER`** khi xem/cập nhật giỏ hoặc áp/gỡ voucher (kèm sinh `QrPaymentPreview` qua `PaymentProcessor` để hiển thị sẵn mã QR mô phỏng trên `/cart`).
- **Yêu cầu chi tiết:**
  1. **Thành tiền từng dòng (`lineTotal`):** Với mỗi `CartItem`, lấy đơn giá niêm yết hiện hành từ `BonsaiProduct` phía máy chủ (`BR-03`) và tính `lineTotal = unitPrice × quantity`.
  2. **Tổng tạm tính (`subtotal`):** `subtotal = Σ(lineTotal)` của toàn bộ dòng hàng trong giỏ (số nguyên đồng `VND`).
  3. **Áp dụng tầng giảm giá qua Decorator Pattern (`EX-05`):**
     - `CartService` / `SalesService` nhờ `PricingPipelineFactory` dựng chuỗi `PriceCalculator`:
       - `BaseOrderPriceCalculator` *(trả `subtotal`)*
       - `PercentageVoucherDecorator` hoặc `FixedAmountVoucherDecorator` *(nếu có mã voucher hợp lệ đang áp dụng)*
       - `OrderThresholdDiscountDecorator` *(nếu chính sách ưu đãi ngưỡng tự động toàn cửa hàng đang bật và `subtotal >= thresholdAmount`)*
  4. **Tổng thanh toán (`payableTotal`):** `payableTotal = max(0, subtotal − totalDiscount)` (`EX05-BR05`). Không bao giờ trả về giá trị âm.
  5. **Hiển thị minh bạch trên giao diện giỏ/thanh toán:** Tách bạch rõ 04 mục: `Tạm tính`, `Giảm giá Voucher (mã & chi tiết)` *(nếu có)*, `Ưu đãi đơn đạt ngưỡng` *(nếu có)*, `Tổng giảm`, và **`Tổng thanh toán`**.
  6. **Chống giả mạo dữ liệu phía client (`BR-04`):** Bất kỳ trường tổng tiền, đơn giá, tiền giảm hoặc thành tiền nào gửi từ HTML form / query / request body của trình duyệt đều **bị bỏ qua hoàn toàn**; máy chủ luôn tính lại từ cơ sở dữ liệu (`Catalog`, `Voucher`, `CartItem.quantity`).

### 3.5. `EX-05` — Quản lý & Áp dụng Voucher khuyến mãi *(Chức năng mở rộng)*

Chức năng mở rộng `EX-05` gồm hai cụm năng lực phối hợp chặt chẽ: **(A) Quản lý cấu hình Voucher (CRUD) dành cho `MANAGER`** và **(B) Áp dụng Voucher & Ưu đãi ngưỡng tự động khi thanh toán dành cho `STAFF` (tại quầy) và `CUSTOMER` (tự mua)** (`D17`).

#### `EX-05.A` — Quản lý cấu hình Voucher (`MANAGER` only)

- **Phân quyền:** Chỉ `MANAGER` được truy cập màn hình/endpoint tạo, sửa, bật/tắt và xem danh sách đầy đủ voucher (kèm cả mã hết hạn hoặc đang tắt). `STAFF` hoặc `CUSTOMER` truy cập trực tiếp bị từ chối `403 Forbidden` (`BR-09`).
- **Thao tác hỗ trợ:**
  1. **Xem danh sách voucher:** Hiển thị mã, mô tả, loại giảm (`PERCENTAGE` / `FIXED_AMOUNT`), giá trị giảm, trần tối đa (`maxDiscountAmount`), đơn tối thiểu (`minOrderAmount`), khoảng hiệu lực (`validFrom`..`validTo`), trạng thái (`Đang bật` / `Đang tắt` / nhãn dẫn xuất `Chưa đến hạn` / `Hết hạn`).
  2. **Thêm mới voucher:** Chuẩn hóa `code = trim().toUpperCase()`, kiểm tra không trùng mã với voucher đã tồn tại (`EX05-BR03`), kiểm tra ràng buộc `discountType`/`discountValue`/`maxDiscountAmount`/`minOrderAmount >= 0`/`validTo >= validFrom` (`EX05-BR02`, `EX05-BR03`).
  3. **Cập nhật voucher:** Cho phép sửa mô tả, loại/giá trị giảm, trần, ngưỡng tối thiểu, thời gian hiệu lực (**`code` bất biến tuyệt đối sau khi tạo**, **`PERCENTAGE` nguyên `1..99`**, **`validTo > validFrom`** — `D8`). **Thay đổi chỉ ảnh hưởng các giao dịch mới**; mọi đơn hàng đã lưu (`COMPLETED`/`CANCELED`) giữ nguyên `appliedVoucherSnapshot` cũ (`EX05-BR07`).
  4. **Bật / Tắt voucher (`active`):** Cho phép vô hiệu hóa nhanh (`active = false`) hoặc kích hoạt lại (`active = true`) mà **không xóa cứng**, đảm bảo kiểm soát và minh bạch đối chiếu.
  5. **Cấu hình chính sách ưu đãi tự động theo ngưỡng (`OrderThresholdPolicy` — `D8`):** Ngay trên màn hình `GET /vouchers`, hiển thị khối cấu hình để `MANAGER` bật/tắt (`enabled`), sửa `minOrderAmount` (`>= 0`), `discountAmount` (`> 0` khi bật) và `label` qua `POST /vouchers/threshold` (lưu CSDL qua `OrderThresholdPolicyRepository`, có hiệu lực ngay không cần khởi động lại).
  6. **Dữ liệu mẫu khởi tạo (`A-09`):** Hệ thống seed sẵn các voucher demo (`BONSAI10`, `GIAM30K`, `OLD2025`, `OFF50K`) và bản ghi `OrderThresholdPolicy` mặc định (`enabled = true`, `minOrderAmount = 500.000 đ`, `discountAmount = 20.000 đ`, `label = "Ưu đãi đơn từ 500.000 VND"`).

#### `EX-05.B` — Áp dụng Voucher & Ưu đãi ngưỡng tự động khi thanh toán (`STAFF` & `CUSTOMER`)

- **Nhập và áp mã voucher:**
  - Trên màn hình giỏ hàng/thanh toán, người dùng nhập `voucherCode` và nhấn **Áp dụng**.
  - Máy chủ chuẩn hóa mã `trim().toUpperCase()` (`EX05-BR03`) và gọi `VoucherService` xác thực theo thứ tự:
    1. Tối đa `01` mã voucher trên một đơn — nếu nhập nhiều mã phân cách hoặc gửi thêm mã thứ hai, từ chối và báo rõ *"Mỗi đơn hàng chỉ được áp dụng tối đa 01 mã voucher"* (`EX05-BR01`). *(Nếu người dùng muốn đổi sang mã khác thì dùng thao tác Thay mã / Gỡ mã cũ rồi áp mã mới.)*
    2. Mã phải tồn tại trong hệ thống; nếu không → *"Mã voucher [CODE] không tồn tại"*.
    3. `active == true`; nếu `false` → *"Mã voucher [CODE] hiện đang tạm ngưng áp dụng"*.
    4. `validFrom <= now <= validTo` (theo múi giờ **`UTC+7` / `Asia/Ho_Chi_Minh`** / `BusinessTime`); nếu `now < validFrom` → *"Mã voucher [CODE] chưa đến thời gian hiệu lực (bắt đầu từ ...)"*; nếu `now > validTo` → *"Mã voucher [CODE] đã hết hạn (kết thúc lúc ...)"*.
    5. `subtotal >= minOrderAmount`; nếu chưa đủ → *"Đơn hàng chưa đạt giá trị tối thiểu [X] VND để áp dụng mã [CODE] (hiện tại: [Y] VND)"*.
  - Nếu hợp lệ: gắn mã vào trạng thái phiên giỏ hàng (không trừ kho, không tạo đơn hàng thành công), gọi `PricingPipelineFactory` tính lại tiền giảm & `payableTotal` và hiển thị minh bạch.
  - Nếu không hợp lệ: giữ trạng thái lỗi rõ ràng trên giỏ hàng và **chặn nút hoàn tất thanh toán** cho đến khi người dùng **gỡ mã hoặc thay bằng mã hợp lệ** (`EX05-BR06`).
- **Xếp chồng ưu đãi tự động theo ngưỡng (`OrderThresholdDiscountDecorator`):**
  - Ngoài tối đa `01` mã voucher, nếu cửa hàng đang bật chính sách ưu đãi tự động theo ngưỡng (tối đa `01` chương trình, ví dụ: đơn đạt `subtotal >= 500.000 VND` giảm thêm `20.000 VND`), `PricingPipelineFactory` tự động bọc thêm `OrderThresholdDiscountDecorator` ở lớp ngoài cùng.
  - Người dùng không cần nhập mã cho ưu đãi ngưỡng; giao diện hiển thị tách biệt dòng giảm giá voucher và dòng giảm giá ngưỡng tự động.
- **Gỡ mã / Thay mã / Thay đổi giỏ hàng:**
  - Người dùng có thể nhấn **Gỡ voucher** bất kỳ lúc nào để quay về giá chưa có voucher (vẫn giữ ưu đãi ngưỡng nếu đủ điều kiện).
  - Bất kỳ thao tác thêm/sửa số lượng/xóa sản phẩm nào trong giỏ đều tự động đánh giá lại điều kiện `minOrderAmount` của voucher đang gắn (`EX05-BR06`). Nếu sau khi giảm số lượng, `subtotal` tụt xuống dưới `minOrderAmount`, hệ thống báo lý do cụ thể, tạm dừng tính giảm giá voucher (hoặc đánh dấu voucher không còn hợp lệ) và chặn hoàn tất cho đến khi người dùng gỡ/thay mã hoặc tăng lại giá trị giỏ.

### 3.6. `FR-09` — Xác nhận giao dịch bằng 05 phương thức thanh toán mô phỏng theo kênh (`D15`, `D17`)

- **Mục đích:** Hoàn tất giao dịch bán tại quầy (`STAFF`, `MANAGER + STAFF`) hoặc tự mua của khách hàng (`CUSTOMER`) bằng **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (`CASH`, `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`) thông qua **Strategy Pattern** (`PaymentProcessor` → `PaymentStrategy`), chỉ cho phép thành công khi toàn bộ điều kiện nghiệp vụ, kênh/dữ liệu thanh toán và tồn kho đều hợp lệ tại thời điểm xác nhận.
- **Tác nhân sử dụng:** **Nhân viên bán hàng (`ACT-02`, `STAFF`, gồm `MANAGER + STAFF`) và Khách hàng (`ACT-03`, `CUSTOMER`)**. *(Chỉ **`MANAGER` thuần** bị chặn `403 Forbidden` tại `/cart/**` và `POST /sales/checkout` — `D1`, `D17`.)*
- **Yêu cầu chi tiết:**
  1. Khối **Chọn phương thức & Xác nhận thanh toán mô phỏng** đặt **ngay trên trang `/cart`** (`D11`, `D15`, `D17`), chỉ hiển thị các phương thức hợp lệ theo vai trò (`PaymentProcessor.allowedMethodsFor(currentUser)`), kèm form nhập liệu động tương ứng và tùy chọn kết quả mô phỏng (`A-08`: **Thành công** — mặc định — hoặc giả lập **Thanh toán thất bại**), nút **Xác nhận mua hàng / Thanh toán** gửi `POST /sales/checkout` (`CartController`):
     - **Kênh bán tại quầy (`STAFF`, `MANAGER + STAFF` — 03 phương thức):** **`CASH`** (mặc định), `CREDIT_CARD`, `BANK_TRANSFER_QR`.
     - **Kênh khách tự mua (`CUSTOMER` — 04 phương thức):** `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`.
     - **`CASH` (Tiền mặt tại quầy — chỉ `STAFF` / `MANAGER + STAFF`):** nhập `cashReceived` (số nguyên đồng VND `>= payableTotal`). Máy chủ tự tính `changeAmount = cashReceived - payableTotal` (bỏ qua mọi giá trị tiền thối do trình duyệt gửi).
     - **`COD` (Thanh toán khi nhận hàng — chỉ `CUSTOMER`):** nhập `recipientName` (2–100 ký tự), `recipientPhone` (10–11 chữ số bắt đầu bằng `0`), `shippingAddress` (5–255 ký tự).
     - **`CREDIT_CARD` (Thẻ tín dụng — cả hai kênh):** nhập `cardNumber` (16 chữ số sau khi bỏ khoảng trắng/`-`, kiểm tra **Luhn**), `cardHolderName` (2–100 ký tự, không chỉ khoảng trắng), `cardExpiry` (`MM/YY`, chưa hết hạn theo tháng/năm `UTC+7`), `cardCvv` (3–4 chữ số). Máy chủ chỉ lưu **4 số cuối (`**** **** **** XXXX`)**, **tuyệt đối không lưu số thẻ đầy đủ và CVV**.
     - **`BANK_TRANSFER_QR` (Chuyển khoản ngân hàng hiển thị QR — cả hai kênh):** hiển thị khối **QR mô phỏng** (SVG/Canvas cục bộ — không gọi API ngoài) gồm ngân hàng mock, số tài khoản mock, chủ tài khoản `"BONSAICARE STORE"`, số tiền `payableTotal` và **`qrTransferReference`** (mã tham chiếu phiên dạng `GUID` do máy chủ sinh, lưu trong `@SessionAttributes`). Người dùng tích xác nhận **`qrTransferConfirmed`**.
     - **`PAY_LATER` (Mua trước trả sau — chỉ `CUSTOMER`):** chọn kỳ hạn **`14` hoặc `30` ngày**, tích chấp nhận điều khoản **`payLaterTermsAccepted`**; máy chủ kiểm tra **`payableTotal <= 5.000.000 VND`** (`MAX_PAY_LATER_LIMIT`) và tính `paymentDueDate = today + payLaterTermDays`.
  2. Máy chủ (`SalesService`) thực hiện kiểm tra lại **toàn diện từ dữ liệu nguồn**:
     - Tài khoản đã đăng nhập có vai trò `STAFF` hoặc `CUSTOMER` (`FR-01`, `FR-02`, `BR-09`, `D17`).
     - Giỏ hàng không rỗng; mọi dòng hàng có `quantity` nguyên dương (`BR-01`).
     - Với từng sản phẩm: tồn tại trong `Catalog`, `status == ACTIVE` (**lớp 3 của `BR-02`**), hạn sử dụng hợp lệ (`D3`, `BR-PRD-05`, `BR-PRD-07`, `BR-PRD-08`), giá bán nguyên dương `> 0` (`BR-03`).
     - **Kiểm tra thay đổi giá giữa chừng (`D10`):** ném `PriceChangedException` (`409`) nếu giá DB khác giá lúc thêm vào `CartItem`.
     - Kiểm tra lại hiệu lực và ngưỡng tối thiểu của voucher theo `BusinessTime` (`UTC+7`, `EX05-BR04`).
     - Tính lại toàn bộ `lineTotal`, `subtotal`, tiền giảm qua `PricingPipelineFactory` (đọc `OrderThresholdPolicy` từ DB) và `payableTotal` phía máy chủ (`BR-04`).
     - **Kiểm tra kênh & dữ liệu thanh toán qua `PaymentProcessor.validate(paymentRequest, payableTotal, currentUser, now)` (`PAY-BR01`..`PAY-BR03`, `D17`):** nếu gửi phương thức **sai kênh** (`STAFF`/`MANAGER + STAFF` gửi `COD`/`PAY_LATER`; `CUSTOMER` gửi `CASH`), thiếu/sai định dạng trường bắt buộc, `cashReceived < payableTotal`, sai Luhn/hết hạn thẻ, sai mã tham chiếu QR/chưa xác nhận QR, hoặc vượt hạn mức trả sau `5.000.000 VND` → ném **`InvalidPaymentException` (`400`)**, **không khóa/trừ kho, không tạo đơn**, giữ nguyên `Cart` và các trường hợp lệ trên form.
     - **Khóa bi quan `PESSIMISTIC_WRITE`** trên `UniqueInventoryItem` (sắp xếp `productId` tăng dần chống deadlock) và kiểm tra tồn kho khả dụng (`BR-05`, `BR-06`).
  3. **Xử lý kết quả mô phỏng qua `PaymentProcessor.process(...)` & PRG (`D9`, `D11`, `D15`, `D17`):**
     - **Nếu lỗi kiểm tra / đổi giá (`PriceChangedException` `409`) / sai kênh hoặc dữ liệu thanh toán sai (`InvalidPaymentException` `400`) / thiếu tồn kho (`OrderCompletionFailure` `409`):** rollback nguyên tử toàn bộ transaction (**`0` đơn lưu, `0` trừ tồn kho**), giữ nguyên `Cart`.
     - **Nếu dữ liệu hợp lệ nhưng thanh toán mô phỏng thất bại (`simulateSuccess == false`, `D9`, `PAY-BR04`):** tạo `BonsaiOrder` (`OPEN`, gắn `orderCode`, `BonsaiPaymentMethod`, `paymentStatus = FAILED`, `cancelReason` từ chiến lược) rồi gọi **`orderManagement.cancelOrder(savedOrder, reason)` trong cùng transaction** *(Salespoint 11.0.0 phát `OrderCompleted` trừ tồn rồi phát ngay `OrderCanceled` hoàn tồn → **biến động tồn kho ròng `= 0`**, không dùng `REQUIRES_NEW`)*, commit đơn **`CANCELED`** để tra cứu tại `FR-12`, giữ nguyên `Cart` và báo rõ thất bại.
     - **Nếu hợp lệ và mô phỏng thành công (`simulateSuccess == true`, `PAY-BR05`):** tạo `BonsaiOrder` gắn `BonsaiPaymentMethod`, `paymentMethodType`, `paymentStatus` (**`PAID`** cho Tiền mặt/Thẻ/QR, **`PENDING_COD`** cho COD, **`DEFERRED`** cho Trả sau), `paymentReference`, `paymentDetailsSnapshot` *(gồm `cashReceived` và `changeAmount` nếu `CASH`)* và `paymentDueDate` (nếu `PAY_LATER`); chuyển đơn `OPEN → PAID → COMPLETED` (`orderManagement.save`, `payOrder`, `completeOrder`), trừ tồn kho 1 lần (`FR-11`), xóa `Cart`, `appliedVoucherCode` và làm mới `qrTransferReference`, sau đó **chuyển hướng PRG `302 Redirect → GET /orders/{orderId}`** kèm flash message thành công.

### 3.7. `FR-10` — Lưu trữ đơn hàng và bản chụp thông tin tại thời điểm bán

- **Mục đích:** Lưu bền vững đơn hàng (`BonsaiOrder`) vào cơ sở dữ liệu sau khi giao dịch thành công để phục vụ tra cứu lịch sử (`FR-12`) và đối chiếu lâu dài.
- **Yêu cầu chi tiết:**
  1. Đơn hàng được lưu thông qua `OrderManagement<BonsaiOrder>` (`save`, `payOrder`, `completeOrder`).
  2. Mỗi đơn hàng lưu đầy đủ:
     - Định danh đơn (`id`, **`orderCode` = `GUID`**), người lập đơn (`userAccountIdentifier`, `creatorUsernameSnapshot`), thời điểm giao dịch (**`UTC+7` / `Asia/Ho_Chi_Minh`**, **`dd/MM/yyyy HH:mm:ss`**), thông tin thanh toán bất biến (**`BonsaiPaymentMethod`**, **`paymentMethodType`**, **`paymentStatus`**, **`paymentReference`**, **`paymentDetailsSnapshot`** — chỉ 4 số cuối thẻ, không CVV — và **`paymentDueDate`** nếu `PAY_LATER`), trạng thái `OrderStatus` (**`COMPLETED`** hoặc **`CANCELED`** kèm `cancelReason` khi thanh toán mô phỏng thất bại).
     - Các `OrderLine` chuẩn Salespoint (để liên kết `InventoryManagement.verifyAndUpdate(Order)`).
     - Danh sách `OrderItemSnapshot` lưu ảnh chụp bất biến: `productCode`, `productName`, `packagingSpec`, `unit`, `unitPriceAtSale`, `quantity`, `lineTotal` (`BR-08`).
     - Các `ChargeLine` giá trị âm tương ứng từng tầng giảm giá thực tế đã áp dụng (đảm bảo `Order.getTotal() == payableTotal`).
     - Thông tin giảm giá bất biến: `subtotalAmount`, `appliedVoucherCode`, `appliedVoucherSnapshot`, `totalDiscountAmount`, `appliedDiscountsSummary`, `payableTotal` (`EX05-BR07`).
  3. Thay đổi giá bán, tên, quy cách, ngừng kinh doanh sản phẩm (`FR-04`) hoặc chỉnh sửa/tắt voucher (`EX-05.A`) về sau **không được làm thay đổi** dữ liệu của bất kỳ đơn hàng nào đã lưu trước đó.

### 3.8. `FR-11` — Cập nhật trừ tồn kho an toàn & nhất quán

- **Mục đích:** Đảm bảo tồn kho chỉ giảm chính xác theo các giao dịch bán hàng thực sự hoàn tất thành công, tuyệt đối không cho phép bán âm hoặc trừ kho khi thất bại.
- **Yêu cầu chi tiết:**
  1. Tồn kho được cập nhật thông qua `InventoryManagement.verifyAndUpdate(Order)` (gọi bên trong `orderManagement.completeOrder(order)`) tác động trực tiếp lên `UniqueInventoryItem.decreaseQuantity(...)` của Salespoint 11.0.0.
  2. **Nguyên tắc `all-or-nothing` (nguyên tử):** Trong một giỏ có nhiều sản phẩm, nếu sản phẩm thứ 2 thiếu tồn kho thì sản phẩm thứ 1 cũng **không bị trừ tồn kho**. Toàn bộ bước `payOrder` + `completeOrder` + lưu `BonsaiOrder` + trừ `UniqueInventory` nằm trong ranh giới transaction thống nhất (`@Transactional`).
  3. **Giao dịch thất bại không trừ kho (`BR-07`):** Mọi lỗi validate (`BR-01`..`BR-04`, `BR-PRD-08`, `EX05-BR04`), thiếu tồn kho (`BR-05`, `BR-06`), ngoại lệ `OrderCompletionFailure`, hay giả lập thanh toán thất bại (`A-08`) đều bảo đảm **số lượng tồn kho giữ nguyên 100% trước và sau thao tác**.
  4. **Ngăn bán vượt khi giao dịch đồng thời (`BR-06`, Câu hỏi 13 Mục 18) & tranh chấp nhập–bán (`D12`):** Khi hai người dùng đồng thời xác nhận mua số lượng vượt phần tồn còn lại (hoặc Quản lý đang nhập thêm hàng đúng lúc người dùng chốt đơn), cả `SalesService.checkout` (sắp xếp `productId` tăng dần chống deadlock) lẫn `InventoryService.restock` đều dùng **khóa bi quan `LockModeType.PESSIMISTIC_WRITE`** trên `UniqueInventoryItem` kết hợp `InventoryManagement.verifyAndUpdate` trong transaction, bảo đảm không bao giờ bán vượt (`stock >= 0`) và không sai lệch `stockBefore`/`stockAfter`.

---

## 4. Quy tắc nghiệp vụ & Bảng đối chiếu chuẩn hóa

### 4.1. Bộ quy tắc nghiệp vụ cốt lõi (`BR-01`..`BR-10`)

`T02` tuân thủ tuyệt đối hệ mã chuẩn **`BR-01`..`BR-10`** của Đề bài gốc (`do_an_quan_ly_ban_hang_salespoint.md`, Mục 6) và `ke_hoach_giai_doan_dau.md` *(đồng nhất với `T01`)*:

| Mã quy tắc | Tên quy tắc | Nội dung quy tắc chuẩn | Chủ sở hữu / Áp dụng |
| :---: | :--- | :--- | :--- |
| **`BR-01`** | **Số lượng nguyên dương** | Số lượng sản phẩm trong giỏ hàng (`FR-07`) và số lượng trong phiếu nhập hàng (`FR-06`) bắt buộc là **số nguyên dương** (`> 0`, `Metric.UNIT`); từ chối `0`, số âm, số thập phân hoặc chuỗi không hợp lệ. | **`T02`** (`FR-06`, `FR-07`, `FR-09`) |
| **`BR-02`** | **Cấm bán sản phẩm ngừng kinh doanh (3 lớp)** | Sản phẩm trạng thái `INACTIVE` (`Ngừng kinh doanh`) không được thêm vào giỏ hoặc thanh toán. Bắt buộc kiểm tra chặn tại **03 lớp**: (1) Danh mục bán hàng (`FR-03`/`EX-04`), (2) Thêm/cập nhật giỏ hàng (`FR-07`), (3) Xác nhận bán hàng (`FR-09`). | `T01` & **`T02`** |
| **`BR-03`** | **Kiểm tra giá bán & số lượng phía máy chủ** | Giá bán niêm yết (`> 0 VND`, `BR-PRD-02`) và số lượng mua (`BR-01`) phải được máy chủ truy vấn lại và kiểm tra hợp lệ từ dữ liệu gốc trước khi xác nhận đơn hàng (`FR-09`). | **`T02`** (`FR-08`, `FR-09`) |
| **`BR-04`** | **Tính tiền hoàn toàn phía máy chủ** | Thành tiền từng dòng (`lineTotal`), tổng tạm tính (`subtotal`), các khoản giảm giá (`voucher` + `OrderThresholdPolicy`) và tổng thanh toán (`payableTotal`) phải được tính **hoàn toàn ở phía máy chủ**; tuyệt đối không tin tưởng bất kỳ giá trị tiền/tổng nào do trình duyệt/client gửi lên. | **`T02`** (`FR-08`, `FR-09`, `EX-05`) |
| **`BR-05`** | **Kiểm tra tồn kho trước khi hoàn tất** | Hệ thống bắt buộc kiểm tra tồn kho khả dụng trong `UniqueInventory` cho mọi dòng hàng trước khi hoàn tất giao dịch bán hàng (`FR-09`, `FR-11`). Không giữ chỗ khi chỉ thêm vào giỏ (`A-10`). | **`T02`** (`FR-09`, `FR-11`) |
| **`BR-06`** | **Từ chối khi thiếu kho & Chống bán vượt đồng thời** | Nếu tồn kho không đủ cho bất kỳ dòng nào, giao dịch phải bị từ chối và yêu cầu người dùng điều chỉnh giỏ hàng. Khi có nhiều giao dịch đồng thời tranh chấp phần tồn còn lại, hệ thống không được phép để tổng số lượng bán thành công vượt tồn kho hiện có (`stock >= 0`). | **`T02`** (`FR-09`, `FR-11`) |
| **`BR-07`** | **Chỉ trừ tồn kho khi giao dịch thành công** | Tồn kho chỉ được giảm khi đơn hàng hoàn tất thành công (`COMPLETED` sau `verifyAndUpdate(Order)`). Mọi giao dịch bị từ chối, lỗi validate, voucher không hợp lệ, thiếu tồn kho hoặc **thanh toán mô phỏng thất bại** đều tuyệt đối **không làm giảm tồn kho**. | **`T02`** (`FR-09`, `FR-11`) |
| **`BR-08`** | **Bảo toàn bản chụp đơn hàng lịch sử bất biến** | Đơn hàng đã lưu giữ nguyên vẹn bản chụp bất biến (`productCode`, `productName`, `packagingSpec`, `unitPriceAtSale`, `quantity`, `lineTotal`, cùng snapshot giảm giá/voucher tại Mục 2.3 & 2.4) ngay cả khi thông tin sản phẩm hiện tại thay đổi, sản phẩm bị ngừng kinh doanh hoặc voucher bị chỉnh sửa/tắt về sau. | `T01` & **`T02`** (`FR-10`) |
| **`BR-09`** *(tham chiếu `T03`)* | **Kiểm soát phân quyền phía máy chủ** | Mọi thao tác quản lý sản phẩm (`FR-04`), nhập hàng (`FR-06`), xem phiếu nhập, quản lý voucher (`EX-05.A`), lập giỏ, thanh toán (`FR-07`–`FR-11`, `EX-05.B` — **`STAFF`, `MANAGER + STAFF` và `CUSTOMER`**; chỉ `MANAGER` thuần bị `403`) và tra cứu đơn hàng (`FR-12` — `MANAGER` và `MANAGER + STAFF` xem toàn bộ đơn chỉ đọc; `STAFF` thuần và `CUSTOMER` chỉ xem đơn mình lập theo `A-07`) phải kiểm tra vai trò phía máy chủ. | `T03` *(áp dụng toàn hệ thống kể cả `T02`)* |
| **`BR-10`** | **Trạng thái đơn hàng tối thiểu & Chuyển trạng thái hợp lệ** | Định nghĩa vòng đời đơn hàng tối thiểu và các chuyển trạng thái hợp lệ ánh xạ trực tiếp sang Salespoint 11.0.0 `OrderStatus` (`OPEN`, `PAID`, `COMPLETED`, `CANCELED`), kèm điều kiện bảo vệ và tác động tồn kho (chi tiết tại Mục 5.2). | **`T02`** (`FR-09`, `FR-10`, `FR-11`) |

#### Quy tắc sản phẩm kế thừa từ `T01` mà `T02` phải thực thi (`BR-PRD-01`..`BR-PRD-08`)

`T02` kế thừa nguyên vẹn bộ quy tắc sản phẩm từ `T01`, đặc biệt kiểm soát trực tiếp khi nhập hàng (`FR-06`), thêm/sửa giỏ (`FR-07`) và xác nhận bán (`FR-09`):
- **`BR-PRD-01`..`BR-PRD-03`**: Mã sản phẩm duy nhất/bất biến; giá bán nguyên đồng `> 0 VND` (không dùng `float`/`double`); đủ thuộc tính đặc thù cây cảnh.
- **`BR-PRD-04`**: Cấm xóa cứng sản phẩm; bảo toàn tham chiếu lịch sử đơn và `StockReceipt`.
- **`BR-PRD-05`..`BR-PRD-06` (`D3`):** **`Phân bón`** bắt buộc có `expiryDate` hợp lệ; **`Đất trồng`** tùy chọn `expiryDate` (`null` `"Không áp dụng"` cho giá thể vô cơ như Akadama, có nhập thì kiểm tra hạn); **`Bình tưới` và `Dụng cụ cắt tỉa`** luôn `expiryDate = null` (`"Không áp dụng"`).
- **`BR-PRD-07`..`BR-PRD-08` (`D4`, `D13`):** Mỗi mã quản lý tối đa `01` `expiryDate`; khóa bất biến `expiryDate`, `category`, `saleUnit`, `packagingSpec` khi đã có `stock > 0` hoặc giao dịch; ngày hiện tại xác định theo múi giờ **`UTC+7` (`Asia/Ho_Chi_Minh`)**; chỉ được bán khi `expiryDate == null` hoặc **`expiryDate >= today`**. Quá hạn (`expiryDate != null && today > expiryDate`) bị chặn thêm vào giỏ, chặn xác nhận thanh toán và chặn nhập thêm hàng vào mã cũ.

### 4.2. Bộ quy tắc Voucher & Khuyến mãi (`EX05-BR01`..`EX05-BR08`)

| Mã quy tắc | Tên quy tắc | Nội dung chi tiết chuẩn hóa |
| :---: | :--- | :--- |
| **`EX05-BR01`** | **Tối đa 01 voucher, hỗ trợ xếp chồng với ưu đãi ngưỡng tự động** | Mỗi đơn hàng chỉ được áp dụng **tối đa `01` mã voucher** (tuyệt đối không cộng dồn 02 mã voucher cùng lúc). Đồng thời, hệ thống **hỗ trợ xếp chồng có kiểm soát** giữa mã voucher đó với **tối đa `01` chính sách ưu đãi tự động theo ngưỡng giá trị đơn (`OrderThresholdPolicy`, 1 dòng trong CSDL)** thông qua chuỗi **Decorator Pattern**. |
| **`EX05-BR02`** | **Hai loại giảm giá được hỗ trợ (`DiscountType`)** | Voucher hỗ trợ `02` loại:<br>- **`PERCENTAGE`:** tỷ lệ giảm **nguyên `1..99%`** (`D8`), có thể kèm mức giảm trần tùy chọn **`maxDiscountAmount` (`> 0 VND`)**.<br>- **`FIXED_AMOUNT`:** số tiền giảm cố định **`> 0 VND`** (số nguyên đồng `VND`). |
| **`EX05-BR03`** | **Thuộc tính bắt buộc, chuẩn hóa mã & Quyền quản trị** | Mỗi voucher có `code` duy nhất **bất biến sau khi tạo** (`D8`) sau chuẩn hóa **`trim().toUpperCase()`**, `active` (`true`/`false`), khoảng hiệu lực **`validFrom`..`validTo`** (`UTC+7` / `Asia/Ho_Chi_Minh`, hiển thị `dd/MM/yyyy HH:mm:ss`, **`validTo > validFrom`**), và **`minOrderAmount >= 0`**. **`MANAGER`** có quyền **tạo / cập nhật / bật / tắt** voucher **và** cấu hình `OrderThresholdPolicy` ngay trên `/vouchers` (không cần khởi động lại); seed sẵn dữ liệu mẫu (`A-09`). |
| **`EX05-BR04`** | **Điều kiện hợp lệ & Kiểm tra lại lúc xác nhận** | Voucher chỉ hợp lệ khi đồng thời thỏa: (1) `active == true`, (2) `validFrom <= now <= validTo` (`UTC+7`, `Asia/Ho_Chi_Minh`), và (3) `subtotal >= minOrderAmount`. Máy chủ **bắt buộc xác thực lại** toàn bộ điều kiện này tại đúng thời điểm xác nhận thanh toán (`FR-09`). |
| **`EX05-BR05`** | **Công thức tính giảm giá, chặn âm & bỏ qua dòng giảm `0 VND`** | - `PERCENTAGE`: `voucherDiscount = floor(subtotal × rate / 100)`; nếu có `maxDiscountAmount` thì cắt trần `min(voucherDiscount, maxDiscountAmount)`.<br>- `FIXED_AMOUNT`: `voucherDiscount = min(discountValue, currentPayable)`.<br>- `OrderThresholdPolicy` *(khi `enabled == true` và **tạm tính gốc `subtotal >= minOrderAmount`**)*: `thresholdDiscount = min(discountAmount, currentPayableAfterVoucher)`.<br>- Tổng thanh toán cuối cùng: **`payableTotal = max(0, subtotal − totalDiscount)`**. **Bỏ qua** không tạo `AppliedDiscount` hay `ChargeLine` nếu khoản giảm sau khi kẹp `== 0 VND` (`D8`). |
| **`EX05-BR06`** | **Thông báo lỗi rõ ràng & Đánh giá lại khi đổi giỏ** | Khi mã voucher không hợp lệ (không tồn tại, đang tắt, chưa đến hạn, hết hạn, dưới ngưỡng tối thiểu, nhập mã thứ hai), hệ thống hiển thị **lý do cụ thể** và **chặn hoàn tất thanh toán** cho đến khi người dùng gỡ bỏ hoặc thay bằng mã hợp lệ. Mọi chỉnh sửa giỏ hàng (thêm/sửa/xóa dòng) phải kích hoạt máy chủ đánh giá lại điều kiện voucher và số tiền giảm. |
| **`EX05-BR07`** | **Lưu bản chụp bất biến trong đơn hàng** | Đơn hàng đã lưu (`COMPLETED`/`CANCELED`) lưu cố định: `subtotalAmount`, `appliedVoucherCode`, `appliedVoucherSnapshot` (`String`), `totalDiscountAmount`, `appliedDiscountsSummary` và các `ChargeLine` giá trị âm tương ứng. Mọi thao tác chỉnh sửa hoặc tắt voucher / `OrderThresholdPolicy` sau này **tuyệt đối không làm thay đổi** các đơn hàng đã lưu trước đó. |
| **`EX05-BR08`** | **Giới hạn phạm vi nghiệp vụ voucher** | Trong phạm vi đồ án: voucher **không gắn với khách hàng cụ thể**, **không giới hạn số lượt sử dụng** (`usage limit`), **không quy đổi thành tiền mặt** (phần dư khi mệnh giá vượt đơn bị cắt về `0 VND`), và giao dịch **thanh toán thất bại giữ nguyên tồn kho** (`BR-07`). |

### 4.3. Ghi chú đối chiếu chuẩn hóa (Reconciliation Note: `T00` vs `ke_hoach_giai_doan_dau.md` vs `T02`)

Trong quá trình phân tích, phát hiện **02 nhóm khác biệt** giữa bản nháp `T00` (`T00_boi_canh_va_pham_vi.md` — trước đây là `TASK-1_BonsaiCare_Boi-canh-Pham-vi.md` — và `BonsaiCare_Boi-canh-va-pham-vi_Chuan-hoa.docx`), `ke_hoach_giai_doan_dau.md` và tài liệu chuẩn `T02`:

1. **Khác biệt về đánh số `BR-01`..`BR-10`:** Bản nháp cũ của `T00` từng chèn thêm 02 quy tắc đặc thù sản phẩm (hạn sử dụng, cấm xóa cứng) vào vị trí `BR-03` và `BR-04`, làm lệch toàn bộ số hiệu từ `BR-03` đến `BR-10` so với Đề bài gốc (Mục 6), `ke_hoach_giai_doan_dau.md` và `T01`. **Quyết định chuẩn hóa:** `T02` giữ nguyên hệ mã `BR-01`..`BR-10` của Đề bài gốc/Kế hoạch và sử dụng dãy `BR-PRD-*` của `T01` cho quy tắc đặc thù sản phẩm (khớp `T01` Mục 4.5).
2. **Khác biệt về phạm vi `EX-05` (Voucher):** Bản nháp `T00` ban đầu đề xuất phiên bản tối giản (chỉ giảm `%` không có trần, không xếp chồng, chỉ khởi tạo cấu hình chứ chưa có màn hình CRUD). Trong khi đó, `ke_hoach_giai_doan_dau.md` (Mục 4 `T02` dòng 146 & `T05` dòng 224–226) yêu cầu rõ: *Quản lý thiết lập voucher*, *giảm theo `%` có mức tối đa hoặc giảm số tiền cố định*, *hỗ trợ xếp chồng (mã voucher kết hợp ưu đãi đơn hàng đạt ngưỡng)*, và *Decorator Pattern (`PercentageVoucherDecorator`, `FixedAmountVoucherDecorator`, `OrderThresholdDiscountDecorator`)*. **Quyết định chuẩn hóa:** `T02` chốt theo **`ke_hoach_giai_doan_dau.md`** để khớp hoàn toàn với kiến trúc Decorator Pattern ở `T05` và yêu cầu bảo vệ đồ án.

| Nội dung nghiệp vụ / Quy tắc | Bản nháp `T00` (`.docx` / `TASK-1.md`) | `ke_hoach_giai_doan_dau.md` & Đề bài gốc | Chuẩn áp dụng chính thức tại `T02` |
| :--- | :--- | :--- | :--- |
| Số lượng nguyên dương (giỏ & nhập kho) | `BR-01` | `BR-01` (Mục 6.1) | **`BR-01`** |
| Cấm bán sản phẩm ngừng kinh doanh | `BR-02` | `BR-02` (Mục 6.2) | **`BR-02`** *(kiểm tra 3 lớp)* |
| Hạn sử dụng sản phẩm & cấm xóa cứng | `BR-03`, `BR-04` | *(đặc thù đề tài & `FR-04`)* | **`BR-PRD-04`..`BR-PRD-08`** *(theo `T01`)* |
| Kiểm tra giá & số lượng phía máy chủ | Gộp trong `BR-07` | `BR-03` (Mục 6.3) | **`BR-03`** |
| Tính tổng tiền & giảm giá phía máy chủ | `BR-07` | `BR-04` (Mục 6.4) | **`BR-04`** |
| Kiểm tra tồn kho trước xác nhận | `BR-05` | `BR-05` (Mục 6.5) | **`BR-05`** |
| Từ chối thiếu kho & chống bán vượt đồng thời | `BR-05` & `BR-06` | `BR-06` (Mục 6.6) & Câu 13 M18 | **`BR-06`** |
| Chỉ trừ tồn kho khi giao dịch thành công | `BR-08` | `BR-07` (Mục 6.7) | **`BR-07`** |
| Bảo toàn bản chụp đơn hàng lịch sử | `BR-09` | `BR-08` (Mục 6.8) | **`BR-08`** |
| Phân quyền phía máy chủ | `BR-10` | `BR-09` (Mục 6.9) | **`BR-09`** *(đặc tả chi tiết tại `T03`)* |
| Vòng đời & chuyển trạng thái đơn hàng | Nêu khái niệm chưa gán mã `OrderStatus` | `BR-10` (Mục 6.10) | **`BR-10`** *(ánh xạ `OrderStatus` Salespoint 11.0.0)* |
| **`EX-05` — Quản trị cấu hình voucher** | Chỉ dữ liệu cấu hình mẫu, chưa có màn hình CRUD | Quản lý thiết lập voucher (`T02` ý 1) | **`EX05-BR03`**: `MANAGER` CRUD + bật/tắt **và** dữ liệu mẫu seed |
| **`EX-05` — Kiểu giảm giá** | Chỉ `%` (`0 < rate < 100`), không nêu trần | `%` có mức tối đa **hoặc** giảm tiền cố định | **`EX05-BR02`**: `PERCENTAGE` (tùy chọn `maxDiscountAmount`) & `FIXED_AMOUNT` |
| **`EX-05` — Quy tắc xếp chồng** | Không cộng dồn (tối đa 01 voucher) | Hỗ trợ xếp chồng voucher + ưu đãi đạt ngưỡng (`Decorator`) | **`EX05-BR01`**: Tối đa `01` voucher *(không ghép 2 mã)* **+** tối đa `01` `OrderThresholdPolicy` tự động |

### 4.4. Ví dụ tính toán cụ thể kiểm chứng `EX05-BR05` (Chuỗi Decorator)

Thứ tự bọc chuẩn trong `PricingPipelineFactory` (nhằm đảm bảo kết quả nhất quán, dễ kiểm thử và giải thích khi bảo vệ):
`BaseOrderPriceCalculator` *(tính `subtotal`)* → `PercentageVoucherDecorator` hoặc `FixedAmountVoucherDecorator` *(tính giảm từ `subtotal` / `currentPayable`)* → `OrderThresholdDiscountDecorator` *(xét điều kiện dựa trên **`subtotal >= thresholdAmount`**, trừ tối đa bằng `currentPayable` còn lại)*.

| Kịch bản minh họa | Dữ liệu giỏ hàng & cấu hình giảm giá | Các bước tính qua chuỗi Decorator | Kết quả cuối & `ChargeLine` sinh ra |
| :--- | :--- | :--- | :--- |
| **Ví dụ 1A — Voucher `%` dưới trần & không vượt ngưỡng** *(khớp ví dụ gốc `T00`)* | Giỏ: `2` túi phân × `80.000` + `1` bình tưới × `60.000` → `subtotal = 220.000 VND`.<br>Voucher `BONSAI10`: `PERCENTAGE 10%`, `min = 200.000`, `max = 50.000`.<br>Ưu đãi ngưỡng (`500.000 VND`): chưa đạt. | 1. Base: `220.000`<br>2. `PercentageVoucherDecorator`: `floor(220.000 × 10 / 100) = 22.000` (`<= 50.000`) → còn `198.000`<br>3. Threshold: bỏ qua (`220.000 < 500.000`). | `totalDiscount = 22.000 VND`<br>`payableTotal = 198.000 VND`<br>`ChargeLine`: `"Voucher BONSAI10" = -22.000 VND` |
| **Ví dụ 1B — Voucher `%` làm tròn xuống đến đồng** | Giỏ: `1` sản phẩm × `205.555` → `subtotal = 205.555 VND`.<br>Voucher `BONSAI10`: `PERCENTAGE 10%`, `min = 200.000`, `max = 50.000`. | 1. Base: `205.555`<br>2. `205.555 × 10 / 100 = 20.555,5` → `floor = 20.555 VND` → còn `185.000 VND`. | `totalDiscount = 20.555 VND`<br>`payableTotal = 185.000 VND` *(chính xác đến từng đồng, không làm tròn lên)* |
| **Ví dụ 1C — Voucher `%` chạm trần `maxDiscountAmount`** | Giỏ: `subtotal = 700.000 VND` *(giả sử tắt ưu đãi ngưỡng để cô lập quy tắc trần)*.<br>Voucher `BONSAI10`: `PERCENTAGE 10%`, `min = 200.000`, `max = 50.000`. | 1. Base: `700.000`<br>2. `raw = floor(700.000 × 10 / 100) = 70.000` → cắt trần `min(70.000, 50.000) = 50.000` → còn `650.000`. | `totalDiscount = 50.000 VND`<br>`payableTotal = 650.000 VND`<br>`ChargeLine`: `"Voucher BONSAI10 (tối đa 50.000)" = -50.000 VND` |
| **Ví dụ 2 — Voucher tiền cố định (`FIXED_AMOUNT`)** | Giỏ: `2` bao đất × `90.000` → `subtotal = 180.000 VND`.<br>Voucher `GIAM30K`: `FIXED_AMOUNT 30.000`, `min = 150.000`.<br>*(Nếu giỏ `120.000` → từ chối vì `< 150.000`.)* | 1. Base: `180.000`<br>2. `FixedAmountVoucherDecorator`: `min(30.000, 180.000) = 30.000` → còn `150.000`. | `totalDiscount = 30.000 VND`<br>`payableTotal = 150.000 VND`<br>`ChargeLine`: `"Voucher GIAM30K" = -30.000 VND` |
| **Ví dụ 3 — Xếp chồng Voucher `%` có trần + `OrderThresholdPolicy`** | Giỏ: `4` túi phân × `100.000` + `1` bộ kéo × `200.000` → `subtotal = 600.000 VND`.<br>Voucher `BONSAI10`: `10%`, `min = 200.000`, `max = 50.000`.<br>Ưu đãi ngưỡng tự động: đơn `subtotal >= 500.000` giảm thêm `20.000`. | 1. Base: `600.000`<br>2. `PercentageVoucherDecorator`: `min(floor(600.000 × 10 / 100), 50.000) = 50.000` → còn `550.000`<br>3. `OrderThresholdDiscountDecorator`: `600.000 >= 500.000` → `min(20.000, 550.000) = 20.000` → còn `530.000`. | `totalDiscount = 70.000 VND`<br>`payableTotal = 530.000 VND`<br>`ChargeLine #1`: `"Voucher BONSAI10" = -50.000 VND`<br>`ChargeLine #2`: `"Ưu đãi đơn từ 500.000 VND" = -20.000 VND` |
| **Ví dụ 4 — Chặn âm tiền (`clamping at 0 VND`)** | Giỏ: `1` bình xịt × `60.000` → `subtotal = 60.000 VND`.<br>Voucher `TANG100K`: `FIXED_AMOUNT 100.000`, `min = 0`.<br>*(Giả sử có ưu đãi ngưỡng `50.000` giảm `20.000`.)* | 1. Base: `60.000`<br>2. `FixedAmountVoucherDecorator`: `min(100.000, 60.000) = 60.000` → còn `0`<br>3. `OrderThresholdDiscountDecorator`: `currentPayable = 0` → `min(20.000, 0) = 0` → còn `0`. | `totalDiscount = 60.000 VND`<br>`payableTotal = max(0, 0) = 0 VND`<br>`ChargeLine`: `"Voucher TANG100K" = -60.000 VND` *(ghi số thực giảm, không hoàn tiền thừa theo `EX05-BR08`)* |

### 4.5. Bộ quy tắc nghiệp vụ Thanh toán mô phỏng theo Strategy Pattern (`PAY-BR01`..`PAY-BR06`, `D15`, `D17`)

| Mã quy tắc | Tên quy tắc | Nội dung chi tiết chuẩn hóa |
| :---: | :--- | :--- |
| **`PAY-BR01`** | **05 phương thức thanh toán mock tách chặt theo kênh** | Hệ thống cung cấp **05 phương thức mô phỏng** (`PaymentMethodType`) điều phối qua **Strategy Pattern** (`PaymentProcessor` → `PaymentStrategy`), tách chặt theo vai trò/kênh:<br>- **Kênh tại quầy (`STAFF`, `MANAGER + STAFF`):** `CASH` (mặc định), `CREDIT_CARD`, `BANK_TRANSFER_QR`.<br>- **Kênh tự mua (`CUSTOMER`):** `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`.<br>Chỉ **`MANAGER` thuần** nhận `403 Forbidden` tại `/cart/**` và `POST /sales/checkout`. |
| **`PAY-BR02`** | **Ràng buộc đầu vào đặc thù từng phương thức & kênh** | - **`CASH` (chỉ `STAFF`/`MANAGER + STAFF`):** `cashReceived` bắt buộc là số nguyên đồng VND **`>= payableTotal`**; máy chủ tự tính **`changeAmount = cashReceived - payableTotal`** (bỏ qua tiền thối client gửi).<br>- **`COD` (chỉ `CUSTOMER`):** `recipientName` (2–100 ký tự), `recipientPhone` (10–11 chữ số, bắt đầu bằng `0`), `shippingAddress` (5–255 ký tự).<br>- **`CREDIT_CARD` (cả hai kênh):** `cardNumber` (bỏ khoảng trắng/`-`, đủ 16 chữ số, đạt kiểm tra **Luhn**), `cardHolderName` (2–100 ký tự, không chỉ khoảng trắng), `cardExpiry` (`MM/YY`, chưa hết hạn theo tháng/năm `UTC+7`), `cardCvv` (3–4 chữ số).<br>- **`BANK_TRANSFER_QR` (cả hai kênh):** `qrTransferReference` không rỗng và **khớp mã phiên (`GUID`)** trong `@SessionAttributes`; `qrTransferConfirmed == true`.<br>- **`PAY_LATER` (chỉ `CUSTOMER`):** `payLaterTermDays` thuộc `{14, 30}`, `payLaterTermsAccepted == true`, và `payableTotal <= 5.000.000 VND` (`MAX_PAY_LATER_LIMIT`). |
| **`PAY-BR03`** | **An toàn dữ liệu thẻ (`NFR-02`)** | Khi dùng `CREDIT_CARD`, hệ thống chỉ lưu **4 số cuối đã che** (`**** **** **** XXXX`), tên chủ thẻ và `MM/YY` trong `BonsaiPaymentMethod.maskedSummary` và `BonsaiOrder.paymentDetailsSnapshot`. **Tuyệt đối không lưu, không ghi log** số thẻ đầy đủ 16 chữ số hoặc mã `CVV`. |
| **`PAY-BR04`** | **Tách lỗi nhập liệu / sai kênh khỏi thanh toán mô phỏng thất bại** | - Dữ liệu thanh toán sai/thiếu/`cashReceived < payableTotal`/vượt hạn mức **hoặc gửi sai phương thức theo kênh** (`STAFF`/`MANAGER + STAFF` gửi `COD`/`PAY_LATER`; `CUSTOMER` gửi `CASH`) → ném **`InvalidPaymentException` (`HTTP 400`)**, **0 đơn lưu, 0 trừ kho**, giữ nguyên `Cart` và dữ liệu hợp lệ trên form.<br>- Dữ liệu và kênh hợp lệ nhưng chọn giả lập thất bại (`simulateSuccess == false`) → gọi `orderManagement.cancelOrder` **trong cùng transaction** (`D9`), commit đơn **`CANCELED`** kèm `paymentStatus = FAILED` và `cancelReason` (biến động tồn kho ròng `= 0`), giữ nguyên `Cart` để thử lại. |
| **`PAY-BR05`** | **Chốt đơn & ánh xạ `PaymentStatus` khi thành công** | Khi dữ liệu/kênh hợp lệ và `simulateSuccess == true`: cả 05 phương thức đều đi qua `OPEN → PAID → COMPLETED` (khớp ràng buộc `Order.complete()` của Salespoint 11.0.0) và **trừ tồn kho 1 lần**. Phân biệt trạng thái thanh toán thực tế bằng `BonsaiOrder.paymentStatus`: **`PAID`** (`CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`), **`PENDING_COD`** (`COD`), **`DEFERRED`** (`PAY_LATER`, kèm `paymentDueDate = today + 14/30 ngày`). Hệ thống chỉ mô phỏng đến bước chốt đơn, **không** có luồng xác nhận đã thu hộ COD hay tất toán khoản trả sau. |
| **`PAY-BR06`** | **Bất biến bản chụp thanh toán (`BR-08`)** | Mọi đơn đã lưu (`COMPLETED`/`CANCELED`) giữ bất biến `paymentMethodType`, `paymentStatus`, `paymentReference` (`GUID`), `paymentDetailsSnapshot` *(gồm `cashReceived` & `changeAmount` đối với `CASH`)* và `paymentDueDate` (nếu có) để tra cứu nguyên vẹn tại `FR-12`. |

---

## 5. Luồng bán hàng bắt buộc 9 bước & Vòng đời trạng thái đơn hàng (`BR-10`)

### 5.1. Luồng bán tại quầy / khách hàng mua hàng gồm 9 bước (tích hợp `EX-05` & Strategy Pattern `D15`, `D17`)

1. **Bước 1 — Đăng nhập (`FR-01`):** Nhân viên bán hàng (`ACT-02`, `STAFF`, gồm `MANAGER + STAFF`) hoặc Khách hàng (`ACT-03`, `CUSTOMER`) đăng nhập. Chỉ **`MANAGER` thuần** bị chặn lập giỏ hoặc thanh toán (`403 Forbidden`, `D1`, `D17`).
2. **Bước 2 — Tìm kiếm và chọn sản phẩm (`FR-03`, tùy chọn `EX-04`):** Người dùng tra cứu danh mục đang kinh doanh theo mã/tên hoặc bộ lọc loại cây phù hợp/mục đích chăm sóc/nhóm hàng, xem quy cách, giá bán, hạn sử dụng (`Còn hạn`/`Không áp dụng`) và số lượng tồn khả dụng (`FR-05`).
3. **Bước 3 — Thêm sản phẩm vào giỏ và cập nhật số lượng (`FR-07`):** Người dùng thêm sản phẩm vào `Cart`, điều chỉnh số lượng nguyên dương (`BR-01`) hoặc loại bỏ mặt hàng. Máy chủ kiểm tra trạng thái `ACTIVE` (`BR-02`) và hạn sử dụng (`BR-PRD-08`); chưa giữ chỗ/chưa trừ tồn kho (`A-10`).
4. **Bước 4 — Tính tiền & Bước tùy chọn áp dụng Voucher (`FR-08`, `EX-05`):** Hệ thống tính tạm tính phía máy chủ (`BR-04`). Người dùng có thể tùy chọn nhập `01` mã voucher; hệ thống chuẩn hóa mã, xác thực (`EX05-BR01`..`EX05-BR06`), bọc chuỗi Decorator (`PricingPipelineFactory`) kèm ưu đãi ngưỡng tự động (nếu đạt ngưỡng), sinh `QrPaymentPreview` (mã tham chiếu phiên `GUID`) và hiển thị rõ `Tạm tính`, `Giảm giá Voucher`, `Ưu đãi ngưỡng`, `Tổng thanh toán`.
5. **Bước 5 — Chọn phương thức thanh toán mô phỏng đúng kênh & xác nhận (`FR-09`, `D15`, `D17`):** Ngay trên `/cart`, người dùng chọn 01 phương thức được phép theo kênh (**`STAFF`/`MANAGER + STAFF`:** `CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`; **`CUSTOMER`:** `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`), nhập/xác nhận dữ liệu tương ứng, chọn kết quả mô phỏng (**Thành công** / giả lập **Thất bại**) và nhấn **Xác nhận mua hàng / Thanh toán**.
6. **Bước 6 — Kiểm tra lại toàn diện phía máy chủ (`BR-01`..`BR-06`, `BR-PRD-08`, `EX05-BR04`, `PAY-BR01`..`03`, `D10`):** Máy chủ xác minh quyền `STAFF` hoặc `CUSTOMER`, giỏ không rỗng, số lượng nguyên dương, giá bán gốc hợp lệ, không biến động giá (`PriceChangedException`), sản phẩm `ACTIVE` và chưa hết hạn (`UTC+7`), voucher còn hiệu lực, tính lại tổng tiền qua Decorator, kiểm tra kênh & dữ liệu thanh toán qua **`PaymentProcessor.validate(paymentRequest, payableTotal, currentUser, now)`** (`InvalidPaymentException` `400` nếu sai), rồi khóa bi quan `PESSIMISTIC_WRITE` kiểm tra tồn kho khả dụng.
7. **Bước 7 — Ghi nhận đơn hàng & Cập nhật trừ tồn kho (`FR-10`, `FR-11`, `BR-07`, `BR-08`, `D9`, `D15`, `D17`):** `PaymentProcessor.process(...)` thực thi chiến lược tương ứng. Nếu hợp lệ và thành công (`simulateSuccess == true`): tạo `BonsaiOrder` (`orderCode` dạng `GUID`) gắn `BonsaiPaymentMethod`, `paymentMethodType`, `paymentStatus` (`PAID`/`PENDING_COD`/`DEFERRED`), `paymentReference`, `paymentDetailsSnapshot` *(kèm `cashReceived`/`changeAmount` nếu `CASH`)*, `paymentDueDate` (nếu `PAY_LATER`); chuyển `OPEN → PAID → COMPLETED` (`orderManagement.save`, `payOrder`, `completeOrder`), lưu bất biến `OrderItemSnapshot`, `appliedVoucherSnapshot` và các `ChargeLine` âm, trừ tồn kho qua `InventoryManagement.verifyAndUpdate(Order)`, làm trống `Cart` + `appliedVoucherCode` + làm mới `qrTransferReference` và **chuyển hướng PRG `302 → GET /orders/{orderId}`**.
8. **Bước 8 — Tra cứu lại đơn hàng vừa tạo (`FR-12`, `BR-09`):** Sau khi chuyển hướng, người lập xem ngay chi tiết đơn vừa tạo và tìm lại trong `/orders`. **`STAFF` thuần và `CUSTOMER`** chỉ thấy đơn mình lập (`A-07`); **`MANAGER` (và `MANAGER + STAFF`)** xem được toàn bộ đơn cửa hàng ở chế độ chỉ đọc.
9. **Bước 9 — Nhánh lỗi / Thanh toán mô phỏng thất bại (`BR-06`, `BR-07`, `D9`, `D10`, `PAY-BR04`):**
   - Nếu lỗi kiểm tra dữ liệu, đổi giá (`PriceChangedException`), voucher không hợp lệ, lỗi dữ liệu hoặc sai kênh thanh toán (`InvalidPaymentException`), thiếu kho hoặc tranh chấp đồng thời (`OrderCompletionFailure`): rollback nguyên tử (`0` đơn lưu, `0` trừ tồn), giữ nguyên `Cart` để chỉnh sửa.
   - Nếu **dữ liệu và kênh hợp lệ nhưng thanh toán mô phỏng thất bại** (`simulateSuccess == false`): gọi `orderManagement.cancelOrder(savedOrder, reason)` trong cùng transaction (`OPEN → CANCELED`, biến động tồn kho ròng `= 0`), commit đơn **`CANCELED`** kèm `paymentStatus = FAILED` và `cancelReason`, giữ nguyên `Cart` và báo rõ thất bại.

### 5.2. Bảng trạng thái đơn hàng tối thiểu & Chuyển trạng thái hợp lệ (`BR-10`)

Vòng đời đơn hàng ánh xạ trực tiếp sang **`OrderStatus`** của **Salespoint 11.0.0** (`OPEN`, `PAID`, `COMPLETED`, `CANCELED`). *(Lưu ý: `Cart` là giỏ hàng tạm trong phiên làm việc, **chưa phải là `Order`** và chưa có `OrderStatus`.)*

#### A. Ý nghĩa các trạng thái tối thiểu

| Trạng thái (`OrderStatus`) | Ý nghĩa nghiệp vụ trong BonsaiCare | Đã trừ tồn kho? | Cho phép sửa dòng hàng? |
| :--- | :--- | :---: | :---: |
| **`OPEN`** | Đơn hàng vừa được khởi tạo từ `Cart` hợp lệ qua `BonsaiOrder` + `orderManagement.save(order)` (kèm `BonsaiPaymentMethod`), đang chờ xác nhận thanh toán mô phỏng theo chiến lược đã chọn (`D15`). | **Không** | Không *(nếu cần sửa giỏ, hủy/quay về `Cart`)* |
| **`PAID`** | Đã qua bước `orderManagement.payOrder(order)` bắt buộc của Salespoint 11.0.0 (`Order.complete()` kiểm tra `isPaid()`), đang chờ kiểm tra tồn kho nguyên tử cuối cùng & hoàn tất giao dịch. | **Không** *(chỉ trừ khi `completeOrder` gọi `verifyAndUpdate`)* | Không |
| **`COMPLETED`** | Đơn hàng đã hoàn tất thành công (`orderManagement.completeOrder(order)`): đã trừ tồn kho 1 lần, lưu bất biến `OrderItemSnapshot`, `appliedVoucherSnapshot` và bản chụp thanh toán (`BonsaiOrder.paymentStatus` = **`PAID`** cho Tiền mặt/Thẻ/QR, **`PENDING_COD`** cho COD, **`DEFERRED`** cho Trả sau). **Trạng thái kết thúc thành công.** | **Có** *(đã trừ đúng `quantity`)* | Không *(bất biến)* |
| **`CANCELED`** | Giao dịch mô phỏng thất bại (`simulateSuccess == false`) khi dữ liệu và tồn kho đã hợp lệ (`paymentStatus = FAILED`, có `cancelReason`). **Trạng thái kết thúc thất bại.** | **Không** *(tồn kho ròng `= 0`)* | Không *(phải lập giao dịch mới từ `Cart`)* |

#### B. Ma trận chuyển trạng thái hợp lệ & Điều kiện bảo vệ

| Từ trạng thái | Sang trạng thái | API Salespoint 11.0.0 / Hành động | Điều kiện bảo vệ (Guard Condition) | Tác động tồn kho & Dữ liệu |
| :--- | :--- | :--- | :--- | :--- |
| *(Giỏ hàng `Cart`)* | **`OPEN`** | `SalesService.checkout(...)` → `PaymentProcessor.process(...)` → tạo `BonsaiOrder` (`BonsaiPaymentMethod`) → `orderManagement.save(order)` | Người dùng đã xác thực (`STAFF` hoặc `CUSTOMER`); `Cart` không rỗng; qua kiểm tra `BR-01`..`BR-04`, `BR-PRD-08`, `EX05-BR04`, **`PAY-BR01`..`02`** (`InvalidPaymentException` `400` nếu sai dữ liệu hoặc sai kênh); đã gắn `OrderItemSnapshot`, `ChargeLine`s âm, snapshot voucher & thanh toán. | **Tồn kho không đổi.** Chưa xóa `Cart`. |
| **`OPEN`** | **`PAID`** | `orderManagement.payOrder(order)` | Kết quả chiến lược thanh toán mô phỏng == **Thành công** (`simulateSuccess == true`, `A-08`, `D15`, `D17`); xác thực lại `BR-02`, `BR-PRD-08`, `EX05-BR04` vẫn hợp lệ. | **Tồn kho không đổi.** *(Ghi chú: với `COD`/`PAY_LATER`, `OrderStatus.PAID` chỉ là bước trung gian bắt buộc của Salespoint để gọi `completeOrder()`; trạng thái thanh toán nghiệp vụ lưu tách bạch ở `BonsaiOrder.paymentStatus` = `PENDING_COD` / `DEFERRED`.)* |
| **`PAID`** | **`COMPLETED`** | `orderManagement.completeOrder(order)` → gọi `InventoryManagement.verifyAndUpdate(order)` | Đủ tồn kho cho **tất cả** dòng hàng (`hasSufficientQuantity`), khóa `PESSIMISTIC_WRITE` chống bán vượt đồng thời (`BR-05`, `BR-06`), không ném `OrderCompletionFailure`. | **Trừ tồn kho chính thức** (`decreaseQuantity`) trong cùng `@Transactional`; lưu `completedAt`; làm trống `Cart`, `appliedVoucherCode` & làm mới `qrTransferReference` (`BR-07`, `BR-08`). |
| **`OPEN`** | **`CANCELED`** | `orderManagement.cancelOrder(savedOrder, reason)` **trong cùng transaction** (`D9`) | **Thanh toán mô phỏng thất bại** (`simulateSuccess == false`), sau khi đã qua validate thanh toán, khóa & xác nhận đủ tồn kho | **Salespoint 11.0.0:** `Order.cancel()` phát `OrderCompleted` (`-qty`) rồi phát ngay `OrderCanceled` (`+qty`) → **tồn kho ròng `= 0`**. Commit đơn **`CANCELED`** (`paymentStatus = FAILED`) kèm `cancelReason` (hiển thị tại `FR-12`); giữ nguyên `Cart`. |
| **`PAID`** | **`CANCELED`** *(rollback)* | Rollback `@Transactional(rollbackFor = OrderCompletionFailure.class)` | Phát sinh `OrderCompletionFailure` (hết hàng do race condition ngay sau bước `payOrder`). | Rollback sạch (**`0` trừ tồn, `0` đơn `PAID` mồ côi**); giữ nguyên `Cart` để khách điều chỉnh. |

> **Quyết định kỹ thuật giao dịch đã chốt (`D9`, `D15` — đã xác minh trực tiếp mã nguồn `salespoint-framework-11.0.0-sources.jar`):** `SalesService.checkout` bọc toàn bộ trong **một `@Transactional(rollbackFor = OrderCompletionFailure.class)`**. Lỗi validate, đổi giá (`PriceChangedException`), dữ liệu thanh toán (`InvalidPaymentException`) hoặc thiếu tồn (`OrderCompletionFailure`) rollback sạch (`0` đơn, `0` trừ tồn). Khi **thanh toán mô phỏng thất bại** (`simulateSuccess == false`), gọi `orderManagement.cancelOrder(savedOrder, reason)` **trong cùng transaction** (không dùng `REQUIRES_NEW` tránh *self-deadlock*) để commit đơn `CANCELED` (`paymentStatus = FAILED`, tồn ròng `= 0`). Do đó `OPEN`/`PAID` là trạng thái trung gian, còn **`COMPLETED`** (kèm `paymentStatus`: `PAID` / `PENDING_COD` / `DEFERRED`) và **`CANCELED`** (kèm `paymentStatus = FAILED`) là 02 trạng thái đơn bền vững trong DB.

#### C. Các chuyển trạng thái KHÔNG hợp lệ (bắt buộc từ chối)

| Chuyển đổi bị cấm | Lý do từ chối |
| :--- | :--- |
| `OPEN` → `COMPLETED` | Bỏ qua bước xác nhận thanh toán mô phỏng (`payOrder`). |
| `COMPLETED` → `OPEN` / `PAID` / `CANCELED` | Đơn đã hoàn tất là chứng từ bất biến (`BR-08`); nghiệp vụ hủy/hoàn trả sau bán (`EX-06`) nằm **ngoài phạm vi**. |
| `CANCELED` → `OPEN` / `PAID` / `COMPLETED` | Đơn đã hủy không được kích hoạt lại; người dùng phải điều chỉnh `Cart` và tạo giao dịch mới. |
| `Cart` → `COMPLETED` trực tiếp | Vi phạm trình tự kiểm tra phía máy chủ `BR-01`..`BR-06` và vòng đời Salespoint `OrderManagement`. |

> **Giải đáp nhanh nhóm câu hỏi bảo vệ Mục 18 (liên quan `T02`):**
> - **Câu 5 (Kiểm tra tồn kho ở đâu & tránh bán vượt):** Kiểm tra tham chiếu UX khi thêm/sửa giỏ (`FR-07`), nhưng kiểm tra quyết định nằm ở `SalesService.checkout` kết hợp `InventoryManagement.verifyAndUpdate(order)` bên trong `@Transactional` kèm khóa bi quan/lạc quan trên bản ghi tồn kho (`BR-05`, `BR-06`).
> - **Câu 6 (Thanh toán thất bại sau khi xác nhận):** Lưu đơn `CANCELED` kèm `cancelReason` trong cùng transaction (`orderManagement.cancelOrder`, tồn ròng `= 0` nhờ cặp sự kiện `OrderCompleted`/`OrderCanceled` của Salespoint 11.0.0), không bao giờ trừ tồn kho (`BR-07`), giữ `Cart` để người dùng thử lại.
> - **Câu 7 (Vì sao lưu đơn giá tại thời điểm bán):** Nếu tham chiếu giá hiện tại của `BonsaiProduct`, khi quản lý tăng/giảm giá sau này toàn bộ doanh thu và hóa đơn cũ bị sai lệch. Do đó bắt buộc chụp `OrderItemSnapshot` (`unitPriceAtSale`, `productName`, `packagingSpec`) và `appliedVoucherSnapshot` (`BR-08`, `EX05-BR07`).
> - **Câu 13 (Hai nhân viên cùng bán sản phẩm cuối cùng khi tồn `= 1`):** Khóa hàng tồn kho trong DB transaction theo thứ tự `productId` cố định (hoặc `@Version` optimistic lock với retry/fail-fast) khiến đúng `01` giao dịch thành công (`stock: 1 → 0`), giao dịch thứ hai nhận `OrderCompletionFailure`/lỗi thiếu tồn kho và không trừ âm.

---

## 6. Đặc tả chi tiết 02 Use Case

### 6.1. `UC-SAL-01` — Bán hàng tại quầy / Khách hàng mua hàng và thanh toán mô phỏng (`D15`, `D17`)

*(Luồng bán/mua hàng bắt buộc theo Mục 6 & Quyết định `D15`, `D17`)*

| Thành phần | Nội dung đặc tả |
| :--- | :--- |
| **Mã Use Case** | `UC-SAL-01` |
| **Tên Use Case** | Bán hàng tại quầy / Khách hàng mua hàng và thanh toán mô phỏng |
| **Yêu cầu liên quan** | `FR-07`, `FR-08`, `FR-09`, `FR-10`, `FR-11`, `EX-05`, `BR-01`..`BR-08`, `BR-10`, `BR-PRD-05`..`BR-PRD-08`, `EX05-BR01`..`EX05-BR08`, **`PAY-BR01`..`PAY-BR06`** *(kèm kiểm soát quyền `FR-02`, `BR-09`)* |
| **Tác nhân chính** | **Nhân viên bán hàng (`ACT-02`, `STAFF`, gồm `MANAGER + STAFF` — bán tại quầy)** hoặc **Khách hàng (`ACT-03`, `CUSTOMER` — tự mua)** |
| **Tác nhân phụ** | Không có *(Chỉ **`MANAGER` thuần** bị chặn `403 Forbidden` tại `/cart/**` và `POST /sales/checkout` — `D1`, `D17`)* |
| **Mô tả tóm tắt** | Cho phép nhân viên hoặc khách hàng chọn sản phẩm đang kinh doanh vào giỏ, cập nhật số lượng, tùy chọn áp tối đa `01` mã voucher xếp chồng với tối đa `01` ưu đãi ngưỡng (**Decorator Pattern**), chọn 01 trong **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (**Strategy Pattern** — `STAFF`: `CASH`/`CREDIT_CARD`/`BANK_TRANSFER_QR`; `CUSTOMER`: `COD`/`CREDIT_CARD`/`BANK_TRANSFER_QR`/`PAY_LATER`), lưu đơn hàng kèm bản chụp bất biến và trừ tồn kho 1 lần khi thành công. |
| **Tiền điều kiện** | 1. Người dùng đã đăng nhập thành công (`FR-01`) với vai trò **`STAFF`** *(hoặc `MANAGER + STAFF`)* hoặc **`CUSTOMER`**.<br>2. Hệ thống có sẵn dữ liệu danh mục `BonsaiProduct` (`ACTIVE`), tồn kho trong `UniqueInventory` và (tùy chọn) cấu hình `Voucher` / `OrderThresholdPolicy`.<br>3. Múi giờ hệ thống/cửa hàng chuẩn là **`UTC+7` (`Asia/Ho_Chi_Minh`)**, hiển thị `dd/MM/yyyy HH:mm:ss`. |
| **Hậu điều kiện** | - **Thành công (`simulateSuccess == true`):**<br>  - `BonsaiOrder` được lưu bền vững ở trạng thái **`COMPLETED`** kèm `paymentMethodType`, `paymentStatus` (`PAID` / `PENDING_COD` / `DEFERRED`), `paymentReference`, `paymentDetailsSnapshot` *(`cashReceived`/`changeAmount` cho `CASH`; không lưu full số thẻ/CVV cho `CREDIT_CARD`)*, `paymentDueDate` (nếu `PAY_LATER`), `OrderItemSnapshot`, `ChargeLine` âm và `appliedVoucherSnapshot` (`BR-08`, `EX05-BR07`, `PAY-BR06`).<br>  - Tồn kho trong `UniqueInventory` giảm chính xác 1 lần (`BR-07`).<br>  - `Cart`, `appliedVoucherCode` được làm trống; `qrTransferReference` được làm mới; chuyển hướng PRG sang `/orders/{orderId}`.<br>- **Thất bại mô phỏng (`simulateSuccess == false`):** lưu đơn **`CANCELED`** (`paymentStatus = FAILED`) kèm `cancelReason`, tồn kho ròng `= 0`, giữ `Cart`.<br>- **Lỗi kiểm tra / nhập liệu thanh toán / sai kênh / thiếu tồn:** `0` đơn lưu, `0` trừ tồn, giữ `Cart` (và giữ dữ liệu hợp lệ trên form thanh toán). |

#### Luồng sự kiện chi tiết của `UC-SAL-01`

- **Luồng chính (Người dùng mua/bán thành công với voucher `PERCENTAGE` và chọn phương thức thanh toán mô phỏng hợp lệ theo kênh):**
  1. Nhân viên (`STAFF` / `MANAGER + STAFF`) hoặc Khách hàng (`CUSTOMER`) đăng nhập vào hệ thống (`FR-01`).
  2. Người dùng mở `/catalog`, tìm kiếm (`FR-03`) hoặc lọc (`EX-04`) và chọn sản phẩm `ACTIVE`, còn hạn (`BR-PRD-08`), còn tồn (`stock > 0`).
  3. Người dùng thêm sản phẩm vào `Cart` và chỉnh sửa số lượng nguyên dương (`BR-01`). `CartService` kiểm tra `ACTIVE`, hạn sử dụng, chặn cứng vượt tồn (không giữ chỗ, `A-10`).
  4. `CartService` + `PricingPipelineFactory` tính `Tạm tính` phía máy chủ (`BR-04`), sinh `QrPaymentPreview` (mã tham chiếu phiên `GUID`). Người dùng tùy chọn nhập mã voucher (vd. `BONSAI10`); `VoucherService` xác thực (`EX05-BR03`, `EX05-BR04`) và Decorator tính tách bạch `Tạm tính`, `Giảm giá Voucher`, `Ưu đãi ngưỡng`, `Tổng thanh toán`.
  5. Ngay trên `/cart` (`D11`, `D15`, `D17`), người dùng chọn 01 phương thức được phép theo kênh (`STAFF`: **`CASH`**, `CREDIT_CARD`, `BANK_TRANSFER_QR`; `CUSTOMER`: `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`), nhập/xác nhận thông tin bắt buộc, giữ kết quả mô phỏng mặc định là **Thành công** (`A-08`) và nhấn **Xác nhận mua hàng / Thanh toán** (`POST /sales/checkout` do `CartController` điều phối).
  6. `SalesService` kiểm tra lại toàn bộ điều kiện từ dữ liệu nguồn trong transaction: quyền `STAFF` hoặc `CUSTOMER`, giỏ không rỗng, `quantity > 0`, giá bán `> 0`, không đổi giá giữa chừng (`PriceChangedException` `409`), `ACTIVE`, còn hạn `UTC+7`, voucher còn hiệu lực, tính lại tiền qua Decorator, gọi **`PaymentProcessor.validate(paymentRequest, payableTotal, currentUser, now)`** (`InvalidPaymentException` `400` nếu sai dữ liệu hoặc sai kênh), rồi **khóa bi quan `PESSIMISTIC_WRITE`** (theo `productId` tăng dần) kiểm tra đủ tồn kho (`BR-05`, `BR-06`).
  7. `PaymentProcessor.process(...)` thực thi chiến lược thanh toán tương ứng. Tạo `BonsaiOrder` (`OPEN`, `orderCode` dạng `GUID`, `BonsaiPaymentMethod`, `paymentMethodType`, `paymentStatus = PAID / PENDING_COD / DEFERRED`, `paymentReference`, `paymentDetailsSnapshot`, `paymentDueDate` nếu `PAY_LATER`, `OrderItemSnapshot`, `ChargeLine` âm, `appliedVoucherSnapshot`). Gọi `orderManagement.save` → `payOrder` (`PAID`) → `completeOrder` (`COMPLETED`, trừ tồn kho 1 lần), xóa `Cart`, `appliedVoucherCode`, làm mới `qrTransferReference` và commit.
  8. Chuyển hướng **PRG (`302 → GET /orders/{orderId}`)** kèm thông báo thành công (`D11`). `STAFF` thuần / `CUSTOMER` xem chi tiết đơn mình lập (`A-07`); `MANAGER` / `MANAGER + STAFF` xem toàn bộ đơn.
  9. *(Nhánh rẽ nếu thiếu kho ở Bước 6 — xem `EF-5`: rollback, không lưu đơn `COMPLETED`, không trừ kho, giữ `Cart`.)*

- **Luồng thay thế (Alternative Flows):**
  - **`AF-1` — Mua/bán không sử dụng voucher (tại Bước 4):** `PricingPipelineFactory` chỉ chạy `BaseOrderPriceCalculator` *(và bọc `OrderThresholdDiscountDecorator` nếu đạt ngưỡng)*. Đơn lưu `appliedVoucherCode = null`, `appliedVoucherSnapshot = null`.
  - **`AF-2` — Áp dụng voucher giảm tiền cố định `FIXED_AMOUNT` (tại Bước 4):** `FixedAmountVoucherDecorator` tính `min(discountValue, currentPayable)`, kẹp không âm về `0 VND`.
  - **`AF-3` — Xếp chồng voucher + ưu đãi ngưỡng tự động `OrderThresholdPolicy` (tại Bước 4):** `BaseOrderPriceCalculator` → Voucher Decorator → `OrderThresholdDiscountDecorator`; lưu tách bạch 2 `ChargeLine` âm.
  - **`AF-4` — Gỡ bỏ hoặc thay thế mã voucher đang áp dụng (tại Bước 4 hoặc sau `EF-4`):** Gỡ mã hoặc thay mã mới (tối đa `01` mã voucher/đơn) và tính lại phía máy chủ.
  - **`AF-5` — Chỉnh sửa số lượng, xóa dòng hàng hoặc làm trống giỏ khi đã có voucher (tại Bước 3–4):** Tự động tính lại `FR-08` và đánh giá lại điều kiện `minOrderAmount` (`EX05-BR06`); nếu xóa dòng cuối làm giỏ rỗng hoặc bấm Làm trống giỏ thì **tự động gỡ mã voucher đang áp dụng** (`FR-07`).
  - **`AF-6` — Thanh toán `COD` (Thanh toán khi nhận hàng — chỉ `CUSTOMER`, tại Bước 5–7):** Khách nhập `recipientName`, `recipientPhone` (10–11 số bắt đầu `0`), `shippingAddress`. `CodPaymentStrategy` kiểm tra hợp lệ và ghi `paymentStatus = PENDING_COD`, `paymentReference` dạng `GUID`, lưu địa chỉ nhận vào `paymentDetailsSnapshot`, chốt `COMPLETED` và trừ tồn 1 lần.
  - **`AF-7` — Thanh toán `CREDIT_CARD` (Thẻ tín dụng — cả hai kênh, tại Bước 5–7):** Nhập số thẻ 16 số (Luhn), tên chủ thẻ (2–100 ký tự, không chỉ khoảng trắng), `MM/YY` chưa hết hạn, `CVV` 3–4 số. `CreditCardPaymentStrategy` che thành `**** **** **** XXXX` (tuyệt đối không lưu số đầy đủ/CVV), ghi `paymentStatus = PAID`, `paymentReference` dạng `GUID`.
  - **`AF-8` — Thanh toán `BANK_TRANSFER_QR` (Chuyển khoản hiển thị QR — cả hai kênh, tại Bước 5–7):** Giao diện hiển thị QR mô phỏng (SVG/Canvas cục bộ) kèm ngân hàng mock, STK mock, số tiền `payableTotal` và `qrTransferReference` dạng `GUID` do máy chủ sinh theo phiên. Người dùng tích xác nhận đã chuyển khoản; `BankTransferQrPaymentStrategy` kiểm tra khớp mã phiên và ghi `paymentStatus = PAID`, `paymentReference` dạng `GUID`.
  - **`AF-9` — Thanh toán `PAY_LATER` (Mua trước trả sau — chỉ `CUSTOMER`, tại Bước 5–7):** Khách chọn kỳ hạn `14` hoặc `30` ngày và tích chấp nhận điều khoản. `PayLaterPaymentStrategy` kiểm tra `payableTotal <= 5.000.000 VND`, tính `paymentDueDate = today + 14/30`, ghi `paymentStatus = DEFERRED`, `paymentReference` dạng `GUID`.
  - **`AF-10` — Thanh toán `CASH` (Tiền mặt tại quầy — chỉ `STAFF` / `MANAGER + STAFF`, tại Bước 5–7):** Nhân viên nhập số tiền khách đưa `cashReceived` (số nguyên đồng VND `>= payableTotal`). `CashPaymentStrategy` tự tính tiền thối `changeAmount = cashReceived - payableTotal` phía máy chủ, ghi `paymentStatus = PAID`, `paymentReference` dạng `GUID`, lưu `cashReceived` và `changeAmount` vào `paymentDetailsSnapshot`, chốt `COMPLETED` và trừ tồn 1 lần.

- **Luồng ngoại lệ (Exception Flows):**
  - **`EF-1` — Số lượng không hợp lệ (`BR-01`, tại Bước 3 hoặc Bước 6):** Từ chối `0`, âm, thập phân, chuỗi không hợp lệ hoặc giỏ rỗng.
  - **`EF-2` — Sản phẩm đã ngừng kinh doanh (`BR-02`, tại Bước 3 hoặc Bước 6):** Chặn đưa vào giỏ và chặn thanh toán; không trừ kho; giữ `Cart`.
  - **`EF-3` — Sản phẩm đã hết hạn sử dụng (`D3`, `BR-PRD-08`, tại Bước 3 hoặc Bước 6):** Chặn giao dịch `FERTILIZER` thiếu hạn hoặc SP `expiryDate < today` (`UTC+7`).
  - **`EF-4` — Voucher không hợp lệ / Hết hạn / Chưa đến hạn / Dưới ngưỡng / Bị tắt / Thử cộng dồn 2 mã (`EX05-BR01`, `EX05-BR04`, `EX05-BR06`, tại Bước 4 hoặc Bước 6):** Hiển thị lý do cụ thể và chặn hoàn tất thanh toán.
  - **`EF-5` — Tồn kho không đủ (`BR-05`, `BR-06`, `BR-07`, tại Bước 6 hoặc Bước 7):** Từ chối nguyên tử toàn bộ đơn, liệt kê từng dòng thiếu, giữ `Cart`.
  - **`EF-6` — Thanh toán mô phỏng thất bại (`A-08`, `BR-07`, `D9`, `PAY-BR04`, tại Bước 5–7):** Dữ liệu và kênh hợp lệ nhưng người dùng chọn giả lập **Thất bại** → gọi `orderManagement.cancelOrder(savedOrder, reason)` trong cùng transaction (`OPEN → CANCELED`, `paymentStatus = FAILED`, tồn ròng `= 0`), giữ `Cart` để thử lại.
  - **`EF-7` — Tranh chấp đồng thời khi mua/bán hàng cuối cùng (`BR-06`, Câu hỏi 13 Mục 18, tại Bước 6–7):** Hai nhân viên (`staff1`, `staff2`) hoặc hai khách hàng (`customer1`, `customer2`) cùng bấm Xác nhận khi tồn `= 1` → khóa `PESSIMISTIC_WRITE` cho phép đúng `01` đơn thành công (`1 → 0`), bên còn lại nhận `OrderCompletionFailure`/thiếu tồn, rollback sạch, giữ `Cart`.
  - **`EF-8` — Giả mạo tổng tiền / đơn giá / tiền giảm / tiền thối (`BR-04`) hoặc đổi giá giữa chừng (`PriceChangedException`, `D10`):** Bỏ qua tiền client gửi (kể cả `changeAmount`); khi đổi giá DB thì rollback (`409`), cập nhật giá mới vào giỏ bắt xác nhận lại.
  - **`EF-9` — Chưa đăng nhập / hết phiên / Truy cập trái quyền (`BR-09`, `D17`, tại mọi bước):** Chưa đăng nhập → `302 /login`; **`MANAGER` thuần** gọi `/cart/**` hoặc `POST /sales/checkout` → **`403 Forbidden`**.
  - **`EF-10` — Dữ liệu thanh toán không hợp lệ hoặc sai kênh (`PAY-BR01`..`PAY-BR04`, `D17`, tại Bước 6):** `cashReceived` thiếu/âm/`< payableTotal` (`CASH`); `STAFF`/`MANAGER + STAFF` gửi `COD`/`PAY_LATER` hoặc `CUSTOMER` gửi `CASH`; thiếu/sai SĐT hoặc địa chỉ `COD`; số thẻ sai Luhn / thiếu tên chủ thẻ / hết hạn / CVV sai; chưa xác nhận chuyển khoản QR hoặc sai `qrTransferReference`; chưa tích điều khoản trả sau hoặc `payableTotal > 5.000.000 VND` → ném **`InvalidPaymentException` (`400`)**, **0 đơn lưu, 0 trừ tồn**, giữ `Cart` và giữ các trường hợp lệ trên form.

---

### 6.2. `UC-INV-01` — Nhập thêm hàng & Cập nhật tồn kho

*(Luồng quản lý theo Mục 8.1)*

| Thành phần | Nội dung đặc tả |
| :--- | :--- |
| **Mã Use Case** | `UC-INV-01` |
| **Tên Use Case** | Nhập thêm hàng & Cập nhật tồn kho |
| **Yêu cầu liên quan** | `FR-05`, `FR-06`, `BR-01`, `BR-09`, `BR-PRD-05`..`BR-PRD-08`, `NFR-03`, `NFR-04` |
| **Tác nhân chính** | Quản lý cửa hàng (`ACT-01`, vai trò `MANAGER`) |
| **Tác nhân phụ** | Không có |
| **Mô tả tóm tắt** | Cho phép Quản lý xem số lượng tồn kho hiện tại, lọc sản phẩm hết hàng, ghi nhận nhập thêm số lượng nguyên dương cho sản phẩm đủ điều kiện (`ACTIVE` và chưa hết hạn) để tăng tồn trong `UniqueInventory`, đồng thời lưu phiếu nhập `StockReceipt` bất biến và tra cứu lại lịch sử nhập hàng. |
| **Tiền điều kiện** | 1. Người dùng đã đăng nhập (`FR-01`) với vai trò **`MANAGER`**.<br>2. Sản phẩm cần nhập đã tồn tại trong `Catalog` (`FR-04`). |
| **Hậu điều kiện** | - **Thành công:**<br>  - Số lượng tồn kho của sản phẩm trong `UniqueInventory` tăng đúng bằng `quantity` (`stockAfter = stockBefore + quantity`).<br>  - Một bản ghi `StockReceipt` bất biến mới được lưu với đủ `receiptNumber` (`GUID`), `product`, `quantity`, `stockBefore`, `stockAfter`, `performedBy`, `receivedAt` (`UTC+7`, `Asia/Ho_Chi_Minh`, `dd/MM/yyyy HH:mm:ss`), `receiptNote`.<br>- **Thất bại:**<br>  - Số lượng tồn kho không thay đổi; không tạo bản ghi `StockReceipt`; hệ thống hiển thị thông báo lỗi cụ thể. |

#### Luồng sự kiện chi tiết của `UC-INV-01`

- **Luồng chính (Ghi nhận nhập thêm hàng thành công):**
  1. Quản lý truy cập màn hình **Quản lý tồn kho**.
  2. Máy chủ kiểm tra xác thực và vai trò `MANAGER` (`BR-09`), sau đó tải danh sách tồn kho hiện tại từ `UniqueInventory` kết hợp thông tin `BonsaiProduct` (`status`, `expiryDate`/`expiryStatus`, `packagingSpec`, `unit`).
  3. Quản lý chọn một sản phẩm đang kinh doanh (`ACTIVE`, chưa hết hạn) và nhấn **Nhập thêm hàng**.
  4. Hệ thống hiển thị biểu mẫu nhập hàng (thông tin mã/tên/quy cách/tồn hiện tại chỉ đọc; trường nhập `quantity` và `note` tùy chọn).
  5. Quản lý nhập `quantity` (ví dụ `50`) và tùy chọn `note` (ví dụ `"Nhập đợt tháng 12/2026"`), rồi nhấn **Xác nhận nhập hàng**.
  6. Máy chủ (`InventoryService`) kiểm tra tính hợp lệ:
     - Vai trò `MANAGER` (`BR-09`).
     - Sản phẩm tồn tại trong `Catalog`.
     - Sản phẩm ở trạng thái `ACTIVE` và chưa quá hạn sử dụng theo **`UTC+7` (`Asia/Ho_Chi_Minh`)** *(nếu `expiryDate != null`; `Đất trồng` có `expiryDate == null` vẫn hợp lệ — `D3`)*.
     - `quantity` là số nguyên dương `> 0` (`BR-01`).
     - `note` có độ dài `<= 255` ký tự (nếu có nhập).
  7. Trong cùng một `@Transactional`, hệ thống **khóa `PESSIMISTIC_WRITE` bản ghi `UniqueInventoryItem`** (`D12`), đọc `stockBefore`, gọi `UniqueInventoryItem.increaseQuantity(Quantity.of(quantity, Metric.UNIT))`, lưu `UniqueInventory`, tạo và lưu bản ghi `StockReceipt` (`receiptNumber` = `GUID`, `stockAfter = stockBefore + quantity`, `performedBy` từ tài khoản đăng nhập, `receivedAt` từ `BusinessTime`).
  8. Hệ thống hiển thị thông báo nhập hàng thành công kèm tồn kho mới và chuyển về danh sách tồn kho (hoặc chi tiết phiếu nhập vừa tạo).

- **Luồng thay thế (Alternative Flows):**
  - **`AF-1` — Chỉ xem danh sách tồn kho (`FR-05`, tại Bước 2):**
    1. Quản lý chỉ duyệt danh sách tồn kho hiện tại và tìm kiếm theo mã/tên sản phẩm mà không thực hiện thao tác nhập hàng.
    2. Hệ thống hiển thị số lượng tồn theo thời gian thực từ `UniqueInventory` (bao gồm cả sản phẩm `INACTIVE` hoặc đã hết hạn kèm nhãn cảnh báo để phục vụ kiểm kê).
  - **`AF-2` — Xem lịch sử phiếu nhập hàng (`FR-06`, tại Bước 2):**
    1. Quản lý mở mục **Lịch sử nhập hàng**.
    2. Hệ thống hiển thị danh sách các `StockReceipt` (sắp xếp mới nhất lên đầu) với đầy đủ: mã phiếu (`GUID`), sản phẩm (mã/tên lúc nhập), số lượng nhập, tồn trước/sau, người thực hiện, thời điểm nhập (`UTC+7`, `dd/MM/yyyy HH:mm:ss`), ghi chú; hỗ trợ lọc theo mã/tên sản phẩm.
  - **`AF-3` — Lọc nhanh sản phẩm hết hàng / còn hàng (tại Bước 2):**
    1. Quản lý chọn bộ lọc `Hết hàng (stock == 0)` hoặc `Còn hàng (stock > 0)`.
    2. Hệ thống lọc danh sách theo điều kiện chọn (có thể kết hợp từ khóa mã/tên) để Quản lý dễ xác định mặt hàng cần nhập bổ sung.

- **Luồng ngoại lệ (Exception Flows):**
  - **`EF-1` — Truy cập trái quyền / Không phải `MANAGER` (`BR-09`, `NFR-03`, tại mọi bước):**
    - Khách hàng (`CUSTOMER`) hoặc nhân viên (`STAFF`) cố truy cập màn hình Quản lý tồn kho, lịch sử phiếu nhập hoặc gửi trực tiếp request `POST` nhập hàng → máy chủ từ chối **`403 Forbidden`**, hiển thị thông báo không có quyền và không thay đổi dữ liệu. *(Nếu chưa đăng nhập → chuyển về trang đăng nhập `FR-01`.)*
  - **`EF-2` — Số lượng nhập `<= 0` hoặc không phải số nguyên (`BR-01`, tại Bước 6):**
    - `quantity` để trống, bằng `0`, âm, thập phân (vd. `2.5`) hoặc chứa ký tự chữ → máy chủ từ chối, giữ nguyên dữ liệu form và báo *"Số lượng nhập phải là số nguyên dương lớn hơn 0"*.
  - **`EF-3` — Không tìm thấy sản phẩm (tại Bước 3 hoặc Bước 6):**
    - `productId` trên URL hoặc form không tồn tại trong `Catalog` → báo lỗi `404` *"Không tìm thấy sản phẩm cần nhập hàng"*, không ghi nhận phiếu nhập.
  - **`EF-4` — Ghi chú quá dài (tại Bước 6):**
    - `note` dài hơn `255` ký tự → từ chối lưu, báo *"Ghi chú nhập hàng không được vượt quá 255 ký tự"*, giữ nguyên form để chỉnh sửa.
  - **`EF-5` — Cố gắng nhập thêm hàng vào sản phẩm `INACTIVE` hoặc đã hết hạn (`BR-PRD-07`, `BR-PRD-08`, tại Bước 6):**
    - **Nếu sản phẩm `INACTIVE` (`Ngừng kinh doanh`):** Từ chối nhập thêm hàng và thông báo *"Sản phẩm [Mã – Tên] đã ngừng kinh doanh. Vui lòng mở bán lại sản phẩm (đáp ứng điều kiện hạn sử dụng) trước khi nhập thêm hàng"*.
    - **Nếu sản phẩm có `expiryDate != null && expiryDate < today` (`UTC+7`, `Asia/Ho_Chi_Minh`):** Từ chối nhập thêm hàng vào mã hết hạn và thông báo *"Sản phẩm [Mã – Tên] đã hết hạn sử dụng ([dd/MM/yyyy]). Theo quy tắc A-05 & D4 (khóa bất biến hạn dùng trên mã đã có tồn/giao dịch), vui lòng chuyển Ngừng kinh doanh mã này và tạo mã sản phẩm mới cho lô hạn mới"*.

---

## 7. Ma trận truy vết & Kịch bản kiểm thử đề xuất (`TC-INV-*`, `TC-SAL-*`, `TC-VCH-*`)

Các kịch bản dưới đây là đầu vào bắt buộc cho bộ kiểm thử ở giai đoạn cài đặt/kiểm thử (Mục 10.2 & Mục 12.2):

### 7.1. Nhóm kiểm thử Tồn kho & Nhập hàng (`TC-INV-*`)

| Mã TC | Kịch bản kiểm thử | Yêu cầu / BR | UC / Luồng | Kết quả mong đợi |
| :--- | :--- | :--- | :--- | :--- |
| `TC-INV-01` | `MANAGER` xem danh sách tồn kho và lọc nhanh `Hết hàng (stock == 0)` | `FR-05` | `UC-INV-01` (`AF-1`, `AF-3`) | Hiển thị đúng số lượng tồn thực từ `UniqueInventory` và chỉ trả về mặt hàng `stock == 0` |
| `TC-INV-02` | `MANAGER` nhập thêm `50` đơn vị cho sản phẩm `ACTIVE` còn hạn (đang có tồn `10`), kèm ghi chú hợp lệ | `FR-06`, `BR-01` | `UC-INV-01` (Chính) | Tồn tăng lên `60`; lưu `StockReceipt` với `stockBefore = 10`, `stockAfter = 60`, đúng `performedBy`, `receivedAt` |
| `TC-INV-03` | `MANAGER` nhập số lượng `0`, `-5`, hoặc `2.5` | `FR-06`, `BR-01` | `UC-INV-01` (`EF-2`) | Từ chối, báo lỗi số nguyên dương; tồn kho không đổi, không tạo `StockReceipt` |
| `TC-INV-04` | `MANAGER` nhập hàng cho sản phẩm `INACTIVE` hoặc `Phân bón` đã quá hạn (`expiryDate < today`) | `FR-06`, `BR-PRD-07`, `BR-PRD-08` | `UC-INV-01` (`EF-5`) | Từ chối nhập hàng với thông báo rõ ràng hướng dẫn mở bán lại / tạo mã mới (`A-05`) |
| `TC-INV-05` | `MANAGER` nhập `note` dài `256` ký tự hoặc gửi `productId` không tồn tại | `FR-06` | `UC-INV-01` (`EF-3`, `EF-4`) | Từ chối (lỗi validation / `404`), dữ liệu không đổi |
| `TC-INV-06` | `STAFF` truy cập URL quản lý tồn kho / lịch sử phiếu nhập hoặc gửi `POST` nhập hàng | `FR-02`, `FR-06`, `BR-09`, `NFR-03` | `UC-INV-01` (`EF-1`) | Trả về `403 Forbidden`, tồn kho và `StockReceipt` không đổi |
| `TC-INV-07` | `MANAGER` mở Lịch sử phiếu nhập sau nhiều lần nhập và lọc theo mã sản phẩm | `FR-06` | `UC-INV-01` (`AF-2`) | Hiển thị đầy đủ phiếu nhập bất biến, đúng thứ tự mới nhất trước, khớp biến động kho |

### 7.2. Nhóm kiểm thử Giỏ hàng & Bán hàng (`TC-SAL-*`, `TC-CUS-01`–`03`)

| Mã TC | Kịch bản kiểm thử | Yêu cầu / BR | UC / Luồng | Kết quả mong đợi |
| :--- | :--- | :--- | :--- | :--- |
| `TC-SAL-01` | Luồng bán hàng chuẩn 9 bước (không voucher), thanh toán mô phỏng thành công | `FR-07`..`FR-11`, `BR-04`, `BR-07`, `BR-10` | `UC-SAL-01` (`AF-1`) | `BonsaiOrder` chuyển `OPEN → PAID → COMPLETED`; tồn giảm đúng số lượng; `Cart` trống; xem lại được ở `FR-12` |
| `TC-SAL-02` | Thêm/sửa số lượng giỏ hàng là `0`, `-1` hoặc `1.5`; thử thanh toán giỏ rỗng | `FR-07`, `BR-01` | `UC-SAL-01` (`EF-1`) | Từ chối, giữ nguyên số lượng cũ và báo lỗi số nguyên dương / giỏ rỗng |
| `TC-SAL-03` | Thêm sản phẩm `INACTIVE` vào giỏ; hoặc sản phẩm đang trong giỏ bị `MANAGER` chuyển `INACTIVE` trước khi bấm Xác nhận | `FR-07`, `FR-09`, `BR-02` | `UC-SAL-01` (`EF-2`) | Bị chặn ở cả lớp 2 và lớp 3; không tạo đơn `COMPLETED`; tồn kho không đổi |
| `TC-SAL-04` | Sản phẩm `Phân bón` / `Đất trồng` (có hạn) vừa quá hạn `expiryDate < today` (`UTC+7`, `Asia/Ho_Chi_Minh`) khi thêm giỏ hoặc xác nhận đơn | `FR-07`, `FR-09`, `BR-PRD-07`, `BR-PRD-08` | `UC-SAL-01` (`EF-3`) | Bị từ chối kèm thông báo đã hết hạn; tồn kho không đổi |
| `TC-SAL-05` | Chặn cứng thêm vượt tồn tại giỏ (`stock = 3`, thêm `5`); hoặc tồn bị giảm xuống `< 5` sau khi đã thêm vào giỏ | `FR-07`, `FR-09`, `FR-11`, `BR-05`, `BR-06`, `D10` | `UC-SAL-01` (`EF-5`) | Giỏ chặn cứng `5 > 3`; nếu tồn giảm giữa chừng thì checkout rollback **nguyên tử** cả đơn, giữ `Cart` |
| `TC-SAL-06` | Chọn giả lập **Thanh toán mô phỏng thất bại** trên giỏ hàng hợp lệ còn đủ tồn kho (`D9`, `D15`) | `FR-09`, `FR-11`, `BR-07`, `A-08`, `PAY-BR04` | `UC-SAL-01` (`EF-6`) | Lưu đơn trạng thái **`CANCELED`**, **`paymentStatus = FAILED`** kèm `cancelReason` (tồn kho ròng **`0` biến động**); giữ `Cart` |
| `TC-SAL-07` | Hai nhân viên (`staff1`, `staff2`) hoặc hai khách hàng (`customer1`, `customer2`) đồng thời mua/bán `1` đơn vị cuối; và Quản lý nhập kho đồng thời với người dùng chốt đơn (`D12`, `D17`) | `FR-06`, `FR-09`, `FR-11`, `BR-06` | `UC-SAL-01` (`EF-7`) | Đúng **`01`** giao dịch thành công; không âm tồn kho; `stockBefore`/`stockAfter` phiếu nhập chính xác |
| `TC-SAL-08` | Client giả mạo `total`/`unitPrice`; và `MANAGER` đổi giá sản phẩm khi hàng đã nằm trong `Cart` (`D10`) | `FR-08`, `FR-09`, `BR-03`, `BR-04` | `UC-SAL-01` (`EF-8`) | Bỏ qua tiền client gửi; khi đổi giá DB giữa chừng thì ném `PriceChangedException` (`409`), cập nhật giá mới vào giỏ bắt xác nhận lại |
| `TC-SAL-09` | Sau khi đơn `COMPLETED`, `MANAGER` đổi tên/giá và ngừng kinh doanh sản phẩm đó rồi tra cứu đơn cũ | `FR-10`, `BR-08`, Câu 7 & 11 M18 | `UC-SAL-01` (Bước 8) | Đơn cũ vẫn hiển thị đúng `productCode`, `productName`, `packagingSpec`, `unitPriceAtSale`, `lineTotal` tại lúc bán |
| `TC-SAL-10` | Thử chuyển trạng thái trái quy tắc (vd. `COMPLETED → CANCELED`, `OPEN → COMPLETED` bỏ qua `payOrder`) | `BR-10` | Kiểm thử service/domain | Hệ thống từ chối chuyển trạng thái không hợp lệ |
| `TC-CUS-01` | Khách đăng nhập, chọn A giá 50.000 đ (tồn 3), thêm A hai lần mỗi lần 1, thêm B rồi xóa B. Sửa A thành 3, sau đó thử 4. Không có ưu đãi. | `FR-03`, `FR-07`, `FR-08`, `A-10` | `UC-PRD-02`, `UC-SAL-01` | A gộp thành một dòng. Tạm tính sau khi xóa B là 100.000 đ, sau khi sửa là 150.000 đ. Lần sửa vượt tồn bị từ chối, giỏ vẫn có 3 A và kho vẫn còn 3. |
| `TC-CUS-02` | Khách tự mua 2 sản phẩm cùng mã, tồn 3, áp voucher hợp lệ, chọn thanh toán mô phỏng thành công (vd. `BANK_TRANSFER_QR`). Tải lại trang chi tiết. | `FR-09`..`FR-12`, `EX-05`, `A-07`, `D15` | `UC-SAL-01`, `UC-ORD-01` | Một đơn `COMPLETED` (`paymentStatus = PAID`) gắn ID của khách, lưu đúng khoản giảm & bản chụp thanh toán. Tồn còn 1, giỏ và mã được xóa. Tải lại không tạo đơn mới. |
| `TC-CUS-03` | Khách chọn giả lập thất bại trên giỏ hợp lệ rồi thử lại với kết quả thành công | `FR-09`..`FR-11`, `BR-07`, `BR-10`, `PAY-BR04` | `UC-SAL-01` | Lưu đơn `CANCELED` (`paymentStatus = FAILED`) kèm lý do, giữ giỏ, tồn ròng không đổi. Lần thử lại tạo đơn `COMPLETED` có mã khác. Chỉ lần sau trừ kho. |

Chạy `TC-SAL-07` với cả hai kịch bản: cặp `STAFF` (`staff1`, `staff2`) và cặp `CUSTOMER` (`customer1`, `customer2`) cùng xác nhận đơn vị cuối. Chỉ một đơn được hoàn tất, bên còn lại nhận lỗi thiếu tồn, giữ giỏ và không phát sinh đơn.

### 7.3. Nhóm kiểm thử Voucher & Decorator Pattern (`TC-VCH-*`)

| Mã TC | Kịch bản kiểm thử | Yêu cầu / BR | UC / Luồng | Kết quả mong đợi |
| :--- | :--- | :--- | :--- | :--- |
| `TC-VCH-01` | Áp voucher `PERCENTAGE` `BONSAI10` (`10%`, `min = 200k`, `max = 50k`) cho giỏ `220.000 VND` (nhập `"  bonsai10  "`) | `EX-05`, `EX05-BR02`..`EX05-BR05` | `UC-SAL-01` (Chính) | Chuẩn hóa thành `BONSAI10`, giảm `22.000`, thanh toán `198.000 VND` |
| `TC-VCH-02` | Làm tròn xuống số lẻ `PERCENTAGE` (`205.555 × 10%`) và chạm trần `maxDiscountAmount` (`700.000 × 10%`, trần `50.000`) | `EX05-BR02`, `EX05-BR05` | Unit test Decorator | `205.555 → giảm 20.555`, còn `185.000`; `700.000 → giảm 50.000`, còn `650.000` |
| `TC-VCH-03` | Áp voucher `FIXED_AMOUNT` (`GIAM30K`, `min = 150k`) cho giỏ `180.000 VND` | `EX05-BR02`, `EX05-BR05` | `UC-SAL-01` (`AF-2`) | Giảm `30.000`, thanh toán `150.000 VND` |
| `TC-VCH-04` | Xếp chồng `BONSAI10` (`10%`, trần `50k`) + `OrderThresholdPolicy` (`>= 500k` giảm `20k`) trên giỏ `600.000 VND` | `EX05-BR01`, `EX05-BR05` | `UC-SAL-01` (`AF-3`) | Voucher `-50.000`, ưu đãi ngưỡng `-20.000`, tổng giảm `70.000`, `payableTotal = 530.000`; lưu `02` `ChargeLine` âm |
| `TC-VCH-05` | Áp voucher `TANG100K` (`FIXED_AMOUNT 100k`, `min = 0`) cho giỏ `60.000 VND` *(kèm `OrderThresholdPolicy`)* | `EX05-BR05`, `EX05-BR08`, `D8` | `UC-SAL-01` (`AF-2`) | Giảm tối đa `60.000`, `payableTotal = 0 VND`; **bỏ qua không tạo `ChargeLine` `0 VND`** |
| `TC-VCH-06` | Thử áp mã không tồn tại / đang tắt (`active = false`) / chưa đến hạn / hết hạn / giỏ `< minOrderAmount` | `EX05-BR04`, `EX05-BR06` | `UC-SAL-01` (`EF-4`) | Hiển thị lý do cụ thể từng trường hợp; **chặn hoàn tất** cho đến khi gỡ/thay mã |
| `TC-VCH-07` | Thử áp 02 mã voucher cùng lúc | `EX05-BR01`, `EX05-BR06` | `UC-SAL-01` (`EF-4`) | Từ chối cộng dồn 2 mã, thông báo chỉ được tối đa `01` mã voucher/đơn |
| `TC-VCH-08` | Đang áp `BONSAI10` hợp lệ (giỏ `220k`), giảm số lượng khiến `subtotal` tụt còn `160k` | `EX05-BR06` | `UC-SAL-01` (`AF-5`, `EF-4`) | Đánh giá lại phía máy chủ, báo mất điều kiện tối thiểu và chặn hoàn tất thanh toán |
| `TC-VCH-09` | Hoàn tất đơn với `BONSAI10`, sau đó `MANAGER` sửa tỷ lệ giảm thành `25%`, tắt `active = false`, hoặc cập nhật `OrderThresholdPolicy` tại `POST /vouchers/threshold` | `EX05-BR07`, `D8` | `UC-SAL-01` (Bước 8) | Đơn mới áp chính sách mới ngay không cần restart; đơn cũ giữ nguyên `10%`, `-22.000 VND`, `payableTotal = 198.000 VND` |
| `TC-VCH-10` | `MANAGER` CRUD voucher (trùng mã, sửa `code`, `PERCENTAGE = 100%`, `validTo <= validFrom`); `STAFF` gọi `/vouchers/**` | `EX05-BR02`, `EX05-BR03`, `BR-09`, `D8` | `EX-05.A` | Từ chối dữ liệu lỗi; `STAFF` nhận `403 Forbidden` |
| `TC-VCH-11` | Áp voucher hợp lệ rồi chọn **Thanh toán mô phỏng thất bại** | `EX05-BR08`, `BR-07`, `D9` | `UC-SAL-01` (`EF-6`) | Tồn kho ròng không đổi; lưu đơn `CANCELED` (`paymentStatus = FAILED`) kèm `appliedVoucherSnapshot` & `cancelReason` |

### 7.4. Nhóm kiểm thử 05 Phương thức thanh toán mô phỏng tách kênh & Strategy Pattern (`TC-PAY-*`, `D15`, `D17`)

| Mã TC | Kịch bản kiểm thử | Yêu cầu / BR | UC / Luồng | Kết quả mong đợi |
| :--- | :--- | :--- | :--- | :--- |
| `TC-PAY-01` | `CUSTOMER` thanh toán **`COD`** với tên, SĐT `0901234567`, địa chỉ hợp lệ | `FR-09`..`FR-11`, `PAY-BR01`, `PAY-BR02`, `PAY-BR05` | `UC-SAL-01` (`AF-6`) | Đơn `COMPLETED`, `paymentMethodType = COD`, `paymentStatus = PENDING_COD`, `paymentReference` dạng `GUID`, lưu bản chụp giao nhận, trừ tồn 1 lần |
| `TC-PAY-02` | `CUSTOMER` thanh toán **`COD`** thiếu địa chỉ hoặc SĐT sai định dạng | `PAY-BR02`, `PAY-BR04` | `UC-SAL-01` (`EF-10`) | Ném `InvalidPaymentException` (`400`), `0` đơn lưu, `0` trừ tồn, giữ `Cart` và giữ trường hợp lệ |
| `TC-PAY-03` | `STAFF` hoặc `CUSTOMER` thanh toán **`CREDIT_CARD`** với số thẻ 16 số hợp lệ (Luhn), tên chủ thẻ hợp lệ, còn hạn `MM/YY`, CVV 3 số | `PAY-BR02`, `PAY-BR03`, `PAY-BR05`, `NFR-02` | `UC-SAL-01` (`AF-7`) | Đơn `COMPLETED`, `paymentStatus = PAID`, `paymentReference` dạng `GUID`, **chỉ lưu `**** **** **** XXXX`** (không lưu full số thẻ và CVV trong DB/log) |
| `TC-PAY-04` | `STAFF` hoặc `CUSTOMER` thanh toán **`CREDIT_CARD`** sai checksum Luhn, tên chủ thẻ trống/1 ký tự, thẻ hết hạn hoặc CVV sai | `PAY-BR02`, `PAY-BR04` | `UC-SAL-01` (`EF-10`) | Ném `InvalidPaymentException` (`400`), `0` đơn lưu, `0` trừ tồn, giữ `Cart` |
| `TC-PAY-05` | `STAFF` hoặc `CUSTOMER` thanh toán **`BANK_TRANSFER_QR`** — thử gửi chưa tích xác nhận hoặc sai mã `qrTransferReference`; sau đó xác nhận đúng mã phiên | `PAY-BR02`, `PAY-BR04`, `PAY-BR05` | `UC-SAL-01` (`AF-8`, `EF-10`) | Chưa xác nhận / sai mã → `InvalidPaymentException` (`400`); hợp lệ → `COMPLETED`, `paymentStatus = PAID`, `paymentReference` dạng `GUID`, làm mới mã phiên |
| `TC-PAY-06` | `CUSTOMER` thanh toán **`PAY_LATER`** đơn `300.000 VND` kỳ hạn `30` ngày; thử lại đơn `5.100.000 VND` (vượt hạn mức `5.000.000 VND`) | `PAY-BR02`, `PAY-BR04`, `PAY-BR05` | `UC-SAL-01` (`AF-9`, `EF-10`) | Đơn `300k` → `COMPLETED`, `paymentStatus = DEFERRED`, `paymentDueDate = today + 30`; đơn `5.1M` → `InvalidPaymentException` (`400`), `0` trừ tồn |
| `TC-PAY-07` | `STAFF` hoặc `CUSTOMER` chọn giả lập **Thất bại** (`simulateSuccess == false`) với dữ liệu và kênh hợp lệ | `BR-07`, `PAY-BR04`, `D9` | `UC-SAL-01` (`EF-6`) | Lưu đơn `CANCELED`, `paymentStatus = FAILED` kèm `cancelReason` tương ứng, tồn kho ròng `= 0`, giữ `Cart` |
| `TC-PAY-08` | **`MANAGER` thuần** gửi request tới `/cart/**` hoặc `POST /sales/checkout`; `STAFF` và `MANAGER + STAFF` thực hiện bán tại quầy | `BR-09`, `PAY-BR01`, `D17` | `UC-SAL-01` (`EF-9`) | **`MANAGER` thuần nhận `403 Forbidden`** (không tạo giỏ/đơn hay trừ kho); `STAFF` và `MANAGER + STAFF` được phép bán tại quầy |
| `TC-PAY-09` | `STAFF` thanh toán **`CASH`** đơn `300.000 VND` với `cashReceived = 500.000 VND`; thử lại với `cashReceived = 200.000 VND` (hoặc trống) | `PAY-BR01`, `PAY-BR02`, `PAY-BR04`, `PAY-BR05`, `D17` | `UC-SAL-01` (`AF-10`, `EF-10`) | `500k` → `COMPLETED`, `paymentStatus = PAID`, `paymentReference` dạng `GUID`, lưu `cashReceived = 500.000` và `changeAmount = 200.000` (tính trên máy chủ); `200k`/trống → `InvalidPaymentException` (`400`), `0` đơn, `0` trừ tồn |
| `TC-PAY-10` | `STAFF` (hoặc `MANAGER + STAFF`) gửi `COD`/`PAY_LATER`; `CUSTOMER` gửi `CASH` tới `POST /sales/checkout` | `PAY-BR01`, `PAY-BR04`, `D17` | `UC-SAL-01` (`EF-10`) | 100% ném **`InvalidPaymentException` (`400`)**, `0` đơn lưu, `0` trừ tồn, giữ `Cart` |

---

## 8. Đầu mối bàn giao & Bảng kiểm tra Tiêu chí chấp nhận (`T02`)

### 8.1. Ghi chú bàn giao cho các Task tiếp theo

- **Cho `T03` (Vương — Tài khoản, Phân quyền, Tra cứu Đơn & NFR):**
  - Đưa đầy đủ nhóm quyền đã chốt theo `D17` vào bảng **`BR-09`**: `FR-05` (xem tồn kho đầy đủ cho `MANAGER`, chỉ đọc cạnh sản phẩm cho `STAFF` và `CUSTOMER`), `FR-06` & lịch sử `StockReceipt` (`MANAGER` only), `EX-05.A` CRUD voucher (`MANAGER` only), `FR-07`..`FR-11` & `EX-05.B` áp voucher (**`STAFF`, `MANAGER + STAFF` và `CUSTOMER`**; chỉ `MANAGER` thuần nhận `403`).
  - Màn hình tra cứu đơn (`FR-12`) đọc các trường bất biến của `BonsaiOrder`: `OrderItemSnapshot`, `subtotalAmount`, `appliedVoucherCode`, `appliedVoucherSnapshot`, `totalDiscountAmount`, `appliedDiscountsSummary`, `payableTotal`, `ChargeLine`s âm, `OrderStatus`, **`paymentMethodType`**, **`paymentStatus`**, **`paymentReference`**, **`paymentDetailsSnapshot`** *(kèm `cashReceived`/`changeAmount` cho `CASH`)* và **`paymentDueDate`**.
  - Xác nhận **`NFR-02`** (không lưu full số thẻ/CVV), **`NFR-04`** (nhất quán đơn hàng – thanh toán – tồn kho), **`NFR-05`** (Strategy Pattern + Decorator Pattern) và **`A-07`** (`STAFF` thuần và `CUSTOMER` chỉ xem đơn mình lập; `MANAGER` và `MANAGER + STAFF` xem toàn cửa hàng chỉ đọc).
- **Kết quả chốt qua phiên phỏng vấn khách hàng (`/grill-me`, `D15`, `D16`, `D17` — 20–21/12/2026):**
  - **`OrderThresholdPolicy` (`D8`):** Đã chốt lưu 1 dòng trong CSDL (`OrderThresholdPolicyRepository`, quản lý trực tiếp trên `/vouchers` qua `VoucherController`/`VoucherService`), seed mặc định `enabled = true`, `500.000 đ` giảm `20.000 đ`.
  - **Đơn `CANCELED` (`D9`):** Đã chốt gọi `orderManagement.cancelOrder` **trong cùng transaction** khi thanh toán mô phỏng thất bại (tồn ròng `= 0`, tuyệt đối không dùng `REQUIRES_NEW`).
  - **Kiến trúc tinh gọn (`D12`, `D15`, `D17`):** Gộp `POST /sales/checkout` vào **`CartController`** (`@SessionAttributes({"cart", "appliedVoucherCode", "qrTransferReference"})`, cho `STAFF`/`MANAGER + STAFF`/`CUSTOMER`, bỏ `SalesController`); tách cụm **Strategy Pattern (`service.payment`)** cho **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (bổ sung `CashPaymentStrategy` với `cashReceived`/`changeAmount`); khóa `PESSIMISTIC_WRITE` cho cả `SalesService.checkout` lẫn `InventoryService.restock`.
  - **Nhập hàng `INACTIVE`/hết hạn (`D3`, `D4`, `D5`):** Khóa nhập hàng khi `INACTIVE` hoặc `expiryDate != null && expiryDate < today` (`SOIL` với `expiryDate == null` vẫn nhập được).
  - **Mã chứng từ & PRG (`D11`):** Bổ sung `orderCode` (`GUID`), `receiptNumber` (`GUID`), chuyển hướng `302 → GET /orders/{orderId}` sau checkout thành công.

### 8.2. Bảng kiểm tra Tiêu chí chấp nhận (`T02` — theo `ke_hoach_giai_doan_dau.md`)

| STT | Tiêu chí chấp nhận trong Kế hoạch `T02` | Vị trí đáp ứng trong tài liệu | Trạng thái |
| :---: | :--- | :--- | :---: |
| 1 | Bao phủ đầy đủ `FR-05` → `FR-11`, `EX-05` và các quy tắc `BR-01` → `BR-08`, `BR-10` *(kèm tham chiếu `BR-09`, `BR-PRD-01..08`)* | Mục 2, Mục 3.1 – 3.8, Mục 4.1 – 4.4 *(kèm bảng đối chiếu `T00` vs Kế hoạch vs `T02` và ví dụ tính cụ thể)* | Đạt |
| 2 | Định nghĩa rõ các trạng thái đơn hàng tối thiểu (`OPEN`, `PAID`, `COMPLETED`, `CANCELED`), điều kiện chuyển trạng thái hợp lệ, chuyển trạng thái bị cấm và quy tắc hợp lệ/kết hợp của voucher khuyến mãi | Mục 4.2 (`EX05-BR01`..`EX05-BR08`), Mục 5.1 (luồng 9 bước) và Mục 5.2 (bảng `BR-10` ánh xạ Salespoint 11.0.0) | Đạt |
| 3 | Có đủ 02 bảng đặc tả Use Case chi tiết (`UC-SAL-01`, `UC-INV-01`); trong UC Bán hàng có đầy đủ luồng 9 bước và đầy đủ tình huống lỗi *(số lượng `<= 0`, sản phẩm ngừng kinh doanh, hết hạn, voucher hết hạn/không hợp lệ, tồn kho không đủ, thanh toán thất bại không trừ kho, tranh chấp đồng thời, giả mạo tổng tiền, trái quyền)* | Mục 6.1 (`UC-SAL-01`: `AF-1`..`AF-5`, `EF-1`..`EF-9`), Mục 6.2 (`UC-INV-01`: `AF-1`..`AF-3`, `EF-1`..`EF-5`) và Mục 7 (`TC-INV-*`, `TC-SAL-*`, `TC-VCH-*`) | Đạt |
