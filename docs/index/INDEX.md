<!-- Tự sinh bởi docs/index/docs-index.mjs — không sửa tay. Chạy `node docs/index/docs-index.mjs build` sau khi cập nhật tài liệu. -->
# Mục lục trung tâm tài liệu `OOSD-BonsaiCare` (`INDEX.md`)

Kho tài liệu gốc: **19 tệp** (997.9 KB, ~319.3k tok) + 14 `.puml` + 31 thư mục UI (109 PNG).
Bộ 5 shard Markdown trong `docs/index/`: **59.3 KB (~19.0k tok)** — chỉ đọc đúng 1 shard hoặc chạy `lookup` rồi `read_file` theo khoảng dòng.

## 1. Quy trình tra cứu 3 bước

1. Chạy `node docs/index/docs-index.mjs lookup "<mã|từ khóa>"` **hoặc** mở đúng 1 shard bên dưới.
2. Lấy tọa độ `file:Lstart-Lend` rồi gọi `read_file` với `StartLine` / `EndLine`.
3. Chỉ mở `T00`–`T07` khi cần luồng phụ, ngoại lệ, mã PlantUML hoặc `TC-*` chi tiết.

## 2. Nguồn chuẩn (Source of Truth) & Tệp không đọc thô

| Ưu tiên | Nguồn | Vai trò |
| :-: | :--- | :--- |
| 1 | `docs/SDD_BonsaiCare.md` | Thiết kế mục tiêu `D03` (kiến trúc, 13 bảng, Patterns, HTTP MVC, `GAP-01..09`, `ADR-01..09`) |
| 2 | `database.sql` | DDL SQL chuẩn cho 13 bảng dữ liệu |
| 3 | `docs/SRS_BonsaiCare.md` | Đặc tả yêu cầu & nghiệm thu `D01` (`FR`, `EX`, `BR`, `NFR`, `UC`) |
| 4 | `docs/reports/T08_*.md` | Quyết định `D1`–`D17`, truy vết end-to-end, 15 câu bảo vệ, script xuất UML |
| 5 | `T01`–`T03` / `T04`–`T07` | Chi tiết quy tắc `BR-PRD`/`EX04`/`EX05`/`PAY`, ca `TC-*`, PlantUML |
| — | **Không đọc thô** | `docs/archive/*.docx`, `docs/design/desktop.js`, `docs/design/anh.html`, `docs/index/index.json` |

## 3. Định tuyến nhanh theo 09 cụm công việc

