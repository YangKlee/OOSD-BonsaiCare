# Tài liệu dự án OOSD-BonsaiCare

Thư mục `docs/` tập trung toàn bộ hồ sơ yêu cầu, mô hình UML, tài liệu đề bài/kế hoạch và biên bản rà soát của **Đề tài 25 — Quản lý cửa hàng sản phẩm chăm sóc cây cảnh**.

Quay lại [README dự án](../README.md) · Xem nhanh [Đặc tả yêu cầu phần mềm (SRS)](SRS_BonsaiCare.md) · [Tài liệu Thiết kế Phần mềm (SDD)](SDD_BonsaiCare.md) · [Mục lục tra cứu nhanh cho Agent](index/INDEX.md)

## Cấu trúc thư mục

```text
docs/
├── README.md                                  # Mục lục tài liệu (tệp này)
├── SRS_BonsaiCare.md                          # Đặc tả yêu cầu phần mềm (SRS) tổng hợp
├── SDD_BonsaiCare.md                          # Tài liệu thiết kế phần mềm (SDD) tổng hợp
├── design/                                    # Thiết kế UI/UX Figma (.fig) & prototype HTML ngoại tuyến
├── project/                                   # Đề bài gốc & kế hoạch giai đoạn đầu
├── requirements/                              # Phân tích yêu cầu & Use Case (T00–T03)
├── uml/                                       # Tài liệu & sơ đồ UML (T04–T07, entity, architecture/, images/, srs/)
├── reports/                                   # Biên bản rà soát chéo (T08) & báo cáo nghiệm thu kiểm thử (D04)
├── TEST_TRACEABILITY_73_TC.md                 # Bảng truy vết tự động 73 kịch bản TC-*
├── archive/                                   # Bản nháp Word (.docx) cũ của T00
└── index/                                     # Hệ thống mục lục phân mảnh & CLI tra cứu tối ưu token cho Agent
```

## Mục lục tài liệu theo nhóm

### 1. Tài liệu tổng hợp (`D01` / `D02`)

