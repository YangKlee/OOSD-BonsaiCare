# Plan: TASK-91 — Viết kiểm thử đơn vị (Unit Test) cho `OrderQueryService.findOrders` (phạm vi vai trò `A-07`, lọc và phân trang)

> **Source spec:** `TASK-91.doc` (Sub-task), `TASK-68.doc` (Parent User Story — `US-13`), `docs/SDD_BonsaiCare.md` (§4.3 F, §5.1.6, §6.1), `docs/requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md` (§3.3, §4.1), `AGENTS.md`
> **Parent User Story:** `TASK-68` — `[US-13] Tra cứu, tìm kiếm và lọc danh sách đơn hàng phân trang theo phạm vi vai trò` (`FR-12.1`, `FR-12.2`, `BR-09`, `A-07`, `D9`, `D11`, `D12`, `D18`, `UC-ORD-01`, `NFR-04`, `NFR-07`)
> **Sub-task:** `TASK-91` (Story Points: 1 | Priority: High | Labels: `security, testing, unit-test`)
> **Branch:** `feat/TASK-68-orders-search-filter-paging`
> **Thư mục task:** `tasks/TASK-91/`
> **Task list:** `tasks/TASK-91/todo.md`
> **Nền tảng hiện có:**
> - `TASK-69` (đã hoàn tất trên nhánh hiện tại): `OrderSummaryView` DTO (`src/main/java/com/oosd/bonsaicare/dto/OrderSummaryView.java`) và `OrderQueryService.findOrders(UserAccount, String, String, Pageable)` (`src/main/java/com/oosd/bonsaicare/service/OrderQueryService.java`) đã cài đặt đầy đủ phân quyền `MANAGER` / `MANAGER+STAFF` vs `STAFF` thuần, chuẩn hóa `status` / `keyword` / `Pageable` / `Sort`, sắp xếp `ORDER_LIST_COMPARATOR`, phân trang `toPage` và ánh xạ scalar-only `toSummaryView`.
> - `TASK-70` (đã hoàn tất trên nhánh hiện tại): `OrderController` (`GET /orders`), template `order/list.html` và `OrderListWebTests.java`.
> - `TASK-71` (đã hoàn tất trên nhánh hiện tại): `OrderListIntegrationTest.java` bao phủ `TC-ORD-01`, `TC-ORD-02`, `TC-ORD-08`.
> - `TASK-92` / `US-14` (Done): `OrderQueryDetailUnitTest.java` đã thiết lập sẵn mẫu Unit Test thuần với `@ExtendWith(MockitoExtension.class)` cho `OrderQueryService.getOrderDetail`.
> **Phạm vi loại trừ (Out of Scope):**
> - Không viết lại hoặc sửa Integration Test (`OrderListIntegrationTest.java`, thuộc `TASK-71`) hay Web MVC Test (`OrderListWebTests.java`, thuộc `TASK-70`).
> - Không sửa mã production trong `OrderQueryService.java` hoặc `OrderSummaryView.java` trừ khi Unit Test phát hiện lỗi thực sự (nếu phát hiện bug, tách riêng commit `fix(orders): ... (TASK-91)`).
> - Không khởi chạy Spring Context (`@SpringBootTest`, `@WebMvcTest`, H2 DB) trong `OrderQueryListUnitTest.java`.

---

## 1. Overview

`TASK-91` bổ sung bộ Unit Test thuần (JUnit 5 + Mockito, không khởi chạy Spring Context) trong tệp `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java` nhằm kiểm chứng độc lập, nhanh và triệt để toàn bộ hợp đồng nghiệp vụ, bảo mật và Design by Contract của `OrderQueryService.findOrders(UserAccount, String, String, Pageable)` thuộc `US-13` (`TASK-68`):

