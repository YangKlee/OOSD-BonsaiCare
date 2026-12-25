# Task List: TASK-69 — Tạo `OrderSummaryView` DTO và cài đặt `OrderQueryService.findOrders` phân trang theo phạm vi vai trò

> **Parent User Story:** `TASK-68` (`[US-13] Tra cứu, tìm kiếm và lọc danh sách đơn hàng phân trang theo phạm vi vai trò`)
> **Sub-task:** `TASK-69` (`Tạo OrderSummaryView DTO và cài đặt OrderQueryService.findOrders phân trang theo phạm vi vai trò`)
> **Branch:** `feat/TASK-68-orders-search-filter-paging`
> **Quy định Commit:** Conventional Commits `<type>(<scope>): <mô tả ngắn> (TASK-69)` — commit trực tiếp trên nhánh `feat/TASK-68-orders-search-filter-paging`, không tạo nhánh mới, không mở PR nếu chưa được yêu cầu.
> **Plan chi tiết:** `tasks/TASK-69/plan.md`

---

## Task 1: Tạo `OrderSummaryView` DTO bất biến (`record`)

**Description:** Tạo Java `record` `OrderSummaryView` trong package `com.oosd.bonsaicare.dto` chứa đúng 10 thành phần tóm tắt đơn hàng phục vụ danh sách lịch sử `US-13`, tách biệt hoàn toàn khỏi JPA entity `BonsaiOrder` để an toàn với `spring.jpa.open-in-view: false` và không để lộ thông tin khách vãng lai (`customerName`, `customerPhone`).

**Acceptance criteria:**
- [x] Khai báo `public record OrderSummaryView(...)` trong `com.oosd.bonsaicare.dto` với đúng 10 trường theo `TASK-69.doc`: `String orderId`, `String orderCode`, `LocalDateTime createdAt`, `String creatorUsername`, `OrderStatus orderStatus`, `PaymentMethodType paymentMethodType`, `PaymentStatus paymentStatus`, `long payableTotal`, `long totalDiscount`, `String cancelReason`.
- [x] Compact constructor kiểm tra `Objects.requireNonNull` cho `orderId`, `orderCode`, `creatorUsername`, `orderStatus`; kiểm tra `payableTotal >= 0L` và `totalDiscount >= 0L` (ném `IllegalArgumentException` nếu âm).
- [x] Cho phép `paymentMethodType`, `paymentStatus`, `createdAt`, `cancelReason` là `null` để tương thích đơn lịch sử trước `D18` và đơn `COMPLETED` không có lý do hủy.
- [x] Không chứa `customerName`, `customerPhone`, `itemSnapshots` hay bất kỳ tham chiếu entity Hibernate nào.
- [x] Bổ sung Javadoc tiếng Việt rõ ràng dẫn chiếu `US-13` / `FR-12.1` / `FR-12.2` / `GAP-03` và tuân thủ thụt lề Tab + thứ tự import của `AGENTS.md §3`.

**Verification:**
- [x] Build succeeds: `.\mvnw.cmd test-compile`
- [x] Manual check: Đối chiếu tên và kiểu của cả 10 thành phần khớp hoàn toàn với `TASK-69.doc` và `OrderDetailView`.

