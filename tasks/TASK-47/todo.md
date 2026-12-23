# Task List: TASK-47 — Cài đặt `PricingDecorator` (Template Method), 03 Concrete Decorators và `PricingPipelineFactory`

> **Parent User Story:** `TASK-45` (`[US-08] Xây dựng bộ máy tính giá khuyến mãi xếp chồng theo Decorator, Template Method và Simple Factory`)
> **Sub-task:** `TASK-47` (`Cài đặt PricingDecorator (Template Method), 03 Concrete Decorators và PricingPipelineFactory`)
> **Branch:** `feat/TASK-45-voucher-decorator-operation`
> **Plan chi tiết:** `tasks/TASK-47/plan.md`

---

## Task 1: Cài đặt lớp trừu tượng `PricingDecorator` (Template Method)

**Description:** Tạo lớp trừu tượng `PricingDecorator` cài đặt `PriceCalculator` trong package `com.oosd.bonsaicare.service.pricing`, đóng vai trò Abstract Decorator giữ slot `wrappedCalculator` và cố định trình tự gọi tầng trong trước khi ủy quyền sang hook `applyDiscount` theo Template Method Pattern.

**Acceptance criteria:**
- [ ] Khai báo `public abstract class PricingDecorator implements PriceCalculator` với trường `protected final PriceCalculator wrappedCalculator`.
- [ ] Constructor `protected PricingDecorator(PriceCalculator wrappedCalculator)` kiểm tra `Objects.requireNonNull(wrappedCalculator, ...)`.
- [ ] Phương thức Template Method `public final PriceBreakdown calculate(PricingContext context)` kiểm tra `context != null`, gọi `PriceBreakdown current = wrappedCalculator.calculate(context)` trước rồi trả về `applyDiscount(current, context)`.
- [ ] Khai báo abstract hook `protected abstract PriceBreakdown applyDiscount(PriceBreakdown current, PricingContext context)`.
- [ ] Bổ sung Javadoc giải thích rõ vai trò Template Method và bất biến thứ tự bọc Decorator.

**Verification:**
- [ ] Build succeeds: `.\mvnw.cmd test-compile`
- [ ] Manual check: Đối chiếu chữ ký và modifier (`final calculate`, `protected final wrappedCalculator`, `protected abstract applyDiscount`) khớp `TASK-47.doc`, `SDD §4.2.2` và `T05 (t05_03)`.

**Dependencies:** `TASK-46` (đã hoàn thành ở commit `4d2ce94`)

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/service/pricing/PricingDecorator.java`

**Estimated scope:** XS (1 file)

---

## Task 2: Cài đặt `PercentageVoucherDecorator`

**Description:** Tạo Concrete Decorator `PercentageVoucherDecorator` kế thừa `PricingDecorator` để áp dụng voucher giảm theo phần trăm (`DiscountType.PERCENTAGE`) bằng số học nguyên `long` VND (làm tròn xuống, cắt trần `maxDiscountAmount` nếu có, kẹp theo `current.payableTotal()`, và bỏ qua nếu mức thực giảm `<= 0`).

**Acceptance criteria:**
- [ ] Khai báo `public class PercentageVoucherDecorator extends PricingDecorator` giữ `private final Voucher voucher`.
- [ ] Constructor `public PercentageVoucherDecorator(PriceCalculator wrappedCalculator, Voucher voucher)` kiểm tra `voucher != null` và `voucher.getDiscountType() == DiscountType.PERCENTAGE` (ném `IllegalArgumentException` nếu sai loại).
- [ ] Trong `applyDiscount(PriceBreakdown current, PricingContext context)`: tính `raw = Math.floorDiv(Math.multiplyExact(context.subtotalAmount(), voucher.getDiscountValue()), 100L)`; nếu `voucher.getMaxDiscountAmount() != null` thì cắt trần `Math.min(raw, voucher.getMaxDiscountAmount())`; kẹp `discount = Math.min(capped, current.payableTotal())`.
- [ ] Nếu `discount <= 0L` thì trả về `current` (không tạo `AppliedDiscount`); ngược lại trả về `current.withDiscount(new AppliedDiscount(AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE, voucher.getCode(), label, discount))`.
- [ ] Không sử dụng `float`/`double` và có Javadoc mô tả công thức `EX05-BR02`, `EX05-BR05`.

**Verification:**
- [ ] Build succeeds: `.\mvnw.cmd test-compile`
- [ ] Manual check: Kiểm tra tay 03 kịch bản biên: `subtotal = 205_555` với `10%` trần `50_000` → giảm `20_555`; `subtotal = 700_000` với `10%` trần `50_000` → cắt trần `50_000`; `current.payableTotal() == 0` → trả nguyên `current`.

**Dependencies:** Task 1

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/service/pricing/PercentageVoucherDecorator.java`

