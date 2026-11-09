# Resume service: tiến độ và cách chạy

File này ghi lại resume-service đã làm tới đâu, để ai clone repo về đọc là chạy được và biết đang ở bước nào. Thiết kế đầy đủ nằm ở [docs/services/resume-service.md](../docs/services/resume-service.md). Quy ước chung nằm ở [README gốc](../README.md).

Cập nhật lần cuối: 2026-11-10.

## Trạng thái

| Giai đoạn | Nội dung | Trạng thái |
|---|---|---|
| 0 | Nền móng: lỗi, response chuẩn, entity gốc, filter | Xong |
| 1 | CRUD resume (bảng `resumes`) | Xong (6 trên 6 bước), chưa có test tự động |
| 2 | Contact, experiences, educations, skills | Đang làm: contact xong (`GET/PUT /api/v1/resumes/{resumeId}/contact`) |
| 3 | Upload file (MinIO), parse job, hàng đợi Redis, worker | Chưa làm |
| 4 | AI provider, skill profile, review, `/profile` | Chưa làm |

Giai đoạn 1 chi tiết:

| Bước | Việc | Trạng thái |
|---|---|---|
| 1 | `V1__create_resumes.sql` | Xong |
| 2 | `ResumeStatus`, `Resume` | Xong |
| 3 | `ResumeRepository` | Xong |
| 4 | DTO request/response, `ResumeMapper` | Xong |
| 5 | `ResumeService`, `ResumeServiceImpl` | Xong |
| 6 | `ResumeController` | Xong |

Hiện service khởi động được, Flyway tạo bảng `resumes`, Hibernate khớp entity với bảng, `/actuator/health` trả `UP`, Swagger mở được. Đã có 5 API CRUD cho `/api/v1/resumes` (xem mục "Các API hiện có").

## Chạy local

Yêu cầu: JDK 21, Maven 3.9+, Docker Desktop.

1. Tạo `.env` ở thư mục gốc repo theo mục "Biến môi trường" trong README gốc. `JWT_SECRET` phải dài từ 32 ký tự.
2. Copy `.env` vào thư mục `intelli-hire-resume` (spring-dotenv đọc `.env` ở thư mục đang chạy). File này nằm trong `.gitignore`, không commit.
3. Bật hạ tầng ở thư mục gốc repo:
   ```bash
   docker compose up -d postgres redis
   docker compose exec postgres psql -U postgres -d intellihire -c "CREATE SCHEMA IF NOT EXISTS resume;"
   ```
4. Chạy service:
   ```bash
   cd intelli-hire-resume
   EUREKA_ENABLED=false mvn spring-boot:run
   ```
   Trên PowerShell: `$env:EUREKA_ENABLED='false'; mvn spring-boot:run`. Biến `EUREKA_ENABLED=false` dùng khi chưa bật Eureka. Lần khởi động đầu, Flyway tự chạy `V1__create_resumes.sql` để tạo bảng.

Kiểm tra nhanh:

```bash
curl http://localhost:8082/actuator/health                          # 200
curl -i http://localhost:8082/api/v1/resumes                        # 401, thiếu X-User-Id
curl -i http://localhost:8082/api/v1/resumes -H "X-User-Id: u1"     # 200, danh sách rỗng khi chưa có CV
```

Swagger: http://localhost:8082/swagger-ui.html

Xem bảng trong database: dùng DBeaver (hoặc `docker compose exec postgres psql -U postgres -d intellihire -c "\d resume.resumes"`). Thông số kết nối: `localhost`, cổng `5432`, database `intellihire`, user `postgres`, mật khẩu `postgres`.

## Các file đã có

Gốc: `src/main/java/org/aibles/intellihireresume/`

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
| `filter/MdcLoggingFilter` | Gắn `requestId` và `userId` vào log, trả header `X-Request-Id` |
| `filter/HeaderAuthFilter` | Thiếu `X-User-Id` thì trả 401. Bỏ qua `/api/v1/skills`, `/actuator`, `/swagger-ui`, `/v3/api-docs`, `/error` |

