SET NAMES utf8mb4;
USE bluemoon_db;

-- tai khoan mau (admin / Admin@123)
INSERT INTO users (full_name, username, email, phone, password_hash, role, is_active)
VALUES (
    'Nguyễn Văn Quản Trị',
    'admin',
    'admin@bluemoon.vn',
    '0912345678',
    '$2a$10$iDTVohyGC7lLLXs2VP7MCOZNL9bhDLoHC4.ubFejy.y/GzgVcgKGG',
    'ADMIN',
    TRUE
)
ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;

-- ==========================================================
-- Dữ liệu nghiệp vụ mẫu đã được tắt để tài khoản/tòa nhà mới
-- bắt đầu trống. Không tự tạo căn hộ, cư dân hoặc quỹ mẫu.
-- ==========================================================
/*

INSERT IGNORE INTO apartments (id, apartment_code, floor, area, room_type, status) VALUES
(1, 'P101', 1, 75.50, '2PN', 'OCCUPIED'),
(2, 'P102', 1, 92.00, '3PN', 'OCCUPIED'),
(3, 'P201', 2, 75.50, '2PN', 'OCCUPIED'),
(4, 'P202', 2, 60.00, '1PN', 'VACANT'),
(5, 'P301', 3, 110.00, '3PN', 'OCCUPIED'),
(6, 'P302', 3, 75.50, '2PN', 'VACANT');

INSERT IGNORE INTO households (id, household_code, apartment_id, owner_name, phone, move_in_date, status) VALUES
(1, 'HK001', 1, 'Trần Minh Tuấn', '0901234561', '2024-01-15', 'ACTIVE'),
(2, 'HK002', 2, 'Lê Thị Hương',  '0901234562', '2024-03-10', 'ACTIVE'),
(3, 'HK003', 3, 'Phạm Quốc Bảo',  '0901234563', '2024-06-01', 'ACTIVE'),
 (4, 'HK004', 5, 'Nguyễn Thu Hà',  '0901234564', '2025-01-20', 'ACTIVE'),
 (5, 'HK005', 4, 'Đặng Văn Bình',  '0901234565', '2023-05-12', 'MOVED_OUT');

INSERT IGNORE INTO residents (id, household_id, full_name, date_of_birth, gender, cccd, relation_to_owner, residence_status, phone) VALUES
(1, 1, 'Trần Minh Tuấn',   '1985-05-12', 'MALE',   '001085001122', 'Chủ hộ', 'THUONG_TRU', '0901234561'),
(2, 1, 'Nguyễn Ngọc Lan',  '1988-09-20', 'FEMALE', '001188003344', 'Vợ',     'THUONG_TRU', '0912345001'),
(3, 1, 'Trần Gia Huy',     '2015-03-14', 'MALE',   NULL,           'Con',    'THUONG_TRU', NULL),
(4, 2, 'Lê Thị Hương',     '1990-11-02', 'FEMALE', '001190005566', 'Chủ hộ', 'THUONG_TRU', '0901234562'),
(5, 2, 'Lê Hoàng Nam',     '1995-07-19', 'MALE',   '001095007788', 'Em trai','TAM_TRU',    '0912345002'),
(6, 3, 'Phạm Quốc Bảo',    '1982-02-28', 'MALE',   '001082009900', 'Chủ hộ', 'THUONG_TRU', '0901234563'),
(7, 3, 'Đỗ Thanh Thảo',    '1984-12-10', 'FEMALE', '001184002211', 'Vợ',     'TAM_VANG',   '0912345003'),
(8, 4, 'Nguyễn Thu Hà',    '1979-08-08', 'FEMALE', '001179004433', 'Chủ hộ', 'THUONG_TRU', '0901234564'),
(9, 4, 'Vũ Đức Anh',       '2004-04-25', 'MALE',   '001204006655', 'Con',    'THUONG_TRU', '0912345004');

INSERT IGNORE INTO temporary_residences (id, resident_id, type, from_date, to_date, reason) VALUES
(1, 5, 'TAM_TRU',  '2026-01-01', '2026-12-31', 'Làm việc tại Hà Nội'),
(2, 7, 'TAM_VANG', '2026-10-01', '2026-12-15', 'Công tác dài hạn');

INSERT IGNORE INTO vehicles (id, household_id, plate_number, vehicle_type, registered_date, status) VALUES
(1, 1, '29A-123.45', 'O_TO',   '2024-02-01', 'ACTIVE'),
(2, 1, '29B1-567.89','XE_MAY', '2024-02-01', 'ACTIVE'),
(3, 2, '29C1-888.99','XE_MAY', '2024-04-01', 'ACTIVE'),
(4, 4, '30H-999.88', 'O_TO',   '2025-02-01', 'ACTIVE');

INSERT IGNORE INTO fee_types (id, fee_code, fee_name, category, unit_price, unit, description) VALUES
(1, 'PHI_DICH_VU', 'Phí dịch vụ chung cư',     'MANDATORY', 7000,    'm2',      'Thu hàng tháng theo diện tích căn hộ'),
(2, 'PHI_QUAN_LY', 'Phí quản lý vận hành',     'MANDATORY', 5000,    'm2',      'Bảo trì thang máy, vệ sinh, an ninh'),
(3, 'PHI_GUI_XE',  'Phí trông giữ phương tiện','MANDATORY', 1200000, 'xe',      'Phí gửi ô tô / xe máy hàng tháng'),
(4, 'QUY_NGHEO',   'Ủng hộ Quỹ Vì người nghèo','VOLUNTARY', 0,       'tuy_tam', 'Đóng góp tự nguyện theo đợt');

INSERT IGNORE INTO fee_campaigns (id, campaign_name, fee_type_id, billing_month, billing_year, due_date, status) VALUES
(1, 'Phí dịch vụ tháng 10/2026',      1, 10, 2026, '2026-10-25', 'CLOSED'),
(2, 'Phí dịch vụ tháng 11/2026',      1, 11, 2026, '2026-11-25', 'OPEN'),
(3, 'Phí quản lý tháng 11/2026',      2, 11, 2026, '2026-11-25', 'OPEN'),
(4, 'Phí gửi xe tháng 11/2026',       3, 11, 2026, '2026-11-25', 'OPEN'),
(5, 'Đợt ủng hộ Quỹ Vì người nghèo',  4, 11, 2026, '2026-11-30', 'OPEN');

INSERT IGNORE INTO fee_records (id, household_id, campaign_id, amount_due, amount_paid, status) VALUES
-- Dot 1 (Thang 10 - Da thu du 100%)
(1,  1, 1, 528500,  528500,  'PAID'),
(2,  2, 1, 644000,  644000,  'PAID'),
(3,  3, 1, 528500,  528500,  'PAID'),
(4,  4, 1, 770000,  770000,  'PAID'),
-- Dot 2 (Phi dich vu thang 11)
(5,  1, 2, 528500,  528500,  'PAID'),
(6,  2, 2, 644000,  300000,  'PARTIAL'),
(7,  3, 2, 528500,  0,       'UNPAID'),
(8,  4, 2, 770000,  770000,  'PAID'),
-- Dot 3 (Phi quan ly thang 11)
(9,  1, 3, 377500,  377500,  'PAID'),
(10, 2, 3, 460000,  0,       'UNPAID'),
(11, 3, 3, 377500,  0,       'UNPAID'),
(12, 4, 3, 550000,  550000,  'PAID'),
-- Dot 4 (Phi gui xe thang 11)
(13, 1, 4, 1270000, 1270000, 'PAID'),
(14, 2, 4, 70000,   70000,   'PAID'),
(15, 4, 4, 1200000, 600000,  'PARTIAL'),
-- Dot 5 (Dong gop tu nguyen)
(16, 1, 5, 200000,  200000,  'PAID'),
(17, 4, 5, 500000,  500000,  'PAID');

INSERT IGNORE INTO payments (id, fee_record_id, amount, payment_date, payment_method, payer_name, note, created_by) VALUES
(1,  1,  528500,  '2026-10-15 09:30:00', 'BANK_TRANSFER', 'Trần Minh Tuấn', 'Chuyển khoản phí DV T10', 1),
(2,  2,  644000,  '2026-10-18 14:15:00', 'CASH',          'Lê Thị Hương',   'Nộp tiền mặt tại quầy',   1),
(3,  3,  528500,  '2026-10-20 16:00:00', 'BANK_TRANSFER', 'Phạm Quốc Bảo',  'Chuyển khoản phí DV T10', 1),
(4,  4,  770000,  '2026-10-21 10:05:00', 'BANK_TRANSFER', 'Nguyễn Thu Hà',  'Chuyển khoản phí DV T10', 1),
(5,  5,  528500,  '2026-11-10 08:45:00', 'BANK_TRANSFER', 'Trần Minh Tuấn', 'Chuyển khoản phí DV T11', 1),
(6,  6,  300000,  '2026-11-12 11:20:00', 'CASH',          'Lê Thị Hương',   'Đóng trước một phần T11', 1),
(7,  8,  770000,  '2026-11-14 15:10:00', 'BANK_TRANSFER', 'Nguyễn Thu Hà',  'Chuyển khoản phí DV T11', 1),
(8,  9,  377500,  '2026-11-10 08:46:00', 'BANK_TRANSFER', 'Trần Minh Tuấn', 'Chuyển khoản phí QL T11', 1),
(9,  12, 550000,  '2026-11-14 15:12:00', 'BANK_TRANSFER', 'Nguyễn Thu Hà',  'Chuyển khoản phí QL T11', 1),
(10, 13, 1270000, '2026-11-15 17:00:00', 'BANK_TRANSFER', 'Trần Minh Tuấn', 'Phí gửi 1 ô tô + 1 xe máy', 1),
(11, 14, 70000,   '2026-11-16 09:00:00', 'CASH',          'Lê Thị Hương',   'Phí gửi 1 xe máy',        1),
(12, 15, 600000,  '2026-11-18 14:30:00', 'CASH',          'Nguyễn Thu Hà',  'Nộp 50% phí gửi ô tô',    1),
(13, 16, 200000,  '2026-11-19 10:00:00', 'CASH',          'Trần Minh Tuấn', 'Ủng hộ quỹ vì người nghèo',1),
(14, 17, 500000,  '2026-11-20 16:40:00', 'BANK_TRANSFER', 'Nguyễn Thu Hà',  'Ủng hộ quỹ vì người nghèo',1);
INSERT INTO household_members(resident_id,household_id,relation_to_owner,start_date)
SELECT r.id,r.household_id,r.relation_to_owner,h.move_in_date FROM residents r
JOIN households h ON h.id=r.household_id
WHERE NOT EXISTS(SELECT 1 FROM household_members m WHERE m.resident_id=r.id);
*/
