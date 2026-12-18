# Report service – Thiết kế chi tiết

Report service lập báo cáo từ kết quả chấm, tính điểm theo kỹ năng, thống kê và theo dõi tiến bộ của người dùng.

| Thuộc tính | Giá trị |
|---|---|
| Repo | `intelli-hire-report` |
| Stack | Spring Boot 3.4.2, Java 21, Web, Data JPA, Cache (Redis), Spring Kafka, Flyway, springdoc |
| Port / context | `${SERVER_PORT:8085}` / `${CONTEXT_PATH:/api}` |
| DB | PostgreSQL, schema `report` trong Compose, migration V1 và V2 |
| JSON | DTO phản hồi dùng `snake_case` |
| Package gốc | `org.intellihirereport` |

## 1. Trách nhiệm

- Consume `grading_completed` → tạo báo cáo, điểm từng câu, điểm kỹ năng.
- Cập nhật tiến bộ người dùng theo kỹ năng.
- API báo cáo, lịch sử, thống kê, tiến bộ; cập nhật tóm tắt/roadmap.
- Chỉ cho người dùng xem dữ liệu của chính mình (trừ `ADMIN`).

## 2. Mô hình dữ liệu

```mermaid
erDiagram
    interview_reports ||--o{ question_scores : has
    interview_reports ||--o{ skill_scores : has

    interview_reports {
        varchar id PK "UUID"
        varchar session_id UK
        bigint user_id
        varchar topic
        double total_score
        double max_score
        text summary
        jsonb roadmap_json
        varchar generation_status
        int generation_attempts
        timestamptz generation_due_at
        varchar generation_token
        int total_questions
        varchar status "PENDING|COMPLETED|FAILED"
    }
    question_scores {
        varchar id PK
        varchar report_id FK "CASCADE"
        varchar question_id
        text question_text
        text answer_text
        double score
        double max_score "từ kết quả chấm"
        text feedback
        varchar skill_name
    }
    skill_scores {
        varchar id PK
        varchar report_id FK "CASCADE"
        varchar skill_name
        double score
        double max_score
        int question_count
        text feedback
    }
    user_progress {
        varchar id PK
        bigint user_id "UQ(user_id, skill_name)"
        varchar skill_name
        double latest_score
        double average_score
        int total_attempts
        jsonb score_trend "≤ 50 giá trị"
    }
```

`BaseEntity`: `id` UUID, `created_at`, `created_by`, `last_updated_at`, `last_updated_by` (auditor từ `X-User-Name`, mặc định `SYSTEM`). `session_id` là String, `user_id` là Long.

## 3. API – `/api/v1/reports`

| Method | Path | Mô tả |
|---|---|---|
| POST | `/` | Tạo báo cáo (cùng logic với Kafka) |
| PUT | `/{id}` | Cập nhật `summary`, `roadmap_json` |
| GET | `/{id}` | Theo id |
| GET | `/session/{sessionId}` | Theo phiên |
| DELETE | `/session/{sessionId}` | Xóa theo phiên |
| GET | `/history/{userId}` | Lịch sử phân trang, lọc `status` |
| GET | `/stats/{userId}` | Thống kê |
| GET | `/progress/{userId}` | Tiến bộ mọi kỹ năng |
| GET | `/progress/{userId}/{skillName}` | Tiến bộ một kỹ năng |
| POST | `/{id}/regenerate` | Xếp lại job sinh tóm tắt và lộ trình. Chủ báo cáo gửi request không body, API trả `202 Accepted`. |
| GET | `/admin/all` | Danh sách cho ADMIN hoặc SUPER_ADMIN |
| GET | `/admin/{id}` | Chi tiết cho ADMIN hoặc SUPER_ADMIN |

Kích thước trang kẹp 1–100.