1. **Kiểm soát truy cập ở tầng Service (`A-07`, `D18`, DbC Preconditions):** Từ chối ngay bằng `AccessDeniedException` khi `currentUser == null`, không có role nội bộ hoặc chỉ mang role `CUSTOMER` cũ, đồng thời đảm bảo `verifyNoInteractions` trên toàn bộ dependency.
2. **Phân nhánh truy vấn theo vai trò (`MANAGER` thuần & `MANAGER + STAFF` vs `STAFF` thuần):**
   - `MANAGER` thuần và `MANAGER + STAFF`: gọi `orderManagement.findAll(effectivePageable)` khi không lọc `status`/`keyword`; gọi `orderManagement.findBy(OrderStatus)` khi lọc theo trạng thái hoặc khi tìm kiếm theo `keyword` (gộp `COMPLETED` + `CANCELED` có khử trùng `OrderIdentifier`); hỗ trợ khớp `keyword` không phân biệt hoa thường trên cả `orderCode` lẫn `creatorUsernameSnapshot`.
   - `STAFF` thuần (`A-07`): **luôn** gọi `orderManagement.findBy(currentUser)`, **không bao giờ** gọi `findAll` hay `findBy(OrderStatus)`, chỉ giữ các trạng thái hiển thị hợp lệ (`COMPLETED`, `CANCELED`), và **chỉ** khớp `keyword` theo `orderCode` (không khớp `creatorUsernameSnapshot`).
3. **Lọc trạng thái & xử lý tham số biên an toàn (`FR-12.2`, `AC-2`):** Chuẩn hóa `status` (`COMPLETED`, `CANCELED`, có khoảng trắng/chữ thường); giá trị lạ như `status = "INVALID"` hoặc `"OPEN"` / `"PAID"` không ném exception mà bỏ qua an toàn; `keyword` null/blank được bỏ qua; `Streamable` hoặc `Page` null từ `orderManagement` được xử lý an toàn.
4. **Sắp xếp, phân trang mặc định `20` đơn/trang & ánh xạ `OrderSummaryView` (`AC-3`, `NFR-04`):** Sắp xếp mới nhất trước (`dateCreated DESC`, fallback `completedAt`, tie-breaker `orderCode DESC` → `id DESC`), quy đổi sort `createdAt` → `dateCreated`, phân trang mặc định `page=0, size=20` khi `pageable` là `null` / `unpaged`, xử lý an toàn khi `offset >= total`, ánh xạ chính xác toàn bộ 10 trường của `OrderSummaryView` (gồm `CANCELED` với `PaymentStatus.FAILED` và `cancelReason`) mà không chạm tới `bonsaiCatalog`, `voucherRepository`, `userAccountManagement` (bảo đảm chỉ đọc cột scalar cho `open-in-view=false`).

---

## 2. Quy định Git Branch & Commit (Bắt buộc)

- **Nhánh làm việc duy nhất:** `feat/TASK-68-orders-search-filter-paging`.
  - **KHÔNG** tạo nhánh mới; luôn kiểm tra `git branch --show-current` trước khi bắt đầu và trước mỗi lần commit.
  - **KHÔNG** tự động mở Pull Request trừ khi người dùng yêu cầu rõ ràng.
- **Quy ước Commit (Conventional Commits):**
  - Định dạng bắt buộc: `<type>(<scope>): <mô tả ngắn gọn bằng tiếng Việt> (TASK-91)`
  - Ví dụ hợp lệ theo từng bước:
    - `docs(orders): thêm kế hoạch triển khai và phân rã tác vụ unit test (TASK-91)`
    - `test(orders): khởi tạo OrderQueryListUnitTest và kiểm thử phân quyền vai trò A-07 (TASK-91)`
    - `test(orders): bổ sung unit test lọc trạng thái, tìm kiếm keyword và tham số biên cho findOrders (TASK-91)`
    - `test(orders): bổ sung unit test sắp xếp, phân trang 20 đơn và ánh xạ OrderSummaryView (TASK-91)`
    - `fix(orders): <mô tả ngắn nếu phát hiện lỗi khi chạy unit test> (TASK-91)` *(chỉ dùng nếu phát hiện lỗi thực sự trong mã production)*
  - Mỗi commit phải sạch, gom đúng phạm vi logic, không gộp thay đổi ngoài `TASK-91`.
- **Selective Staging (Chống commit nhầm file bẩn):**
  - Working tree hiện tại đang có sẵn các file chỉnh sửa ngoài phạm vi `TASK-91`: `.gitattributes`, `README.md`, `docs/index/INDEX.md`, `docs/index/index.json`, `docs/index/toc-core.md`.
  - **TUYỆT ĐỐI KHÔNG** dùng `git add .` hoặc `git add -A`. Luôn stage đích danh từng file thuộc `TASK-91` và kiểm tra `git status --short` cùng `git diff --cached --stat` trước khi commit.

