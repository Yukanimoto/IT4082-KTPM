USE bluemoon_db;

-- Chạy một lần trên database đã được khởi tạo trước đây.
ALTER TABLE fee_types
    ADD COLUMN billing_period VARCHAR(20) NULL AFTER unit;

UPDATE fee_types
SET billing_period = 'MONTH'
WHERE category = 'MANDATORY' AND billing_period IS NULL;