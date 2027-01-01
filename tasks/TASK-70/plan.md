# Plan: TASK-70 — Cài đặt route `GET /orders` trong `OrderController` và xây dựng giao diện `order/list.html`

> **Source spec:** `TASK-70.doc` (Sub-task), `TASK-68.doc` (Parent User Story — `US-13`), `docs/SDD_BonsaiCare.md` (§5.1.6 `OrderController`, §5.2 UI/UX & View Slots, §6.1–6.2 Security & Performance), `AGENTS.md`
> **Parent User Story:** `TASK-68` — `[US-13] Tra cứu, tìm kiếm và lọc danh sách đơn hàng phân trang theo phạm vi vai trò` (`FR-12.1`, `FR-12.2`, `A-07`, `D11`, `D18`, `UC-ORD-01`, `NFR-01`, `NFR-03`, `NFR-04`)
> **Sub-task:** `TASK-70` (Story Points: 2 | Priority: High | Labels: `backend, controller, frontend, ui`)
> **Branch:** `feat/TASK-68-orders-search-filter-paging`
> **Thư mục task:** `tasks/TASK-70/`
> **Task list:** `tasks/TASK-70/todo.md`
> **Nền tảng hiện có:**
> - `TASK-69` (đã hoàn tất trên nhánh hiện tại, commit `6c98c05`): `OrderSummaryView` DTO và `OrderQueryService.findOrders(UserAccount, String, String, Pageable)` đã sẵn sàng xử lý phân quyền `MANAGER` vs `STAFF`, chuẩn hóa `status`/`keyword`/`Pageable`, và lọc/phân trang không tải toàn bộ vào RAM.
> - `TASK-72` / `US-14` (Done): `OrderController` đã tồn tại với `GET /orders/{orderId}`, `order/detail.html`, và `SecurityConfig` đã cấu hình sẵn `.requestMatchers("/orders/**").hasAnyRole("MANAGER", "STAFF")`.
> **Phạm vi loại trừ (Out of Scope):**
> - Không sửa logic query/repository/DTO đã hoàn thành ở `TASK-69` (trừ khi phát hiện bug tích hợp thực sự).
> - Không viết full Integration Test suite với DB thực (`TASK-71`) và Unit Test suite cho `OrderQueryService.findOrders` (`TASK-91`); trong `TASK-70` chỉ viết MockMvc web test kiểm chứng render `GET /orders` cho 2 role + pagination theo DoD #2 và chạy regression với `OrderDetailIntegrationTest`.

---

## 1. Overview

`TASK-70` hoàn thiện tầng HTTP MVC và màn hình giao diện danh sách đơn hàng thích ứng theo vai trò cho `US-13`:
1. Mở rộng `com.oosd.bonsaicare.controller.OrderController` để bổ sung route `GET /orders` nhận các tham số `status`, `keyword`, `page` (mặc định `0`), `size` (mặc định `20`), ủy quyền truy vấn cho `OrderQueryService.findOrders(...)`, truyền model attributes chuẩn (`orders`, `isManagerView`, `status`, `keyword`, `size`, `currentPath`) sang view `order/list`.
2. Dọn bỏ cơ chế dò động `RequestMappingHandlerMapping` trong constructor của `OrderController` (từ giai đoạn `TASK-72` khi `/orders` chưa tồn tại) và thiết lập `orderListAvailable = true` để đảm bảo nút quay lại trên `order/detail.html` và mục điều hướng trên `fragments/layout.html` luôn trỏ chính xác về `/orders` mà không gặp lỗi lifecycle khi khởi tạo bean.
3. Xây dựng template Thymeleaf `src/main/resources/templates/order/list.html` kế thừa `fragments/layout` (tham chiếu thiết kế `docs/design/12-don-hang-nhan-vien/` và `docs/design/26-don-hang-toan-cua-hang/`), đáp ứng responsive ở `768px` và `1280px`, hiển thị đầy đủ badge trạng thái đơn, phương thức thanh toán, trạng thái thanh toán (an toàn null cho đơn legacy `D18`), lý do hủy cho đơn `CANCELED`, cột người tạo + gợi ý tìm theo username dành riêng cho `MANAGER`, phân trang Bootstrap 5 bảo toàn bộ lọc, và empty state rõ ràng.
4. Viết MockMvc web test kiểm chứng render `GET /orders` cho cả `MANAGER` và `STAFF`, phân trang, bảo toàn filter params, xử lý input không hợp lệ (`status=INVALID`, `page < 0`, `size <= 0`), và không làm vỡ `OrderDetailIntegrationTest`.

