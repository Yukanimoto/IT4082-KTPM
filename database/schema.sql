-- khoi tao database
CREATE DATABASE IF NOT EXISTS bluemoon_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE bluemoon_db;

-- bang tai khoan ban quan tri
CREATE TABLE IF NOT EXISTS users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    username      VARCHAR(50)  NOT NULL,
    email         VARCHAR(100) NOT NULL,
    phone         VARCHAR(15)  NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'ADMIN',
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT uq_users_email    UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- bang danh sach chung cu
CREATE TABLE IF NOT EXISTS buildings (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(150) NOT NULL,
    code       VARCHAR(50)  NOT NULL,
    address    VARCHAR(255) NOT NULL,
    phone      VARCHAR(20)  NULL,
    email      VARCHAR(100) NULL,
    status     VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uq_buildings_name UNIQUE (name),
    CONSTRAINT uq_buildings_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- danh sach token da dang xuat
CREATE TABLE IF NOT EXISTS invalidated_tokens (
    token_id   VARCHAR(100) PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    expires_at DATETIME     NOT NULL,
    revoked_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_invalidated_tokens_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- index ho tro don token het han
CREATE INDEX idx_invalidated_tokens_expires_at ON invalidated_tokens(expires_at);

-- ==========================================================
-- BO SUNG 9 BANG NGHIEP VU PHUC VU NHOM 5 (TONG 11 BANG)
-- ==========================================================

-- 3. Bang can ho
CREATE TABLE IF NOT EXISTS apartments (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    apartment_code  VARCHAR(20)   NOT NULL,
    floor           INT           NOT NULL,
    area            DECIMAL(6,2)  NOT NULL,
    room_type       VARCHAR(50)   NOT NULL DEFAULT '2PN',
    status          VARCHAR(20)   NOT NULL DEFAULT 'VACANT', -- OCCUPIED, VACANT, MAINTENANCE
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_apartments_code UNIQUE (apartment_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Bang ho gia dinh (ho khau)
CREATE TABLE IF NOT EXISTS households (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    household_code  VARCHAR(20)   NOT NULL,
    apartment_id    BIGINT        NOT NULL,
    owner_name      VARCHAR(100)  NOT NULL,
    phone           VARCHAR(15)   NULL,
    move_in_date    DATE          NOT NULL,
    status          VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, MOVED_OUT
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_households_code UNIQUE (household_code),
    CONSTRAINT fk_households_apartment FOREIGN KEY (apartment_id) REFERENCES apartments(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Bang nhan khau (cu dan)
CREATE TABLE IF NOT EXISTS residents (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    household_id      BIGINT        NOT NULL,
    full_name         VARCHAR(100)  NOT NULL,
    date_of_birth     DATE          NULL,
    gender            VARCHAR(10)   NULL, -- MALE, FEMALE, OTHER; unknown when first creating a household
    cccd              VARCHAR(20)   NULL,
    relation_to_owner VARCHAR(50)   NOT NULL, -- Chu ho, Vo/Chong, Con, Bo/Me...
    residence_status  VARCHAR(20)   NOT NULL DEFAULT 'THUONG_TRU', -- THUONG_TRU, TAM_TRU, TAM_VANG
    phone             VARCHAR(15)   NULL,
    created_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_residents_cccd UNIQUE (cccd),
    CONSTRAINT fk_residents_household FOREIGN KEY (household_id) REFERENCES households(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Bang tam tru / tam vang
CREATE TABLE IF NOT EXISTS temporary_residences (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    resident_id     BIGINT        NOT NULL,
    type            VARCHAR(20)   NOT NULL, -- TAM_TRU, TAM_VANG
    from_date       DATE          NOT NULL,
    to_date         DATE          NOT NULL,
    reason          VARCHAR(255)  NULL,
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_temp_res_resident FOREIGN KEY (resident_id) REFERENCES residents(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Bang phuong tien gui xe
CREATE TABLE IF NOT EXISTS vehicles (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    household_id    BIGINT        NOT NULL,
    plate_number    VARCHAR(20)   NOT NULL,
    vehicle_type    VARCHAR(20)   NOT NULL, -- XE_MAY, O_TO, XE_DAP
    registered_date DATE          NOT NULL,
    status          VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT uq_vehicles_plate UNIQUE (plate_number),
    CONSTRAINT fk_vehicles_household FOREIGN KEY (household_id) REFERENCES households(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Bang danh muc loai khoan thu
CREATE TABLE IF NOT EXISTS fee_types (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    -- building_id is added together with the other tenant keys in 002-multi-tenant.sql.
    fee_code        VARCHAR(30)    NOT NULL,
    fee_name        VARCHAR(100)   NOT NULL,
    category        VARCHAR(20)    NOT NULL, -- MANDATORY (Bat buoc), VOLUNTARY (Tu nguyen/Dong gop)
    unit_price      DECIMAL(12,2)  NOT NULL DEFAULT 0,
    unit            VARCHAR(30)    NULL,     -- m2, ho, xe, xe_may, o_to, hoa_don, tuy_tam
    billing_period  VARCHAR(20)    NULL,     -- DAY, WEEK, MONTH, YEAR
    description     VARCHAR(255)   NULL,
    CONSTRAINT uq_fee_types_code UNIQUE (fee_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Bang dot thu phi
CREATE TABLE IF NOT EXISTS fee_campaigns (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    campaign_name   VARCHAR(150)  NOT NULL,
    fee_type_id     BIGINT        NOT NULL,
    rate_price      DECIMAL(12,2) NULL,
    rate_unit       VARCHAR(30)   NULL,
    billing_month   INT           NOT NULL,
    billing_year    INT           NOT NULL,
    due_date        DATE          NOT NULL,
    status          VARCHAR(20)   NOT NULL DEFAULT 'OPEN', -- OPEN, CLOSED
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_campaigns_fee_type FOREIGN KEY (fee_type_id) REFERENCES fee_types(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. Bang cong no khoan thu theo tung ho
CREATE TABLE IF NOT EXISTS fee_records (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    household_id    BIGINT         NOT NULL,
    campaign_id     BIGINT         NOT NULL,
    amount_due      DECIMAL(12,2)  NOT NULL,
    amount_paid     DECIMAL(12,2)  NOT NULL DEFAULT 0,
    status          VARCHAR(20)    NOT NULL DEFAULT 'UNPAID', -- UNPAID, PARTIAL, PAID
    updated_at      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_household_campaign UNIQUE (household_id, campaign_id),
    CONSTRAINT fk_fee_records_household FOREIGN KEY (household_id) REFERENCES households(id),
    CONSTRAINT fk_fee_records_campaign FOREIGN KEY (campaign_id) REFERENCES fee_campaigns(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10a. Ledger đóng góp tự nguyện, tách biệt hoàn toàn với công nợ bắt buộc.
CREATE TABLE IF NOT EXISTS voluntary_contributions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    building_id BIGINT NOT NULL,
    fee_type_id BIGINT NOT NULL,
    household_id BIGINT NOT NULL,
    resident_id BIGINT NULL,
    payer_name VARCHAR(100) NULL,
    amount DECIMAL(12,2) NOT NULL,
    note VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_voluntary_building_created (building_id, created_at),
    FOREIGN KEY (fee_type_id) REFERENCES fee_types(id),
    FOREIGN KEY (household_id) REFERENCES households(id),
    FOREIGN KEY (resident_id) REFERENCES residents(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. Bang lich su giao dich nop tien
CREATE TABLE IF NOT EXISTS payments (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    fee_record_id   BIGINT         NOT NULL,
    amount          DECIMAL(12,2)  NOT NULL,
    payment_date    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    payment_method  VARCHAR(30)    NOT NULL DEFAULT 'CASH', -- CASH, BANK_TRANSFER
    payer_name      VARCHAR(100)   NULL,
    note            VARCHAR(255)   NULL,
    created_by      BIGINT         NULL,
    CONSTRAINT fk_payments_fee_record FOREIGN KEY (fee_record_id) REFERENCES fee_records(id),
    CONSTRAINT fk_payments_user FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS household_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    resident_id BIGINT NOT NULL,
    household_id BIGINT NOT NULL,
    relation_to_owner VARCHAR(50) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    active_resident_id BIGINT GENERATED ALWAYS AS (CASE WHEN end_date IS NULL THEN resident_id ELSE NULL END) STORED,
    CONSTRAINT uq_member_current UNIQUE(active_resident_id),
    FOREIGN KEY(resident_id) REFERENCES residents(id),
    FOREIGN KEY(household_id) REFERENCES households(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS population_changes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    resident_id BIGINT NOT NULL,
    old_household_id BIGINT NOT NULL,
    new_household_id BIGINT NOT NULL,
    change_type VARCHAR(30) NOT NULL,
    change_date DATE NOT NULL,
    reason VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(resident_id) REFERENCES residents(id),
    FOREIGN KEY(old_household_id) REFERENCES households(id),
    FOREIGN KEY(new_household_id) REFERENCES households(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