| Tài liệu | Nội dung |
|---|---|
| [SRS_BonsaiCare.md](SRS_BonsaiCare.md) | Đặc tả yêu cầu phần mềm tổng hợp (`FR-01`–`FR-12`, `EX-04`, `EX-05`, `D18`), ca sử dụng và 15 hình UML (`srs/requirements-class` + 14 hình từ `T04`–`T07`) |
| [SDD_BonsaiCare.md](SDD_BonsaiCare.md) | Tài liệu thiết kế phần mềm tổng hợp (kiến trúc, 13 bảng dữ liệu + `HttpSession`, phân tích 08 nhóm Design Patterns — lý do & lợi ích tại [Mục 4.2](SDD_BonsaiCare.md#42-design-patterns), Slot–Hook–Interface, hợp đồng HTTP MVC, bảo mật, `GAP-01`..`GAP-09`, `ADR-01`..`ADR-09`) |
| [design/README.md](design/README.md) | Thiết kế UI/UX desktop ([BonsaiCare.fig](design/BonsaiCare.fig) và prototype HTML ngoại tuyến [design/index.html](design/index.html), 09 section) |
| [index/INDEX.md](index/INDEX.md) | Hệ thống mục lục phân mảnh & CLI tra cứu tối ưu token cho Agent ([ids.md](index/ids.md), [code-map.md](index/code-map.md), [toc-core.md](index/toc-core.md), [toc-detail.md](index/toc-detail.md), [docs-index.mjs](index/docs-index.mjs)) |

### 2. Đề bài & kế hoạch (`project/`)

| Tài liệu | Nội dung |
|---|---|
| [do_an_quan_ly_ban_hang_salespoint.md](project/do_an_quan_ly_ban_hang_salespoint.md) | Đề bài kết thúc học phần, phạm vi bắt buộc, quy tắc nền tảng, tiêu chí đánh giá và 15 câu hỏi bảo vệ |
| [ke_hoach_giai_doan_dau.md](project/ke_hoach_giai_doan_dau.md) | Phân công nhiệm vụ `T00`–`T08`, sơ đồ phụ thuộc và tiêu chí chấp nhận giai đoạn phân tích – thiết kế |

### 3. Phân tích yêu cầu (`requirements/` — `T00`–`T03`)

| Mã | Tài liệu | Nội dung |
|---|---|---|
| `T00` | [T00_boi_canh_va_pham_vi.md](requirements/T00_boi_canh_va_pham_vi.md) | Bản chuẩn v2.5 về bối cảnh, phạm vi, hai tác nhân nội bộ (`ACT-01`–`ACT-02`), giả định, `EX-04`/`EX-05` và `D18` |
| `T01` | [T01_phan_tich_yeu_cau_va_use_case_san_pham.md](requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md) | Yêu cầu `FR-03`, `FR-04`, `EX-04`, quy tắc `BR-PRD-*`, `EX04-BR*` và đặc tả Use Case sản phẩm |
| `T02` | [T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md](requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md) | Yêu cầu tồn kho, giỏ hàng, bán tại quầy, voucher (`EX-05`) và 03 phương thức thanh toán mô phỏng tại quầy (`PAY-BR*`) |
| `T03` | [T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md](requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md) | Yêu cầu tài khoản, phân quyền (`BR-09`), tra cứu đơn hàng (`FR-12`) và yêu cầu phi chức năng (`NFR-01`–`NFR-07`) |

### 4. Thiết kế & sơ đồ UML (`uml/` — `D02`, `T04`–`T07`)

| Mã | Tài liệu | Nội dung |
|---|---|---|
| — | [uml/README.md](uml/README.md) | Danh mục đầy đủ 15 sơ đồ `T04`–`T07`, sơ đồ thực thể JPA và 08 sơ đồ tóm tắt `srs/` |
| — | [Kiến trúc và thiết kế](uml/architecture/README.md) | ERD, Context Diagram, Class Diagram, Deployment Diagram và Sub-system Diagram kèm mã PlantUML, SVG và PNG |
| `T04` | [T04_use_case_analysis_class_sequence_san_pham_catalog.md](uml/T04_use_case_analysis_class_sequence_san_pham_catalog.md) | Use Case Diagram, Analysis Class Diagram, Sequence sản phẩm và phân định Salespoint `Catalog` |
| `T05` | [T05_state_sequence_ban_hang_decorator_inventory_orders.md](uml/T05_state_sequence_ban_hang_decorator_inventory_orders.md) | State đơn hàng, Sequence bán hàng, Decorator Pattern (`EX-05`), Strategy Pattern (`D18`) và `Inventory`/`Orders` |
| `T06` | [T06_component_sequence_phan_quyen_tra_cuu_salespoint.md](uml/T06_component_sequence_phan_quyen_tra_cuu_salespoint.md) | Component Diagram, Sequence xác thực/phân quyền/tra cứu đơn và tổng hợp 05 nội dung Salespoint |
| `T07` | [T07_design_class_diagram_va_quyet_dinh_thiet_ke.md](uml/T07_design_class_diagram_va_quyet_dinh_thiet_ke.md) | Design Class Diagram tổng thể, Zoom View và giải thích quyết định thiết kế |
| — | [entity_class_diagram.puml](uml/entity_class_diagram.puml) | Mã PlantUML sơ đồ lớp thực thể và quan hệ JPA (xem tại [uml/README.md#entity](uml/README.md#entity)) |
| — | `uml/srs/` | 08 sơ đồ PlantUML tóm tắt độc lập cho SRS (gồm `requirements-class` dùng làm Hình 2; xem danh mục tại [uml/README.md#srs](uml/README.md#srs)) |

### 5. Biên bản rà soát & báo cáo (`reports/`)

| Mã | Tài liệu | Nội dung |
|---|---|---|
| `T08` | [T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md](reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md) | Biên bản review chéo, nhật ký quyết định `D1`–`D18`, ma trận truy vết và bảng trả lời 15 câu hỏi bảo vệ |
| `D04` | [D04_bao_cao_nghiem_thu_kiem_thu.md](reports/D04_bao_cao_nghiem_thu_kiem_thu.md) | Báo cáo nghiệm thu kiểm thử tổng thể (`T8.1` / `TASK-76`): kết quả 575 ca tự động, JaCoCo tầng `service/` `>= 75%` và ma trận 73 kịch bản `TC-*` |
| — | [TEST_TRACEABILITY_73_TC.md](TEST_TRACEABILITY_73_TC.md) | Bảng ánh xạ truy vết tự động 73 mã `TC-*` với lớp kiểm thử (kiểm chứng bởi `TestTraceabilityAuditTest`) |

### 6. Lưu trữ bản nháp cũ (`archive/`)

Các tệp Word dưới đây chỉ được giữ lại để đối chiếu lịch sử soạn thảo của `T00`. Khi phân tích, cài đặt và kiểm thử, luôn dùng bản Markdown chính thức tại [T00_boi_canh_va_pham_vi.md](requirements/T00_boi_canh_va_pham_vi.md) (v2.5).

- [BonsaiCare_Boi-canh-va-pham-vi.docx](archive/BonsaiCare_Boi-canh-va-pham-vi.docx)
- [BonsaiCare_Boi-canh-va-pham-vi_Chuan-hoa.docx](archive/BonsaiCare_Boi-canh-va-pham-vi_Chuan-hoa.docx)
- [TASK-1_BonsaiCare_Boi-canh-Pham-vi.docx](archive/TASK-1_BonsaiCare_Boi-canh-Pham-vi.docx)

## Đồng bộ ảnh sơ đồ UML

Sau khi chỉnh sửa mã PlantUML trong `T04`–`T07`, `uml/entity_class_diagram.puml` hoặc `uml/srs/*.puml`, chạy [script xuất lại ảnh PNG/SVG trong T08](reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md#export-uml) để cập nhật đồng bộ toàn bộ ảnh đầu ra.