---

## 2. Quy định Git Branch & Commit (Bắt buộc)

- **Nhánh làm việc duy nhất:** `feat/TASK-68-orders-search-filter-paging`.
  - **KHÔNG** tạo nhánh mới; kiểm tra `git branch --show-current` trước khi bắt đầu và trước mỗi lần commit.
  - **KHÔNG** tự động mở Pull Request trừ khi người dùng yêu cầu rõ ràng.
- **Quy ước Commit (Conventional Commits):**
  - Định dạng bắt buộc: `<type>(<scope>): <mô tả ngắn gọn bằng tiếng Việt> (TASK-70)`
  - Ví dụ hợp lệ:
    - `docs(orders): thêm kế hoạch triển khai và phân rã tác vụ (TASK-70)`
    - `feat(orders): bổ sung route GET /orders trong OrderController (TASK-70)`
    - `feat(orders): xây dựng giao diện order/list.html và style responsive (TASK-70)`
    - `test(orders): bổ sung MockMvc web tests cho GET /orders và phân trang (TASK-70)`
  - Không dùng tiền tố không chuẩn hoặc commit gộp nhiều tầng không liên quan.
- **Selective Staging (Chống commit nhầm file bẩn):**
  - Working tree hiện tại có các file chỉnh sửa ngoài phạm vi `TASK-70` (`.gitattributes`, `README.md`, `docs/index/INDEX.md`, `docs/index/index.json`, `docs/index/toc-core.md`).
  - **TUYỆT ĐỐI KHÔNG** dùng `git add .` hoặc `git add -A`. Luôn stage đích danh từng file liên quan đến `TASK-70` và kiểm tra `git status` + `git diff --cached --stat` trước khi commit.

---

## 3. Architecture & Implementation Decisions

### 3.1. `OrderController` — Route `GET /orders` và xử lý `orderListAvailable`
- **Vị trí:** `src/main/java/com/oosd/bonsaicare/controller/OrderController.java` (đã có `@Controller`, `@PreAuthorize("hasAnyRole('MANAGER', 'STAFF')")`).
- **Xử lý `orderListAvailable`:**
  - Hiện tại constructor của `OrderController` inject `ObjectProvider<RequestMappingHandlerMapping>` và gọi `hasGetMapping(handlerMapping, "/orders")`. Khi `GET /orders` nằm ngay trong `OrderController`, việc quét `handlerMapping.getHandlerMethods()` trong constructor sẽ chạy trước khi Spring đăng ký xong chính `OrderController`, dễ trả về `false` sai lệch.
  - **Quyết định:** Vì `OrderController` trực tiếp phục vụ `GET /orders`, bỏ `ObjectProvider<RequestMappingHandlerMapping>` và helper `hasGetMapping(...)`, truyền thẳng `model.addAttribute("orderListAvailable", true)` ở `orderDetail(...)` (và giữ navbar luôn hiển thị link `/orders` theo `fragments/layout.html` dòng 58: `th:if="${orderListAvailable != false}"`).
- **Signature `GET /orders`:**
  ```java
  @GetMapping("/orders")
  public String listOrders(
      @RequestParam(name = "status", required = false) String status,
      @RequestParam(name = "keyword", required = false) String keyword,
      @RequestParam(name = "page", defaultValue = "0") int page,
      @RequestParam(name = "size", defaultValue = "20") int size,
      @LoggedIn Optional<UserAccount> currentUser,
      Model model)
  ```
