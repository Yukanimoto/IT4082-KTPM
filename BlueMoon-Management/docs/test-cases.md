# Test cases đề xuất (chưa thực thi)

| ID | Tình huống | Kết quả mong đợi |
|---|---|---|
| TC01 | Admin đăng nhập đúng | 200, token và hồ sơ |
| TC02 | Đăng nhập sai mật khẩu | 401 |
| TC03 | Admin tạo tên đăng nhập mới | 201, STAFF, mật khẩu được băm |
| TC04 | Tạo trùng tên đăng nhập | 409 |
| TC05 | STAFF gọi API đăng ký | 403 |
| TC06 | Truy cập hồ sơ không có token | 401 |
| TC07 | Cập nhật tên và email hợp lệ | 200, dữ liệu thay đổi |
| TC08 | Đổi mật khẩu cũ sai | 400 |
| TC09 | Đổi mật khẩu đúng, đăng nhập lại | 204; mật khẩu mới sử dụng được |
| TC10 | Chọn hộ H-1201 | Hiện hai thành viên mẫu |
| TC11 | Thêm resident 3 vào H-1201 với CON | 201 |
| TC12 | Thêm lại resident 3 vào hộ bất kỳ | 409 |
| TC13 | Thêm chủ hộ thứ hai vào H-1201 | 409 |
| TC14 | Thêm thành viên thường vào H-1202 khi chưa có chủ hộ | 400 |
| TC15 | Cập nhật quan hệ thành viên thường | 200 |
| TC16 | Xóa thành viên thường | 204, hồ sơ cư dân còn tồn tại |
| TC17 | Xóa chủ hộ | 400 |
| TC18 | Tìm tên không tồn tại trong hộ | 200, danh sách rỗng |
| TC19 | Hộ không tồn tại | 404 |
| TC20 | Gọi API thành viên với JWT hết hạn | 401 |

Chạy các test trên database demo, khôi phục seed hoặc tạo dữ liệu mới nếu cần. Các kết quả là kỳ vọng thiết kế, chưa phải kết quả chạy thực tế.
