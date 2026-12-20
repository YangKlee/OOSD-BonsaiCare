# KẾ HOẠCH GIAI ĐOẠN ĐẦU — THU THẬP, PHÂN TÍCH YÊU CẦU & THIẾT KẾ

> **Đề tài:** Quản lý cửa hàng sản phẩm chăm sóc cây cảnh (OOSD-BonsaiCare)  
> **Tài liệu bám sát:** [do_an_quan_ly_ban_hang_salespoint.md](./do_an_quan_ly_ban_hang_salespoint.md) (Mục 3–9, 12, 13 Bước 1–4, 14, 17, 19)  
> **Thành viên:** Dương, Hùng, Vương  
> **Phạm vi giai đoạn này:** Chỉ **Thu thập & Phân tích yêu cầu** và **Phân tích – Thiết kế hướng đối tượng** (chưa đụng đến cài đặt/code). Toàn bộ sơ đồ UML vẽ bằng **PlantUML**.

---

## 1. Phạm vi & nguyên tắc phân chia công việc

Bám sát gợi ý phân công cho nhóm 3 sinh viên (Mục 14), công việc được chia theo **3 cụm nghiệp vụ độc lập** nhằm hạn chế tối thiểu phụ thuộc chéo và cân bằng khối lượng:

| Thành viên | Cụm nghiệp vụ phụ trách | Trọng tâm Phân tích & Thiết kế (không code) |
| :--- | :--- | :--- |
| **Dương** | **Sản phẩm & Danh mục chăm sóc cây cảnh** | `T00` (chốt phạm vi/giả định), `FR-03`, `FR-04`, `EX-04` (lọc theo loại cây/mục đích), 02 đặc tả Use Case; Use Case Diagram, Analysis Class Diagram, Sequence Sản phẩm, **Design Class Diagram tổng thể** (PlantUML); ranh giới Salespoint `Catalog` |
| **Hùng** | **Tồn kho, Giỏ hàng, Bán hàng & Voucher khuyến mãi** | `FR-05` → `FR-11`, `EX-05` (áp voucher khi thanh toán), `BR-01`..`BR-08`, `BR-10`, 02 đặc tả Use Case; State Diagram Đơn hàng, Sequence Bán hàng áp Voucher (PlantUML); **Decorator Pattern** (Mục 8.4); ranh giới Salespoint `Inventory` & `Orders` |
| **Vương** | **Tài khoản, Phân quyền, Tra cứu Đơn hàng & Kiến trúc** | `FR-01`, `FR-02`, `FR-12`, `BR-09`, `NFR-01`..`NFR-07`, 02 đặc tả Use Case; Component Diagram (kiến trúc), Sequence Phân quyền & Tra cứu đơn (PlantUML); ranh giới Salespoint `User Accounts` & tổng hợp 05 nội dung Salespoint (Mục 9) |

---

## 2. Sơ đồ phụ thuộc giữa các Task

```mermaid
flowchart TD
    T00["T00 [Dương]<br/>Chốt bối cảnh, phạm vi, tác nhân & giả định"]

    subgraph G1["Giai đoạn 1: Phân tích yêu cầu (Song song hoàn toàn)"]
        T01["T01 [Dương]<br/>Yêu cầu & UC Sản phẩm<br/>(FR-03, FR-04, EX-04)"]
        T02["T02 [Hùng]<br/>Yêu cầu, BR & UC Kho – Bán hàng – Voucher<br/>(FR-05..11, EX-05, BR1..8,10)"]
        T03["T03 [Vương]<br/>Yêu cầu Auth, Tra cứu đơn & NFR<br/>(FR-01, FR-02, FR-12, BR9, NFR1..7)"]
    end

    subgraph G2["Giai đoạn 2: Mô hình phân tích & Thiết kế UML (Song song hoàn toàn)"]
        T04["T04 [Dương]<br/>Use Case + Analysis Class +<br/>Sequence Sản phẩm & Salespoint Catalog"]
        T05["T05 [Hùng]<br/>State Đơn hàng + Sequence Bán hàng (Voucher) +<br/>Decorator Pattern & Salespoint Inventory/Orders"]
        T06["T06 [Vương]<br/>Component Diagram + Sequence Phân quyền/Tra cứu +<br/>Tổng hợp Salespoint (Mục 9)"]
    end

    subgraph G3["Giai đoạn 3: Thiết kế lớp & Chốt hồ sơ trước khi code"]
        T07["T07 [Dương]<br/>Design Class Diagram tổng thể (PlantUML) &<br/>Giải thích quyết định thiết kế"]
        T08["T08 [Cả nhóm]<br/>Review chéo & Chốt hồ sơ Yêu cầu – Thiết kế (D01, D02)"]
    end

    T00 --> T01
    T00 --> T02
    T00 --> T03

    T01 --> T04
    T02 -.-> T04
    T03 -.-> T04

    T02 --> T05
    T01 -.-> T05

    T03 --> T06
    T01 -.-> T06
    T02 -.-> T06

    T04 --> T07
    T05 --> T07
    T06 --> T07
    T07 --> T08
```

