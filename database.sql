-- ============================================================================
-- BonsaiCare - Relational Database Schema (DDL)
-- ============================================================================
-- Nguon tham chieu:
--   - docs/uml/architecture/erd.puml (Logical ERD - 13 thuc the)
--   - docs/SDD_BonsaiCare.md (§3.2 Data Dictionary & Indexes)
--   - docs/uml/entity_class_diagram.puml
--
-- Tinh tuong thich:
--   - SQL chuan chay duoc tren ca MySQL 8+ (InnoDB / utf8mb4 mac dinh)
--     va H2 2.x (native & MODE=MySQL).
--   - Dat o thu muc goc (khong dat trong src/main/resources/) de tranh
--     xung dot voi Hibernate ddl-auto: update khi Spring Boot khoi dong.
--
-- Quy uoc:
--   - PK       : Khoa chinh (UUID luu bang VARCHAR(36); ID tu tang bang BIGINT AUTO_INCREMENT).
--   - UK       : Khoa duy nhat (UNIQUE).
--   - FK       : Khoa ngoai cung, chi ap dung cho cac cot duoc danh dau <<FK>> trong erd.puml.
--   - ref      : Dinh danh tham chieu xuyen ranh gioi aggregate cua Salespoint
--                (khong tao rang buoc FK cung):
--                  * ORDERS.account_id
--                  * ORDER_LINE.product_id
--                  * ORDER_ITEM_SNAPSHOT.product_id
--   - snapshot : Gia tri sao chep bat bien tai thoi diem giao dich (khong tao FK cung):
--                  * STOCK_RECEIPT.performed_by
--                  * ORDERS.applied_voucher_code
--                  * ORDERS.applied_discounts_summary
--   - Tien te  : So nguyen dong VND (BIGINT), khong dung so thuc (A-04).
--   - Thoi gian: UTC+7 (Asia/Ho_Chi_Minh).
--
-- Tuy chon tao database tren MySQL 8+:
-- CREATE DATABASE IF NOT EXISTS bonsaicare
--     CHARACTER SET utf8mb4
--     COLLATE utf8mb4_unicode_ci;
-- USE bonsaicare;
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. USER_ACCOUNT (Salespoint UserAccount)
-- ----------------------------------------------------------------------------
CREATE TABLE USER_ACCOUNT (
    account_id VARCHAR(36)  NOT NULL,
    username   VARCHAR(30)  NOT NULL,
    password   VARCHAR(100) NOT NULL, -- BCrypt hash (NFR-02)
    firstname  VARCHAR(100) NOT NULL,
    lastname   VARCHAR(100) NULL,
    email      VARCHAR(150) NOT NULL,
    enabled    BOOLEAN      NOT NULL DEFAULT TRUE,

    CONSTRAINT pk_user_account          PRIMARY KEY (account_id),
    CONSTRAINT uk_user_account_username UNIQUE (username),
    CONSTRAINT uk_user_account_email    UNIQUE (email)
);

-- ----------------------------------------------------------------------------
-- 2. ACCOUNT_ROLE (Salespoint @ElementCollection cua Role)
-- ----------------------------------------------------------------------------
CREATE TABLE ACCOUNT_ROLE (
    account_id VARCHAR(36) NOT NULL,
    role_name  VARCHAR(32) NOT NULL,

    CONSTRAINT pk_account_role         PRIMARY KEY (account_id, role_name),
    CONSTRAINT fk_account_role_account FOREIGN KEY (account_id)
        REFERENCES USER_ACCOUNT (account_id) ON DELETE CASCADE,
    CONSTRAINT chk_account_role_name   CHECK (role_name IN ('MANAGER', 'STAFF', 'CUSTOMER'))
);

