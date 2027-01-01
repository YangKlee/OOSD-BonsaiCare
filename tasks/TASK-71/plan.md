# Plan: TASK-71 — Viết kiểm thử tích hợp danh sách đơn hàng, tìm kiếm, lọc và cô lập A-07 (`TC-ORD-01`, `TC-ORD-02`, `TC-ORD-08`)

> **Source spec:** `TASK-71.doc` (Sub-task), `TASK-68.doc` (Parent User Story — `US-13`), `docs/requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md` (§7 `TC-ORD-01`, `TC-ORD-02`, `TC-ORD-08`), `AGENTS.md`
> **Parent User Story:** `TASK-68` — `[US-13] Tra cứu, tìm kiếm và lọc danh sách đơn hàng phân trang theo phạm vi vai trò` (`FR-12.1`, `FR-12.2`, `BR-09`, `A-07`, `D9`, `D11`, `D12`, `D18`, `UC-ORD-01`, `NFR-01`, `NFR-03`, `NFR-04`, `NFR-07`)
> **Sub-task:** `TASK-71` (Story Points: 1 | Priority: High | Labels: `security, testing`)
> **Branch:** `feat/TASK-68-orders-search-filter-paging`
> **Thư mục task:** `tasks/TASK-71/`
> **Task list:** `tasks/TASK-71/todo.md`
> **Nền tảng hiện có:**
> - `TASK-69` (đã hoàn tất trên nhánh hiện tại, commit `6c98c05`): `OrderSummaryView` DTO và `OrderQueryService.findOrders(UserAccount, String, String, Pageable)` đã cài đặt phân quyền `MANAGER` vs `STAFF`, chuẩn hóa `status`/`keyword`/`Pageable`, lọc và phân trang theo đúng phạm vi vai trò.
> - `TASK-70` (đã hoàn tất trên nhánh hiện tại, commits `feb8935`..`ca4cf08`): Route `GET /orders` trong `OrderController`, template `order/list.html`, style responsive và `OrderListWebTests.java` (MockMvc với `@MockitoBean`) đã sẵn sàng.
> - `TASK-72` / `US-14` (Done): `OrderDetailIntegrationTest.java` đã thiết lập sẵn mẫu Integration Test không gắn `@Transactional` để kiểm chứng `open-in-view=false`, kèm pattern tạo dữ liệu Salespoint `OrderManagement<BonsaiOrder>` và dọn dẹp `@AfterEach`.
> **Phạm vi loại trừ (Out of Scope):**
> - Không viết Unit Test độc lập cho `OrderQueryService.findOrders` (thuộc phạm vi `TASK-91`).
> - Không sửa logic production ở `OrderController`, `OrderQueryService`, `order/list.html` trừ khi kiểm thử tích hợp phát hiện lỗi thực sự (nếu phát hiện bug, tách commit `fix(orders): ... (TASK-71)` riêng biệt).
> - Không sửa hoặc xóa `OrderListWebTests.java` (`TASK-70`) hay `OrderDetailIntegrationTest.java` (`TASK-72`).

---

## 1. Overview

`TASK-71` tự động hóa bộ Integration Test end-to-end (từ tầng HTTP Security + `OrderController` → `OrderQueryService` → Salespoint `OrderManagement<BonsaiOrder>` → H2 database → Thymeleaf `order/list.html`) trong file `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java` nhằm kiểm chứng toàn diện `US-13` và quy tắc cô lập dữ liệu `A-07` (`D18`):

