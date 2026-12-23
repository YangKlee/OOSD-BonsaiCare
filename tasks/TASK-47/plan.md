# Implementation Plan: TASK-47 — Cài đặt `PricingDecorator` (Template Method), 03 Concrete Decorators và `PricingPipelineFactory`

Source spec: `TASK-47.doc` (thuộc User Story `TASK-45` / `US-08`), `docs/SDD_BonsaiCare.md` (§4.2.1–4.2.3, §7.2 `ADR-05`), `docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md` (`t05_03`, §5)

- **Branch làm việc:** `feat/TASK-45-voucher-decorator-operation`
- **Thư mục kế hoạch:** `tasks/TASK-47/`
- **Task list target:** `tasks/TASK-47/todo.md`
- **Nền tảng đã hoàn thành:** `TASK-46` (commit `4d2ce94` — `PricingContext`, `AppliedDiscount`, `PriceBreakdown`, `PriceCalculator`, `BaseOrderPriceCalculator`, `PricingCoreUnitTest`)
- **Phạm vi:** Hoàn thiện tầng Decorator (`PricingDecorator`, `PercentageVoucherDecorator`, `FixedAmountVoucherDecorator`, `OrderThresholdDiscountDecorator`) và Simple Factory (`PricingPipelineFactory`) đọc cấu hình ngưỡng động từ DB trong package `com.oosd.bonsaicare.service.pricing`. **Không** viết bộ unit test toán học đầy đủ `TC-VCH-01..05` (thuộc `TASK-48`) và **không** tích hợp vào `CartService` / `SalesService` (thuộc `US-11` / `TASK-59`).

## Overview

`TASK-47` hoàn thiện cụm mẫu thiết kế **Decorator + Template Method + Simple Factory** cho động cơ tính giá khuyến mãi xếp chồng (`EX-05`, `D8`, `ADR-05`) trên nền tảng bất biến của `TASK-46`. Lớp trừu tượng `PricingDecorator` khóa cứng trình tự thực thi (gọi tầng trong `wrappedCalculator.calculate(context)` trước rồi ủy quyền cho hook `applyDiscount`), 03 concrete decorators đóng gói từng công thức số nguyên `long` VND (làm tròn xuống, cắt trần, kẹp không âm, bỏ qua dòng `0 VND`), và `PricingPipelineFactory` (`@Component`) đọc bản ghi singleton `OrderThresholdPolicy` qua `OrderThresholdPolicyRepository` để lắp ráp nhất quán chuỗi `BaseOrderPriceCalculator → Voucher Decorator (nếu có) → OrderThresholdDiscountDecorator (nếu enabled)` mà không cần khởi động lại ứng dụng khi `MANAGER` cập nhật chính sách ngưỡng.

## Architecture Decisions

1. **Khóa khung Template Method bằng `final` trên `PricingDecorator.calculate(PricingContext)`:**
   - `PricingDecorator` cài đặt `PriceCalculator`, giữ slot `protected final PriceCalculator wrappedCalculator` (kiểm tra khác `null` tại constructor).
   - Phương thức `public final PriceBreakdown calculate(PricingContext context)` kiểm tra `context != null`, gọi `PriceBreakdown current = wrappedCalculator.calculate(context)` rồi trả về `applyDiscount(current, context)`.
   - Khóa `final` bảo đảm mọi lớp con hiện tại và tương lai không thể bỏ qua tầng trong hoặc đảo ngược thứ tự cộng dồn khuyến mãi.

2. **Thống nhất chữ ký constructor cho `OrderThresholdDiscountDecorator` giữa `T05 (t05_03)` và `TASK-47.doc`:**
   - Sơ đồ PlantUML `t05_03` định nghĩa constructor nguyên thủy `(PriceCalculator wrappedCalculator, long minOrderAmount, long discountAmount, String label)` với 03 trường bất biến (`minOrderAmount`, `discountAmount`, `label`), còn `TASK-47.doc` mô tả đọc `policy.getMinOrderAmount()` và `policy.getDiscountAmount()`.
   - **Quyết định:** Lưu 03 trường bất biến `(minOrderAmount, discountAmount, label)` với constructor chính `(PriceCalculator, long, long, String)` để tách hẳn lớp decorator khỏi JPA Entity khi viết unit test thuần ở `TASK-48`, đồng thời bổ sung constructor tiện ích `(PriceCalculator wrappedCalculator, OrderThresholdPolicy policy)` ủy quyền trực tiếp sang constructor chính sau khi kiểm tra `policy != null`.

