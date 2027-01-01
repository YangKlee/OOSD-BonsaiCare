# Implementation Plan: TASK-69 — Tạo `OrderSummaryView` DTO và cài đặt `OrderQueryService.findOrders` phân trang theo phạm vi vai trò

Source spec: `TASK-69.doc` (thuộc User Story `TASK-68` / `US-13`), `docs/SDD_BonsaiCare.md` (§4.1, §4.3 F, §5.1.6, §6.2, `GAP-03`), `docs/SRS_BonsaiCare.md` (`FR-12.1`, `FR-12.2`, `BR-09`, `A-07`, `D11`, `D12`, `D18`), `docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md` (`t06_04`, Hình 13/14)

- **Parent User Story:** `TASK-68` (`[US-13] Tra cứu, tìm kiếm và lọc danh sách đơn hàng phân trang theo phạm vi vai trò`)
- **Sub-task:** `TASK-69` (`Tạo OrderSummaryView DTO và cài đặt OrderQueryService.findOrders phân trang theo phạm vi vai trò`)
- **Branch làm việc:** `feat/TASK-68-orders-search-filter-paging` (giữ toàn bộ commit trên nhánh tính năng này, không tạo nhánh mới và không tự ý mở Pull Request khi chưa được yêu cầu)
- **Thư mục kế hoạch:** `tasks/TASK-69/`
- **Task list target:** `tasks/TASK-69/todo.md`
- **Nền tảng hiện có:** `OrderQueryService` đã triển khai `getOrderDetail(String, UserAccount)` cùng `OrderDetailView` và `OrderPaymentSnapshotFormatter` (từ `TASK-72` / `US-14`); `BonsaiOrder` đã có sẵn các trường `orderCode`, `creatorUsernameSnapshot`, `paymentMethodTypeCode`, `paymentStatusCode`, `totalDiscountAmount`, `cancelReason`, `completedAt` và phương thức `getPayableTotal()`.
- **Phạm vi:** Tạo Java `record` bất biến `com.oosd.bonsaicare.dto.OrderSummaryView` và bổ sung phương thức `Page<OrderSummaryView> findOrders(UserAccount currentUser, String status, String keyword, Pageable pageable)` vào `com.oosd.bonsaicare.service.OrderQueryService`. **Không** cài đặt route `GET /orders` hay template `order/list.html` (thuộc `TASK-70`), **không** viết bộ Integration Test `OrderController` (thuộc `TASK-71`) và **không** viết bộ Unit Test toàn diện cho `findOrders` (thuộc `TASK-91`).

## Overview

`TASK-69` triển khai tầng dịch vụ đọc chỉ đọc (`@Transactional(readOnly = true)`) cho chức năng tra cứu, tìm kiếm, lọc và phân trang lịch sử đơn hàng của `US-13`, đóng khoảng cách `GAP-03` trong SDD. Dịch vụ `OrderQueryService.findOrders(...)` sử dụng trực tiếp `OrderManagement<BonsaiOrder>` của Salespoint 11.0.0 theo quyết định `D12` (không tạo thêm `BonsaiOrderRepository`), cưỡng chế cô lập quyền sở hữu `A-07` ở lớp Service để `STAFF` thuần chỉ nhận đúng tập đơn và tổng số lượng đơn do chính tài khoản mình lập, còn `MANAGER` (bao gồm `MANAGER + STAFF`) xem được toàn bộ đơn của cửa hàng và tìm thêm theo `creatorUsernameSnapshot`. Toàn bộ thực thể được ánh xạ hoàn tất sang `OrderSummaryView` ngay trong transaction để an toàn tuyệt đối khi `spring.jpa.open-in-view: false`, không chạm vào các collection lazy như `itemSnapshots` và không rò rỉ dữ liệu người mua vãng lai (`customerName`, `customerPhone`) ra màn hình danh sách.

## Quy định Git Branch & Commit (Bắt buộc)

Mọi thay đổi trong quá trình thực hiện `TASK-69` phải tuân thủ nghiêm ngặt quy định quản lý mã nguồn của dự án:

- **Branch duy nhất:** Thực hiện và commit trực tiếp trên nhánh `feat/TASK-68-orders-search-filter-paging`. Không tách nhánh con mới và không tạo Pull Request nếu chưa có yêu cầu tường minh.
- **Định dạng Commit Message (Conventional Commits):**
  - Cú pháp chuẩn: `<type>(<scope>): <mô tả ngắn gọn, rõ ý định> (TASK-69)`
  - Ví dụ hợp lệ theo lịch sử kho mã:
    - `docs(orders): thêm kế hoạch triển khai và phân rã tác vụ (TASK-69)`
    - `feat(orders): tạo DTO OrderSummaryView cho danh sách lịch sử đơn hàng (TASK-69)`
    - `feat(orders): cài đặt OrderQueryService.findOrders phân trang theo phạm vi vai trò (TASK-69)`
- **Phạm vi Staging sạch:** Chỉ `git add` đúng các tệp thuộc phạm vi `TASK-69` (`tasks/TASK-69/*`, `OrderSummaryView.java`, `OrderQueryService.java`); tuyệt đối không gộp các tệp đang sửa dở ngoài phạm vi task trên working tree (như `.gitattributes`, `README.md`, `docs/index/*`).
- **Tần suất & Tính nguyên tử:** Mỗi commit phải biên dịch sạch với `.\mvnw.cmd test-compile` và không làm hỏng bộ test hiện có (`OrderQueryDetailUnitTest`).

## Architecture Decisions

1. **Thiết kế `OrderSummaryView` dạng Java `record` bất biến, giữ đúng 10 thành phần chuẩn theo `TASK-69.doc`:**
   - Package: `com.oosd.bonsaicare.dto.OrderSummaryView`.
   - 10 canonical components:
     1. `String orderId`
     2. `String orderCode`
     3. `LocalDateTime createdAt`
     4. `String creatorUsername`
     5. `OrderStatus orderStatus`
     6. `PaymentMethodType paymentMethodType` *(cho phép `null` để tương thích đọc đơn lịch sử trước `D18` như `COD`/`PAY_LATER`, đồng bộ với `OrderDetailView`)*
     7. `PaymentStatus paymentStatus` *(cho phép `null` cho trạng thái lịch sử trước `D18` như `PENDING_COD`/`DEFERRED`)*
     8. `long payableTotal`
     9. `long totalDiscount`
     10. `String cancelReason` *(cho phép `null` với đơn `COMPLETED`)*
   - Compact constructor cưỡng chế preconditions theo Design by Contract (`AGENTS.md §4.1`): kiểm tra `Objects.requireNonNull` cho `orderId`, `orderCode`, `creatorUsername`, `orderStatus`; kiểm tra `payableTotal >= 0L` và `totalDiscount >= 0L`.
   - Không đưa `customerName`, `customerPhone`, `itemSnapshots`, hay `paymentDetailsSnapshot` vào `OrderSummaryView` nhằm bảo vệ dữ liệu người mua (`GAP-03`, `SDD §4.3 F`) và ngăn tuyệt đối query N+1 / `LazyInitializationException` khi `open-in-view: false`.
   - Có thể cung cấp các helper method chỉ đọc gọn nhẹ không làm thay đổi canonical constructor (ví dụ `isCompleted()`, `isCanceled()`, `hasDiscount()`) để thuận tiện cho `TASK-70` (`order/list.html`).