1. **`TC-ORD-01` (Phạm vi toàn cửa hàng — `MANAGER` và `MANAGER+STAFF`):** Xác minh tài khoản `manager` (`MANAGER`) và `owner` (`MANAGER + STAFF`) khi mở `GET /orders` đều nhìn thấy đầy đủ đơn hàng do `staff1`, `staff2` và `owner` lập ở chế độ chỉ đọc, hiển thị cột `Người lập` và sắp xếp mới nhất trước.
2. **`TC-ORD-02` (Cô lập dữ liệu `A-07` — `STAFF` thuần):** Xác minh `staff1` (`STAFF` thuần) chỉ thấy các đơn do chính `staff1` lập dựa trên `userAccountIdentifier` (không dựa trên tên/SĐT khách vãng lai), ẩn cột `Người lập`, và khi lọc trạng thái, chuyển trang hoặc tìm trực tiếp bằng mã đơn / username của `staff2` thì tuyệt đối không rò rỉ bản ghi hay tổng số đếm (`totalElements`).
3. **`TC-ORD-08` (Tìm kiếm, lọc, biên lỗi & phân trang):** Xác minh lọc kết hợp `status=CANCELED&keyword=<GUID_prefix>` (hiển thị rõ `paymentStatus = FAILED` và `cancelReason`), `MANAGER` tìm kiếm thêm theo `creatorUsernameSnapshot` (case-insensitive), tham số lỗi như `status=INVALID` (và `page`/`size` không hợp lệ) không gây HTTP `500`, danh sách rỗng hiển thị thông báo rõ ràng và giữ nguyên tiêu chí lọc, đồng thời kiểm chứng phân trang thực tế vượt ngưỡng mặc định `20` đơn/trang (`AC-3`) và chuyển hướng `302 /login` khi chưa đăng nhập (`AC-4`).

---

## 2. Quy định Git Branch & Commit (Bắt buộc)

- **Nhánh làm việc duy nhất:** `feat/TASK-68-orders-search-filter-paging`.
  - **KHÔNG** tạo nhánh mới; luôn kiểm tra `git branch --show-current` trước khi bắt đầu và trước mỗi lần commit.
  - **KHÔNG** tự động mở Pull Request trừ khi người dùng yêu cầu rõ ràng.
- **Quy ước Commit (Conventional Commits):**
  - Định dạng bắt buộc: `<type>(<scope>): <mô tả ngắn gọn bằng tiếng Việt> (TASK-71)`
  - Ví dụ hợp lệ:
    - `docs(orders): thêm kế hoạch triển khai và phân rã tác vụ kiểm thử tích hợp (TASK-71)`
    - `test(orders): khởi tạo khung OrderListIntegrationTest và kiểm thử xác thực GET /orders (TASK-71)`
    - `test(orders): bổ sung kiểm thử tích hợp TC-ORD-01 và TC-ORD-02 cô lập A-07 (TASK-71)`
    - `test(orders): bổ sung kiểm thử tích hợp TC-ORD-08 tìm kiếm, lọc và phân trang (TASK-71)`
    - `fix(orders): <mô tả ngắn nếu phát hiện lỗi khi chạy integration test> (TASK-71)` (chỉ dùng nếu thực sự cần sửa code production)
  - Mỗi commit phải sạch, gom đúng phạm vi logic, không gộp thay đổi ngoài `TASK-71`.
- **Selective Staging (Chống commit nhầm file bẩn):**
  - Working tree hiện tại đang có sẵn các file chỉnh sửa ngoài phạm vi `TASK-71`: `.gitattributes`, `README.md`, `docs/index/INDEX.md`, `docs/index/index.json`, `docs/index/toc-core.md`.
  - **TUYỆT ĐỐI KHÔNG** dùng `git add .` hoặc `git add -A`. Luôn stage đích danh từng file thuộc `TASK-71` và kiểm tra `git status --short` cùng `git diff --cached --stat` trước khi commit.

---

## 3. Architecture & Test Design Decisions

### 3.1. Lớp kiểm thử & Ràng buộc `open-in-view=false`
- **Đường dẫn:** `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java`.
- **Annotations:** `@SpringBootTest` và `@AutoConfigureMockMvc`.
- **Không gắn `@Transactional` ở cấp lớp/method test:** Giữ đúng kỹ thuật của `OrderDetailIntegrationTest` nhằm đảm bảo transaction của `OrderQueryService.findOrders(...)` kết thúc trước khi Thymeleaf render `order/list.html`, qua đó kiểm chứng thực tế `spring.jpa.open-in-view=false` (`NFR-04`) và không phát sinh `LazyInitializationException`.
- **Không dùng `@MockitoBean`:** Toàn bộ tầng `SecurityConfig` → `OrderController` → `OrderQueryService` → `OrderManagement<BonsaiOrder>` → H2 DB chạy thật 100%, tránh trùng lặp vai trò với `OrderListWebTests.java`.

