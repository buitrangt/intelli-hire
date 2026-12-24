# Grading service – Chấm điểm

Spring Boot 3.4.2, Java 21, cổng 8084, context `/api`. [Cấu hình](../../intelli-hire-grading/src/main/resources/application.yml) · [Migration](../../intelli-hire-grading/src/main/resources/db/migration/)

## 1. Hai thời điểm chấm

- Trong phòng, Interview gọi `POST /api/v1/gradings/answer`. Grading tạo hoặc sử dụng phiên `PROCESSING` có `incremental=true`. Kết quả từng câu có điểm, nhận xét, câu trả lời mẫu và đánh giá có cấu trúc. Nếu LLM chưa trả kết quả dùng được, phòng có thể báo lỗi chấm và vẫn giữ câu trả lời.
- Khi nhận `session_completed`, `SessionCompletedConsumer` lấy chi tiết phiên, ghép theo `questionId` và gửi tất cả câu hỏi của phiên cho `GradingServiceImpl.grade`. Mỗi câu trong luồng này có `maxScore=10.0`. Câu bỏ trống nhận 0 điểm, không gọi LLM, và vẫn tính vào tổng điểm tối đa của phiên. Phiên không có câu trả lời nào được bỏ qua.
- `completeIncremental` tận dụng kết quả đã chấm và xử lý phần còn thiếu. Với phiên chưa chấm từng câu, service chấm theo lô. `GradingCompletedProducer` gửi [kết quả cho Report](../05-thiet-ke-tich-hop.md).

## 2. Mô hình dữ liệu

```mermaid
erDiagram
    grading_sessions ||--o{ grading_results : contains
    grading_sessions {
        varchar id PK "UUID"
        varchar session_id UK "id phiên phỏng vấn"
        varchar user_id
        varchar topic
        boolean incremental
        varchar status "PROCESSING|COMPLETED|FAILED"
        int total_questions
        int graded_count
        text error_message
    }
    grading_results {
        varchar id PK
        varchar grading_session_id FK "CASCADE"
        varchar question_id
        text question_text
        text answer_text
        varchar skill_name "topic/tag của câu hỏi"
        double score "0..max_score"
        double max_score "mặc định 10"
        text feedback
        text sample_answer
        text evaluation
        text prompt_used
        varchar model_used
        bigint latency_ms
    }
```

`BaseEntity`: `id` UUID (VARCHAR 36), `created_at`, `created_by`, `last_updated_at`, `last_updated_by`. `grading_session_id` là cột thường trong JPA; ràng buộc FK khai báo ở migration SQL. `session_id` được chuyển từ Long thành String, `user_id` kiểu String (ADR-010).

## 3. API – `/api/v1/gradings`

| Method | Path | Mô tả | Cache |
|---|---|---|---|
| POST | `/` | Chấm danh sách câu trả lời của một phiên | – |
| POST | `/answer` | Chấm và trả đánh giá một câu | – |
| GET | `/{id}` | Theo id lượt chấm | `grading` |
| GET | `/session/{sessionId}` | Theo id phiên phỏng vấn | `grading_session` |
| GET | `/history/{userId}` | Lịch sử: `status`, `page`=0, `size`=10, `sort=createdAt,desc` (createdAt, lastUpdatedAt) | – |
| GET | `/admin/all` | Toàn bộ cho ADMIN, SUPER_ADMIN hoặc ROLE_ADMIN | – |

Các DTO kết quả dùng `snake_case`. Với `/admin/all`, controller kiểm tra vai trò qua `SecurityUtils.isAdmin`. Tra [controller](../api.md#grading) để xem chi tiết request.

## 4. Trạng thái, lỗi và vận hành

`grading_sessions.session_id` là chuỗi duy nhất. `PROCESSING` chỉ ra phiên đang chấm, `COMPLETED` là đã tổng hợp, `FAILED` là chấm thất bại. Cache theo ID và phiên bỏ qua kết quả `PROCESSING`. Kiểm tra cả `graded_count` lẫn trạng thái khi đối chiếu kết quả.

`KafkaConsumerConfig` đặt `FixedBackOff(5000, 3)` cho listener kết thúc phiên. Khi hết lượt thử, handler ghi log và bỏ qua bản ghi. Cần đối chiếu log theo ID phiên nếu thiếu báo cáo.

| Nhóm | Biến | Mặc định trong YAML |
|---|---|---|
| Kết nối | `INTERVIEW_SERVICE_URL` | http://localhost:8083 |
| OpenRouter | `OPENROUTER_TIMEOUT`, `OPENROUTER_TEMPERATURE`, `OPENROUTER_MAX_TOKENS` | 30000 ms, 0.3, 1024 |
| Pool | `GRADING_POOL_CORE`, `GRADING_POOL_MAX`, `GRADING_POOL_QUEUE` | 10, 20, 100 |
| Kafka | `KAFKA_TOPIC_SESSION_COMPLETED`, `KAFKA_TOPIC_GRADING_COMPLETED` | `session_completed`, `grading_completed` |