### Giai đoạn 1: CRUD resume (đã làm)

| File | Vai trò |
|---|---|
| `src/main/resources/db/migration/V1__create_resumes.sql` | Tạo bảng `resumes`, ràng buộc `UNIQUE (user_id, title)`, chỉ mục `user_id`. Đã chạy rồi thì không sửa, thêm file `V2__...` |
| `entity/enums/ResumeStatus` | `UPLOADED`, `PARSING`, `COMPLETED`, `FAILED`, `DELETED` |
| `entity/Resume` | Entity ứng với bảng `resumes`: `userId`, `title`, `status`, `active`, `rawText` |
| `repository/ResumeRepository` | `findByIdAndUserIdAndActiveTrue`, `findByUserIdAndActiveTrue`, `existsByUserIdAndTitle` |

| `dto/request/CreateResumeRequest`, `UpdateResumeRequest` | Body đầu vào, chỉ có `title`, kèm `@NotBlank` và `@Size(max = 255)` |
| `dto/response/ResumeResponse` | Dữ liệu trả ra: `id`, `title`, `status`, `active`, `createdAt`, `updatedAt`. Không có `rawText` và `userId` |
| `mapper/ResumeMapper` | MapStruct: `toResponse(Resume)`, `toEntity(CreateResumeRequest)`. `toEntity` bỏ qua `id`, `userId`, `status`, `active`, `rawText` và các cột audit để service tự gán |
| `service/ResumeService` | Interface: `create`, `list`, `get`, `update`, `delete`, mọi hàm nhận `userId` làm tham số đầu |
| `controller/ResumeController` | 5 endpoint dưới `/api/v1/resumes`, đọc `X-User-Id` từ header, trả `BaseResponse`. Chỉ gọi `ResumeService`, không gọi repository |
| `service/impl/ResumeServiceImpl` | `create` kiểm tra trùng tiêu đề (`RES_002`). `update` chỉ kiểm tra trùng khi tiêu đề đổi. `delete` là xóa mềm (`active = false`). Không tìm thấy hoặc không thuộc về user thì ném `RES_001` |

Mọi hàm tìm resume đều kèm `userId`. Đây là quy tắc bảo mật: CV của người khác phải trả 404, không trả 403, để không lộ việc nó có tồn tại.

### Các API hiện có

| Method | Đường dẫn | Mã trả về | Ghi chú |
|---|---|---|---|
| `POST` | `/api/v1/resumes` | 201 | Body `{"title": "..."}`. Trùng tiêu đề của cùng user thì 409 (`RES_002`). Tiêu đề rỗng thì 400 (`COM_001`) |
| `GET` | `/api/v1/resumes` | 200 | Chỉ CV của user trong `X-User-Id` và chưa xóa |
| `GET` | `/api/v1/resumes/{id}` | 200 | CV của người khác hoặc đã xóa thì 404 (`RES_001`) |
| `PUT` | `/api/v1/resumes/{id}` | 200 | Body `{"title": "..."}` |
| `DELETE` | `/api/v1/resumes/{id}` | 200 | Xóa mềm: `is_active = false`, dòng vẫn còn trong DB |

Tất cả cần header `X-User-Id`, thiếu thì 401. Đã chạy thử 12 tình huống trên service thật với Postgres (tạo, liệt kê, trùng tiêu đề, tiêu đề rỗng, thiếu header, xem CV của người khác, sửa, xóa, xem sau khi xóa) và đều ra đúng mã.

### Đường đi của một request

1. `MdcLoggingFilter` gắn `requestId` và `userId` vào log.
2. `HeaderAuthFilter` kiểm tra `X-User-Id`. Thiếu thì dừng ở đây với 401.
3. Controller gọi service, service gọi repository. Lỗi nghiệp vụ thì `throw new BaseException(...)`.
4. `GlobalExceptionHandler` bắt exception và trả JSON lỗi.

`HeaderAuthFilter` chạy trước controller nên `GlobalExceptionHandler` không bắt được lỗi của nó. Vì vậy filter tự ghi JSON 401.