2. **Chiến lược truy vấn `OrderManagement<BonsaiOrder>` theo vai trò (`D12`, `A-07`, `GAP-03`, `t06_04`):**
   - Không tạo `BonsaiOrderRepository`; tái sử dụng hoàn toàn `OrderManagement<BonsaiOrder>` đã được inject vào `OrderQueryService`.
   - Kiểm tra quyền ngay đầu `findOrders(...)` (Fail-Fast):
     - Nếu `currentUser == null` hoặc tài khoản không có cả `ROLE_MANAGER` lẫn `ROLE_STAFF` → ném `AccessDeniedException`.
   - Phân nhánh truy vấn theo vai trò:
     - **Nhánh `MANAGER` (gồm `MANAGER` thuần và `MANAGER + STAFF`):**
       - *Không lọc `status` hợp lệ VÀ không có `keyword`:* Gọi trực tiếp `orderManagement.findAll(effectivePageable)` để phân trang ngay ở tầng CSDL (`Page<BonsaiOrder>`) tránh nạp toàn bộ bảng `ORDERS` vào RAM (`AC-3`, `SDD §6.2`), rồi ánh xạ qua `.map(this::toSummaryView)`.
       - *Có `status` hợp lệ (`COMPLETED` hoặc `CANCELED`):* Gọi `orderManagement.findBy(parsedStatus)` (trả `Streamable<BonsaiOrder>`), lọc thêm `keyword` (nếu có) trên `orderCode` hoặc `creatorUsernameSnapshot` (không phân biệt hoa thường), sắp xếp `createdAt DESC`, rồi cắt trang bằng `PageImpl`.
       - *Không có `status` hợp lệ NHƯNG có `keyword`:* Không được lọc `keyword` trên từng trang lẻ của `findAll(pageable)` vì sẽ bỏ sót kết quả ở các trang sau và làm sai `totalElements`. Truy vấn tập đơn hợp lệ qua `orderManagement.findBy(OrderStatus.COMPLETED)` hợp với `orderManagement.findBy(OrderStatus.CANCELED)` (tự động loại các trạng thái ngoài `COMPLETED`/`CANCELED`), lọc `keyword` theo `orderCode` hoặc `creatorUsernameSnapshot`, sắp xếp `createdAt DESC`, rồi cắt trang bằng `PageImpl`.
     - **Nhánh `STAFF` thuần (`!hasRole(MANAGER)` và `hasRole(STAFF)`):**
       - **Luôn** truy vấn bằng `orderManagement.findBy(currentUser)` (`A-07`, `GAP-03`) — tuyệt đối không gọi `findAll` hay `findBy(OrderStatus)`.
       - Lọc giữ lại các đơn thuộc `{COMPLETED, CANCELED}` (nếu `parsedStatus != null` thì khớp đúng `parsedStatus`).
       - Lọc `keyword` (nếu có) **chỉ** trên `orderCode` (không khớp `creatorUsernameSnapshot` để tuân thủ `FR-12.2` và `TASK-69.doc`).
       - Sắp xếp `createdAt DESC` rồi cắt trang bằng `PageImpl` → đảm bảo cả danh sách lẫn `totalElements`/`totalPages` đều cô lập hoàn toàn cho `currentUser`.

3. **Xử lý an toàn tham số `status`, `keyword` và `Pageable` (Chống lỗi HTTP 500):**
   - **`status`:** Chuẩn hóa `trim().toUpperCase(Locale.ROOT)`. Chỉ chấp nhận `"COMPLETED"` → `OrderStatus.COMPLETED` và `"CANCELED"` → `OrderStatus.CANCELED`. Mọi giá trị `null`, rỗng, `"ALL"`, `"OPEN"`, `"PAID"`, hoặc chuỗi rác như `"INVALID"` đều được hiểu an toàn là `null` (tức không lọc theo một trạng thái đơn lẻ — hiển thị cả `COMPLETED` và `CANCELED`), tuyệt đối không ném `IllegalArgumentException` hay `500`.
   - **`keyword`:** Chuẩn hóa `trim()`; nếu `null` hoặc rỗng thì bỏ qua lọc từ khóa. So khớp chuỗi con không phân biệt chữ hoa/thường (`toLowerCase(Locale.ROOT).contains(...)`), chống `NullPointerException` khi `orderCode` hoặc `creatorUsernameSnapshot` bị `null`.
   - **`Pageable` và tên trường sắp xếp Salespoint (`dateCreated`):**
     - Mặc định `DEFAULT_PAGE_SIZE = 20`, `page = 0`. Nếu `pageable == null` hoặc `pageable.isUnpaged()` → dùng `PageRequest.of(0, 20, DEFAULT_SORT)`. Nếu `pageSize <= 0` hoặc `pageNumber < 0` → chuẩn hóa an toàn (`size = 20`, `page = 0`).
     - **Lưu ý quan trọng về thuộc tính JPA của Salespoint `Order`:** Trường ngày tạo trên `org.salespointframework.order.Order` có tên là `dateCreated` (không phải `createdAt`). Do đó `DEFAULT_SORT` truyền vào `orderManagement.findAll(Pageable)` **bắt buộc** dùng `Sort.by(Sort.Direction.DESC, "dateCreated")` để tránh `PropertyReferenceException` tại runtime; nếu caller truyền `Sort` theo `"createdAt"` thì tự động quy đổi sang `"dateCreated"`.
     - Với sắp xếp in-memory (`Streamable`), dùng `Comparator` theo `resolveCreatedAt(order)` giảm dần (`nullsLast`) kèm tie-breaker theo `orderCode` giảm dần (hoặc `orderId`) để thứ tự trang luôn xác định.
     - Khi `pageNumber` vượt quá tổng số trang trong `PageImpl`, trả `List.of()` kèm đúng `totalElements` (không ném `IndexOutOfBoundsException`).