### 3.2. Chiến lược Test Data & Dọn dẹp DB
- Tái sử dụng 4 tài khoản seed sẵn từ `DataInitializer` qua `UserAccountManagement.findByUsername(...)`:
  - `manager` (`MANAGER` thuần)
  - `owner` (`MANAGER` + `STAFF`)
  - `staff1` (`STAFF` thuần)
  - `staff2` (`STAFF` thuần)
- Lưu vết mọi entity tạo trong từng test (`createdOrders`, `createdInventoryItems`, `createdProducts`) và dọn sạch trong `@AfterEach` theo đúng thứ tự ràng buộc khóa ngoại:
  1. `orderManagement.get(order.getId()).ifPresent(orderManagement::delete)`
  2. `inventory.deleteAll(createdInventoryItems)`
  3. `bonsaiCatalog.deleteAll(createdProducts)`
- Tạo helper `createCompletedOrder(...)` và `createCanceledOrder(...)` tương tự `OrderDetailIntegrationTest`, trong đó:
  - Hỗ trợ tùy chọn `customerName`/`customerPhone` (dùng cho test chứng minh `A-07` phân quyền theo `userAccountIdentifier`, không theo thông tin khách vãng lai).
  - Hỗ trợ nhiều `PaymentMethodType` (`CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`) và `cancelReason` rõ ràng cho đơn `CANCELED` (`PaymentStatus.FAILED`).
  - Bảo đảm mã sản phẩm test dùng prefix riêng (ví dụ `DT-T71-...`) và kiểm tra tính duy nhất của GUID prefix khi test `TC-ORD-08` (dùng tối thiểu 8–13 ký tự đầu hoặc một đoạn duy nhất của `orderCode` để không bao giờ va chạm ngẫu nhiên với dữ liệu khác).

### 3.3. Chiến lược Assertion (Model + HTML)
- Kết hợp kiểm chứng ở cả 2 lớp trên cùng một `MvcResult`:
  1. **Model attribute (`Page<OrderSummaryView>`):** Ép kiểu an toàn `modelAndView.getModel().get("orders")` để xác minh chính xác `getTotalElements()`, `getTotalPages()`, `getNumber()`, `getSize()`, và danh sách `orderId` / `orderCode` / `creatorUsername` / `orderStatus` / `paymentStatus` / `cancelReason` trả về.
  2. **HTML output (sau khi `HtmlUtils.htmlUnescape`):** Xác minh chính xác nội dung render trên `order/list.html` (tiêu đề theo vai trò, cột `Người lập` có/không xuất hiện, badge `Hoàn tất` / `Đã hủy`, `Thanh toán thất bại`, `cancelReason`, giá trị input `keyword` và option `selected` cho `status`, thông báo empty state, và link phân trang).
- **Cẩn trọng với dữ liệu seed sẵn trong H2:** Khi kiểm tra danh sách không có bộ lọc (`GET /orders`), so sánh theo tập các đơn đã tạo trong test (hoặc chênh lệch `totalElements` so với baseline) để test không bị phụ thuộc cứng vào số lượng đơn seed sẵn (nếu có) nhưng vẫn phát hiện được rò rỉ dữ liệu giữa `staff1` và `staff2`.

### 3.4. Lưu ý quan trọng về Maven Surefire vs Failsafe (`pom.xml`)
- Trong `pom.xml`:
  - `maven-surefire-plugin` (`.\mvnw.cmd test`) **loại trừ** `**/*IntegrationTest.java`.
  - `maven-failsafe-plugin` (`.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify`) **thực thi** `**/*IntegrationTest.java`.
