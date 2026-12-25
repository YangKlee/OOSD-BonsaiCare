# Todo: TASK-91 — Kiểm thử đơn vị (Unit Test) cho `OrderQueryService.findOrders` (phạm vi vai trò `A-07`, lọc và phân trang)

> **Parent User Story:** `TASK-68` (`US-13`)
> **Sub-task:** `TASK-91` (1 SP | High | Labels: `security, testing, unit-test`)
> **Plan:** `tasks/TASK-91/plan.md`
> **Branch bắt buộc:** `feat/TASK-68-orders-search-filter-paging` (KHÔNG tạo nhánh mới, KHÔNG mở PR trừ khi được yêu cầu)
> **Quy ước Commit bắt buộc:** Conventional Commits `<type>(<scope>): <mô tả ngắn gọn> (TASK-91)` — stage đích danh từng file, TUYỆT ĐỐI KHÔNG dùng `git add .` / `git add -A` (tránh commit nhầm `.gitattributes`, `README.md`, `docs/index/*`).

---

## Phase 1 — Chuẩn bị & Khung Unit Test + Phân quyền `A-07`

- [ ] **T1: Xác minh nhánh Git, working tree và baseline biên dịch** `[scope: S]` `[deps: none]`
  - Kiểm tra đang đứng đúng nhánh `feat/TASK-68-orders-search-filter-paging` và ghi nhận danh sách file bẩn ngoài phạm vi `TASK-91`.
  - Chạy `.\mvnw.cmd test-compile` xác nhận baseline sạch trên JDK 25.
  - **Acceptance Criteria:**
    - `git branch --show-current` trả về `feat/TASK-68-orders-search-filter-paging`.
    - `.\mvnw.cmd test-compile` pass với exit code `0`.
  - **Verification:** `git branch --show-current; git status --short; .\mvnw.cmd test-compile`
  - **Files:** None

- [ ] **T2: Khởi tạo `OrderQueryListUnitTest.java`, helper fixtures và test phân quyền vai trò (`A-07`)** `[scope: S]` `[deps: T1]`
  - Tạo `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java` dùng `@ExtendWith(MockitoExtension.class)` (Unit Test thuần, không khởi chạy Spring Context).
  - Mock đủ 4 dependency của `OrderQueryService`: `OrderManagement<BonsaiOrder>`, `BonsaiCatalog`, `VoucherRepository`, `UserAccountManagement`.
  - Cài đặt helper `mockUser(...)` và `sampleOrder(...)` đồng bộ phong cách với `OrderQueryDetailUnitTest.java`.
  - Viết test guard clause: `currentUser == null`, user không có role, user chỉ có role `CUSTOMER` → ném `AccessDeniedException` và `verifyNoInteractions`.
  - Viết test `MANAGER` thuần và `MANAGER + STAFF` (không lọc): gọi `orderManagement.findAll(effectivePageable)`, không gọi `findBy(...)`, xử lý an toàn khi `findAll` trả `null`.
  - Viết test `STAFF` thuần (`A-07`): luôn gọi `orderManagement.findBy(currentUser)`, không bao giờ gọi `findAll` hay `findBy(OrderStatus)`, lọc bỏ trạng thái ngoài `COMPLETED`/`CANCELED`.
  - **Acceptance Criteria:**
    - Tuân thủ Tab indentation, thứ tự import `java.*` → `javax.*` → `org.*` → `com.oosd.bonsaicare.*` → `jakarta.*`, không wildcard `*`, có Javadoc tiếng Việt.
    - Nhóm test guard clause và phân quyền vai trò pass 100%.
  - **Verification:** `.\mvnw.cmd test -Dtest=OrderQueryListUnitTest`
  - **Files:** `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java`

### Checkpoint 1 — Sau Phase 1
- [ ] `OrderQueryListUnitTest` biên dịch sạch và pass nhóm test phân quyền vai trò `A-07`.

---

## Phase 2 — Lọc trạng thái, Tìm kiếm `keyword` & Tham số biên

- [ ] **T3: Bổ sung Unit Test lọc `status`, tìm kiếm `keyword` và xử lý an toàn `status = "INVALID"`** `[scope: S]` `[deps: T2]`
  - Kiểm chứng `MANAGER` thuần & `MANAGER + STAFF` lọc `status = "COMPLETED"` / `"CANCELED"` (gồm trim và chữ thường `" canceled "`): gọi `findBy(OrderStatus)`, không gọi `findAll`.
  - Kiểm chứng `MANAGER` tìm `keyword` khớp cả `orderCode` lẫn `creatorUsernameSnapshot` (case-insensitive); khi chỉ có `keyword` không có `status`, gọi cả `findBy(COMPLETED)` và `findBy(CANCELED)` có khử trùng `OrderIdentifier`.
  - Kiểm chứng `STAFF` thuần lọc `status` và tìm `keyword`: luôn gọi `findBy(currentUser)`, chỉ khớp `orderCode`, **không** khớp `creatorUsernameSnapshot`.
  - Kiểm chứng `status = "INVALID"` (và `"OPEN"`, `"PAID"`, `"   "`): không ném exception mà xử lý an toàn cho cả `MANAGER` và `STAFF`.
  - Kiểm chứng biên `Streamable` null hoặc chứa phần tử null không gây `NullPointerException`.
  - **Acceptance Criteria:**
    - Bao phủ đầy đủ `parseOrderStatus`, `normalizeKeyword`, `matchesKeyword` và `matchesVisibleStatus`.
    - `status = "INVALID"` pass an toàn không ném exception ở cả `MANAGER` và `STAFF`.
  - **Verification:** `.\mvnw.cmd test -Dtest=OrderQueryListUnitTest`
  - **Files:** `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java`