-- ----------------------------------------------------------------------------
-- 3. PRODUCT (BonsaiProduct extends Salespoint Product)
-- ----------------------------------------------------------------------------
CREATE TABLE PRODUCT (
    product_id      VARCHAR(36)  NOT NULL,
    product_code    VARCHAR(30)  NOT NULL,
    name            VARCHAR(150) NOT NULL,
    price           BIGINT       NOT NULL, -- VND > 0
    business_status VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    category        VARCHAR(30)  NOT NULL,
    sale_unit       VARCHAR(20)  NOT NULL,
    packaging_spec  VARCHAR(100) NOT NULL,
    expiry_date     DATE         NULL,
    description     VARCHAR(500) NULL,

    CONSTRAINT pk_product                  PRIMARY KEY (product_id),
    CONSTRAINT uk_product_code             UNIQUE (product_code),
    CONSTRAINT chk_product_price           CHECK (price > 0),
    CONSTRAINT chk_product_status          CHECK (business_status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT chk_product_category        CHECK (category IN ('FERTILIZER', 'SOIL', 'WATERING_CAN', 'PRUNING_TOOL')),
    CONSTRAINT chk_product_sale_unit       CHECK (sale_unit IN ('BAG', 'BOX', 'SACK', 'PIECE', 'SET')),
    CONSTRAINT chk_product_expiry_by_category CHECK (
        (category = 'FERTILIZER' AND expiry_date IS NOT NULL)
        OR (category = 'SOIL')
        OR (category IN ('WATERING_CAN', 'PRUNING_TOOL') AND expiry_date IS NULL)
    )
);

-- ----------------------------------------------------------------------------
-- 4. PRODUCT_PLANT_TYPE (@ElementCollection cua PlantType)
-- ----------------------------------------------------------------------------
CREATE TABLE PRODUCT_PLANT_TYPE (
    product_id VARCHAR(36) NOT NULL,
    plant_type VARCHAR(40) NOT NULL,

    CONSTRAINT pk_product_plant_type         PRIMARY KEY (product_id, plant_type),
    CONSTRAINT fk_product_plant_type_product FOREIGN KEY (product_id)
        REFERENCES PRODUCT (product_id) ON DELETE CASCADE,
    CONSTRAINT chk_product_plant_type        CHECK (plant_type IN (
        'BONSAI',
        'INDOOR_PLANT',
        'ORCHID',
        'SUCCULENT_CACTUS',
        'ORNAMENTAL_FRUIT',
        'GARDEN_PLANT',
        'GENERAL'
    ))
);

-- ----------------------------------------------------------------------------
-- 5. PRODUCT_CARE_PURPOSE (@ElementCollection cua CarePurpose)
-- ----------------------------------------------------------------------------
CREATE TABLE PRODUCT_CARE_PURPOSE (
    product_id   VARCHAR(36) NOT NULL,
    care_purpose VARCHAR(40) NOT NULL,

    CONSTRAINT pk_product_care_purpose         PRIMARY KEY (product_id, care_purpose),
    CONSTRAINT fk_product_care_purpose_product FOREIGN KEY (product_id)
        REFERENCES PRODUCT (product_id) ON DELETE CASCADE,
    CONSTRAINT chk_product_care_purpose        CHECK (care_purpose IN (
        'NUTRITION',
        'ROOT_FLOWER_BOOST',
        'REPOTTING_SOIL',
        'WATERING_MISTING',
        'PRUNING_SHAPING',
        'BASIC_PEST_CONTROL'
    ))
);

-- ----------------------------------------------------------------------------
-- 6. UNIQUE_INVENTORY_ITEM (Salespoint UniqueInventoryItem)
-- ----------------------------------------------------------------------------
CREATE TABLE UNIQUE_INVENTORY_ITEM (
    inventory_item_id VARCHAR(36) NOT NULL,
    product_id        VARCHAR(36) NOT NULL,
    quantity          INT         NOT NULL DEFAULT 0,

    CONSTRAINT pk_unique_inventory_item PRIMARY KEY (inventory_item_id),
    CONSTRAINT uk_inventory_product_id  UNIQUE (product_id),
    CONSTRAINT fk_inventory_product     FOREIGN KEY (product_id)
        REFERENCES PRODUCT (product_id) ON DELETE RESTRICT,
    CONSTRAINT chk_inventory_quantity   CHECK (quantity >= 0)
);

-- ----------------------------------------------------------------------------
-- 7. STOCK_RECEIPT (Chung tu nhap kho append-only)
-- ----------------------------------------------------------------------------
CREATE TABLE STOCK_RECEIPT (
    id             BIGINT AUTO_INCREMENT NOT NULL,
    receipt_number VARCHAR(36)           NOT NULL, -- GUID (UUID)
    product_id     VARCHAR(36)           NOT NULL,
    product_code   VARCHAR(30)           NOT NULL, -- snapshot
    product_name   VARCHAR(150)          NOT NULL, -- snapshot
    quantity       INT                   NOT NULL,
    stock_before   INT                   NOT NULL,
    stock_after    INT                   NOT NULL,
    performed_by   VARCHAR(30)           NOT NULL, -- snapshot username (khong FK)
    received_at    TIMESTAMP             NOT NULL,
    receipt_note   VARCHAR(255)          NULL,

    CONSTRAINT pk_stock_receipt              PRIMARY KEY (id),
    CONSTRAINT uk_stock_receipt_number       UNIQUE (receipt_number),
    CONSTRAINT fk_stock_receipt_product      FOREIGN KEY (product_id)
        REFERENCES PRODUCT (product_id) ON DELETE RESTRICT,
    CONSTRAINT chk_stock_receipt_quantity    CHECK (quantity > 0),
    CONSTRAINT chk_stock_receipt_stock_before CHECK (stock_before >= 0),
    CONSTRAINT chk_stock_receipt_stock_after CHECK (stock_after = stock_before + quantity)
);

-- ----------------------------------------------------------------------------
-- 8. ORDERS (BonsaiOrder extends Salespoint Order)
-- ----------------------------------------------------------------------------
CREATE TABLE ORDERS (
    order_id                  VARCHAR(36)   NOT NULL,
    order_code                VARCHAR(36)   NOT NULL, -- GUID (UUID)
    account_id                VARCHAR(36)   NOT NULL, -- ref (khong FK)
    creator_username_snapshot VARCHAR(30)   NOT NULL, -- snapshot
    date_created              TIMESTAMP     NOT NULL,
    order_status              VARCHAR(20)   NOT NULL,
    completed_at              TIMESTAMP     NULL,
    cancel_reason             VARCHAR(255)  NULL,

    -- Pricing
    subtotal_amount           BIGINT        NOT NULL, -- VND >= 0
    applied_voucher_code      VARCHAR(30)   NULL,     -- snapshot (khong FK)
    applied_voucher_snapshot  VARCHAR(500)  NULL,
    total_discount_amount     BIGINT        NOT NULL DEFAULT 0, -- VND
    applied_discounts_summary VARCHAR(500)  NULL,     -- snapshot (khong FK)

    -- Payment
    payment_method            BLOB          NOT NULL, -- @Lob BonsaiPaymentMethod
    payment_method_type       VARCHAR(30)   NOT NULL,
    payment_status            VARCHAR(20)   NOT NULL,
    payment_reference         VARCHAR(36)   NOT NULL, -- GUID (UUID)
    payment_details_snapshot  VARCHAR(1000) NOT NULL, -- khong luu full so the & CVV
    payment_due_date          DATE          NULL,     -- chi co gia tri khi PAY_LATER

    CONSTRAINT pk_orders                     PRIMARY KEY (order_id),
    CONSTRAINT uk_orders_order_code          UNIQUE (order_code),
    CONSTRAINT chk_orders_status             CHECK (order_status IN ('OPEN', 'PAID', 'COMPLETED', 'CANCELED')),
    CONSTRAINT chk_orders_payment_method_type CHECK (payment_method_type IN (
        'CASH',
        'COD',
        'CREDIT_CARD',
        'BANK_TRANSFER_QR',
        'PAY_LATER'
    )),
    CONSTRAINT chk_orders_payment_status     CHECK (payment_status IN ('PAID', 'PENDING_COD', 'DEFERRED', 'FAILED')),
    CONSTRAINT chk_orders_amounts            CHECK (
        subtotal_amount >= 0
        AND total_discount_amount >= 0
        AND total_discount_amount <= subtotal_amount
    ),
    CONSTRAINT chk_orders_payment_due_date   CHECK (payment_method_type = 'PAY_LATER' OR payment_due_date IS NULL)
);

-- ----------------------------------------------------------------------------
-- 9. ORDER_LINE (Salespoint OrderLine)
-- ----------------------------------------------------------------------------
CREATE TABLE ORDER_LINE (
    order_line_id VARCHAR(36)  NOT NULL,
    order_id      VARCHAR(36)  NOT NULL,
    product_id    VARCHAR(36)  NOT NULL, -- ref (khong FK)
    product_name  VARCHAR(150) NOT NULL,
    quantity      INT          NOT NULL,
    price         BIGINT       NOT NULL, -- VND > 0

    CONSTRAINT pk_order_line          PRIMARY KEY (order_line_id),
    CONSTRAINT fk_order_line_order    FOREIGN KEY (order_id)
        REFERENCES ORDERS (order_id) ON DELETE CASCADE,
    CONSTRAINT chk_order_line_quantity CHECK (quantity > 0),
    CONSTRAINT chk_order_line_price   CHECK (price > 0)
);

-- ----------------------------------------------------------------------------
-- 10. ORDER_ITEM_SNAPSHOT (@ElementCollection / @Embeddable)
-- ----------------------------------------------------------------------------
CREATE TABLE ORDER_ITEM_SNAPSHOT (
    order_id           VARCHAR(36)  NOT NULL,
    product_id         VARCHAR(36)  NOT NULL, -- ref (khong FK)
    product_code       VARCHAR(30)  NOT NULL,
    product_name       VARCHAR(150) NOT NULL,
    packaging_spec     VARCHAR(100) NOT NULL,
    sale_unit          VARCHAR(20)  NOT NULL,
    unit_price_at_sale BIGINT       NOT NULL, -- VND > 0
    quantity           INT          NOT NULL,
    line_total         BIGINT       NOT NULL, -- unit_price_at_sale * quantity

    CONSTRAINT pk_order_item_snapshot            PRIMARY KEY (order_id, product_id),
    CONSTRAINT fk_order_item_snapshot_order      FOREIGN KEY (order_id)
        REFERENCES ORDERS (order_id) ON DELETE CASCADE,
    CONSTRAINT chk_order_item_snapshot_unit_price CHECK (unit_price_at_sale > 0),
    CONSTRAINT chk_order_item_snapshot_quantity  CHECK (quantity > 0),
    CONSTRAINT chk_order_item_snapshot_line_total CHECK (line_total = unit_price_at_sale * quantity)
);

-- ----------------------------------------------------------------------------
-- 11. CHARGE_LINE (Salespoint ChargeLine - luu gia tri AM cho khoan giam gia)
-- ----------------------------------------------------------------------------
CREATE TABLE CHARGE_LINE (
    charge_line_id VARCHAR(36)  NOT NULL,
    order_id       VARCHAR(36)  NOT NULL,
    description    VARCHAR(200) NOT NULL,
    price          BIGINT       NOT NULL, -- VND co dau (am khi la dong giam gia)

    CONSTRAINT pk_charge_line       PRIMARY KEY (charge_line_id),
    CONSTRAINT fk_charge_line_order FOREIGN KEY (order_id)
        REFERENCES ORDERS (order_id) ON DELETE CASCADE
);

-- ----------------------------------------------------------------------------
-- 12. VOUCHER
-- ----------------------------------------------------------------------------
CREATE TABLE VOUCHER (
    id                  BIGINT AUTO_INCREMENT NOT NULL,
    code                VARCHAR(30)           NOT NULL,
    description         VARCHAR(200)          NOT NULL,
    discount_type       VARCHAR(20)           NOT NULL,
    discount_value      BIGINT                NOT NULL,
    max_discount_amount BIGINT                NULL,
    min_order_amount    BIGINT                NOT NULL DEFAULT 0,
    valid_from          TIMESTAMP             NOT NULL,
    valid_to            TIMESTAMP             NOT NULL,
    active              BOOLEAN               NOT NULL DEFAULT TRUE,

    CONSTRAINT pk_voucher                  PRIMARY KEY (id),
    CONSTRAINT uk_voucher_code             UNIQUE (code),
    CONSTRAINT chk_voucher_discount_type   CHECK (discount_type IN ('PERCENTAGE', 'FIXED_AMOUNT')),
    CONSTRAINT chk_voucher_min_order_amount CHECK (min_order_amount >= 0),
    CONSTRAINT chk_voucher_validity        CHECK (valid_to > valid_from),
    CONSTRAINT chk_voucher_discount_rules  CHECK (
        (discount_type = 'PERCENTAGE' AND discount_value BETWEEN 1 AND 99
            AND (max_discount_amount IS NULL OR max_discount_amount > 0))
        OR (discount_type = 'FIXED_AMOUNT' AND discount_value > 0
            AND max_discount_amount IS NULL)
    )
);

-- ----------------------------------------------------------------------------
-- 13. ORDER_THRESHOLD_POLICY (Singleton Row - D8)
-- ----------------------------------------------------------------------------
CREATE TABLE ORDER_THRESHOLD_POLICY (
    id               BIGINT AUTO_INCREMENT NOT NULL,
    enabled          BOOLEAN               NOT NULL DEFAULT TRUE,
    min_order_amount BIGINT                NOT NULL DEFAULT 500000,
    discount_amount  BIGINT                NOT NULL DEFAULT 20000,
    label            VARCHAR(150)          NOT NULL DEFAULT 'Ưu đãi đơn từ 500.000 VND',
    updated_at       TIMESTAMP             NOT NULL,

    CONSTRAINT pk_order_threshold_policy      PRIMARY KEY (id),
    CONSTRAINT chk_threshold_min_order_amount CHECK (min_order_amount >= 0),
    CONSTRAINT chk_threshold_discount_amount  CHECK (discount_amount >= 0 AND (enabled = FALSE OR discount_amount > 0))
);

-- ============================================================================
-- INDEXES
-- (Cac cot UK da tu co unique index tu rang buoc UNIQUE ben tren)
-- ============================================================================
CREATE INDEX idx_product_status_category           ON PRODUCT (business_status, category);
CREATE INDEX idx_stock_receipt_product_received_at ON STOCK_RECEIPT (product_id, received_at DESC);
CREATE INDEX idx_orders_account_created            ON ORDERS (account_id, date_created DESC);
CREATE INDEX idx_orders_status_created             ON ORDERS (order_status, date_created DESC);
CREATE INDEX idx_order_line_order_id               ON ORDER_LINE (order_id);
CREATE INDEX idx_charge_line_order_id              ON CHARGE_LINE (order_id);
