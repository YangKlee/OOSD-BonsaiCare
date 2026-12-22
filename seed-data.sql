-- ============================================================================
-- BonsaiCare - Dữ liệu mẫu khởi tạo (khớp lược đồ vật lý Hibernate / Salespoint 11.0.0)
-- ============================================================================
-- Nguồn đồng bộ:
--   - src/main/java/com/oosd/bonsaicare/config/DataInitializer.java
--
-- Lưu ý vị trí & cách sử dụng:
--   - Đặt tại thư mục gốc kho (cạnh database.sql), KHÔNG đặt trong
--     src/main/resources/ để tránh xung đột với Hibernate ddl-auto: update
--     và bean DataInitializer khi ứng dụng Spring Boot khởi động.
--   - Chạy SAU khi ứng dụng đã khởi động ít nhất 1 lần (để Hibernate tạo đủ
--     bảng vật lý trên MySQL 8+ hoặc H2 2.x).
--   - Khác với database.sql (DDL logic 13 bảng tham chiếu ERD), tệp này khớp
--     trực tiếp tên bảng/cột vật lý do Hibernate 7 + Salespoint 11.0.0 sinh ra
--     (ví dụ: user_account."value", user_account_roles, product.dtype/metric/price,
--     product_categories, unique_inventory_item.product_product_id/quantity_amount/quantity_metric).
--
-- Tính lũy đẳng (idempotent):
--   - Toàn bộ lệnh dùng INSERT ... SELECT ... WHERE NOT EXISTS (...).
--   - An toàn khi chạy lại nhiều lần, chạy trước hoặc sau DataInitializer.
--
-- CẢNH BÁO BẢO MẬT (NFR-02):
--   - Cột "value" chứa BCrypt hash ($2a$10$...) của mật khẩu giả lập CHỈ DÙNG
--     CHO DEV / TEST / DEMO theo quy ước <username>-dev-only của DataInitializer:
--       manager   -> manager-dev-only   (MANAGER)
--       staff1    -> staff1-dev-only    (STAFF)
--       staff2    -> staff2-dev-only    (STAFF)
--       owner     -> owner-dev-only     (MANAGER, STAFF)
--       customer1 -> customer1-dev-only (CUSTOMER)
--       customer2 -> customer2-dev-only (CUSTOMER)
--   - TUYỆT ĐỐI KHÔNG dùng bộ hash này cho môi trường sản xuất/thật; hãy thay
--     bằng BCrypt hash của mật khẩu riêng hoặc đặt biến môi trường
--     BONSAICARE_SEED_*_PASSWORD khi khởi chạy ứng dụng.
-- ============================================================================

-- Tương thích kép MySQL 8+ & H2 2.x:
-- MySQL 8+ thực thi các comment /*!80000 ... */ để bật utf8mb4, múi giờ UTC+7
-- và ANSI_QUOTES (cho cột "value" vốn là từ khóa dành riêng trong H2 2.x).
-- H2 2.x bỏ qua block comment /* ... */ và hỗ trợ sẵn định danh "..." chuẩn ANSI.
/*!80000 SET NAMES utf8mb4 */;
/*!80000 SET time_zone = '+07:00' */;
/*!80000 SET @bonsaicare_prev_sql_mode = @@SESSION.sql_mode */;
/*!80000 SET SESSION sql_mode = CONCAT_WS(',', NULLIF(@@SESSION.sql_mode, ''), 'ANSI_QUOTES') */;

-- ----------------------------------------------------------------------------
-- 1. TÀI KHOẢN HOẠT ĐỘNG MẪU (user_account & user_account_roles)
--    Mật khẩu đều băm BCrypt ($2a$10$...) qua BCryptPasswordEncoder của Salespoint
-- ----------------------------------------------------------------------------
INSERT INTO user_account (user_account_id, username, "value", firstname, lastname, email, enabled)
SELECT '10000000-0000-4000-8000-000000000001', 'manager', '$2a$10$d2sWfYoN.LsDepAUSe3/FOqA9HE/VB71JV/y.Q.4POLxaewg57M5C', 'Minh', 'Quản lý', 'manager@bonsaicare.local', TRUE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM user_account WHERE username = 'manager' OR email = 'manager@bonsaicare.local');

