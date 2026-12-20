# [T01] Phân tích yêu cầu & Đặc tả Use Case cụm Sản phẩm – Danh mục

## 1. Thông tin tài liệu & Phạm vi nhiệm vụ `T01`

### 1.1. Thông tin chung

| Hạng mục | Chi tiết |
| :--- | :--- |
| **Mã nhiệm vụ** | `T01` *(liên kết backlog: `TASK-2`)* |
| **Tên nhiệm vụ** | Phân tích yêu cầu & đặc tả Use Case cụm Sản phẩm – Danh mục |
| **Giai đoạn** | Giai đoạn 1 — Thu thập & Phân tích yêu cầu *(Bước 2, Mục 8.1 & Mục 13)* |
| **Đề tài** | Đề tài 25 — Quản lý cửa hàng sản phẩm chăm sóc cây cảnh (`OOSD-BonsaiCare`) |
| **Phụ trách** | Dương |
| **Task phụ thuộc đầu vào** | `T00` *(Bối cảnh cửa hàng sản phẩm chăm sóc cây cảnh, tác nhân, giả định và chốt `EX-04`, `EX-05`)* |
| **Sản phẩm đầu ra** | Đặc tả `FR-03`, `FR-04`, `EX-04`; bộ quy tắc nghiệp vụ đặc thù sản phẩm chăm sóc cây cảnh; 02 bảng đặc tả Use Case chi tiết |
| **Ngày lập** | 15/12/2026 *(cập nhật thống nhất khách hàng `/grill-me` và `D15`: 20/12/2026)* |
| **Phiên bản** | 1.3 — Đồng bộ quyết định `D15` (chỉ `CUSTOMER` mua hàng/giỏ hàng, `STAFF` xem `/catalog` chỉ đọc để tư vấn). |
| **Tài liệu tham chiếu** | - [Đề án quản lý bán hàng Salespoint](../project/do_an_quan_ly_ban_hang_salespoint.md) *(Mục 4, 5.2, 6, 8.1, 12.2, 18 Câu hỏi 11, 19 dòng 25)*<br>- [Kế hoạch giai đoạn đầu](../project/ke_hoach_giai_doan_dau.md) *(Chi tiết `T01`, phụ thuộc `T02`–`T08`)*<br>- [T00 — TASK-1 Bối cảnh và phạm vi](./T00_boi_canh_va_pham_vi.md)<br>- `docs/archive/BonsaiCare_Boi-canh-va-pham-vi_Chuan-hoa.docx` *(bản nháp lưu trữ)*<br>- [Giới thiệu hệ thống](../../README.md) |

### 1.2. Phạm vi cụm Sản phẩm – Danh mục & Ranh giới trách nhiệm

Cụm **Sản phẩm – Danh mục** chịu trách nhiệm quản lý toàn bộ thông tin định danh, thuộc tính đặc thù ngành chăm sóc cây cảnh, giá bán niêm yết, trạng thái kinh doanh, hạn sử dụng, cũng như cung cấp khả năng tra cứu, tìm kiếm (`FR-03`) và lọc theo thuộc tính chăm sóc cây (`EX-04`) cho **Quản lý cửa hàng** (`ACT-01`), **Nhân viên bán hàng** (`ACT-02`) và **Khách hàng** (`ACT-03`).

Ranh giới phối hợp với hai cụm nghiệp vụ còn lại:
- **Với cụm Tồn kho – Bán hàng – Voucher (`T02` — Hùng):**
  - Cụm Sản phẩm chỉ **hiển thị tham chiếu số lượng tồn kho ở chế độ đọc** (`FR-05`) để phục vụ tra cứu và bán hàng; **không cho phép chỉnh sửa trực tiếp số lượng tồn kho** trên màn hình thêm/sửa sản phẩm.
  - Khi Quản lý tạo mới một sản phẩm ở `FR-04`, tồn kho ban đầu được khởi tạo là `0`; việc ghi nhận số lượng hàng nhập vào cửa hàng được thực hiện qua chức năng Nhập thêm hàng (`FR-06`, thuộc `T02`).
  - Cụm Sản phẩm cung cấp trạng thái kinh doanh (`Đang kinh doanh` / `Ngừng kinh doanh`) và tình trạng hạn sử dụng (`Còn hạn` / `Đã hết hạn` / `Không áp dụng`) để cụm Bán hàng thực thi kiểm tra chặn đưa vào giỏ hàng mới (`BR-02`) và chặn thanh toán hàng hết hạn (`BR-PRD-08`).
- **Với cụm Tài khoản – Phân quyền – Tra cứu đơn (`T03` — Vương):**
  - Mọi thao tác quản lý (`FR-04`: thêm, cập nhật, ngừng kinh doanh, mở bán lại) và phạm vi hiển thị danh sách theo vai trò đều phải được kiểm soát quyền truy cập ở phía máy chủ (`FR-02`, `BR-09`, `NFR-03`).
  - Cụm Tra cứu đơn hàng (`FR-12`) đọc lịch sử giao dịch kể cả khi sản phẩm đã chuyển sang `Ngừng kinh doanh` hoặc thay đổi tên/giá bán về sau (`BR-08`).

---

## 2. Mô hình dữ liệu nghiệp vụ & Từ điển thuộc tính sản phẩm chăm sóc cây cảnh

### 2.1. Từ điển thuộc tính thực thể Sản phẩm chăm sóc cây cảnh

Mỗi mặt hàng được quản lý như một đơn vị bán độc lập theo đúng mã sản phẩm và quy cách đóng gói (kế thừa giả định `A-02`, `A-03`, `A-04`, `A-05`, `A-06`, `A-11`/`A-12` từ `T00`).

| STT | Tên thuộc tính | Tên định danh gợi ý | Kiểu dữ liệu / Miền giá trị | Bắt buộc | Quy tắc ràng buộc & Ghi chú nghiệp vụ |
| :-: | :--- | :--- | :--- | :---: | :--- |
| 1 | **Mã sản phẩm** | `productCode` | Chuỗi (`String`, `3–30` ký tự chữ/số/dấu `-` hoặc `_`) | Có | Định danh nghiệp vụ duy nhất (không phân biệt hoa/thường sau khi chuẩn hóa `trim()` và viết hoa). Mỗi quy cách đóng gói hoặc lô hạn dùng khác nhau dùng một mã riêng (`A-03`, `A-05`). **Bất biến** sau khi tạo mới. |
| 2 | **Tên sản phẩm** | `name` | Chuỗi (`String`, `2–150` ký tự) | Có | Không được rỗng hoặc chỉ chứa khoảng trắng; nên thể hiện rõ tên hàng và quy cách để dễ tra cứu. |
| 3 | **Giá bán** | `price` | Tiền tệ (`VND`, số nguyên đồng `> 0`) | Có | Theo `A-04`: đơn vị `VND`, là số nguyên đồng lớn hơn `0`, không dùng kiểu số thực nhị phân để tránh sai số làm tròn tiền tệ; không tách thuế/phụ phí riêng trong phạm vi đồ án. |
| 4 | **Trạng thái kinh doanh** | `status` | Enum: `Đang kinh doanh` (`ACTIVE`) \| `Ngừng kinh doanh` (`INACTIVE`) | Có | Mặc định `Đang kinh doanh` khi thêm mới (nếu hợp lệ). Đổi sang `Ngừng kinh doanh` thay cho xóa cứng để bảo toàn lịch sử đơn cũ (`FR-04`, `BR-02`, `BR-08`). |
| 5 | **Nhóm hàng** | `category` | Enum chuẩn hóa (4 nhóm) | Có | Gồm đúng 04 giá trị: `Phân bón`, `Đất trồng`, `Bình tưới`, `Dụng cụ cắt tỉa`. Quyết định quy tắc hạn sử dụng (`Phân bón` bắt buộc, `Đất trồng` tùy chọn, 2 nhóm dụng cụ luôn `null`). **Khóa không cho sửa** khi đã có tồn kho `> 0` hoặc giao dịch (`D4`). |
| 6 | **Đơn vị bán** | `saleUnit` | Enum chuẩn hóa | Có | Theo `A-02`: `Túi`, `Hộp`, `Bao`, `Cái`, `Bộ`. Bán theo đơn vị đóng gói/cái/bộ hoàn chỉnh, không bán lẻ theo khối lượng. **Khóa không cho sửa** khi đã có tồn kho `> 0` hoặc giao dịch (`D4`). |
| 7 | **Quy cách đóng gói** | `packagingSpec` | Chuỗi (`String`, `2–100` ký tự) | Có | Mô tả định lượng hoặc kích thước của `01` đơn vị bán (`A-02`, `A-03`), ví dụ: `"Túi 1 kg"`, `"Bao 5 lít"`, `"Bình 1 lít"`, `"Kéo mũi nhọn 20 cm"`. **Khóa không cho sửa** khi đã có tồn kho `> 0` hoặc giao dịch (`D4`). |
| 8 | **Loại cây phù hợp** | `suitablePlantTypes` | Tập đa giá trị (`Set` chọn từ danh sách chuẩn hóa, tối thiểu `1` giá trị) | Có | Phục vụ `EX-04`. Hỗ trợ gán nhiều loại cây **HOẶC** chọn duy nhất giá trị đặc biệt `"Dùng chung"` (`GENERAL` **loại trừ lẫn nhau** với các loại cây cụ thể — `D6`). |
| 9 | **Mục đích chăm sóc** | `carePurposes` | Tập đa giá trị (`Set` chọn từ danh sách chuẩn hóa, tối thiểu `1` giá trị) | Có | Phục vụ `EX-04`. Một sản phẩm có thể phục vụ một hoặc nhiều mục đích chăm sóc (`A-11`/`A-12`). |
| 10 | **Hạn sử dụng** | `expiryDate` | Ngày (`dd/MM/yyyy` / `LocalDate`) hoặc `"Không áp dụng"` (`null`) | Có điều kiện | **`Phân bón`: bắt buộc nhập.** **`Đất trồng`: tùy chọn** (bắt buộc kiểm tra nếu có nhập cho đất hữu cơ/vi sinh; để trống/`null` `"Không áp dụng"` cho giá thể vô cơ như Akadama, Perlite, Pumice). **`Bình tưới`/`Dụng cụ cắt tỉa`: luôn `"Không áp dụng"` (`null`)** (`D3`). Mỗi mã quản lý tối đa `01` hạn dùng; **khóa không cho sửa** khi đã có tồn kho `> 0` hoặc giao dịch (`D4`). |
| 11 | **Mô tả ngắn** | `description` | Chuỗi (`String`, tối đa `500` ký tự) | Không | Ghi chú bổ sung đặc điểm, lưu ý bảo quản hoặc hướng dẫn sử dụng cơ bản. Dữ liệu sản phẩm thuần chữ (**không upload ảnh** — `D6`). |
| 12 | **Tình trạng hạn sử dụng** *(dẫn xuất)* | `expiryStatus` | Enum dẫn xuất: `Còn hạn` \| `Đã hết hạn` \| `Không áp dụng` | Tự động | Không nhập tay; hệ thống tự tính theo ngày hiện tại tại cửa hàng múi giờ **`UTC+7` (`Asia/Ho_Chi_Minh`)** so với `expiryDate` (`null` → `Không áp dụng`). |
| 13 | **Tồn kho hiện tại** *(tham chiếu)* | `stockQuantity` | Số nguyên `>= 0` | Tự động | Dữ liệu chỉ đọc lấy từ phân hệ Tồn kho (`FR-05`, `T02`); sản phẩm mới tạo có tồn ban đầu bằng `0`. |