> **Giảm phụ thuộc tối đa:** Sau buổi chốt nhanh `T00`, cả 3 thành viên chạy song song hoàn toàn ở **Giai đoạn 1 (`T01`–`T03`)** và tiếp tục chạy song song hoàn toàn ở **Giai đoạn 2 (`T04`–`T06`)** mà không có task nào trong cùng đợt phải chờ nhau.

---

## 3. Bảng tổng quan các Task

| Mã | Giai đoạn | Tiêu đề Task | Phụ trách | Task phụ thuộc | Sản phẩm đầu ra (Nội dung đặc tả) |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **T00** | GĐ 1 | Xác định bối cảnh, phạm vi, tác nhân & giả định — Quản lý cửa hàng sản phẩm chăm sóc cây cảnh | Dương | Không có | Bản mô tả bối cảnh Quản lý cửa hàng sản phẩm chăm sóc cây cảnh, tác nhân & mục tiêu, phạm vi bắt buộc, 02 chức năng mở rộng (`EX-04`, `EX-05`), giả định & giới hạn phạm vi |
| **T01** | GĐ 1 | Phân tích yêu cầu & đặc tả Use Case cụm Sản phẩm – Danh mục | Dương | `T00` | Bản đặc tả `FR-03`, `FR-04`, `EX-04`, quy tắc ngừng kinh doanh & hạn sử dụng sản phẩm chăm sóc cây cảnh, kèm 02 đặc tả Use Case chi tiết |
| **T02** | GĐ 1 | Phân tích yêu cầu, quy tắc nghiệp vụ & đặc tả Use Case cụm Tồn kho – Bán hàng – Voucher | Hùng | `T00` | Bản đặc tả `FR-05` → `FR-11`, `EX-05`, quy tắc nghiệp vụ `BR-01`..`BR-08`, `BR-10`, quy tắc voucher, luồng bán hàng 9 bước, trạng thái đơn hàng & 02 đặc tả Use Case chi tiết |
| **T03** | GĐ 1 | Phân tích yêu cầu Tài khoản – Phân quyền – Tra cứu Đơn & Yêu cầu phi chức năng | Vương | `T00` | Bản đặc tả `FR-01`, `FR-02`, `FR-12`, bảng phân quyền `BR-09`, 07 yêu cầu phi chức năng (`NFR-01` → `NFR-07`) & 02 đặc tả Use Case chi tiết |
| **T04** | GĐ 2 | Xây dựng Use Case Diagram, Analysis Class Diagram, Sequence Sản phẩm & định hướng Salespoint `Catalog` | Dương | `T01`, `T02`, `T03` | Use Case Diagram, Analysis Class Diagram (kèm giải thích trách nhiệm lớp), Sequence Sản phẩm viết bằng **PlantUML** & bảng phân định Salespoint `Catalog` |
| **T05** | GĐ 2 | Thiết kế luồng Bán hàng áp Voucher, Trạng thái Đơn hàng, Decorator Pattern & định hướng Salespoint `Inventory`/`Orders` | Hùng | `T01`, `T02` | State Diagram Đơn hàng, Sequence Bán hàng áp Voucher viết bằng **PlantUML**; đặc tả **Decorator Pattern** (4 mục theo Mục 8.4) & bảng phân định Salespoint `Inventory`/`Orders` |
| **T06** | GĐ 2 | Thiết kế Component Diagram, Sequence Phân quyền – Tra cứu Đơn & tổng hợp sử dụng Salespoint | Vương | `T01`, `T02`, `T03` | Component Diagram (kiến trúc), Sequence Phân quyền & Tra cứu đơn viết bằng **PlantUML**; bảng phân định Salespoint `User Accounts` & bản tổng hợp 05 nội dung Salespoint (Mục 9) |
| **T07** | GĐ 3 | Xây dựng Design Class Diagram tổng thể & Giải thích quyết định thiết kế | Dương | `T04`, `T05`, `T06` | Design Class Diagram tổng thể (thể hiện lớp nhóm thiết kế + quan hệ 4 mô-đun Salespoint + cụm Decorator) viết bằng **PlantUML** & bản giải thích các quyết định thiết kế (Mục 8.3) |
| **T08** | GĐ 3 | Review chéo & Chốt toàn bộ hồ sơ Yêu cầu – Thiết kế (D01, D02) | Cả nhóm | `T07` | Biên bản rà soát chéo, xác nhận biên dịch sạch toàn bộ sơ đồ **PlantUML** và chốt thiết kế sẵn sàng chuyển sang giai đoạn cài đặt |

---

## 4. Chi tiết từng Task

---

### GIAI ĐOẠN 1 — THU THẬP & PHÂN TÍCH YÊU CẦU (Bước 1–2, Mục 8.1)

#### `T00` — Xác định bối cảnh, phạm vi, tác nhân & giả định — Quản lý cửa hàng sản phẩm chăm sóc cây cảnh