INSERT INTO user_account (user_account_id, username, "value", firstname, lastname, email, enabled)
SELECT '10000000-0000-4000-8000-000000000002', 'staff1', '$2a$10$/RJInoSPRVbzJTDTOMr8rOPnIVweiFIYGGhuymfcFugjHbNMP.Ncm', 'Lan', 'Nhân viên 1', 'staff1@bonsaicare.local', TRUE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM user_account WHERE username = 'staff1' OR email = 'staff1@bonsaicare.local');

INSERT INTO user_account (user_account_id, username, "value", firstname, lastname, email, enabled)
SELECT '10000000-0000-4000-8000-000000000003', 'staff2', '$2a$10$cmdZaLvsO0vLMpXgJFs5SOBV29y7cMYsDBgMhod71QXIG.nKkJgUW', 'Hùng', 'Nhân viên 2', 'staff2@bonsaicare.local', TRUE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM user_account WHERE username = 'staff2' OR email = 'staff2@bonsaicare.local');

INSERT INTO user_account (user_account_id, username, "value", firstname, lastname, email, enabled)
SELECT '10000000-0000-4000-8000-000000000004', 'owner', '$2a$10$SOwsP5.Ie13nB33r1qhczuhBtWDwIXxvscHITgerFjsJ8UX7Fk4Qq', 'Tuấn', 'Chủ cửa hàng', 'owner@bonsaicare.local', TRUE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM user_account WHERE username = 'owner' OR email = 'owner@bonsaicare.local');

INSERT INTO user_account (user_account_id, username, "value", firstname, lastname, email, enabled)
SELECT '10000000-0000-4000-8000-000000000005', 'customer1', '$2a$10$XzpM2AL9bdFZQtgCeQ7bNuWjVHXRybBXYVO7a/Fb6k5902YHHSuMS', 'An', 'Khách hàng 1', 'customer1@bonsaicare.local', TRUE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM user_account WHERE username = 'customer1' OR email = 'customer1@bonsaicare.local');

INSERT INTO user_account (user_account_id, username, "value", firstname, lastname, email, enabled)
SELECT '10000000-0000-4000-8000-000000000006', 'customer2', '$2a$10$ERNYlGZeDgg5rVifj0xlye7sMOdofX850k2SCtzTesz/nP6rzq3Pe', 'Bình', 'Khách hàng 2', 'customer2@bonsaicare.local', TRUE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM user_account WHERE username = 'customer2' OR email = 'customer2@bonsaicare.local');

-- Phân quyền (tra user_account_id theo username để lũy đẳng cả khi tài khoản được tạo bởi DataInitializer)
INSERT INTO user_account_roles (user_account_user_account_id, name)
SELECT u.user_account_id, 'MANAGER' FROM user_account u
WHERE u.username = 'manager'
  AND NOT EXISTS (SELECT 1 FROM user_account_roles r WHERE r.user_account_user_account_id = u.user_account_id AND r.name = 'MANAGER');

INSERT INTO user_account_roles (user_account_user_account_id, name)
SELECT u.user_account_id, 'STAFF' FROM user_account u
WHERE u.username = 'staff1'
  AND NOT EXISTS (SELECT 1 FROM user_account_roles r WHERE r.user_account_user_account_id = u.user_account_id AND r.name = 'STAFF');

INSERT INTO user_account_roles (user_account_user_account_id, name)
SELECT u.user_account_id, 'STAFF' FROM user_account u
WHERE u.username = 'staff2'
  AND NOT EXISTS (SELECT 1 FROM user_account_roles r WHERE r.user_account_user_account_id = u.user_account_id AND r.name = 'STAFF');

INSERT INTO user_account_roles (user_account_user_account_id, name)
SELECT u.user_account_id, 'MANAGER' FROM user_account u
WHERE u.username = 'owner'
  AND NOT EXISTS (SELECT 1 FROM user_account_roles r WHERE r.user_account_user_account_id = u.user_account_id AND r.name = 'MANAGER');

INSERT INTO user_account_roles (user_account_user_account_id, name)
SELECT u.user_account_id, 'STAFF' FROM user_account u
WHERE u.username = 'owner'
  AND NOT EXISTS (SELECT 1 FROM user_account_roles r WHERE r.user_account_user_account_id = u.user_account_id AND r.name = 'STAFF');

INSERT INTO user_account_roles (user_account_user_account_id, name)
SELECT u.user_account_id, 'CUSTOMER' FROM user_account u
WHERE u.username = 'customer1'
  AND NOT EXISTS (SELECT 1 FROM user_account_roles r WHERE r.user_account_user_account_id = u.user_account_id AND r.name = 'CUSTOMER');

