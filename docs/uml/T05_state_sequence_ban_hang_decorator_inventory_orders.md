# [T05] Thiết kế Luồng Bán hàng áp Voucher, Trạng thái Đơn hàng, Decorator Pattern & Salespoint `Inventory`/`Orders`

## 1. Thông tin tài liệu, Phạm vi & Tính nhất quán với `T02`

### 1.1. Thông tin chung

| Hạng mục | Chi tiết |
| :--- | :--- |
| **Mã nhiệm vụ** | `T05` |
| **Tên nhiệm vụ** | Thiết kế luồng Mua hàng, Trạng thái Đơn hàng, Decorator Pattern, Strategy Pattern & định hướng Salespoint `Inventory`/`Orders` |
| **Giai đoạn** | Giai đoạn 2 — Mô hình phân tích & Thiết kế UML *(Bước 3–4, Mục 8.3, 8.4 & Mục 9)* |
| **Đề tài** | Đề tài 25 — Quản lý cửa hàng sản phẩm chăm sóc cây cảnh (`OOSD-BonsaiCare`) |
| **Phụ trách** | Hùng |
| **Task phụ thuộc đầu vào** | [`T02` Yêu cầu, BR & UC Kho – Bán hàng – Voucher](../requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md); tham chiếu thuộc tính sản phẩm/hạn sử dụng từ [`T01`](../requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md) |
| **Sản phẩm đầu ra** | **04 sơ đồ PlantUML** (100% tiếng Anh, chuẩn UML 2.5): **State Diagram** Đơn hàng, **Sequence Diagram** Mua hàng áp Voucher & Thanh toán Strategy (`UC-SAL-01`), **Class Diagram** Decorator Pattern, **Class Diagram** Strategy Pattern thanh toán mô phỏng (`t05_04`); đặc tả đủ 04 mục cho cả **Decorator Pattern** lẫn **Strategy Pattern** (Mục 8.4); bảng phân định ranh giới **Salespoint `Inventory` & `Orders`** |
| **Ngày lập** | 21/12/2026 |
| **Phiên bản** | 1.4 — Đồng bộ `D17`: khôi phục `STAFF` (`MANAGER + STAFF`) bán tại quầy cùng `CUSTOMER` tự mua; bổ sung `CashPaymentStrategy` (`cashReceived`/`changeAmount`) thành **05 phương thức thanh toán mô phỏng tách chặt theo kênh** trong Strategy Pattern (`t05_02`, `t05_04`). |
| **Tài liệu tham chiếu** | - [Đề án quản lý bán hàng Salespoint](../project/do_an_quan_ly_ban_hang_salespoint.md) *(Mục 8.3, 8.4, 9, 18)*<br>- [Kế hoạch giai đoạn đầu](../project/ke_hoach_giai_doan_dau.md) *(Chi tiết `T05`, phụ thuộc `T07`, `T08`)*<br>- [T02 Phân tích Tồn kho – Bán hàng – Voucher](../requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md)<br>- [T01 Phân tích Sản phẩm – Danh mục](../requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md)<br>- Kiểm chứng bytecode trực tiếp từ `salespoint-framework-11.0.0.jar` |

### 1.2. Quy ước đồng bộ với `T01`, `T02` và `T07`

- **Ngôn ngữ sơ đồ:** Toàn bộ 04 sơ đồ PlantUML sử dụng **100% tiếng Anh** (không ký tự tiếng Việt có dấu, không khối `note` trong mã PlantUML); mọi giải thích nghiệp vụ, quyết định thiết kế và ràng buộc được trình bày bằng **tiếng Việt** ngay bên ngoài khối sơ đồ.
- **Nhất quán mã yêu cầu & quy tắc:** Bám sát hệ mã chuẩn **`BR-01`..`BR-10`**, **`BR-PRD-01`..`BR-PRD-08`**, **`EX05-BR01`..`EX05-BR08`**, **`PAY-BR01`..`PAY-BR06`**, **`A-04`..`A-10`**, và Use Case **`UC-SAL-01`** đã chốt tại `T02`.
- **Phân quyền mua/bán (`BR-09`, `D14`, `D15`, `D17`).** **`SalesStaff` (`STAFF`, gồm `MANAGER + STAFF`)** và **`Customer` (`CUSTOMER`)** cùng thực hiện lập giỏ hàng, áp voucher và thanh toán trong `UC-SAL-01` (với **05 phương thức thanh toán tách chặt theo kênh**). Chỉ **`MANAGER` thuần** bị chặn `403` tại `/cart/**` và `POST /sales/checkout`.
- **Quy ước tiền tệ (`A-04`):** Các lớp tính toán thuộc cụm Decorator dùng số nguyên đồng `VND` (`long`, không dùng `float`/`double`) để triệt tiêu sai số làm tròn khi áp `floor(subtotal * rate / 100)`. Khi ghi xuống `BonsaiOrder` (`Order`), mỗi khoản giảm thực tế được chuyển đổi sang `Money.of(amount, "VND").negate()` (`javax.money.MonetaryAmount`) để tạo `ChargeLine` âm của Salespoint 11.0.0.

### 1.3. Chốt 02 quyết định kỹ thuật (đã xác nhận qua `/grill-me` ngày 20/12/2026)

1. **Xử lý khi thanh toán thất bại vs lỗi dữ liệu / `OrderCompletionFailure` (`D9`):**
   - Toàn bộ `SalesService.checkout` vẫn nằm trong **một `@Transactional(rollbackFor = OrderCompletionFailure.class)`**.
   - **Lỗi validate / đổi giá (`PriceChangedException`) / thiếu tồn kho (`OrderCompletionFailure`):** transaction rollback nguyên tử (`0` đơn lưu, `0` trừ kho, giữ nguyên `Cart`).
   - **Thanh toán mô phỏng thất bại (`simulateSuccess == false`):** sau khi đã khóa và kiểm tra đủ tồn kho, lưu `BonsaiOrder` (`OPEN`, gắn `orderCode` và `cancelReason`) rồi gọi **`orderManagement.cancelOrder(savedOrder, reason)` ngay trong cùng transaction** *(đã xác minh mã nguồn `salespoint-framework-11.0.0-sources.jar`: `Order.java:478–483` phát `OrderCompleted` (`-qty`) rồi phát ngay `OrderCanceled` (`+qty`) → **biến động tồn kho ròng `= 0`**)*. Tuyệt đối **không** dùng `Propagation.REQUIRES_NEW` vì giao dịch ngoài đang giữ khóa `PESSIMISTIC_WRITE` trên `UniqueInventoryItem` (sẽ gây *self-deadlock*). Giao dịch **commit đơn `CANCELED`**, giữ nguyên `Cart` và báo rõ lý do.
2. **Chiến lược chống bán vượt đồng thời (`BR-06`, `D12`) & cấu hình `OrderThresholdPolicy` (`D8`):**
   - **Khóa tồn kho đồng thời:** Áp dụng khóa ghi bi quan (`LockModeType.PESSIMISTIC_WRITE`) trên các bản ghi `UniqueInventoryItem` trong **cả `SalesService.checkout`** (sắp xếp theo **`productId` tăng dần** chống deadlock) **lẫn `InventoryService.restock`** (chống race nhập – xuất kho).
   - **Cấu hình `OrderThresholdPolicy` (`D8`):** Chuyển từ `application.yaml` sang **bảng đơn 1 dòng trong CSDL (`OrderThresholdPolicy` + `OrderThresholdPolicyRepository`)**, quản trị trực tiếp trên `/vouchers` (`VoucherController`/`VoucherService`), seed mặc định `enabled = true`, `minOrderAmount = 500.000 VND`, `discountAmount = 20.000 VND`. `PricingPipelineFactory` đọc trực tiếp từ repository để có hiệu lực ngay không cần khởi động lại ứng dụng.

