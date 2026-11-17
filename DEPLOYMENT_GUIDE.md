# IntelliHire – Triển khai hạ tầng Sprint 5

## Phạm vi bàn giao

Sprint 5 của người A cung cấp CI, schema PostgreSQL, Kafka topics, Compose
và frontend đi qua Gateway. Cấu hình phục vụ phát triển/demo local; khi đưa lên
máy chủ công khai cần TLS và giới hạn truy cập các cổng hạ tầng.

| Thành phần | Port nội bộ | Schema |
|---|---:|---|
| Frontend Nginx | 8080 (publish ra localhost:4200) | — |
| Gateway | 8080 | — |
| Eureka | 8761 | — |
| Auth | 8090 | auth |
| Question | 8081 | question |
| Resume | 8082 | resume |
| Interview | 8083 | interviews |
| Grading | 8084 | grading |
| Report | 8085 | report |

Frontend dùng URL tương đối `/api`; proxy local hoặc Nginx chuyển tiếp nguyên
đường dẫn đến Gateway. Gateway bỏ prefix `/api` cho Auth, giữ prefix này cho
các service còn lại. Browser không gọi trực tiếp cổng backend.

Question và Grading đã có implementation trên `develop`; Interview đã bổ sung
migration và cấu hình topic. Compose ánh xạ `DB_USER`/`DB_PASS` cho Interview,
`DATABASE_*` cho Grading, chọn schema `grading` qua JDBC và đăng ký tên
`grading-service` đúng route Gateway. Địa chỉ Eureka được cung cấp qua cả
`EUREKA_URL` và property Spring để các cấu hình service hiện tại cùng sử dụng.

**Tích hợp còn cần xác nhận:** xác thực STOMP qua Gateway cần phối hợp A/C.
Các vấn đề JWT Gateway, quyền sở
hữu Report và transaction đăng nhập sai Auth cần PR riêng trước khi phát hành.
Do đó Compose không phải bằng chứng luồng phỏng vấn → chấm → báo cáo đã hoàn thành.

## Chuẩn bị

- Docker Engine và Compose v2 trở lên.
- Nếu chạy ngoài Docker: JDK 21, Maven 3.9+, Node.js 20 và npm 10+.

```bash
cp .env.example .env
openssl rand -hex 32
```

Điền chuỗi vừa sinh vào `JWT_SECRET` trong `.env`. Auth/Gateway dùng cùng
chuỗi UTF-8, không giải mã base64. Đổi mật khẩu DB/MinIO theo môi trường;
cấu hình SMTP cho Auth profile `prod`, OAuth và OpenRouter nếu sử dụng.

Template dùng localhost để chạy bằng IDE; Compose ghi đè các host hạ tầng
thành tên container. `GATEWAY_PORT`/`FRONTEND_PORT` điều khiển port publish.
Nếu đổi port frontend, cập nhật cả `APP_BASE_URL`, CORS và OAuth redirect URI.
Nếu dùng file môi trường riêng, truyền cả `ENV_FILE=/đường/dẫn/file.env` và
`docker compose --env-file /đường/dẫn/file.env ...` để cấu hình interpolation
và environment của container cùng lấy một nguồn.

Kiểm tra cấu hình mà không in thông tin bí mật:

```bash
docker compose config --quiet
```

## Chạy Docker Compose

```bash
docker compose up -d --wait postgres redis kafka minio
docker compose run --rm kafka-init
```

Kafka dùng `apache/kafka:3.8.1`, KRaft một broker; image `bitnami/kafka:3.7`
cũ không còn pull được. Client Docker dùng `kafka:29092`, client host dùng
`localhost:9092`. Job `kafka-init` tạo idempotent các topic `answers_submitted`,
`session_completed`, `grading_completed`, theo tên cấu hình trong `.env`.

Script `docker/postgres/init-schemas.sql` tạo sáu schema bằng user đang kết nối,
hỗ trợ `DB_USERNAME` tùy chỉnh. Script chỉ tự chạy với volume Postgres mới.
Flyway từng service chịu trách nhiệm tạo bảng bên trong schema.
Auth cấu hình cả Hikari `schema`, để JdbcTemplate dùng cùng schema với
Hibernate/Flyway. Chỉ đặt `hibernate.default_schema` chưa đủ cho JdbcTemplate.

**Đã có volume DB:** áp dụng schema bổ sung mà giữ dữ liệu:

```bash
docker compose exec -T postgres sh -ec 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < docker/postgres/init-schemas.sql
```

Chạy các service thuộc A và frontend:

```bash
docker compose up -d --build eureka gateway auth report frontend
docker compose ps -a
docker compose logs --tail=100 auth report gateway
```

Frontend: `http://localhost:4200`; Gateway: `http://localhost:8080`;
Eureka: `http://localhost:8761`. Đợi backend đăng ký Eureka và Gateway cập nhật
instance. `depends_on`/healthcheck hạ tầng không thay thế readiness ứng dụng.

