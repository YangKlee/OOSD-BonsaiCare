# Plan: TASK-76 (`T8.1`) — Tổng hợp Nghiệm thu Chất lượng Cuối cùng & Hoàn thiện Báo cáo Kiểm thử `D04`

> **Jira Issue:** `TASK-76` (`T8.1`) — *Tổng hợp nghiệm thu chất lượng cuối cùng cho toàn bộ 73 kịch bản `TC-*` (`D18`) và hoàn thiện báo cáo kiểm thử `D04`*  
> **Epic:** `TASK-75` — `[EPIC-08] Kiểm thử Tổng thể, Đáp ứng Phi chức năng (NFR) & Hoàn thiện Bàn giao (D04–D07)`  
> **Branch:** `review/TASK-76-d04-test-acceptance-report` (base từ `develop` @ `baa3a5e`)  
> **Ngày thực hiện:** `28/12/2026` (`UTC+7`, `Asia/Ho_Chi_Minh`)  
> **Nguồn chuẩn:**
> - `docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md` (§3, §6.2)
> - `docs/requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md` (§7 `TC-NFR-07`)
> - `docs/requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md` (§6 `TC-PRD-01..12`)
> - `docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md` (§7 `TC-INV`, `TC-SAL`, `TC-VCH`, `TC-PAY`)
> - `docs/project/do_an_quan_ly_ban_hang_salespoint.md` (§10.2, §10.3, §11 `D04`)
> - Các đầu vào: `US-15` (PR #24), `US-16` (PR #27), `US-17` (PR #28), `T8.2` / `TASK-77` (PR #29) và toàn bộ 13 Story nghiệp vụ còn hiệu lực (`US-02` đã hủy theo `D18`).

---

## 1. Mục tiêu & Phạm vi

Tinh gọn phạm vi `T8.1` thành đầu mối tổng hợp nghiệm thu chất lượng cuối cùng:
1. Kiểm chứng kết quả chạy tự động thực tế trên toàn hệ thống (`.\mvnw.cmd -B verify` — Surefire + Failsafe + JaCoCo `0.8.14`).
2. Tổng hợp kết quả `US-15`, `US-16`, `US-17`, `T8.2` (`TASK-77`), toàn bộ 13 Story nghiệp vụ còn hiệu lực (`US-02` đã hủy theo `D18`) và các Subtask Unit Test tương ứng.
3. Lập báo cáo nghiệm thu kiểm thử chính thức **`D04`** tại `docs/reports/D04_bao_cao_nghiem_thu_kiem_thu.md`:
   - Số ca Unit/Web Test (Surefire), Integration Test (Failsafe), tổng số ca PASS.
   - Độ phủ JaCoCo tầng `service/` (`>= 75%`) và toàn dự án theo từng package & từng lớp service.
   - Ma trận nghiệm thu chi tiết đủ `73` mã `TC-*` (trạng thái `Đạt` / `Đạt (Ngoại lệ được chấp nhận)`).
   - Xác nhận **`0` lỗi Blocker / High** tồn đọng; ghi nhận minh bạch các ngoại lệ môi trường và quan sát mức Medium/Low.
4. Đồng bộ tài liệu liên kết (`docs/TEST_TRACEABILITY_73_TC.md`, `docs/README.md`, `README.md §7.5 & §8`) và khắc phục lỗi chỉ mục `docs/index` (`node docs/index/docs-index.mjs build; check`).
5. Chuẩn bị đầy đủ đầu vào `D04` sẵn sàng cho `T8.2` (`TASK-77`, đã hợp nhất) và `T8.3` (`TASK-78`, đóng gói & xuất PDF bàn giao).

---

## 2. Phân rã Các bước Thực thi

1. **Bước 1:** Tạo nhánh `review/TASK-76-d04-test-acceptance-report` từ `develop` (`baa3a5e`); giữ nguyên `.gitattributes` ngoài phạm vi.
2. **Bước 2:** Lập hồ sơ theo dõi `tasks/TASK-76/plan.md` và `tasks/TASK-76/todo.md`.
3. **Bước 3:** Soạn thảo `docs/reports/D04_bao_cao_nghiem_thu_kiem_thu.md` với số liệu thực tế mới nhất từ `target/surefire-reports/`, `target/failsafe-reports/` và `target/site/jacoco/jacoco.csv`.
4. **Bước 4:** Cập nhật `docs/TEST_TRACEABILITY_73_TC.md`, `docs/README.md`, `README.md`, đăng ký `D04` & `TEST_TRACEABILITY_73_TC.md` trong `docs/index/docs-index.mjs`, chạy `build` và `check`.
5. **Bước 5:** Chạy xác minh đầy đủ `node docs/index/docs-index.mjs check`, `node docs/index/docs-index.mjs lookup "D04"` và `.\mvnw.cmd -B verify`; kiểm tra không thiếu/trùng `73` mã `TC-*` và tuân thủ Redaction (`NFR-02`).
6. **Bước 6:** Cập nhật `tasks/TASK-76/todo.md`, stage đích danh các tệp thuộc `TASK-76` (bỏ qua `.gitattributes`) và commit theo Conventional Commits trên nhánh review.
