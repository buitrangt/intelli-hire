# Resume service – Thiết kế chi tiết

Resume service quản lý CV có cấu trúc, lưu file lên MinIO, parse CV bất đồng bộ bằng AI, sinh skill profile và AI review.

| Thuộc tính | Giá trị |
|---|---|
| Repo | `intelli-hire-resume` |
| Stack | Spring Boot 3.4.2, Java 21, Data JPA, Redis, MinIO SDK, PDFBox 3, Apache POI, Flyway, spring-dotenv, Testcontainers |
| Port / context | `${SERVER_PORT:8082}` / không có (mapping bao gồm `/api`) |
| DB | PostgreSQL, Flyway (bảng `flyway_schema_history_resume`) |
| Package gốc | `org.intellihireresume` |

## 1. Trách nhiệm

- CRUD resume và các mục: liên hệ, học vấn, kinh nghiệm, kỹ năng.
- Upload / tải / xóa file (PDF, DOCX ≤ 5MB), một file mỗi resume.
- Parse CV bất đồng bộ qua hàng đợi Redis + worker pool.
- Skill profile, AI review CV.
- Danh mục kỹ năng dùng chung; hồ sơ tổng hợp cho question service.
- JD (mô tả công việc): nhập text / upload file, AI đọc yêu cầu, phân tích CV so với JD và danh sách nên luyện (§10).
- Đảm bảo mỗi người dùng chỉ truy cập được resume của chính mình.

## 2. Mô hình dữ liệu

```mermaid
erDiagram
    resumes ||--o| resume_files : "1-1"
    resumes ||--o| resume_parse_jobs : "1-1"
    resumes ||--o| resume_contacts : "1-1"
    resumes ||--o| resume_skill_profiles : "1-1"
    resumes ||--o| resume_reviews : "1-1"
    resumes ||--o{ resume_experiences : has
    resumes ||--o{ resume_educations : has
    resumes ||--o{ resume_skills : has
    skills ||--o{ resume_skills : used

    resumes {
        varchar id PK "UUID"
        varchar user_id "String, ≤36"
        varchar title "duy nhất theo user với hồ sơ active (V15)"
        varchar status "ResumeStatus"
        boolean is_active
        text raw_text
    }
    resume_files {
        varchar id PK
        varchar resume_id FK,UK
        varchar original_name
        varchar file_type "PDF|DOCX"
        bigint file_size_bytes
        varchar object_bucket
        text object_key
        varchar object_etag
    }
    resume_parse_jobs {
        varchar id PK
        varchar resume_id FK,UK
        varchar status "JobStatus"
        varchar job_type "PARSE|REPARSE|ANALYZE"
        int progress
        int retry_count
        text error_message
        timestamp started_at
        timestamp finished_at
    }
    resume_contacts {
        varchar id PK
        varchar resume_id FK,UK
        varchar full_name
        varchar email
        varchar phone
        varchar location
        varchar linkedin_url
    }
    resume_experiences {
        varchar id PK
        varchar resume_id FK
        varchar company
        varchar title
        date start_date
        date end_date
        boolean is_current
        varchar experience_type "WORK|INTERNSHIP|PERSONAL_PROJECT; only WORK/INTERNSHIP count toward years_estimated"
    }
    resume_educations {
        varchar id PK
        varchar resume_id FK
        varchar school
        varchar degree
        varchar field
        int start_year
        int end_year
    }
    skills {
        varchar id PK
        varchar name UK
        varchar category
        varchar type "TECHNICAL|TOOL|SOFT"
        json aliases
        boolean is_active
    }
    resume_skills {
        varchar id PK
        varchar resume_id FK
        varchar skill_id FK
        varchar proficiency_level
        numeric years_experience
        numeric confidence_score
        varchar evidence_text
        boolean is_primary
    }
    resume_skill_profiles {
        varchar id PK
        varchar resume_id FK,UK
        json top_skills
        numeric years_estimated
        varchar seniority
        text summary
        int practice_months "personal projects only; shown, not used for the level"
        varchar code_level "BEGINNER|INTERMEDIATE|ADVANCED from GitHub code; null without code"
        text code_level_reason
        json signals
    }
    resume_reviews {
        varchar id PK
        varchar resume_id FK,UK
        numeric overall_score "0.0-10.0"
        json sections
        json strengths
        json weaknesses
        json priority_actions
        json claim_checks "CV project claims vs linked GitHub code"
    }
```