- Vì vậy, quá trình xác minh `TASK-71` bắt buộc chạy **cả Failsafe** (để thực sự chạy `OrderListIntegrationTest` và kiểm tra regression `OrderDetailIntegrationTest`) **lẫn Surefire** (`.\mvnw.cmd test` và `.\mvnw.cmd test-compile` theo DoD trong `TASK-71.doc`).

---

## 4. Dependency Graph

```text
T1 (Xác minh nhánh Git, working tree & baseline compile/Failsafe)
 └──► T2 (Khởi tạo khung OrderListIntegrationTest + helpers + test Auth/RBAC AC-4)
       ├──► T3 (Cài đặt kịch bản TC-ORD-01: MANAGER & MANAGER+STAFF xem toàn bộ đơn)
       │     └──► T4 (Cài đặt kịch bản TC-ORD-02: STAFF thuần cô lập A-07, lọc & chuyển trang)
       │           └──► T5 (Cài đặt kịch bản TC-ORD-08 & phân trang > 20 đơn, status=INVALID, empty state)
       │                 └──► T6 (Xác minh DoD toàn diện: JDK 25 compile, Failsafe, Surefire & Commit)
```

---

## 5. Task Breakdown

### Phase 1 — Chuẩn bị & Khung kiểm thử tích hợp

- **T1: Xác minh nhánh Git, working tree và baseline build/test**
  - **Mô tả:** Xác nhận đang đứng đúng nhánh `feat/TASK-68-orders-search-filter-paging`, kiểm kê các file bẩn ngoài phạm vi task để không stage nhầm, và chạy `.\mvnw.cmd test-compile` xác nhận baseline sạch trên JDK 25.
  - **Acceptance Criteria:**
    - `git branch --show-current` trả về `feat/TASK-68-orders-search-filter-paging`.
    - `.\mvnw.cmd test-compile` pass với exit code `0`.
  - **Verification:** `git branch --show-current; git status --short; .\mvnw.cmd test-compile`
  - **Dependencies:** None
  - **Files likely touched:** None (read-only verification)
  - **Estimated scope:** S

- **T2: Khởi tạo `OrderListIntegrationTest.java`, helper tạo/dọn dữ liệu và test xác thực (`AC-4`)**
  - **Mô tả:** Tạo file `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java` theo đúng coding conventions trong `AGENTS.md` (Tab indentation, thứ tự import, không wildcard `*`, Javadoc tiếng Việt dẫn chiếu `US-13` / `TASK-71` / `TC-ORD-01, 02, 08`). Cài đặt các helper `findSeededUser`, `createProductWithStock`, `createCompletedOrder`, `createCanceledOrder`, `extractOrdersPage`, `unescapedBody`, và `@AfterEach tearDown()`. Bổ sung các test nền cho xác thực và phân quyền cơ bản: chưa đăng nhập gọi `GET /orders` chuyển hướng `302 /login` (`AC-4`), tài khoản không có role nội bộ hoặc role `CUSTOMER` nhận `403 Forbidden`.
  - **Acceptance Criteria:**
    - File biên dịch sạch và không gắn `@Transactional` ở cấp lớp/method để kiểm chứng `open-in-view=false`.
    - `@AfterEach` dọn sạch toàn bộ đơn hàng, tồn kho và sản phẩm đã tạo.
    - Test `AC-4` (`302 /login`) và `403 Forbidden` cho role không hợp lệ pass qua Failsafe.
  - **Verification:** `.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify "-Dit.test=OrderListIntegrationTest"`
  - **Dependencies:** T1
  - **Files likely touched:** `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java`
  - **Estimated scope:** S

### Checkpoint 1 — Sau Phase 1
- [ ] Khung `OrderListIntegrationTest` biên dịch sạch và chạy pass qua Failsafe, DB được dọn sạch sau mỗi test.

---

### Phase 2 — Kịch bản phân quyền & cô lập `A-07` (`TC-ORD-01`, `TC-ORD-02`)

