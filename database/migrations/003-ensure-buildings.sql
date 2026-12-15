-- Khac phuc cac database da ton tai nhung bi thieu bang buildings.
USE bluemoon_db;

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

INSERT INTO buildings (name, code, address, status)
SELECT 'Chung cư ban đầu', 'DEFAULT', 'Chưa cập nhật', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM buildings);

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

DELIMITER $$

DROP PROCEDURE IF EXISTS ensure_multi_tenant_schema$$

CREATE PROCEDURE ensure_multi_tenant_schema()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'building_id') THEN
        ALTER TABLE users ADD COLUMN building_id BIGINT NULL AFTER role;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'status') THEN
        ALTER TABLE users ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' AFTER is_active;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND CONSTRAINT_NAME = 'fk_users_building') THEN
        ALTER TABLE users ADD CONSTRAINT fk_users_building FOREIGN KEY (building_id) REFERENCES buildings(id);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'apartments' AND COLUMN_NAME = 'building_id') THEN
        ALTER TABLE apartments ADD COLUMN building_id BIGINT NULL AFTER id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'households' AND COLUMN_NAME = 'building_id') THEN
        ALTER TABLE households ADD COLUMN building_id BIGINT NULL AFTER id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'residents' AND COLUMN_NAME = 'building_id') THEN
        ALTER TABLE residents ADD COLUMN building_id BIGINT NULL AFTER id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'temporary_residences' AND COLUMN_NAME = 'building_id') THEN
        ALTER TABLE temporary_residences ADD COLUMN building_id BIGINT NULL AFTER id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'vehicles' AND COLUMN_NAME = 'building_id') THEN
        ALTER TABLE vehicles ADD COLUMN building_id BIGINT NULL AFTER id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'fee_types' AND COLUMN_NAME = 'building_id') THEN
        ALTER TABLE fee_types ADD COLUMN building_id BIGINT NULL AFTER id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'fee_types' AND COLUMN_NAME = 'billing_period') THEN
        ALTER TABLE fee_types ADD COLUMN billing_period VARCHAR(20) NULL AFTER unit;
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'residents' AND COLUMN_NAME = 'date_of_birth' AND IS_NULLABLE = 'NO') THEN
        ALTER TABLE residents MODIFY date_of_birth DATE NULL;
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'residents' AND COLUMN_NAME = 'gender' AND IS_NULLABLE = 'NO') THEN
        ALTER TABLE residents MODIFY gender VARCHAR(10) NULL;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'fee_campaigns' AND COLUMN_NAME = 'building_id') THEN
        ALTER TABLE fee_campaigns ADD COLUMN building_id BIGINT NULL AFTER id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'fee_records' AND COLUMN_NAME = 'building_id') THEN
        ALTER TABLE fee_records ADD COLUMN building_id BIGINT NULL AFTER id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'payments' AND COLUMN_NAME = 'building_id') THEN
        ALTER TABLE payments ADD COLUMN building_id BIGINT NULL AFTER id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'household_members' AND COLUMN_NAME = 'building_id') THEN
        ALTER TABLE household_members ADD COLUMN building_id BIGINT NULL AFTER id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'population_changes' AND COLUMN_NAME = 'building_id') THEN
        ALTER TABLE population_changes ADD COLUMN building_id BIGINT NULL AFTER id;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND INDEX_NAME = 'idx_users_building') THEN
        CREATE INDEX idx_users_building ON users(building_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'apartments' AND INDEX_NAME = 'idx_apartments_building') THEN
        CREATE INDEX idx_apartments_building ON apartments(building_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'households' AND INDEX_NAME = 'idx_households_building') THEN
        CREATE INDEX idx_households_building ON households(building_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'residents' AND INDEX_NAME = 'idx_residents_building') THEN
        CREATE INDEX idx_residents_building ON residents(building_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'fee_records' AND INDEX_NAME = 'idx_fee_records_building') THEN
        CREATE INDEX idx_fee_records_building ON fee_records(building_id);
    END IF;
END$$

DELIMITER ;
CALL ensure_multi_tenant_schema();
DROP PROCEDURE ensure_multi_tenant_schema;

UPDATE users SET building_id = (SELECT id FROM buildings WHERE code = 'DEFAULT' LIMIT 1)
WHERE role <> 'SUPER_ADMIN' AND building_id IS NULL;
UPDATE users SET role = 'SUPER_ADMIN', building_id = NULL WHERE role = 'ADMIN';

UPDATE apartments SET building_id = (SELECT id FROM buildings WHERE code = 'DEFAULT' LIMIT 1) WHERE building_id IS NULL;
UPDATE households h JOIN apartments a ON a.id = h.apartment_id SET h.building_id = a.building_id WHERE h.building_id IS NULL;
UPDATE residents r JOIN households h ON h.id = r.household_id SET r.building_id = h.building_id WHERE r.building_id IS NULL;
UPDATE temporary_residences t JOIN residents r ON r.id = t.resident_id SET t.building_id = r.building_id WHERE t.building_id IS NULL;
UPDATE vehicles v JOIN households h ON h.id = v.household_id SET v.building_id = h.building_id WHERE v.building_id IS NULL;
UPDATE fee_types SET building_id = (SELECT id FROM buildings WHERE code = 'DEFAULT' LIMIT 1) WHERE building_id IS NULL;
UPDATE fee_campaigns c JOIN fee_types t ON t.id = c.fee_type_id SET c.building_id = t.building_id WHERE c.building_id IS NULL;
UPDATE fee_records r JOIN households h ON h.id = r.household_id SET r.building_id = h.building_id WHERE r.building_id IS NULL;
UPDATE payments p JOIN fee_records r ON r.id = p.fee_record_id SET p.building_id = r.building_id WHERE p.building_id IS NULL;
UPDATE household_members m JOIN households h ON h.id = m.household_id SET m.building_id = h.building_id WHERE m.building_id IS NULL;
UPDATE population_changes p JOIN households h ON h.id = p.old_household_id SET p.building_id = h.building_id WHERE p.building_id IS NULL;

ALTER TABLE apartments MODIFY building_id BIGINT NOT NULL;
ALTER TABLE households MODIFY building_id BIGINT NOT NULL;
ALTER TABLE residents MODIFY building_id BIGINT NOT NULL;
ALTER TABLE temporary_residences MODIFY building_id BIGINT NOT NULL;
ALTER TABLE vehicles MODIFY building_id BIGINT NOT NULL;
ALTER TABLE fee_types MODIFY building_id BIGINT NOT NULL;
ALTER TABLE fee_campaigns MODIFY building_id BIGINT NOT NULL;
ALTER TABLE fee_records MODIFY building_id BIGINT NOT NULL;
ALTER TABLE payments MODIFY building_id BIGINT NOT NULL;
ALTER TABLE household_members MODIFY building_id BIGINT NOT NULL;
ALTER TABLE population_changes MODIFY building_id BIGINT NOT NULL;