INSERT INTO user_account_roles (user_account_user_account_id, name)
SELECT u.user_account_id, 'CUSTOMER' FROM user_account u
WHERE u.username = 'customer2'
  AND NOT EXISTS (SELECT 1 FROM user_account_roles r WHERE r.user_account_user_account_id = u.user_account_id AND r.name = 'CUSTOMER');

-- ----------------------------------------------------------------------------
-- 2. SẢN PHẨM MẪU (product, product_categories, product_plant_type, product_care_purpose)
--    - dtype  = 'BonsaiProduct' (chiến lược SINGLE_TABLE của Product)
--    - metric = 4 (org.salespointframework.quantity.Metric.UNIT ordinal)
--    - price  = 'VND <số nguyên>' (định dạng JavaMoney/Salespoint)
--    - expiry_date: ngày mốc UTC+7 tính quanh 2026-12-22
-- ----------------------------------------------------------------------------
INSERT INTO product (product_id, dtype, product_code, name, price, metric, business_status, category, sale_unit, packaging_spec, expiry_date, description)
SELECT '20000000-0000-4000-8000-000000000001', 'BonsaiProduct', 'PB-BS01', 'Phân hữu cơ vi sinh Nhật Bản', 'VND 80000', 4, 'ACTIVE', 'FERTILIZER', 'BAG', 'Túi 1 kg', '2027-12-22', 'Phân hữu cơ tan chậm giàu dinh dưỡng giúp khỏe rễ và bền màu lá.'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM product WHERE product_code = 'PB-BS01');

INSERT INTO product (product_id, dtype, product_code, name, price, metric, business_status, category, sale_unit, packaging_spec, expiry_date, description)
SELECT '20000000-0000-4000-8000-000000000002', 'BonsaiProduct', 'PB-GN01', 'Phân bón lá NPK vi lượng đa năng', 'VND 95000', 4, 'ACTIVE', 'FERTILIZER', 'BOX', 'Hộp 500 g', '2027-09-22', 'Phân bón lá bổ sung trung vi lượng dùng chung cho nhiều loại cây cảnh.'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM product WHERE product_code = 'PB-GN01');

INSERT INTO product (product_id, dtype, product_code, name, price, metric, business_status, category, sale_unit, packaging_spec, expiry_date, description)
SELECT '20000000-0000-4000-8000-000000000003', 'BonsaiProduct', 'DT-01', 'Đất Akadama hạt trung Nhật Bản', 'VND 250000', 4, 'ACTIVE', 'SOIL', 'SACK', 'Bao 5 lít', NULL, 'Giá thể đất nung vô cơ thoát nước tốt, không áp dụng hạn sử dụng.'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM product WHERE product_code = 'DT-01');

INSERT INTO product (product_id, dtype, product_code, name, price, metric, business_status, category, sale_unit, packaging_spec, expiry_date, description)
SELECT '20000000-0000-4000-8000-000000000004', 'BonsaiProduct', 'DT-HC01', 'Đất trộn hữu cơ vi sinh trồng kiểng', 'VND 90000', 4, 'ACTIVE', 'SOIL', 'BAG', 'Túi 2 kg', '2027-06-22', 'Đất trồng trộn hữu cơ giàu mùn và vi sinh có lợi cho cây thay chậu.'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM product WHERE product_code = 'DT-HC01');

INSERT INTO product (product_id, dtype, product_code, name, price, metric, business_status, category, sale_unit, packaging_spec, expiry_date, description)
SELECT '20000000-0000-4000-8000-000000000005', 'BonsaiProduct', 'BT-01', 'Bình tưới vòi dài thép không gỉ 1 lít', 'VND 60000', 4, 'ACTIVE', 'WATERING_CAN', 'PIECE', 'Cái 1 lít', NULL, 'Bình tưới vòi nhỏ giúp điều tiết lượng nước chính xác tận gốc cây.'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM product WHERE product_code = 'BT-01');

INSERT INTO product (product_id, dtype, product_code, name, price, metric, business_status, category, sale_unit, packaging_spec, expiry_date, description)
SELECT '20000000-0000-4000-8000-000000000006', 'BonsaiProduct', 'BT-02', 'Bình phun sương áp lực cao 2 lít', 'VND 145000', 4, 'ACTIVE', 'WATERING_CAN', 'PIECE', 'Cái 2 lít', NULL, 'Bình phun sương cầm tay tạo tia mịn, tồn kho mẫu bằng 0 để minh họa hết hàng.'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM product WHERE product_code = 'BT-02');