**Estimated scope:** S (1 file)

---

## Task 3: Cài đặt `FixedAmountVoucherDecorator`

**Description:** Tạo Concrete Decorator `FixedAmountVoucherDecorator` kế thừa `PricingDecorator` để áp dụng voucher giảm số tiền cố định (`DiscountType.FIXED_AMOUNT`), kẹp mức giảm tối đa bằng `current.payableTotal()` để không âm tiền và bỏ qua khi mức thực giảm `<= 0`.

**Acceptance criteria:**
- [ ] Khai báo `public class FixedAmountVoucherDecorator extends PricingDecorator` giữ `private final Voucher voucher`.
- [ ] Constructor `public FixedAmountVoucherDecorator(PriceCalculator wrappedCalculator, Voucher voucher)` kiểm tra `voucher != null` và `voucher.getDiscountType() == DiscountType.FIXED_AMOUNT` (ném `IllegalArgumentException` nếu sai loại).
- [ ] Trong `applyDiscount(PriceBreakdown current, PricingContext context)`: tính `long discount = Math.min(voucher.getDiscountValue(), current.payableTotal())`.
- [ ] Nếu `discount <= 0L` thì trả về `current`; ngược lại trả về `current.withDiscount(new AppliedDiscount(AppliedDiscount.SOURCE_VOUCHER_FIXED, voucher.getCode(), label, discount))`.
- [ ] Không sử dụng `float`/`double` và có Javadoc mô tả quy tắc chặn âm tiền `EX05-BR05`.

**Verification:**
- [ ] Build succeeds: `.\mvnw.cmd test-compile`
- [ ] Manual check: Kiểm tra tay kịch bản `subtotal = 180_000` áp `GIAM30K` → giảm `30_000`, `payableTotal = 150_000`; kịch bản `subtotal = 60_000` áp `TANG100K` → chỉ ghi nhận thực giảm `60_000`, `payableTotal = 0`.

**Dependencies:** Task 1

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/service/pricing/FixedAmountVoucherDecorator.java`

**Estimated scope:** S (1 file)

---

## Task 4: Cài đặt `OrderThresholdDiscountDecorator`

**Description:** Tạo Concrete Decorator `OrderThresholdDiscountDecorator` kế thừa `PricingDecorator` để áp dụng ưu đãi tự động theo ngưỡng đơn hàng, luôn đối chiếu ngưỡng trên tạm tính gốc `context.subtotalAmount()`, kẹp mức giảm theo `current.payableTotal()`, và bỏ qua hoàn toàn khi `discount == 0 VND` (`D8`).

**Acceptance criteria:**
- [ ] Khai báo `public class OrderThresholdDiscountDecorator extends PricingDecorator` giữ các trường bất biến `minOrderAmount`, `discountAmount`, `label`.
- [ ] Cung cấp constructor chính `public OrderThresholdDiscountDecorator(PriceCalculator wrappedCalculator, long minOrderAmount, long discountAmount, String label)` (kiểm tra `minOrderAmount >= 0`, `discountAmount >= 0`, `label` không rỗng) khớp `T05 (t05_03)`, kèm constructor tiện ích `public OrderThresholdDiscountDecorator(PriceCalculator wrappedCalculator, OrderThresholdPolicy policy)` kiểm tra `policy != null`.
- [ ] Trong `applyDiscount(PriceBreakdown current, PricingContext context)`: nếu `context.subtotalAmount() < minOrderAmount` trả về `current`; ngược lại tính `long discount = Math.min(discountAmount, current.payableTotal())`.
- [ ] Nếu `discount <= 0L` trả về `current` (không sinh `AppliedDiscount` `0 VND`, khớp `D8` và `AC-4`); ngược lại trả về `current.withDiscount(new AppliedDiscount(AppliedDiscount.SOURCE_ORDER_THRESHOLD, null, label, discount))`.
- [ ] Javadoc giải thích rõ quy tắc xét ngưỡng trên tạm tính gốc (`context.subtotalAmount()`) và bỏ qua dòng `0 VND`.

**Verification:**
- [ ] Build succeeds: `.\mvnw.cmd test-compile`
- [ ] Manual check: Kiểm tra tay kịch bản `AC-3` (giỏ `600_000`, sau voucher còn `550_000` hoặc ngay cả khi sau voucher `< 500_000` nhưng gốc `>= 500_000` vẫn đạt ngưỡng) và `AC-4` (sau voucher `payableTotal == 0` → bỏ qua tầng ngưỡng, không sinh dòng `0 VND`).

**Dependencies:** Task 1

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/service/pricing/OrderThresholdDiscountDecorator.java`

**Estimated scope:** S (1 file)

---

