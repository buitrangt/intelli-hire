# Tiến độ triển khai module `intelli-hire-report` (Report & Analytics Service)

> **Cập nhật:** Sprint 4  
> **Trạng thái:** Backend hoàn thành 100% bám sát mã nguồn gốc `intel-hire-full` (Entity, Flyway migration, Redis cache, Kafka consumer, Use cases, Rest Controller, OpenAPI, Unit tests & Integration tests).

---

## 1. Cấu trúc và Kiến trúc Đã Hoàn Thiện

Module `intelli-hire-report` xây dựng theo kiến trúc phân lớp chuẩn:

- **Entity & Domain (`entity`)**:
  - `BaseEntity`: UUID ID tự sinh (`@PrePersist`), JPA Auditing (`createdAt`, `createdBy`, `lastUpdatedAt`, `lastUpdatedBy`).
  - `InterviewReport`: Báo cáo tổng thể phiên phỏng vấn (`sessionId` UNIQUE, `userId`, `topic`, `totalScore`, `maxScore`, `summary`, `roadmapJson` kiểu `jsonb`, `totalQuestions`, `status`).
  - `SkillScore`: Điểm số tổng hợp theo kỹ năng trong phiên phỏng vấn (`reportId`, `skillName`, `score`, `maxScore`, `questionCount`, `feedback`).
  - `QuestionScore`: Điểm chi tiết cho từng câu hỏi (`reportId`, `questionId`, `questionText`, `answerText`, `score`, `maxScore`, `feedback`, `skillName`).
  - `UserProgress`: Theo dõi tiến trình điểm theo kỹ năng qua nhiều phiên của user (`userId`, `skillName`, `latestScore`, `averageScore`, `totalAttempts`, `scoreTrend` kiểu `jsonb`).
  - `ReportStatus`: Enum (`PENDING`, `COMPLETED`, `FAILED`).

- **Database & Flyway Migration (`db/migration`)**:
  - `V1__init.sql`: Tạo 4 bảng `interview_reports`, `skill_scores`, `question_scores`, `user_progress` kèm khóa ngoại `ON DELETE CASCADE` và các chỉ mục (`idx_reports_user_id`, `idx_reports_user_status`, `idx_skill_scores_report_id`, `idx_question_scores_report_id`, `idx_user_progress_user_id`, UNIQUE `idx_user_progress_user_skill`).

- **Repository Layer (`repository`)**:
  - `InterviewReportRepository`: Tìm theo `sessionId`, phân trang lịch sử theo `userId` và `status`, tính toán thống kê SQL (`countByUserId`, `getAverageScorePercentByUserId`, `getMaxScorePercentByUserId`, `getMinScorePercentByUserId`).
  - `SkillScoreRepository`: Lấy danh sách điểm kỹ năng theo `reportId`.
  - `QuestionScoreRepository`: Lấy danh sách điểm câu hỏi theo `reportId`.
  - `UserProgressRepository`: Lấy danh sách tiến trình theo user sắp xếp theo kỹ năng; khóa bi quan `@Lock(LockModeType.PESSIMISTIC_WRITE)` qua `findByUserIdAndSkillNameForUpdate` để tránh race condition khi cập nhật tiến trình đồng thời.

- **Kafka Event Consumer (`kafka`)**:
  - `GradingCompletedConsumer`: Lắng nghe topic `grading_completed` (nhóm `report-service`), nhận sự kiện chấm điểm từ Grading Service, tự động chuyển đổi sang `CreateReportRequest` và gọi `reportService.create()`.
  - Đảm bảo tính Idempotent: Kiểm tra trùng `sessionId` trước khi lưu, xử lý ngoại lệ trùng lặp an toàn.

