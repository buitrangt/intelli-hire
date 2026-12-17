# 04 – Kiến trúc tổng thể (HLD)

IntelliHire được thiết kế theo kiến trúc microservice gồm 6 service Spring Boot, mỗi service sở hữu một schema PostgreSQL; giao tiếp đồng bộ qua REST và bất đồng bộ qua Kafka cho chuỗi phỏng vấn → chấm → báo cáo.

## 4.1 Sơ đồ thành phần

### Sơ đồ thành phần logic

Dev proxy Angular và Nginx trong Compose đều chuyển `/api` và `/ws` đến Gateway.

```mermaid
flowchart TB
    FE["Angular SPA<br/>:4200 (ng serve + proxy.conf.json)"]

    FE --> GW[Gateway :8080]
    subgraph Services
        AUTH["auth-service<br/>:8090"]
        QUE["question-service<br/>:8081 · /api"]
        RES["resume-service<br/>:8082"]
        INT["interview-service<br/>:8083 · REST + WS"]
        GRA["grading-service<br/>:8084 · /api"]
        REP["report-service<br/>:8085 · /api"]
    end

    subgraph Infra
        PG[(PostgreSQL<br/>schema/service)]
        RD[(Redis)]
        KF{{Kafka}}
        MN[(MinIO)]
    end

    subgraph External
        LLM[[LLM: OpenAI / Claude /<br/>Gemini / Grok / OpenRouter]]
        SMTP[[SMTP]]
        OA[[Google / GitHub OAuth]]
    end

    GW -->|/api/v1/auth, oauth, profiles, accounts, admin| AUTH
    GW -->|/api/v1/questions, topics, tags...| QUE
    GW -->|/api/v1/resumes, skills, parse-jobs, job-descriptions, jd-analyses| RES
    GW -->|/api/v1/interviews + /ws/interview| INT
    GW -->|/api/v1/gradings| GRA
    GW -->|/api/v1/reports| REP

    INT -->|random hoặc generate| QUE
    QUE -->|profile hoặc practice-profile| RES
    GRA -->|GET /interviews/sessions/:id| INT
    INT -->|POST /gradings/answer| GRA
    INT -- answers_submitted --> KF
    INT -- session_completed --> KF
    KF -- session_completed --> GRA
    GRA -- grading_completed --> KF
    KF -- grading_completed --> REP

    AUTH --- PG & RD
    QUE --- PG & RD
    RES --- PG & RD & MN
    INT --- PG
    GRA --- PG & RD
    REP --- PG & RD

    AUTH -.-> SMTP & OA
    RES -.-> LLM
    QUE -.-> LLM
    GRA -.-> LLM
    REP -.-> LLM
    AUTH --- MN
```

### Định tuyến qua API Gateway

Ở cả local và production, frontend gọi REST và SockJS qua Gateway.

```mermaid
flowchart LR
    FE[Angular SPA] --> GW[API Gateway :8080<br/>verify JWT · route · CORS]
    GW --> EU[(Eureka :8761)]
    GW -->|lb://auth-service| AUTH[auth]
    GW -->|lb://question-service| QUE[question]
    GW -->|lb://resume-service| RES[resume]
    GW -->|lb://interview-service| INT[interviews]
    GW -->|lb://grading-service| GRA[grading]
    GW -->|lb://report-service| REP[report]
    AUTH & QUE & RES & INT & GRA & REP -. register .-> EU
```

Gateway kiểm tra chữ ký JWT và chuyển tiếp `X-User-Id`, `X-User-Role`, `X-User-Name` cho các service phía sau. Xem [services/gateway-eureka.md](services/gateway-eureka.md).

## 4.2 Danh mục service

| Service | Trách nhiệm | Port | Context path | Schema DB | Redis | Kafka | Ngoài |
|---|---|---|---|---|---|---|---|
| auth | Danh tính, JWT, OAuth, RBAC, phiên | 8090 (`SERVER_PORT`) | `/` | `auth` | Hoạt động phiên | – | SMTP, Google, GitHub, MinIO |
| question | Ngân hàng câu hỏi, rubric, kiểm duyệt, topic/tag | 8081 | `/api` | `question` | Cache + random pool | – | OpenRouter |
| resume | CV, file, parse AI, review | 8082 | – (path có `/api`) | `resume` | Cache + hàng đợi parse | – | MinIO, LLM |
| interviews | Phiên phỏng vấn, WebSocket | 8083 | – | `interviews` | – | Produce | – |
| grading | Chấm bằng LLM | 8084 | `/api` | `grading` | Cache | Consume + produce | OpenRouter |
| report | Báo cáo, thống kê, tiến bộ | 8085 | `/api` | `report` | Cache | Consume | OpenRouter |

