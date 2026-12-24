# 02 – Đặc tả yêu cầu phần mềm (SRS)

Yêu cầu được đánh mã `FR-<module>-<số>` / `NFR-<số>` để truy vết sang API ([services/](services/)) và test case ([09](09-chien-luoc-kiem-thu.md)).

Phạm vi tập trung vào luyện phỏng vấn. Thanh toán, tuyển dụng phía doanh nghiệp và ứng dụng di động nằm ngoài phạm vi.

## 2.1 Tác nhân

| Tác nhân | Loại | Mô tả |
|---|---|---|
| Khách (Guest) | Người | Chưa đăng nhập: đăng ký, đăng nhập, quên mật khẩu, xác thực email |
| Candidate (`USER`) | Người | Quản lý CV, gửi câu hỏi, phỏng vấn, xem kết quả và báo cáo |
| Admin (`ADMIN`, `SUPER_ADMIN`) | Người | Quản trị tài khoản, role, permission; kiểm duyệt và quản lý câu hỏi |
| LLM provider | Hệ thống ngoài | Parse CV, review CV, sinh câu hỏi, chấm điểm |
| SMTP server | Hệ thống ngoài | Gửi email xác thực và link đặt lại mật khẩu |
| OAuth provider | Hệ thống ngoài | Google, GitHub |
| Scheduler | Hệ thống nội bộ | Hết hạn phiên phỏng vấn, lấy job parse CV từ hàng đợi |

## 2.2 Yêu cầu chức năng

### Auth

| Mã | Yêu cầu | Ưu tiên |
|---|---|---|
| FR-AUTH-01 | Đăng ký tài khoản; gửi link xác thực email (hiệu lực 24h) | Must |
| FR-AUTH-02 | Đăng nhập bằng email hoặc username; nhận access + refresh token | Must |
| FR-AUTH-03 | Làm mới token (rotation), đăng xuất | Must |
| FR-AUTH-04 | Quên mật khẩu: gửi link đặt lại (hiệu lực 1h), đặt lại mật khẩu | Must |
| FR-AUTH-05 | Khóa tài khoản sau N lần đăng nhập sai liên tiếp | Must |
| FR-AUTH-06 | Đăng nhập / đăng ký bằng Google, GitHub; liên kết và hủy liên kết | Should |
| FR-AUTH-07 | Xem và sửa hồ sơ cá nhân, đổi mật khẩu | Must |
| FR-AUTH-08 | Xem phiên đăng nhập, thu hồi một phiên hoặc đăng xuất tất cả | Must |
| FR-AUTH-09 | Admin: danh sách account, khóa/mở khóa, gán/bỏ role | Must |
| FR-AUTH-10 | Admin: CRUD role, xem permission | Must |
| FR-AUTH-11 | Tự đăng xuất khi không hoạt động 30 phút | Should |

### Question

| Mã | Yêu cầu | Ưu tiên |
|---|---|---|
| FR-QUE-01 | CRUD câu hỏi (technical / behavioral / coding) gắn topic, độ khó, tag | Must |
| FR-QUE-02 | Rubric 1–1 cho câu hỏi | Must |
| FR-QUE-03 | Tìm kiếm theo từ khóa, lọc, phân trang, đếm câu hỏi | Must |
| FR-QUE-04 | Lấy ngẫu nhiên N câu theo topic/độ khó/loại/tag, loại trừ id đã dùng | Must |
| FR-QUE-05 | Quản lý chủ đề phẳng, tag, độ khó | Must |
| FR-QUE-06 | Người dùng gửi câu hỏi → chờ duyệt; gửi lại khi bị từ chối | Should |
| FR-QUE-07 | Admin kiểm duyệt: APPROVED / REJECTED (kèm lý do) / ARCHIVED | Should |
| FR-QUE-08 | Nhập hàng loạt câu hỏi | Could |
| FR-QUE-09 | Sinh câu hỏi bằng AI dựa trên CV hoặc phân tích CV và JD | Could |
| FR-QUE-10 | Bài học tham khảo (study article) theo topic, độ khó | Could |

### Resume

| Mã | Yêu cầu | Ưu tiên |
|---|---|---|
| FR-RES-01 | CRUD resume (tiêu đề duy nhất theo người dùng), xóa mềm | Must |
| FR-RES-02 | CRUD liên hệ, học vấn, kinh nghiệm, kỹ năng của resume | Must |
| FR-RES-03 | Upload 1 file PDF/DOCX ≤ 5MB mỗi resume; tải xuống; xóa | Must |
| FR-RES-04 | Tự động parse CV bất đồng bộ sau upload; theo dõi tiến độ; hủy; chạy lại | Should |
| FR-RES-05 | Sinh / sửa skill profile (top skill, số năm, seniority) | Should |
| FR-RES-06 | AI review CV: điểm tổng 0–10, điểm từng phần, điểm mạnh/yếu, việc ưu tiên | Should |
| FR-RES-07 | Danh mục kỹ năng dùng chung, tìm kiếm | Must |
| FR-RES-08 | Cung cấp hồ sơ tổng hợp cho question service | Should |
| FR-RES-09 | Nhập JD bằng văn bản hoặc file, phân tích độ phù hợp với CV và cung cấp hồ sơ luyện tập | Should |

### Interview

| Mã | Yêu cầu | Ưu tiên |
|---|---|---|
| FR-INT-01 | Tạo phiên 1–20 câu từ ngân hàng hoặc từ CV có thể kèm JD | Must |
| FR-INT-02 | Nhận từng câu hỏi và gửi câu trả lời qua WebSocket | Must |
| FR-INT-03 | Gửi câu trả lời qua REST (dự phòng) | Should |
| FR-INT-04 | Kết thúc phiên thủ công hoặc tự động khi hết câu | Must |
| FR-INT-05 | Hết hạn phiên sau 60 phút | Must |
| FR-INT-06 | Danh sách phiên, chi tiết phiên (câu hỏi + trả lời), xóa phiên | Must |