### 2.2. Danh mục giá trị chuẩn hóa cho thuộc tính đặc thù

Để bảo đảm bộ lọc `EX-04` hoạt động nhất quán và tránh sai lệch do nhập tự do sai chính tả (`A-11`/`A-12`), các thuộc tính phân loại và lọc sử dụng danh mục giá trị chuẩn hóa sau:

| Thuộc tính | Danh sách giá trị chuẩn hóa | Quy ước sử dụng |
| :--- | :--- | :--- |
| **Nhóm hàng** | 1. `Phân bón`<br>2. `Đất trồng`<br>3. `Bình tưới`<br>4. `Dụng cụ cắt tỉa` | Chọn duy nhất `01` nhóm hàng cho mỗi sản phẩm. |
| **Đơn vị bán** | `Túi`, `Hộp`, `Bao`, `Cái`, `Bộ` | Chọn `01` đơn vị bán tương thích với nhóm hàng và quy cách đóng gói. |
| **Loại cây phù hợp** | 1. `Bonsai`<br>2. `Cây nội thất`<br>3. `Hoa lan`<br>4. `Sen đá & Xương rồng`<br>5. `Cây ăn trái cảnh`<br>6. `Cây sân vườn / Công trình`<br>7. `Dùng chung` *(giá trị đặc biệt)* | Đã chốt (`D6`). Có thể chọn nhiều loại cây cụ thể, **hoặc** chọn duy nhất `"Dùng chung"` (**loại trừ lẫn nhau** với các loại cây cụ thể; máy chủ từ chối nếu chọn lẫn `"Dùng chung"` kèm loại cây khác). Nếu có `"Dùng chung"`, sản phẩm khớp với mọi lựa chọn lọc loại cây ở `EX-04` (`EX04-BR02`). |
| **Mục đích chăm sóc** | 1. `Bón dinh dưỡng`<br>2. `Kích rễ / Kích hoa`<br>3. `Thay đất & Cải tạo giá thể`<br>4. `Tưới nước & Phun sương`<br>5. `Cắt tỉa & Tạo dáng`<br>6. `Phòng trừ sâu bệnh cơ bản` | Cho phép chọn nhiều giá trị. |

### 2.3. Ma trận đặc điểm & ràng buộc theo 4 Nhóm hàng

| Nhóm hàng | Phân loại vòng đời sử dụng | Đơn vị bán phù hợp | Ví dụ quy cách đóng gói | Quy tắc Hạn sử dụng (`A-05`, `A-06`) |
| :--- | :--- | :--- | :--- | :--- |
| **Phân bón** | Vật tư tiêu hao | `Túi`, `Hộp` | `Túi 1 kg`, `Hộp 500 g` | **Bắt buộc có hạn sử dụng**. Thiếu hạn hoặc đã quá hạn thì không được mở bán / không được bán. |
| **Đất trồng** | Vật tư / giá thể trồng | `Bao`, `Túi` | `Bao 5 lít`, `Túi 2 kg` | **Tùy chọn hạn sử dụng (`D3`)** — đất trộn hữu cơ/vi sinh nhập hạn dùng và bị kiểm tra hạn như `Phân bón`; giá thể vô cơ (như Akadama, Perlite, Pumice) được để trống `null` (`"Không áp dụng"`). |
| **Bình tưới** | Dụng cụ bền | `Cái` | `Bình 1 lít`, `Bình xịt 500 ml` | **Không bắt buộc hạn sử dụng** — hệ thống ghi nhận `"Không áp dụng"` (`null`), cấm gán ngày giả. |
| **Dụng cụ cắt tỉa** | Dụng cụ bền | `Cái`, `Bộ` | `Kéo 20 cm`, `Bộ 3 món thép carbon` | **Không bắt buộc hạn sử dụng** — hệ thống ghi nhận `"Không áp dụng"` (`null`), cấm gán ngày giả. |

---

## 3. Đặc tả chi tiết Yêu cầu chức năng (`FR-03`, `FR-04`, `EX-04`)

### 3.1. `FR-03` — Xem danh mục sản phẩm và tìm kiếm theo tên hoặc mã sản phẩm

- **Mục đích:** Cung cấp danh sách sản phẩm tập trung, chính xác để Quản lý theo dõi danh mục và Nhân viên bán hàng tra cứu nhanh giá bán, quy cách, hạn sử dụng và tồn kho khả dụng khi tư vấn tại quầy. Khách tự mua cũng tra cứu được thông tin này trên `/catalog`.
- **Tác nhân sử dụng:** Quản lý cửa hàng (`ACT-01`), Nhân viên bán hàng (`ACT-02`) và khách hàng (`ACT-03`).
- **Yêu cầu chi tiết:**
  1. **Hiển thị danh mục sản phẩm:**
     - Danh sách hiển thị tối thiểu các cột: `Mã sản phẩm`, `Tên sản phẩm`, `Nhóm hàng`, `Quy cách đóng gói`, `Đơn vị bán`, `Giá bán (VND)`, `Loại cây phù hợp`, `Mục đích chăm sóc`, `Hạn sử dụng` *(kèm nhãn cảnh báo nếu đã hết hạn)*, `Tồn kho hiện tại` *(chế độ đọc)*, `Trạng thái kinh doanh` và nhóm nút thao tác theo vai trò.
  2. **Phân tách phạm vi hiển thị theo vai trò (`FR-02`, `BR-09`):**
     - **Nhân viên bán hàng (`ACT-02`) và khách hàng (`ACT-03`):** Tại màn hình danh mục/bán hàng mặc định **chỉ hiển thị các sản phẩm có trạng thái `Đang kinh doanh`** (`EX04-BR04`); không hiển thị nút Thêm/Sửa/Ngừng kinh doanh và chặn đưa sản phẩm hết hạn hoặc hết tồn kho vào giỏ.
     - **Quản lý cửa hàng (`ACT-01`):** Xem được **toàn bộ sản phẩm**, bao gồm cả `Đang kinh doanh` và `Ngừng kinh doanh`, kèm bộ lọc phụ theo `Trạng thái kinh doanh` và `Nhóm hàng` để phục vụ quản trị danh mục.
  3. **Tìm kiếm theo tên hoặc mã sản phẩm:**
     - Người dùng nhập từ khóa vào ô tìm kiếm (`keyword`). Hệ thống chuẩn hóa từ khóa bằng cách loại bỏ khoảng trắng đầu/cuối (`trim()`).
     - Thực hiện đối khớp **gần đúng (chứa chuỗi con)** và **không phân biệt chữ hoa/chữ thường** trên cả hai trường `Mã sản phẩm` và `Tên sản phẩm` *(hoặc khớp chính xác mã sản phẩm)*.
     - Nếu từ khóa rỗng sau khi `trim()`, hệ thống trả về toàn bộ danh sách trong phạm vi quyền hiện tại (kết hợp với bộ lọc `EX-04` nếu đang bật).
  4. **Xem chi tiết sản phẩm:**
     - Người dùng có thể mở xem chi tiết một sản phẩm trong phạm vi quyền để đọc đầy đủ `Mô tả ngắn`, toàn bộ danh sách `Loại cây phù hợp`, `Mục đích chăm sóc`, `Hạn sử dụng` và `Tồn kho hiện tại`.
  5. **Thông báo khi không có kết quả:**
     - Khi không có sản phẩm nào khớp từ khóa, hiển thị thông báo rõ ràng (*"Không tìm thấy sản phẩm phù hợp với từ khóa đã nhập"*), giữ nguyên từ khóa trên ô tìm kiếm để người dùng dễ điều chỉnh.

### 3.2. `FR-04` — Quản lý thêm, cập nhật và ngừng kinh doanh sản phẩm

- **Mục đích:** Cho phép Quản lý cửa hàng duy trì danh mục sản phẩm chăm sóc cây cảnh đầy đủ thông tin cốt lõi và thuộc tính đặc thù, đồng thời ngừng bán các mặt hàng lỗi thời hoặc hết hạn mà không phá vỡ lịch sử đơn hàng cũ.
- **Tác nhân sử dụng:** Chỉ **Quản lý cửa hàng (`ACT-01`)**. Mọi yêu cầu `GET`/`POST`/`PUT`/`PATCH`/`DELETE` tới chức năng quản lý sản phẩm phải được kiểm tra vai trò `MANAGER` ở phía máy chủ (`FR-02`, `BR-09`, `NFR-03`). Nhân viên bán hàng (`ACT-02`) và khách hàng (`ACT-03`) gửi yêu cầu trực tiếp sẽ bị từ chối với lỗi `403 Forbidden`.
- **Chi tiết các thao tác nghiệp vụ:**

