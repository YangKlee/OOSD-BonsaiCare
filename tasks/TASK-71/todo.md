# Todo: TASK-71 — Kiểm thử tích hợp danh sách đơn hàng, tìm kiếm, lọc và cô lập A-07 (`TC-ORD-01`, `TC-ORD-02`, `TC-ORD-08`)

> **Parent User Story:** `TASK-68` (`US-13`)
> **Sub-task:** `TASK-71` (1 SP | High | Labels: `security, testing`)
> **Plan:** `tasks/TASK-71/plan.md`
> **Branch bắt buộc:** `feat/TASK-68-orders-search-filter-paging` (KHÔNG tạo nhánh mới, KHÔNG mở PR trừ khi được yêu cầu)
> **Quy ước Commit bắt buộc:** Conventional Commits `<type>(<scope>): <mô tả ngắn gọn> (TASK-71)` — stage đích danh từng file, TUYỆT ĐỐI KHÔNG dùng `git add .` / `git add -A` (tránh commit nhầm `.gitattributes`, `README.md`, `docs/index/*`).

---

## Phase 1 — Chuẩn bị & Khung kiểm thử tích hợp

- [x] **T1: Xác minh nhánh Git, working tree và baseline build/test** `[scope: S]` `[deps: none]`
  - Kiểm tra đang đứng đúng nhánh `feat/TASK-68-orders-search-filter-paging` và ghi nhận danh sách file bẩn ngoài phạm vi `TASK-71`.
  - Chạy `.\mvnw.cmd test-compile` xác nhận baseline sạch trên JDK 25.
  - **Acceptance Criteria:**
    - `git branch --show-current` trả về `feat/TASK-68-orders-search-filter-paging`.
    - `.\mvnw.cmd test-compile` pass với exit code `0`.
  - **Verification:** `git branch --show-current; git status --short; .\mvnw.cmd test-compile`
  - **Files:** None

- [x] **T2: Khởi tạo khung `OrderListIntegrationTest.java`, helpers và test xác thực (`AC-4`)** `[scope: S]` `[deps: T1]`
  - Tạo `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java` với `@SpringBootTest` + `@AutoConfigureMockMvc`, cố ý không gắn `@Transactional` để kiểm chứng `spring.jpa.open-in-view=false`.
  - Không dùng `@MockitoBean`; sử dụng `OrderManagement<BonsaiOrder>`, `UserAccountManagement`, `BonsaiCatalog`, `UniqueInventory` thật với H2.
  - Viết helper `findSeededUser`, `createProductWithStock`, `createCompletedOrder`, `createCanceledOrder`, `extractOrdersPage`, `unescapedBody`, và `@AfterEach tearDown()` dọn sạch entity theo thứ tự khóa ngoại.
  - Viết test `AC-4` (chưa đăng nhập gọi `GET /orders` → `302 /login`) và test `403 Forbidden` cho user không có role nội bộ / role `CUSTOMER`.
  - **Acceptance Criteria:**
    - Tuân thủ Tab indentation, import order `java.*` → `javax.*` → `org.*` → `com.oosd.bonsaicare.*` → `jakarta.*`, không wildcard `*`.
    - `@AfterEach` dọn sạch 100% dữ liệu tạo ra trong test.
    - Nhóm test xác thực/RBAC cơ bản pass qua Failsafe.
  - **Verification:** `.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify "-Dit.test=OrderListIntegrationTest"`
  - **Files:** `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java`

### Checkpoint 1 — Sau Phase 1
- [x] Khung `OrderListIntegrationTest` biên dịch sạch và pass nhóm test xác thực/RBAC qua Failsafe.

---

## Phase 2 — Kịch bản phân quyền & cô lập `A-07` (`TC-ORD-01`, `TC-ORD-02`)

- [ ] **T3: Cài đặt kịch bản `TC-ORD-01` (`MANAGER` và `MANAGER+STAFF` xem đủ toàn bộ đơn)** `[scope: S]` `[deps: T2]`
  - Tạo đơn thực trong DB cho `staff1`, `staff2` và `owner` (đủ `COMPLETED` và `CANCELED`, đa dạng phương thức thanh toán).
  - Kiểm chứng `manager` (`MANAGER`) gọi `GET /orders`: HTTP `200`, view `order/list`, `isManagerView == true`, thấy đủ đơn của `staff1`, `staff2`, `owner`, có cột `Người lập` và sắp xếp mới nhất trước.
  - Kiểm chứng `owner` (`MANAGER + STAFF`) gọi `GET /orders`: HTTP `200`, `isManagerView == true`, cũng thấy đầy đủ đơn của `staff1`, `staff2`, `owner` ở chế độ chỉ đọc.
  - **Acceptance Criteria:**
    - Cả `manager` và `owner` đều nhận đủ toàn bộ đơn của `staff1`, `staff2`, `owner` trong model `orders` và HTML.
    - Hiển thị cột `Người lập` và tiêu đề `Đơn hàng toàn cửa hàng`.
  - **Verification:** `.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify "-Dit.test=OrderListIntegrationTest"`
  - **Files:** `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java`

