# 03 – Use case

Ứng viên nhận phản hồi ngay trong phòng. Sau khi kết thúc, hệ thống tổng hợp điểm và tạo báo cáo qua Kafka.

## 3.1 Sơ đồ use case tổng thể

```mermaid
flowchart LR
    Guest([Khách])
    Cand([Candidate])
    Admin([Admin])
    LLM[[LLM provider]]
    Mail[[SMTP / OAuth]]

    subgraph SYS[Hệ thống IntelliHire]
        direction TB
        subgraph AUTH[Xác thực]
            UC1((Đăng ký + xác thực email))
            UC2((Đăng nhập / OAuth))
            UC3((Quên & đặt lại mật khẩu))
        end
        subgraph ACC[Tài khoản]
            UC4((Sửa hồ sơ, đổi mật khẩu))
            UC5((Đăng xuất))
        end
        subgraph RES[Hồ sơ CV]
            UC6((CRUD CV và các mục))
            UC7((Upload file + parse AI))
            UC8((Skill profile, AI review))
        end
        subgraph QUE[Câu hỏi]
            UC9((Gửi câu hỏi / sinh bằng AI))
            UC10((Duyệt câu hỏi, quản lý topic/tag))
        end
        subgraph INT[Phỏng vấn & kết quả]
            UC11((Tạo phiên))
            UC12((Trả lời realtime))
            UC13((Xem kết quả chấm))
            UC14((Xem báo cáo, tiến bộ))
        end
        subgraph AUTO[Tự động]
            UC15((Hết hạn phiên 60'))
            UC16((Chấm điểm LLM))
            UC17((Tổng hợp báo cáo))
        end
        subgraph ADM[Quản trị]
            UC18((Quản lý account, role))
        end
    end

    Guest --> UC1 & UC2 & UC3
    Cand --> UC4 & UC5 & UC6 & UC7 & UC8 & UC9 & UC11 & UC12 & UC13 & UC14
    Admin --> UC2 & UC10 & UC18
    UC1 & UC2 & UC3 -.-> Mail
    UC7 & UC8 & UC9 & UC16 -.-> LLM
    UC12 -. include .-> UC16
    UC16 -. include .-> UC17
```

## 3.2 Ma trận tác nhân × use case

| Use case | Khách | Candidate | Admin | Service |
|---|:-:|:-:|:-:|---|
| Đăng ký, xác thực email, quên mật khẩu | ✔ | | | auth |
| Đăng nhập (mật khẩu / OAuth) | ✔ | | | auth |
| Sửa hồ sơ, đổi mật khẩu, đăng xuất | | ✔ | ✔ | auth |
| Quản lý account, role, permission | | | ✔ | auth |
| CRUD CV, upload, parse, review | | ✔ | | resume |
| Gửi câu hỏi, gửi lại khi bị từ chối | | ✔ | | question |
| Kiểm duyệt, CRUD topic/tag/độ khó/bài học | | | ✔ | question |
| Tạo phiên, trả lời, kết thúc | | ✔ | | interviews |
| Xem kết quả chấm | | ✔ | ✔ (tất cả) | grading |
| Xem báo cáo, thống kê, tiến bộ | | ✔ | ✔ (tất cả) | report |

## 3.3 Đặc tả use case chính

### UC-01 Đăng nhập bằng mật khẩu