---

## 3. Architecture & Unit Test Design Decisions

### 3.1. Lớp kiểm thử & Mocking Strategy
- **Đường dẫn:** `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java`.
- **Annotations:** `@ExtendWith(MockitoExtension.class)` (đồng bộ hoàn toàn với `OrderQueryDetailUnitTest.java`).
- **Constructor Dependencies cần mock:**
  - `OrderQueryService` có 4 dependency trong constructor:
    1. `@Mock private OrderManagement<BonsaiOrder> orderManagement;`
    2. `@Mock private BonsaiCatalog bonsaiCatalog;`
    3. `@Mock private VoucherRepository voucherRepository;`
    4. `@Mock private UserAccountManagement userAccountManagement;`
  - Dù `TASK-91.doc` nêu ngắn gọn mock `OrderManagement<BonsaiOrder>` và `BonsaiCatalog`, vẫn cần truyền đủ 4 mock vào `new OrderQueryService(...)` và dùng `verifyNoInteractions(bonsaiCatalog, voucherRepository, userAccountManagement)` để chứng minh `findOrders` chỉ đọc dữ liệu từ `OrderManagement` (scalar-only trên bảng `ORDERS`, không lazy-load catalog/voucher/user).
- **Read-only Guarantee:** Xác minh `verify(orderManagement, never()).save(any())` ở các luồng đọc chính.

### 3.2. Thiết kế Test Fixtures cho `BonsaiOrder` & `UserAccount`
- Tái sử dụng pattern tạo fixture từ `OrderQueryDetailUnitTest.java`:
  - `mockUser(String username, Role... roles)`: dùng `Mockito.mock(UserAccount.class)` với `lenient().when(user.getId())`, `lenient().when(user.getUsername())`, `lenient().when(user.hasRole(any(Role.class)))`.
  - `sampleOrder(...)`: tạo `BonsaiOrder` thực bằng constructor miền kết hợp `ReflectionTestUtils.setField(...)` để gán `dateCreated`, `completedAt`, `orderStatus`, `orderCode`, `cancelReason`, `paymentStatus`, `totalDiscountAmount`, `payableTotal` nhằm kiểm soát chính xác timestamp sắp xếp và tie-breaker mà không cần H2 DB.
  - Hỗ trợ tạo hàng loạt đơn (ví dụ `25` đơn cho test phân trang vượt ngưỡng `20` đơn/trang) với timestamp tăng/giảm rõ ràng để khẳng định thứ tự mới nhất trước.
- Lưu ý về `BonsaiOrder.getId()`: `OrderSummaryView` yêu cầu `order.getId()` khác `null`; `BonsaiOrder` kế thừa `Order` của Salespoint tự sinh `OrderIdentifier` trong constructor, có thể kiểm tra ngay trong helper fixture.

