# Interview service – Thiết kế chi tiết

Interview service điều phối phiên phỏng vấn: tạo phiên từ câu hỏi của question service, hỏi–đáp thời gian thực qua WebSocket, kết thúc/hết hạn phiên và phát sự kiện cho grading.

| Thuộc tính | Giá trị |
|---|---|
| Repo | `intelli-hire-interviews` |
| Stack | Spring Boot 3.4.2, Java 21, Web, WebSocket (STOMP + SockJS), Data JPA, Validation, Spring Kafka, Flyway |
| Tên ứng dụng / port | `interview-service` / 8083 |
| DB | PostgreSQL `DB_NAME` (mặc định ngoài Compose là `interview_db`), schema `interviews`, bảng Flyway `flyway_schema_history_interviews` |
| JSON | `snake_case` cho REST và STOMP |
| Package gốc | `org.intellihireinterview` |

## 1. Trách nhiệm

- Tạo phiên (topic, độ khó, 1–20 câu), lưu danh sách câu hỏi theo thứ tự.
- Phát câu hỏi và nhận câu trả lời qua STOMP; REST dự phòng.
- Kết thúc phiên (thủ công / hết câu), tự hết hạn sau 60 phút.
- Phát sự kiện `session_completed` cho grading service.
- Chỉ chủ phiên được xem, trả lời, kết thúc và xóa phiên.

## 2. Mô hình dữ liệu

```mermaid
erDiagram
    interview_sessions ||--o{ question_logs : contains
    interview_sessions ||--o{ user_answers_raw : receives

    interview_sessions {
        bigserial id PK
        varchar user_id "NOT NULL, ≤255"
        varchar topic_id
        varchar topic "≤100"
        varchar difficulty_id
        varchar difficulty "≤20"
        varchar resume_id
        varchar jd_analysis_id
        varchar language
        varchar status "CREATED|ACTIVE|COMPLETED|EXPIRED"
        timestamp started_at
        timestamp ended_at
        timestamp created_at
    }
    question_logs {
        bigserial id PK
        bigint session_id FK "CASCADE"
        varchar question_id "≤255"
        text question_text
        varchar skill_name
        int question_order
        timestamp asked_at
    }
    user_answers_raw {
        bigserial id PK
        bigint session_id FK "CASCADE, UQ(session_id, question_id)"
        varchar question_id "≤255"
        text answer_text
        timestamp submitted_at
    }
```

- Index: `interview_sessions(user_id)`, `interview_sessions(status)`.
- `user_id` và `question_id` kiểu VARCHAR(255) để khớp định danh String của auth service và UUID của question service (ADR-010).
- Mỗi câu hỏi chỉ nhận một câu trả lời trong một phiên: kiểm tra ở tầng service và ràng buộc `UNIQUE (session_id, question_id)` trên `user_answers_raw`.

## 3. API REST – `/api/v1/interviews/sessions`

| Method | Path | Mô tả | Body / tham số |
|---|---|---|---|
| POST | `/` | Tạo phiên → 201 | Xem hai mẫu bên dưới |
| GET | `/` | Phiên của tôi | `page`=0, `size`=20 (≤100), sắp theo `createdAt` giảm dần |
| GET | `/{sessionId}` | Chi tiết + câu hỏi + câu trả lời | – |
| PUT | `/{sessionId}/end` | Kết thúc phiên | – |
| DELETE | `/{sessionId}` | Xóa phiên | – |
| POST | `/{sessionId}/answers` | Gửi câu trả lời | `question_id`, `answer_text` (≤ 10000) |

- `HeaderAuthFilter` bắt buộc cho mọi endpoint `/api/**`: đọc `X-User-Id` do API gateway gán sau khi xác thực JWT, đặt vào request attribute `userId`; thiếu header → 401.
- Mọi thao tác trên `/{sessionId}` kiểm tra `session.userId` khớp người gọi; không khớp → 403. Riêng lời gọi nội bộ từ grading service (`GET /{sessionId}` kèm `X-User-Id` của chủ phiên) cũng đi qua kiểm tra này.

### 3.1 Chọn nguồn

`topic` là tên hiển thị bắt buộc. `question_count` nhận 1–20, mặc định 5. Angular lấy độ khó từ `GET /api/v1/difficulties`, đợi `GET /api/v1/questions/count?topicId=...&difficultyId=...` và chặn gửi khi chủ đề trống. Bộ lọc lấy câu hỏi dùng ID từ danh mục.

```json
{"topic":"Java","topic_id":"<topic-id>","difficulty_id":"<difficulty-id>","difficulty":"mid","question_source":"bank","question_count":3}
```

Với `question_source=resume`, bắt buộc `resume_id`. Bỏ `jd_analysis_id` nếu chỉ luyện theo CV. Khi có JD, chọn phân tích `COMPLETED` của đúng hồ sơ. Interview gọi Question trước khi lưu phiên AI. Question nhận một trong hai trường `resumeId` hoặc `jdAnalysisId`.

```json
{"topic":"Backend","question_source":"resume","resume_id":"<resume-id>","jd_analysis_id":"<analysis-id>","question_type":"technical","language":"Vietnamese","question_count":5}
```

`InterviewSessionServiceImpl` ánh xạ loại câu hỏi technical, behavioral hoặc coding. Với câu AI, mức junior/mid/senior tương ứng EASY/MEDIUM/HARD. Khi câu sinh ra thiếu ID ngân hàng, service tạo ID `ai-` kèm 32 ký tự hex để vừa cột 36 ký tự của Grading và Report.

## 4. Vòng đời và phản hồi

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> ACTIVE: Lưu nhật ký câu hỏi
    ACTIVE --> COMPLETED: PUT end hoặc next sau câu cuối
    ACTIVE --> EXPIRED: Quá thời hạn
    COMPLETED --> [*]
    EXPIRED --> [*]
```

`AnswerServiceImpl` lưu câu trả lời và phát `answers_submitted`. Với STOMP, `InterviewWebSocketController` gọi Grading trên executor riêng, trả `FEEDBACK` rồi chờ `next`. Đọc [thứ tự message và sự kiện](../05-thiet-ke-tich-hop.md). Simple broker lưu trạng thái trong từng instance. Khi mở rộng cần tính đến kết nối SockJS và việc chia sẻ message.

## 5. Cấu hình

[application.yml](../../intelli-hire-interviews/src/main/resources/application.yml) đặt thời hạn 60 phút, chu kỳ quét 300000 ms. `QUESTION_SERVICE_URL` phục vụ cả hai nguồn, `GRADING_SERVICE_URL` dùng để chấm từng câu. Theo dõi log khi đã kết thúc phiên mà chưa có báo cáo vì việc lưu phiên và phát Kafka là hai thao tác riêng.