3. **Công thức số học nguyên `long` VND và chống tràn số (`EX05-BR02`, `EX05-BR05`, `NFR-04`, `A-04`):**
   - Tuyệt đối không dùng `float`, `double`, `Float`, `Double` trong toàn bộ `com.oosd.bonsaicare.service.pricing`.
   - `PercentageVoucherDecorator`: tính `raw = Math.floorDiv(Math.multiplyExact(context.subtotalAmount(), voucher.getDiscountValue()), 100L)` (tương đương `Math.floorDiv(subtotal * rate, 100L)` nhưng phát hiện sớm tràn `long` nếu có), cắt trần `maxDiscountAmount` khi khác `null`, rồi kẹp `Math.min(discount, current.payableTotal())`.
   - `FixedAmountVoucherDecorator`: tính `discount = Math.min(voucher.getDiscountValue(), current.payableTotal())`.
   - `OrderThresholdDiscountDecorator`: xét điều kiện ngưỡng trên **tạm tính gốc** `context.subtotalAmount() >= minOrderAmount` (không xét trên `current.payableTotal()`, đúng `EX05-BR01` & `D8`), sau đó kẹp mức giảm `discount = Math.min(discountAmount, current.payableTotal())`.

4. **Chặn sinh `AppliedDiscount` / `ChargeLine` `0 VND` ngay tại Concrete Decorator (`EX05-BR08`, `D8`, `AC-4`):**
   - Cả 03 concrete decorators chỉ tạo `AppliedDiscount` và gọi `current.withDiscount(...)` khi `discount > 0L`; nếu `discount <= 0L` (ví dụ giỏ đã về `0 VND` sau tầng voucher) thì trả nguyên `current` để không sinh khoản giảm `0 VND` và tránh kích hoạt ngoại lệ `amount <= 0` của `AppliedDiscount`.
   - Tái sử dụng 03 hằng số `AppliedDiscount.SOURCE_VOUCHER_PERCENTAGE`, `AppliedDiscount.SOURCE_VOUCHER_FIXED`, `AppliedDiscount.SOURCE_ORDER_THRESHOLD` đã định nghĩa ở `TASK-46`.

5. **Ranh giới trách nhiệm giữa `VoucherService` và `PricingPipelineFactory` (`T05 §5.3`):**
   - `PricingPipelineFactory.buildCalculator(Voucher nullableVoucher)` nhận đối tượng `Voucher` đã được `VoucherService` xác thực hợp lệ (hoặc `null` nếu không áp voucher). Factory không gọi `VoucherService`, không ném `InvalidVoucherException` và không kiểm tra lại `validFrom`/`validTo` trong quá trình lắp chuỗi.
   - Factory luôn đọc mới `thresholdPolicyRepository.findTopByOrderByIdAsc()` ở mỗi lần gọi `buildCalculator(...)` (không cache trong bộ nhớ) để mọi thay đổi cấu hình ngưỡng trong DB có hiệu lực ngay ở lượt tính kế tiếp (`D8`, `AC-5`). Nếu DB chưa có bản ghi hoặc `policy.isEnabled() == false` hoặc `policy.getDiscountAmount() <= 0L`, bỏ qua tầng `OrderThresholdDiscountDecorator`.

6. **Quy ước `label` và `code` khi tạo `AppliedDiscount`:**
   - Voucher decorators (`PercentageVoucherDecorator`, `FixedAmountVoucherDecorator`): truyền `code = voucher.getCode()`, `label = "Voucher " + voucher.getCode() + " - " + voucher.getDescription()` (đảm bảo luôn không rỗng vì `Voucher` đã ràng buộc `description` 2–200 ký tự).
   - `OrderThresholdDiscountDecorator`: truyền `code = null` (được `AppliedDiscount` hỗ trợ rõ ràng cho ưu đãi tự động) và `label = this.label` (lấy từ `OrderThresholdPolicy.getLabel()`).

7. **Cô lập tầng `service.pricing` (`DoD`, `NFR-07`):**
   - Package `com.oosd.bonsaicare.service.pricing` chỉ được phép phụ thuộc JDK chuẩn, `org.springframework.stereotype.Component` (tại `PricingPipelineFactory`), `com.oosd.bonsaicare.model.{Voucher, DiscountType, OrderThresholdPolicy}` và `com.oosd.bonsaicare.repository.OrderThresholdPolicyRepository`.
   - Nghiêm cấm phụ thuộc vào `controller`, `security`, `inventory` hoặc Salespoint `Order`/`Cart`.

## Dependency Graph