### 3.3. Bảng bao phủ nhánh logic của `OrderQueryService.findOrders`
| Nhóm kịch bản | Phương thức / Nhánh trong `OrderQueryService` | Kịch bản kiểm thử cụ thể |
|---|---|---|
| **Auth / Guard Clauses** | `findOrders` (L110–117) | `currentUser == null`; user không có role; user chỉ có role `CUSTOMER` → ném `AccessDeniedException`, không gọi dependency nào |
| **MANAGER / MANAGER+STAFF (không lọc)** | `findOrdersForManager` (L203–206) | Cả `MANAGER` thuần và `MANAGER + STAFF` đều gọi `orderManagement.findAll(effectivePageable)`, không gọi `findBy`; kiểm tra `findAll` trả `null` → `Page.empty(...)` |
| **MANAGER / MANAGER+STAFF (lọc `status`)** | `findOrdersForManager` (L208–214) | `status = "COMPLETED"`, `"CANCELED"`, `" completed "` (trim/case-insensitive) → gọi `findBy(OrderStatus)`, không gọi `findAll`; kết hợp `keyword` theo `orderCode` và `creatorUsernameSnapshot` |
| **MANAGER / MANAGER+STAFF (chỉ `keyword`)** | `findOrdersForManager` (L217–224) | `status = null` hoặc `"INVALID"` kèm `keyword` → gọi cả `findBy(COMPLETED)` và `findBy(CANCELED)`, khử trùng theo `OrderIdentifier`, khớp cả `orderCode` lẫn `creatorUsernameSnapshot` (case-insensitive) |
| **STAFF thuần (`A-07`)** | `findOrdersForStaff` (L227–238) | Luôn gọi `orderManagement.findBy(currentUser)`, **không bao giờ** gọi `findAll` hay `findBy(OrderStatus)`; chỉ giữ `COMPLETED`/`CANCELED` (loại `OPEN`/`PAID`); khớp `keyword` theo `orderCode`, **không** khớp theo `creatorUsernameSnapshot` |
| **Biên tham số (`status`, `keyword`, `Pageable`, `Sort`)** | `parseOrderStatus`, `normalizeKeyword`, `normalizePageable`, `normalizeSort` (L240–282) | `status = "INVALID"`, `"OPEN"`, `"   "` không ném exception; `pageable = null` hoặc `Pageable.unpaged()` → mặc định `page=0, size=20, dateCreated DESC`; `Sort.by(ASC, "createdAt")` quy đổi thành `dateCreated ASC`; `Streamable` null hoặc chứa phần tử null |
| **Sắp xếp & Phân trang** | `ORDER_LIST_COMPARATOR`, `toPage` (L68–73, L340–355) | Mới nhất trước (`dateCreated DESC`, fallback `completedAt`, `nullsLast`), tie-breaker `orderCode DESC` → `id DESC`; 25 đơn phân trang mặc định 20 đơn/trang (trang 0: 20, trang 1: 5, `totalElements=25`, `totalPages=2`); `offset >= total` trả content rỗng nhưng giữ đúng `totalElements` |
| **Ánh xạ `OrderSummaryView`** | `toSummaryView` (L324–338) & `OrderSummaryView` record | Đủ 10 trường cho đơn `COMPLETED` (có/không giảm giá) và đơn `CANCELED` (`PaymentStatus.FAILED`, `cancelReason`, `dateCreated == null` fallback `completedAt`); `verifyNoInteractions(bonsaiCatalog, voucherRepository, userAccountManagement)` |

---

## 4. Dependency Graph

```text
T1 (Xác minh nhánh Git, working tree & baseline test-compile)
 └──► T2 (Khởi tạo OrderQueryListUnitTest + fixtures + test Auth & phạm vi vai trò A-07)
       ├──► T3 (Unit test lọc status, tìm kiếm keyword & xử lý an toàn status=INVALID / tham số biên)
       │     └──► T4 (Unit test sắp xếp mới nhất trước, phân trang 20 đơn/trang & ánh xạ OrderSummaryView)
       │           └──► T5 (Xác minh DoD: test-compile JDK 25, OrderQueryListUnitTest, full Surefire & Commit)
```

---

## 5. Task Breakdown

### Phase 1 — Chuẩn bị & Khung Unit Test + Phân quyền `A-07`

- **T1: Xác minh nhánh Git, working tree và baseline biên dịch**
  - **Mô tả:** Kiểm tra đang đứng đúng nhánh `feat/TASK-68-orders-search-filter-paging`, rà soát danh sách file đang thay đổi ngoài phạm vi `TASK-91` để tránh stage nhầm, và chạy `.\mvnw.cmd test-compile` xác nhận baseline sạch trên JDK 25.
  - **Acceptance Criteria:**
    - `git branch --show-current` trả về `feat/TASK-68-orders-search-filter-paging`.
    - `.\mvnw.cmd test-compile` pass với exit code `0`.
  - **Verification:** `git branch --show-current; git status --short; .\mvnw.cmd test-compile`
  - **Dependencies:** None
  - **Files likely touched:** None (read-only verification)
  - **Estimated scope:** S

