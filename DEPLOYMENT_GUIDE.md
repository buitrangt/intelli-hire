# IntelliHire – Hướng dẫn triển khai & vận hành hệ thống

Tài liệu này hướng dẫn chi tiết cách thiết lập môi trường, cấu hình và khởi chạy toàn bộ hệ sinh thái vi dịch vụ (Microservices Architecture) của **IntelliHire**.

---

## 1. Tổng quan Kiến trúc & Danh mục Dịch vụ

### Sơ đồ kiến trúc tổng thể
```mermaid
flowchart TD
    Client["Client / Frontend (Angular :4200)"] -->|HTTP / REST| Gateway["Spring Cloud Gateway (:8080)\nJWT Filter & Rate Limiter"]
    Client -.->|WebSocket| Gateway

    Gateway -->|lb://auth-service| Auth["Auth Service (:8090)\nSchema: auth"]
    Gateway -->|lb://report-service| Report["Report Service (:8085)\nSchema: report"]
    Gateway -->|lb://question-service| Question["Question Service (:8081)\nSchema: question"]
    Gateway -->|lb://resume-service| Resume["Resume Service (:8082)\nSchema: resume"]
    Gateway -->|lb://interview-service| Interview["Interview Service (:8083)\nSchema: interviews"]
    Gateway -->|lb://grading-service| Grading["Grading Service (:8086)\nSchema: grading"]

    Auth & Report & Question & Resume & Interview & Grading -->|Đăng ký dịch vụ| Eureka["Eureka Discovery Server (:8761)"]
    
    Grading -->|Publish: grading_completed| Kafka[("Kafka Broker (:9092)")]
    Kafka -->|Consume: grading_completed| Report

    Auth & Report & Question & Resume & Interview & Grading -->|Dữ liệu nghiệp vụ| Postgres[("PostgreSQL 16 (:5432)\nMulti-Schema")]
    Auth & Report & Gateway -->|Session / Cache / RateLimit| Redis[("Redis 7 (:6379)")]
    Resume -->|Lưu trữ file CV / PDF| MinIO[("MinIO (:9000/:9001)")]
```

### Danh mục dịch vụ và cổng (Port Matrix)

| Tên Dịch Vụ | Module | Port nội bộ | Schema Database | Mục đích chính |
|---|---|:---:|:---:|---|
| **Eureka Server** | `intelli-hire-eureka-service` | `8761` | – | Quản lý định danh và trạng thái (Service Discovery) |
| **API Gateway** | `intelli-hire-gateway` | `8080` | – | Cổng vào duy nhất, xác thực JWT, định tuyến, CORS, Rate Limit |
| **Auth Service** | `intelli-hire-auth` | `8090` | `auth` | Quản lý tài khoản, đăng nhập, JWT, OAuth2, RBAC, Profile |
| **Report Service** | `intelli-hire-report` | `8085` | `report` | Tổng hợp điểm, báo cáo buổi phỏng vấn, theo dõi tiến độ kỹ năng |
| **Interview Service** | `intelli-hire-interviews` | `8083` | `interviews` | Phiên phỏng vấn, WebSocket STOMP thời gian thực |
| **Question Service** | `intelli-hire-question` | `8081` | `question` | Ngân hàng câu hỏi, chủ đề, độ khó, rubric chấm điểm |
| **Resume Service** | `intelli-hire-resume` | `8082` | `resume` | Quản lý thông tin hồ sơ ứng viên, tải lên & trích xuất CV |
| **Grading Service** | `intelli-hire-grading` | `8086` | `grading` | Chấm điểm tự động qua OpenRouter AI / LLM Client |
| **Frontend UI** | `intelli-hire-frontend` | `4200` | – | Ứng dụng giao diện người dùng Angular 17+ |

---

## 2. Yêu cầu môi trường (Prerequisites)

