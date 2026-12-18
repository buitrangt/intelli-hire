# Question service – Thiết kế chi tiết

Question service quản lý ngân hàng câu hỏi (chủ đề phẳng, tag, độ khó, rubric), kiểm duyệt câu hỏi người dùng gửi và cung cấp câu hỏi ngẫu nhiên cho interview.

| Thuộc tính | Giá trị |
|---|---|
| Repo | `intelli-hire-question` |
| Stack | Spring Boot 3.4.2, Java 21, Data JPA, Redis cache, Flyway, MapStruct |
| Port / context | `${SERVER_PORT:8081}` / `${CONTEXT_PATH:/api}` |
| DB | PostgreSQL schema `question`, Flyway `V1..V5` (bảng `flyway_schema_history_question`) |
| Package gốc | `org.intellihirequestion` |

## 1. Trách nhiệm

- CRUD câu hỏi + rubric; xóa mềm.
- Chủ đề phẳng, tag, độ khó, bài học tham khảo.
- Tìm kiếm, đếm, lấy ngẫu nhiên có loại trừ (chỉ câu đã duyệt).
- Kiểm duyệt câu hỏi người dùng gửi.
- Nhập hàng loạt; sinh câu hỏi bằng AI từ CV (không lưu).

## 2. Mô hình dữ liệu

```mermaid
erDiagram
    topics ||--o{ topics : "parent"
    topics ||--o{ questions : has
    difficulty_levels ||--o{ questions : rates
    questions ||--o| rubrics : "1-1"
    questions ||--o{ question_tags : tagged
    tags ||--o{ question_tags : on
    topics ||--o{ study_articles : has
    difficulty_levels ||--o{ study_articles : rates

    topics {
        varchar id PK "UUID"
        varchar name
        text description
        varchar parent_id FK "SET NULL"
        int order
        boolean is_active
    }
    difficulty_levels {
        varchar id PK
        varchar name UK "EASY|MEDIUM|HARD"
        int weight "1|2|3"
        varchar description
    }
    tags {
        varchar id PK
        varchar name UK
    }
    questions {
        varchar id PK
        varchar topic_id FK
        varchar difficulty_id FK
        text question_text
        varchar question_type "technical|behavioral|coding"
        boolean is_active
        varchar status "PENDING|APPROVED|REJECTED|ARCHIVED"
        varchar submitted_by
        varchar submitted_by_id "userId (String)"
        text rejection_reason
    }
    rubrics {
        varchar id PK
        varchar question_id FK,UK "CASCADE"
        text criteria
        jsonb keywords
        jsonb common_mistakes
        jsonb hints
        text example_answer
        int max_score "mặc định 10"
        boolean is_active
    }
    question_tags {
        varchar question_id PK,FK
        varchar tag_id PK,FK
    }
    study_articles {
        varchar id PK
        varchar topic_id FK
        varchar difficulty_id FK
        varchar title
        varchar url
        varchar source
        boolean is_active
    }
```

Mọi bảng kế thừa `BaseEntity`: `id` UUID (sinh ở `@PrePersist`), `created_at`, `created_by`, `last_updated_at`, `last_updated_by` (auditing, người dùng lấy từ `X-User-Name`, mặc định `SYSTEM`). Không dùng quan hệ JPA; FK chỉ nằm trong SQL.

`questions.status` ánh xạ enum `QuestionStatus` (`@Enumerated(STRING)`); mặc định `PENDING` ở cả entity và DB.

V5 đặt `parent_id` của các chủ đề về NULL. Cột quan hệ và API `/tree` vẫn tồn tại.

