# Todo: TASK-76 (`T8.1`) — Tổng hợp Nghiệm thu Chất lượng & Báo cáo Kiểm thử `D04`

## Bước 1 — Nhánh làm việc
- [x] Xác minh `develop` đồng bộ `origin/develop` (`baa3a5e`)
- [x] Tạo nhánh `review/TASK-76-d04-test-acceptance-report` từ `develop`
- [x] Giữ nguyên `.gitattributes` ngoài phạm vi, không stage/revert

## Bước 2 — Hồ sơ tác vụ
- [x] Tạo `tasks/TASK-76/plan.md` và `tasks/TASK-76/todo.md`

## Bước 3 — Báo cáo Nghiệm thu Kiểm thử `D04`
- [x] Soạn thảo `docs/reports/D04_bao_cao_nghiem_thu_kiem_thu.md` (Executive Summary, Story/Task mapping, JaCoCo 10 package & 32 lớp `service*`, ma trận chi tiết đủ 73 `TC-*`, lỗi tồn đọng/ngoại lệ, readiness cho `T8.2` & `T8.3`)
- [x] Rà soát khớp chính xác `427` Surefire + `148` Failsafe = `575` ca, JaCoCo `service/` = `86.90%`, đủ `73` mã `TC-*` không trùng/thiếu, tuân thủ Redaction (`NFR-02`)

## Bước 4 — Đồng bộ tài liệu & chỉ mục `docs/index`
- [x] Cập nhật `docs/TEST_TRACEABILITY_73_TC.md`
- [x] Cập nhật `docs/README.md`
- [x] Cập nhật `README.md` (§7.5 CI và §8 tài liệu D04/traceability)
- [x] Đăng ký `D04` và `TEST_TRACEABILITY_73_TC.md` vào `docs/index/docs-index.mjs` và chạy `build` + `check`

## Bước 5 — Xác minh cuối
- [x] `node docs/index/docs-index.mjs check` trả `CHECK OK`
- [x] `node docs/index/docs-index.mjs lookup "D04"` trỏ đúng `docs/reports/D04_bao_cao_nghiem_thu_kiem_thu.md`
- [x] `.\mvnw.cmd -B verify` thành công (`427/427` Surefire, `148/148` Failsafe, `jacoco:check` PASS)

## Bước 6 — Commit sạch
- [x] Đánh dấu hoàn tất `tasks/TASK-76/todo.md`
- [x] Stage đích danh các tệp thuộc `TASK-76` (bỏ qua `.gitattributes`) và commit Conventional Commits