Frontend build bằng `npm ci`/Angular production, Nginx chạy user `nginx`,
có Angular routing fallback và proxy `/api/`, `/ws/` đến Gateway. Proxy `/ws/`
chỉ cung cấp transport, chưa giải quyết xác thực STOMP còn tồn đọng.
Production build không inline Google Fonts để không phụ thuộc kết nối tới
Google trong container/CI; browser vẫn tải stylesheet font đã khai báo trong CSS.

Để kiểm tra các backend nghiệp vụ đã tích hợp từ `develop`, chạy thêm:

```bash
docker compose up -d --build question resume interviews grading
```

Kiểm tra log Resume/MinIO khi thử upload/parse thật. Dừng hệ thống và giữ dữ liệu:

```bash
docker compose down
```

Không dùng `down -v` để chữa lỗi schema: lệnh đó xóa dữ liệu volume của project.

## Chạy bằng IDE hoặc Maven

Chạy hạ tầng bằng Compose. Mở terminal riêng cho Eureka, Auth, Report và Gateway,
chạy Maven tại thư mục service. Copy `.env` gốc vào thư mục service nếu chạy từ
thư mục đó (`spring-dotenv` đọc theo thư mục làm việc); không commit `.env`.

Ví dụ Auth:

```bash
cd intelli-hire-auth
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Auth profile `dev` dùng ConsoleEmailService, profile `prod` dùng SMTP.
Không đưa email/token thật trong log công khai.

Frontend local:

```bash
cd intelli-hire-uiux/intelli-hire-frontend
npm ci
npm start
```

`proxy.conf.json` chuyển `/api` và `/ws` tới Gateway, không rewrite prefix.
Giữ proxy cho dev server; production dùng Nginx.

## Smoke test qua Gateway

```bash
curl --fail http://localhost:8080/actuator/health

curl -i http://localhost:8080/api/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"candidate@example.com","username":"candidate01","password":"Password@123","confirmPassword":"Password@123","firstName":"Van A","lastName":"Nguyen"}'
```

Xác thực email bằng token nhận được, sau đó đăng nhập:

```bash
curl -i http://localhost:8080/api/v1/auth/verify-email \
  -H 'Content-Type: application/json' \
  -d '{"token":"<email-verification-token>"}'

curl -i http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"identifier":"candidate01","password":"Password@123"}'
```

Lấy `data.access_token`/`data.account_id`, thay các placeholder sau bằng giá trị
của chính tài khoản kiểm thử:

```bash
curl -i http://localhost:8080/api/v1/profiles/me \
  -H 'Authorization: Bearer <access-token>'

curl -i 'http://localhost:8080/api/v1/reports/history/<account-id>' \
  -H 'Authorization: Bearer <access-token>'

curl -i 'http://localhost:8080/api/v1/reports/stats/<account-id>' \
  -H 'Authorization: Bearer <access-token>'
```

Protected API không có Bearer phải trả 401. Gateway xóa identity headers client
gửi và tự gắn từ token. Report còn cần ownership ở PR riêng.

## CI và điều kiện merge

Workflow `.github/workflows/ci.yml` chạy khi push hoặc mở PR vào `develop`/`main`:

- Tám backend: JDK 21, `mvn clean verify`; cache theo pom từng service.
- Maven truyền `-Dapi.version=1.44` để Testcontainers 1.20.x kết nối được với
  Docker engine mới. Khi chạy test dùng container trên máy local gặp lỗi
  `client version 1.32 is too old`, thêm cùng tham số này vào lệnh Maven.
- Frontend: Node.js 20, cache theo lockfile đúng frontend, `npm ci`, production
  build; không fallback npm install khi lockfile lệch.
- Compose: validation với `.env.example`/JWT giả chỉ dùng cho bước kiểm tra.
- Workflow chỉ có quyền đọc repo, từng job có timeout.

Ví dụ kiểm tra local:

```bash
mvn --batch-mode --no-transfer-progress clean verify -f intelli-hire-auth/pom.xml
mvn --batch-mode --no-transfer-progress clean verify -f intelli-hire-report/pom.xml
```

CI xanh chưa chứng minh E2E: integration Report dùng H2, tắt Flyway và Kafka
listener. Maintainer cần bật review/required checks trong branch protection
hoặc ruleset GitHub; YAML không tự chặn nút merge.

## Xử lý sự cố

- Schema thiếu: áp dụng script bằng `psql` như trên, giữ nguyên volume.
- Gateway 503: kiểm tra backend UP trên Eureka, log startup/migration và thời
  gian đồng bộ discovery.
- JWT lỗi chữ ký: kiểm tra Auth/Gateway dùng cùng key; không in key/token ra log.
- Login 400: request cần `identifier`, không phải `username`.
- OAuth chưa cấu hình: điền client ID/secret, đăng ký redirect URI
  `/auth/callback/google` hoặc `/auth/callback/github` đúng origin frontend.
- Interview/Grading không khởi động: kiểm tra thông tin DB và schema từ Compose,
  migration Flyway và địa chỉ Eureka; không dùng cấu hình IDE với host
  `localhost` để kết nối hạ tầng từ bên trong container.