#### `FR-04.1` — Thêm mới sản phẩm
1. Hiển thị biểu mẫu nhập đầy đủ thông tin cốt lõi (`Mã sản phẩm`, `Tên sản phẩm`, `Giá bán`, `Trạng thái kinh doanh` mặc định `Đang kinh doanh`) và thông tin đặc thù (`Nhóm hàng`, `Đơn vị bán`, `Quy cách đóng gói`, `Loại cây phù hợp`, `Mục đích chăm sóc`, `Hạn sử dụng` — bắt buộc khi chọn `Phân bón`, **tùy chọn** khi chọn `Đất trồng`, khóa và hiển thị `"Không áp dụng"` khi chọn `Bình tưới`/`Dụng cụ cắt tỉa`; `Mô tả ngắn` tùy chọn; không có trường upload ảnh).
2. Khi lưu, máy chủ kiểm tra toàn bộ quy tắc hợp lệ:
   - Chuẩn hóa `Mã sản phẩm` (`trim` + viết hoa) và kiểm tra **không trùng mã** với bất kỳ sản phẩm nào đã tồn tại (kể cả sản phẩm `Ngừng kinh doanh`).
   - Kiểm tra `Tên sản phẩm`, `Nhóm hàng`, `Đơn vị bán`, `Quy cách đóng gói` không rỗng và thuộc danh mục hợp lệ; `Loại cây phù hợp` và `Mục đích chăm sóc` có ít nhất `01` giá trị hợp lệ (và `"Dùng chung"` không được chọn kèm loại cây cụ thể — `D6`).
   - Kiểm tra `Giá bán` là số nguyên dương `> 0` (`VND`).
   - Kiểm tra `Hạn sử dụng` (`D3`): bắt buộc khác rỗng và `expiryDate >= today` (`UTC+7`, `Asia/Ho_Chi_Minh`) với `Phân bón`; tùy chọn với `Đất trồng` (nếu có nhập thì phải `expiryDate >= today`, nếu để trống lưu `null`); bắt buộc `null` (`"Không áp dụng"`) với dụng cụ bền.
3. Lưu thành công: tạo bản ghi sản phẩm mới, khởi tạo tồn kho ban đầu bằng `0` (thông báo nhắc Quản lý có thể nhập hàng qua `FR-06` nếu cần bán ngay).

#### `FR-04.2` — Cập nhật thông tin sản phẩm
1. Tải dữ liệu hiện tại của sản phẩm lên biểu mẫu chỉnh sửa.
2. **Không cho phép thay đổi `Mã sản phẩm`** (trường `Mã sản phẩm` ở chế độ chỉ đọc và bị bỏ qua/từ chối sửa tại máy chủ — `A-03`, `BR-PRD-01`).
3. **Khóa bất biến 04 trường khi đã có tồn kho hoặc giao dịch (`D4`):** nếu sản phẩm đã có **`stockQuantity > 0`** HOẶC đã xuất hiện trong bất kỳ **`StockReceipt`** hay **`BonsaiOrder`** nào, máy chủ **khóa cứng và từ chối thay đổi** `expiryDate`, `category`, `saleUnit`, và `packagingSpec` *(chỉ cho sửa `name`, `price`, `suitablePlantTypes`, `carePurposes`, `description`)*. Quy tắc này ngăn chặn việc sửa hạn dùng trên mã cũ khiến trộn lẫn hàng hết hạn với lô mới, và giữ toàn vẹn quy cách SKU theo `A-03`/`A-05`.
4. Nếu sản phẩm **chưa có tồn kho (`stock == 0`) và chưa từng phát sinh phiếu nhập/đơn hàng**, Quản lý được phép cập nhật toàn bộ thông tin (trừ `productCode`), tuân thủ đầy đủ quy tắc hợp lệ `D3`/`D6` (kể cả `expiryDate` khi đổi nhóm hàng).
5. **Bảo toàn lịch sử (`BR-08`):** Việc cập nhật tên, giá bán hoặc mô tả sản phẩm **không làm thay đổi** đơn giá, tên sản phẩm hay thành tiền trong các đơn hàng đã ghi nhận trước đó.

#### `FR-04.3` — Ngừng kinh doanh sản phẩm (và Mở bán lại có điều kiện)
1. Thay vì xóa cứng bản ghi khỏi cơ sở dữ liệu, Quản lý thực hiện thao tác **Ngừng kinh doanh** đối với sản phẩm đang ở trạng thái `Đang kinh doanh`. Hệ thống yêu cầu bước xác nhận thao tác trước khi thực thi.
2. Khi xác nhận: chuyển `Trạng thái kinh doanh` từ `Đang kinh doanh` sang `Ngừng kinh doanh`.
3. Hệ quả nghiệp vụ ngay sau khi ngừng kinh doanh:
   - Toàn bộ dữ liệu sản phẩm và các đơn hàng cũ từng bán sản phẩm này được **giữ nguyên vẹn** (`FR-04`, `BR-08`).
   - Sản phẩm **lập tức bị ẩn khỏi danh sách sản phẩm dùng để bán hàng** (`/catalog`, truy cập trực tiếp `/catalog/{id}` trả `404 Not Found`) và bị **chặn thêm vào giỏ / chặn xác nhận bán hàng** (`BR-02`).
   - Số lượng tồn kho còn lại (nếu `> 0`) vẫn được giữ nguyên ở chế độ chỉ đọc để Quản lý kiểm kê; **nếu lô hàng đã hết hạn còn tồn `> 0`, Quản lý chuyển mã cũ sang `Ngừng kinh doanh` và tạo mã sản phẩm mới cho lô hạn mới** (`D4`, `A-05`).
4. **Mở bán lại có điều kiện (Chuyển `Ngừng kinh doanh` → `Đang kinh doanh`):**
   - Quản lý có thể kích hoạt bán lại một sản phẩm đã ngừng kinh doanh nếu mặt hàng đó được kinh doanh tiếp.
   - Máy chủ kiểm tra lại điều kiện: nếu sản phẩm có `expiryDate != null` (tức `Phân bón` hoặc `Đất trồng` có khai báo hạn), bắt buộc phải còn hạn (`expiryDate >= today` theo `UTC+7`, `Asia/Ho_Chi_Minh`); nếu đã hết hạn thì **từ chối mở bán lại** và hướng dẫn tạo mã mới theo `A-05`/`D4`. (`Đất trồng` có `expiryDate == null` hoặc dụng cụ bền được phép mở bán lại.)

### 3.3. `EX-04` — Lọc sản phẩm theo loại cây phù hợp hoặc mục đích chăm sóc *(Chức năng mở rộng)*

- **Mục đích:** Giúp khách hàng và nhân viên tìm đúng nhóm sản phẩm theo nhu cầu (ví dụ: khách tìm đồ cắt tỉa cho bonsai, hoặc tìm phân bón kích rễ cho hoa lan), đồng thời hỗ trợ Quản lý rà soát danh mục theo từng nhu cầu chăm sóc cây.
- **Tác nhân sử dụng:** Quản lý cửa hàng (`ACT-01`), nhân viên bán hàng (`ACT-02`) và khách hàng (`ACT-03`).
- **Yêu cầu chi tiết:**
  1. **Tiêu chí lọc hỗ trợ (`D6` — áp dụng trên cả `/catalog` của `STAFF` hoặc `CUSTOMER` và `/products` của `MANAGER`):**
     - Bộ lọc **`Loại cây phù hợp`** *(dropdown chọn đơn)*: chọn từ danh sách giá trị chuẩn hóa *(mặc định `"Tất cả loại cây"`)*; sản phẩm gắn `"Dùng chung"` (`GENERAL`) tự khớp với mọi loại cây được chọn.
     - Bộ lọc **`Mục đích chăm sóc`** *(dropdown chọn đơn)*: chọn từ danh sách giá trị chuẩn hóa *(mặc định `"Tất cả mục đích"`)*.
     - Bộ lọc **`Nhóm hàng`** (`ProductCategory`, *dropdown chọn đơn*): `Phân bón`, `Đất trồng`, `Bình tưới`, `Dụng cụ cắt tỉa` *(mặc định `"Tất cả nhóm hàng"`; `MANAGER` trên `/products` có thêm lọc `Trạng thái kinh doanh`)*.
  2. **Cơ chế kết hợp điều kiện (`EX04-BR01`, `EX04-BR02`, `EX04-BR05`):**
     - Có thể lọc theo bất kỳ tiêu chí nào (loại cây, mục đích chăm sóc, nhóm hàng) hoặc **đồng thời cả ba** theo phép `AND`.
     - Có thể **kết hợp đồng thời** bộ lọc `EX-04` với ô tìm kiếm từ khóa theo mã/tên của `FR-03` (theo phép `AND`).
     - Sản phẩm có giá trị `"Dùng chung"` trong thuộc tính `Loại cây phù hợp` được xem là **thỏa điều kiện mọi loại cây cụ thể** khi lọc (`EX04-BR02`), nhưng vẫn phải thỏa điều kiện `Mục đích chăm sóc`, `Nhóm hàng` và từ khóa tìm kiếm (nếu có nhập/chọn).
  3. **Xóa bộ lọc & Trạng thái rỗng (`EX04-BR03`):**
     - Cung cấp thao tác **Xóa bộ lọc / Đặt lại** để đưa danh sách về trạng thái mặc định theo vai trò.
     - Nếu không có sản phẩm nào thỏa mãn tổ hợp tìm kiếm và lọc: hiển thị thông báo rõ ràng (*"Không có sản phẩm nào phù hợp với điều kiện lọc hiện tại"*), giữ nguyên các giá trị lọc đã chọn để người dùng nới lỏng tiêu chí, không tự động xóa điều kiện hay gợi ý sai tiêu chí.
  4. **Giới hạn nghiệp vụ của bộ lọc (`EX04-BR04`):**
     - Ở màn hình bán hàng (`STAFF` hoặc `CUSTOMER`), kết quả lọc chỉ bao gồm sản phẩm `Đang kinh doanh`.
     - Bộ lọc không thay thế các bước kiểm tra tồn kho, hạn sử dụng hay phân quyền khi thao tác bán hàng.

#### Ví dụ minh họa hoạt động của `EX-04`

Giả sử trong danh mục có 06 sản phẩm mẫu sau:

| Mã SP | Tên sản phẩm | Nhóm hàng | Loại cây phù hợp | Mục đích chăm sóc | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `PB-BS01` | Phân hữu cơ vi sinh Nhật Bản | Phân bón | `Bonsai` | `Bón dinh dưỡng`, `Kích rễ / Kích hoa` | Đang kinh doanh |
| `DT-01` | Đất Akadama hạt trung | Đất trồng | `Bonsai`, `Sen đá & Xương rồng` | `Thay đất & Cải tạo giá thể` | Đang kinh doanh |
| `DC-01` | Kéo tỉa dăm thép carbon 20 cm | Dụng cụ cắt tỉa | `Bonsai` | `Cắt tỉa & Tạo dáng` | Đang kinh doanh |
| `DC-02` | Kéo tỉa cành đa năng | Dụng cụ cắt tỉa | `Dùng chung` | `Cắt tỉa & Tạo dáng` | Đang kinh doanh |
| `BT-01` | Bình tưới vòi dài 1 lít | Bình tưới | `Dùng chung` | `Tưới nước & Phun sương` | Đang kinh doanh |
| `DC-OLD` | Kéo tỉa lá đời cũ | Dụng cụ cắt tỉa | `Bonsai` | `Cắt tỉa & Tạo dáng` | **Ngừng kinh doanh** |