```
[Đã xong ở TASK-46]
PricingContext, AppliedDiscount, PriceBreakdown, PriceCalculator, BaseOrderPriceCalculator
        │
        ▼
Task 1: PricingDecorator (abstract class — Template Method)
        │
        ├──► Task 2: PercentageVoucherDecorator (dùng Voucher, DiscountType)
        ├──► Task 3: FixedAmountVoucherDecorator (dùng Voucher, DiscountType)
        └──► Task 4: OrderThresholdDiscountDecorator (dùng OrderThresholdPolicy)
                │
                ▼
        Task 5: PricingPipelineFactory (@Component, dùng OrderThresholdPolicyRepository)
                │
                ▼
        Task 6: Kiểm tra biên dịch JDK 25, rà soát Javadoc & ranh giới phụ thuộc
                │
                └──► Mở khóa TASK-48 (Unit test toán học TC-VCH-01..05)
```

*(Tasks 2, 3 và 4 độc lập với nhau sau khi Task 1 hoàn tất, có thể cài đặt song song hoặc tuần tự.)*

## Task List

### Phase 1: Abstract Decorator (Template Method)
- [ ] Task 1: Cài đặt lớp trừu tượng `PricingDecorator` với Template Method `final calculate(PricingContext)` và abstract hook `applyDiscount(PriceBreakdown, PricingContext)`

### Phase 2: 03 Concrete Decorators
- [ ] Task 2: Cài đặt `PercentageVoucherDecorator` (làm tròn xuống `floorDiv`, cắt trần `maxDiscountAmount`, kẹp `payableTotal`, bỏ qua `<= 0`)
- [ ] Task 3: Cài đặt `FixedAmountVoucherDecorator` (kẹp `min(value, payableTotal)`, bỏ qua `<= 0`)
- [ ] Task 4: Cài đặt `OrderThresholdDiscountDecorator` (xét ngưỡng trên `context.subtotalAmount()` gốc, kẹp `payableTotal`, bỏ qua `== 0`)

### Checkpoint: Decorators Layer
- [ ] `.\mvnw.cmd test-compile` biên dịch sạch trên JDK 25
- [ ] Đối chiếu công thức số học nguyên `long` và hành vi bỏ qua dòng `0 VND` trên cả 03 concrete decorators

### Phase 3: Simple Factory & Verification
- [ ] Task 5: Cài đặt `@Component PricingPipelineFactory` đọc động `OrderThresholdPolicyRepository.findTopByOrderByIdAsc()` và lắp đúng thứ tự chuỗi Decorator
- [ ] Task 6: Rà soát Javadoc, kiểm tra cô lập package (`controller`/`security`/`inventory`), kiểm tra cấm `float`/`double` và chạy build/test hiện có (`PricingCoreUnitTest`)

### Checkpoint: Complete (DoD)
- [ ] Tất cả tiêu chí nghiệm thu của `TASK-47` đạt
- [ ] `.\mvnw.cmd test-compile` và `.\mvnw.cmd test -Dtest=PricingCoreUnitTest` xanh trên JDK 25
- [ ] Sẵn sàng bàn giao sang `TASK-48`

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Tràn số `long` khi nhân `subtotalAmount * rate` với giá trị cực lớn | Low | Dùng `Math.multiplyExact(context.subtotalAmount(), rate)` trước `Math.floorDiv(..., 100L)` để fail-fast thay vì tràn âm âm thầm. |
| Truyền nhầm `Voucher` sai `DiscountType` trực tiếp vào concrete decorator (ví dụ truyền `FIXED_AMOUNT` vào `PercentageVoucherDecorator`) | Med | Kiểm tra `voucher.getDiscountType()` ngay trong constructor của từng concrete decorator và ném `IllegalArgumentException` rõ ràng. |
| Sinh `AppliedDiscount` với `amount == 0` khi tầng voucher đã giảm hết về `0 VND` | High | Kiểm tra `if (discount <= 0L) return current;` trước khi khởi tạo `AppliedDiscount` ở cả 03 concrete decorators (`EX05-BR08`, `D8`). |
| Xét ngưỡng `OrderThresholdDiscountDecorator` nhầm trên `current.payableTotal()` thay vì `context.subtotalAmount()` gốc | High | Ghi chú tường minh trong Javadoc và đối chiếu trực tiếp `context.subtotalAmount() >= minOrderAmount` (khớp `AC-3` và `D8`). |
| DB chưa có bản ghi `order_threshold_policy` trong môi trường test hoặc khởi tạo mới | Med | Xử lý an toàn `Optional.empty()` từ `findTopByOrderByIdAsc()` bằng cách bỏ qua tầng `OrderThresholdDiscountDecorator` thay vì ném `NoSuchElementException`. |

## Open Questions

- Không có câu hỏi mở chặn cài đặt; toàn bộ hợp đồng lớp, kiểu dữ liệu và quy tắc nghiệp vụ đã được chốt nhất quán giữa `TASK-45.doc`, `TASK-47.doc`, `TASK-46` (`4d2ce94`), `SDD §4.2.1–4.2.3` và `T05 (t05_03)`.
