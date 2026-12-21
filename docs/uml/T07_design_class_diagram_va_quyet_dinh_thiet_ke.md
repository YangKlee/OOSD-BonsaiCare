# [T07] Design Class Diagram Tổng thể & Giải thích Quyết định Thiết kế

## 1. Thông tin tài liệu, Phạm vi & Tính nhất quán liên mô hình

### 1.1. Thông tin chung

| Hạng mục | Chi tiết |
| :--- | :--- |
| **Mã nhiệm vụ** | `T07` |
| **Tên nhiệm vụ** | Xây dựng Design Class Diagram tổng thể & Giải thích quyết định thiết kế |
| **Giai đoạn** | Giai đoạn 3 — Thiết kế lớp & Chốt hồ sơ trước khi cài đặt *(Bước 4, Mục 8.3 & Mục 18)* |
| **Đề tài** | Đề tài 25 — Quản lý cửa hàng sản phẩm chăm sóc cây cảnh (`OOSD-BonsaiCare`) |
| **Phụ trách** | Dương *(tổng hợp từ đầu ra `T04`, `T05`, `T06`; Hùng & Vương rà soát chéo ở `T08`)* |
| **Task phụ thuộc đầu vào** | [`T04`](../uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md), [`T05`](../uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md), [`T06`](../uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md), cùng đặc tả [`T01`](../requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md), [`T02`](../requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md), [`T03`](../requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md) |
| **Sản phẩm đầu ra** | 02 sơ đồ **PlantUML** (01 **Master Design Class Diagram** toàn hệ thống + 01 **Zoom Diagram** cụm Miền lõi – Salespoint – Decorator để xuất PDF sắc nét); Ma trận nhất quán liên sơ đồ (`T04`–`T07`); Giải thích 04 nhóm quyết định thiết kế bắt buộc (Mục 8.3) kèm phân tích khả năng mở rộng (Câu hỏi bảo vệ Mục 18) |
| **Ngày lập** | 21/12/2026 |
| **Phiên bản** | 1.5 — Đồng bộ `D17`: khôi phục `STAFF` bán tại quầy (`CartController` cho `STAFF`/`CUSTOMER`), bổ sung `CashPaymentStrategy` & `PaymentRequest.cashReceived`, `PaymentProcessor.allowedMethodsFor(...)` & kiểm tra kênh trong `validate(...)` (tổng 05 chiến lược tách chặt theo kênh), `A-07` cho `STAFF` thuần & `CUSTOMER`. |
| **Tài liệu tham chiếu** | - [Đề án quản lý bán hàng Salespoint](../project/do_an_quan_ly_ban_hang_salespoint.md) *(Mục 8.3, 8.4, 9, 11, 18)*<br>- [Kế hoạch giai đoạn đầu](../project/ke_hoach_giai_doan_dau.md) *(Chi tiết `T07`, `T08`)*<br>- Kiểm chứng chữ ký API trực tiếp từ `salespoint-framework-11.0.0-sources.jar` |

### 1.2. Quy ước kỹ thuật & Đối chiếu chữ ký Salespoint 11.0.0

- **Quy ước sơ đồ PlantUML:** 100% tiếng Anh ASCII bên trong mọi khối `@startuml...@enduml` (0 ký tự tiếng Việt có dấu), không dùng chỉ thị `note`, không dùng cặp ngoặc vuông `[...]` gây sinh siêu liên kết SVG giả, tuân thủ ký hiệu UML 2.5 (visibility `+`/`-`/`#`/`~`, kiểu tham số & trả về, stereotype, đúng hướng mũi tên `--|>`, `..|>`, `o-->`, `*--`, `-->`, `..>`).
- Hai sơ đồ lớp dùng nhãn `<<Salespoint>>` ngay trên tên lớp, interface hoặc enum do framework cung cấp. Các lớp mở rộng của BonsaiCare như `BonsaiProduct` và `BonsaiOrder` chỉ mang nhãn theo vai trò của chúng.
- **Chữ ký Salespoint 11.0.0 đã kiểm chứng từ mã nguồn JAR (`salespoint-framework-11.0.0-sources.jar`):**
  - `Catalog<T>`: `save`, `findById`, `findAll`, `findByCategory`, `findByName`; `Product`: `getId()`, `getName()`, `setName(String)`, `getPrice()`, `setPrice(MonetaryAmount)`, `getCategories()`, `addCategory(String): boolean`, `removeCategory(String): boolean`, `createQuantity(long): Quantity`.
  - `UniqueInventory<UniqueInventoryItem>`: `findByProduct(Product): Optional<UniqueInventoryItem>`, `findByProductIdentifier(ProductIdentifier): Optional<UniqueInventoryItem>` *(không khai báo sẵn `findByProductForUpdate`)*. `UniqueInventoryItem` kế thừa `InventoryItem<T>`: `hasSufficientQuantity(Quantity): boolean`, `increaseQuantity(Quantity): UniqueInventoryItem`, `decreaseQuantity(Quantity): UniqueInventoryItem`.
  - `InventoryManagement` là lớp **package-private** (mã ứng dụng không gọi trực tiếp mà đi qua `orderManagement.completeOrder(order)` → `OrderEvents.OrderCompleted` → `InventoryListeners`).
  - `Cart`: `addOrUpdateItem(Product, Quantity): Optional<CartItem>`, `removeItem(String): void`, `clear(): void`, `isEmpty(): boolean`, `addItemsTo(Order): Order`.
  - `OrderManagement<T>`: `save(T): T`, `get(OrderIdentifier): Optional<T>`, `findBy(UserAccount): Streamable<T>`, `findBy(OrderStatus): Streamable<T>`, `findAll(Pageable): Page<T>`, `payOrder(T): boolean`, `completeOrder(T): void throws OrderCompletionFailure`, `cancelOrder(T, String): boolean`.
  - `BusinessTime`: `getTime(): LocalDateTime` *(múi giờ **`UTC+7` / `Asia/Ho_Chi_Minh`**, ép bằng `TimeZone.setDefault(...)` khi khởi động — `D13`; hiển thị **`dd/MM/yyyy HH:mm:ss`**)*.
  - `UserAccount`, `UserAccountManagement`, `AuthenticationManagement`, `Role` (`Role.of("MANAGER")`, `Role.of("STAFF")`, `Role.of("CUSTOMER")`).

---

## 2. Sơ đồ 1 — Master Design Class Diagram (Toàn hệ thống)

Sơ đồ thể hiện các lớp miền, repository, dịch vụ, bộ tính giá theo mẫu Decorator, controller, cấu hình bảo mật và xử lý ngoại lệ của BonsaiCare cùng các kiểu mà ứng dụng sử dụng từ Salespoint 11.0.0.

<a id="t07-01"></a>

![Sơ đồ lớp thiết kế toàn hệ thống](images/t07_01.png)