INSERT INTO product (product_id, dtype, product_code, name, price, metric, business_status, category, sale_unit, packaging_spec, expiry_date, description)
SELECT '20000000-0000-4000-8000-000000000007', 'BonsaiProduct', 'DC-01', 'Kéo tỉa dăm thép carbon 20 cm', 'VND 220000', 4, 'ACTIVE', 'PRUNING_TOOL', 'PIECE', 'Cái 20 cm', NULL, 'Kéo mũi nhọn thép carbon sắc bén chuyên tỉa chi dăm và tạo dáng bonsai.'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM product WHERE product_code = 'DC-01');

INSERT INTO product (product_id, dtype, product_code, name, price, metric, business_status, category, sale_unit, packaging_spec, expiry_date, description)
SELECT '20000000-0000-4000-8000-000000000008', 'BonsaiProduct', 'DC-02', 'Bộ dụng cụ cắt tỉa và uốn cành đa năng', 'VND 320000', 4, 'ACTIVE', 'PRUNING_TOOL', 'SET', 'Bộ 3 món', NULL, 'Bộ dụng cụ cắt tỉa cơ bản dùng chung cho chăm sóc cây cảnh tại nhà.'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM product WHERE product_code = 'DC-02');

-- Nhóm danh mục Salespoint (Product.categories -> product_categories)
INSERT INTO product_categories (product_product_id, categories)
SELECT p.product_id, p.category FROM product p
WHERE p.product_code IN ('PB-BS01', 'PB-GN01', 'DT-01', 'DT-HC01', 'BT-01', 'BT-02', 'DC-01', 'DC-02')
  AND NOT EXISTS (
      SELECT 1 FROM product_categories c
      WHERE c.product_product_id = p.product_id AND c.categories = p.category
  );

-- Loại cây phù hợp (EX-04; GENERAL độc lập, không gắn kèm loại cây khác — D6)
INSERT INTO product_plant_type (product_id, plant_type)
SELECT p.product_id, 'BONSAI' FROM product p
WHERE p.product_code = 'PB-BS01'
  AND NOT EXISTS (SELECT 1 FROM product_plant_type t WHERE t.product_id = p.product_id AND t.plant_type = 'BONSAI');

INSERT INTO product_plant_type (product_id, plant_type)
SELECT p.product_id, 'ORCHID' FROM product p
WHERE p.product_code = 'PB-BS01'
  AND NOT EXISTS (SELECT 1 FROM product_plant_type t WHERE t.product_id = p.product_id AND t.plant_type = 'ORCHID');

INSERT INTO product_plant_type (product_id, plant_type)
SELECT p.product_id, 'GENERAL' FROM product p
WHERE p.product_code = 'PB-GN01'
  AND NOT EXISTS (SELECT 1 FROM product_plant_type t WHERE t.product_id = p.product_id AND t.plant_type = 'GENERAL');

INSERT INTO product_plant_type (product_id, plant_type)
SELECT p.product_id, 'BONSAI' FROM product p
WHERE p.product_code = 'DT-01'
  AND NOT EXISTS (SELECT 1 FROM product_plant_type t WHERE t.product_id = p.product_id AND t.plant_type = 'BONSAI');

INSERT INTO product_plant_type (product_id, plant_type)
SELECT p.product_id, 'SUCCULENT_CACTUS' FROM product p
WHERE p.product_code = 'DT-01'
  AND NOT EXISTS (SELECT 1 FROM product_plant_type t WHERE t.product_id = p.product_id AND t.plant_type = 'SUCCULENT_CACTUS');

INSERT INTO product_plant_type (product_id, plant_type)
SELECT p.product_id, 'INDOOR_PLANT' FROM product p
WHERE p.product_code = 'DT-HC01'
  AND NOT EXISTS (SELECT 1 FROM product_plant_type t WHERE t.product_id = p.product_id AND t.plant_type = 'INDOOR_PLANT');

INSERT INTO product_plant_type (product_id, plant_type)
SELECT p.product_id, 'ORNAMENTAL_FRUIT' FROM product p
WHERE p.product_code = 'DT-HC01'
  AND NOT EXISTS (SELECT 1 FROM product_plant_type t WHERE t.product_id = p.product_id AND t.plant_type = 'ORNAMENTAL_FRUIT');