## Checkpoint: After Tasks 1-4 (Decorators Layer)
- [ ] `.\mvnw.cmd test-compile` biên dịch sạch trên JDK 25
- [ ] Cả 04 lớp mới (`PricingDecorator`, `PercentageVoucherDecorator`, `FixedAmountVoucherDecorator`, `OrderThresholdDiscountDecorator`) không dùng `float`/`double` và tuân thủ hợp đồng `PriceBreakdown` từ `TASK-46`

---

## Task 5: Cài đặt Simple Factory `PricingPipelineFactory`

**Description:** Tạo Spring bean `@Component PricingPipelineFactory` đóng gói việc đọc cấu hình `OrderThresholdPolicy` động từ `OrderThresholdPolicyRepository` và lắp ráp nhất quán chuỗi `PriceCalculator` theo đúng thứ tự `BaseOrderPriceCalculator → Voucher Decorator (nếu có) → OrderThresholdDiscountDecorator (nếu enabled)`.

**Acceptance criteria:**
- [ ] Khai báo `@Component public class PricingPipelineFactory` với constructor injection `OrderThresholdPolicyRepository` (`Objects.requireNonNull`).
- [ ] Cài đặt `public PriceCalculator buildCalculator(Voucher nullableVoucher)`:
  - Khởi tạo gốc `new BaseOrderPriceCalculator()`.
  - Nếu `nullableVoucher != null`: bọc `PercentageVoucherDecorator` khi `DiscountType.PERCENTAGE` hoặc `FixedAmountVoucherDecorator` khi `DiscountType.FIXED_AMOUNT`.
  - Đọc trực tiếp `thresholdPolicyRepository.findTopByOrderByIdAsc()` ở mỗi lần gọi (không cache); nếu tồn tại và `policy.isEnabled()` và `policy.getDiscountAmount() > 0L` thì bọc thêm `OrderThresholdDiscountDecorator`.
- [ ] Trả về kiểu trừu tượng `PriceCalculator`.
- [ ] Javadoc giải thích rõ thứ tự bọc Decorator (`Base → Voucher → OrderThreshold`), lý do đọc động từ DB mỗi lượt (`D8`, `AC-5`), và giả định `nullableVoucher` đã được xác thực ở tầng nghiệp vụ trước khi truyền vào.

**Verification:**
- [ ] Build succeeds: `.\mvnw.cmd test-compile`
- [ ] Manual check: Đối chiếu `OrderThresholdPolicyRepository.findTopByOrderByIdAsc()` và thứ tự bọc khớp `TASK-47.doc`, `SDD §4.2.3` và `T05 (t05_03)`.

**Dependencies:** Tasks 2, 3, 4

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/service/pricing/PricingPipelineFactory.java`

**Estimated scope:** S (1 file)

---

## Task 6: Rà soát Javadoc, cô lập tầng và kiểm tra hồi quy lõi `service.pricing`

**Description:** Kiểm tra toàn diện 05 lớp mới theo Definition of Done của `TASK-47`: biên dịch sạch trên JDK 25, chạy lại unit test lõi từ `TASK-46`, rà soát không rò rỉ phụ thuộc vào Controller/Security/Inventory, không sử dụng `float`/`double`, và bảo đảm Javadoc đầy đủ.

**Acceptance criteria:**
- [ ] Không có bất kỳ import nào tới `controller`, `security`, hoặc `inventory` trong toàn bộ `src/main/java/com/oosd/bonsaicare/service/pricing/`.
- [ ] Không có từ khóa `float`, `double`, `Float`, `Double` trong toàn bộ `src/main/java/com/oosd/bonsaicare/service/pricing/`.
- [ ] Javadoc trên `PricingDecorator`, `OrderThresholdDiscountDecorator` và `PricingPipelineFactory` giải thích rõ thứ tự bọc Decorator và quy tắc xét ngưỡng trên tạm tính gốc.
- [ ] Biên dịch sạch và không làm hỏng bộ test hiện có.

**Verification:**
- [ ] Build succeeds: `.\mvnw.cmd test-compile`
- [ ] Tests pass: `.\mvnw.cmd test -Dtest=PricingCoreUnitTest`
- [ ] Manual check: Quét grep trong `src/main/java/com/oosd/bonsaicare/service/pricing/` kiểm tra import và kiểu số thực.

**Dependencies:** Task 5

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/service/pricing/*.java` (chỉ tinh chỉnh Javadoc nếu cần)

**Estimated scope:** XS (0-5 files, review only)

---

## Checkpoint: Complete (TASK-47 DoD)
- [ ] Tất cả Tasks 1–6 hoàn tất và đã đánh dấu `[x]`
- [ ] `.\mvnw.cmd test-compile` và `.\mvnw.cmd test -Dtest=PricingCoreUnitTest` đạt 100% trên JDK 25
- [ ] Sẵn sàng chuyển sang `TASK-48` (viết bộ unit test toán học `TC-VCH-01..05`)