- **Người phụ trách:** **Dương** *(thống nhất cùng Hùng & Vương trước khi chốt)*.
- **Task phụ thuộc cần hoàn thành trước:** Không có.
- **Sản phẩm đầu ra (Nội dung đặc tả):** Bản mô tả bối cảnh **Quản lý cửa hàng sản phẩm chăm sóc cây cảnh**, danh sách tác nhân & mục tiêu, phạm vi bắt buộc & giới hạn phạm vi, danh sách giả định bổ sung, và chốt 02 chức năng mở rộng.
- **Nội dung công việc:**
  1. Mô tả bối cảnh **Quản lý cửa hàng sản phẩm chăm sóc cây cảnh (OOSD-BonsaiCare)**:
     - Sản phẩm kinh doanh: **phân bón, đất trồng, bình tưới, dụng cụ cắt tỉa**.
     - Thuộc tính nghiệp vụ riêng cần bổ sung: **loại cây phù hợp, quy cách đóng gói, hạn sử dụng** (và mục đích chăm sóc).
  2. Xác định danh sách **tác nhân và mục tiêu** của từng tác nhân (Mục 4 & 8.1): **Quản lý cửa hàng**, **Nhân viên bán hàng** và **Khách hàng**.
     - Khách hàng (`ACT-03`, `CUSTOMER`) đăng nhập bằng tài khoản được cấp và tự mua theo `UC-SAL-01` (`D14`). Giữ luồng nhân viên bán tại quầy.
  3. Chốt **phạm vi bắt buộc** (`FR-01` → `FR-12`, Mục 3.1), **giới hạn phạm vi không làm** (Mục 17) và **các giả định** của hệ thống (Mục 3.2: một cửa hàng, thanh toán mô phỏng, lưu dữ liệu bền vững, dữ liệu mẫu trình diễn...).
  4. Chốt chính thức **02 chức năng mở rộng** (tuân thủ giới hạn tối đa 02 chức năng ở Mục 12.2):
     - **`EX-04`:** Lọc sản phẩm theo loại cây phù hợp hoặc mục đích chăm sóc *(phù hợp đặc thù cửa hàng sản phẩm chăm sóc cây cảnh)*.
     - **`EX-05`:** Thanh toán áp dụng voucher / khuyến mãi giảm giá đơn giản theo quy tắc nghiệp vụ rõ ràng *(sẽ thiết kế bằng **Decorator Pattern**)*.
  5. Thống nhất tên gọi/thuật ngữ nghiệp vụ dùng chung giữa 3 thành viên.
- **Tiêu chí chấp nhận (Acceptance Criteria):**
  - [ ] Trình bày đủ bối cảnh **Quản lý cửa hàng sản phẩm chăm sóc cây cảnh**, tác nhân & mục tiêu, phạm vi bắt buộc, giới hạn phạm vi (Mục 17) và giả định bổ sung (Mục 3.2).
  - [ ] Giữ nguyên toàn bộ phạm vi bắt buộc `FR-01` → `FR-12`, không cắt giảm chức năng vì đặc thù đề tài.
  - [ ] Chốt đúng tối đa 02 chức năng mở rộng (`EX-04`, `EX-05`) và được cả 3 thành viên thống nhất.

---

#### `T01` — Phân tích yêu cầu & đặc tả Use Case cụm Sản phẩm – Danh mục

- **Người phụ trách:** **Dương**.
- **Task phụ thuộc cần hoàn thành trước:** `T00` *(cần bối cảnh cửa hàng sản phẩm chăm sóc cây cảnh, danh sách thuộc tính đặc thù và chốt `EX-04`)*.
- **Sản phẩm đầu ra (Nội dung đặc tả):** Bản đặc tả yêu cầu chức năng (`FR-03`, `FR-04`, `EX-04`), quy tắc nghiệp vụ đặc thù sản phẩm cây cảnh và **02 bảng đặc tả Use Case chi tiết**.
- **Nội dung công việc:**
  1. Cụ thể hóa yêu cầu chức năng (Mục 5.2 & 12.2):
     - **`FR-03`:** Xem danh mục sản phẩm, tìm kiếm theo tên hoặc mã sản phẩm.
     - **`FR-04`:** Quản lý thêm, cập nhật và ngừng kinh doanh sản phẩm (tối thiểu mã, tên, giá bán, trạng thái kinh doanh + thuộc tính đặc thù sản phẩm chăm sóc cây cảnh: nhóm hàng, loại cây phù hợp, mục đích chăm sóc, quy cách đóng gói, hạn sử dụng).
     - **`EX-04`:** Lọc sản phẩm theo *loại cây phù hợp* hoặc *mục đích chăm sóc* (có thể kết hợp với tìm kiếm).
  2. Xây dựng quy tắc nghiệp vụ đặc thù cửa hàng sản phẩm chăm sóc cây cảnh:
     - **Xử lý sản phẩm ngừng kinh doanh (FR-04):** Không xóa làm mất lịch sử đơn hàng đã bán; nêu rõ cơ chế chuyển trạng thái ngừng kinh doanh và chặn đưa vào giỏ hàng mới (`BR-02`).
     - **Quy tắc hạn sử dụng:** Phân biệt sản phẩm có hạn sử dụng (phân bón, đất trồng) và dụng cụ bền không bắt buộc hạn sử dụng (bình tưới, dụng cụ cắt tỉa); nêu rõ cách xử lý khi sản phẩm hết hạn.
  3. Viết **đặc tả chi tiết 02 Use Case** (tác nhân, tiền điều kiện, hậu điều kiện, luồng chính, luồng thay thế/ngoại lệ):
     - **UC Quản lý & ngừng kinh doanh sản phẩm** *(đáp ứng yêu cầu có luồng quản lý ở Mục 8.1)*.
     - **UC Tìm kiếm & lọc sản phẩm theo loại cây / mục đích chăm sóc**.