- **T2: Khởi tạo `OrderQueryListUnitTest.java`, helper fixtures và nhóm test phân quyền vai trò (`A-07`)**
  - **Mô tả:** Tạo file `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java` tuân thủ đúng `AGENTS.md` (Tab indentation, thứ tự import `java.*` → `javax.*` → `org.*` → `com.oosd.bonsaicare.*` → `jakarta.*`, không wildcard `*`, Javadoc tiếng Việt dẫn chiếu `US-13` / `TASK-91` / `A-07`). Cài đặt `@ExtendWith(MockitoExtension.class)`, 4 mock constructor (`orderManagement`, `bonsaiCatalog`, `voucherRepository`, `userAccountManagement`), helper `mockUser(...)` và `sampleOrder(...)`. Viết các unit test cho:
    1. `currentUser == null`, user không có role, user chỉ có role `CUSTOMER` → ném `AccessDeniedException` và `verifyNoInteractions`.
    2. `MANAGER` thuần và `MANAGER + STAFF` (không truyền `status`/`keyword`) → gọi `orderManagement.findAll(effectivePageable)`, không gọi `findBy(...)`; kiểm chứng cả trường hợp `findAll` trả `null`.
    3. `STAFF` thuần (`A-07`) → luôn gọi `orderManagement.findBy(currentUser)`, xác minh `verify(orderManagement, never()).findAll(any(Pageable.class))` và `verify(orderManagement, never()).findBy(any(OrderStatus.class))`; kiểm chứng loại bỏ trạng thái không hiển thị (`OPEN`, `PAID`) khi không lọc `status`.
  - **Acceptance Criteria:**
    - File biên dịch sạch, không khởi chạy Spring Context.
    - Toàn bộ test phân quyền `MANAGER`, `MANAGER + STAFF`, `STAFF` thuần và guard clause từ chối truy cập pass 100%.
  - **Verification:** `.\mvnw.cmd test -Dtest=OrderQueryListUnitTest`
  - **Dependencies:** T1
  - **Files likely touched:** `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java`
  - **Estimated scope:** S

### Checkpoint 1 — Sau Phase 1
- [ ] `OrderQueryListUnitTest` biên dịch sạch và pass toàn bộ nhóm test guard clause + phân quyền vai trò `A-07`.

---

### Phase 2 — Lọc trạng thái, Tìm kiếm `keyword` & Tham số biên

- **T3: Bổ sung Unit Test lọc `status`, tìm kiếm `keyword` theo vai trò và xử lý an toàn `status = "INVALID"`**
  - **Mô tả:** Bổ sung các kịch bản unit test vào `OrderQueryListUnitTest.java`:
    1. `MANAGER` thuần và `MANAGER + STAFF` lọc `status = "COMPLETED"` / `"CANCELED"` (bao gồm dạng chữ thường và có khoảng trắng `" canceled "`): gọi `orderManagement.findBy(parsedStatus)`, không gọi `findAll`.
    2. `MANAGER` tìm `keyword` (có hoặc không kèm `status`): khớp cả `orderCode` lẫn `creatorUsernameSnapshot` (không phân biệt hoa thường, có trim khoảng trắng); khi chỉ truyền `keyword` (không `status`), xác minh gọi cả `findBy(COMPLETED)` và `findBy(CANCELED)` và khử trùng `OrderIdentifier`.
    3. `STAFF` thuần tìm `keyword` và lọc `status`: vẫn chỉ gọi `findBy(currentUser)`, khớp `keyword` theo `orderCode`, **không** khớp theo `creatorUsernameSnapshot` (dù `keyword` trùng đúng username người lập đơn).
    4. `status = "INVALID"` (và `"OPEN"`, `"PAID"`, `"   "`): không ném exception mà xử lý an toàn như không lọc trạng thái (với `MANAGER` không có `keyword` → gọi `findAll`; với `MANAGER` có `keyword` → tìm cả `COMPLETED` và `CANCELED`; với `STAFF` → gọi `findBy(currentUser)` và giữ `COMPLETED`/`CANCELED`).
    5. Biên dữ liệu null: `findBy(...)` trả `null` hoặc chứa phần tử `null` không gây `NullPointerException`.
  - **Acceptance Criteria:**
    - Toàn bộ nhánh `parseOrderStatus`, `normalizeKeyword`, `matchesKeyword(allowCreatorMatch=true/false)` và `matchesVisibleStatus` được kiểm chứng.
    - `status = "INVALID"` được chứng minh không ném exception ở cả 2 vai trò `MANAGER` và `STAFF`.
  - **Verification:** `.\mvnw.cmd test -Dtest=OrderQueryListUnitTest`
  - **Dependencies:** T2
  - **Files likely touched:** `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java`
  - **Estimated scope:** S