- **Xử lý an toàn tham số & phân quyền:**
  - Xác thực `UserAccount actor = currentUser.orElseThrow(() -> new AccessDeniedException("Yêu cầu đăng nhập để xem danh sách đơn hàng."));` (đồng nhất với `orderDetail(...)`).
  - Chuẩn hóa sơ bộ `safePage = Math.max(page, 0)` và `safeSize = size > 0 ? Math.min(size, 100) : 20` trước khi tạo `PageRequest.of(safePage, safeSize)` (vì `PageRequest.of(-1, 20)` hoặc `size <= 0` sẽ ném `IllegalArgumentException` trước khi vào `OrderQueryService`).
  - Gọi `Page<OrderSummaryView> orders = orderQueryService.findOrders(actor, status, keyword, PageRequest.of(safePage, safeSize));`.
  - Xác định `boolean isManagerView = actor.hasRole(Role.of("MANAGER"));` (nhất quán với `OrderQueryService.ROLE_MANAGER`, hỗ trợ cả `MANAGER+STAFF`).
  - Chuẩn hóa giá trị giữ lại cho form filter:
    - `selectedStatus`: chỉ giữ `"COMPLETED"` hoặc `"CANCELED"` (case-insensitive, trim); các giá trị lạ như `"INVALID"` được đưa về `""` (tất cả trạng thái) để dropdown không chọn nhầm và không gây HTTP 500.
    - `trimmedKeyword`: `keyword != null ? keyword.trim() : ""`.
- **Model attributes trả về view `order/list`:**
  - `orders`: `Page<OrderSummaryView>`
  - `isManagerView`: `boolean`
  - `status`: `String` (`""`, `"COMPLETED"`, hoặc `"CANCELED"`)
  - `keyword`: `String` (đã trim, mặc định `""`)
  - `size`: `int` (lấy từ `orders.getSize()` để đồng bộ kích thước trang thực tế)
  - `currentPath`: `"/orders"` (để `fragments/layout.html` highlight đúng nav item nếu dùng `currentPath`)
  - `orderListAvailable`: `true`

### 3.2. Bảo mật & Tầng `SecurityConfig`
- `SecurityConfig.java` dòng 65 đã khai báo `.requestMatchers("/orders/**").hasAnyRole("MANAGER", "STAFF")`, khớp cả `/orders` và `/orders/{orderId}`. Request chưa đăng nhập vào `GET /orders` sẽ tự động chuyển hướng `302 /login` (`AC-4`). Không cần sửa `SecurityConfig.java`.

### 3.3. Template `src/main/resources/templates/order/list.html` & CSS
- **Layout & Navigation:**
  - Kế thừa `layout:decorate="~{fragments/layout}"` với `<title>` động theo vai trò: `"Đơn hàng toàn cửa hàng"` (`isManagerView`) hoặc `"Đơn hàng của tôi"` (`!isManagerView`).
  - Tiêu đề trang và mô tả phụ phân biệt rõ phạm vi xem của `MANAGER` (toàn cửa hàng, chế độ chỉ đọc) và `STAFF` (đơn hàng do chính mình tạo).
- **Thanh tìm kiếm & bộ lọc (`GET /orders`):**
  - Form `method="get"` `th:action="@{/orders}"`:
    - Ô nhập `keyword`: placeholder thích ứng vai trò — `isManagerView`: `"Tìm theo mã đơn hoặc tài khoản nhân viên..."`; `!isManagerView`: `"Tìm theo mã đơn hàng..."`.
    - Select `status`: Tất cả trạng thái (`""`), Hoàn thành (`COMPLETED`), Đã hủy (`CANCELED`).
    - Hidden input `size` (giữ `size` hiện tại nếu khác mặc định `20`) và reset `page=0` khi submit tìm kiếm/lọc mới.
    - Nút `"Tìm kiếm"` / `"Lọc"` và nút `"Xóa bộ lọc"` (chỉ hiển thị hoặc dẫn về `@{/orders}` khi đang có `keyword` hoặc `status`).