Hai API quản trị kiểm tra vai trò qua `requireAdministrator`. Tạo lại nội dung dùng ID tài khoản từ `X-User-Id`. Đối chiếu [controller](../api.md#report) khi tích hợp.

Khi xoá báo cáo theo phiên, service tính lại tiến bộ dựa trên các báo cáo còn lại. Kiểm tra cả thống kê và lịch sử kỹ năng sau khi xóa.

## 4. Thuật toán

### 4.1 Tạo báo cáo (`ReportServiceImpl.create`)

```mermaid
flowchart TD
    A[GradingCompletedEvent] --> B{Report của session tồn tại?}
    B -- có --> X[RPT_002: bỏ qua, idempotent]
    B -- không --> C[Lưu report COMPLETED,<br/>total_questions = số câu]
    C --> D[Lưu question_scores]
    D --> E[Nhóm theo skill_name không rỗng]
    E --> F[skill score = Σscore, max = Σmax, count = n]
    F --> G[Report total = Σscore, max = Σmax<br/>điểm thiếu tính là 0]
    G --> H[Mỗi skill: updateProgress userId, skill, score/count]
    H --> I[Evict cache]
```

`skillName` được chuyển qua Grading từ nhật ký câu hỏi. Kỹ năng thiếu tên cần được kiểm tra khi đối chiếu điểm theo nhóm.

### 4.2 Cập nhật tiến bộ (`updateProgress`)

Khóa dòng `SELECT … FOR UPDATE` theo (user, skill):

```text
latest   = score
average  = (average × attempts + score) / (attempts + 1)
attempts = attempts + 1
trend    = (trend + [score]) giữ 50 giá trị cuối
```

Không tồn tại dòng (user, skill) → tạo mới với `attempts = 1`.

### 4.3 Thống kê (`/stats`)

- `totalSessions` = số báo cáo của user.
- Trung bình / cao nhất / thấp nhất của `total_score / max_score × 100` (chỉ khi `max_score > 0`), làm tròn 2 chữ số.
- `topSkills` = 3 kỹ năng `average_score` cao nhất; `weakSkills` = 3 thấp nhất.

### 4.4 Tóm tắt và roadmap

- Báo cáo mới thiếu tóm tắt hoặc lộ trình được xếp job ngay trong transaction lưu báo cáo. Report Service gọi OpenRouter sau khi đã commit, dùng điểm và nhận xét đã lưu. Điểm và nhận xét gốc vẫn có thể xem trong lúc AI xử lý.
- `generation_status` trong API chi tiết có các giá trị `NOT_REQUESTED`, `PENDING`, `RUNNING`, `COMPLETED` và `FAILED`. Worker nhận job có khóa hàng, thử tối đa ba lần và có thể nhận lại job khi hết hạn giữ chỗ. Khi tạo lại, nội dung trước đó được giữ cho đến lúc kết quả mới lưu thành công.
- `roadmap_json` được sinh theo cấu trúc `{version, steps}`. Mỗi bước có `skill`, `reason`, `exercise` và `success_criterion`. `PUT /{id}` vẫn cho phép cập nhật thủ công.
- Report Service dùng `OPENROUTER_API_KEY`, `OPENROUTER_BASE_URL` và `OPENROUTER_MODEL`. Dùng `REPORT_AI_MODEL` nếu cần chọn model riêng cho báo cáo. Khi thiếu API key, job chuyển sang `FAILED`; người dùng có thể thử lại sau khi cấu hình.

## 5. Kafka consumer

| Thuộc tính | Giá trị |
|---|---|
| Topic | `${KAFKA_TOPIC_GRADING_COMPLETED:grading_completed}` |
| Group | `report-service`, `earliest` |
| Deserializer | JSON, không type header, `ignoreUnknown` |
| Lỗi | `GradingCompletedConsumer` bắt ngoại lệ và ghi log. Không có DLT tự động trong luồng này. |
| Idempotent | Theo `sessionId`; `RPT_002` (report đã tồn tại) coi là đã xử lý, không retry |

## 6. Cache (Redis, GenericJackson2Json)

| Cache | Key | TTL |
|---|---|---|
| `report` | id | 1h |
| `report_session` | sessionId | 1h |
| `user_stats` | userId | 30' |
| `user_progress` | userId | 30' |
| `user_progress_skill` | `userId:skill` | 30' |

Evict khi create, update, regenerate, delete.

## 7. Cấu trúc package

```
intellihirereport/
├── config      Kafka, Redis, JPA auditing, OpenAPI
├── controller  ReportController
├── dto         + dto/kafka (GradingCompletedEvent, QuestionScoreEvent)
├── entity      + enums (ReportStatus)
├── exception   RPT_001..007, PRG_001
├── kafka       GradingCompletedConsumer
├── mapper · repository
├── service     + impl (ReportServiceImpl, UserProgressServiceImpl)
└── utils
```

## 8. Rủi ro & lưu ý khi triển khai

1. **Tin cậy header định danh**: phân quyền dựa vào `X-User-Id`/`X-User-Role` từ gateway → service chỉ được expose qua gateway, gateway loại bỏ header do client tự gửi; kiểm tra quyền sở hữu cần áp dụng đồng nhất cho mọi endpoint theo `userId`.
2. `userId` trong sự kiện phải chuyển được bằng `Long.parseLong`.
3. Nếu mất sự kiện hoặc tạo báo cáo lỗi, đối chiếu theo `sessionId` trước khi xử lý lại.
4. **Tiến bộ theo kỹ năng**: chất lượng `skill_scores`/`user_progress` phụ thuộc `skillName` từ nhật ký câu hỏi; đổi tên topic/tag về sau sẽ tách lịch sử tiến bộ → nên dùng tên ổn định hoặc id kỹ năng.
5. **Tranh chấp khi cập nhật tiến bộ**: nhiều báo cáo cùng user xử lý song song → dựa vào `SELECT … FOR UPDATE` và `UQ(user_id, skill_name)`; xung đột insert dòng mới cần retry.

Xem [danh sách kiểm tra trước khi triển khai](../10-trien-khai-van-hanh.md#105-kiểm-tra-trước-khi-triển-khai).
