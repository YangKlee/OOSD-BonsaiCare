# AGENTS.md — Tra cứu tài liệu tiết kiệm token (`OOSD-BonsaiCare`)

Kho gốc: **19 tệp (~907 KB, ~290k token)** + 14 `.puml` + 109 PNG. **Không đọc nguyên tệp lớn.**

## 1. Quy trình tra cứu 3 bước

1. Chạy `node docs/index/docs-index.mjs lookup "<mã|từ khóa>"` (hỗ trợ `FR`/`EX`/`UC`/`BR`/`PAY-BR`/`NFR`/`D1..D18`/`ADR`/`GAP`/`TC`/`Q`, tuyến HTTP, bảng SQL, lớp UML, frame UI, tiếng Việt không dấu) hoặc mở đúng 1 shard trong `docs/index/`: `INDEX.md` · `ids.md` · `code-map.md` · `toc-core.md` · `toc-detail.md`.
2. Dùng `read_file` với đúng `StartLine`–`EndLine` nhận được.
3. Chỉ mở `T00`–`T07` khi cần luồng phụ, ngoại lệ, PlantUML hoặc từng `TC-*`.

**Cấm đọc thô:** `docs/archive/*.docx`, `docs/design/desktop.js`, `docs/design/anh.html`, `docs/index/index.json` (chỉ dùng cho CLI).

## 2. Nguồn chuẩn (Source of Truth)

1. `docs/SDD_BonsaiCare.md` — thiết kế mục tiêu `D03` (ưu tiên cao nhất khi cài đặt).
2. `database.sql` — DDL SQL 13 bảng.
3. `docs/SRS_BonsaiCare.md` — đặc tả yêu cầu & nghiệm thu `D01`.
4. `docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md` — `D1`–`D18`, truy vết, `Q1`–`Q15`, script xuất UML.
5. `T01`–`T03` (`BR-PRD`/`EX04`/`EX05`/`PAY`, `TC-*`) · `T04`–`T07` (PlantUML).
6. `T00` (bối cảnh v2.5), `docs/project/*` (đề bài & kế hoạch).

## 3. 5 bất biến kỹ thuật

- **Stack:** Java 25 · Spring Boot 4.2.0 · Salespoint 11.0.0 · Thymeleaf + Bootstrap 5 · H2 file / MySQL 8+.
- **Thời gian & JPA:** `UTC+7` (`Asia/Ho_Chi_Minh`) · `open-in-view: false` · VND số nguyên.
- **Phân quyền & kênh (`D1`, `D18`, `A-07`):** Chỉ 2 vai trò nội bộ (`MANAGER`, `STAFF`; không mở tự đăng ký công khai). `STAFF` (gồm `MANAGER + STAFF`) bán quầy 3 PT (`CASH`, `CREDIT_CARD`, `BANK_TRANSFER_QR`), tùy chọn ghi `customerName`/`customerPhone` khách vãng lai trên đơn; `MANAGER` thuần bị `403` tại `/cart/**` & `/sales/checkout`; `STAFF` thuần chỉ xem đơn mình lập.
- **Tồn kho & SP:** Xóa mềm `INACTIVE`; `FERTILIZER` bắt buộc HSD, `SOIL` tùy chọn, dụng cụ `null`; `PESSIMISTIC_WRITE` + single transaction (`D9`).
- **Bảo mật:** `CREDIT_CARD` chỉ lưu 4 số cuối, cấm CVV; không đưa mật khẩu thật vào Git.

## 4. Đồng bộ mục lục

Sau khi sửa `docs/`, `database.sql` hoặc `README.md`, chạy:

```powershell
node docs/index/docs-index.mjs build; node docs/index/docs-index.mjs check
```

*(Dùng `node` + PowerShell 5.1; không dùng `python` hay `&&`/`||`.)*