1. **Docker & Docker Compose**:
   - Docker Engine phiên bản `24.0+`
   - Docker Compose phiên bản `v2.20+`
2. **Java & Maven** (nếu muốn build/chạy độc lập trên máy chủ):
   - OpenJDK / Eclipse Temurin `21`
   - Apache Maven `3.9+`
3. **Node.js** (nếu chạy frontend độc lập):
   - Node.js phiên bản `20.x LTS`
   - npm `10.x+`

---

## 3. Cấu hình biến môi trường (`.env`)

Trước khi khởi động, tạo file `.env` từ file mẫu `.env.example`:

```bash
cp .env.example .env
```

### Các thông số quan trọng cần lưu ý trong `.env`:

- **`JWT_SECRET`**: Khóa bí mật dùng để ký và xác thực JWT token (sử dụng thuật toán HS512, tối thiểu 32 bytes base64 hoặc 64 ký tự). Giá trị này phải **đồng nhất** giữa `intelli-hire-auth` và `intelli-hire-gateway`.
- **`DB_USERNAME` / `DB_PASSWORD` / `DB_NAME`**: Thông tin kết nối PostgreSQL (`postgres` / `postgres` / `intellihire`).
- **`EUREKA_URL`**: Địa chỉ Eureka Server (`http://eureka:8761/eureka` trong Docker mạng nội bộ, hoặc `http://localhost:8761/eureka` khi chạy local).
- **`KAFKA_SERVERS`**: Địa chỉ Kafka Broker (`kafka:29092` trong Docker, hoặc `localhost:9092` khi chạy local).
- **`GOOGLE_CLIENT_ID` / `GITHUB_CLIENT_ID`**: Cấu hình OAuth2 tương ứng nếu dùng tính năng đăng nhập mạng xã hội.

---

## 4. Khởi chạy bằng Docker Compose (Khuyến nghị)

Toàn bộ hệ sinh thái được định nghĩa trong file `docker-compose.yml`.

### Bước 1: Khởi động cụm hạ tầng cơ sở
Khởi chạy PostgreSQL, Redis, Kafka và MinIO trước:

```bash
docker compose up -d postgres redis kafka minio
```

Script `docker/postgres/init-schemas.sql` sẽ tự động tạo đủ 6 schema (`auth`, `report`, `question`, `resume`, `interviews`, `grading`).

### Bước 2: Khởi động Eureka Server & API Gateway
```bash
docker compose up -d eureka
# Đợi 5-10 giây để Eureka khởi động xong, sau đó bật Gateway:
docker compose up -d gateway
```

### Bước 3: Khởi động các Microservices
```bash
docker compose up -d auth report interviews question resume grading
```

### Bước 4: Kiểm tra trạng thái toàn bộ containers
```bash
docker compose ps
```

Xem log thời gian thực của một service:
```bash
docker compose logs -f auth
docker compose logs -f gateway
docker compose logs -f report
```

### Dừng hệ thống
```bash
docker compose down
# Hoặc dừng và xóa sạch dữ liệu volumes:
docker compose down -v
```

---

## 5. Khởi chạy cục bộ phục vụ Lập trình (Local Development)

Nếu muốn debug hoặc lập trình từng service bằng IDE (IntelliJ IDEA / Eclipse / VS Code):

### Bước 1: Khởi động hạ tầng nền tảng bằng Docker
```bash
docker compose up -d postgres redis kafka minio
```

### Bước 2: Khởi chạy Eureka Server
```bash
cd intelli-hire-eureka-service
mvn spring-boot:run
```
Kiểm tra giao diện Eureka Dashboard tại: `http://localhost:8761`

### Bước 3: Khởi chạy Auth Service
```bash
cd intelli-hire-auth
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### Bước 4: Khởi chạy Report Service
```bash
cd intelli-hire-report
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### Bước 5: Khởi chạy API Gateway
```bash
cd intelli-hire-gateway
mvn spring-boot:run
```