- **Tiêu chí chấp nhận (Acceptance Criteria):**
  - [ ] Đặc tả đầy đủ `FR-03`, `FR-04`, `EX-04` kèm toàn bộ thuộc tính đặc thù của cửa hàng sản phẩm chăm sóc cây cảnh.
  - [ ] Giải thích rõ cách xử lý sản phẩm ngừng kinh doanh đã xuất hiện trong đơn hàng cũ (trả lời đúng yêu cầu FR-04 & Câu hỏi 11 Mục 18).
  - [ ] Có đủ 02 bảng đặc tả Use Case chi tiết, mỗi Use Case có luồng chính và các luồng ngoại lệ rõ ràng (trùng mã, giá bán không hợp lệ, sản phẩm ngừng kinh doanh, không có kết quả lọc).

---

#### `T02` — Phân tích yêu cầu, quy tắc nghiệp vụ & đặc tả Use Case cụm Tồn kho – Bán hàng – Voucher

- **Người phụ trách:** **Hùng**.
- **Task phụ thuộc cần hoàn thành trước:** `T00` *(cần phạm vi, giả định thanh toán mô phỏng và chốt `EX-05`)*.
- **Sản phẩm đầu ra (Nội dung đặc tả):** Bản đặc tả yêu cầu (`FR-05` → `FR-11`, `EX-05`), bộ quy tắc nghiệp vụ (`BR-01`..`BR-08`, `BR-10` & quy tắc voucher), luồng bán hàng 9 bước, bảng trạng thái đơn hàng và **02 bảng đặc tả Use Case chi tiết**.
- **Nội dung công việc:**
  1. Cụ thể hóa yêu cầu chức năng (Mục 5.3, 5.4 & 12.2):
     - **`FR-05`, `FR-06`:** Xem số lượng tồn kho hiện tại; Quản lý ghi nhận nhập thêm hàng, cập nhật tồn kho và lưu thông tin để tra cứu lại.
     - **`FR-07`, `FR-08`:** Khách hàng và nhân viên tạo/cập nhật giỏ hàng theo phiên (thêm, sửa số lượng, xóa sản phẩm); tính thành tiền từng dòng và tổng tiền giỏ hàng.
     - **`EX-05` (Thanh toán áp voucher khuyến mãi):** Quản lý thiết lập voucher khuyến mãi (mã voucher, giảm theo `%` có mức tối đa hoặc giảm số tiền cố định, giá trị đơn tối thiểu, thời gian hiệu lực, trạng thái); Khách hàng và nhân viên áp dụng mã voucher khi thanh toán để hệ thống kiểm tra và tính số tiền sau giảm (hỗ trợ xếp chồng theo quy tắc rõ ràng, ví dụ mã voucher kết hợp ưu đãi đơn hàng đạt ngưỡng).
     - **`FR-09`, `FR-10`, `FR-11`:** Xác nhận mua hàng hoặc bán tại quầy bằng thanh toán mô phỏng (kiểm tra hợp lệ đơn, voucher và tồn kho trước khi hoàn tất); lưu đơn hàng, các dòng hàng và thông tin giảm giá tại thời điểm bán; chỉ cập nhật trừ tồn kho khi giao dịch thành công.
  2. Cụ thể hóa đầy đủ **Quy tắc nghiệp vụ (Mục 6)** và **Quy tắc Voucher (`EX-05`)**:
     - Đầy đủ `BR-01` → `BR-08` và `BR-10` (số lượng nguyên dương, không bán sản phẩm ngừng kinh doanh, tính tổng tiền & giảm giá ở phía hệ thống không tin dữ liệu giao diện, kiểm tra tồn kho trước xác nhận, từ chối khi thiếu kho và không trừ kho khi thất bại, lưu thông tin giá & giảm giá tại thời điểm bán).
     - Quy tắc voucher: chỉ áp dụng voucher còn hiệu lực, đủ giá trị đơn tối thiểu, tổng tiền thanh toán cuối cùng không nhỏ hơn `0`, sửa/tắt voucher sau này không ảnh hưởng đơn hàng cũ.
     - Trình bày **Luồng bán hàng tối thiểu 9 bước** (Mục 6, có bước áp voucher tùy chọn) và **bảng trạng thái đơn hàng tối thiểu & các chuyển trạng thái hợp lệ** (`BR-10`).
  3. Viết **đặc tả chi tiết 02 Use Case**:
     - **UC Thực hiện giao dịch bán hàng (có áp voucher khuyến mãi)** *(luồng bán hàng bắt buộc theo Mục 8.1)*.
     - **UC Nhập thêm hàng & cập nhật tồn kho** *(luồng quản lý)*.