### Checkpoint 2 — Sau Phase 2
- [ ] Pass 100% nhóm test lọc trạng thái, tìm kiếm `keyword` và tham số biên.

---

## Phase 3 — Sắp xếp, Phân trang `20` đơn/trang, Ánh xạ `OrderSummaryView` & DoD + Commit

- [ ] **T4: Bổ sung Unit Test sắp xếp mới nhất trước, phân trang `20` đơn/trang và ánh xạ `OrderSummaryView`** `[scope: S]` `[deps: T3]`
  - Kiểm chứng sắp xếp mới nhất trước theo `dateCreated DESC`, fallback `completedAt`, `nullsLast`, tie-breaker `orderCode DESC` → `id DESC`.
  - Dùng `ArgumentCaptor<Pageable>` kiểm chứng `pageable = null` / `Pageable.unpaged()` chuẩn hóa về `page=0, size=20, dateCreated DESC`, và `Sort.by(ASC, "createdAt")` quy đổi thành `dateCreated ASC`.
  - Kiểm chứng phân trang mặc định `20` đơn/trang với `25` đơn (trang 0: 20 đơn, trang 1: 5 đơn, `totalElements=25`, `totalPages=2`) và trang vượt biên (`offset >= total` trả content rỗng, giữ `totalElements`).
  - Kiểm chứng ánh xạ đủ 10 trường `OrderSummaryView` cho đơn `COMPLETED` (có/không giảm giá) và đơn `CANCELED` (`PaymentStatus.FAILED`, `cancelReason`), xác minh `verifyNoInteractions(bonsaiCatalog, voucherRepository, userAccountManagement)` và `verify(orderManagement, never()).save(any())`.
  - **Acceptance Criteria:**
    - Toàn bộ test sắp xếp, phân trang `20` đơn/trang và ánh xạ `OrderSummaryView` pass 100%.
    - Chứng minh `findOrders` không tương tác với `bonsaiCatalog`, `voucherRepository`, `userAccountManagement` và không ghi dữ liệu.
  - **Verification:** `.\mvnw.cmd test -Dtest=OrderQueryListUnitTest`
  - **Files:** `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java`

- [ ] **T5: Xác minh DoD toàn diện trên JDK 25, rà soát quy chuẩn & Commit theo quy định** `[scope: S]` `[deps: T4]`
  - Chạy biên dịch sạch JDK 25: `.\mvnw.cmd test-compile`.
  - Chạy riêng `OrderQueryListUnitTest`: `.\mvnw.cmd test -Dtest=OrderQueryListUnitTest`.
  - Chạy toàn bộ Surefire suite để đảm bảo không regression: `.\mvnw.cmd test`.
  - Kiểm tra nhánh `feat/TASK-68-orders-search-filter-paging`, stage đích danh các file thuộc `TASK-91` (`tasks/TASK-91/plan.md`, `tasks/TASK-91/todo.md`, `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java`) — tuyệt đối bỏ qua `.gitattributes`, `README.md`, `docs/index/*` — và commit theo Conventional Commits `<type>(<scope>): <mô tả> (TASK-91)`.
  - **Acceptance Criteria:**
    - `.\mvnw.cmd test-compile` pass, 0 lỗi compiler/linter.
    - `.\mvnw.cmd test -Dtest=OrderQueryListUnitTest` pass 100%.
    - `.\mvnw.cmd test` pass 100%.
    - Lịch sử commit sạch trên nhánh `feat/TASK-68-orders-search-filter-paging`, không commit nhầm file bẩn, không tự động tạo PR.
  - **Verification:** `.\mvnw.cmd test-compile; .\mvnw.cmd test -Dtest=OrderQueryListUnitTest; .\mvnw.cmd test; git status --short; git log -n 5 --oneline`
  - **Files:** `tasks/TASK-91/plan.md`, `tasks/TASK-91/todo.md`, `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java`

### Checkpoint 3 — Definition of Done (`TASK-91`)
- [ ] Code kiểm thử đơn vị hoàn thiện, đã commit đúng quy định trên nhánh `feat/TASK-68-orders-search-filter-paging` (không tạo nhánh mới, không tự ý mở PR).
- [ ] Pass 100% test trong `OrderQueryListUnitTest` (`.\mvnw.cmd test -Dtest=OrderQueryListUnitTest`) và `.\mvnw.cmd test`.
- [ ] Biên dịch sạch trên JDK 25 (`.\mvnw.cmd test-compile`), không phát sinh lỗi compiler/linter.