### Checkpoint 2 — Sau Phase 2
- [ ] Toàn bộ test lọc trạng thái, tìm kiếm `keyword` và tham số biên pass 100% qua `.\mvnw.cmd test -Dtest=OrderQueryListUnitTest`.

---

### Phase 3 — Sắp xếp, Phân trang `20` đơn/trang, Ánh xạ `OrderSummaryView` & DoD + Commit

- **T4: Bổ sung Unit Test sắp xếp mới nhất trước, phân trang mặc định `20` đơn/trang và ánh xạ `OrderSummaryView`**
  - **Mô tả:** Bổ sung các kịch bản unit test vào `OrderQueryListUnitTest.java`:
    1. **Sắp xếp mới nhất trước:** Kiểm chứng `ORDER_LIST_COMPARATOR` sắp xếp giảm dần theo `dateCreated` (fallback `completedAt` khi `dateCreated == null`, `nullsLast`), và khi cùng thời gian tạo thì dùng tie-breaker `orderCode DESC` → `id DESC`.
    2. **Chuẩn hóa `Pageable` & `Sort`:** Dùng `ArgumentCaptor<Pageable>` xác minh khi truyền `pageable = null` hoặc `Pageable.unpaged()` thì `findAll` nhận `page=0, size=20, Sort.by(DESC, "dateCreated")`; khi truyền `Sort.by(ASC, "createdAt")` thì quy đổi thành `dateCreated ASC`.
    3. **Phân trang `20` đơn/trang & trang vượt biên:** Tạo `25` đơn cho `STAFF` (và trường hợp `MANAGER` có lọc) với `pageable = null` → trang 0 trả đúng `20` đơn mới nhất, `totalElements == 25`, `totalPages == 2`; trang `PageRequest.of(1, 20)` trả đúng `5` đơn còn lại; trang vượt biên `PageRequest.of(5, 20)` trả content rỗng nhưng giữ nguyên `totalElements == 25`.
    4. **Ánh xạ chính xác `OrderSummaryView` & không gọi dependency thừa:** Kiểm chứng đầy đủ 10 trường của `OrderSummaryView` cho đơn `COMPLETED` (có giảm giá và không giảm giá) và đơn `CANCELED` (`paymentStatus == PaymentStatus.FAILED`, `cancelReason` giữ nguyên, `isCanceled() == true`), xác minh `verifyNoInteractions(bonsaiCatalog, voucherRepository, userAccountManagement)` và `verify(orderManagement, never()).save(any())`.
  - **Acceptance Criteria:**
    - Sắp xếp mới nhất trước, tie-breaker, phân trang mặc định `20` đơn/trang và trang vượt biên pass 100%.
    - Toàn bộ 10 trường của `OrderSummaryView` được kiểm chứng chính xác; không có tương tác ngoài ý muốn với `bonsaiCatalog`, `voucherRepository`, `userAccountManagement`.
  - **Verification:** `.\mvnw.cmd test -Dtest=OrderQueryListUnitTest`
  - **Dependencies:** T3
  - **Files likely touched:** `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java`
  - **Estimated scope:** S