- **Bảng danh sách đơn hàng (`.table-responsive`):**
  - Các cột chuẩn:
    1. **Mã đơn** (`orderCode`, hiển thị gọn monospace + link đến `@{/orders/{id}(id=${order.orderId})}` đảm bảo `<= 3` cú nhấp tới chi tiết đơn theo `NFR-01`).
    2. **Thời gian tạo**: format `#temporals.format(order.createdAt, 'dd/MM/yyyy HH:mm:ss')` (tương thích `UTC+7` / `NFR-04`).
    3. **Người tạo** (`th:if="${isManagerView}"`): hiển thị `order.creatorUsername` (ẩn hoàn toàn với `STAFF`).
    4. **Thanh toán**:
       - Badge `paymentMethodType` (null-safe cho đơn legacy `D18`: nếu null hiển thị `"Chưa ghi nhận"` hoặc `"—"` với style neutral; nếu có giá trị dùng `order.paymentMethodType.displayName`).
       - Badge `paymentStatus` (null-safe: `PAID` -> xanh `"Đã thanh toán"`, `FAILED` -> đỏ `"Thanh toán thất bại"`, null -> neutral `"Chưa ghi nhận"`).
    5. **Tổng thanh toán**: `#numbers.formatInteger(order.payableTotal, 1, 'POINT') + ' đ'`; nếu `order.hasDiscount()` hiển thị thêm dòng phụ giảm giá nhỏ bên dưới (`Giảm ... đ`).
    6. **Trạng thái đơn**:
       - Tái sử dụng class từ `style.css`: `.bonsai-order-status-pill`, `.bonsai-order-status-completed` (`Hoàn thành`), `.bonsai-order-status-canceled` (`Đã hủy`).
       - Với đơn `CANCELED`: hiển thị rõ `cancelReason` (null-safe, giới hạn độ rộng/truncate có `title` tooltip để không vỡ bảng trên `768px`) ngay dưới badge trạng thái hoặc trong cột trạng thái/ghi chú.
    7. **Thao tác**: nút `"Xem chi tiết"` trỏ `@{/orders/{id}(id=${order.orderId})}`.
- **Empty State:**
  - Khi `orders.isEmpty()` (`orders.content` rỗng):
    - Nếu đang có filter (`!#strings.isEmpty(keyword) || !#strings.isEmpty(status)`): thông báo `"Không tìm thấy đơn hàng nào phù hợp với bộ lọc hiện tại."` kèm nút `"Xóa bộ lọc"` và vẫn giữ nguyên giá trị đã nhập trên thanh filter (`AC-3`).
    - Nếu không có filter: thông báo `"Chưa có đơn hàng nào."` (hoặc `"Bạn chưa tạo đơn hàng nào."` với `STAFF`).
- **Bootstrap 5 Pagination:**
  - Hiển thị tóm tắt số lượng (`Hiển thị X–Y trên tổng Z đơn hàng`) và thanh `<nav aria-label="Phân trang đơn hàng">` với `<ul class="pagination ...">` khi `orders.totalPages > 1`.
  - Nút `Trước`, danh sách số trang (có cửa sổ trang hợp lý nếu nhiều trang), nút `Sau`.
  - Mọi link chuyển trang dùng `@{/orders(page=${p}, size=${size}, status=${#strings.isEmpty(status) ? null : status}, keyword=${#strings.isEmpty(keyword) ? null : keyword})}` để bảo toàn bộ lọc mà không sinh query param rỗng thừa.