### Mã lỗi hiện có

| Mã | HTTP | Ý nghĩa |
|---|---|---|
| `COM_001` | 400 | Dữ liệu gửi lên không hợp lệ |
| `COM_002` | 401 | Thiếu hoặc sai `X-User-Id` |
| `COM_003` | 404 | Không tìm thấy đường dẫn |
| `COM_500` | 500 | Lỗi hệ thống |
| `RES_001` | 404 | Không tìm thấy resume |
| `RES_002` | 409 | Tiêu đề resume đã tồn tại |
| `FILE_001` đến `FILE_004` | 404, 400, 400, 409 | Không có file, sai loại file, quá 5MB, resume đã có file |
| `JOB_001` đến `JOB_003` | 404, 409, 409 | Không có job, không hủy được, job đang chạy |
| `REVIEW_001` đến `REVIEW_003` | 404, 400, 502 | Không có review, resume chưa có file, AI lỗi |

`JOB_002`, `JOB_003`, `REVIEW_002`, `REVIEW_003` lấy đúng từ tài liệu thiết kế. Các mã còn lại do người code đặt, chưa có trong tài liệu. Đối chiếu lại khi tài liệu cập nhật.

## Khác biệt giữa tài liệu thiết kế và base code

Tài liệu `docs/services/resume-service.md` viết lúc trước, base code đã nâng cấp. Khi lệch nhau, lấy base code làm chuẩn.

| Mục | Tài liệu | Base code |
|---|---|---|
| Spring Boot / Java | 3.2.1 / 17 | 3.4.2 / 21 |
| Tên biến DB | `DATABASE_NAME` | `DB_NAME` |
| AI mặc định | `openai`, có 5 provider | `openrouter`, cấu hình chỉ có OpenRouter |

## Lưu ý kỹ thuật

- Cột thời gian trong SQL là `TIMESTAMP WITH TIME ZONE`, vì entity dùng kiểu `Instant` và Hibernate 6 ánh xạ `Instant` sang kiểu này. Dùng `TIMESTAMP` thường thì `ddl-auto: validate` báo lệch kiểu.
- Entity theo quy ước chung: `@Getter @Setter @SuperBuilder @NoArgsConstructor`. Trường có giá trị mặc định cần `@Builder.Default`.
- Enum lưu dạng chữ bằng `@Enumerated(EnumType.STRING)`.
- File `.java` phải nằm đúng thư mục theo `package`. Maven vẫn biên dịch được khi sai, nhưng VS Code báo đỏ.

## Vấn đề đã biết

- **MinIO:** `docker compose up -d minio` lỗi `pull access denied for minio/minio`, và `quay.io/minio/minio` trả 401 khi thử. Giai đoạn 0 và 1 chưa cần MinIO. Tới giai đoạn 3 (upload file) phải xử lý. `docker-compose.yml` là file dùng chung, cần báo người phụ trách nó.
- **Eureka:** chưa bật khi chạy riêng lẻ, nên tắt bằng `EUREKA_ENABLED=false`.

- **`updatedAt` trong response của `PUT`:** trả giá trị cũ (bằng `createdAt`) dù DB đã cập nhật đúng. Nguyên nhân: `save()` trả về trước khi Hibernate ghi xuống DB. Cách sửa: dùng `saveAndFlush` trong `ResumeServiceImpl.update`. Chưa sửa.

## Bước tiếp theo

Chạy `mvn clean compile` sau mỗi bước để chắc chắn không lỗi (`compile` không có `clean` có thể bỏ qua lỗi):

1. Viết `ResumeServiceImplTest` (Mockito) và `ResumeControllerTest` (`@WebMvcTest`) theo mục "Cấu trúc test" trong README. Mục tiêu coverage service layer từ 70%.
2. Sửa `updatedAt` của `PUT` (mục "Vấn đề đã biết") kèm một test cho nó.
3. Giai đoạn 2: bảng và API cho contact, experiences, educations, skills (các bảng con của `resumes`, khóa ngoại là cột thường, không dùng quan hệ JPA).
