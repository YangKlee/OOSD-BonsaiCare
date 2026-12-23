# Implementation Plan: TASK-46 — Cài đặt bộ lõi Decorator tính giá (`service.pricing`)

Source spec: `TASK-46.doc` (thuộc User Story `TASK-45` / `US-08`), `docs/SDD_BonsaiCare.md` (§4.2.1), `docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md` (`t05_03`, §5)

- **Branch làm việc:** `feat/TASK-45-voucher-decorator-operation`
- **Task list target:** `tasks/todo.md`
- **Phạm vi:** Chỉ xây dựng tầng lõi (Value Objects bất biến, Component interface và Concrete Component gốc) cho gói `com.oosd.bonsaicare.service.pricing` kèm bộ unit test thuần. Không cài đặt `PricingDecorator`, 03 concrete decorators hay `PricingPipelineFactory` (thuộc `TASK-47`), và không viết bộ test xếp chồng đầy đủ `TC-VCH-01..05` (thuộc `TASK-48`).

## Overview

`TASK-46` tạo nền tảng bất biến và hợp đồng OOP cho cụm Decorator Pattern `com.oosd.bonsaicare.service.pricing` thuộc `US-08` (`EX-05`). Cụ thể, subtask này định nghĩa 03 Value Object bất biến (`PricingContext`, `AppliedDiscount`, `PriceBreakdown`), interface Component (`PriceCalculator`) và Concrete Component gốc (`BaseOrderPriceCalculator`) dùng hoàn toàn số nguyên `long` VND (cấm `float`/`double`), đảm bảo kẹp không âm `payableTotal = Math.max(0, subtotalAmount - totalDiscountAmount)` và danh sách khoản giảm bất biến (`List.copyOf`). Khi hoàn thành, `TASK-46` mở khóa trực tiếp cho `TASK-47` (cài đặt `PricingDecorator`, 03 concrete decorators và `PricingPipelineFactory`) và `TASK-48` (unit test toán học kiểm chứng).

## Architecture Decisions

1. **Dùng Java 25 `record` cho 03 Value Objects (`PricingContext`, `AppliedDiscount`, `PriceBreakdown`):**
   - Khớp yêu cầu `TASK-46.doc` ("record/immutable") và nhất quán với phong cách mã nguồn hiện có (`InventoryStockView`, v.v.).
   - Tự động cung cấp `equals`, `hashCode`, `toString` và bất biến ở mức ngôn ngữ; bổ sung compact constructor để kiểm tra bất biến đầu vào ngay khi khởi tạo.
2. **Thống nhất chênh lệch nhỏ giữa `TASK-46.doc` và PlantUML `t05_03`:**
   - PlantUML `t05_03` minh họa `PriceBreakdown` dạng class với trường `appliedDiscounts` và getter `getAppliedDiscounts()`, còn `TASK-46.doc` chốt `record` với thành phần `discounts: List<AppliedDiscount>` và thứ tự trường `AppliedDiscount(sourceType, code, label, amount)`.
   - **Quyết định:** Ưu tiên hợp đồng chi tiết trong `TASK-46.doc` (`discounts`, thứ tự `(sourceType, code, label, amount)`), vì đây là tài liệu giao việc trực tiếp cho Sprint 1 và được `TASK-47`/`TASK-48` bám theo.
3. **Định nghĩa hằng số `sourceType` ngay trên `AppliedDiscount`:**
   - Cung cấp 03 hằng số công khai `SOURCE_VOUCHER_PERCENTAGE = "VOUCHER_PERCENTAGE"`, `SOURCE_VOUCHER_FIXED = "VOUCHER_FIXED"`, `SOURCE_ORDER_THRESHOLD = "ORDER_THRESHOLD"` để tránh lỗi gõ sai chuỗi ma thuật (magic string) khi `TASK-47` và `TASK-48` sử dụng.
   - Trường `code` cho phép `null` (hoặc rỗng chuẩn hóa về `null`) đối với `ORDER_THRESHOLD` vì ưu đãi tự động theo ngưỡng không có mã voucher; `sourceType` và `label` bắt buộc không rỗng; `amount` bắt buộc `> 0`.
4. **Phân định rõ trách nhiệm kẹp không âm và bỏ qua giảm `<= 0` tại `PriceBreakdown.withDiscount(...)`:**
   - `AppliedDiscount` chặn `amount <= 0` ngay ở compact constructor (đảm bảo không bao giờ tồn tại đối tượng `AppliedDiscount` với số tiền `<= 0`, khớp `EX05-BR08` / `D8`).
   - `PriceBreakdown.withDiscount(AppliedDiscount discount)` kiểm tra phòng thủ: nếu `discount == null || discount.amount() <= 0` thì trả về chính `this` (no-op).
   - Khi `discount.amount() > 0`, cộng dồn `newTotalDiscount = Math.addExact(this.totalDiscountAmount, discount.amount())`, tính `newPayableTotal = Math.max(0L, this.subtotalAmount - newTotalDiscount)`, và tạo danh sách bất biến mới bằng `List.copyOf(...)`.
   - *Lưu ý phối hợp với `TASK-47`:* Các Concrete Decorator trong `TASK-47` vẫn phải chặn `discount = Math.min(rawDiscount, current.payableTotal())` trước khi tạo `AppliedDiscount` để `AppliedDiscount.amount` phản ánh đúng số tiền thực giảm (AC-4 của `TASK-45`), còn `PriceBreakdown.withDiscount` đóng vai trò lớp bảo vệ thứ hai (defense-in-depth) chống `payableTotal < 0`.
