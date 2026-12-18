# Chạy và triển khai IntelliHire

## Khởi động toàn bộ trên máy cá nhân

Cài Docker và Compose v2. Chạy từ thư mục chứa [docker-compose.yml](docker-compose.yml).

```bash
test -f .env || cp .env.example .env
openssl rand -hex 32
```

Với môi trường mới, đặt kết quả lệnh thứ hai vào `JWT_SECRET` trong `.env`. Giữ nguyên khóa của môi trường đang hoạt động. Dùng `SPRING_PROFILES_ACTIVE=dev` để Auth ghi liên kết xác thực vào log local. Cấu hình OpenRouter nếu cần parse, sinh câu hỏi, chấm và tạo lộ trình. Xem [bảng cấu hình](docs/10-trien-khai-van-hanh.md).

```bash
docker compose config --quiet
docker compose up -d --build
docker compose ps -a
docker compose logs --tail=80 gateway auth
```

Đợi Eureka nhận đăng ký trước khi thử hai đường dẫn sau. Điều chỉnh cổng nếu đã đổi `FRONTEND_PORT`.

```bash
curl -fsS -o /dev/null http://localhost:4200/
curl -fsS http://localhost:4200/api/v1/oauth/providers
```

Cả hai lệnh cần thành công. Lệnh thứ hai kiểm tra cả proxy frontend, Gateway và Auth. Đăng ký tại [ứng dụng](http://localhost:4200), tìm `Verify URL` trong log Auth ở dev, xác thực rồi đăng nhập. Xem [các kịch bản kiểm thử](docs/09-chien-luoc-kiem-thu.md) để kiểm tra sâu hơn.

## Phát triển từng phần

- **Angular**. Khởi động backend bằng `docker compose up -d --build gateway auth question resume interviews grading report`. Nếu frontend Docker đang chạy, dừng riêng bằng `docker compose stop frontend`. Làm theo [README frontend](intelli-hire-uiux/intelli-hire-frontend/README.md).
- **Java**. Dùng JDK 21 và Maven 3.9. Khởi động hạ tầng bằng `docker compose up -d postgres redis kafka kafka-init minio eureka`. Cung cấp biến môi trường trong IDE hoặc shell theo [.env.example](.env.example). Chạy ví dụ `mvn -f intelli-hire-question/pom.xml spring-boot:run`. Khởi động thêm các service phụ thuộc khi kiểm tra luồng liên service.
- **Kết nối**. Trên máy host dùng `localhost:9092` cho Kafka và `http://localhost:8761/eureka` cho discovery. Khi chạy ngoài Docker, tự cung cấp các biến Compose thường ánh xạ, nhất là `DB_NAME`, `DB_SCHEMA`, `DB_USER` và `DB_PASS` của Interviews, `DATABASE_URL`, `DATABASE_USERNAME` và `DATABASE_PASSWORD` và `SPRING_APPLICATION_NAME=grading-service` của Grading. Cấu hình URL JDBC Grading với `currentSchema=grading`. Tên host nội bộ Docker chỉ dùng trong mạng Compose.

Dừng stack local bằng `docker compose down`. Giữ volume để bảo toàn dữ liệu. Xem [xử lý sự cố](docs/10-trien-khai-van-hanh.md).

## Triển khai trên máy chủ

[Workflow](.github/workflows/build.yml) chạy khi push hoặc tạo PR vào `develop` và `main`. Job phát hiện thay đổi chọn module backend và frontend cần build. Khi thiếu mốc so sánh hoặc sửa workflow, CI build toàn bộ. Backend chạy Maven `clean package` kèm test, frontend chạy `npm ci` và build production trên Node 20.

**Push lên `develop` có thể triển khai kể cả khi các job build được bỏ qua.** Job deploy chạy trên runner self-hosted khi pipeline không lỗi và không bị hủy. Chuẩn bị Docker Compose hỗ trợ `!reset` và `!override`, file `~/intelli-hire/.env` trên máy chủ với profile `prod`, SMTP, khóa riêng, URL và callback theo tên miền thật. Reverse proxy trên máy chủ chuyển tiếp cả `/api` và `/ws` cùng SPA đến `127.0.0.1:4200`.

Để kiểm tra cấu hình ngay tại thư mục checkout có `.env` của máy chủ, dùng cùng môi trường với workflow.

```bash
export COMPOSE_PROJECT_NAME=intelli-hire
export COMPOSE_FILE=docker-compose.yml:docker-compose.prod.yml
docker compose config --quiet
docker compose ps -a
```

Runner liên kết file môi trường, build tuần tự chín image ứng dụng, chạy `up -d --remove-orphans` và restart frontend để Nginx phân giải lại Gateway. Hai phép thử HTTP ở trên được lặp tối đa 60 lần, cách nhau 5 giây. Job kiểm tra container thoát hoặc khởi động lại, ngoại trừ `kafka-init`. Khi cần phục hồi, kiểm tra tương thích migration và bản sao lưu trước khi triển khai lại phiên bản ổn định.
