-- Run once on existing databases, BEFORE deploying the housing API.
-- No existing residents, debts or payments are deleted or repriced.
USE bluemoon_db;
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
INSERT INTO household_members(resident_id,household_id,relation_to_owner,start_date)
SELECT r.id,r.household_id,r.relation_to_owner,h.move_in_date FROM residents r
JOIN households h ON h.id=r.household_id
WHERE NOT EXISTS(SELECT 1 FROM household_members m WHERE m.resident_id=r.id);