[Xem PNG gốc](images/t07_01.png) · [Phóng to bản SVG](images/t07_01.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title Master Design Class Diagram - OOSD-BonsaiCare (Target Architecture)

skinparam shadowing false
skinparam classAttributeIconSize 0
skinparam class {
    StereotypeFontColor<<Salespoint>> #145C61
    BackgroundColor<<Salespoint>> #F1FAF9
    BorderColor<<Salespoint>> #367872
}
skinparam nodesep 35
skinparam ranksep 45
top to bottom direction

class "Product" as SP_Product <<Salespoint>> {
    + getId(): ProductIdentifier
    + getName(): String
    + setName(name: String): void
    + getPrice(): MonetaryAmount
    + setPrice(price: MonetaryAmount): void
    + getCategories(): Streamable<String>
    + addCategory(category: String): boolean
    + removeCategory(category: String): boolean
    + createQuantity(amount: long): Quantity
}

interface "Catalog<BonsaiProduct>" as SP_Catalog <<interface>> <<Salespoint>> {
    + save(entity: BonsaiProduct): BonsaiProduct
    + findById(id: ProductIdentifier): Optional<BonsaiProduct>
    + findAll(): Streamable<BonsaiProduct>
    + findByCategory(category: String): Streamable<BonsaiProduct>
    + findByName(name: String): Streamable<BonsaiProduct>
}

interface "UniqueInventory<UniqueInventoryItem>" as SP_UniqueInv <<interface>> <<Salespoint>> {
    + findByProduct(product: Product): Optional<UniqueInventoryItem>
    + findByProductIdentifier(id: ProductIdentifier): Optional<UniqueInventoryItem>
    + save(item: UniqueInventoryItem): UniqueInventoryItem
}

class "UniqueInventoryItem" as SP_InvItem <<Salespoint>> {
    + UniqueInventoryItem(product: Product, quantity: Quantity)
    + getProduct(): Product
    + getQuantity(): Quantity
    + hasSufficientQuantity(quantity: Quantity): boolean
    + increaseQuantity(quantity: Quantity): UniqueInventoryItem
    + decreaseQuantity(quantity: Quantity): UniqueInventoryItem
}

class "InventoryManagement" as SP_InvMgmt <<Salespoint>> {
    + verifyAndUpdate(order: Order): OrderCompletionReport
    + updateStockForCanceledOrder(order: Order): void
}

class "Cart" as SP_Cart <<Salespoint>> {
    + addOrUpdateItem(product: Product, quantity: Quantity): Optional<CartItem>
    + removeItem(identifier: String): void
    + clear(): void
    + isEmpty(): boolean
    + addItemsTo(order: Order): Order
}

class "Order" as SP_Order <<Salespoint>> {
    + getId(): OrderIdentifier
    + getUserAccountIdentifier(): UserAccountIdentifier
    + getDateCreated(): LocalDateTime
    + getOrderStatus(): OrderStatus
    + getPaymentMethod(): PaymentMethod
    + getOrderLines(): Totalable<OrderLine>
    + getChargeLines(): Totalable<ChargeLine>
    + addChargeLine(price: MonetaryAmount, description: String): ChargeLine
    + getTotal(): MonetaryAmount
}

class "OrderLine" as SP_OrderLine <<Salespoint>> {
    + getId(): OrderLineIdentifier
    + refersTo(product: Product): boolean
    + refersTo(identifier: ProductIdentifier): boolean
}

class "ChargeLine" as SP_ChargeLine <<Salespoint>> {
    + getId(): ChargeLineIdentifier
    + getPrice(): MonetaryAmount
    + getDescription(): String
}

interface "OrderManagement<BonsaiOrder>" as SP_OrderMgmt <<interface>> <<Salespoint>> {
    + save(order: BonsaiOrder): BonsaiOrder
    + get(id: OrderIdentifier): Optional<BonsaiOrder>
    + findBy(userAccount: UserAccount): Streamable<BonsaiOrder>
    + findBy(status: OrderStatus): Streamable<BonsaiOrder>
    + findAll(pageable: Pageable): Page<BonsaiOrder>
    + payOrder(order: BonsaiOrder): boolean
    + completeOrder(order: BonsaiOrder): void
    + cancelOrder(order: BonsaiOrder, reason: String): boolean
}

enum "OrderStatus" as SP_OrderStatus <<enumeration>> <<Salespoint>> {
    OPEN
    PAID
    COMPLETED
    CANCELED
}

abstract class "PaymentMethod" as SP_PaymentMethod <<Salespoint>> {
    + getDescription(): String
}

class "UserAccount" as SP_UserAcc <<Salespoint>> {
    + getId(): UserAccountIdentifier
    + getUsername(): String
    + getFirstname(): String
    + getLastname(): String
    + getEmail(): String
    + setFirstname(firstname: String): UserAccount
    + setLastname(lastname: String): UserAccount
    + setEmail(email: String): UserAccount
    + isEnabled(): boolean
    + hasRole(role: Role): boolean
    + getRoles(): Streamable<Role>
    + add(role: Role): boolean
    + remove(role: Role): boolean
    + setEnabled(enabled: boolean): void
}

interface "UserAccountManagement" as SP_UserAccMgmt <<interface>> <<Salespoint>> {
    + create(userName: String, password: UnencryptedPassword, roles: Role...): UserAccount
    + create(userName: String, password: UnencryptedPassword, emailAddress: String, roles: Role...): UserAccount
    + get(id: UserAccountIdentifier): Optional<UserAccount>
    + findByUsername(userName: String): Optional<UserAccount>
    + save(userAccount: UserAccount): UserAccount
    + enable(id: UserAccountIdentifier): void
    + disable(id: UserAccountIdentifier): void
    + findAll(): Streamable<UserAccount>
}

interface "AuthenticationManagement" as SP_AuthMgmt <<interface>> <<Salespoint>> {
    + getCurrentUser(): Optional<UserAccount>
    + matches(candidate: UnencryptedPassword, existing: EncryptedPassword): boolean
    + updateAuthentication(account: UserAccount): void
}

class "Role" as SP_Role <<Salespoint>> {
    + {static} of(name: String): Role
    + getName(): String
}

interface "BusinessTime" as SP_Time <<interface>> <<Salespoint>> {
    + getTime(): LocalDateTime
}

enum ProductCategory <<enumeration>> {
    FERTILIZER
    SOIL
    WATERING_CAN
    PRUNING_TOOL
}

enum SaleUnit <<enumeration>> {
    BAG
    BOX
    SACK
    PIECE
    SET
}

enum ProductStatus <<enumeration>> {
    ACTIVE
    INACTIVE
}

enum ExpiryStatus <<enumeration>> {
    VALID
    EXPIRED
    NOT_APPLICABLE
}

enum PlantType <<enumeration>> {
    BONSAI
    INDOOR_PLANT
    ORCHID
    SUCCULENT_CACTUS
    ORNAMENTAL_FRUIT
    GARDEN_PLANT
    GENERAL
}

enum CarePurpose <<enumeration>> {
    NUTRITION
    ROOT_FLOWER_BOOST
    REPOTTING_SOIL
    WATERING_MISTING
    PRUNING_SHAPING
    BASIC_PEST_CONTROL
}

enum DiscountType <<enumeration>> {
    PERCENTAGE
    FIXED_AMOUNT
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

class BonsaiPaymentMethod <<ValueObject>> {
    - methodType: PaymentMethodType
    - maskedSummary: String
    + getMethodType(): PaymentMethodType
    + getMaskedSummary(): String
}

class BonsaiProduct <<Entity>> {
    - productCode: String
    - category: ProductCategory
    - saleUnit: SaleUnit
    - packagingSpec: String
    - suitablePlantTypes: Set<PlantType>
    - carePurposes: Set<CarePurpose>
    - expiryDate: LocalDate
    - description: String
    - businessStatus: ProductStatus
    + discontinue(): void
    + reactivate(today: LocalDate): void
    + getExpiryStatus(today: LocalDate): ExpiryStatus
    + isExpiredOn(today: LocalDate): boolean
    + isSellableOn(today: LocalDate): boolean
}

class StockReceipt <<Entity>> {
    - id: Long
    - receiptNumber: String
    - product: BonsaiProduct
    - productCode: String
    - productName: String
    - quantity: int
    - stockBefore: int
    - stockAfter: int
    - performedBy: String
    - receivedAt: LocalDateTime
    - receiptNote: String
}

class Voucher <<Entity>> {
    - id: Long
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

class OrderThresholdPolicy <<Entity>> {
    - id: Long
    - enabled: boolean
    - minOrderAmount: long
    - discountAmount: long
    - label: String
    - updatedAt: LocalDateTime
    + isEligible(subtotal: long): boolean
}

class BonsaiOrder <<Entity>> {
    - orderCode: String
    - creatorUsernameSnapshot: String
    - paymentMethodType: PaymentMethodType
    - paymentStatus: PaymentStatus
    - paymentReference: String
    - paymentDetailsSnapshot: String
    - paymentDueDate: LocalDate
    - subtotalAmount: long
    - appliedVoucherCode: String
    - appliedVoucherSnapshot: String
    - totalDiscountAmount: long
    - appliedDiscountsSummary: String
    - completedAt: LocalDateTime
    - cancelReason: String
    - itemSnapshots: List<OrderItemSnapshot>
    + addItemSnapshot(snapshot: OrderItemSnapshot): void
    + getPayableTotal(): long
}

class OrderItemSnapshot <<Embeddable>> {
    - productId: ProductIdentifier
    - productCode: String
    - productName: String
    - packagingSpec: String
    - saleUnit: String
    - unitPriceAtSale: long
    - quantity: int
    - lineTotal: long
}

interface BonsaiCatalog <<Repository>> {
    + existsByProductCode(productCode: String): boolean
    + findByProductCode(productCode: String): Optional<BonsaiProduct>
    + findByBusinessStatus(status: ProductStatus): List<BonsaiProduct>
}

interface StockReceiptRepository <<Repository>> {
    + existsByProduct(product: BonsaiProduct): boolean
    + findAllByOrderByReceivedAtDesc(): List<StockReceipt>
    + findByProductCodeContainingIgnoreCaseOrderByReceivedAtDesc(keyword: String): List<StockReceipt>
}

interface VoucherRepository <<Repository>> {
    + existsByCode(code: String): boolean
    + findByCode(code: String): Optional<Voucher>
    + findAllByOrderByCodeAsc(): List<Voucher>
}

interface OrderThresholdPolicyRepository <<Repository>> {
    + findTopByOrderByIdAsc(): Optional<OrderThresholdPolicy>
    + save(policy: OrderThresholdPolicy): OrderThresholdPolicy
}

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

class PaymentProcessor <<Context>> {
    - strategies: Map<PaymentMethodType, PaymentStrategy>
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
}

class CodPaymentStrategy <<ConcreteStrategy>> {
    + supports(): PaymentMethodType
}

class CreditCardPaymentStrategy <<ConcreteStrategy>> {
    + supports(): PaymentMethodType
}

class BankTransferQrPaymentStrategy <<ConcreteStrategy>> {
    + supports(): PaymentMethodType
}

class PayLaterPaymentStrategy <<ConcreteStrategy>> {
    + {static} MAX_PAY_LATER_LIMIT: long
    + supports(): PaymentMethodType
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

class CustomerRegistrationRequest <<DTO>> {
    - username: String
    - fullName: String
    - email: String
    - password: String
    - confirmPassword: String
}

class AccountService <<Service>> {
    + getCurrentUser(): Optional<UserAccount>
    + findByUsername(username: String): Optional<UserAccount>
    + createIfAbsent(username: String, rawPassword: String, roles: Role...): UserAccount
    + registerCustomer(request: CustomerRegistrationRequest): UserAccount
}

class ProductService <<Service>> {
    + createProduct(request: ProductCreateRequest): ProductDetailView
    + updateProduct(id: ProductIdentifier, request: ProductUpdateRequest): ProductDetailView
    + discontinueProduct(id: ProductIdentifier): ProductDetailView
    + reactivateProduct(id: ProductIdentifier): ProductDetailView
    + searchActiveCatalog(criteria: CatalogSearchCriteria): CatalogSearchResult
    + searchCatalogForManager(criteria: CatalogSearchCriteria): CatalogSearchResult
}

class InventoryService <<Service>> {
    + listStock(filter: String, keyword: String): List<InventoryStockView>
    + restock(productId: ProductIdentifier, quantity: int, note: String, performer: UserAccount): StockReceipt
    + getReceiptHistory(keyword: String): List<StockReceipt>
    - acquirePessimisticLock(product: BonsaiProduct): UniqueInventoryItem
}

class VoucherService <<Service>> {
    + listAll(): List<Voucher>
    + createVoucher(request: VoucherRequest): Voucher
    + updateVoucher(id: Long, request: VoucherRequest): Voucher
    + toggleActive(id: Long): Voucher
    + validateAndGet(code: String, subtotal: long, now: LocalDateTime): Voucher
    + getThresholdPolicy(): OrderThresholdPolicy
    + updateThresholdPolicy(request: ThresholdPolicyRequest): OrderThresholdPolicy
}

class CartService <<Service>> {
    + addItem(cart: Cart, productId: ProductIdentifier, quantity: int): CartView
    + updateItemQuantity(cart: Cart, itemId: String, quantity: int): CartView
    + removeItem(cart: Cart, itemId: String): CartView
    + applyVoucher(cart: Cart, voucherCode: String): CartView
    + removeVoucher(cart: Cart): CartView
    + recalculate(cart: Cart, qrTransferReference: String): CartView
}

class SalesService <<Service>> {
    + checkout(cart: Cart, voucherCode: String, paymentRequest: PaymentRequest, currentUser: UserAccount): CheckoutResult
    - acquirePessimisticLock(product: BonsaiProduct): UniqueInventoryItem
    - buildBonsaiOrder(cart: Cart, breakdown: PriceBreakdown, paymentResult: PaymentExecutionResult, currentUser: UserAccount): BonsaiOrder
}

class OrderQueryService <<Service>> {
    + findOrders(currentUser: UserAccount, status: OrderStatus, keyword: String, pageable: Pageable): Page<OrderSummaryView>
    + getOrderDetail(orderId: OrderIdentifier, currentUser: UserAccount): OrderDetailView
}

class AuthController <<Controller>> {
    + loginPage(): String
    + registerPage(): String
    + register(request: CustomerRegistrationRequest): String
}

class ProductController <<Controller>> {
    + listProducts(criteria: CatalogSearchCriteria): String
    + createProduct(request: ProductCreateRequest): String
    + updateProduct(id: ProductIdentifier, request: ProductUpdateRequest): String
    + discontinueProduct(id: ProductIdentifier): String
    + reactivateProduct(id: ProductIdentifier): String
    + searchCatalog(criteria: CatalogSearchCriteria): String
}

class InventoryController <<Controller>> {
    + listStock(filter: String, keyword: String): String
    + restock(productId: ProductIdentifier, quantity: int, note: String, user: UserAccount): String
    + receiptHistory(keyword: String): String
}

class CartController <<Controller>> {
    + viewCart(cart: Cart): String
    + addItem(cart: Cart, productId: ProductIdentifier, quantity: int): String
    + updateItem(cart: Cart, itemId: String, quantity: int): String
    + removeItem(cart: Cart, itemId: String): String
    + applyVoucher(cart: Cart, voucherCode: String): String
    + removeVoucher(cart: Cart): String
    + checkout(cart: Cart, appliedVoucherCode: String, paymentRequest: PaymentRequest, user: UserAccount): String
}

class VoucherController <<Controller>> {
    + listVouchers(): String
    + createVoucher(request: VoucherRequest): String
    + updateVoucher(id: Long, request: VoucherRequest): String
    + toggleActive(id: Long): String
    + updateThresholdPolicy(request: ThresholdPolicyRequest): String
}

class OrderController <<Controller>> {
    + listOrders(status: OrderStatus, keyword: String, pageable: Pageable, user: UserAccount): String
    + orderDetail(orderId: OrderIdentifier, user: UserAccount): String
}

class SecurityConfig <<Configuration>> {
    + securityFilterChain(http: HttpSecurity): SecurityFilterChain
    + authenticationSuccessHandler(): AuthenticationSuccessHandler
    + authenticationFailureHandler(): AuthenticationFailureHandler
}

class WebMvcConfig <<Configuration>> {
    + addViewControllers(registry: ViewControllerRegistry): void
}

class DataInitializer <<Component>> {
    + initialize(): void
}

class GlobalExceptionHandler <<ControllerAdvice>> {
    + handleBusinessRule(ex: BusinessRuleException): ModelAndView
    + handleAccessDenied(ex: AccessDeniedException): ModelAndView
    + handleNotFound(ex: RuntimeException): ModelAndView
}

abstract class BusinessRuleException <<abstract>> {
    - errorCode: String
    + getErrorCode(): String
}

class InsufficientStockException
class InvalidVoucherException
class ProductNotSellableException
class PriceChangedException
class InvalidPaymentException
class DuplicateUsernameException
class DuplicateEmailException

BonsaiProduct --|> SP_Product
BonsaiOrder --|> SP_Order
BonsaiCatalog --|> SP_Catalog
BonsaiPaymentMethod --|> SP_PaymentMethod
BonsaiPaymentMethod --> "1" PaymentMethodType
BonsaiOrder --> "1" PaymentMethodType
BonsaiOrder --> "1" PaymentStatus
SP_Order --> "0..1" SP_PaymentMethod

BonsaiProduct --> "1" ProductCategory
BonsaiProduct --> "1" SaleUnit
BonsaiProduct --> "1" ProductStatus
BonsaiProduct --> "1..*" PlantType
BonsaiProduct --> "1..*" CarePurpose
BonsaiProduct ..> ExpiryStatus
StockReceipt --> "1" BonsaiProduct
Voucher --> "1" DiscountType
BonsaiOrder *-- "1..*" OrderItemSnapshot
SP_Order *-- "1..*" SP_OrderLine
SP_Order *-- "0..*" SP_ChargeLine
SP_Order --> "1" SP_OrderStatus
SP_UniqueInv ..> SP_InvItem
SP_OrderMgmt ..> SP_InvMgmt : <<event>>
SP_UserAcc --> "0..*" SP_Role

BaseOrderPriceCalculator ..|> PriceCalculator
PricingDecorator ..|> PriceCalculator
PricingDecorator o--> "1" PriceCalculator : -wrappedCalculator
PercentageVoucherDecorator --|> PricingDecorator
FixedAmountVoucherDecorator --|> PricingDecorator
OrderThresholdDiscountDecorator --|> PricingDecorator
PercentageVoucherDecorator --> "1" Voucher : -voucher
FixedAmountVoucherDecorator --> "1" Voucher : -voucher
PricingPipelineFactory ..> PriceCalculator : <<creates>>
PricingPipelineFactory ..> BaseOrderPriceCalculator : <<creates>>
PricingPipelineFactory ..> PercentageVoucherDecorator : <<creates>>
PricingPipelineFactory ..> FixedAmountVoucherDecorator : <<creates>>
PricingPipelineFactory ..> OrderThresholdDiscountDecorator : <<creates>>
PricingPipelineFactory ..> OrderThresholdPolicyRepository : <<uses>>
OrderThresholdPolicyRepository ..> OrderThresholdPolicy : <<manages>>
PriceCalculator ..> PricingContext : <<uses>>
PriceCalculator ..> PriceBreakdown : <<returns>>
PriceBreakdown *-- "0..*" AppliedDiscount : -appliedDiscounts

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
PaymentExecutionResult --> "1" BonsaiPaymentMethod
PaymentExecutionResult --> "1" PaymentStatus

InsufficientStockException --|> BusinessRuleException
InvalidVoucherException --|> BusinessRuleException
ProductNotSellableException --|> BusinessRuleException
PriceChangedException --|> BusinessRuleException
InvalidPaymentException --|> BusinessRuleException
DuplicateUsernameException --|> BusinessRuleException
DuplicateEmailException --|> BusinessRuleException

AuthController ..> AccountService
AuthController ..> CustomerRegistrationRequest : <<uses>>
ProductController ..> ProductService
InventoryController ..> InventoryService
CartController ..> CartService
CartController ..> SalesService
VoucherController ..> VoucherService
OrderController ..> OrderQueryService
OrderController ..> SP_AuthMgmt

AccountService ..> SP_UserAccMgmt
AccountService ..> SP_AuthMgmt
AccountService ..> CustomerRegistrationRequest : <<uses>>
AccountService ..> DuplicateUsernameException : <<throws>>
AccountService ..> DuplicateEmailException : <<throws>>
ProductService ..> BonsaiCatalog
ProductService ..> StockReceiptRepository
ProductService ..> SP_UniqueInv
ProductService ..> SP_Time
InventoryService ..> BonsaiCatalog
InventoryService ..> StockReceiptRepository
InventoryService ..> SP_UniqueInv
InventoryService ..> SP_Time
VoucherService ..> VoucherRepository
VoucherService ..> OrderThresholdPolicyRepository
VoucherService ..> SP_Time
CartService ..> BonsaiCatalog
CartService ..> VoucherService
CartService ..> SP_UniqueInv
CartService ..> SP_Cart
CartService ..> PricingPipelineFactory
CartService ..> PaymentProcessor
CartService ..> SP_Time
SalesService ..> BonsaiCatalog
SalesService ..> VoucherService
SalesService ..> SP_UniqueInv
SalesService ..> SP_OrderMgmt
SalesService ..> PricingPipelineFactory
SalesService ..> PaymentProcessor
SalesService ..> SP_Time
OrderQueryService ..> SP_OrderMgmt
OrderQueryService ..> BonsaiCatalog
OrderQueryService ..> SP_UserAccMgmt

SalesService ..> InsufficientStockException : <<throws>>
SalesService ..> InvalidVoucherException : <<throws>>
SalesService ..> ProductNotSellableException : <<throws>>
SalesService ..> PriceChangedException : <<throws>>
SalesService ..> InvalidPaymentException : <<throws>>
VoucherService ..> InvalidVoucherException : <<throws>>
CartService ..> ProductNotSellableException : <<throws>>
GlobalExceptionHandler ..> BusinessRuleException : <<handles>>

SecurityConfig ..> SP_UserAccMgmt
SecurityConfig ..> SP_Role
DataInitializer ..> AccountService
DataInitializer ..> ProductService
DataInitializer ..> InventoryService
DataInitializer ..> VoucherService

@enduml
```

</details>

---

## 3. Sơ đồ 2 — Zoom View: Miền lõi, Salespoint, Decorator & Payment Strategy (Hỗ trợ in PDF)

Sơ đồ 2 tập trung vào các quan hệ giữa thực thể miền, repository và các kiểu của Salespoint, cùng cả hai cụm mẫu thiết kế chính: **Decorator** (tính giá) và **Strategy** (thanh toán mô phỏng `D15`).

<a id="t07-02"></a>

![Các lớp nghiệp vụ, Salespoint, Decorator và Payment Strategy](images/t07_02.png)

[Xem PNG gốc](images/t07_02.png) · [Phóng to bản SVG](images/t07_02.svg)

<details>
<summary>Xem mã PlantUML</summary>

```plantuml
@startuml
title Core Domain, Salespoint Integration, Decorator and Payment Strategy Zoom View

skinparam shadowing false
skinparam classAttributeIconSize 0
skinparam class {
    StereotypeFontColor<<Salespoint>> #145C61
    BackgroundColor<<Salespoint>> #F1FAF9
    BorderColor<<Salespoint>> #367872
}
skinparam nodesep 40
skinparam ranksep 45
top to bottom direction

class "Product" as Z_Product <<Salespoint>> {
    + getId(): ProductIdentifier
    + getPrice(): MonetaryAmount
    + addCategory(category: String): boolean
    + createQuantity(amount: long): Quantity
}

interface "Catalog<BonsaiProduct>" as Z_Catalog <<interface>> <<Salespoint>> {
    + save(entity: BonsaiProduct): BonsaiProduct
    + findById(id: ProductIdentifier): Optional<BonsaiProduct>
    + findByCategory(category: String): Streamable<BonsaiProduct>
    + findByName(name: String): Streamable<BonsaiProduct>
}

interface "UniqueInventory<UniqueInventoryItem>" as Z_UniqueInv <<interface>> <<Salespoint>> {
    + findByProduct(product: Product): Optional<UniqueInventoryItem>
    + save(item: UniqueInventoryItem): UniqueInventoryItem
}

class "UniqueInventoryItem" as Z_InvItem <<Salespoint>> {
    + hasSufficientQuantity(quantity: Quantity): boolean
    + increaseQuantity(quantity: Quantity): UniqueInventoryItem
    + decreaseQuantity(quantity: Quantity): UniqueInventoryItem
}

class "Order" as Z_Order <<Salespoint>> {
    + getId(): OrderIdentifier
    + getOrderStatus(): OrderStatus
    + getPaymentMethod(): PaymentMethod
    + addChargeLine(price: MonetaryAmount, description: String): ChargeLine
    + getTotal(): MonetaryAmount
}

abstract class "PaymentMethod" as Z_PaymentMethod <<Salespoint>> {
    + getDescription(): String
}

interface "OrderManagement<BonsaiOrder>" as Z_OrderMgmt <<interface>> <<Salespoint>> {
    + save(order: BonsaiOrder): BonsaiOrder
    + payOrder(order: BonsaiOrder): boolean
    + completeOrder(order: BonsaiOrder): void
    + cancelOrder(order: BonsaiOrder, reason: String): boolean
}

class BonsaiProduct <<Entity>> {
    - productCode: String
    - category: ProductCategory
    - saleUnit: SaleUnit
    - packagingSpec: String
    - suitablePlantTypes: Set<PlantType>
    - carePurposes: Set<CarePurpose>
    - expiryDate: LocalDate
    - businessStatus: ProductStatus
    + discontinue(): void
    + reactivate(today: LocalDate): void
    + getExpiryStatus(today: LocalDate): ExpiryStatus
}

interface BonsaiCatalog <<Repository>> {
    + existsByProductCode(code: String): boolean
    + findByBusinessStatus(status: ProductStatus): List<BonsaiProduct>
}

class StockReceipt <<Entity>> {
    - receiptNumber: String
    - quantity: int
    - stockBefore: int
    - stockAfter: int
    - performedBy: String
    - receivedAt: LocalDateTime
    - receiptNote: String
}

class BonsaiOrder <<Entity>> {
    - orderCode: String
    - creatorUsernameSnapshot: String
    - paymentMethodType: PaymentMethodType
    - paymentStatus: PaymentStatus
    - paymentReference: String
    - paymentDetailsSnapshot: String
    - paymentDueDate: LocalDate
    - subtotalAmount: long
    - appliedVoucherCode: String
    - appliedVoucherSnapshot: String
    - totalDiscountAmount: long
    - appliedDiscountsSummary: String
    - itemSnapshots: List<OrderItemSnapshot>
    + getPayableTotal(): long
}

class BonsaiPaymentMethod <<ValueObject>> {
    - methodType: PaymentMethodType
    - maskedSummary: String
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
    + allowedMethodsFor(user: UserAccount): List<PaymentMethodType>
    + validate(request: PaymentRequest, payableTotal: long, currentUser: UserAccount, now: LocalDateTime): void
    + process(request: PaymentRequest, payableTotal: long, orderCode: String, now: LocalDateTime): PaymentExecutionResult
}

interface PaymentStrategy <<interface>> <<Strategy>> {
    + supports(): PaymentMethodType
    + validate(request: PaymentRequest, payableTotal: long, now: LocalDateTime): void
    + execute(request: PaymentRequest, payableTotal: long, orderCode: String, now: LocalDateTime): PaymentExecutionResult
}

class CashPaymentStrategy <<ConcreteStrategy>>
class CodPaymentStrategy <<ConcreteStrategy>>
class CreditCardPaymentStrategy <<ConcreteStrategy>>
class BankTransferQrPaymentStrategy <<ConcreteStrategy>>
class PayLaterPaymentStrategy <<ConcreteStrategy>>

class OrderItemSnapshot <<Embeddable>> {
    - productCode: String
    - productName: String
    - packagingSpec: String
    - unitPriceAtSale: long
    - quantity: int
    - lineTotal: long
}

class Voucher <<Entity>> {
    - code: String
    - discountType: DiscountType
    - discountValue: long
    - maxDiscountAmount: Long
    - minOrderAmount: long
    - validFrom: LocalDateTime
    - validTo: LocalDateTime
    - active: boolean
    + isApplicable(subtotal: long, now: LocalDateTime): boolean
}

class OrderThresholdPolicy <<Entity>> {
    - enabled: boolean
    - minOrderAmount: long
    - discountAmount: long
    - label: String
    - updatedAt: LocalDateTime
    + isEligible(subtotal: long): boolean
}

interface PriceCalculator <<interface>> {
    + calculate(context: PricingContext): PriceBreakdown
}

class BaseOrderPriceCalculator {
    + calculate(context: PricingContext): PriceBreakdown
}

abstract class PricingDecorator <<abstract>> {
    # wrappedCalculator: PriceCalculator
    + calculate(context: PricingContext): PriceBreakdown
    # {abstract} applyDiscount(current: PriceBreakdown, context: PricingContext): PriceBreakdown
}

class PercentageVoucherDecorator {
    - voucher: Voucher
    # applyDiscount(current: PriceBreakdown, context: PricingContext): PriceBreakdown
}

class FixedAmountVoucherDecorator {
    - voucher: Voucher
    # applyDiscount(current: PriceBreakdown, context: PricingContext): PriceBreakdown
}

class OrderThresholdDiscountDecorator {
    - minOrderAmount: long
    - discountAmount: long
    # applyDiscount(current: PriceBreakdown, context: PricingContext): PriceBreakdown
}

class PricingPipelineFactory {
    - thresholdPolicyRepository: OrderThresholdPolicyRepository
    + buildCalculator(voucher: Voucher): PriceCalculator
}

class PriceBreakdown {
    - subtotalAmount: long
    - totalDiscountAmount: long
    - payableTotal: long
    + withDiscount(discount: AppliedDiscount): PriceBreakdown
}

class AppliedDiscount {
    - code: String
    - label: String
    - amount: long
    - sourceType: String
}

BonsaiProduct --|> Z_Product
BonsaiCatalog --|> Z_Catalog
BonsaiOrder --|> Z_Order

Z_UniqueInv ..> Z_InvItem
Z_InvItem --> "1" Z_Product
StockReceipt --> "1" BonsaiProduct
BonsaiOrder *-- "1..*" OrderItemSnapshot
Z_OrderMgmt ..> BonsaiOrder

BaseOrderPriceCalculator ..|> PriceCalculator
PricingDecorator ..|> PriceCalculator
PricingDecorator o--> "1" PriceCalculator : -wrappedCalculator
PercentageVoucherDecorator --|> PricingDecorator
FixedAmountVoucherDecorator --|> PricingDecorator
OrderThresholdDiscountDecorator --|> PricingDecorator
PercentageVoucherDecorator --> "1" Voucher : -voucher
FixedAmountVoucherDecorator --> "1" Voucher : -voucher
PricingPipelineFactory ..> PriceCalculator : <<creates>>
PricingPipelineFactory ..> BaseOrderPriceCalculator : <<creates>>
PricingPipelineFactory ..> PercentageVoucherDecorator : <<creates>>
PricingPipelineFactory ..> FixedAmountVoucherDecorator : <<creates>>
PricingPipelineFactory ..> OrderThresholdDiscountDecorator : <<creates>>
PricingPipelineFactory ..> OrderThresholdPolicy : <<reads>>
PriceCalculator ..> PriceBreakdown : <<returns>>
PriceBreakdown *-- "0..*" AppliedDiscount : -appliedDiscounts

BonsaiPaymentMethod --|> Z_PaymentMethod
BonsaiOrder --> "1" PaymentMethodType
BonsaiOrder --> "1" PaymentStatus
Z_Order --> "0..1" Z_PaymentMethod
PaymentProcessor o--> "1..*" PaymentStrategy : -strategies
CashPaymentStrategy ..|> PaymentStrategy
CodPaymentStrategy ..|> PaymentStrategy
CreditCardPaymentStrategy ..|> PaymentStrategy
BankTransferQrPaymentStrategy ..|> PaymentStrategy
PayLaterPaymentStrategy ..|> PaymentStrategy
PaymentProcessor ..> BonsaiPaymentMethod : <<creates>>

@enduml
```

</details>

---

Xem thêm [sơ đồ lớp thực thể và quan hệ JPA](README.md#entity).

## 4. Ma trận kiểm chứng tính nhất quán liên sơ đồ (`T04` ↔ `T05` ↔ `T06` ↔ `T07`)

| Hạng mục / Lớp chuẩn | `T04` (Use Case, Analysis, Seq `3a`/`3b`/`4`) | `T05` (State, Seq `UC-SAL-01`, Decorator) | `T06` (Component, Seq `2a`/`2b`/`3`) | `T07` (Master DCD & Zoom) | Trạng thái khớp |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **Miền Sản phẩm & Catalog** | `BonsaiProduct`, `BonsaiCatalog`, `ProductController`, `ProductService`, `discontinue()`, `getExpiryStatus(today)`, 6 enums (`ProductCategory`, `SaleUnit`, `ProductStatus`, `ExpiryStatus`, `PlantType`, `CarePurpose`) | Tham chiếu `BonsaiProduct`, `BonsaiCatalog` (`findById`) | `ProductController`, `ProductService`, `BonsaiCatalog`, `Catalog Module` | Đủ thuộc tính, phương thức, enum & kế thừa `Product` / `Catalog<BonsaiProduct>` | **100% khớp** |
| **Miền Kho & Phiếu nhập** | `InventoryRecord` (phân tích), `StockReceipt` (`receiptNumber`), `UniqueInventory`, `UniqueInventoryItem` | `UniqueInventory`, `UniqueInventoryItem`, `InventoryManagement` (internal), `StockReceipt`, `acquirePessimisticLock` | `InventoryController`, `InventoryService`, `StockReceiptRepository`, `Inventory Module` | Đủ `receiptNumber` (`GUID`), `existsByProduct`, `InventoryService.acquirePessimisticLock` (`D11`, `D12`) | **100% khớp** |
| **Tính giá và khuyến mãi (`EX-05`)** | [T04 Sơ đồ 2](T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-02) mô hình thuần lớp miền (`Voucher`, `OrderThresholdPolicy`, `Order`) | [Sơ đồ 3](T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-03) chi tiết hóa Decorator, Factory, Template Method và Value Objects | `Pricing Decorator Pipeline`, `OrderThresholdPolicyRepository`, `VoucherController`, `VoucherService`, `VoucherRepository` | `PricingPipelineFactory` tạo bộ tính. `PricingDecorator` bọc một `PriceCalculator`, gọi bộ tính bên trong rồi áp dụng `applyDiscount()`. | **Khớp** |
| **Thanh toán mô phỏng (`FR-09`, `D15`, `D17`)** | [T04 Sơ đồ 2](T04_use_case_analysis_class_sequence_san_pham_catalog.md#t04-02) mô hình thuần miền `Payment`, `PaymentMethodType` (gồm `CASH`), `PaymentStatus` | [Sơ đồ 4](T05_state_sequence_ban_hang_decorator_inventory_orders.md#t05-04) chi tiết hóa **Strategy Pattern** (05 chiến lược tách kênh) + `BonsaiPaymentMethod` + `InvalidPaymentException` | `Payment Strategy Pipeline` trong `Business Services`, nối từ `CartService` và `SalesService` | Đủ `PaymentProcessor` (`allowedMethodsFor`, `validate` có kiểm tra kênh), `PaymentStrategy`, **05 Concrete Strategies** (thêm `CashPaymentStrategy`), `PaymentRequest` (`cashReceived`), `BonsaiPaymentMethod extends PaymentMethod`, `InvalidPaymentException` | **Khớp** |
| **Miền Đơn hàng & Mua hàng** | `Order` (`orderCode`), `OrderLine`, `OrderItemSnapshot`, `ShoppingCart`, `CartItem`, `OrderStatus` | `BonsaiOrder` (`orderCode` dạng `GUID`, snapshot thanh toán), `OrderItemSnapshot`, `OrderStatus`, `Cart`, `OrderManagement`, `ChargeLine`, **`CartController`** *(`STAFF` & `CUSTOMER`)*, `SalesService`, `CartService` | **`CartController`** *(`STAFF` & `CUSTOMER`)*, `OrderController`, `OrderQueryService` (`MANAGER` toàn cửa hàng; `STAFF` thuần & `CUSTOMER` chỉ đơn mình), `Orders Module` | Đủ `BonsaiOrder extends Order`, `CartController` (`@SessionAttributes({"cart", "appliedVoucherCode", "qrTransferReference"})`), `OrderQueryService` | **100% khớp** |
| **Tài khoản, Bảo mật & Nền tảng** | `UserAccount`, `RoleType` (`MANAGER`/`STAFF`/`CUSTOMER`; khách tự đăng ký `CUSTOMER` — `D16`; `STAFF` & `CUSTOMER` mua/bán) | `BusinessTime` (`UTC+7`), `PriceChangedException`, `InsufficientStockException`, `InvalidVoucherException`, **`InvalidPaymentException`**, **`DuplicateUsernameException`**, **`DuplicateEmailException`** | `SecurityConfig`, `WebMvcConfig`, `DataInitializer` (**06 tài khoản**: `1M`, `2S`, `1MS`, `2C`), `AuthController` (`registerPage`, `register`), `AccountService` (`registerCustomer`), `CustomerRegistrationRequest`, `T06` Seq `2c` (`UC-AUT-02`), `GlobalExceptionHandler`, `Bootstrap 5` | Đủ `config`, `dto` (`CustomerRegistrationRequest`), `exception` (thêm **`InvalidPaymentException`** `400`, **`DuplicateUsernameException`** `400`, **`DuplicateEmailException`** `400`), `open-in-view: false` | **100% khớp** |
| **Tuyến HTTP & Quy tắc `BR-09`** | `POST /products`, `POST /products/{id}/deactivate`, `GET /catalog?keyword&category&plantType&carePurpose` | `POST /sales/checkout` (`CartController`, PRG `302`) | `GET/POST /register`, `GET/POST /login`, `POST /logout`, `POST /products`, `POST /vouchers/threshold`, `GET /orders?status&keyword&page&size`, `GET /orders/{orderId}` | Khớp toàn bộ phương thức Controller & phụ thuộc Service | **100% khớp** |

---

## 5. Giải thích các Quyết định Thiết kế đáng chú ý (Mục 8.3 & Mục 18)

### 5.1. Nhóm 1 — Phân chia trách nhiệm giữa các lớp & tầng (`NFR-05`, Câu hỏi 2 Mục 18)

1. **Nguyên tắc tách tầng MVC tinh gọn + Service mỏng (`NFR-05`, `D12`):**
   - **06 `Controller`** (`AuthController`, `ProductController`, `InventoryController`, **`CartController`** gộp `POST /sales/checkout` cùng `@SessionAttributes({"cart", "appliedVoucherCode"})`, **`VoucherController`** gộp `OrderThresholdPolicy`, `OrderController`) chỉ làm biên HTTP: nhận DTO, kiểm tra `@Valid`, gọi Service tương ứng và trả view **Bootstrap 5** / PRG redirect. **0** logic tính tiền, tồn kho hay phân quyền dữ liệu trong Controller.
   - Nghiệp vụ tách thành **07 `Service`**, **04 `Repository` tùy chỉnh** (`BonsaiCatalog`, `StockReceiptRepository`, `VoucherRepository`, `OrderThresholdPolicyRepository`); riêng `OrderQueryService` dùng thẳng `OrderManagement<BonsaiOrder>` của Salespoint (không thêm `BonsaiOrderRepository`).
2. **Tách riêng `PricingPipelineFactory` (Decorator — `service.pricing`) và `PaymentProcessor` (Strategy — `service.payment`, `D15`, `D17`):**
   - Cả `CartService` và `SalesService` tái sử dụng `PricingPipelineFactory` (đọc động `OrderThresholdPolicy` từ DB — `D8`, bỏ qua dòng `0 VND`) và `PaymentProcessor` (tự nạp `List<PaymentStrategy>` gồm **05 chiến lược thanh toán mock tách chặt theo kênh**; lọc kênh qua `allowedMethodsFor`, sinh `QrPaymentPreview` cho `/cart` và thực thi `validate`/`process` khi checkout).
3. **Tách `OrderQueryService` khỏi `SalesService` & tắt `open-in-view` (`D13`, `D17`):**
   - `OrderQueryService` thuần chỉ đọc (`@Transactional(readOnly = true)`) cho `FR-12`: **`MANAGER` (và `MANAGER + STAFF`)** xem toàn cửa hàng, còn **`STAFF` thuần và `CUSTOMER`** bị lọc/kiểm tra sở hữu `A-07`; tìm kiếm `orderCode`/`orderId` (riêng `MANAGER` tìm thêm `creatorUsernameSnapshot`), lọc `COMPLETED`/`CANCELED`, dựng DTO độc lập kèm thông tin thanh toán an toàn với `spring.jpa.open-in-view: false`.
4. **Hợp tác hướng đối tượng với Salespoint thay vì kế thừa ép buộc:**
   - Chỉ kế thừa khi có quan hệ *is-a* thực sự (`BonsaiProduct extends Product`, `BonsaiOrder extends Order`, `BonsaiCatalog extends Catalog<BonsaiProduct>`). Các dịch vụ nghiệp vụ dùng **ủy quyền/kết tập (delegation/composition)** để gọi `UniqueInventory`, `OrderManagement`, `UserAccountManagement`, `AuthenticationManagement` và `BusinessTime`, giúp mã nguồn tách biệt và dễ mock khi kiểm thử đơn vị (`NFR-07`).

### 5.2. Nhóm 2 — Chiến lược xử lý lỗi nghiệp vụ chính (`BR-01`..`BR-07`, `EX05-BR06`)

Toàn bộ lỗi nghiệp vụ được chuẩn hóa qua cây ngoại lệ kế thừa **`BusinessRuleException`** (kèm mã `errorCode` và thông báo tiếng Việt thân thiện, không lộ stack trace theo `NFR-01`), được xử lý tập trung tại **`GlobalExceptionHandler`** (hoặc bắt tại Controller để giữ lại dữ liệu biểu mẫu/giỏ hàng):

| Lớp ngoại lệ | Các trường hợp cụ thể từ `T04`–`T06` | Quy tắc | Mã HTTP | Phản hồi UX & Dữ liệu | Tác động tồn kho / Giỏ hàng |
| :--- | :--- | :---: | :---: | :--- | :--- |
| **`ProductNotSellableException`** *(và lỗi SP `T04`)* | - Cố thêm/mua sản phẩm `INACTIVE` (`BR-02`)<br>- `FERTILIZER` thiếu hạn hoặc SP có `expiryDate != null && expiryDate < today` (**`UTC+7`, `Asia/Ho_Chi_Minh`**; `SOIL` `expiryDate == null` vẫn hợp lệ — `D3`)<br>- Cố sửa 4 trường khóa (`expiryDate`, `category`, `saleUnit`, `packagingSpec`) khi đã có tồn/giao dịch (`D4`)<br>- Nhập hàng vào mã `INACTIVE`/hết hạn<br>- `T04`: `DuplicateProductCodeException`, `InvalidProductException`, `InvalidExpiryDateException`, `ProductAlreadyInactiveException` | `BR-02`, `BR-PRD-01..08` | `400` *(hoặc `409` khi lặp ngừng bán)* | Giữ nguyên form/giỏ; báo rõ lý do cụ thể | **0 trừ tồn**; giữ `Cart` |
| **`InvalidVoucherException`** | - Mã không tồn tại, đang tắt, chưa đến hạn, hết hạn (`UTC+7`, `Asia/Ho_Chi_Minh`), chưa đạt `minOrderAmount`, cố nhập 02 mã, hoặc sửa `code` / `PERCENTAGE` ngoài `1..99` / `validTo <= validFrom` (`D8`) | `EX05-BR01`..`06` | `400` | Hiển thị đúng lý do lỗi và **chặn hoàn tất thanh toán** | **0 trừ tồn**; giữ `Cart` |
| **`PriceChangedException`** *(mới — `D10`)* | - `MANAGER` đổi giá bán trong DB trong lúc hàng đang nằm trong `Cart` chờ thanh toán | `BR-03`, `BR-04` | `409` | Rollback transaction, cập nhật giá mới vào giỏ & đánh giá lại voucher, hiện rõ giá cũ → giá mới để người dùng xác nhận lại | **0 lưu đơn, 0 trừ tồn**; giữ `Cart` giá mới |
| **`InsufficientStockException`** | - Chặn cứng vượt tồn ở giỏ (`FR-07`, `D10`), hoặc số lượng `> stockQuantity` / `OrderCompletionFailure` do tranh chấp đồng thời | `BR-05`, `BR-06`, `BR-07` | `409` | Liệt kê từng mặt hàng thiếu (`hiện còn X / đặt Y`) | **Rollback toàn bộ**; giữ `Cart` |
| **`InvalidPaymentException`** *(mới — `D15`, `D17`)* | - **Sai kênh thanh toán:** `STAFF`/`MANAGER + STAFF` gửi `COD`/`PAY_LATER` hoặc `CUSTOMER` gửi `CASH`<br>- `CASH` thiếu `cashReceived` hoặc `< payableTotal`<br>- `COD` thiếu tên/địa chỉ hoặc SĐT sai định dạng<br>- `CREDIT_CARD` sai Luhn, thiếu tên chủ thẻ, hết hạn, CVV sai<br>- `BANK_TRANSFER_QR` chưa xác nhận hoặc sai mã phiên `qrTransferReference`<br>- `PAY_LATER` chưa chấp nhận điều khoản, kỳ hạn khác `14`/`30`, hoặc `payableTotal > 5.000.000 VND` | `PAY-BR01`..`PAY-BR04` | `400` | Giữ `Cart` và giữ các trường hợp lệ trên form thanh toán; báo rõ lỗi từng trường | **0 khóa kho, 0 lưu đơn, 0 trừ tồn** |
| **`DuplicateUsernameException`** *(mới — `D16`)* | - `POST /register` có `username` đã tồn tại sau khi chuẩn hóa chữ thường (kể cả trùng hoa/thường hoặc hai yêu cầu đồng thời vi phạm ràng buộc duy nhất DB) | `FR-01`, `NFR-02`, `D16` | `400` | Render lại `auth/register.html`, báo rõ lỗi ở trường `username`, giữ `username`/`fullName`/`email` và **xóa trắng 2 ô mật khẩu** | Không tạo tài khoản trùng |
| **`DuplicateEmailException`** *(đồng bộ `erd.puml`)* | - `POST /register` có `email` đã tồn tại sau khi chuẩn hóa chữ thường (kể cả trùng hoa/thường hoặc hai yêu cầu đồng thời vi phạm ràng buộc duy nhất DB) | `FR-01`, `NFR-02`, `D16` | `400` | Render lại `auth/register.html`, báo rõ lỗi ở trường `email`, giữ `username`/`fullName`/`email` và **xóa trắng 2 ô mật khẩu** | Không tạo tài khoản trùng |
| **Thanh toán mô phỏng thất bại (`CheckoutResult.paymentFailed`, `D9`, `D15`)** | - Dữ liệu và kênh thanh toán hợp lệ nhưng chọn giả lập thất bại (`simulateSuccess == false`); `SalesService` gọi `orderManagement.cancelOrder(savedOrder, reason)` trong cùng transaction (`OPEN → CANCELED`, `paymentStatus = FAILED`) | `BR-07`, `A-08`, `PAY-BR04` | `200` *(view `/cart`)* | Báo rõ thanh toán thất bại, kèm `orderCode` đơn **`CANCELED`** đã ghi nhận để đối chiếu tại `FR-12` | **Tồn kho ròng `= 0`**; giữ `Cart` |
| **`AccessDeniedException` / `InvalidCsrfTokenException`** | - `STAFF` hoặc `CUSTOMER` gọi URL quản trị/kho/voucher/threshold; **`STAFF` thuần hoặc `CUSTOMER` xem đơn người khác (`A-07`)**<br>- **`MANAGER` thuần** gọi `/cart/**` hoặc `POST /sales/checkout` (`D1`, `D17`)<br>- Thiếu/sai token `_csrf` | `BR-09`, `NFR-02`, `NFR-03` | `403` | Forward `/error` → `BasicErrorController` trả `templates/error/403.html` | **0 thay đổi dữ liệu** |
| **Lỗi không tìm thấy (`ProductNotFoundException`, `OrderNotFoundException`)** | - ID sản phẩm hoặc mã đơn không tồn tại / sai định dạng; hoặc **`STAFF` hoặc `CUSTOMER` truy cập `GET /catalog/{inactiveId}` (`D6`)** | `FR-04`, `FR-12`, `EX-04` | `404` | Trả `templates/error/404.html` với thông báo tiếng Việt rõ nghĩa | Không thay đổi dữ liệu |

*(Lỗi số lượng `<= 0` / không phải số nguyên ở `FR-06`/`FR-07` vi phạm `BR-01` được bắt qua Bean Validation / `BusinessRuleException` trả `400` và giữ nguyên giá trị cũ. Các giá trị tiền do client giả mạo trong request bị bỏ qua hoàn toàn vì `SalesService` và `CartService` luôn tính lại từ DB nguồn — `BR-04`.)*

### 5.3. Nhóm 3 — Cập nhật tồn kho, Đồng thời (Concurrency) & An toàn giao dịch (`BR-05`..`BR-07`, Câu hỏi 5, 6, 13 Mục 18)

1. **Một giao dịch nguyên tử duy nhất (Defense Q5 & Q6, `D9`):**
   - `SalesService.checkout(...)` đặt `@Transactional(rollbackFor = OrderCompletionFailure.class)` bao trọn toàn bộ chuỗi: xác thực `BonsaiProduct`/`PriceChangedException`/`Voucher` → tính giá Decorator (`PricingPipelineFactory`) → kiểm tra thanh toán (`PaymentProcessor.validate` — `InvalidPaymentException`) → khóa & kiểm tra tồn kho → `PaymentProcessor.process` → tạo `BonsaiOrder` + `save` (`OPEN`).
   - Theo `D14`, `D15` và `D17`, `CartController` cho **`STAFF` (`MANAGER + STAFF`) và `CUSTOMER`** truy cập (chặn `MANAGER` thuần `403`), đọc giỏ/mã voucher/mã phiên QR và nhận `currentUser` qua `@LoggedIn`. `SalesService` gắn ID người lập vào đơn. `OrderQueryService` cho **`MANAGER` (và `MANAGER + STAFF`)** xem mọi đơn (chỉ đọc); **`STAFF` thuần và `CUSTOMER`** bị kiểm tra quyền sở hữu `userAccountIdentifier` (`403` nếu xem đơn người khác).
   - Khi lỗi kiểm tra/đổi giá/thiếu tồn (`OrderCompletionFailure`): rollback toàn bộ (`0` đơn lưu, `0` trừ tồn, giữ `Cart`).
   - Khi thanh toán mô phỏng thất bại (`simulateSuccess == false`): gọi `orderManagement.cancelOrder(savedOrder, reason)` **trong cùng transaction** (tuyệt đối không dùng `REQUIRES_NEW` để tránh *self-deadlock* với khóa `PESSIMISTIC_WRITE`) → `Order.java:478–483` phát `OrderCompleted` (`-qty`) rồi `OrderCanceled` (`+qty`), tồn ròng **`= 0`**, commit đơn **`CANCELED`** kèm `cancelReason` và giữ `Cart`.
2. **Ngăn chặn bán vượt đồng thời & tranh chấp nhập–xuất bằng `PESSIMISTIC_WRITE` (`D12`, Defense Q13):**
   - Cả `SalesService.checkout` (sắp xếp `productId` tăng dần chống deadlock) **lẫn `InventoryService.restock`** đều gọi truy vấn tùy chỉnh **`LockModeType.PESSIMISTIC_WRITE`** (`SELECT ... FOR UPDATE`) trên `UniqueInventoryItem`, bảo đảm tồn kho không bao giờ âm (`stock >= 0`) và `stockBefore`/`stockAfter` trên `StockReceipt` luôn chính xác.

### 5.4. Nhóm 4 — Bảo toàn nhất quán lịch sử đơn hàng & Khả năng mở rộng (Defense Q7, Q8, Q10, Q11, Q14)

1. **Đóng băng bản chụp lịch sử bất biến (`BR-08`, `EX05-BR07`, Defense Q7 & Q11):**
   - **`OrderItemSnapshot` (`@Embeddable`):** Sao chép cố định `productCode`, `productName`, `packagingSpec`, `saleUnit`, `unitPriceAtSale`, `quantity`, `lineTotal` tại đúng thời điểm checkout. Đổi tên, đổi giá hoặc ngừng kinh doanh sản phẩm về sau không làm sai lệch bất kỳ đơn hàng cũ nào.
   - **Xóa mềm (`discontinue()`):** `BonsaiProduct` **không bao giờ bị xóa vật lý** (`BR-PRD-04`), giúp bảo toàn toàn vẹn tham chiếu từ `OrderLine`, `OrderItemSnapshot.productId` và `StockReceipt`. Khi tra cứu `FR-12`, `OrderQueryService` đối chiếu *chỉ đọc* để gắn nhãn phụ *"Đã ngừng kinh doanh"* nếu sản phẩm hiện ở trạng thái `INACTIVE`.
   - **Bản chụp giảm giá, thanh toán & người lập đơn:** Mỗi khoản giảm trong `PriceBreakdown` được ghi thành một `ChargeLine` âm trên `BonsaiOrder`; đồng thời lưu `appliedVoucherCode`, `appliedVoucherSnapshot`, `appliedDiscountsSummary`, **`paymentMethodType`**, **`paymentStatus`**, **`paymentReference`** (dạng `GUID`), **`paymentDetailsSnapshot`** (chỉ 4 số cuối thẻ, **không lưu full số thẻ/CVV** — `PAY-BR03`), **`paymentDueDate`** (nếu `PAY_LATER`) và `creatorUsernameSnapshot`.
2. **Thiết kế sẵn sàng mở rộng ở mức vừa đủ (không *over-engineering*):**
   - **Thêm loại sản phẩm mới có thuộc tính đặc thù (Defense Q14):** Bổ sung giá trị vào enum `ProductCategory`, hoặc tạo lớp con kế thừa `BonsaiProduct`. Toàn bộ `BonsaiCatalog`, `UniqueInventory`, `Cart`, `BonsaiOrder` và `SalesService` hoạt động bình thường.
   - **Thêm phương thức thanh toán thứ 6 (Defense Q10, `D15`, `D17`):** Nhờ **Strategy Pattern** (`PaymentProcessor` + `PaymentStrategy` + `BonsaiPaymentMethod extends PaymentMethod`), để bổ sung ví điện tử mô phỏng chỉ cần thêm 01 enum value trong `PaymentMethodType`, 01 lớp `@Component implements PaymentStrategy`, đăng ký kênh trong `allowedMethodsFor` và khối form trên `templates/cart/` — Spring tự inject vào `List<PaymentStrategy>` mà **không phải sửa** `SalesService`, `BonsaiOrder` hay cụm Decorator tính giá.
   - **Thêm loại khuyến mãi mới (Defense Q8):** Nhờ **Decorator Pattern** (`PricingDecorator`) kết hợp bảng cấu hình `OrderThresholdPolicy` trong DB, chỉ cần thêm lớp con mới và đăng ký trong `PricingPipelineFactory` — tuân thủ chặt chẽ nguyên tắc Đóng–Mở (OCP).
   - **Chuẩn phi chức năng (`D13`):** Giao diện dùng **Bootstrap 5** (+ CSS tối thiểu `style.css`), `spring.jpa.open-in-view: false`, múi giờ **`UTC+7` (`Asia/Ho_Chi_Minh`)** ép khi khởi động ứng dụng và định dạng hiển thị **`dd/MM/yyyy HH:mm:ss`**.

---

## 6. Bảng kiểm tra Tiêu chí chấp nhận (`T07` — theo `ke_hoach_giai_doan_dau.md`)

| STT | Tiêu chí chấp nhận trong Kế hoạch `T07` | Vị trí đáp ứng trong tài liệu | Trạng thái |
| :---: | :--- | :--- | :---: |
| 1 | Design Class Diagram tổng thể viết bằng **PlantUML** (100% tiếng Anh ASCII, chuẩn UML 2.5, không `note`, không siêu liên kết SVG giả), biên dịch sạch `-checkonly` và `-tsvg`, dễ đọc khi xuất PDF (kèm Zoom View), nhất quán hoàn toàn với `T04`, `T05`, `T06` | Mục 2 (Master DCD), Mục 3 (Zoom View) & Mục 4 (Ma trận nhất quán liên sơ đồ) | Đạt |
| 2 | Thể hiện đầy đủ các lớp nhóm tự thiết kế (kèm visibility, kiểu tham số/trả về, stereotype), cấu trúc **Decorator Pattern** (`PriceCalculator`, `BaseOrderPriceCalculator`, `PricingDecorator o--> PriceCalculator`, 03 concrete decorators, `PricingPipelineFactory`, `PricingContext`, `PriceBreakdown *-- AppliedDiscount`) và điểm kết nối với 04 mô-đun Salespoint 11.0.0 (`Catalog`, `Inventory`, `Orders`, `User Accounts` + `BusinessTime`) | Mục 1.2, Mục 2 & Mục 3 *(đã xác minh chữ ký trực tiếp từ `salespoint-framework-11.0.0-sources.jar`)* | Đạt |
| 3 | Giải thích rõ ràng đầy đủ **04 nhóm quyết định thiết kế (Mục 8.3)** — phân chia trách nhiệm, xử lý lỗi nghiệp vụ, cập nhật tồn kho & đồng thời, bảo toàn lịch sử đơn hàng — cùng phân tích khả năng mở rộng (Câu hỏi 5, 6, 7, 8, 10, 11, 13, 14 Mục 18) | Mục 5.1 – 5.4 | Đạt |