- **Styling (`src/main/resources/static/css/style.css`):**
  - Tái sử dụng tối đa token và class sẵn có (`.bonsai-order-title`, `.bonsai-order-status-pill`, `.bonsai-input-icon-left`, `.btn-outline-secondary-bonsai`).
  - Chỉ bổ sung các class nhỏ cần thiết cho bảng danh sách, cột mã đơn monospace, badge thanh toán, cancel reason preview, và quy tắc responsive tại `@media (max-width: 991.98px)` / `768px`.

### 3.4. Quy tắc code & kiểm thử (`AGENTS.md`)
- Tab indentation; import order `java.*` -> `javax.*` -> `org.*` -> `com.oosd.bonsaicare.*` -> `jakarta.*`; constructor injection; giữ `open-in-view: false` (view chỉ đọc DTO `OrderSummaryView`, không truy cập lazy entity).
- Test web layer cho `TASK-70`: tạo `src/test/java/com/oosd/bonsaicare/controller/OrderListWebTests.java` sử dụng MockMvc kiểm chứng:
  1. `MANAGER` gọi `GET /orders` trả `200`, view `order/list`, `isManagerView == true`, render cột `Người tạo` và gợi ý tìm theo tài khoản nhân viên.
  2. `STAFF` gọi `GET /orders` trả `200`, view `order/list`, `isManagerView == false`, không render cột `Người tạo`.
  3. Pagination (`page=1&size=20`) và bảo toàn filter params (`status=CANCELED`, `keyword=abc`) trong model và link phân trang.
  4. Input an toàn: `status=INVALID`, `page=-1`, `size=0` không gây HTTP 500.
  5. Empty state hiển thị đúng thông điệp và giữ nguyên bộ lọc.
  6. Unauthenticated request bị chuyển hướng `/login` (`302`).

---

## 4. Dependency Graph

```text
T1 (Kiểm tra trạng thái nhánh & baseline build/test)
 └──► T2 (Cập nhật OrderController: thêm GET /orders & fix orderListAvailable)
       ├──► T3 (Xây dựng template order/list.html theo vai trò + filter + pagination + empty state)
       │     └──► T4 (Bổ sung CSS responsive 768px / 1280px trong style.css)
       │           └──► T5 (Viết MockMvc web tests trong OrderListWebTests.java)
       │                 └──► T6 (Xác minh toàn diện: test-compile, test, regression, responsive check & commit)
```

---

## 5. Task Breakdown

### Phase 1 — Chuẩn bị & Backend MVC (`OrderController`)

- **T1: Xác minh nhánh Git, working tree và baseline compile**
  - **Mô tả:** Xác nhận đang đứng đúng nhánh `feat/TASK-68-orders-search-filter-paging`, kiểm kê danh sách file bẩn không thuộc phạm vi task để tránh stage nhầm, và chạy `.\mvnw.cmd test-compile` đảm bảo baseline JDK 25 sạch lỗi trước khi sửa code.
  - **Acceptance Criteria:**
    - `git branch --show-current` trả về đúng `feat/TASK-68-orders-search-filter-paging`.
    - `.\mvnw.cmd test-compile` pass với exit code `0`.
  - **Verification:** `git branch --show-current; git status --short; .\mvnw.cmd test-compile`
  - **Dependencies:** None
  - **Files likely touched:** None (read-only verification)
  - **Estimated scope:** S