**Dependencies:** None

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/dto/OrderSummaryView.java`

**Estimated scope:** XS (1 file)

---

## Task 2: Xây dựng helper chuẩn hóa đầu vào, bộ lọc, sắp xếp và ánh xạ DTO trong `OrderQueryService`

**Description:** Bổ sung các phương thức `private` gọn gàng theo SRP vào `com.oosd.bonsaicare.service.OrderQueryService` để chuẩn hóa `status`, `keyword`, `Pageable` (mặc định `size = 20`, sắp xếp `dateCreated DESC`), lọc an toàn theo phạm vi vai trò, phân trang in-memory chính xác qua `PageImpl`, và ánh xạ `BonsaiOrder → OrderSummaryView` không kích hoạt lazy loading.

**Acceptance criteria:**
- [x] Khai báo các hằng số rõ nghĩa: `DEFAULT_PAGE_SIZE = 20`, `SORT_PROPERTY_DATE_CREATED = "dateCreated"`, `DEFAULT_SORT = Sort.by(Sort.Direction.DESC, SORT_PROPERTY_DATE_CREATED)`.
- [x] Cài đặt `parseOrderStatus(String rawStatus)`: chỉ trả `OrderStatus.COMPLETED` hoặc `OrderStatus.CANCELED` (không phân biệt hoa/thường sau khi `trim()`); mọi giá trị `null`, rỗng hoặc không hợp lệ (ví dụ `"INVALID"`, `"OPEN"`, `"PAID"`) đều trả `null` an toàn, không ném ngoại lệ `500`.
- [x] Cài đặt `normalizeKeyword(String rawKeyword)`: trả `null` nếu `null`/blank, ngược lại trả `rawKeyword.trim().toLowerCase(Locale.ROOT)`.
- [x] Cài đặt `normalizePageable(Pageable pageable)`: nếu `null` hoặc `isUnpaged()` trả `PageRequest.of(0, 20, DEFAULT_SORT)`; đảm bảo `page >= 0`, `size > 0` (mặc định `20`), áp `DEFAULT_SORT` nếu unsorted và quy đổi property `"createdAt"` sang `"dateCreated"` nếu có.
- [x] Cài đặt `matchesKeyword(BonsaiOrder order, String normalizedKeyword, boolean allowCreatorMatch)`: kiểm tra `orderCode` chứa `normalizedKeyword` (null-safe, case-insensitive); chỉ kiểm tra thêm `creatorUsernameSnapshot` khi `allowCreatorMatch == true` (`MANAGER`).
- [x] Cài đặt `toSummaryView(BonsaiOrder order)`: ánh xạ đủ 10 trường sang `OrderSummaryView`, dùng `order.getDateCreated() != null ? order.getDateCreated() : order.getCompletedAt()` cho `createdAt`, tuyệt đối không gọi `getItemSnapshots()`, `getOrderLines()`, hay `getChargeLines()`.
- [x] Cài đặt `toPage(List<BonsaiOrder> matchedOrders, Pageable pageable)`: sắp xếp theo `createdAt DESC` (`nullsLast`, tie-breaker xác định theo `orderCode`/`id`), cắt slice an toàn (trả `List.of()` nếu `offset >= total`) và trả `new PageImpl<>(content, pageable, matchedOrders.size())`.

**Verification:**
- [x] Build succeeds: `.\mvnw.cmd test-compile`
- [x] Manual check: Kiểm tra tay các trường hợp biên: `status = "INVALID"`, `status = " completed "`, `keyword = "  "`, `pageable = null`, `page` vượt tổng số trang, đơn có `orderCode` hoặc `dateCreated` bị `null`.

**Dependencies:** Task 1

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/service/OrderQueryService.java`

**Estimated scope:** S (1 file)

---

## Task 3: Cài đặt `OrderQueryService.findOrders(...)` phân nhánh theo phạm vi vai trò (`A-07`, `GAP-03`)

**Description:** Bổ sung phương thức công khai `Page<OrderSummaryView> findOrders(UserAccount currentUser, String status, String keyword, Pageable pageable)` vào `OrderQueryService` (đã có `@Transactional(readOnly = true)`), cưỡng chế cô lập dữ liệu cho `STAFF` thuần và tận dụng trực tiếp `OrderManagement<BonsaiOrder>` không thêm Repository mới (`D12`).