INSERT INTO product_plant_type (product_id, plant_type)
SELECT p.product_id, 'GARDEN_PLANT' FROM product p
WHERE p.product_code = 'DT-HC01'
  AND NOT EXISTS (SELECT 1 FROM product_plant_type t WHERE t.product_id = p.product_id AND t.plant_type = 'GARDEN_PLANT');

INSERT INTO product_plant_type (product_id, plant_type)
SELECT p.product_id, 'GENERAL' FROM product p
WHERE p.product_code = 'BT-01'
  AND NOT EXISTS (SELECT 1 FROM product_plant_type t WHERE t.product_id = p.product_id AND t.plant_type = 'GENERAL');

INSERT INTO product_plant_type (product_id, plant_type)
SELECT p.product_id, 'ORCHID' FROM product p
WHERE p.product_code = 'BT-02'
  AND NOT EXISTS (SELECT 1 FROM product_plant_type t WHERE t.product_id = p.product_id AND t.plant_type = 'ORCHID');

INSERT INTO product_plant_type (product_id, plant_type)
SELECT p.product_id, 'INDOOR_PLANT' FROM product p
WHERE p.product_code = 'BT-02'
  AND NOT EXISTS (SELECT 1 FROM product_plant_type t WHERE t.product_id = p.product_id AND t.plant_type = 'INDOOR_PLANT');

INSERT INTO product_plant_type (product_id, plant_type)
SELECT p.product_id, 'BONSAI' FROM product p
WHERE p.product_code = 'DC-01'
  AND NOT EXISTS (SELECT 1 FROM product_plant_type t WHERE t.product_id = p.product_id AND t.plant_type = 'BONSAI');

INSERT INTO product_plant_type (product_id, plant_type)
SELECT p.product_id, 'GENERAL' FROM product p
WHERE p.product_code = 'DC-02'
  AND NOT EXISTS (SELECT 1 FROM product_plant_type t WHERE t.product_id = p.product_id AND t.plant_type = 'GENERAL');

-- Mục đích chăm sóc (EX-04)
INSERT INTO product_care_purpose (product_id, care_purpose)
SELECT p.product_id, 'NUTRITION' FROM product p
WHERE p.product_code = 'PB-BS01'
  AND NOT EXISTS (SELECT 1 FROM product_care_purpose cp WHERE cp.product_id = p.product_id AND cp.care_purpose = 'NUTRITION');

INSERT INTO product_care_purpose (product_id, care_purpose)
SELECT p.product_id, 'ROOT_FLOWER_BOOST' FROM product p
WHERE p.product_code = 'PB-BS01'
  AND NOT EXISTS (SELECT 1 FROM product_care_purpose cp WHERE cp.product_id = p.product_id AND cp.care_purpose = 'ROOT_FLOWER_BOOST');

INSERT INTO product_care_purpose (product_id, care_purpose)
SELECT p.product_id, 'NUTRITION' FROM product p
WHERE p.product_code = 'PB-GN01'
  AND NOT EXISTS (SELECT 1 FROM product_care_purpose cp WHERE cp.product_id = p.product_id AND cp.care_purpose = 'NUTRITION');

INSERT INTO product_care_purpose (product_id, care_purpose)
SELECT p.product_id, 'BASIC_PEST_CONTROL' FROM product p
WHERE p.product_code = 'PB-GN01'
  AND NOT EXISTS (SELECT 1 FROM product_care_purpose cp WHERE cp.product_id = p.product_id AND cp.care_purpose = 'BASIC_PEST_CONTROL');

INSERT INTO product_care_purpose (product_id, care_purpose)
SELECT p.product_id, 'REPOTTING_SOIL' FROM product p
WHERE p.product_code = 'DT-01'
  AND NOT EXISTS (SELECT 1 FROM product_care_purpose cp WHERE cp.product_id = p.product_id AND cp.care_purpose = 'REPOTTING_SOIL');

INSERT INTO product_care_purpose (product_id, care_purpose)
SELECT p.product_id, 'REPOTTING_SOIL' FROM product p
WHERE p.product_code = 'DT-HC01'
  AND NOT EXISTS (SELECT 1 FROM product_care_purpose cp WHERE cp.product_id = p.product_id AND cp.care_purpose = 'REPOTTING_SOIL');