- [ ] **T4: Cài đặt kịch bản `TC-ORD-02` (`STAFF` thuần cô lập dữ liệu `A-07`)** `[scope: S]` `[deps: T3]`
  - Tạo đơn cho `staff1`, `staff2` (có trùng tên/SĐT khách vãng lai để chứng minh phạm vi xem dựa trên `userAccountIdentifier`) và `owner`.
  - Kiểm chứng `staff1` (`STAFF` thuần) mở `GET /orders`: `isManagerView == false`, không render cột `Người lập`, chỉ thấy đơn của `staff1`, `totalElements` chỉ đếm đơn của `staff1`.
  - Kiểm chứng `staff1` tìm bằng `keyword=<orderCode hoặc GUID prefix của staff2>`: trả rỗng (`totalElements == 0`), không rò rỉ bản ghi hay tổng số đếm, giữ nguyên `keyword`.
  - Kiểm chứng `staff1` tìm bằng `keyword=staff2` (username người khác): không trả về đơn của `staff2`.
  - Kiểm chứng `staff1` lọc theo `status` và chuyển trang (`page=0&size=2`, `page=1&size=2`): toàn bộ kết quả và `totalElements` cô lập tuyệt đối cho `staff1`.
  - **Acceptance Criteria:**
    - 0 bản ghi và 0 tổng số đếm của `staff2`/`owner` bị rò rỉ sang `staff1` trong mọi tổ hợp mặc định, tìm kiếm, lọc và phân trang.
    - Tên/SĐT khách vãng lai trùng nhau không làm rò rỉ đơn của `staff2` sang `staff1`.
  - **Verification:** `.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify "-Dit.test=OrderListIntegrationTest"`
  - **Files:** `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java`

### Checkpoint 2 — Sau Phase 2
- [ ] Pass 100% kịch bản `TC-ORD-01` và `TC-ORD-02` qua Failsafe.

---

## Phase 3 — Tìm kiếm, lọc, biên lỗi, phân trang (`TC-ORD-08`) & Xác minh DoD + Commit

- [ ] **T5: Cài đặt kịch bản `TC-ORD-08` và phân trang thực tế `> 20` đơn (`AC-2`, `AC-3`)** `[scope: M]` `[deps: T4]`
  - Kiểm chứng lọc kết hợp `GET /orders?status=CANCELED&keyword=<GUID_prefix>` với `staff1`, `manager`, `owner`: trả đúng đơn `CANCELED` trong phạm vi vai trò, hiển thị rõ `Đã hủy`, `Thanh toán thất bại` (`PaymentStatus.FAILED`) và `cancelReason`; `staff1` dùng GUID prefix đơn `CANCELED` của `staff2` trả rỗng.
  - Kiểm chứng `MANAGER` (`manager` và `owner`) tìm theo `creatorUsernameSnapshot` (gồm cả case-insensitive như `STAFF2`).
  - Kiểm chứng tham số sai: `status=INVALID`, `page=-1`, `size=0`, `page=abc` đều trả `200 OK`, không gây `500`, chuẩn hóa `status` về `""`.
  - Kiểm chứng danh sách rỗng khi lọc không khớp: hiển thị `Không tìm thấy đơn hàng nào phù hợp với bộ lọc hiện tại.` và giữ nguyên `status`, `keyword` trên form.
  - Kiểm chứng phân trang vượt `20` đơn (`23` đơn của `staff1`): `page=0&size=20` trả 20 đơn, `page=1&size=20` trả phần còn lại, link phân trang bảo toàn tiêu chí lọc.
  - **Acceptance Criteria:**
    - Pass 100% tất cả kịch bản con của `TC-ORD-08` và `AC-3` trên DB thực.
    - Không phát sinh `500` với mọi tham số lọc/phân trang không hợp lệ.
  - **Verification:** `.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify "-Dit.test=OrderListIntegrationTest"`
  - **Files:** `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java`

- [ ] **T6: Xác minh DoD toàn diện, rà soát quy chuẩn và Commit đúng quy định** `[scope: S]` `[deps: T5]`
  - Chạy biên dịch sạch JDK 25: `.\mvnw.cmd test-compile`.
  - Chạy Failsafe cho `OrderListIntegrationTest` và regression `OrderDetailIntegrationTest`.
  - Chạy toàn bộ Surefire suite theo DoD `TASK-71.doc`: `.\mvnw.cmd test`.
  - Kiểm tra nhánh `feat/TASK-68-orders-search-filter-paging`, stage đích danh các file thuộc `TASK-71` (loại trừ `.gitattributes`, `README.md`, `docs/index/*`) và commit theo Conventional Commits `<type>(<scope>): <mô tả> (TASK-71)`.
  - **Acceptance Criteria:**
    - `.\mvnw.cmd test-compile` pass, 0 lỗi compiler/linter.
    - Failsafe pass 100% `OrderListIntegrationTest` và `OrderDetailIntegrationTest`.
    - `.\mvnw.cmd test` pass 100%.
    - Commit lịch sử sạch trên đúng nhánh `feat/TASK-68-orders-search-filter-paging`, không commit nhầm file bẩn, không tự động tạo PR.
  - **Verification:** `.\mvnw.cmd test-compile; .\mvnw.cmd test-compile failsafe:integration-test failsafe:verify "-Dit.test=OrderListIntegrationTest,OrderDetailIntegrationTest"; .\mvnw.cmd test; git status --short; git log -n 5 --oneline`
  - **Files:** `tasks/TASK-71/plan.md`, `tasks/TASK-71/todo.md`, `src/test/java/com/oosd/bonsaicare/controller/OrderListIntegrationTest.java`

### Checkpoint 3 — Definition of Done (`TASK-71`)
- [ ] Code hoàn thiện, đã commit đúng quy định trên nhánh `feat/TASK-68-orders-search-filter-paging` (không tạo nhánh mới, không tự ý mở PR).
- [ ] Pass 100% các kịch bản khi chạy Failsafe (`OrderListIntegrationTest`, `OrderDetailIntegrationTest`) và `.\mvnw.cmd test`.
- [ ] Biên dịch sạch trên JDK 25 (`.\mvnw.cmd test-compile`), không phát sinh lỗi compiler/linter.
