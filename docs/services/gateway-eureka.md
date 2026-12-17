# API Gateway & Service Discovery – Thiết kế chi tiết

Repo `intelli-hire-gateway` cung cấp API Gateway làm điểm vào duy nhất của hệ thống; repo `intelli-hire-eureka-service` cung cấp service discovery. Gateway gom xác thực, và CORS về một chỗ.

## 1. Vai trò

| Mối quan tâm | Thiết kế |
|---|---|
| Điểm vào | Một điểm vào duy nhất `:8080` cho REST và WebSocket |
| Xác thực | Gateway xác thực JWT, **ghi đè** header `X-User-*`; question, resume, interviews, grading, report tin các header này vì chỉ nhận request từ gateway |
| CORS | Tập trung ở gateway |
| Rate limit | Có `KeyResolver`, các route YAML chưa bật `RequestRateLimiter` |
| Định tuyến | Eureka + `lb://`, không cấu hình cứng URL service |

## 2. Kiến trúc

```mermaid
flowchart LR
    FE[SPA] -->|HTTPS /api/**, /ws/**| GW
    subgraph GW[Spring Cloud Gateway :8080]
        F1[CorsFilter] --> F3[JwtAuthenticationFilter] --> R[Routes]
    end
    R -->|lb://auth-service| A[auth]
    R -->|lb://question-service| Q[question]
    R -->|lb://resume-service| RS[resume]
    R -->|lb://interview-service| I[interviews]
    R -->|lb://grading-service| G[grading]
    R -->|lb://report-service| RP[report]
    GW -.-> E[(Eureka :8761)]
    A & Q & RS & I & G & RP -. register .-> E
```

## 3. Bảng route

| Path vào gateway | Service | Rewrite | Public |
|---|---|---|---|
| `/api/v1/auth/**`, `/api/v1/oauth/**` | auth-service | bỏ `/api` | một phần (login, register, refresh, forgot/reset, verify, resend-verification, oauth providers/authorize/callback) |
| `/api/v1/profiles/**`, `/api/v1/accounts/**` | auth-service | bỏ `/api` | – |
| `/api/v1/admin/questions/**` | question-service | giữ | – |
| `/api/v1/admin/**` | auth-service | bỏ `/api` | – |
| `/api/v1/questions/**`, `/topics/**`, `/tags/**`, `/difficulties/**`, `/study-articles/**` | question-service | giữ | – |
| `/api/v1/resumes/**`, `/skills/**`, `/parse-jobs/**`, `/job-descriptions/**`, `/jd-analyses/**` | resume-service | giữ | – |
| `/api/v1/interviews/**` | interview-service | giữ | – |
| `/ws/interview/**` | interview-service (WebSocket) | giữ | công khai tại Gateway |
| `/api/v1/gradings/**` | grading-service | giữ | – |
| `/api/v1/reports/**` | report-service | giữ | – |

Thứ tự: route cụ thể (`/admin/questions`) phải đứng trước route rộng (`/admin/**`).

## 4. Xác thực và đăng ký

`JwtAuthenticationFilter` áp dụng cho các route được bảo vệ. Chi tiết kiểm tra chữ ký, header chuyển tiếp và khác biệt với Auth nằm trong [hợp đồng JWT](../jwt-contract.md). Xem [danh sách route và ngoại lệ](../../intelli-hire-gateway/src/main/resources/application.yml).

Khi thêm service, khai báo Eureka client, đặt `spring.application.name` khớp URI `lb://` và cấu hình `eureka.client.service-url.defaultZone` theo môi trường. Kiểm tra đăng ký trên http://localhost:8761 khi chạy local. Gateway không tự tạo route cho mọi controller. Kiểm tra cả path predicate, thứ tự route, context path và `StripPrefix`.

## 5. Eureka server

| Thuộc tính | Giá trị |
|---|---|
| Port | 8761 |
| `register-with-eureka` / `fetch-registry` | false / false |
| Client (mỗi service) | thêm `spring-cloud-starter-netflix-eureka-client`, đặt `spring.application.name` thống nhất (`auth-service`, `question-service`, `resume-service`, `interview-service`, `grading-service`, `report-service`) |
| Heartbeat | mặc định 30 s |

Riêng Grading có tên mặc định `intelli-hire-grading` trong [YAML](../../intelli-hire-grading/src/main/resources/application.yml). Compose đặt `SPRING_APPLICATION_NAME=grading-service` để khớp Gateway. Khi chạy trực tiếp và cần discovery, đặt biến này trong môi trường chạy Grading.