| Migration | Nội dung |
|---|---|
| V1 | `difficulty_levels`, `topics`, `tags` + seed EASY(1), MEDIUM(2), HARD(3), vài topic, tag |
| V2 | `questions` (cột kiểm duyệt `status` mặc định `PENDING` + CHECK, `submitted_by`, `submitted_by_id`, `rejection_reason`; CHECK `question_type`; index (`topic_id`, `is_active`)), `rubrics` (jsonb, `is_active`, `max_score` 1–100), `question_tags` |
| V3 | Seed 11 câu hỏi `APPROVED` kèm rubric và tag, để `/random` dùng được ngay |
| V4 | `study_articles` (`is_active` mặc định TRUE, `difficulty_id` tùy chọn) |
| V5 | Làm phẳng danh mục chủ đề |

Xóa: câu hỏi, rubric, topic, bài học là xóa mềm (`is_active = false`); độ khó và tag xóa cứng. Topic / độ khó còn được dùng → `QUE_010`.

## 3. API

Đường dẫn đầy đủ có tiền tố `/api`. Body JSON dùng camelCase; `userId` (`X-User-Id`, `submitted_by_id`) là String. Mọi endpoint (trừ health) yêu cầu request đi qua gateway với `X-User-Id`, `X-User-Role`, `X-User-Name`; endpoint ghi quyền `ADMIN` sai quyền → `QUE_403`.

### 3.1 Câu hỏi – `/api/v1/questions`

| Method | Path | Mô tả | Quyền |
|---|---|---|---|
| POST | `/` | Tạo câu hỏi (status `PENDING`); header `X-User-Id`, `X-User-Name` | Đăng nhập |
| POST | `/bulk` | Nhập hàng loạt (≤ 100, tất cả hoặc không; mỗi câu vào `PENDING`) | ADMIN |
| POST | `/generate` | Sinh câu hỏi bằng AI từ CV (`resumeId`) hoặc từ một phân tích CV vs JD đã xong (`jdAnalysisId`, đúng một trong hai); `count` 1–20 (8), `questionType`, `difficultyName`, `language` (en), `focusAreas`; cần `X-User-Id`. Xem 5.3 | Đăng nhập (chủ CV / chủ phân tích) |
| GET | `/{id}` | Chi tiết | Đăng nhập |
| PUT | `/{id}` | Cập nhật | ADMIN |
| DELETE | `/{id}` | Xóa mềm (kèm rubric) | ADMIN |
| GET | `/search` | Tìm theo từ khóa, phân trang | Đăng nhập |
| GET | `/random` | Ngẫu nhiên trong các câu `APPROVED` và `is_active`: `count` (1–50, mặc định 5), `topic_id`, `difficulty_id` (interview-service truyền theo lựa chọn của người dùng), `type`, `tags`, `excludeIds`. Không cần `X-User-*` (xem 3.5) | Nội bộ hoặc người dùng qua Gateway có JWT |
| GET | `/count` | Đếm theo `topicId`, `difficultyId` để giới hạn số câu khi tạo phiên | Đăng nhập |
| GET | `/submitted` | Câu hỏi do chính mình gửi (`X-User-Id`) | Đăng nhập |
| PATCH | `/{id}/moderation-status` | Gửi lại câu bị từ chối về `PENDING`; body tùy chọn (`questionText`, `questionType`, `topicId`, `difficultyId`, `tagIds`) để sửa trước khi gửi | Chủ sở hữu |
| POST / GET / PUT | `/{id}/rubric` | Tạo / xem / sửa rubric | GET: Đăng nhập; ghi: ADMIN |

### 3.2 Quản trị – `/api/v1/admin/questions`

Toàn bộ nhóm endpoint yêu cầu `X-User-Role` chứa `ADMIN`.

| Method | Path | Mô tả |
|---|---|---|
| GET | `/` | Danh sách (phân trang, lọc) |
| GET / PUT | `/{id}` | Xem / sửa |
| PATCH | `/{id}/moderation-status` | Đặt trạng thái bất kỳ; `rejectionReason` chỉ giữ khi `REJECTED` |

### 3.3 Danh mục

Đọc danh mục: người dùng đăng nhập; tạo / sửa / xóa: `ADMIN`.

