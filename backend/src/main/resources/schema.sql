-- Spring SQL init: upgrade the configured BlueMoon database after tenant setup.

-- The household form supplies the owner's name and phone, not birth date or gender.
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='residents' AND COLUMN_NAME='date_of_birth' AND IS_NULLABLE='NO'),
    'ALTER TABLE residents MODIFY date_of_birth DATE NULL', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='residents' AND COLUMN_NAME='gender' AND IS_NULLABLE='NO'),
    'ALTER TABLE residents MODIFY gender VARCHAR(10) NULL', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Recover legacy owners without duplicating a resident or replacing an existing head.
INSERT INTO residents(building_id,household_id,full_name,phone,relation_to_owner,residence_status)
SELECT h.building_id,h.id,TRIM(h.owner_name),h.phone,'Chủ hộ','THUONG_TRU'
FROM households h
LEFT JOIN residents r ON r.household_id=h.id AND r.building_id=h.building_id
    AND (r.relation_to_owner='Chủ hộ' OR TRIM(r.full_name)=TRIM(h.owner_name))
LEFT JOIN household_members m ON m.household_id=h.id AND m.building_id=h.building_id
    AND m.relation_to_owner='Chủ hộ' AND m.end_date IS NULL
WHERE h.status='ACTIVE' AND TRIM(h.owner_name)<>'' AND r.id IS NULL AND m.id IS NULL;

-- Do not reopen an ended membership or modify existing membership history.
INSERT INTO household_members(building_id,resident_id,household_id,relation_to_owner,start_date)
SELECT h.building_id,r.id,h.id,'Chủ hộ',h.move_in_date
FROM households h JOIN residents r ON r.household_id=h.id AND r.building_id=h.building_id
LEFT JOIN household_members m ON m.resident_id=r.id
LEFT JOIN household_members head ON head.household_id=h.id AND head.building_id=h.building_id
    AND head.relation_to_owner='Chủ hộ' AND head.end_date IS NULL
WHERE h.status='ACTIVE' AND r.relation_to_owner='Chủ hộ' AND TRIM(r.full_name)=TRIM(h.owner_name)
    AND m.id IS NULL AND head.id IS NULL;

-- Match the columns required by the application when a legacy database missed them.
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='fee_types' AND COLUMN_NAME='building_id')=0,
    'ALTER TABLE fee_types ADD COLUMN building_id BIGINT NULL AFTER id', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE fee_types SET building_id=(SELECT id FROM buildings WHERE code='DEFAULT') WHERE building_id IS NULL;

-- The fee-type INSERT and tenant-scoped reads require both columns on legacy databases.
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='fee_types' AND COLUMN_NAME='billing_period')=0,
    'ALTER TABLE fee_types ADD COLUMN billing_period VARCHAR(20) NULL AFTER unit', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Independent ledger for voluntary donations; it never changes mandatory receivables.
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

/* Existing installations can have this ledger without the tenant key. */
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='voluntary_contributions' AND COLUMN_NAME='building_id')=0,
    'ALTER TABLE voluntary_contributions ADD COLUMN building_id BIGINT NULL AFTER id', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Index creation is conditional to make this migration re-runnable.
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='voluntary_contributions' AND INDEX_NAME='idx_voluntary_building_created')=0,
    'CREATE INDEX idx_voluntary_building_created ON voluntary_contributions(building_id,created_at)', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

/* Keep historical rows assigned to their household's building. */
UPDATE voluntary_contributions vc JOIN households h ON h.id=vc.household_id
SET vc.building_id=h.building_id WHERE vc.building_id IS NULL;

-- A receipt must keep the actual name, including people not listed as residents.
SET @ddl = IF(NOT EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='voluntary_contributions' AND COLUMN_NAME='payer_name'),
    'ALTER TABLE voluntary_contributions ADD COLUMN payer_name VARCHAR(100) NULL AFTER resident_id', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Keep each new campaign's tariff even if the fee catalogue changes later.
SET @ddl = IF(NOT EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='fee_campaigns' AND COLUMN_NAME='rate_price'),
    'ALTER TABLE fee_campaigns ADD COLUMN rate_price DECIMAL(12,2) NULL', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(NOT EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='fee_campaigns' AND COLUMN_NAME='rate_unit'),
    'ALTER TABLE fee_campaigns ADD COLUMN rate_unit VARCHAR(30) NULL', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
