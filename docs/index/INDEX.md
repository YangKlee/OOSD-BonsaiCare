<!-- Tự sinh bởi docs/index/docs-index.mjs — không sửa tay. Chạy `node docs/index/docs-index.mjs build` sau khi cập nhật tài liệu. -->
# Mục lục trung tâm tài liệu `OOSD-BonsaiCare` (`INDEX.md`)

Kho tài liệu gốc: **19 tệp** (906.6 KB, ~290.1k tok) + 14 `.puml` + 31 thư mục UI (109 PNG).
Bộ 5 shard Markdown trong `docs/index/`: **58.5 KB (~18.7k tok)** — chỉ đọc đúng 1 shard hoặc chạy `lookup` rồi `read_file` theo khoảng dòng.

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
| 4 | `docs/reports/T08_*.md` | Quyết định `D1`–`D18`, truy vết end-to-end, 15 câu bảo vệ, script xuất UML |
| 5 | `T01`–`T03` / `T04`–`T07` | Chi tiết quy tắc `BR-PRD`/`EX04`/`EX05`/`PAY`, ca `TC-*`, PlantUML |
| — | **Không đọc thô** | `docs/archive/*.docx`, `docs/design/desktop.js`, `docs/design/anh.html`, `docs/index/index.json` |

## 3. Định tuyến nhanh theo 09 cụm công việc

| Cụm / Phân hệ | Cài đặt nhanh (`SDD` / `DDL`) | Nghiệp vụ & Chi tiết (`SRS` / `T0x`) |
| :--- | :--- | :--- |
| **1. Accounts, Auth & Phân quyền** | [SDD §5.1:L686-695](../../docs/SDD_BonsaiCare.md#L686) · [SDD §6.1:L805-815](../../docs/SDD_BonsaiCare.md#L805) | [SRS §3.1:L108-118](../../docs/SRS_BonsaiCare.md#L108) · [T03 §4.1:L213-249](../../docs/requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md#L213) · [T06 §3:L197-356](../../docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#L197) |
| **2. Product Catalog & `EX-04`** | [SDD §5.1:L696-710](../../docs/SDD_BonsaiCare.md#L696) | [SRS §3.2:L119-135](../../docs/SRS_BonsaiCare.md#L119) · [T01 §4:L173-231](../../docs/requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md#L173) · [T04 §6:L774-810](../../docs/uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md#L774) |
| **3. Inventory & `StockReceipt`** | [SDD §5.1:L711-719](../../docs/SDD_BonsaiCare.md#L711) · [SDD §3.2:L329-344](../../docs/SDD_BonsaiCare.md#L329) | [T02 §3.2:L175-195](../../docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md#L175) · [T02 §6.2:L516-573](../../docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md#L516) |
| **4. Voucher & Decorator `EX-05`** | [SDD §5.1:L733-744](../../docs/SDD_BonsaiCare.md#L733) · [SDD §4.2.1:L503-530](../../docs/SDD_BonsaiCare.md#L503) | [T02 §4.2:L340-352](../../docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md#L340) · [T05 §5:L447-490](../../docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#L447) |
| **5. Cart & Checkout** | [SDD §5.1:L720-732](../../docs/SDD_BonsaiCare.md#L720) · [SDD §3.3:L448-465](../../docs/SDD_BonsaiCare.md#L448) | [T02 §5.1:L406-419](../../docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md#L406) · [T05 §3:L96-292](../../docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#L96) |
| **6. Simulated Payments (`D18`)** | [SDD §4.2.4:L548-578](../../docs/SDD_BonsaiCare.md#L548) | [T02 §4.5:L391-403](../../docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md#L391) · [T05 §6.1:L644-665](../../docs/uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md#L644) |
| **7. Order History (`FR-12`/`A-07`)** | [SDD §5.1:L745-751](../../docs/SDD_BonsaiCare.md#L745) · [SDD §4.4:L650-679](../../docs/SDD_BonsaiCare.md#L650) | [T03 §3.3:L161-208](../../docs/requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md#L161) · [T06 §4:L357-465](../../docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#L357) |
| **8. Kiến trúc, DB, Error & UI** | [SDD §2.4:L167-221](../../docs/SDD_BonsaiCare.md#L167) · [DDL:L1-329](../../database.sql#L1) · [SDD §5.2:L763-802](../../docs/SDD_BonsaiCare.md#L763) · [SDD §6.3:L823-853](../../docs/SDD_BonsaiCare.md#L823) | [T06 §6:L476-541](../../docs/uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md#L476) · [T07 §5:L1037-1091](../../docs/uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md#L1037) |
| **9. `D1–D18`, `TC-*`, Bảo vệ & UML** | [SDD §7.1:L858-885](../../docs/SDD_BonsaiCare.md#L858) · [SDD §7.2:L886-900](../../docs/SDD_BonsaiCare.md#L886) | [T08 §2.3:L54-120](../../docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md#L54) · [T08 §3:L127-152](../../docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md#L127) · [T08 export:L177-236](../../docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md#L177) · [T08 §5:L237-258](../../docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md#L237) |

## 4. Danh mục các shard trong `docs/index/`

| Tệp | Dòng | Kích thước | ~Token | Dùng khi |
| :--- | :-: | :-: | :-: | :--- |
| [INDEX.md](INDEX.md) | 58 | 6.6 KB | ~2.1k | Định tuyến trung tâm theo phân hệ & lệnh CLI |
| [ids.md](ids.md) | 188 | 12.8 KB | ~4.1k | Sổ cái mã `ACT`, `A`, `FR`, `EX`, `UC`, `BR`, `NFR`, `D`, `ADR`, `GAP`, `TC`, `Q` |
| [code-map.md](code-map.md) | 126 | 12.4 KB | ~4.0k | 13 bảng SQL, 06 Controller/route, Patterns, 29 UML, 31 thư mục UI |
| [toc-core.md](toc-core.md) | 131 | 8.5 KB | ~2.7k | Mục lục `H2`–`H3` cho `SDD`, `SRS`, `database.sql`, `T08`, `README` |
| [toc-detail.md](toc-detail.md) | 294 | 18.3 KB | ~5.8k | Mục lục `H2`–`H3` cho `T00`–`T07`, `project/*`, `README` con |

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
