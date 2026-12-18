# IntelliHire

IntelliHire giúp ứng viên luyện phỏng vấn kỹ thuật với AI. Ứng viên có thể so khớp CV với mô tả công việc (JD), luyện theo CV hoặc ngân hàng câu hỏi, nhận phản hồi từng câu và theo dõi tiến bộ. Quản trị viên quản lý tài khoản, quyền, câu hỏi và báo cáo.

## Chạy nhanh bằng Docker

Từ thư mục gốc, chuẩn bị cấu hình cho lần chạy đầu tiên với Docker Compose v2.

```bash
test -f .env || cp .env.example .env
openssl rand -hex 32
```

Với môi trường mới, đặt kết quả lệnh thứ hai vào `JWT_SECRET` trong `.env`. Giữ nguyên khóa đang sử dụng. Trên máy cá nhân, đặt `SPRING_PROFILES_ACTIVE=dev` để nhận liên kết xác thực qua log Auth. Compose mặc định dùng `prod`.

```bash
docker compose config --quiet
docker compose up -d --build
docker compose ps -a
docker compose logs -f --tail=100 auth
```

Mở website tại http://localhost:4200. Khi đăng ký, tìm `Verify URL` trong log
Auth và mở link đó. Eureka tại http://localhost:8761, MinIO Console tại
http://localhost:9001 (tài khoản theo `MINIO_ACCESS_KEY` / `MINIO_SECRET_KEY`).

Để dùng AI, đặt `OPENROUTER_API_KEY` và `OPENROUTER_MODEL` rồi chạy lại `docker compose up -d`. Có thể bỏ qua cấu hình AI và OAuth khi khởi động lần đầu.

Dừng bằng `docker compose down`. Tránh thêm `-v` nếu cần giữ dữ liệu PostgreSQL và MinIO.

[Tài liệu dự án](docs/README.md) · [Kiểm tra và triển khai](DEPLOYMENT_GUIDE.md) · [Xử lý sự cố](docs/10-trien-khai-van-hanh.md#103-chẩn-đoán)

## Cấu trúc

| Thư mục | Service | Port | Context path | Kiến trúc |
|---|---|---|---|---|
| [intelli-hire-eureka-service](intelli-hire-eureka-service/) | Service discovery | 8761 | – | – |
| [intelli-hire-gateway](intelli-hire-gateway/) | API Gateway | 8080 | – | WebFlux |
| [intelli-hire-auth](intelli-hire-auth/) | auth-service | 8090 | `/` | Hexagonal theo feature |
| [intelli-hire-question](intelli-hire-question/) | question-service | 8081 | `/api` | Layered |
| [intelli-hire-resume](intelli-hire-resume/) | resume-service | 8082 | – | Layered |
| [intelli-hire-interviews](intelli-hire-interviews/) | interview-service | 8083 | – | Layered |
| [intelli-hire-grading](intelli-hire-grading/) | grading-service | 8084 | `/api` | Layered |
| [intelli-hire-report](intelli-hire-report/) | report-service | 8085 | `/api` | Layered |
| [Frontend Angular 19](intelli-hire-uiux/intelli-hire-frontend/) | frontend | 4200 trên máy | `/` | SPA |

Các cổng trong bảng là cổng ứng dụng mặc định. Compose chỉ công bố frontend và Gateway trong nhóm ứng dụng local, ngoài ra còn có Eureka và hạ tầng. Backend dùng Java 21 và Spring Boot 3.4.2.

## Phát triển

Mỗi service có `pom.xml` riêng. Chạy `mvn test` trong module cần sửa. Với Angular, chạy `npm ci` rồi `npm start` trong thư mục frontend khi cổng 4200 còn trống. Xem [hướng dẫn chạy từng phần](DEPLOYMENT_GUIDE.md).

Khi thay đổi hợp đồng, cập nhật controller, DTO, client liên quan và [tài liệu tích hợp](docs/05-thiet-ke-tich-hop.md). Mỗi service sở hữu một schema PostgreSQL. Thêm migration mới trong `src/main/resources/db/migration` và giữ nguyên các migration đã triển khai. Dùng dữ liệu giả cho test và tránh ghi token, khóa API hoặc nội dung CV vào log.