- **Tiêu chí chấp nhận (Acceptance Criteria):**
  - [ ] Bao phủ đầy đủ `FR-05` → `FR-11`, `EX-05` và các quy tắc `BR-01` → `BR-08`, `BR-10`.
  - [ ] Định nghĩa rõ các trạng thái đơn hàng tối thiểu, điều kiện chuyển trạng thái hợp lệ và quy tắc hợp lệ/kết hợp của voucher khuyến mãi.
  - [ ] Có đủ 02 bảng đặc tả Use Case chi tiết; trong UC Bán hàng có đầy đủ luồng 9 bước và các tình huống lỗi (số lượng ≤ 0, sản phẩm ngừng kinh doanh, voucher hết hạn/không hợp lệ, tồn kho không đủ, thanh toán thất bại không trừ kho).

---

#### `T03` — Phân tích yêu cầu Tài khoản – Phân quyền – Tra cứu Đơn & Yêu cầu phi chức năng

- **Người phụ trách:** **Vương**.
- **Task phụ thuộc cần hoàn thành trước:** `T00` *(cần danh sách tác nhân và phạm vi chức năng)*.
- **Sản phẩm đầu ra (Nội dung đặc tả):** Bản đặc tả `FR-01`, `FR-02`, `FR-12`, bảng phân quyền chi tiết (`BR-09`), đặc tả 07 Yêu cầu phi chức năng (`NFR-01` → `NFR-07`) và **02 bảng đặc tả Use Case chi tiết**.
- **Nội dung công việc:**
  1. Cụ thể hóa yêu cầu chức năng (Mục 5.1 & 5.4):
     - **`FR-01`:** Đăng nhập và đăng xuất; hiển thị và cho phép chức năng tùy theo vai trò.
     - **`FR-02`:** Phân quyền tối thiểu giữa **Quản lý cửa hàng**, **Nhân viên bán hàng** và **Khách hàng**, nêu rõ nguyên tắc kiểm soát quyền ở phía máy chủ chứ không chỉ ẩn nút trên giao diện.
     - **`FR-12`:** Tra cứu lịch sử đơn hàng và xem chi tiết đơn hàng (gồm các dòng hàng, đơn giá lúc bán và thông tin voucher/giảm giá nếu có), kiểm soát phạm vi xem theo vai trò (`BR-09`: Quản lý xem toàn bộ đơn hàng; khách và nhân viên chỉ xem đơn do mình lập).
  2. Lập **Bảng phân quyền theo vai trò (`BR-09`)** cho toàn bộ chức năng `FR-01` → `FR-12`, `EX-04`, `EX-05` (gồm quyền quản lý voucher của Quản lý và quyền áp voucher của nhân viên và khách hàng).
  3. Cụ thể hóa đầy đủ **07 Yêu cầu phi chức năng (`NFR-01` → `NFR-07`, Mục 7)** phù hợp với bối cảnh dự án.
  4. Viết **đặc tả chi tiết 02 Use Case**:
     - **UC Đăng nhập, đăng xuất & kiểm soát phân quyền**.
     - **UC Tra cứu lịch sử & chi tiết đơn hàng**.
- **Tiêu chí chấp nhận (Acceptance Criteria):**
  - [ ] Đặc tả đầy đủ `FR-01`, `FR-02`, `FR-12`, `BR-09` và toàn bộ `NFR-01` → `NFR-07`.
  - [ ] Bảng phân quyền phủ đủ 100% chức năng bắt buộc và 02 chức năng mở rộng (`EX-04`, `EX-05`), phân định rõ quyền của quản lý, nhân viên và khách hàng.
  - [ ] Có đủ 02 bảng đặc tả Use Case chi tiết kèm các luồng ngoại lệ (sai thông tin đăng nhập, truy cập chức năng vượt quyền, không tìm thấy đơn hàng).

---

### GIAI ĐOẠN 2 — MÔ HÌNH PHÂN TÍCH & THIẾT KẾ UML (Bước 3–4, Mục 8.2, 8.3, 8.4, 9)

#### `T04` — Xây dựng Use Case Diagram, Analysis Class Diagram, Sequence Sản phẩm & định hướng Salespoint `Catalog`

- **Người phụ trách:** **Dương**.
- **Task phụ thuộc cần hoàn thành trước:** `T01`, `T02`, `T03` *(cần danh sách Use Case và khái niệm nghiệp vụ của cả 3 phân hệ để mô hình hóa tổng thể)*.
- **Sản phẩm đầu ra (Nội dung đặc tả):**
  - **Use Case Diagram** tổng thể vẽ bằng **PlantUML**.
  - **Analysis Class Diagram** tổng thể vẽ bằng **PlantUML**, kèm phần giải thích các lớp miền và mẫu thiết kế tính giá của `EX-05` (Mục 8.2 và 8.4).
  - **Sequence Diagram** luồng quản lý/lọc sản phẩm vẽ bằng **PlantUML**.
  - Bản phân định trách nhiệm thiết kế với thành phần **Salespoint `Catalog`** (Mục 9).