- **T2: Bổ sung route `GET /orders` và dọn `orderListAvailable` trong `OrderController`**
  - **Mô tả:** Mở rộng `OrderController` với handler `@GetMapping("/orders")` gọi `orderQueryService.findOrders(...)`, chuẩn hóa an toàn `page`, `size`, `status`, `keyword`, tính `isManagerView` từ `Role.of("MANAGER")`, và truyền đầy đủ model attributes sang view `order/list`. Đồng thời bỏ `ObjectProvider<RequestMappingHandlerMapping>` trong constructor và set `orderListAvailable = true` ổn định cho cả `listOrders` và `orderDetail`.
  - **Acceptance Criteria:**
    - `GET /orders` nhận `status`, `keyword`, `page` (mặc định `0`), `size` (mặc định `20`) và trả về view name `"order/list"`.
    - Tham số bất thường (`page < 0`, `size <= 0`, `size > 100`, `status=INVALID`) được chuẩn hóa an toàn, không ném `IllegalArgumentException` hay HTTP 500.
    - Model chứa đủ: `orders`, `isManagerView`, `status`, `keyword`, `size`, `currentPath`, `orderListAvailable`.
    - `orderDetail(...)` vẫn hoạt động bình thường với `orderListAvailable = true` (link quay lại trỏ đúng `/orders`).
    - Tuân thủ Tab indentation, import order và constructor injection theo `AGENTS.md`.
  - **Verification:** `.\mvnw.cmd test-compile` và chạy regression `.\mvnw.cmd test -Dtest=OrderDetailIntegrationTest` (hoặc failsafe tương ứng nếu là `*IntegrationTest`).
  - **Dependencies:** T1
  - **Files likely touched:** `src/main/java/com/oosd/bonsaicare/controller/OrderController.java`
  - **Estimated scope:** S

### Phase 2 — Giao diện `order/list.html` & Responsive Styling

- **T3: Xây dựng giao diện `src/main/resources/templates/order/list.html`**
  - **Mô tả:** Tạo trang danh sách đơn hàng kế thừa `fragments/layout`, bám sát thiết kế `12-don-hang-nhan-vien` (STAFF) và `26-don-hang-toan-cua-hang` (MANAGER), gồm: header thích ứng vai trò, thanh tìm kiếm + lọc trạng thái giữ tham số, bảng `.table-responsive` với mã đơn (link chi tiết), ngày tạo `dd/MM/yyyy HH:mm:ss`, cột `Người tạo` chỉ hiển thị khi `isManagerView`, badge phương thức & trạng thái thanh toán (null-safe cho đơn legacy `D18`), tổng tiền VND + ghi chú giảm giá, badge trạng thái đơn + `cancelReason` rõ ràng cho đơn `CANCELED`, phân trang Bootstrap 5 bảo toàn filter, và empty state.
  - **Acceptance Criteria:**
    - Kế thừa `layout:decorate="~{fragments/layout}"`, ngôn ngữ giao diện hoàn toàn tiếng Việt (`NFR-01`).
    - `isManagerView == true`: hiển thị tiêu đề toàn cửa hàng, cột `Người tạo`, placeholder tìm kiếm gợi ý mã đơn hoặc tài khoản nhân viên.
    - `isManagerView == false`: hiển thị tiêu đề đơn hàng của tôi, ẩn cột `Người tạo`, placeholder tìm kiếm chỉ nhắc mã đơn.
    - Mọi trường nullable (`paymentMethodType`, `paymentStatus`, `cancelReason`, `creatorUsername`) đều được render null-safe, không gây `TemplateProcessingException`.
    - Đơn `CANCELED` hiển thị rõ badge `FAILED` / `Thanh toán thất bại` (nếu có) và `cancelReason`.
    - Link phân trang giữ nguyên `status`, `keyword`, `size`; empty state giữ nguyên giá trị filter đã chọn.
    - Nhấp mã đơn hoặc nút chi tiết đi tới `/orders/{orderId}` trong 1 cú nhấp (`<= 3` cú nhấp).
  - **Verification:** Kiểm tra cú pháp Thymeleaf qua MockMvc render test ở T5 và duyệt thực tế trên trình duyệt ở T6.
  - **Dependencies:** T2
  - **Files likely touched:** `src/main/resources/templates/order/list.html`
  - **Estimated scope:** M

