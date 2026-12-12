# Hướng dẫn chạy BlueMoon-Management bằng Docker

## 1. Yêu cầu

- Windows 10/11 và Docker Desktop đã cài, đang chạy.
- Docker Desktop dùng Linux containers / WSL 2 backend.
- Không cần cài Java, Maven, Node.js hoặc MySQL trên Windows nếu chạy cả ba dịch vụ bằng Compose.

Kiểm tra trong PowerShell:

```powershell
docker version
docker compose version
```

Lệnh `docker version` cần hiển thị cả phần Client và Server. Nếu chỉ có Client, hãy mở Docker Desktop và chờ Engine khởi động.

## 2. Mở đúng thư mục

Giải nén ZIP, sau đó mở thư mục `BlueMoon-Management` — thư mục chứa đồng thời `backend`, `frontend`, `database` và `docker-compose.yml`.

Mở PowerShell tại thư mục đó và kiểm tra:

```powershell
Get-ChildItem
```

Bạn phải nhìn thấy `backend`, `frontend`, `database`, `docker-compose.yml`.

## 3. Khởi chạy cả website

Trong PowerShell, đặt mật khẩu MySQL cho phiên hiện tại trước khi chạy Compose:

```powershell
$env:MYSQL_ROOT_PASSWORD = "<your-mysql-root-password>"
```

Thay `<your-mysql-root-password>` bằng mật khẩu bạn muốn dùng. Không chia sẻ hoặc commit mật khẩu này.
Nếu volume MySQL đã được khởi tạo trước đó, hãy đặt mật khẩu root hiện tại của volume; đổi biến môi trường không tự đổi mật khẩu bên trong database. Muốn khởi tạo lại bằng mật khẩu mới thì xem cảnh báo xóa dữ liệu ở mục 7.

```powershell
docker compose up --build
```

Lần đầu Docker sẽ tải MySQL, Maven/JDK và Node image, cài dependencies, build backend rồi khởi động frontend. Giữ cửa sổ terminal này mở để xem log.

Sau khi các dịch vụ khởi động:

- Frontend: http://localhost:5173
- Backend API: http://localhost:8080/api
- MySQL từ Windows: `localhost:3306`, database `bluemoon_db`, user `root`, password là giá trị `MYSQL_ROOT_PASSWORD` đã đặt ở trên.

Frontend được cấu hình gọi backend qua `http://localhost:8080/api`. Backend trong Docker kết nối MySQL qua hostname nội bộ `mysql:3306` — không đổi địa chỉ này thành `localhost` trong cấu hình Docker.

## 4. Đăng nhập

Dữ liệu mẫu trong `database/seed_data.sql` khai báo tài khoản:

- Username: `admin`
- Password: `Admin@123`

Bản ZIP đã sửa hash BCrypt của tài khoản mẫu để khớp với mật khẩu khai báo trong file SQL. Nếu database đã được khởi tạo trước đó trong volume cũ, MySQL sẽ không chạy lại `seed_data.sql`; khi đó cần reset volume theo mục 7 hoặc tạo tài khoản ở trang `/register`.

## 5. Lệnh Docker thường dùng

Xem trạng thái:

```powershell
docker compose ps
```

Xem log cả ba dịch vụ:

```powershell
docker compose logs -f
```

Xem log backend:

```powershell
docker compose logs -f backend
```

Xem log MySQL:

```powershell
docker compose logs -f mysql
```

Dừng website nhưng giữ nguyên database:

```powershell
docker compose down
```

Chạy lại:

```powershell
docker compose up -d
```

Build lại sau khi sửa source:

```powershell
docker compose up --build -d
```

## 6. Nếu cổng đang bị chiếm

Kiểm tra các cổng 3306, 8080, 5173:

```powershell
netstat -ano | findstr :3306
netstat -ano | findstr :8080
netstat -ano | findstr :5173
```

Nếu máy đã có MySQL chạy trên 3306, có thể đổi phần publish của MySQL trong `docker-compose.yml` từ:

```yaml
ports:
  - "3306:3306"
```

thành:

```yaml
ports:
  - "3307:3306"
```

Backend vẫn dùng `mysql:3306` bên trong Docker, không cần đổi `SPRING_DATASOURCE_URL`. Khi kết nối từ MySQL Workbench/VS Code trên Windows thì dùng port `3307`.

Nếu frontend port 5173 bị chiếm, hãy dừng ứng dụng khác đang dùng port đó hoặc đổi cổng host thành `5174:5173`; tuy nhiên backend CORS trong source hiện chỉ cho phép `http://localhost:5173`, nên khi đổi frontend sang 5174 cần sửa `backend/src/main/java/vn/bluemoon/config/CorsConfig.java` để thêm origin `http://localhost:5174`.

## 7. Reset sạch database (CẢNH BÁO: XÓA DỮ LIỆU)

Chỉ dùng khi muốn xóa toàn bộ dữ liệu MySQL trong volume và khởi tạo lại schema + dữ liệu mẫu:

```powershell
docker compose down -v
docker compose up --build
```

`down -v` xóa volume `bluemoon_mysql_data`; mọi dữ liệu đã nhập trong website sẽ mất. Không dùng lệnh này nếu cần giữ dữ liệu.

## 8. Nếu backend không kết nối được MySQL

Đợi MySQL healthy:

```powershell
docker compose ps
```

Trong Compose, backend phải dùng `mysql:3306` (hostname service), không phải `localhost:3306`. Cấu hình datasource được truyền bằng các biến `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` trong `docker-compose.yml`.

Nếu cần xem log chi tiết:

```powershell
docker compose logs --tail=200 mysql backend
```

## 9. Chạy kiểu nhẹ hơn: chỉ MySQL trong Docker, frontend/backend chạy local

Nếu không muốn chạy cả ba container cùng lúc:

1. Tại thư mục `BlueMoon-Management`, bật MySQL:

   ```powershell
   $env:MYSQL_ROOT_PASSWORD = "<your-mysql-root-password>"
   docker compose up -d mysql
   ```

2. Mở terminal thứ nhất, đặt cùng biến môi trường (mỗi cửa sổ PowerShell có môi trường riêng), rồi chạy backend:

   ```powershell
   $env:MYSQL_ROOT_PASSWORD = "<your-mysql-root-password>"
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

   Cần JDK 17 trở lên. `application.yml` dùng `localhost:3306`, username `root` và password từ biến môi trường `MYSQL_ROOT_PASSWORD`, khớp với MySQL Compose.

3. Mở terminal thứ hai:

   ```powershell
   cd frontend
   npm ci
   npm run dev
   ```

   Cần Node.js tương thích Vite 8 (20.19+ hoặc 22.12+). Frontend chạy ở http://localhost:5173.

Lưu ý: cả hai cách chạy đều cần database đã được tạo bằng `database/schema.sql` và nạp dữ liệu từ `database/seed_data.sql`. Khi dùng `docker compose up -d mysql` lần đầu với volume trống, hai file này được MySQL tự chạy theo thứ tự.
