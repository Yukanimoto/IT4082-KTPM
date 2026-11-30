USE bluemoon_db;

-- tai khoan mau (admin / Admin@123)
INSERT INTO users (full_name, username, email, phone, password_hash, role, is_active)
VALUES (
    'Nguyễn Văn Quản Trị',
    'admin',
    'admin@bluemoon.vn',
    '0912345678',
    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
    'ADMIN',
    TRUE
)
ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;