| Resource | Endpoint |
|---|---|
| Topic `/api/v1/topics` | GET `/`, GET `/tree`, POST, GET/PUT/DELETE `/{id}`, GET `/{id}/questions` |
| Độ khó `/api/v1/difficulties` | GET, POST, GET/PUT/DELETE `/{id}` |
| Tag `/api/v1/tags` | GET, POST, PUT/DELETE `/{id}` |
| Bài học `/api/v1/study-articles` | GET (phân trang), POST, GET/PUT/DELETE `/{id}` |
| Health | GET `/api/health` |

`GET /{id}`: câu chưa `APPROVED` chỉ chủ sở hữu hoặc ADMIN xem được (người khác nhận `QUE_001`). `/search`, `/count`, `GET /topics/{id}/questions` chỉ trả câu `APPROVED` và `is_active` cho người không phải ADMIN.

`/generate` trả danh sách `{questionText, questionType, topicId, topicName, difficultyId, difficultyName, rationale, keywords}`; `topicId` / `difficultyId` = null khi AI nêu tên không có trong danh mục (tên vẫn giữ). `questionType` / `difficultyName` trong request (nếu có) ghi đè lựa chọn của AI.

### 3.4 Rubric request (camelCase)

| Trường | Ràng buộc |
|---|---|
| `criteria` | Bắt buộc, ≤ 5000 ký tự |
| `keywords`, `commonMistakes`, `hints` | `List<String>` → jsonb (`keywords`, `common_mistakes`, `hints`) |
| `exampleAnswer` | ≤ 10000 ký tự |
| `maxScore` | 1–100, mặc định 10 |

### 3.5 Hợp đồng `/random` với interview-service

`intelli-hire-interviews` (`client/QuestionServiceClient`, `client/dto/QuestionDto`) đã gọi service này; client hiện có là hợp đồng:

- `GET {QUESTION_SERVICE_URL}/api/v1/questions/random?count=&topic_id=&difficulty_id=`, không gửi header `X-User-*` → `HeaderAuthFilter` cho `GET /v1/questions/random` đi qua không cần `X-User-Id` (chỉ trả câu đã duyệt).
- Body `{"success": true, "data": [{"id", "question_text", "question_type", "topic_id", "difficulty_id"}]}`: riêng endpoint này dùng snake_case (khác quy ước camelCase của các endpoint khác) vì `QuestionDto` đọc `question_text`, `topic_id`, `difficulty_id`.
- Không đủ câu → HTTP 422 `QUE_005`; client hiện bắt mọi lỗi và trả danh sách rỗng.

### 3.6 Mã lỗi

| Mã | HTTP | Ý nghĩa |
|---|---|---|
| `COM_001` / `COM_002` / `COM_003` / `COM_004` | 400 / 401 / 404 / 409 | Dữ liệu không hợp lệ / thiếu `X-User-Id` / không có route / vi phạm ràng buộc DB |
| `QUE_001` … `QUE_004`, `QUE_006`, `QUE_008` | 404 | Không tìm thấy câu hỏi, topic, độ khó, tag, rubric, bài học |
| `QUE_005` | 422 | Không đủ câu `APPROVED` cho `/random` |
| `QUE_007` / `QUE_009` / `QUE_010` | 409 | Đã có rubric / trùng tên / còn được dùng |
| `QUE_011` | 400 | Topic cha tạo vòng |
| `QUE_403` / `QUE_409` | 403 / 409 | Sai quyền hoặc không phải chủ sở hữu / gửi lại câu không ở `REJECTED` |
| `QUE_020` / `QUE_021` / `QUE_022` | 503 / 502 / 502 | AI chưa cấu hình key / gọi AI lỗi / AI trả JSON không đọc được hoặc không có câu nào |
| `QUE_023` / `QUE_024` | 502 / 404 | resume-service lỗi / CV không tồn tại, không thuộc người gọi hoặc chưa parse |
| `QUE_025` / `QUE_026` | 404 / 409 | Phân tích JD không tồn tại hoặc không thuộc người gọi / phân tích chưa xong |