- **Nội dung công việc:**
  1. Vẽ **Use Case Diagram** tổng thể bằng **PlantUML** thể hiện đủ 3 tác nhân, các chức năng `FR-01` → `FR-12`, `EX-04`, `EX-05` và các quan hệ `<<include>>` / `<<extend>>` (vd: áp voucher `<<extend>>` bán hàng, lọc theo loại cây/mục đích `<<extend>>` xem danh mục, bán hàng `<<include>>` kiểm tra tồn kho).
  2. Vẽ **Analysis Class Diagram** tổng thể bằng **PlantUML** thể hiện các khái niệm miền cốt lõi (*Sản phẩm chăm sóc cây cảnh, Tồn kho, Phiếu nhập hàng, Giỏ hàng, Dòng giỏ hàng, Voucher khuyến mãi, Đơn hàng, Dòng đơn hàng, Tài khoản người dùng*) cùng quan hệ và bản số; viết mô tả ngắn trách nhiệm từng lớp phân tích (Mục 8.2).
  3. Vẽ **Sequence Diagram** bằng **PlantUML** cho luồng quản lý & ngừng kinh doanh sản phẩm (hoặc tìm kiếm & lọc sản phẩm theo loại cây/mục đích chăm sóc).
  4. Xác định rõ phần **Salespoint `Catalog`** cung cấp và phần nhóm cần mở rộng cho cửa hàng sản phẩm chăm sóc cây cảnh (không xây dựng lại chức năng nền tảng của `Catalog`).
- **Tiêu chí chấp nhận (Acceptance Criteria):**
  - [ ] Cả 03 sơ đồ vẽ bằng **PlantUML** biên dịch sạch không lỗi cú pháp, trình bày rõ ràng.
  - [ ] Use Case Diagram khớp 100% với đặc tả yêu cầu ở `T01`–`T03`.
  - [ ] Analysis Class Diagram thể hiện các lớp miền, bản số và vai trò của Decorator, Factory, Template Method và các đối tượng giá trị trong `EX-05`. Đối chiếu trách nhiệm từng lớp với `T05` và `T07` (Mục 8.2 và 8.4).
  - [ ] Phân định rõ ranh giới giữa Salespoint `Catalog` và phần thiết kế mở rộng cho sản phẩm cây cảnh.

---

#### `T05` — Thiết kế luồng Bán hàng áp Voucher, Trạng thái Đơn hàng, Decorator Pattern & định hướng Salespoint `Inventory`/`Orders`

- **Người phụ trách:** **Hùng**.
- **Task phụ thuộc cần hoàn thành trước:** `T02` *(và đọc nhanh thuộc tính sản phẩm ở `T01` — chạy song song, không cần chờ `T04` hay `T06`)*.
- **Sản phẩm đầu ra (Nội dung đặc tả):**
  - **Sơ đồ trạng thái đơn hàng (State Diagram)** vẽ bằng **PlantUML**.
  - **Sequence Diagram luồng Bán hàng có áp Voucher (bắt buộc)** vẽ bằng **PlantUML**.
  - **Bản đặc tả Mẫu thiết kế Decorator Pattern** cho bài toán tính tiền & thanh toán áp voucher khuyến mãi (`EX-05`) đủ 4 nội dung theo Mục 8.4.
  - Bản phân định trách nhiệm thiết kế với **Salespoint `Inventory` & `Orders`** (gồm cơ chế xử lý vòng đời đơn hàng và cập nhật tồn kho theo Mục 9).
- **Nội dung công việc:**
  1. Vẽ **State Diagram (Sơ đồ trạng thái đơn hàng)** bằng **PlantUML** khớp với bảng chuyển trạng thái ở `T02` và vòng đời đơn hàng của Salespoint.
  2. Vẽ **Sequence Diagram — Luồng Bán hàng (BẮT BUỘC theo Mục 8.3)** bằng **PlantUML**, thể hiện đầy đủ:
     - Tính tổng tiền gốc từ sản phẩm và áp dụng các tầng khuyến mãi/voucher thông qua chuỗi **Decorator**.
     - Kiểm tra tính hợp lệ của đơn hàng, voucher và số lượng tồn kho.
     - Nhánh rẽ `alt`: **Hợp lệ & đủ tồn kho** → ghi nhận đơn hàng (gồm dòng hàng & khoản giảm giá voucher) và cập nhật trừ tồn kho; **Thiếu tồn kho hoặc voucher không hợp lệ** → từ chối giao dịch, thông báo rõ và **không trừ tồn kho**.
  3. Đặc tả **Mẫu thiết kế Decorator Pattern (Mục 8.4)** cho tính tiền & áp voucher khuyến mãi khi thanh toán, trình bày đủ 4 mục bắt buộc:
     - **Vấn đề thiết kế cần giải quyết:** Thanh toán có thể áp dụng linh hoạt 0, 1 hoặc nhiều tầng giảm giá kết hợp (voucher `%` có trần tối đa, voucher giảm tiền cố định, ưu đãi theo ngưỡng giá trị đơn) mà không viết dồn `if-else` phức tạp hay gây bùng nổ lớp con.
     - **Lý do lựa chọn Decorator Pattern:** Cho phép bọc động các tầng giảm giá quanh bộ tính tiền gốc tại thời điểm chạy, dễ mở rộng thêm loại khuyến mãi mới mà không sửa logic tính tiền gốc.
     - **Các lớp tham gia & trách nhiệm:** Component (`PriceCalculator`), Concrete Component (`BaseOrderPriceCalculator`), Abstract Decorator (`PricingDecorator`), và các Concrete Decorators (`PercentageVoucherDecorator`, `FixedAmountVoucherDecorator`, `OrderThresholdDiscountDecorator`).
     - **Vị trí áp dụng trong thiết kế:** Gắn trong tầng dịch vụ tính giá/bán hàng của phân hệ Bán hàng & Khuyến mãi.
  4. Xác định rõ phần **Salespoint `Inventory` & `Orders`** cung cấp vs phần nhóm tự thiết kế; giải thích rõ cách kiểm soát vòng đời đơn hàng, cập nhật tồn kho an toàn và lưu vết khoản giảm giá/đơn giá tại thời điểm giao dịch (Mục 9 ý 5).