Kết quả lọc đối với khách hàng và nhân viên (`STAFF` hoặc `CUSTOMER`):
- **Trường hợp 1:** Chọn `Loại cây = Bonsai` + `Mục đích = Cắt tỉa & Tạo dáng` → Trả về **`DC-01`** (khớp trực tiếp `Bonsai` + `Cắt tỉa & Tạo dáng`) và **`DC-02`** (vì có `Dùng chung` + `Cắt tỉa & Tạo dáng`). **Loại bỏ** `PB-BS01`, `DT-01`, `BT-01` (sai mục đích) và **loại bỏ** `DC-OLD` (đã ngừng kinh doanh).
- **Trường hợp 2:** Chọn `Loại cây = Hoa lan` + `Mục đích = Tưới nước & Phun sương` → Trả về **`BT-01`** (vì `Dùng chung` khớp với `Hoa lan` và có mục đích `Tưới nước & Phun sương`).
- **Trường hợp 3:** Chọn `Loại cây = Hoa lan` + `Mục đích = Thay đất & Cải tạo giá thể` → Không có sản phẩm nào thỏa mãn → Hiển thị thông báo không có kết quả và giữ nguyên hai giá trị đã chọn.

---

## 4. Quy tắc nghiệp vụ đặc thù cửa hàng sản phẩm chăm sóc cây cảnh

### 4.1. Quy tắc quản trị dữ liệu sản phẩm

| Mã quy tắc | Tên quy tắc | Mô tả chi tiết | Nguồn kế thừa |
| :--- | :--- | :--- | :--- |
| **`BR-PRD-01`** | **Tính duy nhất và bất biến của mã sản phẩm** | Mỗi sản phẩm có một `Mã sản phẩm` duy nhất (so sánh không phân biệt chữ hoa/thường sau khi `trim()`). Mã sản phẩm không được phép sửa đổi sau khi đã tạo. Sản phẩm khác quy cách đóng gói hoặc khác hạn sử dụng bắt buộc mang mã khác nhau. | `FR-04`, `A-03`, `A-05` |
| **`BR-PRD-02`** | **Tính hợp lệ của giá bán niêm yết** | `Giá bán` phải là số nguyên đồng lớn hơn `0` (`> 0 VND`); hệ thống từ chối lưu giá âm, bằng `0`, không phải số nguyên hoặc để trống. Kiểu lưu trữ và tính toán tiền tệ không sử dụng số thực dấu phẩy động nhị phân (`float`/`double`). | `FR-04`, `A-04` |
| **`BR-PRD-03`** | **Tính đầy đủ thuộc tính đặc thù cây cảnh** | Mọi sản phẩm đều phải thuộc một trong `04` nhóm hàng chuẩn (`Phân bón`, `Đất trồng`, `Bình tưới`, `Dụng cụ cắt tỉa`), có `Đơn vị bán` và `Quy cách đóng gói` rõ ràng theo đơn vị đóng gói/cái/bộ, đồng thời có ít nhất `01` `Loại cây phù hợp` và `01` `Mục đích chăm sóc` từ danh mục chuẩn hóa. | `FR-04`, `A-02`, `A-11`/`A-12` |

### 4.2. Quy tắc xử lý sản phẩm Ngừng kinh doanh & Bảo toàn lịch sử đơn hàng (`FR-04`, `BR-02`, `BR-08`)

| Mã quy tắc | Tên quy tắc | Mô tả chi tiết |
| :--- | :--- | :--- |
| **`BR-02`** | **Chặn sản phẩm ngừng kinh doanh trong giỏ hàng mới** | Giỏ hàng không được chứa sản phẩm đã `Ngừng kinh doanh`. Hệ thống phải thực hiện kiểm tra chặn tại **03 lớp**:<br>1. **Lớp hiển thị danh mục bán hàng (`FR-03` / `EX-04`):** Không hiển thị sản phẩm `Ngừng kinh doanh` trên giao diện tìm kiếm/lọc bán hàng của nhân viên và khách hàng.<br>2. **Lớp thêm vào giỏ hàng (`FR-07`):** Khi có yêu cầu thêm vào giỏ hàng, máy chủ truy vấn lại trạng thái hiện tại của sản phẩm; nếu là `Ngừng kinh doanh`, từ chối và báo rõ *"Sản phẩm [Mã – Tên] đã ngừng kinh doanh, không thể thêm vào giỏ"*.<br>3. **Lớp xác nhận bán hàng (`FR-09`):** Trước khi ghi nhận đơn hàng và trừ tồn kho, máy chủ kiểm tra lại trạng thái toàn bộ các dòng trong giỏ; nếu có sản phẩm vừa bị Quản lý chuyển sang `Ngừng kinh doanh` trong lúc đang nằm trong giỏ chờ thanh toán, giao dịch bị từ chối, không trừ tồn kho và yêu cầu người dùng loại bỏ mặt hàng đó khỏi giỏ. |
| **`BR-08`** | **Bảo toàn dữ liệu lịch sử đơn hàng cũ** | Đơn hàng đã ghi nhận phải lưu giữ nguyên vẹn thông tin để tra cứu lâu dài (`Mã sản phẩm`, `Tên sản phẩm`, `Quy cách`, `Đơn giá tại thời điểm bán`, `Số lượng`, `Thành tiền`), không bị thay đổi hay mất dữ liệu khi thông tin sản phẩm hiện tại (tên, giá bán, quy cách) bị chỉnh sửa hoặc khi sản phẩm chuyển sang `Ngừng kinh doanh`. |
| **`BR-PRD-04`** | **Cấm xóa cứng sản phẩm & Cơ chế mở bán lại** | Hệ thống **không cung cấp thao tác xóa vật lý (DELETE)** sản phẩm nhằm bảo toàn toàn vẹn tham chiếu khóa ngoại với đơn hàng cũ và lịch sử nhập kho (`FR-04`). Thay thế bằng chuyển trạng thái `Ngừng kinh doanh` (xóa mềm). Việc chuyển ngược lại `Đang kinh doanh` chỉ được phép khi sản phẩm vẫn thỏa đầy đủ quy tắc dữ liệu và hạn sử dụng hiện hành (`BR-PRD-06`). |

> **Giải đáp trực tiếp Câu hỏi 11 Mục 18 (*"Nếu một sản phẩm ngừng kinh doanh nhưng đã xuất hiện trong đơn hàng cũ, hệ thống xử lý thế nào?"*):**
> 1. **Không xóa bản ghi khỏi hệ thống (`FR-04`, `BR-PRD-04`):** Khi Quản lý ngừng bán mặt hàng đã có trong đơn hàng cũ, hệ thống chỉ chuyển trạng thái sang `Ngừng kinh doanh` chứ không xóa vật lý, nên liên kết dữ liệu giữa đơn hàng cũ, lịch sử nhập kho và sản phẩm không bị đứt gãy.
> 2. **Bảo toàn nguyên vẹn chứng từ lịch sử (`BR-08`, `FR-10`):** Dòng chi tiết đơn hàng (`Order Line`) đã lưu bản chụp thông tin tại thời điểm giao dịch (đơn giá lúc bán, số lượng, thành tiền, tên/mã sản phẩm). Khi người dùng có quyền tra cứu lại đơn hàng cũ ở `FR-12`, đơn hàng vẫn hiển thị chính xác tổng tiền và từng dòng hàng đã mua *(kèm nhãn nhận biết nếu sản phẩm hiện tại đã ngừng kinh doanh)*, đồng thời giá trị doanh thu/lịch sử không bao giờ bị sai lệch nếu giá sản phẩm từng thay đổi trước đó.
> 3. **Chặn phát sinh giao dịch mới (`BR-02`):** Sản phẩm ngừng kinh doanh được loại khỏi danh sách bán hàng và bị máy chủ từ chối khi thêm vào giỏ hàng mới hoặc khi xác nhận thanh toán nếu đã lỡ nằm sẵn trong giỏ từ trước. Tồn kho còn lại (nếu có) vẫn được giữ ở chế độ đọc để đối chiếu kiểm kê.

### 4.3. Quy tắc Hạn sử dụng sản phẩm chăm sóc cây cảnh (`A-05`, `A-06`)

> **Quy tắc đã chốt giữa `T00` và `T01` (`D3` — đã thống nhất qua `/grill-me` ngày 20/12/2026):** Nhóm **`Phân bón`** (`FERTILIZER`) bắt buộc quản lý `Hạn sử dụng`; nhóm **`Đất trồng`** (`SOIL`) **tùy chọn `Hạn sử dụng`** (bắt buộc kiểm tra hạn nếu có nhập đối với đất trộn hữu cơ/vi sinh; được phép để trống `null` `"Không áp dụng"` đối với giá thể vô cơ như **`Đất Akadama`**, Perlite, Pumice); nhóm **`Bình tưới`** và **`Dụng cụ cắt tỉa`** luôn có `expiryDate = null` (`"Không áp dụng"`).

