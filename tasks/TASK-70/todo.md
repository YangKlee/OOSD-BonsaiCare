# Todo: TASK-70 — Route `GET /orders` trong `OrderController` và giao diện `order/list.html`

> **Parent User Story:** `TASK-68` (`US-13`)
> **Sub-task:** `TASK-70` (2 SP | High)
> **Plan:** `tasks/TASK-70/plan.md`
> **Branch bắt buộc:** `feat/TASK-68-orders-search-filter-paging` (KHÔNG tạo nhánh mới, KHÔNG mở PR trừ khi được yêu cầu)
> **Quy ước Commit bắt buộc:** Conventional Commits `<type>(<scope>): <mô tả> (TASK-70)` — stage đích danh từng file, KHÔNG dùng `git add .` (tránh commit nhầm `.gitattributes`, `README.md`, `docs/index/*`).

---

## Phase 1 — Chuẩn bị & Backend MVC (`OrderController`)

- [x] **T1: Xác minh nhánh Git, working tree và baseline compile** `[scope: S]` `[deps: none]`
  - Kiểm tra đang đứng đúng nhánh `feat/TASK-68-orders-search-filter-paging` và ghi nhận các file bẩn ngoài phạm vi.
  - **Acceptance Criteria:**
    - `git branch --show-current` trả về `feat/TASK-68-orders-search-filter-paging`.
    - `.\mvnw.cmd test-compile` pass trên JDK 25 với exit code `0`.
  - **Verification:** `git branch --show-current; git status --short; .\mvnw.cmd test-compile`
  - **Files:** None

- [x] **T2: Bổ sung route `GET /orders` và dọn `orderListAvailable` trong `OrderController`** `[scope: S]` `[deps: T1]`
  - Mở rộng `OrderController` với `@GetMapping("/orders")` nhận `status`, `keyword`, `page` (default `0`), `size` (default `20`), `@LoggedIn Optional<UserAccount> currentUser`.
  - Guard clause chuẩn hóa `safePage = Math.max(page, 0)`, `safeSize = size > 0 ? Math.min(size, 100) : 20`, chuẩn hóa `status` (`COMPLETED`/`CANCELED`/`""`) và `keyword.trim()`.
  - Gọi `orderQueryService.findOrders(actor, status, keyword, PageRequest.of(safePage, safeSize))`, tính `isManagerView = actor.hasRole(Role.of("MANAGER"))`, truyền đủ model attributes (`orders`, `isManagerView`, `status`, `keyword`, `size`, `currentPath`, `orderListAvailable`).
  - Bỏ `ObjectProvider<RequestMappingHandlerMapping>` và `hasGetMapping(...)` trong constructor; đặt `orderListAvailable = true` cho cả `listOrders` và `orderDetail`.
  - **Acceptance Criteria:**
    - `GET /orders` trả về view `"order/list"` với đủ model attributes.
    - Tham số sai (`status=INVALID`, `page=-1`, `size=0`) không gây HTTP 500.
    - `orderDetail(...)` giữ nguyên hành vi và link quay lại `/orders` hoạt động đúng.
    - Tuân thủ Tab indentation, import order, constructor injection theo `AGENTS.md`.
  - **Verification:** `.\mvnw.cmd test-compile`
  - **Files:** `src/main/java/com/oosd/bonsaicare/controller/OrderController.java`

### Checkpoint 1 — Sau Phase 1
- [x] `OrderController` biên dịch sạch và không gây regression trên `orderDetail`.

---

## Phase 2 — Giao diện `order/list.html` & Responsive Styling

- [x] **T3: Xây dựng giao diện `src/main/resources/templates/order/list.html`** `[scope: M]` `[deps: T2]`
  - Kế thừa `fragments/layout` (`layout:decorate="~{fragments/layout}"`), bám sát thiết kế `docs/design/12-don-hang-nhan-vien/` và `docs/design/26-don-hang-toan-cua-hang/`.
  - Header và mô tả thích ứng theo `isManagerView` (`Đơn hàng toàn cửa hàng` vs `Đơn hàng của tôi`).
  - Form tìm kiếm & lọc (`GET /orders`): input `keyword` (placeholder thích ứng vai trò), select `status` (`Tất cả`, `COMPLETED`, `CANCELED`), giữ `size`, nút tìm kiếm & nút xóa bộ lọc.
  - Bảng `.table-responsive`: mã đơn (link `/orders/{orderId}`), thời gian tạo `dd/MM/yyyy HH:mm:ss`, cột `Người tạo` (`th:if="${isManagerView}"`), badge phương thức & trạng thái thanh toán (null-safe cho đơn legacy `D18`), tổng tiền VND (`#numbers.formatInteger(..., 1, 'POINT') + ' đ'`) + ghi chú giảm giá, badge `COMPLETED`/`CANCELED` + `cancelReason` rõ ràng cho đơn hủy, nút xem chi tiết.
  - Bootstrap 5 pagination bảo toàn `status`, `keyword`, `size`; hiển thị tổng số đơn; empty state rõ ràng khi không có kết quả (vẫn giữ filter đã chọn).
  - **Acceptance Criteria:**
    - Render đầy đủ, đúng vai trò `MANAGER` vs `STAFF`, hoàn toàn tiếng Việt (`NFR-01`).
    - Không lỗi Thymeleaf khi gặp đơn legacy `D18` có `paymentMethodType`/`paymentStatus` null hoặc `cancelReason` null.
    - Đơn `CANCELED` hiển thị rõ trạng thái `FAILED` và `cancelReason`.
    - Link phân trang bảo toàn đúng `status`, `keyword`, `size`.
  - **Verification:** Render qua MockMvc trong T5 và kiểm tra trực quan trong T6.
  - **Files:** `src/main/resources/templates/order/list.html`