- **T4: Tinh chỉnh CSS cho danh sách đơn hàng & Responsive (`768px`, `1280px`)**
  - **Mô tả:** Tái sử dụng các class `.bonsai-order-*` có sẵn trong `style.css` và bổ sung tối thiểu các class cần thiết cho bảng đơn hàng (monospace order code, payment badges, cancel reason text wrapping/ellipsis, filter bar alignment, pagination theme khớp màu xanh BonsaiCare) đảm bảo không vỡ layout hoặc tràn ngang bất thường ở viewport `768px` và `1280px`.
  - **Acceptance Criteria:**
    - Thanh filter, bảng `.table-responsive`, badge và pagination hiển thị gọn gàng, dễ đọc ở cả `768px` (tablet) và `1280px` (desktop).
    - Không làm thay đổi hay phá vỡ styling của `order/detail.html` và `inventory/list.html`.
  - **Verification:** Kiểm tra trực quan tại `768px` và `1280px` (DevTools Responsive Mode khi chạy app) ở T6.
  - **Dependencies:** T3
  - **Files likely touched:** `src/main/resources/static/css/style.css`
  - **Estimated scope:** S

### Phase 3 — Kiểm thử MockMvc, Xác minh & Commit

- **T5: Viết MockMvc web tests cho `GET /orders` (`OrderListWebTests.java`)**
  - **Mô tả:** Tạo test suite `OrderListWebTests` trong `src/test/java/com/oosd/bonsaicare/controller/` kiểm chứng render HTML của `GET /orders` cho cả vai trò `MANAGER` và `STAFF`, phân trang (`page`, `size`, link chuyển trang giữ `status`/`keyword`), hiển thị đơn `COMPLETED` vs `CANCELED` (có `FAILED` + `cancelReason`) và đơn legacy `D18` (payment fields null), empty state, tham số không hợp lệ (`status=INVALID`, `page=-1`, `size=0`), và chuyển hướng `302 /login` khi chưa đăng nhập.
  - **Acceptance Criteria:**
    - Toàn bộ test case trong `OrderListWebTests` pass.
    - Bao phủ đầy đủ DoD #2: render `GET /orders` cho cả 2 role (`MANAGER`, `STAFF`) và phân trang.
    - Không làm trùng lặp nặng nề với full Integration Test DB của `TASK-71`.
  - **Verification:** `.\mvnw.cmd test -Dtest=OrderListWebTests`
  - **Dependencies:** T2, T3, T4
  - **Files likely touched:** `src/test/java/com/oosd/bonsaicare/controller/OrderListWebTests.java`
  - **Estimated scope:** M

- **T6: Xác minh DoD toàn diện, kiểm tra Responsive và Commit theo quy định**
  - **Mô tả:** Chạy biên dịch sạch trên JDK 25 (`.\mvnw.cmd test-compile`), chạy unit/web tests (`.\mvnw.cmd test`) và regression cho `OrderDetailIntegrationTest` (`.\mvnw.cmd failsafe:integration-test -Dit.test=OrderDetailIntegrationTest` hoặc `verify` theo cấu hình Maven), kiểm tra responsive tại `768px` và `1280px`, sau đó stage đích danh các file của `TASK-70` và commit theo Conventional Commits trên nhánh `feat/TASK-68-orders-search-filter-paging`.
  - **Acceptance Criteria:**
    - `.\mvnw.cmd test-compile` và `.\mvnw.cmd test` pass, không có compiler/linter error.
    - `OrderDetailIntegrationTest` pass (không regression).
    - Kiểm tra responsive tại `768px` và `1280px` đạt chuẩn `NFR-01`.
    - Mọi commit nằm trên `feat/TASK-68-orders-search-filter-paging`, tuân thủ Conventional Commits có `(TASK-70)`, không dính các file bẩn ngoài phạm vi.
  - **Verification:** `.\mvnw.cmd test-compile; .\mvnw.cmd test; git status --short; git log -n 5 --oneline`
  - **Dependencies:** T5
  - **Files likely touched:** Chỉ các file thuộc `TASK-70` (`tasks/TASK-70/*`, `OrderController.java`, `order/list.html`, `style.css`, `OrderListWebTests.java`)
  - **Estimated scope:** S