- **T3: Cài đặt kịch bản `TC-ORD-01` — `MANAGER` và `MANAGER+STAFF` xem toàn bộ đơn hàng cửa hàng**
  - **Mô tả:** Viết test tích hợp tạo đơn hàng thực cho `staff1`, `staff2` và `owner` (đủ cả `COMPLETED` và `CANCELED`, có giảm giá và nhiều phương thức thanh toán). Kiểm chứng cả `manager` (`MANAGER`) và `owner` (`MANAGER + STAFF`) gọi `GET /orders` đều nhận HTTP `200`, view `order/list`, `isManagerView == true`, thấy đủ toàn bộ đơn của `staff1`, `staff2`, `owner` ở chế độ chỉ đọc, có cột `Người lập` với đúng username, link sang chi tiết `/orders/{id}`, và thứ tự sắp xếp mới nhất trước.
  - **Acceptance Criteria:**
    - `manager` thấy đủ cả 3 nhóm đơn (`staff1`, `staff2`, `owner`) trong `Page<OrderSummaryView>` và HTML.
    - `owner` (`MANAGER + STAFF`) thấy đủ cả 3 nhóm đơn (`staff1`, `staff2`, `owner`) trong `Page<OrderSummaryView>` và HTML.
    - Giao diện hiển thị cột `Người lập`, tiêu đề `Đơn hàng toàn cửa hàng`, và không có nút sửa/xóa đơn (chỉ đọc).
  - **Verification:** `.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify "-Dit.test=OrderListIntegrationTest"`
  - **Dependencies:** T2
  - **Files likely touched:** `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java`
  - **Estimated scope:** S

- **T4: Cài đặt kịch bản `TC-ORD-02` — Cô lập dữ liệu `A-07` cho `STAFF` thuần**
  - **Mô tả:** Viết test tích hợp tạo đơn của `staff1`, `staff2` (cố tình dùng chung tên/SĐT khách vãng lai để xác minh quyền dựa trên `userAccountIdentifier`) và `owner`. Kiểm chứng `staff1` (`STAFF` thuần):
    1. Mở `GET /orders`: chỉ thấy đơn của `staff1`, `isManagerView == false`, không render cột `Người lập`, `totalElements` khớp đúng số đơn của `staff1` và không chứa bất kỳ `orderCode` nào của `staff2` hay `owner`.
    2. Tìm kiếm bằng `keyword=<orderCode hoặc GUID prefix của đơn staff2>`: trả danh sách rỗng (`totalElements == 0`), tuyệt đối không lộ bản ghi hay tổng số đếm, vẫn giữ nguyên `keyword` trên ô tìm kiếm.
    3. Tìm kiếm bằng `keyword=staff2` (username người lập khác): không trả về đơn của `staff2`.
    4. Lọc theo `status=COMPLETED` / `status=CANCELED` và chuyển trang (`page=0&size=2`, `page=1&size=2`): `totalElements`, `totalPages` và nội dung từng trang hoàn toàn cô lập trong phạm vi đơn của `staff1`.
  - **Acceptance Criteria:**
    - `staff1` không bao giờ thấy bản ghi hoặc bị rò rỉ `totalElements` từ đơn của `staff2`/`owner` trong mọi tổ hợp mặc định, lọc, tìm mã đơn, tìm username và chuyển trang.
    - Đơn của `staff2` dù có cùng `customerName`/`customerPhone` với đơn của `staff1` vẫn bị ẩn hoàn toàn khỏi kết quả của `staff1`.
  - **Verification:** `.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify "-Dit.test=OrderListIntegrationTest"`
  - **Dependencies:** T3
  - **Files likely touched:** `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java`
  - **Estimated scope:** S

### Checkpoint 2 — Sau Phase 2
- [ ] Toàn bộ kịch bản `TC-ORD-01` và `TC-ORD-02` pass qua Failsafe, không có rò rỉ phân quyền `A-07`.

---

### Phase 3 — Tìm kiếm, lọc, biên lỗi, phân trang (`TC-ORD-08`) & Xác minh DoD + Commit

