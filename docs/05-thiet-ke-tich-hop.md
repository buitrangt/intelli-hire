# 05 – Tích hợp phỏng vấn, chấm điểm và báo cáo

## 5.1 Luồng chính

```mermaid
sequenceDiagram
    participant FE as Angular
    participant I as Interview
    participant Q as Question
    participant R as Resume
    participant G as Grading
    participant K as Kafka
    participant P as Report
    FE->>I: POST /api/v1/interviews/sessions
    alt Ngân hàng
        I->>Q: GET /api/v1/questions/random
    else CV hoặc CV và JD
        I->>Q: POST /api/v1/questions/generate
        Q->>R: Đọc profile hoặc practice-profile
    end
    I-->>FE: 201, phiên ACTIVE
    FE->>I: STOMP start
    loop Từng câu
        I-->>FE: QUESTION
        FE->>I: answer
        I->>K: answers_submitted
        I->>G: POST /api/v1/gradings/answer
        I-->>FE: FEEDBACK
        FE->>I: next
    end
    I->>K: session_completed
    I-->>FE: SESSION_END
    K->>G: session_completed
    G->>I: GET chi tiết phiên
    opt Có câu trả lời
        G->>G: Chấm phần còn thiếu và tổng hợp
        G->>K: grading_completed
        K->>P: grading_completed
        P->>P: Lưu điểm và xếp lịch sinh nội dung
        FE->>P: GET /api/v1/reports/session/{sessionId}
    end
```

Sơ đồ lược bỏ Gateway và các lời gọi OpenRouter. Xem [tạo phiên](services/interview-service.md) để chọn nguồn. Kết thúc thủ công và hết hạn cũng phát `session_completed`. Nếu chưa có câu trả lời, consumer dừng sau khi lấy chi tiết phiên.

## 5.2 Hợp đồng Kafka

| Topic mặc định | Producer | Consumer trong repo | Dữ liệu |
|---|---|---|---|
| `answers_submitted` | Interview | Chưa có | `sessionId`, `questionId`, `userId`, `answerText`, `questionText`, `submittedAt` |
| `session_completed` | Interview | Grading, group `grading-service` | Thời gian, trạng thái và số lượng câu |
| `grading_completed` | Grading | Report, group `report-service` | Điểm và kỹ năng theo từng câu |

Ví dụ `session_completed` với ID phiên dạng số.

```json
{"sessionId":42,"userId":"7","topic":"Java","difficulty":"mid","finalStatus":"COMPLETED","startedAt":"2026-10-01T09:00:00","endedAt":"2026-10-01T09:04:00","totalQuestions":1,"answeredQuestions":1}
```

Grading chuyển ID phiên thành chuỗi. Report nhận `userId` dạng chuỗi số rồi chuyển thành `Long`. Ví dụ `grading_completed` tương ứng.

```json
{"sessionId":"42","userId":"7","topic":"Java","questionScores":[{"questionId":"q1","questionText":"Khi nào dùng Set?","answerText":"Khi cần phần tử duy nhất.","score":8,"maxScore":10,"feedback":"Bổ sung ví dụ về equals.","skillName":"Java"}]}
```

`skillName` đi từ nhật ký câu hỏi đến kết quả chấm rồi sang báo cáo. Phản hồi chi tiết `evaluation` và `sampleAnswer` có trong kết quả Grading nhưng không thuộc payload của `GradingCompletedProducer`. Xem [cấu hình topic](10-trien-khai-van-hanh.md).

## 5.3 Giao thức WebSocket (interview)

Angular mở SockJS `/ws/interview`, truyền `X-User-Id` khi CONNECT và SEND, rồi SUBSCRIBE `/topic/interview/{sessionId}`. Mỗi lệnh dưới đây dùng tiền tố `/app/interview/{sessionId}/`.

| Lệnh | Body ví dụ | Phản hồi |
|---|---|---|
| `start` | Trống | `QUESTION` đầu tiên hoặc `SESSION_END` |
| `answer` | `{"question_id":"q1","answer_text":"..."}` | Lưu câu trả lời và chấm bất đồng bộ. `FEEDBACK` chứa điểm, nhận xét, câu mẫu và đánh giá khi có. Nếu chấm lỗi, `grading_failed` là true. |
| `next` | `{"question_id":"q1"}` | `QUESTION` tiếp theo hoặc `SESSION_END` |

Client chờ người dùng xem phản hồi trước khi gửi `next`. Controller có thể trả `ERROR` khi không xử lý được lệnh. Gateway cho qua đường dẫn SockJS, WebSocketConfig cho phép origin `*` và dùng simple broker theo phiên. Đây là kênh theo topic, chưa có bảo đảm riêng tư theo người đăng nhập. Xem [mô hình tin cậy](07-bao-mat.md).

## 5.4 REST nội bộ

| Bên gọi | Điểm đến | Mục đích |
|---|---|---|
| Interview | `GET /api/v1/questions/random` | Lọc theo `count`, `topic_id`, `difficulty_id` và `type` khi có |
| Interview | `POST /api/v1/questions/generate` | Sinh câu hỏi với ngữ cảnh CV hoặc phân tích JD |
| Question | `GET /api/v1/resumes/{id}/profile` hoặc `GET /api/v1/jd-analyses/{id}/practice-profile` | Lấy dữ liệu luyện tập của chủ hồ sơ |
| Interview | `POST /api/v1/gradings/answer` | Chấm một câu trong phòng |
| Grading | `GET /api/v1/interviews/sessions/{id}` | Ghép câu trả lời với nhật ký câu hỏi theo ID, giữ kỹ năng và ngôn ngữ |

## 5.5 Quy ước client

Tra [đường dẫn REST](api.md) qua Gateway. Auth dùng `/v1` khi gọi trực tiếp. Interview dùng `snake_case` cho REST và STOMP. Các DTO phản hồi của Grading và Report cũng có `@JsonNaming` riêng. Đọc DTO tương ứng trước khi ánh xạ tên trường, đặc biệt khi chuyển giữa JSON HTTP và Kafka.
