# Resume service: tiến độ và cách chạy

File này ghi lại resume-service đã làm tới đâu, để ai clone repo về đọc là chạy được và biết đang ở bước nào. Thiết kế đầy đủ nằm ở [docs/services/resume-service.md](../docs/services/resume-service.md). Quy ước chung nằm ở [README gốc](../README.md).

Cập nhật lần cuối: 2026-11-16.

## Trạng thái

| Giai đoạn | Nội dung | Trạng thái |
|---|---|---|
| 0 | Nền móng: lỗi, response chuẩn, entity gốc, filter | Xong |
| 1 | CRUD resume (bảng `resumes`) | Xong |
| 2 | Contact, experiences, educations, skills, danh mục skill | Xong (PR #13 đến #22) |
| 3 | Upload file (MinIO), trích text, parse job, hàng đợi Redis, worker, xử lý job treo | Xong (PR #23 đến #25) |
| 4 | AI provider, AI đọc CV, skill profile, đọc code GitHub, INTERN và `codeLevel`, AI review, `/profile` | Xong. Phần review và `/profile` nằm ở PR #33 (nhánh `feature/resume-ai-review`), chưa merge vào `develop` |

Test: 21 lớp test, 127 test, đều qua (`mvn test`, chạy ngày 2026-11-16). Đây là unit test (Mockito) cho service, parse, AI, GitHub và trích text. Chưa có `@WebMvcTest` cho controller và chưa có integration test (thư mục `src/test/.../controller` và `integration` còn trống).

Giai đoạn 4 chi tiết:

| Bước | Việc | PR | Trạng thái |
|---|---|---|---|
| 1 | AI đọc CV qua API kiểu OpenAI (`AiProvider`, `OpenRouterProvider`, `AiResumeParser`) | #26 | Xong |
| 2 | Bỏ ký tự NUL khỏi text CV, lấy đủ mọi skill | #27 | Xong |
| 3 | Skill profile: seniority, top skills, tóm tắt do AI viết | #28 | Xong |
| 4 | Đọc code của repo GitHub có link trong CV, gửi kèm cho AI | #29 | Xong |
| 5 | Dự án cá nhân không tính vào số năm kinh nghiệm (`ExperienceType`) | #30 | Xong |
| 6 | Mức `INTERN`, số tháng làm dự án (`practiceMonths`), AI chấm mức code (`codeLevel`) | #31 | Xong |
| 7 | AI review CV, đối chiếu từng claim với code GitHub (`claimChecks`), API `/profile` | #33 | Xong, đang chờ merge |

Hiện service khởi động được, Flyway chạy 12 migration (`V1` đến `V12`), Hibernate khớp entity với bảng. Upload CV thì service tự đẩy job đọc CV vào hàng đợi Redis, worker tải file từ MinIO, trích text, đọc repo GitHub có link trong CV, gọi AI rồi ghi contact, experiences, educations, skills và skill profile. Xem mục "Các API hiện có".

## Chạy local

Yêu cầu: JDK 21, Maven 3.9+, Docker Desktop, một API key AI (Gemini miễn phí hoặc OpenRouter).

1. Tạo `.env` ở thư mục gốc repo: copy từ `intelli-hire-resume/.env.example` rồi điền giá trị. Các biến resume-service cần:
   - DB: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`. Postgres trong `docker-compose.yml` dùng user `postgres`, mật khẩu `postgres`.
   - Redis: `REDIS_HOST`, `REDIS_PORT`.
   - MinIO: `MINIO_ENDPOINT`, `MINIO_ACCESS_KEY`, `MINIO_SECRET_KEY`, `MINIO_BUCKET`. `docker compose` đọc cùng hai biến key này để tạo tài khoản MinIO (thiếu thì là `minioadmin` / `minioadmin`), nên giá trị trong `.env` phải giống nhau cho cả hai. Bucket chưa có thì service tự tạo ở lần upload đầu.
   - AI: `AI_PROVIDER=openrouter`, `OPENROUTER_API_KEY`, `OPENROUTER_BASE_URL`, `OPENROUTER_MODEL`. Dùng Gemini thì để `OPENROUTER_BASE_URL=https://generativelanguage.googleapis.com/v1beta/openai` như trong `.env.example`. Thiếu key thì upload vẫn chạy nhưng job đọc CV báo lỗi `AI_001`.
   - GitHub (không bắt buộc): `GITHUB_READ_ENABLED`, `GITHUB_TOKEN`. Không có token thì GitHub cho 60 lượt gọi API mỗi giờ (mỗi repo tốn 2 lượt).
   - `JWT_SECRET` dài từ 32 ký tự (README gốc).
2. Copy `.env` vào thư mục `intelli-hire-resume` (spring-dotenv đọc `.env` ở thư mục đang chạy). File này nằm trong `.gitignore`, không commit.
3. Bật hạ tầng ở thư mục gốc repo:
   ```bash
   docker compose up -d postgres redis minio
   docker compose exec postgres psql -U postgres -d intellihire -c "CREATE SCHEMA IF NOT EXISTS resume;"
   ```
4. Chạy service:
   ```bash
   cd intelli-hire-resume
   EUREKA_ENABLED=false mvn spring-boot:run
   ```
   Trên PowerShell: `$env:EUREKA_ENABLED='false'; mvn spring-boot:run`. Biến `EUREKA_ENABLED=false` dùng khi chưa bật Eureka. Lần khởi động đầu, Flyway tự chạy hết các file `V1__...` đến `V12__...` để tạo bảng và nạp danh mục skill.

Kiểm tra nhanh:

```bash
curl http://localhost:8082/actuator/health                          # 200
curl -i http://localhost:8082/api/v1/resumes                        # 401, thiếu X-User-Id
curl -i http://localhost:8082/api/v1/resumes -H "X-User-Id: u1"     # 200, danh sách rỗng khi chưa có CV
curl http://localhost:8082/api/v1/skills/search?q=java              # 200, không cần X-User-Id
```

Thử cả luồng đọc CV (thay `<id>` bằng `id` trả về ở lệnh đầu):

```bash
curl -X POST http://localhost:8082/api/v1/resumes -H "X-User-Id: u1" -H "Content-Type: application/json" -d '{"title":"CV 1"}'
curl -X POST http://localhost:8082/api/v1/resumes/<id>/files -H "X-User-Id: u1" -F "file=@cv.pdf"
curl http://localhost:8082/api/v1/resumes/<id>/parse-job -H "X-User-Id: u1"      # chờ tới status SUCCEEDED
curl http://localhost:8082/api/v1/resumes/<id>/profile -H "X-User-Id: u1"
curl -X POST http://localhost:8082/api/v1/resumes/<id>/review/generate -H "X-User-Id: u1"   # mất 10-40 giây
```

Chạy test: `mvn test` trong `intelli-hire-resume` (không cần Docker).

Swagger: http://localhost:8082/swagger-ui.html

Xem bảng trong database: dùng DBeaver (hoặc `docker compose exec postgres psql -U postgres -d intellihire -c "\dt resume.*"`). Thông số kết nối: `localhost`, cổng `5432`, database `intellihire`, user `postgres`, mật khẩu `postgres`. MinIO console: http://localhost:9001.

## Các file đã có

Gốc: `src/main/java/org/aibles/intellihireresume/`. Migration nằm ở `src/main/resources/db/migration/`. Migration đã chạy rồi thì không sửa, thêm file `V13__...`.

### Giai đoạn 0: nền móng

| File | Vai trò |
|---|---|
| `exception/ErrorCode` | Enum mã lỗi, mỗi mã có thông báo và HTTP status |
| `exception/BaseException` | Exception nghiệp vụ, mang một `ErrorCode`. Dùng: `throw new BaseException(ErrorCode.RES_001)` |
| `exception/GlobalExceptionHandler` | `@RestControllerAdvice`, đổi mọi exception thành `ErrorResponse` |
| `dto/response/BaseResponse<T>` | Response thành công: `success`, `data`, `timestamp`. Tạo bằng `BaseResponse.ok(data)` |
| `dto/response/ErrorResponse` | Response lỗi: `success`, `code`, `message`, `path`, `errors`, `timestamp` |
| `dto/response/PageResponse<T>` | Phân trang: `content`, `page`, `size`, `totalElements`, `totalPages`. Tạo bằng `PageResponse.from(page)` |
| `entity/BaseEntity` | Lớp cha của entity: `id` (UUID dạng String), `createdAt`, `createdBy`, `updatedAt`, `updatedBy` |
| `config/JpaAuditingConfig` | Bật auditing. Người tạo lấy từ `X-User-Id`, không có thì là `system` |
| `config/OpenApiConfig` | Tiêu đề Swagger |
| `config/ClockConfig` | Bean `Clock`, để test cố định được ngày hôm nay khi tính số năm kinh nghiệm |
| `filter/MdcLoggingFilter` | Gắn `requestId` và `userId` vào log, trả header `X-Request-Id` |
| `filter/HeaderAuthFilter` | Thiếu `X-User-Id` thì trả 401. Bỏ qua `/api/v1/skills`, `/actuator`, `/swagger-ui`, `/v3/api-docs`, `/error` |

### Giai đoạn 1: CRUD resume

| File | Vai trò |
|---|---|
| `V1__create_resumes.sql` | Bảng `resumes`, ràng buộc `UNIQUE (user_id, title)`, chỉ mục `user_id` |
| `entity/enums/ResumeStatus` | `UPLOADED`, `PARSING`, `COMPLETED`, `FAILED`, `DELETED` |
| `entity/Resume` | Bảng `resumes`: `userId`, `title`, `status`, `active`, `rawText` (text trích từ file CV) |
| `repository/ResumeRepository` | `findByIdAndUserIdAndActiveTrue`, `findByUserIdAndActiveTrue`, `existsByUserIdAndTitle` |
| `dto/request/CreateResumeRequest`, `UpdateResumeRequest` | Body đầu vào, chỉ có `title`, kèm `@NotBlank` và `@Size(max = 255)` |
| `dto/response/ResumeResponse` | `id`, `title`, `status`, `active`, `createdAt`, `updatedAt`. Không có `rawText` và `userId` |
| `mapper/ResumeMapper` | MapStruct: `toResponse(Resume)`, `toEntity(CreateResumeRequest)` |
| `service/ResumeService`, `service/impl/ResumeServiceImpl` | `create` kiểm tra trùng tiêu đề (`RES_002`), `update` chỉ kiểm tra khi tiêu đề đổi, `delete` là xóa mềm (`active = false`) |
| `controller/ResumeController` | 5 endpoint dưới `/api/v1/resumes` |

### Giai đoạn 2: contact, experiences, educations, skills

Các bảng con của `resumes` dùng khóa ngoại là cột `resume_id` thường, không dùng quan hệ JPA. Mỗi service đều kiểm tra resume thuộc về user trước (`RES_001`).

| File | Vai trò |
|---|---|
| `V2__create_resume_contacts.sql`, `entity/ResumeContact` | Một contact cho mỗi resume: `fullName`, `email`, `phone`, `location`, `linkedinUrl` |
| `V3__create_resume_experiences.sql`, `V10__add_experience_type.sql`, `entity/ResumeExperience` | `company`, `title`, `startDate`, `endDate`, `current`, `type` |
| `entity/enums/ExperienceType` | `WORK`, `INTERNSHIP` tính vào số năm kinh nghiệm. `PERSONAL_PROJECT` thì không |
| `V4__create_resume_educations.sql`, `entity/ResumeEducation` | `school`, `degree`, `field`, `startYear`, `endYear` (năm từ 1950 đến 2100) |
| `V5__create_skills.sql`, `V6__seed_skills.sql` | Bảng danh mục `skills` (có `aliases`) và bảng `resume_skills`. `V6` nạp sẵn danh mục skill |
| `entity/Skill`, `entity/ResumeSkill` | `ResumeSkill`: `proficiencyLevel`, `yearsExperience`, `confidenceScore`, `primary`, `evidenceText` |
| `entity/enums/SkillType`, `ProficiencyLevel` | `TECHNICAL` (trọng số 3), `TOOL` (2), `SOFT` (1). `BEGINNER` đến `EXPERT` |
| `service/catalog/SkillCatalogService` | `findOrCreate(name, type)`: tìm skill không phân biệt hoa thường, chưa có thì thêm vào danh mục. Dùng cho cả API thêm skill tay và AI |
| `service/impl/ContactServiceImpl` | `get` (chưa có thì `CON_001`), `upsert` |
| `service/impl/ExperienceServiceImpl` | CRUD. Đang làm (`current`) thì không có ngày kết thúc, ngày kết thúc không trước ngày bắt đầu (`EXP_002`) |
| `service/impl/EducationServiceImpl` | CRUD. Năm kết thúc không trước năm bắt đầu (`EDU_002`) |
| `service/impl/ResumeSkillServiceImpl` | CRUD. Nhận `skillId` hoặc `skillName` (thiếu cả hai thì `SKL_003`). Trùng skill trong một resume thì `SKL_002` |
| `service/impl/SkillServiceImpl` | Đọc danh mục: liệt kê theo `category`, tìm theo từ khóa, xem một skill |
| `controller/ContactController`, `ExperienceController`, `EducationController`, `ResumeSkillController`, `SkillController` | API ở mục "Các API hiện có". Mỗi phần có DTO request/response và mapper MapStruct riêng (`ContactMapper`, `ExperienceMapper`, ...) |

### Giai đoạn 3: file, trích text, parse job, hàng đợi

| File | Vai trò |
|---|---|
| `V7__create_resume_files.sql`, `entity/ResumeFile` | Một file cho mỗi resume: `originalName`, `fileType`, `fileSizeBytes`, `objectBucket`, `objectKey`, `objectEtag` |
| `entity/enums/FileType` | `PDF`, `DOCX`, nhận ra từ đuôi file |
| `config/MinioConfig`, `MinioProperties` | Tạo `MinioClient` từ `application.minio.*` |
| `service/storage/ObjectStorageService` | `put`, `get`, `delete` trên MinIO. Bucket chưa có thì tạo. Lỗi MinIO thì `FILE_005` |
| `service/impl/ResumeFileServiceImpl` | Upload: kiểm tra loại file (`FILE_002`), cỡ tối đa 5MB (`FILE_003`), mỗi resume một file (`FILE_004`). Key là `resumeId/UUID.đuôi`. Lưu DB lỗi thì xóa file trên MinIO. Upload xong tự xếp job `PARSE` |
| `service/extract/TextExtractor` | PDFBox cho PDF, Apache POI cho DOCX. Lấy thêm URL gắn trên chữ trong PDF, bỏ ký tự điều khiển (NUL làm Postgres từ chối). File hỏng hoặc có mật khẩu thì `FILE_006` |
| `V8__create_resume_parse_jobs.sql`, `entity/ResumeParseJob` | Một job cho mỗi resume: `status`, `jobType`, `progress`, `errorMessage`, `retryCount`, `startedAt`, `finishedAt` |
| `entity/enums/JobStatus`, `JobType` | `QUEUED -> RUNNING -> SUCCEEDED | FAILED`, `QUEUED -> CANCELED`. `PARSE` (sau upload), `REPARSE` (người dùng yêu cầu đọc lại) |
| `service/impl/ParseJobServiceImpl` | Tạo lại job cho resume (đang `QUEUED` hoặc `RUNNING` thì `JOB_003`), xem job, hủy job (chỉ khi `QUEUED`, không thì `JOB_002`). Job của resume người khác trả `JOB_001` |
| `service/parse/ParseQueue` | List Redis `resume:parse:queue`, chỉ chứa id job. Trạng thái job nằm trong Postgres |
| `service/parse/ParseJobQueuedEvent`, `ParseJobQueuedListener` | Đẩy id vào Redis sau khi transaction commit, để worker không lấy được id trước khi dòng job hiện ra |
| `service/parse/ParseJobScheduler` | `dispatch()` mỗi 5 giây lấy id từ Redis giao cho worker. `recover()` mỗi phút: job `QUEUED` quá 2 phút thì đẩy lại, job `RUNNING` quá 10 phút thì đánh `FAILED` |
| `config/AsyncConfig` | Thread pool cho worker (`WORKER_POOL_SIZE`, mặc định 10) |
| `service/parse/ParseWorker` | Một job: nhận job, tải file, trích text, lưu text, đọc repo GitHub, gọi AI, ghi kết quả. Lỗi nào cũng đánh job `FAILED` kèm lý do |
| `service/parse/ParseJobStateService` | Mọi lần đổi trạng thái job và resume, mỗi lần một transaction ngắn. `claim` dùng câu `UPDATE` có điều kiện nên chỉ một worker lấy được job |

### Giai đoạn 4: AI, skill profile, GitHub, review, profile

| File | Vai trò |
|---|---|
| `config/AiConfig`, `AiProperties` | Đọc `application.ai.*` (provider, key, model, base URL, timeout, số lần thử lại) |
| `service/ai/AiProvider`, `service/ai/impl/OpenRouterProvider` | Một lần gọi chat, bắt AI trả về một object JSON. Gọi được mọi API kiểu OpenAI (OpenRouter, Gemini). 401/403 không thử lại, 429 chờ `Retry-After`, 5xx và timeout chờ 2, 4, 8 giây |
| `service/ai/AiResumeParser`, `dto/ai/ParsedResume` | Gửi text CV (tối đa 20.000 ký tự) và code GitHub cho AI, đọc lại thành contact, experiences, educations, skills, summary, `codeLevel`. Không gửi danh mục skill vì gửi thì AI trả về ít skill hơn |
| `service/parse/ParsedResumeWriter` | Xóa rồi ghi lại contact, experiences, educations, skills theo kết quả AI. Coi kết quả AI là dữ liệu không tin cậy: cắt độ dài theo cột, bỏ mục thiếu tên, tối đa 5 skill chính. Xong thì dựng lại skill profile trong cùng transaction |
| `V9__create_resume_skill_profiles.sql`, `V11__add_intern_practice_code_level.sql`, `entity/ResumeSkillProfile` | Một profile cho mỗi resume: `seniority`, `yearsEstimated`, `practiceMonths`, `codeLevel`, `codeLevelReason`, `summary`, `topSkills`, `signals` (JSONB) |
| `entity/enums/SeniorityLevel`, `CodeLevel` | `INTERN` khi chưa có việc làm thật, còn lại theo số năm: `JUNIOR`, `MID` (2), `SENIOR` (5), `LEAD` (8), `PRINCIPAL` (12). `BEGINNER`, `INTERMEDIATE`, `ADVANCED` |
| `service/profile/SkillProfileCalculator` | Tính thuần, không DB, không AI: số năm làm việc (chỉ `WORK` và `INTERNSHIP`, thời gian trùng nhau tính một lần), số tháng làm dự án, seniority, 10 top skill (điểm = trọng số loại x độ tin cậy x 1,5 nếu là skill chính), `signals` |
| `service/impl/SkillProfileServiceImpl` | `get` (chưa có thì `PRF_001`), `generate` (tính lại), `update` (người dùng sửa `seniority`, `summary`), `rebuild` (gọi từ `ParsedResumeWriter`) |
| `config/GithubConfig`, `GithubProperties`, `dto/github/RepoSnapshot` | Cấu hình `application.github.*`: tối đa 5 repo, 40.000 ký tự mỗi repo, 25.000 ký tự mỗi file |
| `service/github/GithubLinkExtractor` | Tìm link `github.com/<owner>/<repo>` trong text CV. Chỉ nhận `github.com` để server không gọi địa chỉ người dùng tự gõ (chống SSRF) |
| `service/github/GithubRepoReader` | Đọc repo công khai: 2 lần gọi API mỗi repo, file tải từ `raw.githubusercontent.com`. Ưu tiên file manifest, bỏ thư mục sinh tự động. Chỉ lấy nguyên file, không cắt nửa file. Không bao giờ ném lỗi: repo riêng tư, không có hoặc hết lượt thì bỏ qua |
| `service/github/GithubPromptBlock` | Dựng khối "GitHub code" gắn sau text CV trong prompt (dùng cho cả parse và review) |
| `V12__create_resume_reviews.sql`, `entity/ResumeReview` | Một review cho mỗi resume: `overallScore` (0-10), `sections`, `strengths`, `weaknesses`, `priorityActions`, `claimChecks` (JSONB) |
| `entity/enums/ClaimVerdict` | Kết quả đối chiếu một claim với code: `CONFIRMED`, `PARTLY`, `NOT_FOUND` |
| `service/ai/AiResumeReviewer` | Nhờ AI chấm CV và đối chiếu từng claim dự án với code GitHub. Tối đa 5 mục mỗi danh sách, 30 claim. AI lỗi hoặc trả thiếu thì `REVIEW_003` |
| `service/impl/ResumeReviewServiceImpl` | `generate` chạy đồng bộ, không giữ transaction trong lúc gọi GitHub và AI (10-40 giây), chỉ ghi DB ở bước cuối. Chưa có text CV thì `REVIEW_002` |
| `service/impl/CandidateProfileServiceImpl`, `dto/response/CandidateProfileResponse` | Gộp skill profile, skills, experiences, educations và tóm tắt review thành một response cho các service khác. Chưa có skill profile thì `PRF_001` |
| `controller/SkillProfileController`, `ResumeReviewController`, `CandidateProfileController` | API ở mục "Các API hiện có" |

Mọi hàm tìm resume đều kèm `userId`. Đây là quy tắc bảo mật: CV của người khác phải trả 404, không trả 403, để không lộ việc nó có tồn tại.

### Các API hiện có

Tất cả cần header `X-User-Id`, thiếu thì 401, trừ `/api/v1/skills`. Resume không có, đã xóa hoặc của người khác thì 404 (`RES_001`).

Resume:

| Method | Đường dẫn | Mã trả về | Ghi chú |
|---|---|---|---|
| `POST` | `/api/v1/resumes` | 201 | Body `{"title": "..."}`. Trùng tiêu đề của cùng user thì 409 (`RES_002`). Tiêu đề rỗng thì 400 (`COM_001`) |
| `GET` | `/api/v1/resumes` | 200 | Chỉ CV của user trong `X-User-Id` và chưa xóa |
| `GET` | `/api/v1/resumes/{id}` | 200 | |
| `PUT` | `/api/v1/resumes/{id}` | 200 | Body `{"title": "..."}` |
| `DELETE` | `/api/v1/resumes/{id}` | 200 | Xóa mềm: `is_active = false`, dòng vẫn còn trong DB |

Các phần con của resume:

| Method | Đường dẫn | Mã trả về | Ghi chú |
|---|---|---|---|
| `GET` | `/api/v1/resumes/{resumeId}/contact` | 200 | Chưa có thì 404 (`CON_001`) |
| `PUT` | `/api/v1/resumes/{resumeId}/contact` | 200 | Tạo hoặc sửa |
| `GET`, `POST` | `/api/v1/resumes/{resumeId}/experiences` | 200, 201 | Ngày sai thì 400 (`EXP_002`) |
| `PUT`, `DELETE` | `/api/v1/resumes/{resumeId}/experiences/{id}` | 200 | Không có thì 404 (`EXP_001`) |
| `GET`, `POST` | `/api/v1/resumes/{resumeId}/educations` | 200, 201 | Năm sai thì 400 (`EDU_002`) |
| `PUT`, `DELETE` | `/api/v1/resumes/{resumeId}/educations/{id}` | 200 | Không có thì 404 (`EDU_001`) |
| `GET`, `POST` | `/api/v1/resumes/{resumeId}/skills` | 200, 201 | Body có `skillId` hoặc `skillName`. Trùng thì 409 (`SKL_002`) |
| `PUT`, `DELETE` | `/api/v1/resumes/{resumeId}/skills/{id}` | 200 | Không có thì 404 (`RSK_001`) |

Danh mục skill (không cần `X-User-Id`):

| Method | Đường dẫn | Mã trả về | Ghi chú |
|---|---|---|---|
| `GET` | `/api/v1/skills?category=...` | 200 | `category` không bắt buộc |
| `GET` | `/api/v1/skills/search?q=...` | 200 | Tìm theo từ khóa |
| `GET` | `/api/v1/skills/{id}` | 200 | Không có thì 404 (`SKL_001`) |

File và parse job:

| Method | Đường dẫn | Mã trả về | Ghi chú |
|---|---|---|---|
| `POST` | `/api/v1/resumes/{resumeId}/files` | 201 | `multipart/form-data`, field `file`. PDF hoặc DOCX, tối đa 5MB. Tự xếp job đọc CV |
| `GET` | `/api/v1/resumes/{resumeId}/files` | 200 | Thông tin file. Chưa có thì 404 (`FILE_001`) |
| `GET` | `/api/v1/resumes/{resumeId}/files/download` | 200 | Trả file gốc dạng tải về |
| `DELETE` | `/api/v1/resumes/{resumeId}/files` | 200 | Xóa cả dòng DB và file trên MinIO |
| `POST` | `/api/v1/parse-jobs` | 201 | Body `{"resumeId": "...", "jobType": "REPARSE"}`. Chưa có file thì 404 (`FILE_001`), job đang chạy thì 409 (`JOB_003`) |
| `GET` | `/api/v1/parse-jobs/{id}` | 200 | Theo dõi `status`, `progress` (0, 40, 60, 70, 100), `errorMessage` |
| `PUT` | `/api/v1/parse-jobs/{id}/cancel` | 200 | Chỉ hủy được job `QUEUED`, không thì 409 (`JOB_002`) |
| `GET` | `/api/v1/resumes/{resumeId}/parse-job` | 200 | Job của resume. Chưa có thì 404 (`JOB_001`) |

Skill profile, review, profile:

| Method | Đường dẫn | Mã trả về | Ghi chú |
|---|---|---|---|
| `GET` | `/api/v1/resumes/{resumeId}/skill-profile` | 200 | Chưa có thì 404 (`PRF_001`) |
| `POST` | `/api/v1/resumes/{resumeId}/skill-profile/generate` | 200 | Tính lại từ experiences và skills hiện có |
| `PUT` | `/api/v1/resumes/{resumeId}/skill-profile` | 200 | Body `seniority` và/hoặc `summary`. Trường `null` giữ nguyên |
| `GET` | `/api/v1/resumes/{resumeId}/review` | 200 | Chưa có thì 404 (`REVIEW_001`) |
| `POST` | `/api/v1/resumes/{resumeId}/review/generate` | 200 | Chạy đồng bộ 10-40 giây. Chưa có text CV thì 400 (`REVIEW_002`), AI lỗi thì 502 (`REVIEW_003`) |
| `GET` | `/api/v1/resumes/{resumeId}/profile` | 200 | Hồ sơ ứng viên gộp, có tóm tắt review nếu đã review. Chưa có skill profile thì 404 (`PRF_001`) |

### Đường đi của một request

1. `MdcLoggingFilter` gắn `requestId` và `userId` vào log.
2. `HeaderAuthFilter` kiểm tra `X-User-Id`. Thiếu thì dừng ở đây với 401.
3. Controller gọi service, service gọi repository. Lỗi nghiệp vụ thì `throw new BaseException(...)`.
4. `GlobalExceptionHandler` bắt exception và trả JSON lỗi.

`HeaderAuthFilter` chạy trước controller nên `GlobalExceptionHandler` không bắt được lỗi của nó. Vì vậy filter tự ghi JSON 401.

### Đường đi của một lần đọc CV

1. `POST /files` lưu file lên MinIO, ghi `resume_files`, đặt job về `QUEUED`. Sau khi commit, `ParseJobQueuedListener` đẩy id job vào Redis.
2. `ParseJobScheduler.dispatch()` lấy id, gọi `ParseWorker.process()` trên thread pool.
3. Worker `claim` job (`RUNNING`, resume `PARSING`), tải file, trích text, lưu text vào `resumes.raw_text`, đọc repo GitHub, gọi AI.
4. `ParsedResumeWriter` ghi lại các phần con và skill profile. Job `SUCCEEDED`, resume `COMPLETED`. Lỗi thì job `FAILED`, resume `FAILED`, lý do nằm ở `errorMessage`.
5. Redis mất id hoặc service tắt giữa chừng thì `ParseJobScheduler.recover()` sửa lại (mục "Giai đoạn 3").

### Mã lỗi hiện có

| Mã | HTTP | Ý nghĩa |
|---|---|---|
| `COM_001` | 400 | Dữ liệu gửi lên không hợp lệ |
| `COM_002` | 401 | Thiếu hoặc sai `X-User-Id` |
| `COM_003` | 404 | Không tìm thấy đường dẫn |
| `COM_500` | 500 | Lỗi hệ thống |
| `RES_001` | 404 | Không tìm thấy resume |
| `RES_002` | 409 | Tiêu đề resume đã tồn tại |
| `CON_001` | 404 | Không có contact |
| `EXP_001`, `EXP_002` | 404, 400 | Không có experience, ngày không hợp lệ |
| `EDU_001`, `EDU_002` | 404, 400 | Không có education, năm không hợp lệ |
| `SKL_001` đến `SKL_003` | 404, 409, 400 | Không có skill, skill đã có trong resume, thiếu cả `skillId` lẫn `skillName` |
| `RSK_001` | 404 | Không có skill này trong resume |
| `PRF_001` | 404 | Chưa có skill profile |
| `FILE_001` đến `FILE_004` | 404, 400, 400, 409 | Không có file, sai loại file, quá 5MB, resume đã có file |
| `FILE_005`, `FILE_006` | 502, 422 | MinIO lỗi, không đọc được text từ file |
| `AI_001` đến `AI_003` | 503, 502, 502 | Thiếu API key, gọi AI lỗi, không đọc được câu trả lời của AI |
| `JOB_001` đến `JOB_003` | 404, 409, 409 | Không có job, không hủy được, job đang chạy |
| `REVIEW_001` đến `REVIEW_003` | 404, 400, 502 | Không có review, resume chưa có text CV, AI lỗi |

`JOB_002`, `JOB_003`, `REVIEW_002`, `REVIEW_003` lấy đúng từ tài liệu thiết kế. Các mã còn lại do người code đặt, chưa có trong tài liệu. Đối chiếu lại khi tài liệu cập nhật.

## Khác biệt giữa tài liệu thiết kế và base code

Tài liệu `docs/services/resume-service.md` viết lúc trước, base code đã nâng cấp. Khi lệch nhau, lấy base code làm chuẩn.

| Mục | Tài liệu | Base code |
|---|---|---|
| Spring Boot / Java | 3.2.1 / 17 | 3.4.2 / 21 |
| Tên biến DB | `DATABASE_NAME` | `DB_NAME` |
| AI mặc định | `openai`, có 5 provider | `openrouter`, cấu hình chỉ có OpenRouter (gọi được mọi API kiểu OpenAI, kể cả Gemini) |

## Lưu ý kỹ thuật

- Cột thời gian trong SQL là `TIMESTAMP WITH TIME ZONE`, vì entity dùng kiểu `Instant` và Hibernate 6 ánh xạ `Instant` sang kiểu này. Dùng `TIMESTAMP` thường thì `ddl-auto: validate` báo lệch kiểu.
- Cột JSONB (`top_skills`, `signals`, các cột của review) dùng `@JdbcTypeCode(SqlTypes.JSON)` trên entity.
- Entity theo quy ước chung: `@Getter @Setter @SuperBuilder @NoArgsConstructor`. Trường có giá trị mặc định cần `@Builder.Default`.
- Enum lưu dạng chữ bằng `@Enumerated(EnumType.STRING)`.
- `@Transactional` không áp dụng khi một class gọi hàm của chính nó. Vì vậy các bước đổi trạng thái job nằm riêng ở `ParseJobStateService`.
- File `.java` phải nằm đúng thư mục theo `package`. Maven vẫn biên dịch được khi sai, nhưng VS Code báo đỏ.

## Vấn đề đã biết

- **Eureka:** chưa bật khi chạy riêng lẻ, nên tắt bằng `EUREKA_ENABLED=false`.
- **`updatedAt` trong response của `PUT /api/v1/resumes/{id}`:** trả giá trị cũ (bằng `createdAt`) dù DB đã cập nhật đúng. Nguyên nhân: `save()` trả về trước khi Hibernate ghi xuống DB. Cách sửa: dùng `saveAndFlush` trong `ResumeServiceImpl.update`. Chưa sửa.
- **CV dạng ảnh scan:** PDF không có lớp text thì job `FAILED` với lý do "No text found in the file". Chưa có OCR.
- **Review chạy đồng bộ:** `POST /review/generate` giữ request 10-40 giây. Chưa đưa vào hàng đợi như parse job.

## Bước tiếp theo

Chạy `mvn clean compile` sau mỗi bước để chắc chắn không lỗi (`compile` không có `clean` có thể bỏ qua lỗi):

1. Merge PR #33 (AI review và `/profile`) vào `develop`.
2. Viết `@WebMvcTest` cho các controller và integration test theo mục "Cấu trúc test" trong README.
3. Sửa `updatedAt` của `PUT` (mục "Vấn đề đã biết") kèm một test cho nó.