**Acceptance criteria:**
- [x] Khai báo chữ ký chính xác: `public Page<OrderSummaryView> findOrders(UserAccount currentUser, String status, String keyword, Pageable pageable)`.
- [x] Kiểm tra tiền điều kiện Fail-Fast: nếu `currentUser == null` hoặc tài khoản không có `ROLE_MANAGER` lẫn `ROLE_STAFF` thì ném `AccessDeniedException`.
- [x] Nhánh `MANAGER` (`currentUser.hasRole(ROLE_MANAGER)` — bao gồm `MANAGER + STAFF`):
  - Nếu `parsedStatus != null`: gọi `orderManagement.findBy(parsedStatus)`, lọc `keyword` theo `orderCode` hoặc `creatorUsernameSnapshot`, sắp xếp `createdAt DESC` và phân trang.
  - Nếu `parsedStatus == null` và `normalizedKeyword == null`: gọi trực tiếp `orderManagement.findAll(effectivePageable)` để phân trang ở tầng CSDL (không nạp toàn bộ vào RAM) rồi `.map(this::toSummaryView)`.
  - Nếu `parsedStatus == null` và `normalizedKeyword != null`: gom `orderManagement.findBy(OrderStatus.COMPLETED)` và `orderManagement.findBy(OrderStatus.CANCELED)`, lọc `keyword` theo `orderCode` hoặc `creatorUsernameSnapshot`, sắp xếp `createdAt DESC` và phân trang.
- [x] Nhánh `STAFF` thuần (`!currentUser.hasRole(ROLE_MANAGER)`):
  - Luôn gọi `orderManagement.findBy(currentUser)` (`A-07`) — không bao giờ gọi `findAll` hay `findBy(OrderStatus)`.
  - Chỉ giữ lại các đơn có trạng thái `COMPLETED` hoặc `CANCELED` (và khớp `parsedStatus` nếu có).
  - Chỉ lọc `keyword` theo `orderCode` (`allowCreatorMatch = false`), không khớp theo `creatorUsernameSnapshot`.
  - Sắp xếp `createdAt DESC` và phân trang bằng `PageImpl` để không rò rỉ dữ liệu hay tổng số đơn của người khác.
- [x] Không sửa đổi hoặc làm ảnh hưởng hành vi của `getOrderDetail(String, UserAccount)` hiện có.
- [x] Bổ sung Javadoc tiếng Việt đầy đủ (`@param`, `@return`, `@throws`) dẫn chiếu `US-13`, `FR-12.1`, `FR-12.2`, `A-07`, `GAP-03`, `D12`.

**Verification:**
- [x] Build succeeds: `.\mvnw.cmd test-compile`
- [x] Tests pass: `.\mvnw.cmd test -Dtest=OrderQueryDetailUnitTest`
- [x] Manual check: Đối chiếu từng nhánh xử lý trong `findOrders` với sơ đồ tuần tự `t06_04` và `TASK-69.doc`.