| Mã quy tắc | Tên quy tắc | Mô tả chi tiết |
| :--- | :--- | :--- |
| **`BR-PRD-05`** | **Phân biệt hạn sử dụng theo nhóm hàng (`D3`)** | - **`Phân bón` (`FERTILIZER`):** Bắt buộc có `expiryDate` hợp lệ (`dd/MM/yyyy`). Cấm lưu hoặc mở bán nếu bỏ trống.<br>- **`Đất trồng` (`SOIL`):** Tùy chọn `expiryDate`. Nếu có nhập thì áp dụng đầy đủ ràng buộc kiểm tra hạn như `Phân bón`; nếu để trống (giá thể vô cơ như Akadama, Perlite, Pumice) thì lưu `null` và hiển thị `"Không áp dụng"`.<br>- **`Bình tưới` / `Dụng cụ cắt tỉa`:** Không áp dụng hạn sử dụng; tự động lưu `expiryDate = null` và hiển thị `"Không áp dụng"`. Tuyệt đối **không gán ngày giả** (như `31/12/2099`). |
| **`BR-PRD-06`** | **Kiểm tra hạn sử dụng khi thêm mới / mở bán lại** | Khi thêm mới trạng thái `Đang kinh doanh` hoặc mở bán lại từ `Ngừng kinh doanh`, nếu sản phẩm thuộc nhóm `Phân bón` hoặc thuộc nhóm `Đất trồng` **có nhập `expiryDate`**, thì `expiryDate` bắt buộc **`>= today`** (`UTC+7`, `Asia/Ho_Chi_Minh`). Nếu `expiryDate < today`, từ chối lưu trạng thái `Đang kinh doanh`. |
| **`BR-PRD-07`** | **Một mã = một hạn dùng, khóa bất biến & múi giờ chuẩn (`D4`, `D13`)** | Theo `A-05`, mỗi `Mã sản phẩm` quản lý tối đa `01` `Hạn sử dụng` hiện hành; lô mới có hạn khác bắt buộc tạo **mã mới**. Khi đã có `stock > 0` hoặc phát sinh `StockReceipt`/`BonsaiOrder`, **khóa không cho sửa `expiryDate`, `category`, `saleUnit`, `packagingSpec`**. Ngày hiện tại xác định theo múi giờ **`UTC+7` (`Asia/Ho_Chi_Minh`)**; bán hợp lệ đến hết `23:59:59` ngày `expiryDate` (`today <= expiryDate`). |
| **`BR-PRD-08`** | **Cơ chế xử lý khi sản phẩm hết hạn (`D4`)** | Khi `expiryDate != null` và bước sang ngày `today > expiryDate`:<br>1. **Tự động chuyển trạng thái dẫn xuất:** Tình trạng hạn sử dụng hiển thị **`Đã hết hạn`** (không xóa sản phẩm và không làm đổi lịch sử đơn cũ).<br>2. **Cảnh báo & xử lý tồn hết hạn:** Màn hình Quản lý gắn nhãn nổi bật *"Đã hết hạn"* để Quản lý chuyển sang **`Ngừng kinh doanh`** (giữ tồn chỉ đọc để kiểm kê) và **tạo mã sản phẩm mới cho lô hạn mới** (không sửa đè `expiryDate` trên mã đã có tồn/giao dịch); màn hình `/catalog` gắn nhãn *"Đã hết hạn – Không thể bán"* và vô hiệu hóa nút thêm vào giỏ.<br>3. **Chặn giao dịch ở máy chủ:** Chặn thêm vào giỏ (`FR-07`), chặn xác nhận đơn (`FR-09`) và chặn nhập thêm hàng (`FR-06`) kèm thông báo rõ *"Sản phẩm [Mã – Tên] đã hết hạn sử dụng ([dd/MM/yyyy]), không thể bán / nhập thêm"*. |

### 4.4. Quy tắc Lọc sản phẩm theo thuộc tính đặc thù (`EX-04`)

| Mã quy tắc | Tên quy tắc | Mô tả chi tiết |
| :--- | :--- | :--- |
| **`EX04-BR01`** | **Phép giao (`AND`) giữa các tiêu chí lọc** | Cho phép lọc chỉ theo `Loại cây phù hợp`, chỉ theo `Mục đích chăm sóc`, hoặc đồng thời cả hai. Khi chọn cả hai tiêu chí, sản phẩm trả về phải thỏa mãn **đồng thời cả hai điều kiện (`AND`)**. |
| **`EX04-BR02`** | **Quy tắc khớp giá trị `"Dùng chung"`** | Sản phẩm có gắn `"Dùng chung"` trong `Loại cây phù hợp` được xem là phù hợp với **mọi giá trị loại cây cụ thể** được chọn trong bộ lọc; tuy nhiên sản phẩm đó vẫn phải thỏa mãn điều kiện `Mục đích chăm sóc` (nếu có chọn) và từ khóa tìm kiếm (nếu có nhập). |
| **`EX04-BR03`** | **Đặt lại bộ lọc & Xử lý không có kết quả** | Khi xóa bộ lọc, danh sách trở về toàn bộ sản phẩm thuộc phạm vi quyền của màn hình hiện hành. Khi lọc không có kết quả phù hợp, hệ thống hiển thị thông báo rỗng rõ ràng, giữ nguyên các điều kiện lọc đã chọn để người dùng tự điều chỉnh, **không tự ý nới lỏng điều kiện**. |
| **`EX04-BR04`** | **Giới hạn trạng thái và ranh giới kiểm tra** | Kết quả lọc trên màn hình phục vụ bán hàng (`STAFF` hoặc `CUSTOMER`) chỉ trả về các sản phẩm `Đang kinh doanh`. Bộ lọc chỉ hỗ trợ thu hẹp tập hiển thị, **không thay thế** các bước kiểm tra tồn kho, hạn sử dụng (`BR-PRD-08`), trạng thái kinh doanh (`BR-02`) và phân quyền (`BR-09`) tại máy chủ. |
| **`EX04-BR05`** | **Kết hợp lọc `EX-04` với tìm kiếm `FR-03`** | Khi người dùng đồng thời nhập từ khóa tìm kiếm theo mã/tên (`FR-03`) và chọn tiêu chí lọc đặc thù (`EX-04`), kết quả phải thỏa mãn **phép giao (`AND`)** giữa điều kiện tìm kiếm từ khóa và điều kiện lọc thuộc tính. |

### 4.5. Bảng đối chiếu ánh xạ mã quy tắc nghiệp vụ (`BR`) giữa các tài liệu

Bản nháp đầu tiên của `T00` từng dùng `BR-03` và `BR-04` cho quy tắc sản phẩm. Bảng dưới đây lưu cách đối chiếu mã cũ. Các bản hiện hành dùng `BR-01`–`BR-10` cho quy tắc chung và `BR-PRD-*` cho quy tắc sản phẩm.

| Nội dung quy tắc nghiệp vụ | Đề bài gốc & Kế hoạch (`T01`/`T02`/`T03`) | Bản nháp cũ của `T00` | Chuẩn áp dụng trong `T01` |
| :--- | :--- | :--- | :--- |
| Sản phẩm ngừng kinh doanh không được đưa vào giỏ/bán | `BR-02` | `BR-02` | **`BR-02`** |
| Bảo toàn thông tin lịch sử đơn khi sản phẩm thay đổi/ngừng bán | `BR-08` | `BR-09` | **`BR-08`** |
| Kiểm soát phân quyền quản lý sản phẩm tại máy chủ | `BR-09` | `BR-10` | **`BR-09`** |
| Sản phẩm có hạn dùng không bán sau ngày hết hạn / thiếu hạn không mở bán | *(mở rộng theo đề tài)* | `BR-03` | **`BR-PRD-05` .. `BR-PRD-08`** |
| Cấm xóa cứng sản phẩm đã có trong giao dịch, dùng ngừng kinh doanh | `FR-04` | `BR-04` | **`BR-PRD-04`** |
| Quy tắc lọc `EX-04` (`AND`, `"Dùng chung"`, đặt lại, danh sách bán) | `EX-04` | `EX04-BR01`..`EX04-BR04` | **`EX04-BR01` .. `EX04-BR05`** |

---

## 5. Đặc tả chi tiết 02 Use Case

### 5.1. `UC-PRD-01` — Quản lý & Ngừng kinh doanh sản phẩm

*(Đáp ứng yêu cầu đặc tả chi tiết tối thiểu một luồng quản lý ở Mục 8.1)*

| Thành phần | Nội dung đặc tả |
| :--- | :--- |
| **Mã Use Case** | `UC-PRD-01` |
| **Tên Use Case** | Quản lý & Ngừng kinh doanh sản phẩm |
| **Yêu cầu liên quan** | `FR-04`, `FR-02`, `BR-02`, `BR-08`, `BR-09`, `BR-PRD-01`..`BR-PRD-08` |
| **Tác nhân chính** | Quản lý cửa hàng (`ACT-01`, vai trò `MANAGER`) |
| **Tác nhân phụ** | Không có *(hệ thống kiểm tra trạng thái ràng buộc với dữ liệu đơn hàng/tồn kho nội bộ)* |
| **Mô tả tóm tắt** | Cho phép Quản lý cửa hàng thêm mới sản phẩm chăm sóc cây cảnh kèm các thuộc tính đặc thù, cập nhật thông tin sản phẩm hiện có, chuyển sản phẩm sang trạng thái `Ngừng kinh doanh` (mà không làm mất lịch sử đơn hàng cũ) hoặc mở bán lại khi đủ điều kiện hợp lệ. |
| **Tiền điều kiện** | 1. Người dùng đã đăng nhập vào hệ thống (`FR-01`) với vai trò hợp lệ là Quản lý cửa hàng (`MANAGER`).<br>2. Hệ thống đã có sẵn danh mục giá trị chuẩn hóa cho `Nhóm hàng`, `Đơn vị bán`, `Loại cây phù hợp` và `Mục đích chăm sóc`. |
| **Hậu điều kiện** | - **Thành công:**<br>  - Trường hợp *Thêm mới*: Bản ghi sản phẩm mới được lưu bền vững; tồn kho ban đầu khởi tạo bằng `0`; sản phẩm xuất hiện trong danh mục tìm kiếm/lọc nếu ở trạng thái `Đang kinh doanh`.<br>  - Trường hợp *Cập nhật*: Thông tin mới của sản phẩm được lưu bền vững (giữ nguyên `Mã sản phẩm`); toàn bộ đơn hàng cũ trước đó vẫn giữ nguyên đơn giá/tên lịch sử (`BR-08`).<br>  - Trường hợp *Ngừng kinh doanh*: Trạng thái sản phẩm chuyển thành `Ngừng kinh doanh`; lịch sử đơn hàng cũ và tồn kho hiện tại được bảo toàn; sản phẩm bị loại khỏi danh sách bán hàng và bị chặn đưa vào giỏ hàng mới (`BR-02`).<br>- **Thất bại:** Dữ liệu danh mục sản phẩm không bị thay đổi; hệ thống hiển thị thông báo lỗi cụ thể giúp Quản lý sửa dữ liệu nhập. |

#### Luồng sự kiện chi tiết của `UC-PRD-01`