- **T5: Cài đặt kịch bản `TC-ORD-08` và phân trang thực tế `> 20` đơn (`AC-2`, `AC-3`)**
  - **Mô tả:** Viết các test tích hợp bao phủ trọn vẹn `TC-ORD-08` và `AC-3`:
    1. Lọc kết hợp `GET /orders?status=CANCELED&keyword=<GUID_prefix>` với `staff1`, `manager`, `owner`: trả đúng đơn `CANCELED` khớp tiền tố GUID trong phạm vi vai trò, hiển thị rõ `Đã hủy`, `Thanh toán thất bại` (`PaymentStatus.FAILED`) và `cancelReason`; với `staff1` dùng GUID prefix của đơn `CANCELED` thuộc `staff2` thì trả rỗng.
    2. `MANAGER` (`manager` và `owner`) tìm kiếm theo `creatorUsernameSnapshot` (ví dụ `keyword=staff2` và biến thể chữ hoa `keyword=STAFF2`, kết hợp `status=COMPLETED`/`CANCELED`): trả chính xác đơn của `staff2`, không lẫn đơn của `staff1`/`owner`.
    3. Tham số biên/không hợp lệ: `GET /orders?status=INVALID`, `GET /orders?status=INVALID&keyword=<prefix>`, `GET /orders?page=-1&size=0`, `GET /orders?page=abc&size=xyz` trả `200 OK`, không gây `500`, `status` được chuẩn hóa về `""`.
    4. Danh sách rỗng giữ tiêu chí: `GET /orders?status=CANCELED&keyword=KHONG-TON-TAI-999` trả `200`, `orders.isEmpty() == true`, hiển thị thông báo `Không tìm thấy đơn hàng nào phù hợp với bộ lọc hiện tại.`, giữ nguyên `keyword=KHONG-TON-TAI-999` và `status=CANCELED` trên form.
    5. Phân trang vượt `20` đơn (`AC-3`): tạo `23` đơn của `staff1`, kiểm chứng `GET /orders?page=0&size=20` trả đúng `20` phần tử (`totalElements >= 23`, `totalPages >= 2`) và `GET /orders?page=1&size=20` trả phần còn lại, các link phân trang bảo toàn đúng `status`, `keyword`, `size`.
  - **Acceptance Criteria:**
    - 100% kịch bản con của `TC-ORD-08` và `AC-3` pass trên DB thực.
    - Đơn `CANCELED` hiển thị đầy đủ `Thanh toán thất bại` (`FAILED`) và `cancelReason`.
    - `status=INVALID` và tham số phân trang sai định dạng không bao giờ trả HTTP `500`.
    - Empty state giữ nguyên tiêu chí lọc trên model và HTML.
  - **Verification:** `.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify "-Dit.test=OrderListIntegrationTest"`
  - **Dependencies:** T4
  - **Files likely touched:** `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java`
  - **Estimated scope:** M

- **T6: Xác minh DoD toàn diện, rà soát quy chuẩn & Commit theo quy định**
  - **Mô tả:** Chạy đầy đủ các lệnh xác minh trên JDK 25:
    1. `.\mvnw.cmd test-compile` (biên dịch sạch, 0 lỗi compiler/linter).
    2. `.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify "-Dit.test=OrderListIntegrationTest,OrderDetailIntegrationTest"` (pass 100% `OrderListIntegrationTest` và không regression trên `OrderDetailIntegrationTest`).
    3. `.\mvnw.cmd test` (pass 100% unit/web test suite theo DoD `TASK-71.doc`).
    4. Kiểm tra coding conventions theo `AGENTS.md` (Tab indentation, thứ tự import, không wildcard, không lộ dữ liệu nhạy cảm ra log/HTML).
    5. Kiểm tra nhánh `feat/TASK-68-orders-search-filter-paging`, stage đích danh các file thuộc `TASK-71` (`tasks/TASK-71/plan.md`, `tasks/TASK-71/todo.md`, `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java`), tuyệt đối bỏ qua các file bẩn ngoài phạm vi, và commit đúng Conventional Commits.
  - **Acceptance Criteria:**
    - `.\mvnw.cmd test-compile` pass với exit code `0`.
    - Failsafe pass 100% các kịch bản trong `OrderListIntegrationTest` và `OrderDetailIntegrationTest`.
    - `.\mvnw.cmd test` pass 100%, `0` test thất bại.
    - Lịch sử commit sạch trên nhánh `feat/TASK-68-orders-search-filter-paging`, đúng định dạng `<type>(<scope>): <mô tả> (TASK-71)`.
  - **Verification:** `.\mvnw.cmd test-compile; .\mvnw.cmd test-compile failsafe:integration-test failsafe:verify "-Dit.test=OrderListIntegrationTest,OrderDetailIntegrationTest"; .\mvnw.cmd test; git status --short; git log -n 5 --oneline`
  - **Dependencies:** T5
  - **Files likely touched:** `tasks/TASK-71/plan.md`, `tasks/TASK-71/todo.md`, `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java`
  - **Estimated scope:** S