## 4.3 Công nghệ

| Lớp | Công nghệ |
|---|---|
| Backend | Java 21, Spring Boot 3.4.2, Spring Web, Data JPA, Validation, Cache, WebSocket (STOMP), Spring Kafka, Spring Security (auth) |
| Mapping / tiện ích | MapStruct, Lombok, springdoc-openapi, jjwt |
| Dữ liệu | PostgreSQL 16 (Flyway, JSONB), Redis 7 |
| Messaging | Apache Kafka (JSON serializer, không type header) |
| Lưu file | MinIO (S3-compatible) |
| Xử lý tài liệu | Apache PDFBox 3, Apache POI |
| AI | REST tới OpenAI / Anthropic / Gemini / xAI / OpenRouter |
| Frontend | Angular 19 standalone, Angular Material, RxJS, @stomp/stompjs + SockJS |
| Test | JUnit 5, Mockito, Testcontainers (resume), Karma/Jasmine (FE) |
| Đóng gói | Docker, docker-compose từng service |

## 4.4 Kiểu giao tiếp

| Từ → Đến | Kiểu | Mục đích | Timeout / retry |
|---|---|---|---|
| FE → service | REST/JSON | Mọi thao tác người dùng | FE retry 1 lần sau refresh token |
| FE ↔ interviews | STOMP over SockJS | Hỏi–đáp thời gian thực | `reconnectDelay=0` |
| interviews → question | REST | Lấy ngẫu nhiên hoặc sinh từ CV/JD | Tùy API |
| question → resume | REST | Hồ sơ tổng hợp để sinh câu hỏi | – |
| grading → interviews | REST | Lấy câu hỏi + câu trả lời của phiên | 10 s, lỗi → Kafka retry |
| interviews → grading | REST | Chấm từng câu để trả phản hồi | Lỗi chấm được báo qua FEEDBACK |
| interviews → grading | Kafka `session_completed` | Kích hoạt chấm | 3 lần thử lại cách nhau 5 giây, sau đó ghi log |
| grading → report | Kafka `grading_completed` | Kích hoạt lập báo cáo | Consumer bắt lỗi và ghi log |
| resume (nội bộ) | Redis list `resume:parse:queue` | Hàng đợi parse CV | retry 2/4/8 s cho LLM |

## 4.5 Mẫu kiến trúc nội bộ

| Service | Mẫu | Ghi chú |
|---|---|---|
| auth | Hexagonal theo feature: `adapter/web`, `adapter/repository`, `usecase`, `domain` | Use case = interface + Impl, command record |
| còn lại | Layered: `controller` → `service`/`impl` → `repository`; `dto`, `mapper`, `entity`, `exception`, `config` | Không dùng quan hệ JPA; FK là cột String/Long |

Nguyên tắc chung: database-per-service, không truy cập bảng của service khác; ID dạng UUID String (question, resume, grading, report) hoặc BIGINT identity (auth, interviews).

## 4.6 Sơ đồ triển khai

```mermaid
flowchart TB
    U[Trình duyệt] -->|HTTPS| RP[Reverse proxy TLS] --> NG[Nginx phục vụ SPA]
    NG -->|/api, /ws| GW[Gateway]
    subgraph Docker network
        GW --> S1[auth] & S2[question] & S3[resume] & S4[interviews] & S5[grading] & S6[report]
        S1 & S2 & S3 & S4 & S5 & S6 --> PG[(postgres:16)]
        S1 & S2 & S3 & S5 & S6 --> RD[(redis:7)]
        S4 & S5 & S6 --> KF[(kafka)]
        S1 & S3 --> MN[(minio)]
    end
```

Chi tiết môi trường và biến cấu hình: [10-trien-khai-van-hanh.md](10-trien-khai-van-hanh.md).
