# IntelliHire

Nền tảng luyện phỏng vấn kỹ thuật có AI. Tài liệu phân tích & thiết kế: [docs/](docs/README.md).

Ứng viên có thể nhập CV, so khớp với mô tả công việc (JD), luyện phỏng vấn từ ngân hàng câu hỏi hoặc CV, nhận phản hồi từng câu và theo dõi tiến bộ. Quản trị viên quản lý tài khoản, quyền, câu hỏi và báo cáo.

- [Chạy và triển khai](DEPLOYMENT_GUIDE.md) · [Cấu hình mẫu](.env.example)
- [Danh mục REST](docs/api.md) · [WebSocket và Kafka](docs/05-thiet-ke-tich-hop.md) · [JWT](docs/jwt-contract.md)
- [Kiểm thử](docs/09-chien-luoc-kiem-thu.md) · [Vận hành](docs/10-trien-khai-van-hanh.md)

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

## Chạy nhanh bằng Docker

Chỉ cần Docker và Docker Compose; Java, Maven và Node được cài trong các image build.
Nếu chưa có `.env`, copy từ `.env.example` và điền `JWT_SECRET` bằng kết quả
`openssl rand -hex 32`. Không ghi đè `.env` đang có thông tin riêng.

Đặt `SPRING_PROFILES_ACTIVE=dev` trong `.env` để Auth ghi link xác thực và
đặt lại mật khẩu ra log, không cần tài khoản SMTP. Compose đọc giá trị này
và truyền vào các service nghiệp vụ; nếu không đặt thì vẫn dùng `prod`.

```bash
docker compose config --quiet
docker compose up -d --build
docker compose ps -a
docker compose logs -f --tail=100 auth
```

Mở website tại http://localhost:4200. Khi đăng ký, tìm `Verify URL` trong log
Auth và mở link đó. Eureka tại http://localhost:8761, MinIO Console tại
http://localhost:9001 (tài khoản theo `MINIO_ACCESS_KEY` / `MINIO_SECRET_KEY`).

Các hostname nội bộ như `postgres`, `redis`, `kafka`, `eureka`, `minio` được
Compose truyền vào container. Nếu chạy Java trực tiếp trên máy, dùng địa chỉ
`localhost` tương ứng; không copy nguyên cấu hình hostname Docker vào IDE.

Để dùng chức năng AI, điền `OPENROUTER_API_KEY` thật và `OPENROUTER_MODEL`
khả dụng với tài khoản, sau đó chạy lại `docker compose up -d`. Có thể để trống
API key để khởi động ứng dụng, nhưng các chức năng gọi AI sẽ chưa dùng được.

Google/GitHub OAuth là tùy chọn: để trống client ID/secret nếu chưa dùng.
Khi cấu hình nhà cung cấp, dùng callback tương ứng:
`http://localhost:4200/auth/callback/google` và
`http://localhost:4200/auth/callback/github`.

Để dừng, chạy `docker compose down`; dữ liệu PostgreSQL và MinIO vẫn nằm trong
volume. Không thêm `-v` nếu muốn giữ dữ liệu. Script tạo schema chỉ tự chạy khi
PostgreSQL khởi tạo thư mục dữ liệu lần đầu; Flyway tạo/cập nhật bảng khi các
service khởi động.

## Phát triển

Mỗi service có `pom.xml` riêng. Chạy `mvn test` trong module cần sửa. Với Angular, chạy `npm ci` rồi `npm start` trong thư mục frontend khi cổng 4200 còn trống. Xem [hướng dẫn chạy từng phần](DEPLOYMENT_GUIDE.md).

Khi thay đổi hợp đồng, cập nhật controller, DTO, client liên quan và [tài liệu tích hợp](docs/05-thiet-ke-tich-hop.md). Mỗi service sở hữu một schema PostgreSQL. Thêm migration mới trong `src/main/resources/db/migration` và giữ nguyên các migration đã triển khai. Dùng dữ liệu giả cho test và tránh ghi token, khóa API hoặc nội dung CV vào log.