### Bước 6: Khởi chạy Frontend (Angular)
```bash
cd intelli-hire-uiux/intelli-hire-frontend
npm install
npm start
```
Ứng dụng giao diện sẽ chạy tại: `http://localhost:4200` và tự động kết nối qua API Gateway tại `http://localhost:8080`.

---

## 6. Kiểm tra & Smoke Test hệ thống qua Gateway

Tất cả các lệnh gọi API từ client hoặc kiểm thử **bắt buộc đi qua API Gateway tại cổng `8080`**.

### 1. Kiểm tra sức khỏe dịch vụ (Health Check)
- **Gateway Health:** `curl http://localhost:8080/actuator/health`
- **Eureka Dashboard:** Mở trình duyệt truy cập `http://localhost:8761` xem danh sách các service đã đăng ký UP (`AUTH-SERVICE`, `REPORT-SERVICE`,...).

### 2. Smoke Test Auth Service qua Gateway
**Đăng ký tài khoản mới:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "candidate@example.com",
    "username": "candidate01",
    "password": "Password@123",
    "full_name": "Nguyen Van A"
  }'
```

**Đăng nhập lấy Access Token:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "candidate01",
    "password": "Password@123"
  }'
```
Lưu lại `access_token` từ phản hồi JSON.

**Truy cập Profile qua Bearer Token:**
```bash
curl -X GET http://localhost:8080/api/v1/profiles/me \
  -H "Authorization: Bearer <access_token>"
```

### 3. Smoke Test Report Service qua Gateway
**Tạo báo cáo phỏng vấn:**
```bash
curl -X POST http://localhost:8080/api/v1/reports \
  -H "Content-Type: application/json" \
  -d '{
    "session_id": "session-test-001",
    "user_id": 1,
    "topic": "Java Core",
    "summary": "Ứng viên trả lời tốt các câu hỏi về OOP và Concurrency",
    "question_scores": [
      {
        "question_id": "q-01",
        "question_text": "Trình bày về nguyên lý SOLID",
        "answer_text": "SOLID là tập hợp 5 nguyên tắc...",
        "score": 9.0,
        "max_score": 10.0,
        "feedback": "Rất chi tiết",
        "skill_name": "OOP"
      }
    ]
  }'
```

**Xem lịch sử báo cáo của người dùng:**
```bash
curl -X GET http://localhost:8080/api/v1/reports/history/1
```

**Xem thống kê và tiến độ kỹ năng:**
```bash
curl -X GET http://localhost:8080/api/v1/reports/stats/1
curl -X GET http://localhost:8080/api/v1/reports/progress/1
```

---

## 7. Xử lý sự cố thường gặp (Troubleshooting)

1. **Lỗi `Schema "auth" / "report" not found` khi khởi động:**
   - Nguyên nhân: PostgreSQL chưa khởi tạo schema tương ứng.
   - Khắc phục: Chạy lệnh SQL trong file `docker/postgres/init-schemas.sql` hoặc xóa volume postgres để container chạy lại script khởi tạo: `docker compose down -v && docker compose up -d postgres`.
2. **Lỗi `JWT signature does not match locally computed signature`:**
   - Nguyên nhân: Giá trị `JWT_SECRET` trong `.env` của `intelli-hire-gateway` khác với `intelli-hire-auth`.
   - Khắc phục: Đảm bảo cả hai dịch vụ cùng đọc chung biến `JWT_SECRET` từ `.env`.
3. **Gateway trả về lỗi `503 Service Unavailable`:**
   - Nguyên nhân: Microservice đích chưa đăng ký thành công lên Eureka Server hoặc Eureka Client đang trong quá trình heartbeat ban đầu.
   - Khắc phục: Đợi 15-30 giây để Eureka đồng bộ metadata, hoặc kiểm tra dashboard `http://localhost:8761` để xem instance service đã ở trạng thái `UP` chưa.