5. **Giữ `BaseOrderPriceCalculator` thuần Java (không gắn `@Component` bắt buộc):**
   - `BaseOrderPriceCalculator` không có trạng thái (stateless) và không phụ thuộc Spring/DB/Security (`NFR-07`). `PricingPipelineFactory` (`TASK-47`) có thể khởi tạo trực tiếp `new BaseOrderPriceCalculator()`, giúp kiểm thử đơn vị cực nhanh mà không cần Spring Context.
6. **100% số nguyên `long` VND (`A-04`, `NFR-04`):**
   - Tuyệt đối không dùng `float`, `double`, `Float`, `Double` trong toàn bộ package `com.oosd.bonsaicare.service.pricing`.

## Dependency Graph

```
PricingContext (record)
AppliedDiscount (record)
        │
        ▼
PriceBreakdown (record, phụ thuộc AppliedDiscount)
        │
        ▼
PriceCalculator (interface, phụ thuộc PricingContext & PriceBreakdown)
        │
        ▼
BaseOrderPriceCalculator (implements PriceCalculator)
        │
        ▼
PricingCoreUnitTest (JUnit 5 + AssertJ, kiểm thử độc lập từng lớp)
        │
        └──► Mở khóa TASK-47 (PricingDecorator, 3 Concrete Decorators, PricingPipelineFactory)
                └──► Mở khóa TASK-48 (Unit test toán học TC-VCH-01..05)
```

## Task List

### Phase 1: Foundation — Immutable Value Objects
- [ ] Task 1: Cài đặt `PricingContext` record với kiểm tra đầu vào bất biến
- [ ] Task 2: Cài đặt `AppliedDiscount` record và bộ hằng số `sourceType`
- [ ] Task 3: Cài đặt `PriceBreakdown` record và phương thức `withDiscount(AppliedDiscount)`

### Checkpoint: Foundation
- [ ] `.\mvnw.cmd test-compile` biên dịch sạch trên JDK 25
- [ ] Kiểm tra không có `float`/`double` trong các Value Objects

### Phase 2: Core Contract — Component & Concrete Component
- [ ] Task 4: Cài đặt interface `PriceCalculator` và lớp `BaseOrderPriceCalculator`

### Checkpoint: Core Contract
- [ ] `.\mvnw.cmd test-compile` biên dịch sạch trên JDK 25
- [ ] Chữ ký phương thức khớp `SDD §4.2.1`, `T05 (t05_03)` và sẵn sàng cho `TASK-47`

### Phase 3: Verification — Pure Unit Tests
- [ ] Task 5: Viết bộ unit test thuần cho `PricingContext`, `AppliedDiscount`, `PriceBreakdown` và `BaseOrderPriceCalculator`

### Checkpoint: Complete (TASK-46 DoD)
- [ ] Toàn bộ unit test mới pass (`.\mvnw.cmd test -Dtest=PricingCoreUnitTest`)
- [ ] Toàn bộ test suite hiện hữu không hồi quy (`.\mvnw.cmd test`)
- [ ] Không tồn tại `float`/`double` trong `com.oosd.bonsaicare.service.pricing`
- [ ] Review kế hoạch & mã nguồn trước khi chuyển sang `TASK-47`

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Sai khác tên thành phần (`discounts` vs `appliedDiscounts`) hoặc thứ tự tham số giữa `TASK-46.doc` và UML `t05_03` gây nhầm khi làm `TASK-47` | Med | Chốt rõ theo `TASK-46.doc` trong plan này và ghi JavaDoc ngắn gọn trên `AppliedDiscount` / `PriceBreakdown` để `TASK-47` tham chiếu thống nhất. |
| Người gọi truyền `List` có thể thay đổi (mutable) vào `PriceBreakdown` hoặc sửa danh sách trả về từ `discounts()` | High | Ép `List.copyOf(discounts)` trong compact constructor và trong `withDiscount(...)`; viết unit test khẳng định `UnsupportedOperationException` khi cố chỉnh sửa. |
| Tràn số `long` hoặc âm tiền khi cộng dồn nhiều `AppliedDiscount` có tổng vượt `subtotalAmount` | Med | Dùng `Math.addExact` cho `totalDiscountAmount` và `Math.max(0L, subtotalAmount - totalDiscountAmount)` cho `payableTotal`; phủ test biên vượt tạm tính. |
| `AppliedDiscount` chặn `amount <= 0` ở constructor khiến test nhánh `withDiscount` nhận `amount <= 0` khó kiểm chứng trực tiếp | Low | `withDiscount` xử lý cả `discount == null` (trả về `this`) lẫn điều kiện phòng thủ `discount.amount() <= 0`; đồng thời viết unit test xác minh `new AppliedDiscount(..., 0)` và số âm ném `IllegalArgumentException`. |
| Lỡ tạo PR hoặc commit nhầm các tệp untracked có sẵn (`TASK-35_checklist.md`, `TASK-85_checklist.md`) | Med | Chỉ `git add` đúng các tệp thuộc `TASK-46` trên nhánh `feat/TASK-45-voucher-decorator-operation`; tuyệt đối không tạo PR. |

## Open Questions

- Không có câu hỏi chặn (blocker). Mọi quy tắc nghiệp vụ (`EX05-BR05`, `EX05-BR08`, `A-04`, `D8`, `NFR-04`, `NFR-07`) đã được chốt đầy đủ trong `TASK-45.doc`, `TASK-46.doc`, `SDD §4.2.1` và `T05`.
