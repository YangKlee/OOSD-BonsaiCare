# Task List: TASK-46 — Cài đặt bộ lõi Decorator tính giá (`service.pricing`)

> **Parent User Story:** `TASK-45` (`[US-08] Xây dựng bộ máy tính giá khuyến mãi xếp chồng theo Decorator, Template Method và Simple Factory`)
> **Sub-task:** `TASK-46` (`Cài đặt PricingContext, PriceBreakdown, AppliedDiscount, PriceCalculator và BaseOrderPriceCalculator`)
> **Branch:** `feat/TASK-45-voucher-decorator-operation`
> **Plan chi tiết:** `tasks/plan.md`

---

## Task 1: Cài đặt `PricingContext` record

**Description:** Tạo Value Object bất biến `PricingContext` trong package `com.oosd.bonsaicare.service.pricing` để mang dữ liệu đầu vào cố định (`subtotalAmount` kiểu `long` VND và mốc thời gian `evaluatedAt` kiểu `LocalDateTime`) xuyên suốt chuỗi Decorator.

**Acceptance criteria:**
- [x] Khai báo `public record PricingContext(long subtotalAmount, LocalDateTime evaluatedAt)` trong `com.oosd.bonsaicare.service.pricing`.
- [x] Compact constructor từ chối `subtotalAmount < 0` (`IllegalArgumentException`) và `evaluatedAt == null` (`NullPointerException` hoặc `IllegalArgumentException`), cho phép `subtotalAmount == 0`.
- [x] Không sử dụng `float` hoặc `double`.

**Verification:**
- [x] Build succeeds: `.\mvnw.cmd test-compile`
- [x] Manual check: Đối chiếu kiểu trường `long` và `LocalDateTime` khớp `TASK-46.doc` và `T05 (t05_03)`.

**Dependencies:** None

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/service/pricing/PricingContext.java`

**Estimated scope:** XS (1 file)

---

## Task 2: Cài đặt `AppliedDiscount` record và hằng số `sourceType`

**Description:** Tạo Value Object bất biến `AppliedDiscount` lưu thông tin từng khoản giảm giá đã áp dụng để ánh xạ 1–1 sang `ChargeLine` âm của Salespoint ở các bước sau. Định nghĩa sẵn 03 hằng số `sourceType` chuẩn để dùng thống nhất trong `TASK-47` và `TASK-48`.

**Acceptance criteria:**
- [x] Khai báo `public record AppliedDiscount(String sourceType, String code, String label, long amount)` kèm 03 hằng số `SOURCE_VOUCHER_PERCENTAGE = "VOUCHER_PERCENTAGE"`, `SOURCE_VOUCHER_FIXED = "VOUCHER_FIXED"`, `SOURCE_ORDER_THRESHOLD = "ORDER_THRESHOLD"`.
- [x] Compact constructor kiểm tra `sourceType` không rỗng, `label` không rỗng (trim khoảng trắng đầu/cuối), và `amount > 0` (ném `IllegalArgumentException` nếu `amount <= 0`).
- [x] Trường `code` cho phép `null` (hoặc chuẩn hóa chuỗi rỗng/blank thành `null`) để hỗ trợ ưu đãi ngưỡng `ORDER_THRESHOLD`.

**Verification:**
- [x] Build succeeds: `.\mvnw.cmd test-compile`
- [x] Manual check: Xác nhận không dùng `float`/`double` và 03 giá trị `sourceType` khớp chính xác `TASK-46.doc` & `SDD §4.2.1`.

**Dependencies:** None

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/service/pricing/AppliedDiscount.java`

**Estimated scope:** XS (1 file)

---

## Task 3: Cài đặt `PriceBreakdown` record và `withDiscount(AppliedDiscount)`

**Description:** Tạo Value Object bất biến `PriceBreakdown` tích lũy kết quả tính giá qua từng tầng Decorator, bảo toàn bất biến cho danh sách khoản giảm (`List.copyOf`), bỏ qua các khoản giảm không hợp lệ (`null` hoặc `amount <= 0`), và luôn kẹp `payableTotal = Math.max(0L, subtotalAmount - totalDiscountAmount)`.

**Acceptance criteria:**
- [x] Khai báo `public record PriceBreakdown(long subtotalAmount, long totalDiscountAmount, long payableTotal, List<AppliedDiscount> discounts)` kèm factory tĩnh `ofBase(long subtotalAmount)` khởi tạo `totalDiscountAmount = 0L`, `payableTotal = subtotalAmount`, `discounts = List.of()`.
- [x] Compact constructor kiểm tra `subtotalAmount >= 0`, `totalDiscountAmount >= 0`, `payableTotal >= 0`, và sao chép phòng thủ `discounts = discounts == null ? List.of() : List.copyOf(discounts)` (từ chối phần tử `null`).
- [x] Phương thức `withDiscount(AppliedDiscount discount)` trả về `this` nếu `discount == null || discount.amount() <= 0`; ngược lại tạo `PriceBreakdown` mới với `totalDiscountAmount` cộng dồn (`Math.addExact`), `payableTotal = Math.max(0L, subtotalAmount - nextTotalDiscount)`, và danh sách `discounts` bất biến mới nối thêm `discount`.

**Verification:**
- [x] Build succeeds: `.\mvnw.cmd test-compile`
- [x] Manual check: Xác nhận `PriceBreakdown` không làm thay đổi trạng thái đối tượng cũ (immutability) và không dùng `float`/`double`.