- **Luồng chính (Thêm mới sản phẩm nhóm có hạn sử dụng — `Phân bón` / `Đất trồng`):**
  1. Quản lý truy cập màn hình **Quản lý sản phẩm** và chọn chức năng **Thêm sản phẩm mới**.
  2. Máy chủ kiểm tra phiên đăng nhập và quyền `MANAGER` (`BR-09`), sau đó hiển thị biểu mẫu thêm sản phẩm kèm danh sách giá trị chuẩn hóa (`Nhóm hàng`, `Đơn vị bán`, `Loại cây phù hợp`, `Mục đích chăm sóc`).
  3. Quản lý nhập `Mã sản phẩm`, `Tên sản phẩm`, `Giá bán (VND)`, chọn `Nhóm hàng` (`Phân bón` hoặc `Đất trồng`), chọn `Đơn vị bán`, nhập `Quy cách đóng gói`, chọn một hoặc nhiều `Loại cây phù hợp` *(hoặc `"Dùng chung"`)*, chọn một hoặc nhiều `Mục đích chăm sóc`, nhập `Hạn sử dụng`, tùy chọn `Mô tả ngắn`, và giữ `Trạng thái kinh doanh` mặc định là `Đang kinh doanh`.
  4. Quản lý nhấn **Lưu sản phẩm**.
  5. Máy chủ kiểm tra tính hợp lệ của dữ liệu:
     - Chuẩn hóa `Mã sản phẩm` (`trim` + chữ hoa) và xác nhận mã chưa tồn tại trong cơ sở dữ liệu (`BR-PRD-01`).
     - Xác nhận `Tên sản phẩm`, `Quy cách đóng gói` hợp lệ; `Giá bán` là số nguyên đồng `> 0` (`BR-PRD-02`).
     - Xác nhận đã chọn đủ `Nhóm hàng`, `Đơn vị bán`, ít nhất `01` `Loại cây phù hợp` và `01` `Mục đích chăm sóc` (`BR-PRD-03`).
     - Xác nhận `Hạn sử dụng` (`D3`): bắt buộc và `expiryDate >= today` (`UTC+7`, `Asia/Ho_Chi_Minh`) với `Phân bón`; tùy chọn với `Đất trồng` (nếu có nhập thì phải `expiryDate >= today`); bắt buộc `null` với dụng cụ bền.
  6. Hệ thống lưu sản phẩm mới vào cơ sở dữ liệu và khởi tạo bản ghi tồn kho tương ứng với số lượng ban đầu là `0`.
  7. Hệ thống hiển thị thông báo thêm sản phẩm thành công *(kèm gợi ý có thể thực hiện nhập hàng ở `FR-06` để có tồn kho bán)* và chuyển về danh sách sản phẩm hoặc trang chi tiết sản phẩm.

- **Luồng thay thế (Alternative Flows):**
  - **`AF-1` — Cập nhật thông tin sản phẩm hiện có (tại Bước 1):**
    1. Quản lý chọn một sản phẩm trong danh sách và nhấn **Chỉnh sửa**.
    2. Hệ thống hiển thị biểu mẫu với dữ liệu hiện tại; trường `Mã sản phẩm` luôn **chỉ đọc**. Nếu sản phẩm đã có `stockQuantity > 0` hoặc đã phát sinh `StockReceipt`/`BonsaiOrder` (`D4`), 04 trường **`Nhóm hàng`, `Đơn vị bán`, `Quy cách đóng gói`, `Hạn sử dụng`** cũng được chuyển sang **chỉ đọc** và bị máy chủ khóa chống sửa.
    3. Quản lý thay đổi các thông tin được phép (`Tên sản phẩm`, `Giá bán`, `Loại cây phù hợp`, `Mục đích chăm sóc`, `Mô tả ngắn`; và 04 trường trên nếu chưa có tồn/giao dịch) và nhấn **Cập nhật**.
    4. Máy chủ kiểm tra hợp lệ như Bước 5 của Luồng chính *(bỏ qua kiểm tra trùng mã vì mã giữ nguyên; áp dụng đúng quy tắc HSD theo nhóm hàng hiện tại)* và lưu thay đổi.
    5. Hệ thống cập nhật sản phẩm mà không làm thay đổi thông tin đơn giá/tên trong các đơn hàng cũ (`BR-08`), thông báo cập nhật thành công.
  - **`AF-2` — Ngừng kinh doanh sản phẩm (tại Bước 1):**
    1. Quản lý chọn một sản phẩm đang ở trạng thái `Đang kinh doanh` và nhấn **Ngừng kinh doanh**.
    2. Hệ thống hiển thị hộp thoại xác nhận nêu rõ hệ quả: sản phẩm sẽ không còn bán được trong giỏ hàng mới nhưng vẫn giữ nguyên dữ liệu trong các đơn hàng cũ.
    3. Quản lý xác nhận đồng ý ngừng kinh doanh.
    4. Máy chủ kiểm tra quyền `MANAGER` và trạng thái hiện tại của sản phẩm, cập nhật `Trạng thái kinh doanh` thành `Ngừng kinh doanh` (`BR-PRD-04`), giữ nguyên bản ghi sản phẩm, lịch sử đơn cũ (`BR-08`) và tồn kho hiện tại.
    5. Hệ thống thông báo ngừng kinh doanh thành công và cập nhật trạng thái hiển thị trên danh sách quản lý.
  - **`AF-3` — Mở bán lại sản phẩm đã ngừng kinh doanh (tại Bước 1):**
    1. Quản lý lọc hoặc tìm sản phẩm có trạng thái `Ngừng kinh doanh` và chọn **Mở bán lại** (hoặc chỉnh trạng thái sang `Đang kinh doanh`).
    2. Máy chủ kiểm tra toàn bộ ràng buộc dữ liệu, đặc biệt nếu sản phẩm có `expiryDate != null` (`Phân bón` hoặc `Đất trồng` có hạn) thì bắt buộc `expiryDate >= today` (`UTC+7`, `Asia/Ho_Chi_Minh`); nếu đã hết hạn thì từ chối mở bán lại và hướng dẫn tạo mã SP mới (`A-05`/`D4`).
    3. Nếu hợp lệ, hệ thống chuyển trạng thái về `Đang kinh doanh` và thông báo thành công; sản phẩm xuất hiện trở lại trên màn hình bán hàng.
  - **`AF-4` — Thêm hoặc cập nhật dụng cụ bền không bắt buộc hạn sử dụng (tại Bước 3 của Luồng chính / `AF-1`):**
    1. Quản lý chọn `Nhóm hàng` là `Bình tưới` hoặc `Dụng cụ cắt tỉa`.
    2. Trường `Hạn sử dụng` trên giao diện chuyển sang trạng thái khóa nhập và hiển thị `"Không áp dụng"`.
    3. Máy chủ kiểm tra và tự động lưu `expiryDate = null` (`"Không áp dụng"`), tiếp tục các bước lưu như Luồng chính.

- **Luồng ngoại lệ (Exception Flows):**
  - **`EF-1` — Truy cập vượt quyền (tại Bước 2, Bước 5, hoặc bất kỳ request cập nhật nào):**
    - Nếu người dùng không có vai trò `MANAGER` (ví dụ `STAFF` truy cập URL trực tiếp hoặc gửi HTTP request thêm/sửa/ngừng kinh doanh), máy chủ từ chối xử lý (`403 Forbidden`), hiển thị thông báo không có quyền truy cập và không thay đổi dữ liệu (`BR-09`, `NFR-03`).
  - **`EF-2` — Trùng mã sản phẩm (tại Bước 5 của Luồng chính):**
    - Nếu `Mã sản phẩm` sau chuẩn hóa (`trim` + viết hoa) trùng với một sản phẩm đã có trong hệ thống (kể cả sản phẩm đang ở trạng thái `Ngừng kinh doanh`), máy chủ từ chối lưu, giữ nguyên dữ liệu người dùng vừa nhập trên biểu mẫu và hiển thị lỗi: *"Mã sản phẩm đã tồn tại, vui lòng nhập mã khác hoặc tạo mã riêng cho quy cách/lô mới"*.
  - **`EF-3` — Giá bán không hợp lệ hoặc thiếu trường bắt buộc (tại Bước 5 của Luồng chính / `AF-1`):**
    - Nếu `Giá bán <= 0`, không phải số nguyên đồng, hoặc bỏ trống trường bắt buộc (`Tên sản phẩm`, `Nhóm hàng`, `Đơn vị bán`, `Quy cách đóng gói`, `Loại cây phù hợp`, `Mục đích chăm sóc`), máy chủ từ chối lưu, đánh dấu rõ từng trường lỗi (*"Giá bán phải là số nguyên dương lớn hơn 0 VND"*, v.v.) và giữ nguyên biểu mẫu để sửa.
  - **`EF-4` — Vi phạm quy tắc hạn sử dụng hoặc khóa bất biến (`D3`, `D4`, tại Bước 5 của Luồng chính / `AF-1` / `AF-3`):**
    - Nếu `Phân bón` bỏ trống `Hạn sử dụng`, hoặc `Phân bón`/`Đất trồng` có nhập hạn nhưng sai định dạng hay `expiryDate < today` khi thêm mới/mở bán lại → từ chối lưu và báo rõ lỗi. Nếu cố gửi request sửa `expiryDate`, `category`, `saleUnit`, hoặc `packagingSpec` của sản phẩm đã có `stock > 0` hoặc giao dịch → từ chối (`400 Bad Request` / giữ nguyên dữ liệu gốc) và báo rõ phải tạo mã mới theo `A-05`.
  - **`EF-5` — Sản phẩm không tồn tại hoặc đã ở trạng thái Ngừng kinh doanh (tại `AF-1` / `AF-2`):**
    - Nếu sản phẩm không còn tồn tại trong hệ thống khi mở/gửi biểu mẫu → báo lỗi không tìm thấy sản phẩm (`404`).
    - Nếu thao tác Ngừng kinh doanh được gửi cho sản phẩm vốn đã ở trạng thái `Ngừng kinh doanh` (ví dụ do mở hai tab hoặc thao tác lặp) → hệ thống từ chối lặp thao tác và thông báo trạng thái hiện tại để tránh nhầm lẫn.
  - **`EF-6` — Gửi yêu cầu sửa `Mã sản phẩm` hoặc xóa cứng trái quy tắc (tại `AF-1` / `AF-2`):**
    - Nếu phát hiện tham số gửi lên cố tình thay đổi `Mã sản phẩm` hoặc gọi thao tác xóa cứng bản ghi sản phẩm, máy chủ từ chối xử lý và giữ nguyên mã/bản ghi gốc.

---

### 5.2. `UC-PRD-02` — Tìm kiếm & Lọc sản phẩm theo loại cây / mục đích chăm sóc