4. **Đồng nhất thời điểm `createdAt` và ánh xạ an toàn với `open-in-view: false`:**
   - Tái sử dụng quy ước `LocalDateTime createdAt = order.getDateCreated() != null ? order.getDateCreated() : order.getCompletedAt();` giống hệt `getOrderDetail(...)` trong `OrderQueryService`.
   - `toSummaryView(BonsaiOrder order)` chỉ đọc các cột scalar trên bảng `ORDERS` (`getId()`, `getOrderCode()`, `getDateCreated()`, `getCompletedAt()`, `getCreatorUsernameSnapshot()`, `getOrderStatus()`, `getPaymentMethodType()`, `getPaymentStatus()`, `getPayableTotal()`, `getTotalDiscountAmount()`, `getCancelReason()`), không chạm vào `getItemSnapshots()`, `getOrderLines()` hay `getChargeLines()`.

## Dependency Graph

```
[Đã có sẵn từ TASK-72]
BonsaiOrder, PaymentMethodType, PaymentStatus, OrderQueryService (getOrderDetail)
        │
        ▼
Task 1: Tạo record com.oosd.bonsaicare.dto.OrderSummaryView
        │
        ▼
Task 2: Chuẩn hóa tham số đầu vào (status, keyword, Pageable) & helper ánh xạ trong OrderQueryService
        │
        ▼
Task 3: Cài đặt OrderQueryService.findOrders(...) với phân nhánh quyền MANAGER vs STAFF thuần (A-07, GAP-03)
        │
        ▼
Task 4: Rà soát biên dịch JDK 25, kiểm tra hồi quy OrderQueryDetailUnitTest & kiểm chứng open-in-view safety
        │
        ▼
Task 5: Commit theo quy định Conventional Commits lên nhánh feat/TASK-68-orders-search-filter-paging
        │
        ├──► Mở khóa TASK-70 (OrderController GET /orders & order/list.html)
        ├──► Mở khóa TASK-71 (Integration Test danh sách đơn hàng)
        └──► Mở khóa TASK-91 (Unit Test cho OrderQueryService.findOrders)
```

## Task List

### Phase 1: Immutable Read DTO
- [x] Task 1: Tạo `com.oosd.bonsaicare.dto.OrderSummaryView` (`record`) với đầy đủ 10 trường theo đặc tả, compact constructor kiểm tra preconditions và Javadoc tiếng Việt

### Phase 2: Service Query & Role-Based Isolation (`A-07`, `GAP-03`)
- [x] Task 2: Bổ sung các private helper chuẩn hóa `status`, `keyword`, `Pageable` (`size = 20`, `dateCreated DESC`), bộ lọc và hàm ánh xạ `toSummaryView(BonsaiOrder)` vào `OrderQueryService`
- [x] Task 3: Cài đặt phương thức công khai `Page<OrderSummaryView> findOrders(UserAccount currentUser, String status, String keyword, Pageable pageable)` trong `OrderQueryService` phân nhánh chuẩn `MANAGER` vs `STAFF` thuần

