<!-- Tự sinh bởi docs/index/docs-index.mjs — không sửa tay. Chạy `node docs/index/docs-index.mjs build` sau khi cập nhật tài liệu. -->
# Sổ cái mã định danh chuẩn (`ids.md`)

Tọa độ dùng ký hiệu ngắn `ROLE:Lstart-Lend` — gọi `read_file` đúng khoảng dòng hoặc `node docs/index/docs-index.mjs lookup "<mã>"`. Quay lại [INDEX.md](INDEX.md).
Khóa tệp: `SDD` `docs/SDD_BonsaiCare.md` · `SRS` `docs/SRS_BonsaiCare.md` · `T00` `docs/requirements/T00_boi_canh_va_pham_vi.md` · `T01` `docs/requirements/T01_phan_tich_yeu_cau_va_use_case_san_pham.md` · `T02` `docs/requirements/T02_phan_tich_yeu_cau_ton_kho_ban_hang_voucher.md` · `T03` `docs/requirements/T03_phan_tich_yeu_cau_tai_khoan_phan_quyen_tra_cuu_nfr.md` · `T08` `docs/reports/T08_review_cheo_va_chot_ho_so_yeu_cau_thiet_ke.md`.

## 1. Tác nhân & Giả định (`ACT`, `A`)

| Mã | Tóm tắt | Chính | Chi tiết |
| :--- | :--- | :--- | :--- |
| `ACT-01` | Quản lý cửa hàng (MANAGER): Quản tr… | `SRS:L67` | `T00:L44` |
| `ACT-02` | Nhân viên bán hàng (STAFF): Tra cứu… | `SRS:L68` | `T00:L45` |
| `ACT-03` | Khách hàng (CUSTOMER): Tra cứu danh… | `SRS:L69` | `T00:L46` |
| `A-01` | Một cửa hàng, một kho logic duy nhất | `SRS:L91` | `T00:L111` |
| `A-02` | Bán theo đơn vị nguyên đóng gói/cái | `SRS:L92` | `T00:L112` |
| `A-03` | Khác quy cách đóng gói phải tạo mã… | `SRS:L93` | `T00:L113` |
| `A-04` | Giá bán bằng VND, số nguyên đồng > 0 | `SRS:L94` | `T00:L114` |
| `A-05` | Phân bón bắt buộc hạn dùng, Đất trồ… | `SRS:L95` | `T00:L115` |
| `A-06` | Ngày hạn dùng là ngày cuối được bán… | `SRS:L96` | `T00:L116` |
| `A-07` | STAFF thuần và CUSTOMER chỉ xem đơn… | `SRS:L97` | `T00:L117` |
| `A-08` | Thanh toán mô phỏng 05 phương thức… | `SRS:L98` | `T00:L118` |
| `A-09` | Lưu bền vững bằng H2 file/MySQL kèm… | `SRS:L99` | `T00:L119` |
| `A-10` | Không giữ chỗ tồn kho khi chỉ thêm… | `SRS:L100` | `T00:L120` |
| `A-11` | Không xóa cứng sản phẩm đã phát sin… | `SRS:L101` | `T00:L121` |
| `A-12` | 7 loại cây (GENERAL độc lập), 6 mục… | `SRS:L102` | `T00:L122` |

## 2. Yêu cầu chức năng & mở rộng (`FR`, `EX`)

