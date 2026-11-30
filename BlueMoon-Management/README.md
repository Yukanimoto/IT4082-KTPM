# BlueMoon – UC01 và UC05

Bản mã nguồn demo độc lập cho hai module. Java 21, Spring Boot 3.4.5, MySQL 8, React 18, Vite 6, Bootstrap 5, Axios.

## 1. Chạy trên Windows (PowerShell)

Cài JDK 21, Maven 3.9+, Node.js 22, MySQL 8. Kiểm tra `java -version`, `mvn -v`, `node -v`.

1. Dùng MySQL Workbench hoặc MySQL CLI (lệnh SOURCE với đường dẫn tuyệt đối) để chạy lần lượt `database/schema.sql` và `database/seed_data.sql`. Chúng tạo database **bluemoon_demo**, không phải database chính của nhóm.
2. Mở terminal trong thư mục `backend`. Đặt biến môi trường cho phiên terminal này. Thay giá trị mật khẩu MySQL và mật khẩu admin bằng giá trị riêng của bạn, không commit bí mật lên GitHub.

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = "MAT_KHAU_MYSQL_CUA_BAN"
$env:ADMIN_PASSWORD = Read-Host "Nhap mat khau admin (it nhat 12 ky tu)"
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
mvn spring-boot:run
```

Nếu MySQL dùng cổng khác, đặt `DB_URL` tương ứng. Tài khoản admin được tạo lần đầu; lần chạy sau không tự đổi mật khẩu admin đã có. JWT_SECRET mới sẽ làm token cũ hết hiệu lực. Với triển khai thật, quản lý khóa qua biến môi trường hoặc secret manager ổn định.

3. Mở terminal thứ hai trong thư mục `frontend`:

```powershell
npm install
npm run dev
```

4. Truy cập http://localhost:5173 và đăng nhập bằng `admin` cùng mật khẩu đã đặt. Backend chạy tại http://localhost:8080. Hộ H-1201 có hai thành viên mẫu, H-1202 chưa có thành viên. Chọn cư dân chưa thuộc hộ để thêm.

## 2. Thiết kế và giới hạn

- UC01: Admin tạo tài khoản STAFF; không mở đăng ký tự do để tránh người ngoài truy cập dữ liệu cư dân. Đây là quy tắc đề xuất, không phải phân quyền đã được nhóm xác nhận.
- Mật khẩu được băm BCrypt; JWT HS256 có thời hạn 30 phút; frontend lưu token trong sessionStorage. Đăng xuất và đổi mật khẩu xóa phiên phía trình duyệt, không thu hồi JWT đã cấp trên thiết bị khác. Trước triển khai thật cần bổ sung thu hồi token, HTTPS, giới hạn thử đăng nhập, nhật ký và kiểm soát truy cập theo vai trò nghiệp vụ.
- UC05: giả định một cư dân chỉ thuộc một hộ tại một thời điểm, mỗi hộ tối đa một chủ hộ, phải thêm chủ hộ trước các thành viên khác. Không xóa hồ sơ cư dân khi xóa quan hệ thành viên. Đổi chủ hộ và lịch sử chuyển hộ nằm ngoài demo. Cần xác nhận nghiệp vụ với nhóm UC03, UC04, UC06.
- Hai entity Household và Resident cùng repository là bản mẫu tối thiểu, không phải module quản lý hộ gia đình/cư dân đầy đủ. Khi tích hợp, thay bằng entity/repository của nhóm và điều chỉnh tên cột, kiểu khóa, API lookup.
- Spring Security Resource Server đảm nhiệm xác thực bearer JWT thay cho filter JWT tự viết. Khi ghép vào nhóm, dùng cấu hình bảo mật chung duy nhất, không sao chép chồng SecurityConfig, MainLayout, AuthContext, AppRoutes hay GlobalExceptionHandler.
- API trả trực tiếp JSON; nếu nhóm dùng ApiResponse/PageResponse, chuyển DTO và Axios theo hợp đồng chung. Danh sách demo chưa phân trang.
- Chưa build hoặc chạy tích hợp do môi trường tạo file không có Maven, MySQL và dependencies Node. Không coi bản demo là bản đã kiểm thử hoàn chỉnh.

Xem `docs/diagrams/usecase/UC01-UC05.md`, `docs/diagrams/sequence/UC01-UC05.md`, `docs/api/api-documentation.md` và `docs/test-cases.md`.

## 3. Cấu trúc nhóm

Thư mục gốc BlueMoon-Management theo Bài tập lớn KTPM.pdf. Các thư mục module ngoài UC01/UC05 được giữ trống để nhóm bổ sung; household/resident chỉ có entity và repository mẫu. Không tạo trang giả hoặc lớp bảo mật không được sử dụng. `fee/feetype` là tên package hợp lệ Java cho mục `fe type` trong PDF. Các thành phần chung chưa dùng (ApiResponse, PageResponse, custom JWT filter, các UI component chưa cần, Maven wrapper, ảnh/logo/ERD) chưa được tạo. `backend/src/main/resources/db/` chứa bản SQL theo cấu trúc nhóm, chưa bật Flyway, chạy SQL thủ công ở database/ như trước. File backend/.env.example chỉ là mẫu, Spring Boot không tự nạp file .env; đặt biến trong terminal như hướng dẫn.

Bản này chỉ điều chỉnh tổ chức thư mục và tách component/CORS; chưa build hoặc kiểm thử tích hợp.