**Dependencies:** Task 2

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/service/OrderQueryService.java`

**Estimated scope:** S (1 file)

---

## Checkpoint: After Tasks 1–3 (Core Implementation)
- [x] `.\mvnw.cmd test-compile` biên dịch sạch trên JDK 25, không có lỗi compiler/linter
- [x] `OrderSummaryView` có đủ 10 trường bất biến, không lộ `customerName`/`customerPhone` hay lazy collection
- [x] `OrderQueryService.findOrders` tuân thủ `D12` (không tạo `BonsaiOrderRepository`) và cô lập `A-07` cho `STAFF` thuần

---

## Task 4: Rà soát chất lượng mã nguồn, quy ước `AGENTS.md` và kiểm thử hồi quy

**Description:** Kiểm tra toàn diện các tệp mới và tệp đã sửa theo Coding Convention, Design by Contract, an toàn `open-in-view: false`, và chạy lại bộ test liên quan để bảo đảm không gây hồi quy cho `US-14` (`TASK-72`).

**Acceptance criteria:**
- [x] Kiểm tra định dạng: thụt lề Tab (`\t`), UTF-8, thứ tự import `java.* → javax.* → org.* → com.oosd.bonsaicare.* → jakarta.*`, không có wildcard import `*`, không có code chết hoặc code comment-out.
- [x] Kiểm tra không có `BonsaiOrderRepository` mới được tạo (`D12`).
- [x] Kiểm tra không có lời gọi `getItemSnapshots()`, `getOrderLines()`, `getChargeLines()` trong đường dẫn `findOrders` (`open-in-view: false`).
- [x] Chạy kiểm thử hồi quy `OrderQueryDetailUnitTest` (và toàn bộ unit test `.\mvnw.cmd test`) đều xanh.

**Verification:**
- [x] Build succeeds: `.\mvnw.cmd test-compile`
- [x] Tests pass: `.\mvnw.cmd test -Dtest=OrderQueryDetailUnitTest`
- [x] Tests pass: `.\mvnw.cmd test`

**Dependencies:** Task 3

**Files likely touched:**
- `src/main/java/com/oosd/bonsaicare/dto/OrderSummaryView.java` (chỉ nếu cần tinh chỉnh convention)
- `src/main/java/com/oosd/bonsaicare/service/OrderQueryService.java` (chỉ nếu cần tinh chỉnh convention)

**Estimated scope:** XS (0–2 files)

---

## Task 5: Kiểm tra Git và Commit theo quy định lên nhánh `feat/TASK-68-orders-search-filter-paging`

**Description:** Xác nhận đúng nhánh làm việc, stage có chọn lọc chỉ các tệp thuộc `TASK-69` (không lẫn các thay đổi ngoài phạm vi trên working tree) và tạo commit tuân thủ chuẩn Conventional Commits.

**Acceptance criteria:**
- [x] Xác nhận đang ở đúng nhánh `feat/TASK-68-orders-search-filter-paging` (`git branch --show-current`). Không tạo nhánh mới.
- [x] Kiểm tra `git status` và `git diff --cached`: chỉ stage các tệp thuộc `TASK-69` (`tasks/TASK-69/plan.md`, `tasks/TASK-69/todo.md`, `OrderSummaryView.java`, `OrderQueryService.java`); không stage nhầm `.gitattributes`, `README.md`, `docs/index/*` hay tệp ngoài phạm vi.
- [x] Commit đúng định dạng Conventional Commits có mã task `(TASK-69)`, ví dụ:
  - Commit kế hoạch: `docs(orders): thêm kế hoạch triển khai và phân rã tác vụ (TASK-69)`
  - Commit triển khai: `feat(orders): tạo OrderSummaryView và cài đặt OrderQueryService.findOrders phân trang theo vai trò (TASK-69)`
- [x] Không tự ý tạo Pull Request trừ khi được yêu cầu tường minh.

**Verification:**
- [x] Manual check: `git log -n 3 --oneline` hiển thị commit sạch, đúng format Conventional Commits trên nhánh `feat/TASK-68-orders-search-filter-paging`.
- [x] Manual check: `git status` không còn thay đổi chưa commit thuộc `TASK-69`.

**Dependencies:** Task 4

**Files likely touched:**
- `tasks/TASK-69/plan.md`
- `tasks/TASK-69/todo.md`
- `src/main/java/com/oosd/bonsaicare/dto/OrderSummaryView.java`
- `src/main/java/com/oosd/bonsaicare/service/OrderQueryService.java`

**Estimated scope:** XS (Git workflow)

---

## Checkpoint: Complete — Definition of Done (`TASK-69`)
- [x] Code hoàn thiện đúng thiết kế SDD (`§4.1`, `§4.3 F`, `§5.1.6`, `§6.2`, `GAP-03`) và UML (`t06_04`).
- [x] Mọi commit tuân thủ Conventional Commits trên đúng nhánh `feat/TASK-68-orders-search-filter-paging`.
- [x] Biên dịch sạch trên JDK 25 (`.\mvnw.cmd test-compile`), không phát sinh lỗi compiler/linter.
- [x] An toàn hoàn toàn với `spring.jpa.open-in-view: false`.
- [x] Đảm bảo không rò rỉ dữ liệu hay tổng số đơn của người khác cho `STAFF` thuần (`A-07`).
- [x] Sẵn sàng bàn giao để triển khai tiếp `TASK-70` (Controller & View), `TASK-71` (Integration Test) và `TASK-91` (Unit Test).