`BaseEntity`: `id` UUID, `created_at` (`@CreationTimestamp`), `created_by` (mặc định `system`), `updated_at`, `updated_by`. `resume_skills` có UQ(`resume_id`,`skill_id`).

### Enum

| Enum | Giá trị |
|---|---|
| `ResumeStatus` | UPLOADED, PARSING, COMPLETED, FAILED, DELETED |
| `JobStatus` | QUEUED, RUNNING, SUCCEEDED, FAILED, CANCELED |
| `JobType` | PARSE (ưu tiên 1, ~2'), REPARSE (2, ~2'), ANALYZE (3, ~5') |
| `FileType` | PDF (`application/pdf`), DOCX (`…wordprocessingml.document`), tối đa 5MB |
| `SeniorityLevel` | INTERN = chưa có việc WORK nào (chỉ dự án/thực tập); còn lại theo năm đi làm: JUNIOR 0–2, MID 2–5, SENIOR 5–8, LEAD 8–12, PRINCIPAL 12+ năm |
| `CodeLevel` | BEGINNER / INTERMEDIATE / ADVANCED: AI chấm code GitHub theo độ sâu và độ đa dạng, không theo số lượng dự án |
| `SkillType` | TECHNICAL (trọng số 3), TOOL (2), SOFT (1) |

## 3. API

| Method | Path | Mô tả |
|---|---|---|
| POST / GET | `/api/v1/resumes` | Tạo (tiêu đề duy nhất theo user) / danh sách của tôi |
| GET / PUT / DELETE | `/api/v1/resumes/{id}` | Chi tiết / sửa / xóa mềm |
| POST | `/api/v1/resumes/{id}/reprocess` | Parse lại (REPARSE) |
| POST | `/api/v1/resumes/{resumeId}/files` | Upload multipart |
| GET | `/api/v1/resumes/{resumeId}/files` | Metadata file |
| GET | `/api/v1/resumes/{resumeId}/files/download` | Tải file |
| DELETE | `/api/v1/resumes/{resumeId}/files` | Xóa file |
| POST | `/api/v1/parse-jobs` | Tạo/reset job (`resumeId`, `jobType`) |
| GET | `/api/v1/parse-jobs/{id}` | Trạng thái, tiến độ |
| PUT | `/api/v1/parse-jobs/{id}/cancel` | Hủy |
| GET / PUT | `/api/v1/resumes/{resumeId}/contact` | Liên hệ |
| GET, POST, PUT `/{id}`, DELETE `/{id}` | `/api/v1/resumes/{resumeId}/experiences` · `/educations` · `/skills` | Kinh nghiệm, học vấn, kỹ năng |
| GET / POST `/generate` / PUT | `/api/v1/resumes/{resumeId}/skill-profile` | Skill profile |
| GET / POST `/generate` | `/api/v1/resumes/{resumeId}/review` | AI review |
| GET | `/api/v1/resumes/{resumeId}/profile` | Hồ sơ tổng hợp (question service gọi, chuyển tiếp `X-User-Id` của người dùng) |
| GET | `/api/v1/skills`, `/{id}`, `/search` | Danh mục kỹ năng |
| POST / GET | `/api/v1/job-descriptions` | Tạo JD từ text (201) / danh sách của tôi (phân trang `page`, `size` ≤ 50, không kèm `rawText`) |
| POST | `/api/v1/job-descriptions/upload` | Upload JD multipart `file` (PDF/DOCX ≤ 5MB) + `title`, `companyName?` |
| GET / PUT / DELETE | `/api/v1/job-descriptions/{id}` | Chi tiết + `requirements` / sửa (đổi text → đọc lại) / xoá mềm |
| POST | `/api/v1/job-descriptions/{id}/reparse` | AI đọc lại JD (202) |
| POST / GET | `/api/v1/job-descriptions/{id}/analyses` | Phân tích CV vs JD `{resumeId}` (202) / lịch sử, mới nhất trước |
| GET | `/api/v1/jd-analyses/{analysisId}` | Kết quả phân tích (FE poll) |
| GET | `/api/v1/jd-analyses/{analysisId}/practice-profile` | Dữ liệu cho question service (chuyển tiếp `X-User-Id`) |

Header: `X-User-Id` (bắt buộc trừ `/skills`), `X-User-Role`, do gateway gắn.

Quyền sở hữu: mọi truy vấn resume, file, parse-job và các mục con đều lọc theo `user_id = X-User-Id`. Resume không thuộc người dùng được xử lý như không tồn tại (404) để không tiết lộ sự tồn tại của CV người khác.

## 4. Pipeline parse CV

```mermaid
sequenceDiagram
    autonumber
    participant FE
    participant C as ResumeFileController
    participant FS as ResumeFileService
    participant M as MinIO
    participant DB
    participant Q as Redis resume:parse:queue
    participant SCH as ResumeQueueScheduler (5s)
    participant W as Worker (@Async workerPool)
    participant AI as AiProvider

    FE->>C: POST /resumes/{id}/files (multipart)
    C->>FS: upload
    FS->>DB: resume active, thuộc X-User-Id, chưa gắn file?
    FS->>FS: validate MIME + size ≤ 5MB
    FS->>M: putObject {resumeId}/{uuid}.pdf
    FS->>DB: insert resume_files, createOrReset job QUEUED
    FS-->>Q: LPUSH jobId (afterCommit)
    FS-->>FE: 201
    SCH->>Q: RPOP
    SCH->>W: processJob(resumeId)
    W->>DB: job RUNNING, resume PARSING
    W->>M: getObject
    W->>DB: progress 30 → 50
    alt provider hỗ trợ file (Gemini)
        W->>AI: parseFromBytes
    else
        W->>W: PDFBox / POI trích text
        W->>AI: parse(rawText, skillCatalog)
    end
    W->>DB: xóa dữ liệu cũ, ghi contact/exp/edu/skills/profile
    W->>DB: progress 100, job SUCCEEDED, resume COMPLETED
    loop polling
        FE->>C: GET /parse-jobs/{id}
    end
```

Retry khi gọi AI: 401 không retry · 429 chờ `retryAfter` · lỗi khác backoff 2 s, 4 s, 8 s (`ai.max-retries=3`). Lỗi cuối → job `FAILED` (`error_message` ≤ 1000 ký tự, `retry_count+1`), resume `FAILED`.

### State machine parse job

```mermaid
stateDiagram-v2
    [*] --> QUEUED: upload / createOrReset / reprocess
    QUEUED --> RUNNING: worker nhận
    RUNNING --> SUCCEEDED
    RUNNING --> FAILED
    QUEUED --> CANCELED: cancel
    RUNNING --> CANCELED: cancel
    FAILED --> QUEUED: retry (createOrReset)
    SUCCEEDED --> QUEUED: REPARSE
```

Tạo job mới khi job của resume ở trạng thái `QUEUED/RUNNING` → `JOB_003`; hủy ở trạng thái khác → `JOB_002`.

## 5. Trừu tượng hóa AI

```mermaid
classDiagram
    class AiProvider {
        <<interface>>
        +parse(rawText, skillCatalog) ParsedResume
        +parseFromBytes(bytes, mime, catalog) ParsedResume
        +supportsFileInput() boolean
        +complete(system, user) String
    }
    AiProvider <|.. OpenAiProvider
    AiProvider <|.. ClaudeProvider
    AiProvider <|.. GeminiProvider
    AiProvider <|.. GrokProvider
    AiProvider <|.. OpenRouterProvider
    class AiConfig {
        @ConditionalOnProperty ai.provider
    }
    AiConfig ..> AiProvider : tạo đúng 1 bean
    class AiParsingService
    class ResumeReviewService
    AiParsingService --> AiProvider
    ResumeReviewService --> AiProvider : complete()
```

Mọi provider cài đặt đầy đủ `parse()` và `complete()`; do đó cả parse CV lẫn AI review chạy được với bất kỳ giá trị `AI_PROVIDER` nào.

| Provider | Endpoint | Model mặc định | Ghi chú |
|---|---|---|---|
| openai (mặc định) | api.openai.com | gpt-4o-mini | |
| claude | api.anthropic.com | claude-haiku-4-5-20251001 | |
| gemini | generativelanguage.googleapis.com | gemini-2.0-flash | Hỗ trợ gửi file trực tiếp |
| grok | api.x.ai | grok-3 | |
| openrouter | openrouter.ai | x-ai/grok-4.1-fast | |

### AI review – định dạng đầu ra (camelCase, dùng chung cho response API)

```json
{
  "overallScore": 7.5,
  "sections": {
    "contact": {"score": 9, "feedback": "…"},
    "experience": {"score": 7, "feedback": "…"},
    "education": {"score": 8, "feedback": "…"},
    "skills": {"score": 7, "feedback": "…"},
    "presentation": {"score": 6, "feedback": "…"}
  },
  "strengths": ["…"],
  "weaknesses": ["…"],
  "priorityActions": ["…"],
  "claimChecks": [{"claim": "Built an FSM for enemies", "repo": "owner/2D", "verdict": "CONFIRMED|PARTLY|NOT_FOUND", "evidence": "Monster.cs …"}]
}
```

Đồng bộ (10–40 s, không giữ transaction trong lúc gọi GitHub/AI); cần CV đã parse có `raw_text` (`REVIEW_002`); đọc lại code GitHub các repo link trong CV để điền `claimChecks` (không có link → `[]`); AI lỗi hoặc JSON thiếu điểm → 502 `REVIEW_003` và review cũ giữ nguyên; kết quả upsert vào `resume_reviews`.

### Hồ sơ tổng hợp cho question service – `GET /resumes/{resumeId}/profile`

Một lần gọi, không có dữ liệu liên hệ (tên, email, SĐT). `PRF_001` khi CV chưa parse; `review` = null khi chưa review.

```json
{
  "resumeId": "…", "title": "…",
  "seniority": "INTERN", "yearsEstimated": 0.0, "practiceMonths": 7,
  "codeLevel": "INTERMEDIATE", "codeLevelReason": "…", "summary": "…",
  "topSkills": [{"skillId": "…", "name": "Unity", "type": "TECHNICAL", "category": "Game", "score": 4.05}],
  "skills": [{"name": "Unity", "type": "TECHNICAL", "category": "Game", "proficiencyLevel": null, "yearsExperience": null, "confidence": 0.9, "primary": true, "evidence": "…"}],
  "experiences": [{"company": "PuzzleOrange", "title": "Personal project", "type": "PERSONAL_PROJECT", "startDate": "2024-06-01", "endDate": "2024-07-01", "current": false}],
  "educations": [{"school": "PTIT", "degree": null, "field": "IT", "startYear": 2022, "endYear": 2027}],
  "signals": {"experienceCount": 0, "projectCount": 4, "…": "…"},
  "review": {"overallScore": 7.5, "weaknesses": ["…"], "claimChecks": [{"…": "…"}]}
}
```

Gợi ý cho question service: độ khó theo `seniority` + `codeLevel`; chủ đề từ `topSkills`; claim `NOT_FOUND`/`PARTLY` là câu hỏi đào sâu tốt.

## 6. Hạ tầng phụ trợ

| Thành phần | Chi tiết |
|---|---|
| MinIO | bucket `MINIO_BUCKET` (tự tạo khi khởi động), key `{resumeId}/{uuid}.{pdf hoặc docx}`, timeout connect 10 s, read/write 30 s |
| Worker pool | `worker.pool-size` (10), queue 100, `CallerRunsPolicy`, prefix `resume-worker-` |
| Cache | `skills:list` (theo category/ALL), `skills:detail` (theo id), TTL 10 phút |
| Metric | `resume.parse.duration{outcome}`, `file.upload.count{fileType}` |
| Filter | `HeaderAuthFilter` (đọc X-User-Id/Role; thiếu `X-User-Id` ở endpoint cần xác thực → 401), `MdcLoggingFilter` |

## 7. Cấu trúc package

```
intellihireresume/
├── config      MinIO, Redis, Async (workerPool), AI (AiConfig)
├── controller  Resume, ResumeFile, ResumeParseJob, Contact, Experience, Education, ResumeSkill, SkillProfile, Review, CandidateProfile, Skill
├── dto         + dto.ai
├── entity      + enums
├── exception · filter · mapper · repository
└── service     + impl · ai (AiProvider, AiParsingService) · ai.impl (5 provider)
```

## 8. Cấu hình

| Biến | Ý nghĩa |
|---|---|
| `SERVER_PORT` (8082), `DB_HOST`, `DB_PORT`, `DATABASE_NAME`, … | Server & DB (không có default → bắt buộc `.env`) |
| `REDIS_HOST`, `REDIS_PORT` | Hàng đợi + cache |
| `MINIO_ENDPOINT`, `MINIO_ACCESS_KEY`, `MINIO_SECRET_KEY`, `MINIO_BUCKET` | Lưu file |
| `AI_PROVIDER` + `OPENAI_API_KEY`/`OPENAI_MODEL`, `CLAUDE_API_KEY`/`CLAUDE_MODEL`, `GEMINI_*`, `GROK_*`, `OPENROUTER_*` | AI |

## 9. Rủi ro & lưu ý khi triển khai

1. Phải kiểm quyền sở hữu resume theo `X-User-Id` ở mọi endpoint (resume, file, parse-job, mục con, review) để tránh lộ CV người khác; tra cứu theo id luôn kèm điều kiện `user_id`.
2. `HeaderAuthFilter` phải từ chối request thiếu `X-User-Id`, không gán giá trị mặc định; service chỉ nhận request từ gateway trong mạng nội bộ.
3. Mỗi provider AI trả JSON với định dạng khác nhau: cần test hợp đồng cho `parse()` và `complete()` của từng provider trước khi cho phép chọn qua `AI_PROVIDER`.
4. Pipeline parse (MinIO → worker → AI → DB) cần được kiểm thử end-to-end sớm vì FE phụ thuộc kết quả parse; job kẹt ở `RUNNING` khi instance dừng đột ngột cần cơ chế timeout để đưa về `FAILED`/`QUEUED`.
5. CV chứa dữ liệu cá nhân: không ghi `raw_text` hay nội dung CV vào log, và cần cân nhắc chính sách dữ liệu của provider AI bên ngoài.

## 10. JD và phân tích CV vs JD

[Interview](interview-service.md) hỗ trợ luyện theo CV và phân tích JD đã hoàn tất. Question dùng `practice-profile` để lấy ngữ cảnh sinh câu hỏi.

### Bảng (Flyway V13, V14)

| Bảng | Cột chính |
|---|---|
| `job_descriptions` | `user_id`, `title`, `company_name`, `source_type` TEXT/FILE, `raw_text` (≤ 30000 ký tự), `text_truncated`, `file_type`, `original_name`, `object_bucket`, `object_key` (MinIO `job-descriptions/{userId}/{uuid}.{ext}`), `status`, `requirements` jsonb, `error_message`, `parse_started_at` |
| `jd_analyses` | `user_id`, `job_description_id` FK, `resume_id` FK, `status`, `match_score` numeric(4,1) 0-100, `matched_skills`, `missing_skills`, `weak_skills`, `practice_plan` (jsonb), `summary`, `ai_model`, `error_message`, `started_at`, `finished_at` |

Không có UQ(`job_description_id`, `resume_id`): phân tích lại khi CV đổi tạo bản mới, danh sách lấy bản mới nhất.

| Enum | Giá trị |
|---|---|
| `JdStatus` | UPLOADED (chờ AI đọc) → PARSING → PARSED / FAILED; DELETED = xoá mềm |
| `JdAnalysisStatus` | QUEUED → RUNNING → COMPLETED / FAILED (thử lại = phân tích mới) |

### Luồng

- Text dán vào được chuẩn hoá như text trích từ file (`TextExtractor.normalize`); rỗng hoặc > 30000 ký tự → `JD_004`. File: trích text ngay khi upload (sai loại / > 5MB / không đọc được → `JD_003`, không có chữ → `JD_004`), dài quá thì cắt và `textTruncated = true`.
- Tạo, upload, sửa text, reparse → đẩy `PARSE_JD:{jdId}` vào cùng hàng đợi Redis `resume:parse:queue` sau commit. Sửa với text y hệt giữ kết quả cũ; sửa text khi đang PARSING → `JD_009`.
- `ParseJobScheduler.dispatch()` đọc mục hàng đợi theo `QueuedWorkType`: id trơn = job parse CV (định dạng cũ), `PARSE_JD:` → `JdParseWorker`, `ANALYZE_MATCH:` → `JdAnalysisWorker`. `JdQueueRecovery` (mỗi phút) đẩy lại mục bị mất (UPLOADED/QUEUED quá 2 phút) và đánh FAILED khi chạy quá 10 phút.
- Phân tích: JD phải PARSED (`JD_002`), CV phải của mình (`RES_001` 404) và có `raw_text` (`JD_005`). Worker gửi yêu cầu JD + text CV + kỹ năng đã đọc từ CV (nếu có) cho `AiJdMatcher`.
- Mọi lời gọi AI trả JSON; sai schema (JSON hỏng, không có kỹ năng/trách nhiệm, thiếu `matchScore`/`practicePlan`) → hỏi lại 1 lần rồi `JD_006`; lỗi provider (`AI_001`/`AI_002`) → FAILED với `error_message`.
- An toàn (`PromptSafety`): text JD/CV nằm trong khối `<job_description>`, `<jd_requirements>`, `<cv>` (bản sao thẻ trong dữ liệu bị xoá); system prompt yêu cầu bỏ qua mọi chỉ dẫn trong dữ liệu; email và số điện thoại bị thay bằng `[email]` / `[phone]` trước khi gửi.

### `requirements` (camelCase)

```json
{"roleTitle": "Backend Developer (Java)", "seniority": "MID",
 "mustHaveSkills": [{"name": "Java", "minYears": 2}, {"name": "Spring Boot", "minYears": null}],
 "niceToHaveSkills": [{"name": "Kafka", "minYears": null}],
 "responsibilities": ["Thiết kế REST API"], "domain": "fintech", "language": "vi"}
```

### Kết quả phân tích `GET /jd-analyses/{id}`

```json
{"id": "…", "jobDescriptionId": "…", "resumeId": "…", "status": "COMPLETED", "matchScore": 62.5,
 "matchedSkills": [{"skill": "Java", "evidence": "3 năm Java tại FPT"}],
 "missingSkills": [{"skill": "Kafka", "required": true}],
 "weakSkills": [{"skill": "SQL", "reason": "chỉ liệt kê"}],
 "practicePlan": [{"skill": "Kafka", "topic": "Consumer group", "priority": 1, "reason": "…",
                   "questionTypes": ["technical"], "difficulty": "MEDIUM"}],
 "summary": "…", "aiModel": "…", "errorMessage": null, "startedAt": "…", "finishedAt": "…"}
```

`practicePlan` tối đa 8 mục, sắp theo `priority` (1 = trước), `questionTypes` ⊂ technical/behavioral/coding, `difficulty` EASY/MEDIUM/HARD.

### `GET /jd-analyses/{id}/practice-profile`

`JD_008` khi analysis chưa COMPLETED. Không có dữ liệu liên hệ, không có text JD/CV.

```json
{"analysisId": "…", "jobDescriptionId": "…", "resumeId": "…", "jobTitle": "Backend Java", "companyName": "FPT",
 "requirements": {"…": "như trên"}, "matchScore": 62.5, "matchedSkills": [{"skill": "Java", "evidence": "…"}], "missingSkills": [], "weakSkills": [], "practicePlan": [],
 "summary": "…", "candidate": {"…": "như GET /resumes/{id}/profile, null khi CV chưa parse"}}
```

### Mã lỗi

| Mã | HTTP | Ý nghĩa |
|---|---|---|
| `JD_001` | 404 | Không tìm thấy JD (hoặc của người khác, hoặc đã xoá) |
| `JD_002` | 409 | JD chưa đọc xong |
| `JD_003` | 400 | File JD không hợp lệ (loại, > 5MB, không đọc được; cả lỗi multipart trên đường dẫn JD) |
| `JD_004` | 400 | Text JD rỗng hoặc > 30000 ký tự |
| `JD_005` | 400 | CV chưa có nội dung (`raw_text` rỗng) |
| `JD_006` | 502 | AI không đọc được JD / không phân tích được |
| `JD_007` | 404 | Không tìm thấy analysis (hoặc của người khác) |
| `JD_008` | 409 | Analysis chưa COMPLETED |
| `JD_009` | 409 | JD đang được đọc, chưa sửa text / đọc lại được |