### Checkpoint: Implementation Complete
- [x] `.\mvnw.cmd test-compile` biên dịch sạch trên JDK 25
- [x] Không truy cập lazy collection trong `toSummaryView` (`open-in-view: false` safe)

### Phase 3: Verification & Git Compliance
- [x] Task 4: Rà soát Coding Convention (`AGENTS.md §3–§4`), chạy kiểm thử hồi quy `OrderQueryDetailUnitTest` và xác minh toàn bộ tiêu chí DoD
- [x] Task 5: Kiểm tra `git status` / `git diff` và thực hiện commit đúng quy định Conventional Commits lên nhánh `feat/TASK-68-orders-search-filter-paging`

### Checkpoint: Complete (DoD)
- [x] Tất cả tiêu chí nghiệm thu của `TASK-69` đạt
- [x] `.\mvnw.cmd test-compile` và `.\mvnw.cmd test -Dtest=OrderQueryDetailUnitTest` xanh trên JDK 25
- [x] Mọi commit tuân thủ Conventional Commits trên nhánh `feat/TASK-68-orders-search-filter-paging`

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Truyền `Sort.by(DESC, "createdAt")` vào `OrderManagement.findAll(Pageable)` gây `PropertyReferenceException` do Salespoint `Order` dùng tên trường `dateCreated` | High | Luôn dùng hằng `SORT_PROPERTY_DATE_CREATED = "dateCreated"` khi dựng `Pageable` gửi xuống `OrderManagement.findAll`, và map lại nếu caller truyền `"createdAt"`. |
| `MANAGER` lọc theo `keyword` trên kết quả của `findAll(pageable)` làm mất bản ghi ở các trang sau hoặc sai `totalElements` | High | Khi `MANAGER` có `keyword` mà không chọn `status`, kết hợp `findBy(OrderStatus.COMPLETED)` và `findBy(OrderStatus.CANCELED)` rồi mới lọc `keyword`, sắp xếp và phân trang bằng `PageImpl`. |
| `STAFF` thuần bị rò rỉ dữ liệu hoặc tổng số đơn (`totalElements`) của nhân viên khác | High | Cưỡng chế nhánh `!currentUser.hasRole(ROLE_MANAGER)` luôn gọi `orderManagement.findBy(currentUser)` ngay từ đầu; không bao giờ gọi `findAll` hay `findBy(OrderStatus)` cho `STAFF` thuần. |
| Gửi `status=INVALID` hoặc `status=OPEN` gây lỗi `500` hoặc lộ đơn chưa chốt | Med | Parser trạng thái chỉ ánh xạ `COMPLETED` và `CANCELED`; mọi giá trị khác trả `null` an toàn; các nhánh in-memory luôn lọc `status == COMPLETED || status == CANCELED`. |
| `OrderSummaryView` gặp đơn lịch sử trước `D18` (`paymentMethodType == null` hoặc `paymentStatus == null`) ném `NullPointerException` | Med | Chỉ yêu cầu non-null cho `orderId`, `orderCode`, `creatorUsername`, `orderStatus`; giữ `paymentMethodType`, `paymentStatus`, `createdAt`, `cancelReason` nullable giống `OrderDetailView`. |
| Commit nhầm các tệp đang sửa dở ngoài phạm vi `TASK-69` trên working tree | Med | Tuyệt đối không dùng `git add .` hoặc `git add -A`; chỉ stage tường minh các tệp của `TASK-69` và rà `git diff --cached` trước khi commit. |

## Open Questions

- Không có câu hỏi mở chặn triển khai. Lưu ý duy nhất cho `TASK-70` (Controller): khi `OrderController` gọi `orderQueryService.findOrders(...)`, có thể truyền trực tiếp `Pageable` từ `@PageableDefault(size = 20, sort = "dateCreated", direction = Sort.Direction.DESC)` hoặc để `OrderQueryService` tự chuẩn hóa mặc định `size = 20`, `dateCreated DESC`.