### Checkpoint 3 — Definition of Done (`TASK-71`)
- [ ] `OrderListIntegrationTest.java` hoàn thiện đầy đủ `TC-ORD-01`, `TC-ORD-02`, `TC-ORD-08`, `AC-3`, `AC-4` và kiểm chứng `open-in-view=false`.
- [ ] Pass 100% khi chạy Failsafe (`OrderListIntegrationTest`, `OrderDetailIntegrationTest`) và `.\mvnw.cmd test`.
- [ ] Biên dịch sạch trên JDK 25 (`.\mvnw.cmd test-compile`), không phát sinh lỗi compiler/linter.
- [ ] Đã commit đúng quy định Conventional Commits trên nhánh `feat/TASK-68-orders-search-filter-paging` (chỉ stage file thuộc `TASK-71`, không tự ý mở PR).

---

## 6. Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Chạy nhầm `.\mvnw.cmd test` mà tưởng `OrderListIntegrationTest` đã chạy (vì `pom.xml` loại trừ `**/*IntegrationTest.java` khỏi Surefire) | High | Bắt buộc chạy Failsafe (`failsafe:integration-test failsafe:verify "-Dit.test=OrderListIntegrationTest"`) để kiểm chứng trực tiếp và chạy thêm `.\mvnw.cmd test` để đáp ứng DoD. |
| Tạo nhiều đơn hàng liên tiếp trong cùng millisecond khiến thứ tự sắp xếp `dateCreated DESC` không xác định | Med | Kiểm chứng thứ tự dựa trên tie-breaker của `OrderQueryService.ORDER_LIST_COMPARATOR` hoặc chênh lệch `dateCreated`/`completedAt`, tránh assertion giòn vào timestamp trùng nhau. |
| Dữ liệu test không được xóa sạch do không dùng `@Transactional` rollback, gây nhiễu cho test sau | High | Ghi nhận mọi `BonsaiOrder`, `UniqueInventoryItem`, `BonsaiProduct` ngay sau khi tạo và xóa trong `@AfterEach` theo đúng thứ tự khóa ngoại. |
| Dữ liệu đơn hàng seed sẵn (nếu có trong H2) làm lệch `totalElements` khi kiểm tra không lọc | Med | Khẳng định theo tập `orderId`/`orderCode` đã tạo hoặc kiểm tra chênh lệch so với baseline trước test; riêng `TC-ORD-02` tìm mã đơn `staff2` luôn kỳ vọng `totalElements == 0`. |
| Commit nhầm 5 file đang bẩn trong working tree (`.gitattributes`, `README.md`, `docs/index/*`) | High | Tuyệt đối không dùng `git add .` / `git add -A`; chỉ stage đích danh file thuộc `TASK-71` và rà soát `git diff --cached --stat` trước khi commit. |

---

## 7. Open Questions

- Không có câu hỏi mở chặn triển khai; toàn bộ hợp đồng route, service, phân quyền `A-07` và dữ liệu mẫu đã được chốt từ `TASK-69`, `TASK-70`, `TASK-72` và `T03 §7`.