| Thành phần | Nội dung đặc tả |
| :--- | :--- |
| **Mã Use Case** | `UC-PRD-02` |
| **Tên Use Case** | Tìm kiếm & Lọc sản phẩm theo loại cây / mục đích chăm sóc |
| **Yêu cầu liên quan** | `FR-03`, `EX-04`, `BR-02`, `BR-09`, `BR-PRD-08`, `EX04-BR01`..`EX04-BR05` |
| **Tác nhân chính** | Nhân viên bán hàng (`ACT-02`, vai trò `STAFF` — chỉ đọc để tư vấn) hoặc khách hàng (`ACT-03`, vai trò `CUSTOMER` — tra cứu và mua hàng) |
| **Tác nhân phụ** | Quản lý cửa hàng (`ACT-01`, vai trò `MANAGER` — dùng cùng bộ tìm kiếm/lọc trên màn hình quản lý `/products`) |
| **Mô tả tóm tắt** | Cho phép người dùng xem danh mục sản phẩm, tìm kiếm theo mã hoặc tên sản phẩm, và lọc theo `Loại cây phù hợp`, `Mục đích chăm sóc`, `Nhóm hàng` (hoặc kết hợp cả tìm kiếm lẫn lọc) để tìm nhanh mặt hàng phù hợp phục vụ tư vấn (`STAFF`) hoặc tự mua hàng (`CUSTOMER`). |
| **Tiền điều kiện** | 1. Người dùng đã đăng nhập vào hệ thống (`FR-01`) với vai trò `CUSTOMER`, `STAFF` hoặc `MANAGER`.<br>2. Hệ thống đã có dữ liệu danh mục sản phẩm và các giá trị chuẩn hóa cho `Loại cây phù hợp`, `Mục đích chăm sóc`. |
| **Hậu điều kiện** | - **Thành công:** Danh sách hiển thị đúng các sản phẩm thỏa mãn toàn bộ điều kiện tìm kiếm/lọc và phạm vi quyền của vai trò đang đăng nhập; các điều kiện đang chọn được giữ lại trên thanh tìm kiếm/lọc; hiển thị rõ giá bán, quy cách, hạn sử dụng và tồn kho hiện tại ở chế độ đọc.<br>- **Thất bại / Không có kết quả:** Dữ liệu sản phẩm không thay đổi; hệ thống hiển thị thông báo không có kết quả phù hợp hoặc thông báo lỗi hợp lệ mà không làm mất tiêu chí người dùng đã nhập/chọn. |

#### Luồng sự kiện chi tiết của `UC-PRD-02`

- **Luồng chính (Người dùng tìm kiếm kết hợp lọc theo loại cây & mục đích chăm sóc tại màn hình bán hàng):**
  1. Người dùng truy cập màn hình **Danh mục sản phẩm / Bán hàng**.
  2. Máy chủ xác thực quyền truy cập và tải danh sách sản phẩm có trạng thái **`Đang kinh doanh`** (`EX04-BR04`), kèm thanh tìm kiếm (theo mã/tên) và bộ lọc dropdown đơn (**`Loại cây phù hợp`**, **`Mục đích chăm sóc`**, **`Nhóm hàng`** — `D6`).
  3. Người dùng nhập từ khóa vào ô tìm kiếm (ví dụ: `"kéo"` hoặc `"DC-"`) và/hoặc chọn `Loại cây phù hợp`, `Mục đích chăm sóc`, `Nhóm hàng`, rồi nhấn **Tìm kiếm / Áp dụng lọc**.
  4. Máy chủ tiếp nhận yêu cầu, chuẩn hóa từ khóa (`trim()`) và kiểm tra tính hợp lệ của các tham số lọc thuộc danh mục chuẩn hóa.
  5. Máy chủ thực hiện truy vấn tập sản phẩm theo các điều kiện kết hợp (`AND` — `EX04-BR01`, `EX04-BR05`):
     - Giới hạn chỉ lấy sản phẩm có trạng thái `Đang kinh doanh` (vì người dùng đang ở phạm vi bán hàng của `STAFF` hoặc `CUSTOMER`).
     - Nếu có từ khóa: khớp chuỗi con không phân biệt hoa/thường trên `Mã sản phẩm` hoặc `Tên sản phẩm`.
     - Nếu có chọn `Loại cây phù hợp`: khớp các sản phẩm có chứa loại cây đã chọn **HOẶC** có gắn giá trị `"Dùng chung"` (`EX04-BR02`).
     - Nếu có chọn `Mục đích chăm sóc`: khớp các sản phẩm có chứa mục đích chăm sóc đã chọn.
     - Nếu có chọn `Nhóm hàng`: khớp đúng `ProductCategory` đã chọn.
  6. Máy chủ kết hợp dữ liệu tồn kho hiện tại (`FR-05`, chỉ đọc) và tính động `Tình trạng hạn sử dụng` theo ngày **`UTC+7` (`Asia/Ho_Chi_Minh`)** (`BR-PRD-07`).
  7. Hệ thống trả về danh sách sản phẩm phù hợp, giữ nguyên từ khóa và giá trị lọc trên giao diện để đối chiếu; đánh dấu trực quan các sản phẩm đang hết tồn kho (`stockQuantity == 0`) hoặc `Đã hết hạn`. Với `CUSTOMER`, nút **Thêm vào giỏ** bị vô hiệu hóa đối với sản phẩm không thể bán; với `STAFF`, màn hình ở chế độ **chỉ đọc để tư vấn** (ẩn nút Thêm vào giỏ — `D15`).
  8. Người dùng xem thông tin sản phẩm. Riêng khách hàng (`CUSTOMER`) có thể chọn sản phẩm hợp lệ để chuyển tiếp sang thao tác thêm vào giỏ hàng (`FR-07`, thuộc `T02`).

- **Luồng thay thế (Alternative Flows):**
  - **`AF-1` — Chỉ tìm kiếm theo tên hoặc mã sản phẩm (`FR-03`, tại Bước 3):**
    1. Người dùng chỉ nhập từ khóa theo mã hoặc tên sản phẩm, để mặc định `"Tất cả"` ở hai bộ lọc thuộc tính.
    2. Máy chủ chỉ áp dụng điều kiện tìm kiếm theo mã/tên trong phạm vi `Đang kinh doanh` và trả về kết quả ở Bước 6–8.
  - **`AF-2` — Chỉ lọc theo một thuộc tính duy nhất (tại Bước 3):**
    1. Người dùng để trống ô tìm kiếm và chỉ chọn `Loại cây phù hợp` **hoặc** chỉ chọn `Mục đích chăm sóc`.
    2. Máy chủ áp dụng tiêu chí đơn lẻ đó (vẫn bao gồm `"Dùng chung"` nếu lọc theo `Loại cây phù hợp`) và trả về kết quả ở Bước 6–8.
  - **`AF-3` — Đặt lại / Xóa bộ lọc (`EX04-BR03`, tại Bước 3 hoặc sau Bước 7):**
    1. Người dùng nhấn nút **Xóa bộ lọc / Đặt lại**.
    2. Hệ thống xóa từ khóa tìm kiếm và đưa các bộ lọc về mặc định `"Tất cả"`, tải lại toàn bộ danh sách sản phẩm trong phạm vi quyền của màn hình hiện tại.
  - **`AF-4` — Quản lý tìm kiếm & lọc trên màn hình Quản lý danh mục (tại Bước 1–5):**
    1. Quản lý (`ACT-01`) mở màn hình **Quản lý sản phẩm**.
    2. Hệ thống hiển thị cả sản phẩm `Đang kinh doanh` và `Ngừng kinh doanh`, đồng thời cung cấp thêm bộ lọc phụ theo `Trạng thái kinh doanh` và `Nhóm hàng`.
    3. Quản lý có thể kết hợp từ khóa `FR-03`, bộ lọc `EX-04`, `Nhóm hàng` và `Trạng thái kinh doanh` để tra cứu phục vụ quản trị danh mục.
  - **`AF-5` — Xem chi tiết sản phẩm từ kết quả tìm kiếm/lọc (tại Bước 8):**
    1. Người dùng chọn một sản phẩm trong bảng kết quả để xem trang/khung chi tiết.
    2. Hệ thống kiểm tra quyền truy cập đối với sản phẩm đó (**nếu là `STAFF` hoặc `CUSTOMER` mà truy cập trực tiếp `GET /catalog/{id}` của sản phẩm `Ngừng kinh doanh` → trả `404 Not Found` (`error/404.html`)** theo `D6`), sau đó hiển thị đầy đủ thông tin thuộc tính, mô tả ngắn, hạn sử dụng và tồn kho.

- **Luồng ngoại lệ (Exception Flows):**
  - **`EF-1` — Không có kết quả lọc / tìm kiếm (`EX04-BR03`, tại Bước 5–7):**
    - Nếu không có sản phẩm nào thỏa mãn tổ hợp điều kiện tìm kiếm/lọc, hệ thống hiển thị danh sách trống kèm thông báo rõ ràng (*"Không tìm thấy sản phẩm nào phù hợp với tiêu chí đã chọn"*), **giữ nguyên** từ khóa và các giá trị lọc đang chọn để người dùng chủ động chỉnh sửa hoặc nhấn Đặt lại.
  - **`EF-2` — Tìm kiếm mã/tên sản phẩm đã `Ngừng kinh doanh` ở màn hình bán hàng (`BR-02`, `EX04-BR04`, tại Bước 5):**
    - Khi người dùng (`STAFF` hoặc `CUSTOMER`) nhập đúng mã hoặc tên của một sản phẩm đã chuyển sang `Ngừng kinh doanh`, truy vấn bán hàng tự động loại bỏ sản phẩm đó khỏi kết quả trả về (rơi vào `EF-1` nếu không còn mặt hàng nào khác khớp). Nếu có yêu cầu đưa mã ngừng kinh doanh vào giỏ hàng qua đường dẫn trực tiếp, máy chủ từ chối và thông báo sản phẩm đã ngừng kinh doanh.
  - **`EF-3` — Sản phẩm khớp bộ lọc nhưng `Đã hết hạn` hoặc `Hết tồn kho` (tại Bước 6–8):**
    - Sản phẩm `Đang kinh doanh` nhưng đã quá hạn sử dụng (`BR-PRD-08`) hoặc có `stockQuantity == 0` vẫn có thể được hiển thị trong danh mục tra cứu nhưng phải gắn nhãn cảnh báo rõ (*"Đã hết hạn – Không thể bán"* hoặc *"Hết hàng"*). Đối với `CUSTOMER`, vô hiệu hóa thao tác thêm vào giỏ (nếu cố gửi yêu cầu thêm vào giỏ hàng, máy chủ từ chối kèm lý do cụ thể). Đối với `STAFF`, màn hình luôn ở chế độ chỉ đọc để tư vấn (`D15`).
  - **`EF-4` — Tham số lọc trên URL không hợp lệ (tại Bước 4):**
    - Nếu người dùng sửa tham số query URL thành giá trị `Loại cây phù hợp` hoặc `Mục đích chăm sóc` không nằm trong danh mục chuẩn hóa, máy chủ từ chối áp dụng điều kiện sai (bỏ qua kèm cảnh báo hoặc báo lỗi đầu vào không hợp lệ), không gây lỗi hệ thống `500`.
  - **`EF-5` — Chưa đăng nhập hoặc hết phiên làm việc (tại Bước 2 hoặc Bước 4):**
    - Hệ thống chặn truy cập và chuyển hướng về trang đăng nhập (`FR-01`).