INSERT INTO product_care_purpose (product_id, care_purpose)
SELECT p.product_id, 'NUTRITION' FROM product p
WHERE p.product_code = 'DT-HC01'
  AND NOT EXISTS (SELECT 1 FROM product_care_purpose cp WHERE cp.product_id = p.product_id AND cp.care_purpose = 'NUTRITION');

INSERT INTO product_care_purpose (product_id, care_purpose)
SELECT p.product_id, 'WATERING_MISTING' FROM product p
WHERE p.product_code = 'BT-01'
  AND NOT EXISTS (SELECT 1 FROM product_care_purpose cp WHERE cp.product_id = p.product_id AND cp.care_purpose = 'WATERING_MISTING');

INSERT INTO product_care_purpose (product_id, care_purpose)
SELECT p.product_id, 'WATERING_MISTING' FROM product p
WHERE p.product_code = 'BT-02'
  AND NOT EXISTS (SELECT 1 FROM product_care_purpose cp WHERE cp.product_id = p.product_id AND cp.care_purpose = 'WATERING_MISTING');

INSERT INTO product_care_purpose (product_id, care_purpose)
SELECT p.product_id, 'BASIC_PEST_CONTROL' FROM product p
WHERE p.product_code = 'BT-02'
  AND NOT EXISTS (SELECT 1 FROM product_care_purpose cp WHERE cp.product_id = p.product_id AND cp.care_purpose = 'BASIC_PEST_CONTROL');

INSERT INTO product_care_purpose (product_id, care_purpose)
SELECT p.product_id, 'PRUNING_SHAPING' FROM product p
WHERE p.product_code = 'DC-01'
  AND NOT EXISTS (SELECT 1 FROM product_care_purpose cp WHERE cp.product_id = p.product_id AND cp.care_purpose = 'PRUNING_SHAPING');

INSERT INTO product_care_purpose (product_id, care_purpose)
SELECT p.product_id, 'PRUNING_SHAPING' FROM product p
WHERE p.product_code = 'DC-02'
  AND NOT EXISTS (SELECT 1 FROM product_care_purpose cp WHERE cp.product_id = p.product_id AND cp.care_purpose = 'PRUNING_SHAPING');

-- ----------------------------------------------------------------------------
-- 3. TỒN KHO BAN ĐẦU (unique_inventory_item) & PHIẾU NHẬP KHO (stock_receipt)
--    - quantity_metric = 4 (Metric.UNIT ordinal)
--    - BT-02 có tồn = 0 để demo nhãn "Hết hàng" nên KHÔNG có StockReceipt (BR-01)
-- ----------------------------------------------------------------------------
INSERT INTO unique_inventory_item (inventory_item_id, product_product_id, quantity_amount, quantity_metric)
SELECT '30000000-0000-4000-8000-000000000001', p.product_id, 25, 4 FROM product p
WHERE p.product_code = 'PB-BS01'
  AND NOT EXISTS (SELECT 1 FROM unique_inventory_item i WHERE i.product_product_id = p.product_id);

INSERT INTO unique_inventory_item (inventory_item_id, product_product_id, quantity_amount, quantity_metric)
SELECT '30000000-0000-4000-8000-000000000002', p.product_id, 18, 4 FROM product p
WHERE p.product_code = 'PB-GN01'
  AND NOT EXISTS (SELECT 1 FROM unique_inventory_item i WHERE i.product_product_id = p.product_id);

INSERT INTO unique_inventory_item (inventory_item_id, product_product_id, quantity_amount, quantity_metric)
SELECT '30000000-0000-4000-8000-000000000003', p.product_id, 15, 4 FROM product p
WHERE p.product_code = 'DT-01'
  AND NOT EXISTS (SELECT 1 FROM unique_inventory_item i WHERE i.product_product_id = p.product_id);

INSERT INTO unique_inventory_item (inventory_item_id, product_product_id, quantity_amount, quantity_metric)
SELECT '30000000-0000-4000-8000-000000000004', p.product_id, 20, 4 FROM product p
WHERE p.product_code = 'DT-HC01'
  AND NOT EXISTS (SELECT 1 FROM unique_inventory_item i WHERE i.product_product_id = p.product_id);