- **Tiêu chí chấp nhận (Acceptance Criteria):**
  - [ ] Cả 02 sơ đồ **PlantUML** (State Diagram & Sequence Bán hàng) biên dịch không lỗi, nhất quán với `T02`.
  - [ ] Sequence Diagram luồng Bán hàng thể hiện rõ chuỗi tính tiền qua **Decorator**, bước kiểm tra tồn kho, nhánh thành công và nhánh từ chối khi thiếu tồn kho (không trừ kho).
  - [ ] Đặc tả **Decorator Pattern** có đủ 4 mục bắt buộc theo Mục 8.4, giải thích rõ lý do không tự cài lại các cơ chế Salespoint đã có.
  - [ ] Làm rõ ranh giới sử dụng Salespoint `Inventory` và `Orders` cùng cơ chế giữ nhất quán đơn hàng – tồn kho.

---

#### `T06` — Thiết kế Component Diagram, Sequence Phân quyền – Tra cứu Đơn & tổng hợp sử dụng Salespoint

- **Người phụ trách:** **Vương**.
- **Task phụ thuộc cần hoàn thành trước:** `T03` *(và đọc danh sách yêu cầu `T01`, `T02` — chạy song song, không cần chờ `T04` hay `T05`)*.
- **Sản phẩm đầu ra (Nội dung đặc tả):**
  - **Component Diagram (Sơ đồ kiến trúc hệ thống)** vẽ bằng **PlantUML**.
  - **Sequence Diagram** luồng kiểm soát phân quyền & tra cứu lịch sử đơn hàng vẽ bằng **PlantUML**.
  - Bản phân định trách nhiệm thiết kế với **Salespoint `User Accounts`** và **Bản tổng hợp 05 nội dung sử dụng Salespoint Framework (Mục 9)**.
- **Nội dung công việc:**
  1. Vẽ **Component Diagram** bằng **PlantUML** (Mục 8.3) mô tả các thành phần chính của hệ thống (Giao diện Web, các thành phần điều khiển & nghiệp vụ do nhóm thiết kế theo từng phân hệ, 4 thành phần Salespoint `Catalog`, `Inventory`, `Orders`, `User Accounts` và thành phần lưu trữ dữ liệu) cùng mối quan hệ tương tác giữa chúng.
  2. Vẽ **Sequence Diagram** bằng **PlantUML** cho luồng đăng nhập/kiểm soát quyền truy cập chức năng quản lý (chặn truy cập trái phép ở máy chủ) và luồng tra cứu lịch sử/chi tiết đơn hàng theo vai trò (`MANAGER`, `STAFF`, `CUSTOMER`).
  3. Xác định phần **Salespoint `User Accounts`** cung cấp vs phần nhóm thiết kế; tổng hợp cùng phần `Catalog` (`T04`) và `Inventory`/`Orders` (`T05`) để hoàn thiện bảng trả lời đủ **05 yêu cầu bắt buộc ở Mục 9**:
     1. Những thành phần Salespoint được sử dụng.
     2. Những lớp/dịch vụ nghiệp vụ nhóm tự phát triển.
     3. Cách các lớp tự phát triển tương tác với Salespoint.
     4. Những điểm mở rộng/điều chỉnh cho bối cảnh Quản lý cửa hàng sản phẩm chăm sóc cây cảnh.
     5. Cách xử lý vòng đời đơn hàng và cập nhật tồn kho tránh giao dịch không hợp lệ.
- **Tiêu chí chấp nhận (Acceptance Criteria):**
  - [ ] Cả 02 sơ đồ **PlantUML** (Component Diagram & Sequence Phân quyền/Tra cứu đơn) biên dịch sạch không lỗi cú pháp.
  - [ ] Component Diagram thể hiện rõ sự phân tách trách nhiệm giữa các tầng (đáp ứng `NFR-05`) và ranh giới rõ ràng với 4 mô-đun Salespoint.
  - [ ] Bản tổng hợp Salespoint trả lời đầy đủ 05 yêu cầu của Mục 9, khẳng định không xây dựng lại các mô-đun nền tảng Salespoint đã cung cấp.

---

### GIAI ĐOẠN 3 — THIẾT KẾ LỚP & CHỐT HỒ SƠ TRƯỚC KHI CÀI ĐẶT (Bước 4, Mục 8.3)

#### `T07` — Xây dựng Design Class Diagram tổng thể & Giải thích quyết định thiết kế