---

## 6. Checkpoints

1. **Checkpoint 1 (Sau T2):** `OrderController` biên dịch sạch, `GET /orders` sẵn sàng, `orderListAvailable = true` không phá vỡ `order/detail.html` hay `OrderDetailIntegrationTest`.
2. **Checkpoint 2 (Sau T4):** `order/list.html` + CSS hoàn chỉnh đầy đủ thành phần theo thiết kế `12-don-hang-nhan-vien` và `26-don-hang-toan-cua-hang`.
3. **Checkpoint 3 (Sau T6 — Gate hoàn tất `TASK-70`):** Toàn bộ MockMvc tests pass, compile sạch trên JDK 25, responsive `768px`/`1280px` đã kiểm tra, các commit sạch đúng quy định trên `feat/TASK-68-orders-search-filter-paging`.

---

## 7. Risks & Mitigations

| Rủi ro | Tác động | Biện pháp giảm thiểu |
|---|---|---|
| Constructor của `OrderController` gọi `hasGetMapping(handlerMapping, "/orders")` trước khi route `/orders` được đăng ký | `orderListAvailable` bị trả về `false` sai lệch, làm hỏng link quay lại ở `order/detail.html` | Bỏ cơ chế dò động trong constructor và set thẳng `orderListAvailable = true` vì `OrderController` trực tiếp cung cấp `GET /orders`. |
| Đơn hàng legacy (`D18`) có `paymentMethodType == null` hoặc `paymentStatus == null` | Thymeleaf ném `SpelEvaluationException` / HTTP 500 khi gọi `.displayName` | Kiểm tra null rõ ràng trong `order/list.html` (`order.paymentMethodType != null ? order.paymentMethodType.displayName : 'Chưa ghi nhận'`) và thêm test case legacy trong `OrderListWebTests`. |
| Người dùng truyền `page=-1`, `size=0`, hoặc `status=INVALID` trên URL | `PageRequest.of(...)` ném `IllegalArgumentException` gây HTTP 500 | Guard clause trong `OrderController` chuẩn hóa `page >= 0`, `1 <= size <= 100` (mặc định `20`), và chuẩn hóa `status` trước khi trả về model. |
| `git add .` vô tình commit nhầm các file đang bẩn trong working tree (`.gitattributes`, `README.md`, `docs/index/*`) | Lịch sử commit nhiễu, lẫn thay đổi ngoài phạm vi `TASK-70` | Luôn stage đích danh từng file bằng `git add <path>` và kiểm tra `git diff --cached --stat` trước mỗi commit. |
| Bảng nhiều cột (đặc biệt view `MANAGER` có thêm cột `Người tạo` + `cancelReason`) bị tràn ở `768px` | Vi phạm `NFR-01` responsive | Bọc bảng trong `.table-responsive`, giới hạn độ rộng `cancelReason` với `text-truncate` + `title` tooltip, kiểm tra thực tế ở `768px` và `1280px`. |

---

## 8. Open Questions

- **Q1 (Phạm vi kiểm tra Responsive tự động vs thủ công):** Việc kiểm tra responsive `768px` và `1280px` ở T6 dự kiến thực hiện trực tiếp trên trình duyệt (DevTools) khi chạy ứng dụng cục bộ. Nếu nhóm muốn đính kèm ảnh chụp minh chứng vào báo cáo sprint, có thể bổ sung sau bước T6 mà không ảnh hưởng mã nguồn.
- **Q2 (Phân ranh giới test giữa `TASK-70` và `TASK-71`):** `OrderListWebTests` trong `TASK-70` tập trung vào MockMvc web/template render cho 2 role và phân trang (đáp ứng DoD #2 của `TASK-70`), giữ lại các kịch bản end-to-end với dữ liệu DB thực nhiều nhân viên (`TC-ORD-01`, `TC-ORD-02`, `TC-ORD-08`) cho `TASK-71`.