| Mục | Nội dung |
|---|---|
| Tác nhân | Khách |
| Tiền điều kiện | Tài khoản tồn tại, trạng thái `ACTIVE` |
| Luồng chính | 1. Nhập email/username + mật khẩu → 2. Auth so khớp BCrypt → 3. Reset bộ đếm sai, ghi `last_login_at` → 4. Sinh access token + refresh token (`jti`), lưu `refresh_tokens` kèm IP, User-Agent → 5. Tạo key Redis `session:activity:{accountId}` (TTL 30') → 6. Trả token; FE lưu và chuyển trang |
| Luồng thay thế | 2a. Sai mật khẩu → tăng `failed_login_attempts`; đạt ngưỡng → chặn tạm thời đăng nhập bằng mật khẩu · 1a. Tài khoản `LOCKED` → từ chối · 1b. Vượt rate limit → 429 + `Retry-After` |
| Hậu điều kiện | Người dùng nhận access token và refresh token để truy cập hệ thống |

### UC-02 Quên mật khẩu

| Mục | Nội dung |
|---|---|
| Tác nhân | Khách, SMTP |
| Luồng chính | 1. Nhập email → 2. Nếu email tồn tại: vô hiệu token cũ, sinh token 32 byte, lưu SHA-256, gửi link `/auth/reset-password?token=` (TTL 1h) → 3. Luôn trả cùng một thông báo → 4. Người dùng mở link, nhập mật khẩu mới → 5. Kiểm token còn hạn, chưa dùng → đổi mật khẩu, đánh dấu `used_at`, thu hồi mọi refresh token (lý do `password_reset`) |
| Luồng thay thế | 5a. Token sai/hết hạn → `PASSWORD_RESET_TOKEN_INVALID` |

### UC-03 Upload và parse CV

| Mục | Nội dung |
|---|---|
| Tác nhân | Candidate, LLM provider |
| Tiền điều kiện | Đã tạo resume; resume chưa có file |
| Luồng chính | 1. Chọn file → 2. Kiểm MIME (PDF/DOCX) và kích thước (≤ 5MB) → 3. Lưu MinIO `{resumeId}/{uuid}.{ext}`, ghi `resume_files` → 4. Tạo/reset parse job `QUEUED` → 5. Sau commit, đẩy `resumeId` vào Redis `resume:parse:queue` → 6. Scheduler (5 s) lấy job, worker tải file, trích text, gọi LLM → 7. Ghi đè liên hệ/học vấn/kinh nghiệm/kỹ năng/skill profile → job `SUCCEEDED`, resume `COMPLETED` → 8. FE polling thấy tiến độ 100% |
| Luồng thay thế | 2a. Sai định dạng/kích thước → `FILE_002`/`FILE_003` · 1a. Đã có file → `FILE_004` · 6a. LLM lỗi → retry 2/4/8 s; hết retry → job `FAILED`, resume `FAILED`, cho phép `reprocess` |
| Hậu điều kiện | Người dùng rà soát và chỉnh sửa dữ liệu parse |

### UC-04 Thực hiện phỏng vấn

| Mục | Nội dung |
|---|---|
| Tác nhân | Candidate |
| Tiền điều kiện | Đã đăng nhập, có đủ câu phù hợp hoặc có hồ sơ để sinh câu bằng AI |
| Luồng chính | Chọn nguồn → tạo phiên → đăng ký `/topic/interview/{sessionId}` → gửi `start` → nhận `QUESTION` → gửi `answer` → xem `FEEDBACK` → gửi `next`. Sau câu cuối nhận `SESSION_END`. Xem [hợp đồng](05-thiet-ke-tich-hop.md). |
| Luồng thay thế | 2a. Không lấy được câu hỏi → `NoQuestionsAvailableException` · 5a. Trả lời trùng câu → lỗi `ERROR` · 5b. Quá 60 phút → scheduler đặt `EXPIRED`, phát `session_completed` (finalStatus `EXPIRED`) · 5c. Người dùng bấm kết thúc → `PUT .../end` |
| Hậu điều kiện | Interview phát `session_completed` để Grading hoàn tất phiên |

### UC-05 Chấm điểm tự động (hệ thống)

| Mục | Nội dung |
|---|---|
| Tác nhân | Grading service, LLM provider |
| Kích hoạt | Sự kiện `session_completed` |
| Luồng chính | Đọc chi tiết phiên, chấm những câu trả lời chưa có điểm rồi tổng hợp và phát `grading_completed`. |
| Luồng thay thế | Không có câu trả lời thì bỏ qua. Nếu lấy chi tiết thất bại, consumer thử lại 3 lần cách nhau 5 giây rồi ghi log. |

### UC-06 Xem báo cáo và tiến bộ

| Mục | Nội dung |
|---|---|
| Tác nhân | Candidate |
| Tiền điều kiện | Report đã nhận `grading_completed` |
| Luồng chính | 1. Mở trang Reports → 2. Xem thống kê (`/stats`), lịch sử (`/history`) → 3. Chọn phiên → điểm tổng, điểm từng câu, điểm theo kỹ năng → 4. Xem biểu đồ xu hướng theo kỹ năng (`/progress`) |
| Luồng thay thế | Chưa có báo cáo thì xem câu trả lời ở chi tiết phiên. Khi đã có điểm, nội dung AI có thể vẫn đang được tạo. |

### UC-07 Kiểm duyệt câu hỏi

| Mục | Nội dung |
|---|---|
| Tác nhân | Candidate (người gửi), Admin |
| Luồng chính | 1. Candidate tạo câu hỏi → `PENDING` → 2. Admin xem danh sách → 3. Đặt `APPROVED` hoặc `REJECTED` + lý do → 4. Nếu bị từ chối, người gửi sửa và gửi lại → `PENDING` |
| Luồng thay thế | 4a. Không phải người gửi → `QUE_403` · 4b. Trạng thái không phải `REJECTED` → `QUE_409` |

### UC-08 Luyện theo JD

Ứng viên thêm JD từ văn bản hoặc file, chọn CV và yêu cầu phân tích. Khi phân tích hoàn tất, người dùng xem kỹ năng phù hợp, còn thiếu và kế hoạch luyện tập. Từ màn hình luyện tập, tạo phiên bằng chính CV và ID phân tích. Nếu phân tích chưa hoàn tất, đợi kết quả hoặc luyện riêng theo CV.

### UC-09 Quản lý thiết bị

Người dùng mở `/account/security`, đối chiếu thiết bị, IP và dấu hiệu phiên hiện tại, sau đó thu hồi phiên đã chọn hoặc đăng xuất mọi phiên. Xem [API Auth](api.md#auth).