- [x] **T4: Tinh chỉnh CSS cho danh sách đơn hàng & Responsive (`768px`, `1280px`)** `[scope: S]` `[deps: T3]`
  - Tái sử dụng `.bonsai-order-*`, `.bonsai-input-icon-left`, `.btn-outline-secondary-bonsai` từ `style.css`.
  - Bổ sung style tối thiểu cho bảng đơn hàng, mã đơn monospace, badge thanh toán, `cancelReason` gọn gàng, pagination khớp palette BonsaiCare và quy tắc responsive ở `768px` / `1280px`.
  - **Acceptance Criteria:**
    - Không vỡ bố cục ở `768px` và `1280px`.
    - Không làm ảnh hưởng giao diện `order/detail.html` hoặc `inventory/list.html`.
  - **Verification:** Kiểm tra DevTools Responsive Mode (`768px` và `1280px`) ở T6.
  - **Files:** `src/main/resources/static/css/style.css`

### Checkpoint 2 — Sau Phase 2
- [x] `order/list.html` và CSS hoàn thiện đầy đủ thành phần UI theo SDD §5.2 và thiết kế.

---

## Phase 3 — Kiểm thử MockMvc, Xác minh DoD & Commit

- [x] **T5: Viết MockMvc web tests trong `OrderListWebTests.java`** `[scope: M]` `[deps: T2, T3, T4]`
  - Kiểm chứng `MANAGER` gọi `GET /orders`: HTTP 200, view `order/list`, `isManagerView == true`, render cột `Người tạo` và placeholder tìm theo username.
  - Kiểm chứng `STAFF` gọi `GET /orders`: HTTP 200, view `order/list`, `isManagerView == false`, ẩn cột `Người tạo`.
  - Kiểm chứng phân trang (`page`, `size`), bảo toàn `status`/`keyword`/`size` trong link pagination.
  - Kiểm chứng hiển thị đơn `COMPLETED`, đơn `CANCELED` (`FAILED` + `cancelReason`), đơn legacy `D18` (null payment fields), và empty state.
  - Kiểm chứng `status=INVALID`, `page=-1`, `size=0` trả 200 an toàn (không HTTP 500) và unauthenticated request chuyển hướng `302 /login`.
  - **Acceptance Criteria:**
    - Tất cả test case trong `OrderListWebTests` pass.
    - Đáp ứng đầy đủ DoD #2 của `TASK-70`.
  - **Verification:** `.\mvnw.cmd test -Dtest=OrderListWebTests`
  - **Files:** `src/test/java/com/oosd/bonsaicare/controller/OrderListWebTests.java`

- [x] **T6: Xác minh DoD toàn diện, kiểm tra Responsive và Commit theo quy định** `[scope: S]` `[deps: T5]`
  - Chạy biên dịch sạch JDK 25 và toàn bộ unit/web tests + regression `OrderDetailIntegrationTest`.
  - Kiểm tra responsive màn hình `/orders` ở `768px` và `1280px` cho cả `MANAGER` và `STAFF`.
  - Stage đích danh các file thuộc `TASK-70` (loại trừ `.gitattributes`, `README.md`, `docs/index/*`) và commit theo Conventional Commits trên nhánh `feat/TASK-68-orders-search-filter-paging`.
  - **Acceptance Criteria:**
    - `.\mvnw.cmd test-compile` pass, 0 lỗi compiler/linter.
    - `.\mvnw.cmd test` pass và `OrderDetailIntegrationTest` không regression.
    - Responsive `768px` & `1280px` đạt chuẩn `NFR-01`.
    - Commit lịch sử sạch, đúng định dạng `<type>(<scope>): <mô tả> (TASK-70)` trên nhánh `feat/TASK-68-orders-search-filter-paging`.
  - **Verification:** `.\mvnw.cmd test-compile; .\mvnw.cmd test; git status --short; git log -n 5 --oneline`
  - **Files:** `tasks/TASK-70/plan.md`, `tasks/TASK-70/todo.md`, `OrderController.java`, `order/list.html`, `style.css`, `OrderListWebTests.java`

### Checkpoint 3 — Definition of Done (`TASK-70`)
- [x] Code hoàn chỉnh theo SDD §5.1.6 / §5.2 và thiết kế UI, đã commit đúng quy định trên `feat/TASK-68-orders-search-filter-paging`.
- [x] Pass MockMvc test render `GET /orders` cho cả 2 role (`MANAGER`, `STAFF`) và phân trang.
- [x] Đã kiểm tra responsive ở `768px` và `1280px`.
- [x] Biên dịch sạch trên JDK 25 (`.\mvnw.cmd test-compile`), không có lỗi compiler/linter.