INSERT INTO unique_inventory_item (inventory_item_id, product_product_id, quantity_amount, quantity_metric)
SELECT '30000000-0000-4000-8000-000000000005', p.product_id, 12, 4 FROM product p
WHERE p.product_code = 'BT-01'
  AND NOT EXISTS (SELECT 1 FROM unique_inventory_item i WHERE i.product_product_id = p.product_id);

INSERT INTO unique_inventory_item (inventory_item_id, product_product_id, quantity_amount, quantity_metric)
SELECT '30000000-0000-4000-8000-000000000006', p.product_id, 0, 4 FROM product p
WHERE p.product_code = 'BT-02'
  AND NOT EXISTS (SELECT 1 FROM unique_inventory_item i WHERE i.product_product_id = p.product_id);

INSERT INTO unique_inventory_item (inventory_item_id, product_product_id, quantity_amount, quantity_metric)
SELECT '30000000-0000-4000-8000-000000000007', p.product_id, 10, 4 FROM product p
WHERE p.product_code = 'DC-01'
  AND NOT EXISTS (SELECT 1 FROM unique_inventory_item i WHERE i.product_product_id = p.product_id);

INSERT INTO unique_inventory_item (inventory_item_id, product_product_id, quantity_amount, quantity_metric)
SELECT '30000000-0000-4000-8000-000000000008', p.product_id, 8, 4 FROM product p
WHERE p.product_code = 'DC-02'
  AND NOT EXISTS (SELECT 1 FROM unique_inventory_item i WHERE i.product_product_id = p.product_id);

-- 07 Phiếu nhập kho ban đầu (bỏ qua cột id tự tăng)
INSERT INTO stock_receipt (receipt_number, product_id, product_code, product_name, quantity, stock_before, stock_after, performed_by, received_at, receipt_note)
SELECT '40000000-0000-4000-8000-000000000001', p.product_id, p.product_code, p.name, 25, 0, 25, 'manager', CURRENT_TIMESTAMP, 'Nhập kho khởi tạo dữ liệu mẫu'
FROM product p
WHERE p.product_code = 'PB-BS01'
  AND NOT EXISTS (SELECT 1 FROM stock_receipt sr WHERE sr.product_id = p.product_id OR sr.receipt_number = '40000000-0000-4000-8000-000000000001');

INSERT INTO stock_receipt (receipt_number, product_id, product_code, product_name, quantity, stock_before, stock_after, performed_by, received_at, receipt_note)
SELECT '40000000-0000-4000-8000-000000000002', p.product_id, p.product_code, p.name, 18, 0, 18, 'manager', CURRENT_TIMESTAMP, 'Nhập kho khởi tạo dữ liệu mẫu'
FROM product p
WHERE p.product_code = 'PB-GN01'
  AND NOT EXISTS (SELECT 1 FROM stock_receipt sr WHERE sr.product_id = p.product_id OR sr.receipt_number = '40000000-0000-4000-8000-000000000002');

INSERT INTO stock_receipt (receipt_number, product_id, product_code, product_name, quantity, stock_before, stock_after, performed_by, received_at, receipt_note)
SELECT '40000000-0000-4000-8000-000000000003', p.product_id, p.product_code, p.name, 15, 0, 15, 'manager', CURRENT_TIMESTAMP, 'Nhập kho khởi tạo dữ liệu mẫu'
FROM product p
WHERE p.product_code = 'DT-01'
  AND NOT EXISTS (SELECT 1 FROM stock_receipt sr WHERE sr.product_id = p.product_id OR sr.receipt_number = '40000000-0000-4000-8000-000000000003');

INSERT INTO stock_receipt (receipt_number, product_id, product_code, product_name, quantity, stock_before, stock_after, performed_by, received_at, receipt_note)
SELECT '40000000-0000-4000-8000-000000000004', p.product_id, p.product_code, p.name, 20, 0, 20, 'manager', CURRENT_TIMESTAMP, 'Nhập kho khởi tạo dữ liệu mẫu'
FROM product p
WHERE p.product_code = 'DT-HC01'
  AND NOT EXISTS (SELECT 1 FROM stock_receipt sr WHERE sr.product_id = p.product_id OR sr.receipt_number = '40000000-0000-4000-8000-000000000004');