- **T5: Xác minh DoD toàn diện trên JDK 25, rà soát quy chuẩn & Commit theo quy định**
  - **Mô tả:** Thực hiện kiểm tra DoD đầy đủ theo `TASK-91.doc` và `AGENTS.md`:
    1. Biên dịch sạch trên JDK 25: `.\mvnw.cmd test-compile` (0 lỗi compiler/linter).
    2. Chạy riêng `OrderQueryListUnitTest`: `.\mvnw.cmd test -Dtest=OrderQueryListUnitTest` (pass 100%).
    3. Chạy hồi quy nhóm test đơn hàng & toàn bộ Surefire suite: `.\mvnw.cmd test` (pass 100%, không regression `OrderQueryDetailUnitTest` hay `OrderListWebTests`).
    4. Rà soát `AGENTS.md` (Tab indentation, thứ tự import, không wildcard `*`, Javadoc tiếng Việt, không để code chết).
    5. Kiểm tra nhánh `feat/TASK-68-orders-search-filter-paging`, stage đích danh các file thuộc `TASK-91` (`tasks/TASK-91/plan.md`, `tasks/TASK-91/todo.md`, `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java`), tuyệt đối bỏ qua các file bẩn ngoài phạm vi, và commit theo Conventional Commits `<type>(<scope>): <mô tả> (TASK-91)`.
  - **Acceptance Criteria:**
    - `.\mvnw.cmd test-compile` pass với exit code `0`.
    - `.\mvnw.cmd test -Dtest=OrderQueryListUnitTest` pass 100%.
    - `.\mvnw.cmd test` pass 100%, 0 test lỗi.
    - Lịch sử commit sạch trên nhánh `feat/TASK-68-orders-search-filter-paging`, không commit nhầm file bẩn, không tạo nhánh mới, không tự ý mở PR.
  - **Verification:** `.\mvnw.cmd test-compile; .\mvnw.cmd test -Dtest=OrderQueryListUnitTest; .\mvnw.cmd test; git status --short; git log -n 5 --oneline`
  - **Dependencies:** T4
  - **Files likely touched:** `tasks/TASK-91/plan.md`, `tasks/TASK-91/todo.md`, `src/test/java/com/oosd/bonsaicare/service/OrderQueryListUnitTest.java`
  - **Estimated scope:** S

### Checkpoint 3 — Definition of Done (`TASK-91`)
- [ ] `OrderQueryListUnitTest.java` bao phủ đầy đủ phân quyền `MANAGER`/`MANAGER+STAFF`/`STAFF` (`A-07`), lọc `status` + `status="INVALID"`, tìm kiếm `keyword`, sắp xếp mới nhất trước, phân trang mặc định `20` đơn/trang và ánh xạ `OrderSummaryView`.
- [ ] Pass 100% test trong `OrderQueryListUnitTest` (`.\mvnw.cmd test -Dtest=OrderQueryListUnitTest`) và toàn bộ `.\mvnw.cmd test`.
- [ ] Biên dịch sạch trên JDK 25 (`.\mvnw.cmd test-compile`), không phát sinh lỗi compiler/linter.
- [ ] Đã commit đúng quy định Conventional Commits trên nhánh `feat/TASK-68-orders-search-filter-paging` (chỉ stage file thuộc `TASK-91`, không tạo nhánh mới, không tự ý mở PR).

---

## 6. Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Mockito `UnnecessaryStubbingException` khi dùng chung helper `mockUser` cho nhiều kịch bản | Med | Dùng `lenient().when(...)` cho các stub chung của `UserAccount` giống `OrderQueryDetailUnitTest.java` và chỉ stub `orderManagement` đúng phương thức nhánh test cần. |
| Gán sai tên field khi dùng `ReflectionTestUtils.setField` trên `BonsaiOrder` (kế thừa `Order` của Salespoint) | Med | Kiểm tra đúng tên field thực tế trong `BonsaiOrder` / `Order` (`dateCreated`, `orderStatus`, `completedAt`, `cancelReason`, ...) trước khi viết helper, tương tự cách làm đã chạy pass trong `OrderQueryDetailUnitTest.java`. |
| Thiếu stub `findBy(COMPLETED)` hoặc `findBy(CANCELED)` trong nhánh `MANAGER` tìm chỉ theo `keyword` | Low | Stub tường minh cả 2 lời gọi `findBy(OrderStatus.COMPLETED)` và `findBy(OrderStatus.CANCELED)` và xác minh bằng `verify(...)` kèm kiểm tra khử trùng `OrderIdentifier`. |
| Commit nhầm 5 file đang bẩn trong working tree (`.gitattributes`, `README.md`, `docs/index/*`) | High | Tuyệt đối không dùng `git add .` / `git add -A`; chỉ stage đích danh các file thuộc `TASK-91` và kiểm tra `git diff --cached --stat` trước khi commit. |

---

## 7. Open Questions

- Không có câu hỏi mở chặn triển khai; chữ ký `OrderQueryService.findOrders`, DTO `OrderSummaryView`, quy tắc `A-07` và pattern Mockito đã được xác nhận trực tiếp từ mã nguồn và `OrderQueryDetailUnitTest.java`.