- **Service Layer (`service` & `service/impl`)**:
  - `ReportService` & `ReportServiceImpl`:
    - Tạo báo cáo, tự động nhóm và tổng hợp điểm theo từng kỹ năng (`SkillScore`), tính điểm tổng (`totalScore`/`maxScore`), cập nhật tiến độ `UserProgress`.
    - Lấy báo cáo theo `sessionId` hoặc `id` kèm cache Redis 1 giờ.
    - Lấy lịch sử báo cáo có phân trang (`Pageable`) và lọc theo trạng thái.
    - Lấy thống kê tổng quan của user: tổng số phiên, điểm trung bình %, điểm cao nhất %, điểm thấp nhất %, top 3 kỹ năng mạnh nhất, top 3 kỹ năng cần cải thiện.
    - Tái tạo lộ trình (`regenerateRoadmap`).
    - Xóa báo cáo theo `sessionId` (cascade delete qua DB) và tự động xóa cache liên quan.
    - API quản trị (`getAllReports`) cho Admin.
  - `UserProgressService` & `UserProgressServiceImpl`:
    - Xem danh sách kỹ năng hoặc chi tiết từng kỹ năng của user kèm cache Redis 30 phút.
    - Cập nhật điểm kỹ năng với khóa bi quan, tính điểm trung bình cộng tích lũy, lưu lịch sử chuỗi điểm (`scoreTrend`) giới hạn tối đa 50 phần tử gần nhất.

- **Web Controller & DTOs (`controller` & `dto`)**:
  - `ReportController`:
    - `POST /v1/reports`: Tạo mới báo cáo (201 Created).
    - `PUT /v1/reports/{id}`: Cập nhật tóm tắt và lộ trình.
    - `GET /v1/reports/session/{sessionId}`: Lấy chi tiết báo cáo theo session.
    - `GET /v1/reports/{id}`: Lấy chi tiết báo cáo theo ID.
    - `DELETE /v1/reports/session/{sessionId}`: Xóa báo cáo.
    - `GET /v1/reports/history/{userId}`: Lịch sử báo cáo (hỗ trợ phân trang, sắp xếp).
    - `GET /v1/reports/stats/{userId}`: Thống kê hiệu suất người dùng.
    - `GET /v1/reports/progress/{userId}`: Tiến trình toàn bộ kỹ năng.
    - `GET /v1/reports/progress/{userId}/{skillName}`: Tiến trình kỹ năng cụ thể.
    - `POST /v1/reports/{id}/regenerate`: Sinh lại lộ trình cải thiện.
    - `GET /v1/reports/admin/all`: Xem tất cả báo cáo hệ thống (kiểm tra header `X-User-Role`).
  - DTOs chuẩn hóa snake_case qua `@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)`.

- **Cache & Infrastructure (`config`)**:
  - `RedisConfig`: Tùy biến `GenericJackson2JsonRedisSerializer` với JavaTimeModule, cấu hình TTL cho từng cache region (`report`, `report_session`, `user_stats`, `user_progress`, `user_progress_skill`).
  - `KafkaConsumerConfig`: Deserializer JSON an toàn cho `GradingCompletedEvent`.
  - `OpenApiConfig`: Cấu hình tài liệu Swagger/OpenAPI.
  - `JpaAuditingConfig`: Tự động lấy username từ header `X-User-Name`.

---

## 2. Kiểm Thử Tự Động (Unit & Integration Tests)

Tổng số test case: **79 tests** đạt tỷ lệ pass **100%**:
1. `ReportControllerIntegrationTest`: 37 tests (End-to-End flow: create -> get -> update -> regenerate -> delete, kiểm tra tính toán điểm, phân trang, lọc, validate dữ liệu).
2. `ReportControllerTest`: 13 tests (Web slice tests kiểm thử từng endpoint, mã phản hồi HTTP, quyền truy cập admin).
3. `ReportServiceImplTest`: 14 tests (Business logic, kiểm tra duplicate session, tính toán top/weak skills, cache eviction).
4. `UserProgressServiceImplTest`: 6 tests (Xử lý tiến độ kỹ năng, tính trung bình cộng tích lũy, cắt lát chuỗi điểm tối đa 50 phần tử).
5. `GradingCompletedConsumerTest`: 2 tests (Parse sự kiện Kafka, xử lý lỗi an toàn).
6. `ReportMapperTest`: 7 tests (Chuyển đổi Entity <-> DTO, JSON parsing/serialization).
7. `IntelliHireReportApplicationTests`: 1 test (Khởi tạo ApplicationContext).

Lệnh thực thi kiểm thử:
```bash
mvn test -f intelli-hire-report/pom.xml
```
