# IntelliHire – Bản phân công công việc (3 người, ~10 tuần)

> Nguyên tắc: chia theo **domain**. Mỗi người sở hữu trọn service của mình (BE + FE + test + docs).
> Nhịp làm việc: sprint 2 tuần, demo end-to-end cuối mỗi tuần.
> Nguồn chuẩn đối chiếu (SSOT): `intel-hire-full`

## Mục lục
1. [Khối lượng tham chiếu](#1-khối-lượng-tham-chiếu)
2. [Sprint 0 – Nền móng chung](#2-sprint-0--tuần-1-nền-móng-chung)
3. [Người A – Platform, Identity, Report](#3-người-a--platform-identity-report)
4. [Người B – Question, Resume, AI dùng chung](#4-người-b--question-resume-ai-dùng-chung)
5. [Người C – Interview, Grading](#5-người-c--interview-grading)
6. [Mốc bàn giao phụ thuộc](#6-mốc-bàn-giao-phụ-thuộc)
7. [Tổng quan timeline](#7-tổng-quan-timeline)
8. [Review chéo](#8-review-chéo)
9. [Definition of Done](#9-definition-of-done)
10. [Quy tắc làm việc](#10-quy-tắc-làm-việc)

---

## 1. Khối lượng tham chiếu

| Service | Entity | Endpoint | Đặc thù | Owner |
|---|---|---|---|---|
| auth | 11 | 31 | Bảo mật: JWT, OTP, OAuth, RBAC | A |
| gateway / eureka | – | – | Hạ tầng routing, service discovery | A |
| report | 5 | 11 | Kafka consumer, tổng hợp | A |
| question | 8 | 40 | CRUD nhiều | B |
| resume | 10 | 36 | CRUD + MinIO + PDFBox + AI | B |
| interviews | 3 | 6 + WebSocket | Realtime, state machine | C |
| grading | 3 | 5 | LLM, Kafka, xử lý song song | C |

**Cân bằng tải:** B nhiều CRUD nhất, C khó kỹ thuật nhất → A (sau khi xong auth) nhận **report** và **phụ B phần FE admin câu hỏi**.

**Hạ tầng chung:** PostgreSQL (mỗi service 1 schema, Flyway riêng) · Redis · Kafka · MinIO.

---

## 2. Sprint 0 – Tuần 1: Nền móng chung

| # | Việc | Owner | Deliverable | Done |
|---|---|---|---|---|
| 0.1 | `docker-compose` chung: Postgres multi-schema, Redis, Kafka (tạo sẵn topics), MinIO | A | `docker compose up` chạy đủ hạ tầng | [x] |
| 0.2 | Repo template Spring Boot 3: Flyway, `GlobalExceptionHandler`, `ApiResponse`/error chuẩn, springdoc, Lombok, MapStruct | A | Template repo | [x] |
| 0.3 | CI GitHub Actions: build + test; maintainer cấu hình required checks để chặn merge khi đỏ | A | Pipeline mẫu; branch protection cần xác nhận riêng | [ ] |
| 0.4 | JWT contract: claims `sub`, `roles`, `permissions`, `exp`; thuật toán ký; TTL access/refresh | A | `docs/jwt-contract.md` | [x] |
| 0.5 | OpenAPI spec question + resume | B | `question.yaml`, `resume.yaml` | [ ] |
| 0.6 | Thiết kế interface `LlmClient` dùng chung | B | Interface + mô tả | [ ] |
| 0.7 | Kafka event schema: `answers_submitted`, `session_completed`, `grading_completed` | C | JSON schema + ví dụ payload | [ ] |
| 0.8 | WebSocket protocol: STOMP destinations, message types, state machine phiên | C | Sơ đồ + danh sách message | [ ] |
| 0.9 | FE shell: `auth-layout`, `main-layout`, routing lazy, design tokens | A + B | FE chạy được, có navigation | [ ] |

---

## 3. Người A – Platform, Identity, Report

### Sprint 1 (tuần 2–3) – Auth lõi (Chuẩn `intel-hire-full`)
- [x] Entity `Account`, `UserProfile`, `Role`, `Permission`, `AccountRole`, `RolePermission` + Flyway migrations `V001` → `V006`, `V012` seed data
- [x] Register + xác thực email (`EmailVerificationToken`, `V009`, `EmailService`)
- [x] Login → access + refresh token (`RefreshToken`, `V007`, `JwtTokenService`, SecureTokenGenerator), refresh, logout, session management
- [x] Quên mật khẩu & Đặt lại mật khẩu (`PasswordResetToken`, `V008`, `ForgotPasswordUseCase`, `ResetPasswordUseCase`)
- [x] Security Filter Chain 4 lớp, `JwtAuthenticationToken`, `JwtAuthenticationFilter`, Rate limiting filter & Redis Session Activity
- [x] Web Controllers: `AuthController` (8 endpoints), `SessionController` (2 endpoints)
- [ ] FE: login, register, interceptor gắn token + auto refresh, `AuthGuard` / `RoleGuard`

### Sprint 2 (tuần 4–5) – Hoàn thiện auth & Quản trị
- [x] `UserProfile`: xem/sửa hồ sơ (`/v1/profiles/me`)
- [x] Đổi mật khẩu, xóa tài khoản (`/v1/accounts/me`)
- [x] Admin API: CRUD account / role / permission, gán role (`/v1/admin/**`)
- [ ] FE: forgot / reset, account settings, màn admin

### Sprint 3 (tuần 6–7) – OAuth + Gateway
- [x] OAuth Google/GitHub (`OAuthProvider`, `AccountOAuthLink`)
- [x] Spring Cloud Gateway: routing, JWT validation ở gateway, CORS, rate limit
- [x] Eureka server + hướng dẫn các service đăng ký (`docs/EUREKA_REGISTRATION_GUIDE.md`)
- [ ] FE (phụ B): màn admin câu hỏi, dùng API của B

### Sprint 4 (tuần 8–9) – Report service
- [x] Consume `session_completed` / `grading_completed` → `InterviewReport`, `QuestionScore`, `SkillScore`, `UserProgress`
- [x] Idempotent theo `sessionId`
- [x] API: báo cáo chi tiết phiên, lịch sử, tiến bộ theo kỹ năng; cache Redis
- [ ] FE: màn báo cáo + biểu đồ tiến bộ

### Sprint 5 (tuần 10) – Ổn định
- [x] FE đi qua Gateway: proxy local và Nginx production, không gọi trực tiếp service
- [x] Compose + khởi tạo schema/topic + frontend và hướng dẫn deploy (`DEPLOYMENT_GUIDE.md`)
- [ ] Xác nhận E2E toàn hệ thống sau khi B/C bàn giao Question, Grading, migration và xác thực WebSocket Interview

---

## 4. Người B – Question, Resume, AI dùng chung

### Sprint 1 (tuần 2–3) – Question service
- [ ] Entity `Topic`, `Tag`, `DifficultyLevel`, `Question`, `QuestionTag`, `Rubric`
- [ ] CRUD + search/filter (topic, tag, difficulty) + phân trang + đếm câu hỏi
- [ ] Phân quyền tạo câu hỏi theo permission trong JWT
- [ ] Cache Redis cho topic / tag / difficulty
- [ ] ⭐ **Bàn giao cuối tuần 3:** API lấy câu hỏi theo topic + difficulty (kèm rubric) cho C
- [ ] FE: danh sách + chi tiết câu hỏi

### Sprint 2 (tuần 4–5) – AI client + Resume cơ bản
- [ ] Module AI OpenRouter Client
- [ ] `StudyArticle` (bài học theo topic)
- [ ] Resume lõi: `Resume`, `ResumeContact`, `ResumeEducation`, `ResumeExperience`, `Skill`, `ResumeSkill` (CRUD)
- [ ] FE: CRUD resume / contact / education / experience / skills

### Sprint 3 (tuần 6–7) – File + Parse CV
- [ ] `ResumeFile`: upload MinIO (validate loại file, dung lượng), presigned URL để tải
- [ ] Trích text PDF bằng PDFBox / Apache POI
- [ ] `ResumeParseJob` async: `PENDING → RUNNING → DONE / FAILED`, trích xuất kỹ năng
- [ ] FE: upload file + màn trạng thái parse (polling)

### Sprint 4 (tuần 8–9) – AI nâng cao
- [ ] `ResumeSkillProfile`: tổng hợp hồ sơ kỹ năng
- [ ] FE: skill profile cards, màn review CV

### Sprint 5 (tuần 10) – Ổn định
- [ ] Tinh chỉnh prompt, test với nhiều mẫu CV
- [ ] Tối ưu truy vấn

---

## 5. Người C – Interview, Grading

### Sprint 1 (tuần 2–3) – Interview lõi
- [ ] Entity `InterviewSession`, `QuestionLog`, `UserAnswerRaw`
- [ ] Tạo phiên: chọn topic, difficulty, số câu
- [ ] State machine: `CREATED → ACTIVE → COMPLETED / EXPIRED`
- [ ] `QuestionServiceClient`: lấy câu hỏi từ Question service
- [ ] FE: màn thiết lập phiên phỏng vấn

### Sprint 2 (tuần 4–5) – Realtime
- [ ] WebSocket STOMP: đẩy câu hỏi, nhận câu trả lời, đếm giờ, reconnect
- [ ] Job quét phiên quá hạn (60 phút) → `EXPIRED`
- [ ] Publish `answers_submitted`, `session_completed`
- [ ] FE: phòng phỏng vấn (stompjs / sockjs)

### Sprint 3 (tuần 6–7) – Grading service
- [ ] Chấm bài phỏng vấn với OpenRouter LLM API
- [ ] `PromptBuilder`: câu hỏi + rubric + câu trả lời → prompt
- [ ] Gọi LLM song song bằng thread pool (`CompletableFuture`)
- [ ] Kích hoạt tạo báo cáo sang Report service

### Sprint 4 (tuần 8–9) – Grading robust
- [ ] Idempotent, retry
- [ ] API trạng thái chấm + API chấm lại thủ công
- [ ] FE: màn chờ chấm + kết quả chấm từng câu
- [ ] Phối hợp A nối sang report

### Sprint 5 (tuần 10) – Ổn định
- [ ] Integration test bằng Testcontainers (Kafka, Postgres)
- [ ] Load test WebSocket
- [ ] Test E2E: phỏng vấn → chấm → báo cáo

---

## 6. Mốc bàn giao phụ thuộc

| Hạn | Từ | Đến | Nội dung | Done |
|---|---|---|---|---|
| Cuối tuần 1 | Cả 3 | Cả 3 | Contract API, event schema, JWT spec, docker-compose | [x] |
| Cuối tuần 2 | A | B, C | Auth Core (Header `X-User-Id`, `X-User-Role` và JWT validation) | [x] |
| Cuối tuần 3 | B | C | API lấy câu hỏi + rubric | [ ] |
| Cuối tuần 5 | B | C | AI OpenRouter Integration | [ ] |
| Cuối tuần 5 | C | C (grading) | Event `session_completed` chạy thật | [ ] |
| Cuối tuần 7 | C | A | Dữ liệu chấm điểm sang Report service | [ ] |
| Cuối tuần 7 | A | Cả 3 | Gateway + Eureka sẵn sàng | [x] |

---

## 7. Tổng quan timeline

| Tuần | A | B | C |
|---|---|---|---|
| 1 | Hạ tầng, template, CI, JWT spec | OpenAPI, thiết kế spec | Event schema, WS protocol |
| 2–3 | Auth lõi (`intelli-hire-auth`) | Question service | Interview lõi |
| 4–5 | Auth hoàn thiện + admin | Resume CRUD + Parser | WebSocket realtime + Kafka |
| 6–7 | OAuth, Gateway, Eureka, FE admin câu hỏi | File MinIO + Parse CV | Grading service |
| 8–9 | Report service | Skill profile + Review CV | Grading robust |
| 10 | FE qua gateway, deploy | Tinh chỉnh AI | Test E2E, load test |

---

## 8. Definition of Done

Một task chỉ được coi là xong khi:
- [ ] Có unit test cho service layer (≥ 70% phần logic nghiệp vụ)
- [ ] Có Flyway migration, không sửa database bằng tay
- [ ] OpenAPI spec khớp với code
- [ ] Màn FE gọi API thật, không dùng mock data
- [ ] PR được người khác approve, CI xanh
- [ ] Demo được trong buổi demo cuối tuần

---

## 9. Quy tắc làm việc

- **Bám sát code full SSOT (`intel-hire-full`):** Tuyệt đối không tự bịa package, module hay cấu trúc ngoài quy chuẩn.
- **Contract-first:** Đổi API hoặc event schema phải thông báo toàn team.
- **Database riêng biệt:** Mỗi service một database/schema riêng, giao tiếp qua HTTP REST hoặc Kafka.
- **Stateless Microservices:** Lấy định danh người dùng qua `X-User-Id` Header, không truyền trong request body.
