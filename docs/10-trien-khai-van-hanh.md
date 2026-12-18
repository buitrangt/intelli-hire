# 10 – Cấu hình và vận hành

[Hướng dẫn triển khai](../DEPLOYMENT_GUIDE.md) mô tả lệnh khởi động và CI/CD. Đối chiếu [.env.example](../.env.example), [Compose](../docker-compose.yml) và [cấu hình máy chủ](../docker-compose.prod.yml) khi thay đổi môi trường.

## 10.1 Kết nối

| Thành phần | Máy cá nhân | Trong Compose |
|---|---|---|
| Frontend | 4200 (`FRONTEND_PORT`) | frontend:8080 |
| Gateway | 8080 (`GATEWAY_PORT`) | gateway:8080 |
| Eureka | 8761 | eureka:8761 |
| PostgreSQL và Redis | 5432 và 6379 | postgres:5432 và redis:6379 |
| Kafka | 9092 | kafka:29092 |
| MinIO API và console | 9000 và 9001 | minio:9000 và minio:9001 |

Trên server, cấu hình prod chỉ mở frontend tại `127.0.0.1:4200`. Các container chạy dài hạn dùng `unless-stopped` và xoay log JSON tối đa 3 file, mỗi file 10 MB. Sáu service nghiệp vụ dùng cổng [trong mạng nội bộ](README.md).

## 10.2 Biến môi trường

| Nhóm | Cách cấu hình |
|---|---|
| Database | `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` dùng chung cho Compose. Từng service nhận schema riêng. [Script khởi tạo](../docker/postgres/init-schemas.sql) chạy khi tạo data directory. Flyway áp dụng migration khi service khởi động. |
| JWT | Auth và Gateway cần cùng `JWT_SECRET`. Xem [claim, thời hạn và phiên](jwt-contract.md). |
| Web | `APP_BASE_URL` cho link email, `CORS_ALLOWED_ORIGINS` cho Gateway. `WS_ALLOWED_ORIGINS` trong file mẫu chưa được WebSocketConfig dùng. |
| Email | `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM` cho profile prod. Giữ log chứa liên kết xác thực trong môi trường dev riêng. |
| OAuth | Điền ID, secret và redirect URI của Google hoặc GitHub. Callback frontend là `/auth/callback/google` hoặc `/auth/callback/github`. |
| File | `MINIO_ENDPOINT`, `MINIO_ACCESS_KEY`, `MINIO_SECRET_KEY`, `MINIO_BUCKET`. Giữ đồng bộ thông tin đăng nhập với MinIO. |
| AI | `OPENROUTER_BASE_URL`, `OPENROUTER_API_KEY`, `OPENROUTER_MODEL`. Report hỗ trợ `REPORT_AI_MODEL` riêng. |
| Kafka | Giữ tên [ba topic](05-thiet-ke-tich-hop.md) đồng bộ. Interviews khai báo trực tiếp hai tên topic trong YAML, nên đổi riêng biến `KAFKA_TOPIC_*` có thể làm gián đoạn luồng. |

## 10.3 Chẩn đoán

| Dấu hiệu | Kiểm tra |
|---|---|
| HTTP 502/503 | `docker compose ps -a`, log Gateway và đăng ký Eureka. Nếu Gateway vừa được tạo lại, restart frontend để cập nhật DNS của Nginx. |
| Không đăng nhập được | Profile Auth, xác thực email, trạng thái Redis và khóa JWT giữa Auth và Gateway. |
| Không có câu hỏi | Kiểm tra số câu đã duyệt còn hoạt động theo topic, độ khó và loại. Với CV, kiểm tra parse và trạng thái phân tích JD. |
| Chưa có báo cáo | Xem câu trả lời đã lưu, log `interviews grading report` và hai sự kiện kết thúc. Phiên không có câu trả lời bị consumer bỏ qua. |
| Có điểm nhưng thiếu lộ trình | Xem `generation_status`, cấu hình model và log Report. Sau khi sửa lỗi có thể yêu cầu [tạo lại](services/report-service.md). |
| Lỗi migration | Kiểm tra schema đích, lịch sử Flyway và phiên bản image trước khi sửa. Tránh xóa volume để xử lý lỗi nâng cấp. |

## 10.4 Dữ liệu và sao lưu

Compose gắn volume `pgdata` và `miniodata`. Trước khi nâng cấp, sao lưu PostgreSQL và đối tượng MinIO cùng thời điểm, lưu cấu hình bí mật ở nơi được bảo vệ và thử phục hồi trên môi trường cách ly. Kiểm tra số hồ sơ, khả năng tải CV và báo cáo sau phục hồi. Redis và Kafka không có named volume trong Compose này. Kiểm tra các phiên và công việc đang xử lý trước khi tạo lại container.

## 10.5 Kiểm tra trước khi triển khai

- [ ] Kiểm tra [phân quyền](07-bao-mat.md) theo vai trò và chủ sở hữu, hiệu lực JWT sau đăng xuất và quyền gửi, nhận STOMP theo phiên.
- [ ] Dùng profile `prod`, giới hạn cổng công khai và kiểm tra dữ liệu cá nhân trong log, prompt và bản sao lưu.
- [ ] Đối chiếu bộ lọc đếm và chọn câu hỏi. Kiểm tra thang điểm 10, điểm kỹ năng và thống kê sau khi xóa phiên.
- [ ] Kiểm tra kiểu ID trong [sự kiện Kafka](05-thiet-ke-tich-hop.md) và log khi AI hoặc consumer lỗi. Grading và Report chưa tự chuyển sự kiện lỗi sang DLT.
- [ ] Thử SockJS trước khi tăng số replica vì mỗi instance giữ trạng thái riêng của simple broker.

Sau triển khai, đăng nhập và hoàn thành một phiên đến khi có báo cáo. Hai phép thử HTTP của CI chỉ kiểm tra frontend và đường dẫn OAuth.