### Grading

| Mã | Yêu cầu | Ưu tiên |
|---|---|---|
| FR-GRA-01 | Chấm từng câu trong phiên, hoàn tất khi nhận sự kiện Kafka | Must |
| FR-GRA-02 | Chấm từng câu bằng LLM: điểm 0..maxScore + nhận xét | Must |
| FR-GRA-03 | Xem kết quả chấm theo id / theo phiên; lịch sử chấm | Must |
| FR-GRA-04 | Chấm lại khi lượt trước thất bại | Should |
| FR-GRA-05 | Admin xem toàn bộ lượt chấm | Could |

### Report

| Mã | Yêu cầu | Ưu tiên |
|---|---|---|
| FR-REP-01 | Tạo báo cáo khi nhận kết quả chấm | Must |
| FR-REP-02 | Báo cáo phiên: tổng điểm, điểm từng câu, điểm theo kỹ năng | Must |
| FR-REP-03 | Lịch sử báo cáo, thống kê (TB/cao/thấp, top 3 mạnh/yếu) | Must |
| FR-REP-04 | Tiến bộ theo kỹ năng: điểm gần nhất, trung bình, xu hướng 50 lần | Should |
| FR-REP-05 | Sinh, tạo lại và cập nhật tóm tắt cùng lộ trình luyện tập | Could |

## 2.3 Yêu cầu phi chức năng

| Mã | Nhóm | Yêu cầu | Cách kiểm |
|---|---|---|---|
| NFR-01 | Hiệu năng | API đọc p95 < 300 ms, API ghi p95 < 800 ms (không tính LLM) | Load test (k6/JMeter) |
| NFR-02 | Hiệu năng | WebSocket: gửi next → nhận câu kế tiếp < 500 ms | Load test WS |
| NFR-03 | Hiệu năng | Chấm xong phiên 10 câu < 60 s | Đo `session_completed` → `grading_completed` |
| NFR-04 | Hiệu năng | Parse CV hoàn tất < 2 phút (ước lượng của `JobType.PARSE`) | Metric `resume.parse.duration` |
| NFR-05 | Tin cậy | Sự kiện Kafka không mất khi consumer tạm dừng; xử lý idempotent theo `sessionId` | Test dừng/khởi động consumer |
| NFR-06 | Tin cậy | Lỗi một service không kéo sập service khác (timeout 5–30 s, retry có giới hạn) | Chaos test đơn giản |
| NFR-07 | Bảo mật | Mật khẩu BCrypt(12); token email lưu dạng SHA-256; không log token/mật khẩu | Review + SAST |
| NFR-08 | Bảo mật | Mọi API không public yêu cầu JWT hợp lệ; kiểm tra quyền sở hữu dữ liệu | Test phân quyền |
| NFR-09 | Bảo mật | Secret chỉ qua biến môi trường; không commit `.env` | Secret scan (gitleaks) |
| NFR-10 | Mở rộng | Service stateless (trừ kết nối WS), scale ngang được | Chạy 2 instance |
| NFR-11 | Bảo trì | Mỗi service 1 schema, migration Flyway; OpenAPI tự sinh (springdoc) | CI |
| NFR-12 | Kiểm thử | Coverage service layer ≥ 70% | JaCoCo |
| NFR-13 | Quan sát | Actuator health/metrics/prometheus; log có correlation id (MDC) | Kiểm tra endpoint |
| NFR-14 | Khả dụng | UI responsive, tôn trọng `prefers-reduced-motion` | Review UI |

## 2.4 Luồng sử dụng chính

| Mã | Thao tác | Kết quả và ngoại lệ |
|---|---|---|
| UC-01 | Đăng nhập bằng mật khẩu | Nhận token và tạo phiên. Đăng nhập sai nhiều lần có thể bị chặn tạm thời. |
| UC-02 | Đặt lại mật khẩu | Luôn trả cùng thông báo khi yêu cầu. Liên kết dùng một lần, hết hạn sau một giờ. Đổi thành công sẽ thu hồi mọi refresh token. |
| UC-03 | Tải CV lên hồ sơ chưa có tệp | Chấp nhận PDF hoặc DOCX tối đa 5 MB. Ứng viên rà soát dữ liệu đã trích xuất hoặc yêu cầu xử lý lại khi lỗi. |
| UC-04 | Luyện phỏng vấn | Chọn nguồn câu hỏi, trả lời và nhận phản hồi theo [luồng WebSocket](05-thiet-ke-tich-hop.md). Phiên có thể kết thúc sớm hoặc hết hạn sau 60 phút. |
| UC-05 | Chấm tự động | Khi nhận `session_completed`, Grading chấm các câu còn thiếu, tính 0 điểm cho câu bỏ trống rồi phát `grading_completed`. Bỏ qua phiên không có câu trả lời. |
| UC-06 | Xem tiến bộ | Xem lịch sử, điểm từng câu và xu hướng theo kỹ năng. Lộ trình AI có thể hoàn thành sau khi có điểm. |
| UC-07 | Kiểm duyệt câu hỏi | Quản trị viên duyệt hoặc từ chối kèm lý do. Người gửi có thể sửa câu bị từ chối và gửi lại. |
| UC-08 | Luyện theo JD | Chọn CV và JD, chờ phân tích rồi tạo phiên từ kết quả. Trong lúc chờ có thể luyện riêng theo CV. |
| UC-09 | Quản lý thiết bị | Tại `/account/security`, kiểm tra thiết bị và IP rồi thu hồi một phiên hoặc đăng xuất tất cả. |