INSERT INTO stock_receipt (receipt_number, product_id, product_code, product_name, quantity, stock_before, stock_after, performed_by, received_at, receipt_note)
SELECT '40000000-0000-4000-8000-000000000005', p.product_id, p.product_code, p.name, 12, 0, 12, 'manager', CURRENT_TIMESTAMP, 'Nhập kho khởi tạo dữ liệu mẫu'
FROM product p
WHERE p.product_code = 'BT-01'
  AND NOT EXISTS (SELECT 1 FROM stock_receipt sr WHERE sr.product_id = p.product_id OR sr.receipt_number = '40000000-0000-4000-8000-000000000005');

INSERT INTO stock_receipt (receipt_number, product_id, product_code, product_name, quantity, stock_before, stock_after, performed_by, received_at, receipt_note)
SELECT '40000000-0000-4000-8000-000000000006', p.product_id, p.product_code, p.name, 10, 0, 10, 'manager', CURRENT_TIMESTAMP, 'Nhập kho khởi tạo dữ liệu mẫu'
FROM product p
WHERE p.product_code = 'DC-01'
  AND NOT EXISTS (SELECT 1 FROM stock_receipt sr WHERE sr.product_id = p.product_id OR sr.receipt_number = '40000000-0000-4000-8000-000000000006');

INSERT INTO stock_receipt (receipt_number, product_id, product_code, product_name, quantity, stock_before, stock_after, performed_by, received_at, receipt_note)
SELECT '40000000-0000-4000-8000-000000000007', p.product_id, p.product_code, p.name, 8, 0, 8, 'manager', CURRENT_TIMESTAMP, 'Nhập kho khởi tạo dữ liệu mẫu'
FROM product p
WHERE p.product_code = 'DC-02'
  AND NOT EXISTS (SELECT 1 FROM stock_receipt sr WHERE sr.product_id = p.product_id OR sr.receipt_number = '40000000-0000-4000-8000-000000000007');

-- ----------------------------------------------------------------------------
-- 4. KHUYẾN MÃI (voucher) & CHÍNH SÁCH NGƯỠNG ĐƠN (order_threshold_policy — D8)
--    (bỏ qua cột id tự tăng; hiệu lực tính quanh mốc UTC+7 ngày 2026-12-22)
-- ----------------------------------------------------------------------------
INSERT INTO voucher (code, description, discount_type, discount_value, max_discount_amount, min_order_amount, valid_from, valid_to, active)
SELECT 'BONSAI10', 'Giảm 10% (tối đa 50.000 VND) cho đơn từ 200.000 VND', 'PERCENTAGE', 10, 50000, 200000, '2026-11-22 00:00:00', '2027-06-22 23:59:59', TRUE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM voucher v WHERE v.code = 'BONSAI10');

INSERT INTO voucher (code, description, discount_type, discount_value, max_discount_amount, min_order_amount, valid_from, valid_to, active)
SELECT 'GIAM30K', 'Giảm trực tiếp 30.000 VND cho đơn từ 150.000 VND', 'FIXED_AMOUNT', 30000, NULL, 150000, '2026-11-22 00:00:00', '2027-06-22 23:59:59', TRUE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM voucher v WHERE v.code = 'GIAM30K');

INSERT INTO voucher (code, description, discount_type, discount_value, max_discount_amount, min_order_amount, valid_from, valid_to, active)
SELECT 'OLD2025', 'Voucher khuyến mãi đã hết hạn (mẫu demo)', 'PERCENTAGE', 15, 60000, 200000, '2025-12-22 00:00:00', '2026-12-21 23:59:59', TRUE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM voucher v WHERE v.code = 'OLD2025');

INSERT INTO voucher (code, description, discount_type, discount_value, max_discount_amount, min_order_amount, valid_from, valid_to, active)
SELECT 'OFF50K', 'Giảm 50.000 VND (tạm ngưng áp dụng - mẫu demo)', 'FIXED_AMOUNT', 50000, NULL, 300000, '2026-11-22 00:00:00', '2027-06-22 23:59:59', FALSE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM voucher v WHERE v.code = 'OFF50K');

-- Singleton OrderThresholdPolicy (chỉ chèn khi bảng rỗng)
INSERT INTO order_threshold_policy (enabled, min_order_amount, discount_amount, label, updated_at)
SELECT TRUE, 500000, 20000, 'Ưu đãi đơn từ 500.000 VND', CURRENT_TIMESTAMP
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM order_threshold_policy);

-- Khôi phục sql_mode ban đầu trên MySQL 8+
/*!80000 SET SESSION sql_mode = @bonsaicare_prev_sql_mode */;