## 4. State machine kiểm duyệt

```mermaid
stateDiagram-v2
    [*] --> PENDING: người dùng tạo
    PENDING --> APPROVED: admin duyệt
    PENDING --> REJECTED: admin từ chối (+ lý do)
    REJECTED --> PENDING: chủ sở hữu gửi lại
    APPROVED --> ARCHIVED: admin lưu trữ
    ARCHIVED --> APPROVED: admin khôi phục
```

Gửi lại khi không phải chủ sở hữu → `QUE_403`; khi trạng thái không phải `REJECTED` → `QUE_409`. Endpoint admin cho phép đặt trạng thái bất kỳ.

## 5. Sequence

### 5.1 Lấy câu hỏi ngẫu nhiên

```mermaid
sequenceDiagram
    participant INT as interview-service
    participant C as QuestionController
    participant S as QuestionService
    participant R as Redis
    participant DB
    INT->>C: GET /api/v1/questions/random?count=5&topic_id=..&difficulty_id=..
    C->>S: getRandom(filter)
    S->>R: GET questions:random:{filterKey}
    alt cache miss
        S->>DB: SELECT id WHERE filter AND is_active AND status='APPROVED'
        S->>R: SET ... EX 300
    end
    S->>S: bỏ excludeIds, shuffle, lấy N
    alt không đủ N
        S-->>INT: QUE_005
    else
        S->>DB: SELECT * WHERE id IN (...)
        S-->>INT: danh sách câu hỏi
    end
```

### 5.2 Sinh câu hỏi bằng AI

```mermaid
sequenceDiagram
    participant FE
    participant Q as question-service
    participant RS as resume-service
    participant AI as OpenRouter
    FE->>Q: POST /api/v1/questions/generate {resumeId, count}
    Q->>RS: GET /api/v1/resumes/{resumeId}/profile (X-User-Id)
    RS-->>Q: hồ sơ tổng hợp
    Q->>AI: prompt (CV + catalog topic/độ khó)
    AI-->>Q: JSON câu hỏi
    Q->>Q: map tên topic/độ khó (không phân biệt hoa thường)
    Q-->>FE: danh sách câu hỏi (không lưu)
```

### 5.3 Câu hỏi luyện theo JD (`jdAnalysisId`)

```mermaid
sequenceDiagram
    participant FE
    participant Q as question-service
    participant RS as resume-service
    participant AI as OpenRouter
    FE->>Q: POST /api/v1/questions/generate {jdAnalysisId, count}
    Q->>RS: GET /api/v1/jd-analyses/{id}/practice-profile (X-User-Id)
    RS-->>Q: yêu cầu JD + practicePlan + hồ sơ CV
    Q->>AI: prompt JD (dữ liệu trong <practice_profile>, focusAreas = practicePlan)
    alt AI trả câu hỏi
        AI-->>Q: JSON câu hỏi, mỗi câu có skill của practicePlan
    else AI lỗi (QUE_020/021/022)
        Q->>Q: câu APPROVED có tag hoặc topic trùng tên skill/topic trong plan, fallback = true
    end
    Q-->>FE: danh sách câu hỏi (không lưu)
```

- Lỗi từ resume-service: 404 → `QUE_025`, 409 → `QUE_026`, khác → `QUE_023`; các lỗi này không dùng fallback.
- `focusAreas` bỏ trống → lấy từ `practicePlan` (`"Kafka (Consumer group)"`, tối đa 10).
- Fallback (`PracticeFallbackPicker`): so tên tag và tên topic (không phân biệt hoa thường) với `skill`/`topic` của từng mục, lấy lần lượt theo thứ tự plan, dùng pool id đã cache của `/random`; chỉ câu `APPROVED` còn `is_active`. Không có câu nào khớp → trả lỗi AI gốc.