| Mã | Tóm tắt | SRS | T01–T03 |
| :--- | :--- | :--- | :--- |
| `FR-01` | Tiếp nhận và kiểm tra đăng ký khách… | `SRS:L114-119` | `T03:L91-133` |
| `FR-02` | Hiển thị giao diện theo vai trò | `SRS:L120-121` | `T03:L134-171` |
| `FR-03` | Phạm vi xem danh mục theo vai trò | `SRS:L127-129` | `T01:L81-99` |
| `FR-04` | Thêm mới sản phẩm | `SRS:L130-133` | `T01:L100-132` |
| `FR-05` | Tra cứu và lọc tồn kho cho quản lý | `SRS:L134-135` | `T02:L164-173` |
| `FR-06` | Nhập thêm hàng và lưu phiếu nhập ng… | `SRS:L136-138` | `T02:L174-194` |
| `FR-07` | Quản lý phiên giỏ hàng và giới hạn… | `SRS:L144-147` | `T02:L195-214` |
| `FR-08` | Tính và hiển thị chi tiết giá trên… | `SRS:L148-149` | `T02:L215-230` |
| `FR-09` | Chọn phương thức thanh toán theo kê… | `SRS:L155-159` | `T02:L265-291` |
| `FR-10` | Lưu đơn hàng và bản chụp dòng hàng,… | `SRS:L160-161` | `T02:L292-304` |
| `FR-11` | Kiểm tra tồn kho toàn đơn (toàn bộ… | `SRS:L162-164` | `T02:L305-315` |
| `FR-12` | Xem danh sách đơn hàng theo quyền v… | `SRS:L165-168` | `T03:L172-219` |
| `EX-04` | Lọc sản phẩm kết hợp nhiều tiêu chí | `SRS:L174-176` | `T01:L133-172` |
| `EX-05` | Quản lý cấu hình voucher | `SRS:L177-180` | `T02:L231-264` |

## 3. Ca sử dụng (`UC`)

| Mã | Tên ca sử dụng | SRS §7 | T01–T03 |
| :--- | :--- | :--- | :--- |
| `UC-AUT-01` | Đăng nhập và đăng xuất | `SRS:L304-319` | `T03:L299-357` |
| `UC-AUT-02` | Đăng ký tài khoản khách hàng | `SRS:L320-335` | `T03:L358-401` |
| `UC-PRD-01` | Quản lý sản phẩm | `SRS:L336-351` | `T01:L234-302` |
| `UC-PRD-02` | Tìm và lọc sản phẩm | `SRS:L352-369` | `T01:L303-364` |
| `UC-INV-01` | Nhập hàng và xem phiếu nhập | `SRS:L370-385` | `T02:L521-578` |
| `UC-VCH-01` | Quản lý khuyến mãi | `SRS:L386-401` | `T02:L231-264` |
| `UC-SAL-01` | Bán hàng tại quầy / Khách hàng mua hà… | `SRS:L402-417` | `T02:L467-520` |
| `UC-ORD-01` | Tra cứu đơn hàng | `SRS:L418-435` | `T03:L402-464` |

## 4. Quy tắc nghiệp vụ (`BR`, `BR-PRD`, `EX04-BR`, `EX05-BR`, `PAY-BR`)

| Mã | Tên / Tóm tắt | Chính | Chi tiết |
| :--- | :--- | :--- | :--- |
| `BR-01` | Số lượng trong giỏ hàng (FR-07) và… | `SRS:L188` | `T02:L324` |
| `BR-02` | Không được bán sản phẩm đã ngừng ki… | `SRS:L189` | `T02:L325` |
| `BR-03` | Giá bán niêm yết (> 0) và số lượng… | `SRS:L190` | `T02:L326` |
| `BR-04` | Tổng tiền, thành tiền dòng, giảm gi… | `SRS:L191` | `T02:L327` |
| `BR-05` | Phải kiểm tra tồn kho khả dụng cho… | `SRS:L192` | `T02:L328` |
| `BR-06` | Thiếu tồn ở bất kỳ dòng nào phải từ… | `SRS:L193` | `T02:L329` |
| `BR-07` | Chỉ đơn hoàn tất (COMPLETED) mới tr… | `SRS:L194` | `T02:L330` |
| `BR-08` | Đơn đã lưu giữ bất biến bản chụp dò… | `SRS:L195` | `T02:L331` |
| `BR-09` | Kiểm soát phân quyền máy chủ 3 lớp… | `SRS:L196` | `T02:L332`, `T03:L222-259` |
| `BR-10` | Vòng đời đơn hàng dùng OrderStatus… | `SRS:L197` | `T02:L333` |
| `BR-PRD-01` | Tính duy nhất và bất biến của mã sả… | `T01:L179` | — |
| `BR-PRD-02` | Tính hợp lệ của giá bán niêm yết | `T01:L180` | — |
| `BR-PRD-03` | Tính đầy đủ thuộc tính đặc thù cây… | `T01:L181` | — |
| `BR-PRD-04` | Cấm xóa cứng sản phẩm & Cơ chế mở b… | `T01:L189` | — |
| `BR-PRD-05` | Phân biệt hạn sử dụng theo nhóm hàn… | `T01:L202` | — |
| `BR-PRD-06` | Kiểm tra hạn sử dụng khi thêm mới /… | `T01:L203` | — |
| `BR-PRD-07` | Một mã = một hạn dùng, khóa bất biế… | `T01:L204` | — |
| `BR-PRD-08` | Cơ chế xử lý khi sản phẩm hết hạn (… | `T01:L205` | — |
| `EX04-BR01` | Phép giao (AND) giữa các tiêu chí l… | `T01:L211` | — |
| `EX04-BR02` | Quy tắc khớp giá trị "Dùng chung" | `T01:L212` | — |
| `EX04-BR03` | Đặt lại bộ lọc & Xử lý không có kết… | `T01:L213` | — |
| `EX04-BR04` | Giới hạn trạng thái và ranh giới ki… | `T01:L214` | — |
| `EX04-BR05` | Kết hợp lọc EX-04 với tìm kiếm FR-03 | `T01:L215` | — |
| `EX05-BR01` | Tối đa 01 voucher, hỗ trợ xếp chồng… | `T02:L347` | — |
| `EX05-BR02` | Hai loại giảm giá được hỗ trợ (Disc… | `T02:L348` | — |
| `EX05-BR03` | Thuộc tính bắt buộc, chuẩn hóa mã &… | `T02:L349` | — |
| `EX05-BR04` | Điều kiện hợp lệ & Kiểm tra lại lúc… | `T02:L350` | — |
| `EX05-BR05` | Công thức tính giảm giá, chặn âm &… | `T02:L351` | — |
| `EX05-BR06` | Thông báo lỗi rõ ràng & Đánh giá lạ… | `T02:L352` | — |
| `EX05-BR07` | Lưu bản chụp bất biến trong đơn hàng | `T02:L353` | — |
| `EX05-BR08` | Giới hạn phạm vi nghiệp vụ voucher | `T02:L354` | — |
| `PAY-BR01` | 05 phương thức thanh toán mock tách… | `T02:L398` | — |
| `PAY-BR02` | Ràng buộc đầu vào đặc thù từng phươ… | `T02:L399` | — |
| `PAY-BR03` | An toàn dữ liệu thẻ (NFR-02) | `T02:L400` | — |
| `PAY-BR04` | Tách lỗi nhập liệu / sai kênh khỏi… | `T02:L401` | — |
| `PAY-BR05` | Chốt đơn & ánh xạ PaymentStatus khi… | `T02:L402` | — |
| `PAY-BR06` | Bất biến bản chụp thanh toán (BR-08) | `T02:L403` | — |

## 5. Yêu cầu phi chức năng (`NFR`)

| Mã | Tóm tắt | SRS | T03 |
| :--- | :--- | :--- | :--- |
| `NFR-01` | Khả dụng & Giao diện rõ ràng Giao d… | `SRS:L249` | `T03:L285` |
| `NFR-02` | Bảo mật xác thực, Mật khẩu & An toà… | `SRS:L250` | `T03:L286` |
| `NFR-03` | Kiểm soát truy cập phía máy chủ Mọi… | `SRS:L251` | `T03:L287` |
| `NFR-04` | Nhất quán & Bền vững dữ liệu Bảo to… | `SRS:L252` | `T03:L288` |
| `NFR-05` | Kiến trúc MVC tinh gọn & Khả năng b… | `SRS:L253` | `T03:L289` |
| `NFR-06` | Khả năng cài đặt & Tài liệu hướng d… | `SRS:L254` | `T03:L290` |
| `NFR-07` | Khả năng kiểm thử & Bao phủ nghiệp… | `SRS:L255` | `T03:L291` |

## 6. Quyết định đã chốt (`D1`–`D17`) & `ADR-01`–`ADR-09`

| Mã | Chủ đề | Nguồn |
| :--- | :--- | :--- |
| `D1` | Phạm vi & tách vai trò | `T08:L58` |
| `D2` | Phạm vi đơn STAFF & tài khoản mẫu | `T08:L59` |
| `D3` | Hạn sử dụng nhóm SOIL | `T08:L60` |
| `D4` | Khóa bất biến & hàng hết hạn | `T08:L61` |
| `D5` | Nhập hàng FR-06 | `T08:L62` |
| `D6` | Danh mục & bộ lọc EX-04 | `T08:L63` |
| `D7` | Phạm vi EX-05 | `T08:L64` |
| `D8` | OrderThresholdPolicy trong DB & biên Vo… | `T08:L65` |
| `D9` | Đơn CANCELED khi thanh toán thất bại | `T08:L66` |
| `D10` | Chặn vượt tồn & đổi giá giữa chừng | `T08:L67` |
| `D11` | UX checkout, PRG & mã chứng từ | `T08:L68` |
| `D12` | Kiến trúc tinh gọn | `T08:L69` |
| `D13` | NFR múi giờ, định dạng & Bootstrap 5 | `T08:L70` |
| `D14` | Khách hàng tự mua trên ứng dụng | `T08:L72-79` |
| `D15` | 04 phương thức thanh toán mô phỏng theo… | `T08:L80-90` |
| `D16` | Khách hàng tự đăng ký tài khoản (CUSTOM… | `T08:L91-100` |
| `D17` | Khôi phục quyền bán tại quầy cho STAFF,… | `T08:L101-110` |
| `ADR-01` | Modular Monolith Spring Boot MVC + Tái… | `SDD:L904` |
| `ADR-02` | Tách chặt vai trò MANAGER / STAFF / CUS… | `SDD:L905` |
| `ADR-03` | Tự đăng ký CUSTOMER gán cứng vai trò &… | `SDD:L906` |
| `ADR-04` | Xóa mềm INACTIVE, Hạn dùng theo nhóm &… | `SDD:L907` |
| `ADR-05` | Khuyến mãi EX-05 bằng Decorator + Templ… | `SDD:L908` |
| `ADR-06` | 05 Phương thức thanh toán mô phỏng tách… | `SDD:L909` |
| `ADR-07` | Single Transaction, PESSIMISTIC_WRITE c… | `SDD:L910` |
| `ADR-08` | Bản chụp bất biến (OrderItemSnapshot, C… | `SDD:L911` |
| `ADR-09` | H2 File / MySQL 8+, tắt open-in-view, U… | `SDD:L912` |

## 7. Khoảng cách mã nguồn (`GAP-01`–`GAP-09`)

| Mã | Mục tiêu cài đặt | SDD |
| :--- | :--- | :--- |
| `GAP-01` | Thêm /register vào permitAll() (kèm CSR… | `SDD:L888` |
| `GAP-02` | Bật @EnableMethodSecurity và gắn @PreAu… | `SDD:L889` |
| `GAP-03` | Cài đặt OrderQueryService kiểm tra quyề… | `SDD:L890` |
| `GAP-04` | Giới hạn /h2-console/ chỉ khi profile d… | `SDD:L891` |
| `GAP-05` | Thêm AuthController, auth/register.html… | `SDD:L892` |
| `GAP-06` | Đặt server.servlet.session.timeout: 30m… | `SDD:L893` |
| `GAP-07` | Cài đặt BusinessRuleException, toàn bộ… | `SDD:L894` |
| `GAP-08` | Tích hợp Bootstrap 5 (+ style.css tối t… | `SDD:L895` |
| `GAP-09` | Đổi sang open-in-view: false; gọi TimeZ… | `SDD:L896` |

## 8. Nhóm kiểm thử dự kiến (`TC-*`, tổng 88 ca)

| Nhóm | Khoảng mã | SL | Nguồn |
| :--- | :--- | :-: | :--- |
| `TC-PRD-*` | `TC-PRD-01`..`TC-PRD-12` | 12 | `T01:L371-382` |
| `TC-INV-*` | `TC-INV-01`..`TC-INV-07` | 7 | `T02:L587-593` |
| `TC-SAL-*` | `TC-SAL-01`..`TC-SAL-10` | 10 | `T02:L599-608` |
| `TC-CUS-*` | `TC-CUS-01`..`TC-CUS-03` | 3 | `T02:L609-611` |
| `TC-VCH-*` | `TC-VCH-01`..`TC-VCH-11` | 11 | `T02:L619-629` |
| `TC-PAY-*` | `TC-PAY-01`..`TC-PAY-10` | 10 | `T02:L635-644` |
| `TC-AUT-*` | `TC-AUT-01`..`TC-AUT-12` | 12 | `T03:L471-482` |
| `TC-REG-*` | `TC-REG-01`..`TC-REG-06` | 6 | `T03:L483-488` |
| `TC-ORD-*` | `TC-ORD-01`..`TC-ORD-08` | 8 | `T03:L489-496` |
| `TC-CUS-*` | `TC-CUS-04`..`TC-CUS-05` | 2 | `T03:L497-498` |
| `TC-NFR-*` | `TC-NFR-01`..`TC-NFR-07` | 7 | `T03:L499-505` |

## 9. 15 Câu hỏi gợi ý bảo vệ (`Q1`–`Q15`)

| Mã | Câu hỏi | T08 §5 |
| :--- | :--- | :--- |
| `Q1` | Mô tả luồng mua/bán chính và chỉ ra các l… | `T08:L234` |
| `Q2` | Vì sao lựa chọn các lớp nghiệp vụ và quan… | `T08:L235` |
| `Q3` | Thành phần Salespoint nào được dùng? Phần… | `T08:L236` |
| `Q4` | Nếu không dùng Salespoint, nhóm phải tự x… | `T08:L237` |
| `Q5` | Kiểm tra tồn kho ở đâu và làm thế nào trá… | `T08:L238` |
| `Q6` | Thanh toán thất bại sau khi xác nhận thì… | `T08:L239` |
| `Q7` | Vì sao cần lưu giá bán tại thời điểm giao… | `T08:L240` |
| `Q8` | Mẫu thiết kế nào được áp dụng? Vấn đề nào… | `T08:L241` |
| `Q9` | Chỉ ra điểm thể hiện nguyên tắc OOP / quy… | `T08:L242` |
| `Q10` | Nếu bổ sung phương thức thanh toán mới, t… | `T08:L243` |
| `Q11` | Sản phẩm ngừng kinh doanh nhưng đã có tro… | `T08:L244` |
| `Q12` | Những trường hợp kiểm thử nào kiểm tra qu… | `T08:L245` |
| `Q13` | Hai nhân viên (hoặc hai khách hàng) cùng… | `T08:L246` |
| `Q14` | Thêm một loại sản phẩm với thuộc tính đặc… | `T08:L247` |
| `Q15` | Nếu có thêm thời gian, nhóm sẽ cải tiến p… | `T08:L248` |
