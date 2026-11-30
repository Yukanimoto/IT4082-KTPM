# REST API

Base URL: `http://localhost:8080/api`. Ngoại trừ login, gửi `Authorization: Bearer <token>`.

| Method | Endpoint | Body / Query | Thành công |
|---|---|---|---|
| POST | /auth/login | username, password | 200, token + user |
| POST | /auth/register | username, password, fullName, email, phone | 201, hồ sơ STAFF; admin only |
| GET | /auth/profile | — | 200, hồ sơ |
| PUT | /auth/profile | fullName, email, phone | 200, hồ sơ |
| PUT | /auth/change-password | oldPassword, newPassword | 204 |
| GET | /household-members | householdId, keyword (optional) | 200, danh sách |
| POST | /household-members | householdId, residentId, relation | 201, thành viên |
| PUT | /household-members/{id} | relation | 200, thành viên |
| DELETE | /household-members/{id} | — | 204 |
| GET | /household-members/households | — | 200, danh sách id + label |
| GET | /household-members/available-residents | — | 200, danh sách id + label |

Ví dụ body thêm thành viên: `{"householdId":1,"residentId":3,"relation":"CON"}`.

Quan hệ hợp lệ: `CHU_HO`, `VO_CHONG`, `CON`, `CHA_ME`, `ANH_CHI_EM`, `KHAC`.

Mã lỗi: 400 dữ liệu sai, 401 chưa xác thực hoặc sai thông tin đăng nhập, 403 không đủ quyền, 404 không tìm thấy, 409 vi phạm ràng buộc. Lỗi nghiệp vụ thường trả `{"message":"..."}`; lỗi bảo mật có thể không có body.