| Cụm / Phân hệ | Cài đặt nhanh (`SDD` / `DDL`) | Nghiệp vụ & Chi tiết (`SRS` / `T0x`) |
| :--- | :--- | :--- |
| **1. Accounts, Auth & Phân quyền** | [SDD §5.1:L696-707](../../docs/SDD_BonsaiCare.md#L696) · [SDD §6.1:L815-825](../../docs/SDD_BonsaiCare.md#L815) | [SRS §3.1:L110-122](../../docs/SRS_BonsaiCare.md#L110) · [T03 §4.1:L222-259](../../docs/requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md#L222) · [T06 §3:L200-457](../../docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#L200) |
| **2. Product Catalog & `EX-04`** | [SDD §5.1:L708-722](../../docs/SDD_BonsaiCare.md#L708) | [SRS §3.2:L123-139](../../docs/SRS_BonsaiCare.md#L123) · [T01 §4:L173-231](../../docs/requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md#L173) · [T04 §6:L790-826](../../docs/uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#L790) |
| **3. Inventory & `StockReceipt`** | [SDD §5.1:L723-731](../../docs/SDD_BonsaiCare.md#L723) · [SDD §3.2:L330-345](../../docs/SDD_BonsaiCare.md#L330) | [T02 §3.2:L174-194](../../docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md#L174) · [T02 §6.2:L521-578](../../docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md#L521) |
| **4. Voucher & Decorator `EX-05`** | [SDD §5.1:L745-756](../../docs/SDD_BonsaiCare.md#L745) · [SDD §4.2.1:L503-530](../../docs/SDD_BonsaiCare.md#L503) | [T02 §4.2:L343-355](../../docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md#L343) · [T05 §5:L447-490](../../docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#L447) |
| **5. Cart & Checkout** | [SDD §5.1:L732-744](../../docs/SDD_BonsaiCare.md#L732) · [SDD §3.3:L448-465](../../docs/SDD_BonsaiCare.md#L448) | [T02 §5.1:L409-422](../../docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md#L409) · [T05 §3:L96-292](../../docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#L96) |
| **6. Simulated Payments (`D15`/`D17`)** | [SDD §4.2.4:L548-580](../../docs/SDD_BonsaiCare.md#L548) | [T02 §4.5:L394-406](../../docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md#L394) · [T05 §6.1:L668-691](../../docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#L668) |
| **7. Order History (`FR-12`/`A-07`)** | [SDD §5.1:L757-763](../../docs/SDD_BonsaiCare.md#L757) · [SDD §4.4:L660-689](../../docs/SDD_BonsaiCare.md#L660) | [T03 §3.3:L172-219](../../docs/requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md#L172) · [T06 §4:L458-566](../../docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#L458) |
| **8. Kiến trúc, DB, Error & UI** | [SDD §2.4:L168-222](../../docs/SDD_BonsaiCare.md#L168) · [DDL:L1-331](../../database.sql#L1) · [SDD §5.2:L774-812](../../docs/SDD_BonsaiCare.md#L774) · [SDD §6.3:L833-865](../../docs/SDD_BonsaiCare.md#L833) | [T06 §6:L577-642](../../docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#L577) · [T07 §5:L1092-1148](../../docs/uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#L1092) |
| **9. `D1–D17`, `TC-*`, Bảo vệ & UML** | [SDD §7.1:L870-897](../../docs/SDD_BonsaiCare.md#L870) · [SDD §7.2:L898-912](../../docs/SDD_BonsaiCare.md#L898) | [T08 §2.3:L54-110](../../docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md#L54) · [T08 §3:L117-144](../../docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md#L117) · [T08 export:L170-229](../../docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md#L170) · [T08 §5:L230-251](../../docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md#L230) |

## 4. Danh mục các shard trong `docs/index/`

| Tệp | Dòng | Kích thước | ~Token | Dùng khi |
| :--- | :-: | :-: | :-: | :--- |
| [INDEX.md](INDEX.md) | 58 | 6.6 KB | ~2.1k | Định tuyến trung tâm theo phân hệ & lệnh CLI |
| [ids.md](ids.md) | 192 | 13.1 KB | ~4.2k | Sổ cái mã `ACT`, `A`, `FR`, `EX`, `UC`, `BR`, `NFR`, `D`, `ADR`, `GAP`, `TC`, `Q` |
| [code-map.md](code-map.md) | 127 | 12.7 KB | ~4.0k | 13 bảng SQL, 06 Controller/route, Patterns, 30 UML, 31 thư mục UI |
| [toc-core.md](toc-core.md) | 132 | 8.6 KB | ~2.8k | Mục lục `H2`–`H3` cho `SDD`, `SRS`, `database.sql`, `T08`, `README` |
| [toc-detail.md](toc-detail.md) | 296 | 18.4 KB | ~5.9k | Mục lục `H2`–`H3` cho `T00`–`T07`, `project/*`, `README` con |

## 5. Lệnh CLI (`node docs/index/docs-index.mjs`)

```powershell
node docs/index/docs-index.mjs lookup "PAY-BR03"
node docs/index/docs-index.mjs lookup "POST /sales/checkout"
node docs/index/docs-index.mjs lookup "STOCK_RECEIPT"
node docs/index/docs-index.mjs lookup "ton kho" --max 10
node docs/index/docs-index.mjs build   # tái sinh toàn bộ chỉ mục sau khi sửa tài liệu
node docs/index/docs-index.mjs check   # kiểm tra không sót tệp, sai dòng, hoặc lệch chỉ mục
node docs/index/docs-index.mjs stats   # thống kê dung lượng & ước lượng token
```