- **Người phụ trách:** **Dương** *(tổng hợp từ đầu ra thiết kế của cả 3 phân hệ `T04`, `T05`, `T06`; Hùng & Vương phối hợp rà soát phần lớp thuộc phân hệ mình)*.
- **Task phụ thuộc cần hoàn thành trước:** `T04`, `T05`, `T06` *(cần hoàn tất Analysis Class, Sequence/State/Component và định hướng Salespoint)*.
- **Sản phẩm đầu ra (Nội dung đặc tả):**
  - **Design Class Diagram tổng thể** vẽ bằng **PlantUML** (thể hiện lớp nhóm thiết kế, thuộc tính, phương thức chính, cụm **Decorator Pattern** và quan hệ với 4 thành phần Salespoint).
  - **Bản giải thích các quyết định thiết kế đáng chú ý** theo yêu cầu Mục 8.3.
- **Nội dung công việc:**
  1. Thiết kế đầy đủ lớp, thuộc tính, phương thức và quan hệ (kế thừa, thực thi, kết hợp, phụ thuộc) giữa các lớp nhóm tự thiết kế và các thành phần Salespoint tương ứng.
  2. Thể hiện chuẩn xác cấu trúc **Decorator Pattern** trên Design Class Diagram (Component, Concrete Component, Abstract Decorator có quan hệ kết tập về Component, và các Concrete Decorators).
  3. Viết phần **giải thích quyết định thiết kế (Mục 8.3)**:
     - Phân chia trách nhiệm giữa các lớp (tránh tập trung nghiệp vụ vào một lớp duy nhất).
     - Cách xử lý các lỗi nghiệp vụ chính (số lượng sai, sản phẩm ngừng kinh doanh, voucher không hợp lệ, tồn kho không đủ).
     - Cách cập nhật tồn kho và giữ nhất quán dữ liệu đơn hàng (bao gồm lưu thông tin giá & giảm giá tại thời điểm bán).
- **Tiêu chí chấp nhận (Acceptance Criteria):**
  - [ ] Design Class Diagram tổng thể viết bằng **PlantUML** biên dịch không lỗi, dễ đọc, nhất quán hoàn toàn về tên lớp và quan hệ với Analysis Class Diagram, Sequence Diagrams, State Diagram và Component Diagram.
  - [ ] Thể hiện rõ phần lớp do nhóm thiết kế, cấu trúc **Decorator Pattern** và điểm kết nối với 4 mô-đun Salespoint (`Catalog`, `Inventory`, `Orders`, `User Accounts`).
  - [ ] Giải thích rõ ràng đầy đủ 4 nhóm quyết định thiết kế được yêu cầu tại Mục 8.3.

---

#### `T08` — Review chéo & Chốt toàn bộ hồ sơ Yêu cầu – Thiết kế (D01, D02)

- **Người phụ trách:** **Cả nhóm** (**Dương** review phần **Hùng**; **Hùng** review phần **Vương**; **Vương** review phần **Dương**).
- **Task phụ thuộc cần hoàn thành trước:** `T07`.
- **Sản phẩm đầu ra (Nội dung đặc tả):** Biên bản rà soát chéo, danh sách chỉnh sửa đã hoàn tất và xác nhận chốt trọn bộ hồ sơ Phân tích yêu cầu (`D01`) & Hồ sơ UML (`D02`) sẵn sàng bước sang giai đoạn cài đặt.
- **Nội dung công việc:**
  1. Kiểm tra chéo tính đầy đủ và nhất quán giữa:
     - Yêu cầu (`FR-01` → `FR-12`, `EX-04`, `EX-05`, `BR-01` → `BR-10`, `NFR-01` → `NFR-07`) ↔ 06 đặc tả Use Case ↔ toàn bộ sơ đồ **PlantUML** (Use Case, Analysis Class, State, Component, 03 Sequence, Design Class) ↔ Bản thuyết minh Salespoint (Mục 9) & Decorator Pattern (Mục 8.4).
  2. Kiểm tra biên dịch toàn bộ sơ đồ **PlantUML**, đảm bảo sẵn sàng xuất PDF sạch đẹp theo quy định nộp bài (Mục 11).
  3. Đối chiếu thiết kế với các câu hỏi thiết kế gợi ý cho phần bảo vệ (Mục 18: luồng bán hàng, lý do thiết kế lớp, ranh giới Salespoint, kiểm tra tồn kho & bán đồng thời, thanh toán thất bại, lưu đơn giá lúc bán, mẫu thiết kế Decorator, ngừng kinh doanh sản phẩm đã có đơn, mở rộng loại sản phẩm mới).
- **Tiêu chí chấp nhận (Acceptance Criteria):**
  - [ ] Không còn mâu thuẫn về tên lớp, tác nhân, trạng thái đơn hàng hay quy tắc nghiệp vụ giữa các tài liệu đặc tả và các sơ đồ UML.
  - [ ] 100% sơ đồ bắt buộc ở Mục 8 đều có đủ, vẽ bằng **PlantUML**, biên dịch không lỗi và sẵn sàng xuất PDF.
  - [ ] Cả 03 thành viên (Dương, Hùng, Vương) đều hiểu rõ luồng nghiệp vụ chính, thiết kế tổng thể và đồng thuận chốt hồ sơ trước khi bắt đầu giai đoạn cài đặt.