---

## 2. Sơ đồ 1 — Sơ đồ trạng thái Đơn hàng (State Machine Diagram, `BR-10`)

Sơ đồ tuân thủ chuẩn UML 2.5 (`event [guard] / action`), ánh xạ chính xác sang 04 giá trị của enum **`org.salespointframework.order.OrderStatus`** trong Salespoint 11.0.0: `OPEN`, `PAID`, `COMPLETED`, `CANCELED`.

<a id="t05-01"></a>

![Vòng đời đơn hàng](images/t05_01.png)

[Xem PNG gốc](images/t05_01.png) · [Phóng to bản SVG](images/t05_01.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title BonsaiCare Order State Machine (Salespoint 11.0.0 OrderStatus)

hide empty description

state OPEN
state PAID
state COMPLETED
state CANCELED

OPEN : do / awaitSimulatedPayment
PAID : do / verifyAndUpdateInventory
COMPLETED : entry / lockImmutableRecord
CANCELED : entry / persistCanceledZeroNetStockKeepCart

[*] --> OPEN : confirmCheckout (cartValid && priceUnchanged && voucherValid && paymentInputValid) / createBonsaiOrder, saveOrder
OPEN --> PAID : payOrder (paymentStrategySucceeded) / markSalespointPaid, storePaymentStatus
OPEN --> CANCELED : cancelOrder (simulateSuccess == false) / markPaymentFailed, OrderCompleted-then-OrderCanceled, commitCanceled, keepCart
PAID --> COMPLETED : completeOrder (allItemsHaveSufficientStock) / verifyAndUpdateStock, setCompletedAt, clearCart
OPEN --> [*] : rollbackTx (validationOrPriceOrPaymentInputError) / abortWithoutPersistingOrder, keepCart
PAID --> [*] : rollbackTx (OrderCompletionFailure) / abortWithoutPersistingOrder, keepCart
COMPLETED --> [*]
CANCELED --> [*]

@enduml
```

</details>

### 2.1. Diễn giải trạng thái, điều kiện chuyển đổi & ánh xạ Salespoint 11.0.0

| Chuyển trạng thái | Sự kiện / API Salespoint 11.0.0 | Guard Condition | Hành động & Tác động tồn kho |
| :--- | :--- | :--- | :--- |
| `[*]` → **`OPEN`** | `orderManagement.save(order)` | `Cart` không rỗng, số lượng `> 0` (`BR-01`), sản phẩm `ACTIVE` (`BR-02`), giá không đổi (`D10`), còn hạn `UTC+7` (`BR-PRD-08`), voucher hợp lệ (`EX05-BR04`), dữ liệu thanh toán hợp lệ (`PAY-BR02`). | Tạo `BonsaiOrder` (`orderCode`, `BonsaiPaymentMethod`), gắn `OrderLine`s, `OrderItemSnapshot`s, `ChargeLine`s âm (bỏ dòng `0 đ`), `appliedVoucherSnapshot` và bản chụp thanh toán an toàn (không lưu full số thẻ/CVV). |
| **`OPEN`** → **`PAID`** | `orderManagement.payOrder(order)` *(trả `boolean`)* | Chiến lược thanh toán mô phỏng trả thành công (`simulateSuccess == true`, `A-08`, `D15`, `D17`). | Đánh dấu `OrderStatus.PAID` (bước trung gian bắt buộc của Salespoint trước `Order.complete()`), ghi nhận `BonsaiOrder.paymentStatus` (`PAID` cho Tiền mặt/Thẻ/QR, `PENDING_COD` cho COD, `DEFERRED` cho Trả sau). |
| **`PAID`** → **`COMPLETED`** | `orderManagement.completeOrder(order)` → `OrderCompleted` → `InventoryManagement.verifyAndUpdate(order)` | Toàn bộ dòng hàng đủ tồn dưới khóa `PESSIMISTIC_WRITE` (`BR-05`, `BR-06`). | **Trừ tồn kho chính thức** (`decreaseQuantity`), gán `completedAt`, làm trống `Cart` & `appliedVoucherCode`, làm mới `qrTransferReference`, commit & PRG redirect `302 → /orders/{orderId}`. |
| **`OPEN`** → **`CANCELED`** | `orderManagement.cancelOrder(savedOrder, reason)` **trong cùng transaction** (`D9`) | **Dữ liệu thanh toán hợp lệ nhưng giả lập thất bại (`simulateSuccess == false`)** sau khi đã khóa & kiểm tra đủ tồn kho. | `Order.java:478–483` phát `OrderCompleted` (`-qty`) rồi `OrderCanceled` (`+qty`) → **tồn ròng `= 0`**. Commit đơn **`CANCELED`** (`paymentStatus = FAILED`) kèm `cancelReason`; giữ nguyên `Cart`. |
| **`OPEN`/`PAID`** → **`[*]`** *(rollback)* | Spring `@Transactional(rollbackFor = OrderCompletionFailure.class)` | Lỗi validate, đổi giá (`PriceChangedException`), voucher lỗi, lỗi dữ liệu thanh toán (`InvalidPaymentException` `400`), hoặc `OrderCompletionFailure`. | Rollback sạch (**`0` đơn lưu, `0` trừ tồn**); giữ nguyên `Cart`. |

> **Các chuyển trạng thái bị cấm (khớp `T02` Mục 5.2.C):** `OPEN → COMPLETED` (bỏ qua `payOrder`), `COMPLETED → OPEN/PAID/CANCELED` (không bao gồm `EX-06`), `CANCELED → OPEN/PAID/COMPLETED` (phải lập giao dịch mới từ `Cart`). `Cart` là giỏ tạm theo phiên, **chưa phải là `Order`** nên không nằm trong `OrderStatus`.

---

## 3. Sơ đồ 2 — Sequence Diagram Luồng Mua hàng áp Voucher & Thanh toán Strategy (`UC-SAL-01`, BẮT BUỘC Mục 8.3)

Sơ đồ mô tả đầy đủ luồng checkout phía máy chủ từ **nhân viên bán hàng (`STAFF`/`MANAGER + STAFF`) hoặc khách hàng (`CUSTOMER`)** đến **`CartController`** *(gộp `POST /sales/checkout`, dùng `@SessionAttributes({"cart", "appliedVoucherCode", "qrTransferReference"})`, bỏ `SalesController` — `D12`, `D17`)*, `SalesService`, `VoucherService`, cụm **Decorator Pattern** (`PricingPipelineFactory`, `OrderThresholdPolicyRepository`, `PriceCalculator`), cụm **Strategy Pattern** (`PaymentProcessor`, `PaymentStrategy`), `BonsaiCatalog`, `UniqueInventory`, `OrderManagement`, `InventoryManagement` và `BusinessTime` (`UTC+7`, `Asia/Ho_Chi_Minh`).

<a id="t05-02"></a>

![Bán tại quầy hoặc khách hàng mua hàng có áp dụng voucher và chọn phương thức thanh toán mô phỏng](images/t05_02.png)

[Xem PNG gốc](images/t05_02.png) · [Phóng to bản SVG](images/t05_02.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title Sales Checkout with Voucher and Payment Strategy (UC-SAL-01)

actor "Sales Staff or Customer" as Buyer
participant ":CartController" as CC
participant ":SalesService" as SS
participant ":BusinessTime" as BT
participant ":BonsaiCatalog" as BC
participant ":VoucherService" as VS
participant ":PricingPipelineFactory" as PPF
participant ":OrderThresholdPolicyRepository" as TPR
participant ":PriceCalculator" as PC
participant ":PaymentProcessor" as PProc
participant ":PaymentStrategy" as PStrat
participant ":UniqueInventory" as UI
participant ":OrderManagement" as OM
participant ":InventoryManagement" as IM

Buyer -> CC : POST /sales/checkout (paymentRequest, CSRF token)
activate CC
CC -> CC : Read session cart, voucher, qrTransferReference and authenticated STAFF or CUSTOMER
CC -> SS : checkout(cart, appliedVoucherCode, paymentRequest, currentUser)
activate SS

SS -> BT : getTime()
activate BT
BT --> SS : now (UTC+7 Asia/Ho_Chi_Minh)
deactivate BT

SS -> SS : verifyCartNotEmpty(cart)
loop for each CartItem in cart
    SS -> BC : findById(item.productId)
    activate BC
    BC --> SS : bonsaiProduct
    deactivate BC
    SS -> SS : validateItem(qty > 0, ACTIVE, notExpired(now), price > 0, priceUnchanged)
end

alt price changed while in cart
    SS --> CC : throw PriceChangedException
    CC --> Buyer : 409 cart updated with new prices (re-confirm required)
else invalid item or INACTIVE or expired
    SS --> CC : throw ProductNotSellableException
    CC --> Buyer : 400 error message (cart retained, zero stock change)
else all cart items valid
    SS -> SS : computeServerSubtotal(cart, catalogPrices)
    opt appliedVoucherCode is not blank
        SS -> VS : validateAndGet(appliedVoucherCode, subtotal, now)
        activate VS
        VS --> SS : voucherOrError
        deactivate VS
    end

    alt voucher invalid or disabled or expired or below minOrderAmount
        SS --> CC : throw InvalidVoucherException
        CC --> Buyer : 400 voucher error reason (cart retained, zero stock change)
    else no voucher or voucher valid
        SS -> PPF : buildCalculator(voucher)
        activate PPF
        PPF -> TPR : findTopByOrderByIdAsc()
        activate TPR
        TPR --> PPF : Optional<OrderThresholdPolicy>
        deactivate TPR
        PPF --> SS : calculator (Decorator chain)
        deactivate PPF

        SS -> PC : calculate(pricingContext)
        activate PC
        PC -> PC : delegate(Base -> VoucherDecorator -> ThresholdDecorator)
        PC --> SS : priceBreakdown (skip zero-VND discounts)
        deactivate PC

        SS -> PProc : validate(paymentRequest, payableTotal, currentUser, now)
        activate PProc
        PProc -> PProc : verifyChannelAllowed(paymentRequest.methodType, currentUser)
        PProc -> PStrat : validate(paymentRequest, payableTotal, now)
        activate PStrat
        PStrat --> PProc : valid or throw InvalidPaymentException
        deactivate PStrat
        PProc --> SS : paymentInputValidated or error
        deactivate PProc

        alt invalid payment input or disallowed channel or over limit
            SS --> CC : throw InvalidPaymentException
            CC --> Buyer : 400 payment form error (no lock, zero order, cart retained)
        else payment input valid
            loop for each CartItem sorted by productId
                SS -> SS : acquirePessimisticLock(bonsaiProduct)
                SS -> UI : findByProduct(bonsaiProduct)
                activate UI
                UI --> SS : inventoryItem
                deactivate UI
                SS -> SS : checkHasSufficientQuantity(inventoryItem, item.quantity)
            end

            alt insufficient stock for any item
                SS --> CC : throw InsufficientStockException
                CC --> Buyer : 409 stock shortage details (tx rolled back, cart retained)
            else all items have sufficient stock
                SS -> PProc : process(paymentRequest, payableTotal, orderCode, now)
                activate PProc
                PProc -> PStrat : execute(paymentRequest, payableTotal, orderCode, now)
                activate PStrat
                PStrat --> PProc : paymentResult (maskedSummary, status, ref, dueDate)
                deactivate PStrat
                PProc --> SS : paymentResult
                deactivate PProc

                SS -> SS : buildBonsaiOrder(orderCode, cart, priceBreakdown, paymentResult, currentUser)
                SS -> OM : save(order)
                activate OM
                OM --> SS : savedOrder (OPEN)
                deactivate OM

                alt not paymentResult.succeeded
                    SS -> SS : savedOrder.setCancelReason(paymentResult.failureReason)
                    SS -> OM : cancelOrder(savedOrder, reason)
                    activate OM
                    OM -> IM : onOrderCompleted -> verifyAndUpdate(savedOrder)
                    activate IM
                    IM --> OM : stock decreased
                    OM -> IM : onOrderCanceled -> updateStockForCanceledOrder(savedOrder)
                    IM --> OM : stock restored (net delta = 0)
                    deactivate IM
                    OM --> SS : true (CANCELED committed in same tx)
                    deactivate OM
                    SS --> CC : CheckoutResult.paymentFailed(savedOrder)
                    CC --> Buyer : 200 cart view (CANCELED, paymentStatus FAILED, zero net stock change, cart kept)
                else paymentResult.succeeded
                    SS -> OM : payOrder(savedOrder)
                    activate OM
                    OM --> SS : true (PAID)
                    deactivate OM

                    SS -> OM : completeOrder(savedOrder)
                    activate OM
                    OM -> IM : onOrderCompleted -> verifyAndUpdate(savedOrder)
                    activate IM
                    alt concurrent stock shortage
                        IM --> OM : throw OrderCompletionFailure
                    else stock verified and deducted
                        IM --> OM : OrderCompletionReport (stock decreased)
                    end
                    deactivate IM
                    alt OrderCompletionFailure thrown
                        OM --> SS : propagate OrderCompletionFailure
                    else completed successfully
                        OM --> SS : void (COMPLETED)
                    end
                    deactivate OM
                    alt OrderCompletionFailure caught
                        SS -> SS : rollbackTransaction()
                        SS --> CC : throw InsufficientStockException
                        CC --> Buyer : 409 stock changed (zero stock change, cart retained)
                    else order completed
                        SS -> SS : clearCartAndResetQrReference(cart)
                        SS --> CC : CheckoutResult.succeeded(completedOrder)
                        CC --> Buyer : 302 Redirect /orders/{orderId} (PRG flash success)
                    end
                end
            end
        end
    end
end

deactivate SS
deactivate CC

@enduml
```

</details>

### 3.1. Điểm kiểm chứng quan trọng trên Sequence Diagram

- **Kiểm tra 3 lớp, đổi giá & bảo toàn `BR-01`..`BR-04` (`D10`):** Mọi `CartItem` được đọc lại từ `BonsaiCatalog` (chặn `INACTIVE` lớp 3, chặn hết hạn `UTC+7` / `Asia/Ho_Chi_Minh`, kiểm tra đổi giá DB so với `CartItem` → ném `PriceChangedException` `409` cập nhật giỏ để xác nhận lại).
- **Tích hợp Decorator Pattern đọc `OrderThresholdPolicy` từ DB (`D8`):** `PricingPipelineFactory` đọc chính sách ngưỡng qua `OrderThresholdPolicyRepository` (không còn đọc `application.yaml`) để bọc động `BaseOrderPriceCalculator` → `PercentageVoucherDecorator` / `FixedAmountVoucherDecorator` → `OrderThresholdDiscountDecorator`, bỏ qua không tạo `AppliedDiscount`/`ChargeLine` nếu khoản giảm sau kẹp bằng `0 VND`.
- **Tích hợp Strategy Pattern cho 05 phương thức thanh toán tách kênh (`D15`, `D17`):** `SalesService` gọi `PaymentProcessor.validate(paymentRequest, payableTotal, currentUser, now)` **trước khi khóa kho** (nếu sai kênh hoặc dữ liệu sai/thiếu tiền khách đưa/vượt hạn mức trả sau → ném `InvalidPaymentException` `400`, giữ nguyên giỏ và form) và gọi `PaymentProcessor.process(...)` sau khi khóa & xác nhận đủ tồn để tạo `BonsaiPaymentMethod` và bản chụp an toàn (`cashReceived`/`changeAmount` cho `CASH`; chỉ 4 số cuối thẻ, không lưu CVV cho `CREDIT_CARD`).
- **Ranh giới `InventoryManagement`, `Order.cancel()` & tránh deadlock (`D9`):** Đã xác minh trực tiếp mã nguồn `salespoint-framework-11.0.0-sources.jar`: `InventoryManagement` là **package-private**; khi thanh toán mô phỏng thất bại (`!paymentResult.succeeded`), gọi `orderManagement.cancelOrder(savedOrder, reason)` **trong cùng transaction** phát tuần tự `OrderCompleted` (`-qty`) rồi `OrderCanceled` (`+qty`) → **tồn kho ròng `= 0`**, commit bản ghi **`CANCELED`** (`paymentStatus = FAILED`) kèm `cancelReason` (tuyệt đối **không** dùng `REQUIRES_NEW`).
- **PRG Redirect (`D11`) & gộp `CartController` (`D12`):** Khi thành công, `CartController` trả **`302 Redirect → GET /orders/{orderId}`** kèm flash banner để tránh nhấn F5 gửi trùng đơn.

---

## 4. Sơ đồ 3 — Sơ đồ lớp cụm Decorator Pattern (Class Diagram, Mục 8.4)

[Sơ đồ lớp phân tích T04](T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-02) cho biết cách hệ thống tính tiền từ giỏ hàng và ghi các khoản giảm vào đơn. Sơ đồ dưới đây mô tả chi tiết các lớp, chữ ký phương thức và quan hệ của mẫu Decorator. `PricingPipelineFactory` đọc `OrderThresholdPolicy` qua `OrderThresholdPolicyRepository` trước khi tạo bộ tính giá.

<a id="t05-03"></a>

![Tính giá và khuyến mãi theo mẫu Decorator](images/t05_03.png)

[Xem PNG gốc](images/t05_03.png) · [Phóng to bản SVG](images/t05_03.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title BonsaiCare Decorator Pattern - Pricing & Voucher Pipeline (EX-05)

skinparam classAttributeIconSize 0

interface PriceCalculator <<interface>> {
    + calculate(context: PricingContext): PriceBreakdown
}

class BaseOrderPriceCalculator {
    + calculate(context: PricingContext): PriceBreakdown
}

abstract class PricingDecorator <<abstract>> {
    # wrappedCalculator: PriceCalculator
    # PricingDecorator(wrappedCalculator: PriceCalculator)
    + calculate(context: PricingContext): PriceBreakdown
    # {abstract} applyDiscount(current: PriceBreakdown, context: PricingContext): PriceBreakdown
}

class PercentageVoucherDecorator {
    - voucher: Voucher
    + PercentageVoucherDecorator(wrappedCalculator: PriceCalculator, voucher: Voucher)
    # applyDiscount(current: PriceBreakdown, context: PricingContext): PriceBreakdown
}

class FixedAmountVoucherDecorator {
    - voucher: Voucher
    + FixedAmountVoucherDecorator(wrappedCalculator: PriceCalculator, voucher: Voucher)
    # applyDiscount(current: PriceBreakdown, context: PricingContext): PriceBreakdown
}

class OrderThresholdDiscountDecorator {
    - minOrderAmount: long
    - discountAmount: long
    - label: String
    + OrderThresholdDiscountDecorator(wrappedCalculator: PriceCalculator, minOrderAmount: long, discountAmount: long, label: String)
    # applyDiscount(current: PriceBreakdown, context: PricingContext): PriceBreakdown
}

class PricingPipelineFactory {
    - thresholdPolicyRepository: OrderThresholdPolicyRepository
    + buildCalculator(voucher: Voucher): PriceCalculator
}

class OrderThresholdPolicy <<Entity>> {
    - id: Long
    - enabled: boolean
    - minOrderAmount: long
    - discountAmount: long
    - label: String
    - updatedAt: LocalDateTime
    + isEligible(subtotal: long): boolean
}

interface OrderThresholdPolicyRepository <<Repository>> {
    + findTopByOrderByIdAsc(): Optional<OrderThresholdPolicy>
    + save(policy: OrderThresholdPolicy): OrderThresholdPolicy
}

class PricingContext {
    - subtotalAmount: long
    - evaluatedAt: LocalDateTime
    + getSubtotalAmount(): long
    + getEvaluatedAt(): LocalDateTime
}

class PriceBreakdown {
    - subtotalAmount: long
    - totalDiscountAmount: long
    - payableTotal: long
    - appliedDiscounts: List<AppliedDiscount>
    + withDiscount(discount: AppliedDiscount): PriceBreakdown
    + getSubtotalAmount(): long
    + getTotalDiscountAmount(): long
    + getPayableTotal(): long
    + getAppliedDiscounts(): List<AppliedDiscount>
}

class AppliedDiscount {
    - code: String
    - label: String
    - amount: long
    - sourceType: String
    + getCode(): String
    + getLabel(): String
    + getAmount(): long
    + getSourceType(): String
}

class Voucher {
    - code: String
    - description: String
    - discountType: DiscountType
    - discountValue: long
    - maxDiscountAmount: Long
    - minOrderAmount: long
    - validFrom: LocalDateTime
    - validTo: LocalDateTime
    - active: boolean
    + isApplicable(subtotal: long, now: LocalDateTime): boolean
}

enum DiscountType {
    PERCENTAGE
    FIXED_AMOUNT
}

BaseOrderPriceCalculator ..|> PriceCalculator
PricingDecorator ..|> PriceCalculator
PricingDecorator o--> "1" PriceCalculator : -wrappedCalculator

PercentageVoucherDecorator --|> PricingDecorator
FixedAmountVoucherDecorator --|> PricingDecorator
OrderThresholdDiscountDecorator --|> PricingDecorator

PercentageVoucherDecorator --> "1" Voucher : -voucher
FixedAmountVoucherDecorator --> "1" Voucher : -voucher
Voucher --> "1" DiscountType : -discountType

PricingPipelineFactory ..> PriceCalculator : <<creates>>
PricingPipelineFactory ..> BaseOrderPriceCalculator : <<creates>>
PricingPipelineFactory ..> PercentageVoucherDecorator : <<creates>>
PricingPipelineFactory ..> FixedAmountVoucherDecorator : <<creates>>
PricingPipelineFactory ..> OrderThresholdDiscountDecorator : <<creates>>
PricingPipelineFactory ..> Voucher : <<uses>>
PricingPipelineFactory ..> OrderThresholdPolicyRepository : <<uses>>
OrderThresholdPolicyRepository ..> OrderThresholdPolicy : <<manages>>

PriceCalculator ..> PricingContext : <<uses>>
PriceCalculator ..> PriceBreakdown : <<returns>>
PriceBreakdown *-- "0..*" AppliedDiscount : -appliedDiscounts

@enduml
```

</details>

---

## 5. Đặc tả đầy đủ Mẫu thiết kế Decorator Pattern (04 mục bắt buộc theo Mục 8.4)

### 5.1. Vấn đề thiết kế cần giải quyết

Trong chức năng mở rộng **`EX-05`**, khi tính tổng thanh toán cho giỏ hàng hoặc lúc xác nhận đơn hàng, hệ thống phải hỗ trợ linh hoạt các tổ hợp khuyến mãi khác nhau:
- **0 tầng giảm giá:** chỉ tính tạm tính gốc (`subtotal`).
- **1 tầng giảm giá:** áp dụng duy nhất `01` mã voucher `PERCENTAGE` (có hoặc không có trần `maxDiscountAmount`), **hoặc** `01` mã voucher `FIXED_AMOUNT`, **hoặc** chỉ ưu đãi tự động đạt ngưỡng đơn hàng (`OrderThresholdPolicy`).
- **Xếp chồng nhiều tầng (`EX05-BR01`):** kết hợp `01` mã voucher với `01` ưu đãi tự động đạt ngưỡng (`subtotal >= thresholdAmount`), đồng thời đảm bảo `payableTotal = max(0, subtotal − totalDiscount)` (`EX05-BR05`) và ghi vết tách bạch từng khoản giảm (`AppliedDiscount` → `ChargeLine` âm).

Nếu đặt toàn bộ công thức này bằng chuỗi `if-else` trong `SalesService` / `CartService`, phương thức tính tiền sẽ phình to, khó kiểm thử đơn lẻ từng quy tắc làm tròn/trần/clamping và vi phạm nguyên tắc Đóng–Mở (OCP) khi bổ sung ưu đãi mới. Nếu dùng kế thừa tĩnh (ví dụ `PercentageWithThresholdOrderCalculator`, `FixedWithThresholdOrderCalculator`...), số lớp con sẽ bùng nổ theo cấp số nhân.

### 5.2. Lý do lựa chọn Decorator Pattern

1. **Lắp ghép động tại thời điểm chạy (`runtime composition`):** `PricingPipelineFactory` bọc linh hoạt 0, 1 hoặc nhiều lớp giảm giá quanh `BaseOrderPriceCalculator` tùy vào mã voucher đã được xác thực và chính sách ưu đãi ngưỡng đang bật.
2. **Dễ mở rộng, không sửa lõi (OCP):** Khi cửa hàng muốn thêm loại ưu đãi mới trong tương lai (ví dụ giảm giá dịp lễ, giảm theo nhóm phân bón), chỉ cần tạo thêm một lớp con kế thừa `PricingDecorator` và đăng ký vào factory mà **không đụng đến** `BaseOrderPriceCalculator` hay các decorator hiện hữu.
3. **Đơn trách nhiệm & dễ kiểm thử đơn vị (SRP):** Mỗi decorator chỉ xử lý đúng một công thức toán học (vd. `PercentageVoucherDecorator` chuyên tính `floor(subtotal * rate / 100)` và áp `maxDiscountAmount`), tách biệt hoàn toàn khỏi quyền truy cập (`SecurityConfig`), tra cứu DB (`VoucherService`), kiểm tra kho (`UniqueInventory`) và vòng đời đơn (`OrderManagement`).
4. **Không cài lại cơ chế framework đã có:** Decorator Pattern chỉ giải quyết bài toán **tính tiền & xếp chồng khuyến mãi đặc thù của BonsaiCare** mà Salespoint 11.0.0 không cung cấp sẵn. Nhóm **không** tự viết lại `Cart`, `Order`, `ChargeLine`, `OrderManagement`, `UniqueInventory` hay Spring Security/Transaction.

### 5.3. Các lớp tham gia & Trách nhiệm (khớp 100% Sơ đồ 3)

| Vai trò | Lớp hoặc phương thức | Trách nhiệm chính |
| :--- | :--- | :--- |
| **Component** | `PriceCalculator` (`<<interface>>`) | Định nghĩa hợp đồng tính giá duy nhất `calculate(PricingContext): PriceBreakdown`. |
| **Concrete Component** | `BaseOrderPriceCalculator` | Khởi tạo `PriceBreakdown` gốc với `subtotalAmount = context.subtotalAmount`, `totalDiscountAmount = 0`, `payableTotal = subtotalAmount`, chưa có `AppliedDiscount`. |
| **Abstract Decorator** | `PricingDecorator` (`<<abstract>>`) | Giữ tham chiếu kết tập (`o-->`) đến một `wrappedCalculator` kiểu `PriceCalculator`. |
| **Template Method** | `PricingDecorator.calculate()` | Gọi `wrappedCalculator.calculate(context)` rồi chuyển kết quả vào `applyDiscount(current, context)`. Lớp con định nghĩa bước giảm giá, nhờ đó mọi ưu đãi đều tính trên kết quả của bước trước. |
| **Concrete Decorator** | `PercentageVoucherDecorator` | Áp công thức `EX05-BR05`: `raw = floor(subtotal * rate / 100)`; nếu `maxDiscountAmount != null` thì cắt trần `min(raw, maxDiscountAmount)`; chặn cuối `min(discount, current.payableTotal)`; thêm `AppliedDiscount` với `sourceType = "VOUCHER_PERCENTAGE"`. |
| **Concrete Decorator** | `FixedAmountVoucherDecorator` | Áp công thức `EX05-BR05`: `discount = min(voucher.discountValue, current.payableTotal)`; thêm `AppliedDiscount` với `sourceType = "VOUCHER_FIXED"`. |
| **Concrete Decorator** | `OrderThresholdDiscountDecorator` | Kiểm tra **tạm tính gốc** `context.subtotalAmount >= minOrderAmount`; nếu đạt thì `discount = min(discountAmount, current.payableTotal)`; **chỉ thêm `AppliedDiscount` (và `ChargeLine`) khi `discount > 0 VND`** (`D8`, `sourceType = "ORDER_THRESHOLD"`). |
| **Factory / Assembler** | `PricingPipelineFactory` | Đọc `OrderThresholdPolicy` (1 dòng trong DB) qua `OrderThresholdPolicyRepository` (`D8`, thay đổi trên UI có hiệu lực ngay không cần restart) và dựng chuỗi bọc: `BaseOrderPriceCalculator` → (`Percentage`/`Fixed`) → (`OrderThreshold` nếu `enabled`). |
| **Value Objects** | `PricingContext`, `PriceBreakdown`, `AppliedDiscount` | `PricingContext` mang dữ liệu đầu vào bất biến (`subtotalAmount`, `evaluatedAt`); `PriceBreakdown` tích lũy kết quả bất biến qua `withDiscount(...)` (luôn kẹp `payableTotal = max(0, subtotal - totalDiscount)`); `AppliedDiscount` lưu từng dòng giảm để ánh xạ 1–1 sang `ChargeLine` âm của Salespoint. |
| **Domain Entity liên kết** | `Voucher`, `DiscountType` | Cung cấp cấu hình giảm giá (`PERCENTAGE`, `FIXED_AMOUNT`, trần, ngưỡng, hiệu lực, `active`) sau khi `VoucherService` đã xác thực. |

> **Lưu ý đảm bảo đúng phép tính `EX05-BR05`:** Mọi phép nhân/chia `%` dùng số học nguyên/chính xác (`long` / `BigDecimal` với `RoundingMode.FLOOR`), không dùng `float`/`double`. Vì `OrderThresholdDiscountDecorator` xét ngưỡng trên `context.subtotalAmount` (tạm tính gốc) và trừ tối đa `current.payableTotal`, kết quả khớp tuyệt đối cả 06 kịch bản kiểm chứng (Ví dụ 1A–1C, 2, 3, 4) tại `T02` Mục 4.4.

### 5.4. Vị trí áp dụng trong thiết kế & mã nguồn

- **Gói thiết kế dự kiến:** `com.oosd.bonsaicare.service.pricing` (gồm `PriceCalculator`, `BaseOrderPriceCalculator`, `PricingDecorator`, 03 concrete decorators, `PricingPipelineFactory`, `PricingContext`, `PriceBreakdown`, `AppliedDiscount`).
- **Điểm gọi sử dụng:**
  - `CartService` gọi `PricingPipelineFactory` để hiển thị tạm tính, giảm giá và tổng thanh toán dự kiến khi thêm/sửa/xóa giỏ hàng hoặc khi người dùng áp/gỡ mã voucher (`FR-08`, `EX-05.B`).
  - `SalesService` gọi lại `PricingPipelineFactory` phía máy chủ ngay trong bước xác nhận checkout (`FR-09`, `BR-04`) để sinh `PriceBreakdown` quyết định, chuyển từng `AppliedDiscount` thành `ChargeLine` âm qua `BonsaiOrder.addChargeLine(Money.of(d.amount, "VND").negate(), d.label)`.

---

## 6. Sơ đồ 4 — Sơ đồ lớp cụm Strategy Pattern thanh toán mô phỏng (Class Diagram, Mục 8.4, `D15`, `D17`)

Sơ đồ dưới đây mô tả chi tiết các lớp, chữ ký phương thức và quan hệ của mẫu **Strategy Pattern** xử lý **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (`CASH`, `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`), tích hợp với lớp nền `PaymentMethod` của Salespoint 11.0.0.

<a id="t05-04"></a>

![Thanh toán mô phỏng theo mẫu Strategy](images/t05_04.png)

[Xem PNG gốc](images/t05_04.png) · [Phóng to bản SVG](images/t05_04.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title BonsaiCare Strategy Pattern - Simulated Payment Pipeline

skinparam shadowing false
skinparam classAttributeIconSize 0
skinparam class {
    StereotypeFontColor<<Salespoint>> #145C61
    BackgroundColor<<Salespoint>> #F1FAF9
    BorderColor<<Salespoint>> #367872
    BackgroundColor<<Context>> #FDEEE8
    BorderColor<<Context>> #A84A24
    BackgroundColor<<Strategy>> #EBF3FF
    BorderColor<<Strategy>> #2E5FA3
    BackgroundColor<<ConcreteStrategy>> #F4F8FF
    BorderColor<<ConcreteStrategy>> #2E5FA3
    BackgroundColor<<ValueObject>> #F0F5FD
    BorderColor<<ValueObject>> #436B9C
}

abstract class "PaymentMethod" as SP_PaymentMethod <<ValueObject>> <<Salespoint>> {
    - description: String
    + getDescription(): String
}

class BonsaiPaymentMethod <<ValueObject>> {
    - methodType: PaymentMethodType
    - maskedSummary: String
    + BonsaiPaymentMethod(methodType: PaymentMethodType, description: String, maskedSummary: String)
    + getMethodType(): PaymentMethodType
    + getMaskedSummary(): String
}

enum PaymentMethodType <<enumeration>> {
    CASH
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

class PaymentProcessor <<Context>> {
    - strategies: Map<PaymentMethodType, PaymentStrategy>
    + PaymentProcessor(strategyList: List<PaymentStrategy>)
    + allowedMethodsFor(user: UserAccount): List<PaymentMethodType>
    + resolve(methodType: PaymentMethodType): PaymentStrategy
    + validate(request: PaymentRequest, payableTotal: long, currentUser: UserAccount, now: LocalDateTime): void
    + process(request: PaymentRequest, payableTotal: long, orderCode: String, now: LocalDateTime): PaymentExecutionResult
    + generateQrPreview(payableTotal: long, transferReference: String): QrPaymentPreview
}

interface PaymentStrategy <<interface>> <<Strategy>> {
    + supports(): PaymentMethodType
    + validate(request: PaymentRequest, payableTotal: long, now: LocalDateTime): void
    + execute(request: PaymentRequest, payableTotal: long, orderCode: String, now: LocalDateTime): PaymentExecutionResult
}

class CashPaymentStrategy <<ConcreteStrategy>> {
    + supports(): PaymentMethodType
    + validate(request: PaymentRequest, payableTotal: long, now: LocalDateTime): void
    + execute(request: PaymentRequest, payableTotal: long, orderCode: String, now: LocalDateTime): PaymentExecutionResult
}

class CodPaymentStrategy <<ConcreteStrategy>> {
    + supports(): PaymentMethodType
    + validate(request: PaymentRequest, payableTotal: long, now: LocalDateTime): void
    + execute(request: PaymentRequest, payableTotal: long, orderCode: String, now: LocalDateTime): PaymentExecutionResult
}

class CreditCardPaymentStrategy <<ConcreteStrategy>> {
    + supports(): PaymentMethodType
    + validate(request: PaymentRequest, payableTotal: long, now: LocalDateTime): void
    + execute(request: PaymentRequest, payableTotal: long, orderCode: String, now: LocalDateTime): PaymentExecutionResult
    - passesLuhn(digits: String): boolean
    - maskCardNumber(digits: String): String
}

class BankTransferQrPaymentStrategy <<ConcreteStrategy>> {
    + supports(): PaymentMethodType
    + validate(request: PaymentRequest, payableTotal: long, now: LocalDateTime): void
    + execute(request: PaymentRequest, payableTotal: long, orderCode: String, now: LocalDateTime): PaymentExecutionResult
}

class PayLaterPaymentStrategy <<ConcreteStrategy>> {
    + {static} MAX_PAY_LATER_LIMIT: long
    + supports(): PaymentMethodType
    + validate(request: PaymentRequest, payableTotal: long, now: LocalDateTime): void
    + execute(request: PaymentRequest, payableTotal: long, orderCode: String, now: LocalDateTime): PaymentExecutionResult
}

class PaymentRequest <<ValueObject>> {
    - methodType: PaymentMethodType
    - simulateSuccess: boolean
    - cashReceived: Long
    - recipientName: String
    - recipientPhone: String
    - shippingAddress: String
    - cardNumber: String
    - cardHolderName: String
    - cardExpiry: String
    - cardCvv: String
    - qrTransferReference: String
    - qrTransferConfirmed: boolean
    - payLaterTermDays: Integer
    - payLaterTermsAccepted: boolean
}

class PaymentExecutionResult <<ValueObject>> {
    - succeeded: boolean
    - methodType: PaymentMethodType
    - paymentMethod: BonsaiPaymentMethod
    - paymentStatus: PaymentStatus
    - paymentReference: String
    - paymentDetailsSnapshot: String
    - paymentDueDate: LocalDate
    - failureReason: String
}

class QrPaymentPreview <<ValueObject>> {
    - bankName: String
    - accountNumber: String
    - accountHolder: String
    - transferReference: String
    - amount: long
    - qrPayload: String
}

class InvalidPaymentException <<Exception>>

BonsaiPaymentMethod --|> SP_PaymentMethod
BonsaiPaymentMethod --> "1" PaymentMethodType

CashPaymentStrategy ..|> PaymentStrategy
CodPaymentStrategy ..|> PaymentStrategy
CreditCardPaymentStrategy ..|> PaymentStrategy
BankTransferQrPaymentStrategy ..|> PaymentStrategy
PayLaterPaymentStrategy ..|> PaymentStrategy

PaymentProcessor o--> "1..*" PaymentStrategy : -strategies
PaymentProcessor ..> PaymentRequest : <<uses>>
PaymentProcessor ..> PaymentExecutionResult : <<returns>>
PaymentProcessor ..> QrPaymentPreview : <<creates>>
PaymentProcessor ..> InvalidPaymentException : <<throws>>

PaymentStrategy ..> PaymentRequest : <<uses>>
PaymentStrategy ..> PaymentExecutionResult : <<returns>>
PaymentStrategy ..> InvalidPaymentException : <<throws>>

PaymentExecutionResult --> "1" PaymentMethodType
PaymentExecutionResult --> "1" PaymentStatus
PaymentExecutionResult --> "1" BonsaiPaymentMethod

@enduml
```

</details>

### 6.1. Đặc tả đầy đủ Mẫu thiết kế Strategy Pattern (04 mục bắt buộc theo Mục 8.4)

1. **Vấn đề thiết kế cần giải quyết:** Hệ thống phải hỗ trợ **05 phương thức thanh toán mô phỏng tách chặt theo kênh** (`STAFF`/`MANAGER + STAFF`: `CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`; `CUSTOMER`: `COD`, `CREDIT_CARD`, `BANK_TRANSFER_QR`, `PAY_LATER`), mỗi phương thức có tập trường đầu vào, quy tắc kiểm tra riêng (`cashReceived >= payableTotal` & tự tính tiền thối `changeAmount`, SĐT/địa chỉ, Luhn + ngày hết hạn + che 4 số cuối thẻ không lưu CVV, đối chiếu mã phiên QR, hạn mức trả sau `5.000.000 VND` và tính hạn `14`/`30` ngày), trạng thái thanh toán nghiệp vụ riêng (`PAID`, `PENDING_COD`, `DEFERRED`, `FAILED`) và cách tạo bản chụp bất biến riêng. Nếu dồn toàn bộ vào chuỗi `if-else` / `switch` trong `SalesService`, lớp này sẽ phình to, khó kiểm thử độc lập và vi phạm nguyên tắc Đóng–Mở (OCP) khi thêm phương thức thứ 6.
2. **Lý do lựa chọn Strategy Pattern (và không cài lại cơ chế Salespoint đã có):**
   - **Tách thuật toán khỏi luồng giao dịch (SRP & OCP):** `SalesService` chỉ biết `PaymentProcessor` và không quan tâm logic tiền mặt, Luhn, QR hay hạn mức trả sau. Khi bổ sung phương thức mới (vd. ví điện tử mock), chỉ cần thêm 01 `@Component implements PaymentStrategy` — Spring tự inject vào `List<PaymentStrategy>` trong `PaymentProcessor` mà không phải sửa `SalesService` hay các chiến lược cũ.
   - **Tái sử dụng đúng nền tảng Salespoint 11.0.0:** Strategy Pattern chỉ điều phối quy tắc kiểm tra và mô phỏng thanh toán đặc thù của BonsaiCare; kết quả cuối vẫn tạo `BonsaiPaymentMethod extends org.salespointframework.payment.PaymentMethod` để lưu trực tiếp vào trường `@Lob paymentMethod` của Salespoint `Order`.
3. **Các lớp tham gia & Trách nhiệm (khớp 100% Sơ đồ 4):**

| Vai trò | Lớp / Interface | Trách nhiệm chính |
| :--- | :--- | :--- |
| **Context** | `PaymentProcessor` | Lưu `Map<PaymentMethodType, PaymentStrategy>` được nạp từ Spring `List<PaymentStrategy>`, lọc danh sách theo kênh qua `allowedMethodsFor(user)`, kiểm tra quyền chọn kênh & ủy quyền `validate(request, payableTotal, currentUser, now)`/`process(...)`, và sinh `QrPaymentPreview` cho `/cart`. |
| **Strategy** | `PaymentStrategy` | Định nghĩa hợp đồng `supports()`, `validate(request, payableTotal, now)`, `execute(request, payableTotal, orderCode, now)`. |
| **Concrete Strategy** | `CashPaymentStrategy` | *(Chỉ kênh `STAFF`/`MANAGER + STAFF` — `D17`)* Kiểm tra `cashReceived >= payableTotal` (số nguyên VND), tự tính `changeAmount = cashReceived - payableTotal`; lưu `cashReceived` & `changeAmount` vào bản chụp; sinh `PAID`, `paymentReference` dạng `GUID`. |
| **Concrete Strategy** | `CodPaymentStrategy` | *(Chỉ kênh `CUSTOMER`)* Kiểm tra tên người nhận, SĐT (`0...`, 10–11 số), địa chỉ giao nhận; sinh `PENDING_COD`, `paymentReference` dạng `GUID`. |
| **Concrete Strategy** | `CreditCardPaymentStrategy` | *(Cả hai kênh)* Kiểm tra 16 số thẻ (Luhn), tên chủ thẻ (2–100 ký tự, không chỉ khoảng trắng), `MM/YY` chưa hết hạn, CVV 3–4 số; chỉ lưu `**** **** **** XXXX` (tuyệt đối không lưu full số thẻ/CVV); sinh `PAID`, `paymentReference` dạng `GUID`. |
| **Concrete Strategy** | `BankTransferQrPaymentStrategy` | *(Cả hai kênh)* Kiểm tra `qrTransferReference` khớp mã phiên và `qrTransferConfirmed == true`; sinh `PAID`, `paymentReference` dạng `GUID`. |
| **Concrete Strategy** | `PayLaterPaymentStrategy` | *(Chỉ kênh `CUSTOMER`)* Kiểm tra kỳ hạn `14`/`30` ngày, chấp nhận điều khoản và `payableTotal <= 5.000.000 VND`; tính `paymentDueDate`; sinh `DEFERRED`, `paymentReference` dạng `GUID`. |
| **Value Objects & Salespoint** | `PaymentRequest`, `PaymentExecutionResult`, `QrPaymentPreview`, `BonsaiPaymentMethod` *(kế thừa `PaymentMethod`)* | Mang dữ liệu đầu vào/kết quả an toàn (gồm `cashReceived` cho `CASH`); không chứa logic giao dịch hay truy vấn kho. |
| **Exception** | `InvalidPaymentException` | Báo lỗi nhập liệu, sai kênh thanh toán hoặc vượt hạn mức (`HTTP 400`), tách biệt hẳn nhánh giả lập thất bại (`simulateSuccess == false` → `CANCELED`, `FAILED`). |

4. **Vị trí áp dụng trong thiết kế & mã nguồn:** Gói dự kiến **`com.oosd.bonsaicare.service.payment`** (lớp nền `BonsaiPaymentMethod`, enum `PaymentMethodType`, `PaymentStatus` ở `com.oosd.bonsaicare.model`; ngoại lệ `InvalidPaymentException` ở `com.oosd.bonsaicare.exception`). `CartService.recalculate(...)` gọi `PaymentProcessor.generateQrPreview(...)` để dựng khối QR mock trên `/cart`; `SalesService.checkout(...)` gọi `PaymentProcessor.validate(...)` trước khi khóa kho và `PaymentProcessor.process(...)` trước khi tạo `BonsaiOrder`.

---

## 7. Ranh giới trách nhiệm Salespoint `Inventory` & `Orders` & Cơ chế giữ nhất quán (Mục 9)

### 7.1. Bảng phân định trách nhiệm Framework vs Nhóm thiết kế

| Thành phần | Salespoint 11.0.0 cung cấp (tái sử dụng) | Nhóm tự thiết kế & phát triển (mở rộng BonsaiCare) | Lý do không tự viết lại |
| :--- | :--- | :--- | :--- |
| **`Inventory`** | - `UniqueInventory<UniqueInventoryItem>`: `findByProduct`, `findByProductIdentifier`.<br>- `UniqueInventoryItem`: `hasSufficientQuantity`, `increaseQuantity`, `decreaseQuantity`.<br>- `Quantity`, `Metric.UNIT`.<br>- `InventoryManagement` *(package-private)* & `InventoryListeners`: tự trừ kho khi `OrderCompleted`, hoàn kho khi `OrderCanceled`. | - Thực thể `StockReceipt` (`receiptNumber`: `GUID`) & `StockReceiptRepository` (`existsByProduct`).<br>- `InventoryService`: kiểm soát `BR-01`, chặn nhập khi `INACTIVE`/hết hạn (`SOIL` `expiryDate == null` vẫn nhập được — `D3`, `D5`), **khóa `PESSIMISTIC_WRITE` cả khi nhập hàng (`D12`)**.<br>- `InventoryController`: bảo vệ bởi `MANAGER`. | Salespoint đã chuẩn hóa mô hình tồn kho, kiểm tra đủ lượng và cơ chế sự kiện trừ/hoàn kho. |
| **`Orders` & `Cart`** | - `Cart`, `CartItem`.<br>- `Order`, `OrderLine`, `ChargeLine`, `OrderStatus`, `OrderCompletionFailure`.<br>- `OrderManagement<T>`: `save`, `get`, `payOrder`, `completeOrder`, `cancelOrder`, `findBy`, `findAll`.<br>- `PaymentMethod` (lớp trừu tượng) & `BusinessTime` (`UTC+7`, `Asia/Ho_Chi_Minh`). | - `BonsaiOrder` *(kế thừa `Order`)* bổ sung `orderCode`, `creatorUsernameSnapshot`, `paymentMethodType`, `paymentStatus`, `paymentReference`, `paymentDetailsSnapshot`, `paymentDueDate`, `subtotalAmount`, `appliedVoucherCode`, `appliedVoucherSnapshot`, `totalDiscountAmount`, `appliedDiscountsSummary`, `completedAt`, `cancelReason`, `List<OrderItemSnapshot>`.<br>- `BonsaiPaymentMethod` *(kế thừa `PaymentMethod`)*, `OrderItemSnapshot` (`@Embeddable`).<br>- `Voucher`, `OrderThresholdPolicy`, `OrderThresholdPolicyRepository`, cụm **Decorator** (`service.pricing`), cụm **Strategy** (`service.payment`).<br>- `CartService`, `SalesService`, **`CartController`** *(gộp checkout, cho `STAFF` và `CUSTOMER`)*, `VoucherController`. | Salespoint quản lý sẵn vòng đời `Order`, `ChargeLine`, `PaymentMethod` `@Lob`, liên kết sự kiện `Inventory` và repository `OrderManagement`. |

> **Lưu ý kiểm chứng JAR (`salespoint-framework-11.0.0.jar`):** Do `InventoryManagement` là class package-private, ứng dụng **không** inject trực tiếp `InventoryManagement` mà chỉ tương tác qua `UniqueInventory<UniqueInventoryItem>` (cho nghiệp vụ nhập hàng & khóa kiểm tra sớm) và `OrderManagement<BonsaiOrder>` (`completeOrder` / `cancelOrder` kích hoạt listener nội bộ của Salespoint).

### 7.2. Cơ chế giữ nhất quán Đơn hàng – Tồn kho – Giao dịch đồng thời (Mục 9 ý 5)

Hệ thống kết hợp **04 lớp phòng thủ** để đáp ứng `NFR-04`, `BR-05`..`BR-08` và các câu hỏi bảo vệ Mục 18 (Câu 5, 6, 7, 13):

1. **Ranh giới giao dịch nguyên tử (`@Transactional`):** Phương thức `SalesService.checkout(...)` được đánh dấu `@Transactional(rollbackFor = OrderCompletionFailure.class)`. Toàn bộ chuỗi đọc giá/voucher → tính giá Decorator → validate Strategy (`InvalidPaymentException`) → khóa & kiểm tra tồn kho → xử lý Strategy → tạo `BonsaiOrder` + `save` → `payOrder` → `completeOrder` (`verifyAndUpdate`) nằm trong **một DB transaction duy nhất**.
2. **Chống bán vượt khi hai nhân viên (`STAFF`) hoặc hai khách hàng (`CUSTOMER`) checkout đồng thời (`BR-06`, Câu hỏi 13 Mục 18):**
   - Trước khi gọi `save`/`payOrder`/`completeOrder`, `SalesService` sắp xếp các `productId` trong giỏ theo thứ tự tăng dần (ngăn deadlock khi 2 giao dịch cùng mua sản phẩm A & B) và thực thi truy vấn tùy chỉnh khóa ghi bi quan **`LockModeType.PESSIMISTIC_WRITE`** (`SELECT ... FOR UPDATE`) trên bản ghi `UniqueInventoryItem` *(bằng `EntityManager` hoặc custom repository query mở rộng, do interface `UniqueInventory` mặc định của Salespoint 11.0.0 không khai báo sẵn `findByProductForUpdate`)* rồi đọc kiểm tra qua `findByProduct(Product)` và `hasSufficientQuantity(Quantity)`.
   - Giả sử tồn kho còn `1` đơn vị: giao dịch T1 giữ khóa, xác nhận `hasSufficientQuantity(1) == true`, hoàn tất `completeOrder` (`1 → 0`) và commit nhả khóa. Giao dịch T2 chờ nhả khóa, đọc giá trị đã commit mới nhất (`0`), phát hiện thiếu hàng (hoặc nhận `OrderCompletionFailure` từ `InventoryManagement.verifyAndUpdate`), rollback và thông báo người dùng T2 điều chỉnh giỏ. Tồn kho **tuyệt đối không âm**.
   - *(Ghi chú H2/MySQL: cả H2 file mặc định và MySQL 8 InnoDB đều hỗ trợ khóa dòng `FOR UPDATE` trong transaction; giai đoạn kiểm thử `TC-SAL-07` sẽ chạy concurrency test thực tế để xác minh.)*
3. **Thanh toán thất bại lưu `CANCELED` không giảm tồn ròng (`D9`, `D15`, `BR-07`, Câu hỏi 6 Mục 18):** Khi dữ liệu thanh toán hợp lệ nhưng `!paymentResult.succeeded` (`simulateSuccess == false`), sau khi khóa và kiểm tra đủ tồn kho, `SalesService` gọi `orderManagement.cancelOrder(savedOrder, reason)` **trong cùng transaction** (không dùng `REQUIRES_NEW` tránh *self-deadlock*). `Order.java:478–483` phát tuần tự `OrderCompleted` (`-qty`) rồi `OrderCanceled` (`+qty`) nên tồn kho ròng **`= 0`**, đơn `CANCELED` (`paymentStatus = FAILED`) kèm `cancelReason` được lưu lại để đối chiếu tại `FR-12`, và `Cart` được giữ nguyên.
4. **Tính bất biến lịch sử giá, thanh toán & voucher (`BR-08`, `EX05-BR07`, `PAY-BR06`, `D10`):** Nếu giá DB thay đổi trong lúc hàng đang nằm trong giỏ, `SalesService` ném `PriceChangedException` (`409`), cập nhật giá mới vào giỏ & đánh giá lại voucher để khách xác nhận lại. Mọi đơn đã lưu (`COMPLETED`/`CANCELED`) chụp độc lập `OrderItemSnapshot`, `appliedVoucherSnapshot`, `ChargeLine` âm và bản chụp thanh toán an toàn (chỉ 4 số cuối thẻ, không CVV).

---

## 8. Bảng kiểm tra Tiêu chí chấp nhận (`T05` — theo `ke_hoach_giai_doan_dau.md`)

| STT | Tiêu chí chấp nhận trong Kế hoạch `T05` | Vị trí đáp ứng trong tài liệu | Trạng thái |
| :---: | :--- | :--- | :---: |
| 1 | Cả các sơ đồ **PlantUML** (State Diagram, Sequence Mua hàng, Decorator Class Diagram, **Strategy Class Diagram**) biên dịch không lỗi cú pháp, 100% tiếng Anh, không khối `note`, nhất quán với `T02` | Mục 2 (`t05_01`), Mục 3 (`t05_02`), Mục 4 (`t05_03`), Mục 6 (`t05_04`) | Đạt *(đã kiểm chứng bằng `plantuml.jar -checkonly`)* |
| 2 | Sequence Diagram luồng Mua hàng thể hiện rõ chuỗi tính tiền qua **Decorator**, validate/process qua **Strategy**, bước kiểm tra tồn kho, nhánh thành công và nhánh từ chối (`400` thanh toán sai, sai voucher, thiếu kho, thất bại mô phỏng `CANCELED`, tranh chấp đồng thời) | Mục 3 (Sơ đồ 2 & Mục 3.1) | Đạt |
| 3 | Đặc tả **Decorator Pattern** và **Strategy Pattern** đều có đủ 04 mục bắt buộc theo Mục 8.4, giải thích rõ lý do không tự cài lại cơ chế Salespoint đã có | Mục 4–5 (Decorator) & Mục 6 (Strategy) | Đạt |
| 4 | Làm rõ ranh giới sử dụng Salespoint `Inventory` & `Orders` (xác minh API từ `salespoint-framework-11.0.0.jar`) cùng cơ chế giữ nhất quán đơn hàng – tồn kho – đồng thời | Mục 1.3 & Mục 7.1 – 7.2 | Đạt |
