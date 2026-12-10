# BlueMoon Management

Ứng dụng quản lý chung cư BlueMoon dùng Spring Boot, React và MySQL.

## Run the application on Windows

Install and start [Docker Desktop](https://www.docker.com/products/docker-desktop/) once. You do not need to install Java, Node.js, Maven, or MySQL separately.

Then either:

- Double-click `start.bat`; or
- Open a terminal in this folder and run:

  ```powershell
  docker compose up --build
  ```

The first run downloads the required images and builds the application, so it may take a few minutes. When the services start, open **http://localhost:5174**. The containers run in the background, so you can close the terminal or VS Code without stopping the app.

After the containers have been started once, Docker Desktop will automatically restart them when it starts. To stop the application and disable that automatic restart, run `docker compose down` in this folder. To start it manually again, run `start.bat` or `docker compose up -d`.

The database and sample data are initialized automatically the first time the database volume is created. The database is kept when you stop the application. To remove the database and its data as well, run `docker compose down --volumes`.

The default database password in `compose.yaml` is for local development only. Do not use it for a public deployment.

The app uses host ports `8081` and `5174` to avoid conflicting with the usual local backend and frontend ports. If either is already in use, create a `.env` file next to `compose.yaml` with:

```dotenv
BACKEND_PORT=8082
FRONTEND_PORT=5175
VITE_API_URL=http://localhost:8082/api
```

Then run `docker compose up --build` again and open **http://localhost:5175**.

## Chức năng UC16–UC21

| Use case | Giao diện | Chức năng |
| --- | --- | --- |
| UC16 | `/fees` | Ghi nhận thanh toán từng phần hoặc đầy đủ. |
| UC17 | `/fees` | Theo dõi khoản phải thu, số đã đóng, còn thiếu và quá hạn. |
| UC18 | `/payments` | Tra cứu lịch sử và chi tiết giao dịch. |
| UC19 | `/search` | Tìm căn hộ, hộ gia đình, cư dân và khoản thu. |
| UC20 | `/dashboard` | Tổng quan dân cư, tình trạng thu phí và các đợt thu gần đây. |
| UC21 | `/statistics` | Thống kê theo loại phí, kỳ thu hoặc trạng thái, xem chi tiết từng nhóm. |

Phí bắt buộc được tính công nợ và tỷ lệ hoàn thành; đóng góp tự nguyện được tổng hợp riêng. Ghi nhận thanh toán dùng transaction và khóa khoản phải thu để tránh thu vượt số còn thiếu khi nhiều người thao tác đồng thời.

Trang thống kê chọn **kỳ thu theo tháng**, với số đã thu lũy kế hiện tại. Trang lịch sử lọc theo **ngày thực nộp**. UC21 yêu cầu ngày bắt đầu, ngày kết thúc và tiêu chí; trang tự điền khoảng năm hiện tại khi mở hoặc đặt lại.

## Kiểm thử

Tại `backend`, với JDK 17 trở lên:

```powershell
.\mvnw.cmd test
```

Kiểm thử dùng H2 trong bộ nhớ, không thay đổi MySQL của nhóm. Các trường hợp bao gồm thanh toán từng phần, kiểm tra dữ liệu, hoàn tác khi lỗi, thu đồng thời, tra cứu và thống kê.

Tại `frontend`, với Node.js và pnpm:

```powershell
pnpm install --frozen-lockfile
pnpm build
pnpm lint
```

## Chạy thử với dữ liệu tạm

Tại `backend`:

```powershell
.\mvnw.cmd spring-boot:test-run "-Dspring-boot.run.main-class=vn.bluemoon.PreviewApplication"
```

Chờ dòng `PREVIEW_READY`. Backend dùng H2 riêng tại cổng 18081; tài khoản của bản thử là `admin / Admin@123`. Dữ liệu được tạo lại mỗi lần khởi động tiến trình này.

Tại `frontend`:

```powershell
$env:VITE_API_URL='http://localhost:18081/api'
pnpm dev --host 127.0.0.1 --port 15174 --strictPort
```

Mở `http://localhost:15174`. Script `scripts/verify-use-cases.cjs` kiểm tra luồng giao diện và cần Playwright; có thể chỉ định module và trình duyệt bằng `PLAYWRIGHT_MODULE` và `BROWSER_EXECUTABLE`. Script ghi một thanh toán mẫu vào H2, nên chạy với bộ dữ liệu thử mới.

Đã kiểm tra bằng H2 và trình duyệt; cần nghiệm thu thêm trên Docker/MySQL 8.4. API chưa có khóa idempotency cho yêu cầu gửi lại sau lỗi mạng, vì vậy cần đối chiếu lịch sử nếu chưa rõ kết quả thanh toán.