---

## 6. Ma trận truy vết & Kịch bản kiểm thử đề xuất

Bảng sau liên kết yêu cầu nghiệp vụ, quy tắc, Use Case và các ca kiểm thử tối thiểu cần cài đặt ở giai đoạn Kiểm thử (đáp ứng Mục 10.2 & Mục 12.2):

| Mã TC | Mô tả kịch bản kiểm thử | Yêu cầu / BR liên quan | Use Case / Luồng | Kết quả mong đợi |
| :--- | :--- | :--- | :--- | :--- |
| `TC-PRD-01` | Quản lý thêm mới sản phẩm nhóm `Phân bón` với đủ thuộc tính đặc thù và hạn sử dụng trong tương lai | `FR-04`, `BR-PRD-01..06` | `UC-PRD-01` (Chính) | Lưu thành công, tồn kho khởi tạo `= 0`, trạng thái `Đang kinh doanh` |
| `TC-PRD-02` | Quản lý thêm mới sản phẩm nhóm `Bình tưới` hoặc `Dụng cụ cắt tỉa` | `FR-04`, `BR-PRD-05` | `UC-PRD-01` (`AF-4`) | Lưu thành công với `expiryDate = null`, hiển thị `"Không áp dụng"` |
| `TC-PRD-03` | Quản lý thêm sản phẩm bị trùng `Mã sản phẩm` (kể cả khác hoa/thường hoặc trùng mã đang `Ngừng kinh doanh`) | `FR-04`, `BR-PRD-01` | `UC-PRD-01` (`EF-2`) | Từ chối lưu, báo lỗi trùng mã, giữ nguyên dữ liệu form |
| `TC-PRD-04` | Quản lý thêm/sửa sản phẩm với `Giá bán <= 0` hoặc bỏ trống quy cách / loại cây / mục đích | `FR-04`, `BR-PRD-02`, `BR-PRD-03` | `UC-PRD-01` (`EF-3`) | Từ chối lưu, báo lỗi chi tiết tại từng trường không hợp lệ |
| `TC-PRD-05` | Thêm `Phân bón` thiếu hạn / hạn quá khứ (`< today`); thêm `Đất trồng` giá thể vô cơ (`Akadama`) bỏ trống `expiryDate` | `FR-04`, `BR-PRD-05`, `BR-PRD-06` | `UC-PRD-01` (`EF-4`) | `Phân bón` bị từ chối; `Đất trồng` không nhập hạn lưu thành công (`null` / `"Không áp dụng"`) |
| `TC-PRD-06` | Quản lý cập nhật tên và giá bán sản phẩm đã có đơn cũ; thử sửa `expiryDate`/`category`/`saleUnit`/`packagingSpec` khi đã có tồn `> 0` hoặc giao dịch (`D4`) | `FR-04`, `BR-08`, `BR-PRD-07` | `UC-PRD-01` (`AF-1`, `EF-4`) | Cho phép đổi tên/giá (đơn cũ giữ nguyên); **chặn sửa 4 trường khóa bất biến** |
| `TC-PRD-07` | Quản lý ngừng kinh doanh SP đã có trong đơn cũ; `STAFF` hoặc `CUSTOMER` tìm, gõ trực tiếp `GET /catalog/{id}` hoặc thử thêm vào giỏ | `FR-04`, `BR-02`, `BR-08`, `D6` | `UC-PRD-01` (`AF-2`), `UC-PRD-02` (`AF-5`, `EF-2`) | Đơn cũ nguyên vẹn; màn hình bán ẩn SP; `GET /catalog/{id}` trả **`404 Not Found`**; máy chủ chặn thêm giỏ/thanh toán |
| `TC-PRD-08` | Sản phẩm `Phân bón` bước sang ngày sau `expiryDate` (`UTC+7`, `Asia/Ho_Chi_Minh`); thử thêm vào giỏ / xác nhận đơn | `BR-PRD-07`, `BR-PRD-08` | `UC-PRD-02` (`EF-3`) | Gắn nhãn `"Đã hết hạn"`, vô hiệu hóa & máy chủ từ chối bán |
| `TC-PRD-09` | Nhân viên tìm kiếm theo một phần `Mã sản phẩm` hoặc `Tên sản phẩm` không phân biệt hoa/thường (có khoảng trắng thừa) | `FR-03` | `UC-PRD-02` (`AF-1`) | Trả về đúng các sản phẩm `Đang kinh doanh` chứa từ khóa sau khi `trim()` |
| `TC-PRD-10` | Nhân viên lọc kết hợp `Loại cây = Bonsai` + `Mục đích = Cắt tỉa & Tạo dáng` + `Nhóm hàng` (có sản phẩm `"Dùng chung"`); thử gán `"Dùng chung"` kèm `"Bonsai"` khi tạo SP | `EX-04`, `EX04-BR01`, `EX04-BR02`, `D6` | `UC-PRD-02` (Chính) | Lọc trả đúng SP `Bonsai` và `"Dùng chung"` thỏa cả mục đích & nhóm hàng; từ chối gán `"Dùng chung"` lẫn loại cây cụ thể |
| `TC-PRD-11` | Nhân viên lọc tổ hợp không có sản phẩm nào thỏa mãn, sau đó bấm `Đặt lại` | `EX-04`, `EX04-BR03` | `UC-PRD-02` (`EF-1`, `AF-3`) | Báo không có kết quả và giữ nguyên tiêu chí; bấm `Đặt lại` khôi phục toàn bộ danh sách đang bán |
| `TC-PRD-12` | Nhân viên (`STAFF`) gửi HTTP request trực tiếp tới chức năng Thêm / Sửa / Ngừng kinh doanh sản phẩm | `FR-02`, `BR-09`, `NFR-03` | `UC-PRD-01` (`EF-1`) | Máy chủ từ chối (`403 Forbidden`), dữ liệu sản phẩm không đổi |

---

## 7. Đầu mối bàn giao & Các điểm cần đồng bộ ở các Task sau

### 7.1. Bàn giao cho các Task tiếp theo
- **Cho `T02` (Hùng — Tồn kho, Giỏ hàng, Bán hàng & Voucher):**
  - Hợp đồng kiểm tra sản phẩm trước khi thêm vào giỏ (`FR-07`) và xác nhận bán hàng (`FR-09`): bắt buộc xác minh đồng thời `status == ACTIVE` (`BR-02`) và chưa hết hạn sử dụng theo ngày **`UTC+7` (`Asia/Ho_Chi_Minh`)** (`BR-PRD-07`, `BR-PRD-08`).
  - Đơn hàng thành công (`FR-10`) phải chụp lưu thông tin lịch sử (`productCode`, `productName`, `packagingSpec`, `unitPriceAtSale`, `quantity`) để tách biệt với thay đổi danh mục về sau (`BR-08`).
  - `BR-02` chỉ áp dụng cho luồng mua hàng của `CUSTOMER`; `STAFF` chỉ xem `/catalog` (chỉ đọc) để tư vấn khách.
- **Cho `T03` (Vương — Tài khoản, Phân quyền & Tra cứu đơn):**
  - Mọi route/hành động quản trị sản phẩm (`FR-04`) bảo vệ chặt chẽ bằng vai trò `MANAGER` ở máy chủ (`BR-09`).
  - Màn hình tra cứu đơn hàng (`FR-12`) đọc được các đơn chứa sản phẩm đã chuyển sang `Ngừng kinh doanh` (gợi ý hiển thị nhãn phụ trạng thái hiện tại để người xem phân biệt).
- **Cho `T04` & `T07` (Dương — UML & Thiết kế lớp):**
  - Use Case Diagram tổng thể ánh xạ trực tiếp `UC-PRD-01` (quản lý sản phẩm) và `UC-PRD-02` (xem/tìm kiếm, với lọc `EX-04` có quan hệ `<<extend>>`).
  - Analysis Class Diagram mô hình hóa thực thể `Sản phẩm chăm sóc cây cảnh` cùng các danh mục/giá trị đặc thù và ranh giới kế thừa/mở rộng từ `Salespoint Catalog` (`Product`).

### 7.2. Trạng thái các điểm đồng bộ sau phiên thống nhất khách hàng (`/grill-me`, 20/12/2026)
1. **Đồng bộ mã quy tắc `BR-01..BR-10`:** Đã chốt dùng hệ mã `BR-01..BR-10` + `BR-PRD-*` xuyên suốt `TASK-1`, `T01`–`T08`.
2. **Quy tắc hạn sử dụng cho nhóm `Đất trồng` (`D3` — ĐÃ CHỐT):** `Phân bón` bắt buộc `expiryDate`; `Đất trồng` **tùy chọn** (`null` = `"Không áp dụng"` cho giá thể vô cơ như Akadama); dụng cụ bền luôn `null`.
3. **Danh mục giá trị chuẩn hóa (`D6` — ĐÃ CHỐT):** Chốt bộ 7 `PlantType` (`"Dùng chung"` loại trừ lẫn nhau) và 6 `CarePurpose` tại Mục 2.2.

---

## 8. Bảng kiểm tra Tiêu chí chấp nhận (`T01`)

| STT | Tiêu chí chấp nhận trong Kế hoạch `T01` | Vị trí đáp ứng trong tài liệu | Trạng thái |
| :---: | :--- | :--- | :---: |
| 1 | Đặc tả đầy đủ `FR-03`, `FR-04`, `EX-04` kèm toàn bộ thuộc tính đặc thù của cửa hàng sản phẩm chăm sóc cây cảnh | Mục 2.1, Mục 2.2, Mục 2.3 và Mục 3.1 – 3.3 | Đạt |
| 2 | Xây dựng quy tắc ngừng kinh doanh (`FR-04`, `BR-02`), bảo toàn đơn hàng cũ (`BR-08`, Câu hỏi 11 Mục 18) và quy tắc hạn sử dụng (phân biệt hàng có hạn vs dụng cụ bền, xử lý hết hạn) | Mục 4.1, Mục 4.2 *(kèm khối giải đáp Câu 11 Mục 18)* và Mục 4.3 | Đạt |
| 3 | Có đủ 02 bảng đặc tả Use Case chi tiết, mỗi Use Case có tác nhân, tiền/hậu điều kiện, luồng chính, luồng thay thế và đầy đủ luồng ngoại lệ *(trùng mã, giá bán không hợp lệ, sản phẩm ngừng kinh doanh, không có kết quả lọc)* | Mục 5.1 (`UC-PRD-01`: `EF-1`..`EF-6`) và Mục 5.2 (`UC-PRD-02`: `EF-1`..`EF-5`) | Đạt |
