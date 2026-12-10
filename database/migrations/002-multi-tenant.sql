USE bluemoon_db;

CREATE TABLE IF NOT EXISTS buildings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    code VARCHAR(50) NOT NULL,
    address VARCHAR(255) NOT NULL,
    phone VARCHAR(20),
    email VARCHAR(100),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_buildings_name UNIQUE (name),
    CONSTRAINT uq_buildings_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO buildings (name, code, address, status)
SELECT 'Chung cư ban đầu', 'DEFAULT', 'Chưa cập nhật', 'ACTIVE'
WHERE NOT EXISTS (SELECT 1 FROM buildings);

ALTER TABLE users ADD COLUMN building_id BIGINT NULL AFTER role;
ALTER TABLE users ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' AFTER is_active;
ALTER TABLE users ADD CONSTRAINT fk_users_building FOREIGN KEY (building_id) REFERENCES buildings(id);

UPDATE users SET building_id=(SELECT id FROM buildings WHERE code='DEFAULT' LIMIT 1)
WHERE role <> 'SUPER_ADMIN' AND building_id IS NULL;
UPDATE users SET role='SUPER_ADMIN', building_id=NULL WHERE role='ADMIN';

ALTER TABLE apartments ADD COLUMN building_id BIGINT NULL AFTER id;
ALTER TABLE households ADD COLUMN building_id BIGINT NULL AFTER id;
ALTER TABLE residents ADD COLUMN building_id BIGINT NULL AFTER id;
ALTER TABLE temporary_residences ADD COLUMN building_id BIGINT NULL AFTER id;
ALTER TABLE vehicles ADD COLUMN building_id BIGINT NULL AFTER id;
ALTER TABLE fee_types ADD COLUMN building_id BIGINT NULL AFTER id;
ALTER TABLE fee_campaigns ADD COLUMN building_id BIGINT NULL AFTER id;
ALTER TABLE fee_records ADD COLUMN building_id BIGINT NULL AFTER id;
ALTER TABLE payments ADD COLUMN building_id BIGINT NULL AFTER id;
ALTER TABLE household_members ADD COLUMN building_id BIGINT NULL AFTER id;
ALTER TABLE population_changes ADD COLUMN building_id BIGINT NULL AFTER id;

UPDATE apartments SET building_id=(SELECT id FROM buildings WHERE code='DEFAULT' LIMIT 1) WHERE building_id IS NULL;
UPDATE households h JOIN apartments a ON a.id=h.apartment_id SET h.building_id=a.building_id WHERE h.building_id IS NULL;
UPDATE residents r JOIN households h ON h.id=r.household_id SET r.building_id=h.building_id WHERE r.building_id IS NULL;
UPDATE temporary_residences t JOIN residents r ON r.id=t.resident_id SET t.building_id=r.building_id WHERE t.building_id IS NULL;
UPDATE vehicles v JOIN households h ON h.id=v.household_id SET v.building_id=h.building_id WHERE v.building_id IS NULL;
UPDATE fee_types SET building_id=(SELECT id FROM buildings WHERE code='DEFAULT' LIMIT 1) WHERE building_id IS NULL;
UPDATE fee_campaigns c JOIN fee_types t ON t.id=c.fee_type_id SET c.building_id=t.building_id WHERE c.building_id IS NULL;
UPDATE fee_records r JOIN households h ON h.id=r.household_id SET r.building_id=h.building_id WHERE r.building_id IS NULL;
UPDATE payments p JOIN fee_records r ON r.id=p.fee_record_id SET p.building_id=r.building_id WHERE p.building_id IS NULL;
UPDATE household_members m JOIN households h ON h.id=m.household_id SET m.building_id=h.building_id WHERE m.building_id IS NULL;
UPDATE population_changes p JOIN households h ON h.id=p.old_household_id SET p.building_id=h.building_id WHERE p.building_id IS NULL;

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

CREATE INDEX idx_users_building ON users(building_id);
CREATE INDEX idx_apartments_building ON apartments(building_id);
CREATE INDEX idx_households_building ON households(building_id);
CREATE INDEX idx_residents_building ON residents(building_id);
CREATE INDEX idx_fee_records_building ON fee_records(building_id);