**Dependencies:** Task 2

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/service/pricing/PriceBreakdown.java`

**Estimated scope:** S (1 file)

---

## Checkpoint: After Tasks 1-3 (Foundation)
- [x] `.\mvnw.cmd test-compile` biên dịch sạch trên JDK 25
- [x] Kiểm tra nhanh không có `float`/`double` trong `src/main/java/com/oosd/bonsaicare/service/pricing/`
- [x] Các Value Objects sẵn sàng làm đầu vào/đầu ra cho `PriceCalculator`

---

## Task 4: Cài đặt `PriceCalculator` interface và `BaseOrderPriceCalculator`

**Description:** Tạo interface Component `PriceCalculator` và lớp Concrete Component gốc `BaseOrderPriceCalculator` khởi tạo `PriceBreakdown` ban đầu từ `PricingContext` trước khi đi qua các tầng Decorator ở `TASK-47`.

**Acceptance criteria:**
- [x] Khai báo `public interface PriceCalculator` với duy nhất phương thức `PriceBreakdown calculate(PricingContext context)`.
- [x] Khai báo `public class BaseOrderPriceCalculator implements PriceCalculator`, kiểm tra `Objects.requireNonNull(context, ...)` và trả về `PriceBreakdown.ofBase(context.subtotalAmount())` (tức `totalDiscountAmount = 0`, `payableTotal = context.subtotalAmount()`, `discounts = List.of()`).
- [x] Không phụ thuộc Spring Context, Repository, DB hay Security (`NFR-07`).

**Verification:**
- [x] Build succeeds: `.\mvnw.cmd test-compile`
- [x] Manual check: Đối chiếu chữ ký `calculate(PricingContext): PriceBreakdown` khớp `SDD §4.2.1` và `T05 (t05_03)`.

**Dependencies:** Task 1, Task 3

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/service/pricing/PriceCalculator.java`
- `src/main/java/com/oosd/bonsaicare/service/pricing/BaseOrderPriceCalculator.java`

**Estimated scope:** S (2 files)

---

## Checkpoint: After Task 4 (Core Contract)
- [x] `.\mvnw.cmd test-compile` biên dịch sạch trên JDK 25
- [x] Đủ toàn bộ 5 tệp mã nguồn chính theo `TASK-46.doc`

---

## Task 5: Viết bộ unit test thuần cho lõi `service.pricing`

**Description:** Viết bộ unit test JUnit 5 + AssertJ thuần (không nạp `@SpringBootTest`, không phụ thuộc DB/Security theo `NFR-07`) để kiểm chứng đầy đủ hành vi bình thường, điều kiện biên và tính bất biến của `PricingContext`, `AppliedDiscount`, `PriceBreakdown` và `BaseOrderPriceCalculator`.

**Acceptance criteria:**
- [x] Kiểm thử `PricingContext`: nhận `subtotalAmount = 0` và số dương lớn; từ chối `subtotalAmount < 0` và `evaluatedAt == null`.
- [x] Kiểm thử `AppliedDiscount`: nhận đúng 3 loại `sourceType` và `code == null` cho `ORDER_THRESHOLD`; từ chối `amount == 0`, `amount < 0`, `sourceType` hoặc `label` rỗng.
- [x] Kiểm thử `PriceBreakdown.withDiscount`:
  - Bỏ qua khi `discount == null` (giữ nguyên `totalDiscountAmount`, `payableTotal`, `discounts`).
  - Cộng dồn nhiều khoản giảm liên tiếp đúng số nguyên `long` và giữ đúng thứ tự trong `discounts`.
  - Kẹp không âm `payableTotal = 0` khi tổng giảm vượt `subtotalAmount` (ví dụ `subtotal = 60_000`, giảm `100_000` → `payableTotal = 0`).
  - Khẳng định danh sách `discounts` bất biến (ném `UnsupportedOperationException` khi gọi `add`/`clear`, và sửa list truyền vào không ảnh hưởng `PriceBreakdown`).
- [x] Kiểm thử `BaseOrderPriceCalculator`: trả về `totalDiscountAmount = 0`, `payableTotal = subtotalAmount`, `discounts` rỗng cho cả `subtotal = 0` và `subtotal > 0`; từ chối `context == null`.

**Verification:**
- [x] Tests pass: `.\mvnw.cmd test -Dtest=PricingCoreUnitTest`
- [x] Full unit suite pass: `.\mvnw.cmd test`
- [x] Build succeeds: `.\mvnw.cmd test-compile`
- [x] No `float`/`double` check: `Select-String -Path "src\main\java\com\oosd\bonsaicare\service\pricing\*.java" -Pattern "\b(float|double|Float|Double)\b"` (kết quả rỗng)

**Dependencies:** Task 4

**Files likely touched:**
- `src/test/java/com/oosd/bonsaicare/service/pricing/PricingCoreUnitTest.java`

**Estimated scope:** S (1 file)

---

## Checkpoint: Complete (TASK-46 Definition of Done)
- [x] Toàn bộ 5 task đã hoàn tất và pass kiểm thử (`.\mvnw.cmd test -Dtest=PricingCoreUnitTest`)
- [x] `.\mvnw.cmd test-compile` sạch lỗi compiler/linter trên JDK 25
- [x] 100% số nguyên `long` VND, không dùng `float`/`double`
- [x] Commit gọn trên nhánh `feat/TASK-45-voucher-decorator-operation` (không tạo PR, không commit nhầm file ngoài phạm vi)
- [ ] Review với người dùng trước khi bắt đầu triển khai mã nguồn hoặc chuyển sang `TASK-47`