Mỗi câu trong response (camelCase): `questionText`, `questionType`, `topicId`, `topicName`, `difficultyId`, `difficultyName`, `rationale`, `keywords`, cộng thêm `skill` (mục practicePlan câu đó luyện), `questionId` và `hints` (chỉ câu từ ngân hàng, `hints`/`keywords` lấy từ rubric), `fallback` (true khi câu lấy từ ngân hàng vì AI lỗi).

## 6. Cache (Redis, TTL mặc định 1h, `config/RedisCacheConfig`)

| Cache / key | Nội dung | Evict |
|---|---|---|
| `difficulties` (`all`) | Danh sách độ khó | create/update/delete |
| `tags` (`all`) | Danh sách tag | ghi tag |
| `topics:all`, `topics:tree` | Danh sách, cây topic | mọi ghi topic (allEntries) |
| `questions:random:{filterKey}` | Danh sách id theo bộ lọc (topic, độ khó, type, tag đã sắp xếp), TTL 5 phút | hết hạn; đổi trạng thái kiểm duyệt, sửa, xóa câu hỏi (allEntries) |

## 7. Cấu trúc package

```
intellihirequestion/
├── config          Redis, OpenAPI, auditing
├── controller      Question, AdminQuestion, Topic, Tag, Difficulty, StudyArticle, Health
├── dto             request/response · dto.ai · dto.resume
├── entity          + converter (QuestionTypeConverter) · enums · key (QuestionTagId)
├── exception · mapper (MapStruct) · projection · repository · specification (JPA Specification cho search)
├── service         + impl · ai (QuestionGenerationAiClient, AiProvider) · ai.impl (OpenRouterProvider)
├── client          ResumeProfileClient
└── utils           SecurityUtils (đọc header, kiểm role)
```

## 8. Cấu hình

| Biến | Ý nghĩa |
|---|---|
| `SERVER_PORT`, `CONTEXT_PATH` | 8081, `/api` |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_SCHEMA` (question), `DB_USERNAME`, `DB_PASSWORD` | DB |
| `REDIS_HOST`, `REDIS_PORT` | Cache |
| `EUREKA_ENABLED`, `EUREKA_URL` | Service discovery |
| `clients.resume.base-url` ← `RESUME_SERVICE_URL` (http://localhost:8082), `RESUME_CLIENT_TIMEOUT_SECONDS` (10) | Gọi resume (resume-service không có context path) |
| `AI_PROVIDER` (openrouter), `OPENROUTER_API_KEY`, `OPENROUTER_BASE_URL`, `OPENROUTER_MODEL` (`x-ai/grok-4.1-fast`), timeout 60 s, retry 3 | Sinh câu hỏi (API tương thích OpenAI, giống resume-service) |

Mẫu: `intelli-hire-question/.env.example`.

## 9. Rủi ro & lưu ý khi triển khai

1. Phân quyền dựa trên header `X-User-*` do gateway ghi đè; service không được mở port ra ngoài mạng nội bộ, nếu không header có thể bị giả mạo.
2. `/random` phải lọc `status = APPROVED` và `is_active` để câu chưa duyệt không lọt vào phỏng vấn; khi ngân hàng câu đã duyệt nhỏ, interview-service phải xử lý `QUE_005`.
3. Cache `questions:random:*` phải bị evict khi đổi trạng thái kiểm duyệt hoặc xóa câu hỏi, nếu không câu vừa lưu trữ vẫn có thể được trả trong tối đa 5 phút.
4. `/generate` phụ thuộc resume-service và OpenRouter (timeout 60 s): phải chuyển tiếp `X-User-Id` để resume-service kiểm quyền sở hữu CV, và trả lỗi rõ ràng khi AI lỗi hoặc JSON không hợp lệ.
5. Giá trị mặc định của `status` phải thống nhất giữa entity và migration để câu hỏi mới luôn vào hàng chờ kiểm duyệt.
