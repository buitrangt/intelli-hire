# 06 – Frontend Angular

[Ứng dụng](../intelli-hire-uiux/intelli-hire-frontend/README.md) dùng Angular 19.2, standalone component, Material/CDK, RxJS, STOMP và SockJS. Các feature được nạp theo [cấu hình router](../intelli-hire-uiux/intelli-hire-frontend/src/app/app.routes.ts). Xem thêm [quy chuẩn giao diện](design-fe.md).

## 6.1 Màn hình và quyền truy cập

| Gốc | Đường dẫn con | Hành vi |
|---|---|---|
| `/` | — | Khách thấy landing page. Người đã đăng nhập tới `/home` hoặc `/admin` theo vai trò. |
| `/auth` | `login`, `register`, `verify-email`, `forgot-password`, `reset-password`, `callback/:provider` | AuthLayout |
| `/resumes` | Danh sách, `create`, `:id`, `:id/edit` | Hồ sơ, parse, đánh giá, kỹ năng |
| `/job-descriptions` | Danh sách, `:id`, `practice/:analysisId` | Phân tích JD và luyện theo kết quả |
| `/questions` | Danh sách, `overview`, `create`, `topics`, `difficulties`, `submitted`, `:id/edit`, `:id` | Ngân hàng và đóng góp câu hỏi |
| `/interviews` | Danh sách, `create`, `:id/room`, `:id/detail` | Tạo phiên, trả lời, xem lại |
| `/reports` | Tổng quan, `history`, `session/:sessionId`, `:id` | Báo cáo theo phiên hoặc ID báo cáo |
| `/account` | `profile`, `security` | Hồ sơ cá nhân, mật khẩu, liên kết OAuth và phiên đăng nhập |
| `/admin` | Tổng quan, `accounts`, `accounts/:id`, `questions`, `roles`, `reports`, `reports/:id` | Quản trị |

MainLayout dùng `authGuard`. Các trang quản trị kiểm tra `adminGuard`. Tài khoản cần `admin:accounts:read`, quản lý vai trò cần Super Admin có `admin:roles:read`. Guard điều hướng ở trình duyệt, service vẫn cần kiểm tra quyền.

## 6.2 HTTP và trạng thái

`core` chứa guard, interceptor, model và service dùng chung. `features` chứa trang và dịch vụ theo miền. `authInterceptor` bỏ qua API xác thực công khai, gắn Bearer cho request cần đăng nhập và xử lý refresh khi token sắp hết hạn (30 giây). `errorInterceptor` xử lý thông báo lỗi, có hỗ trợ tắt thông báo theo request. Xem [JWT](jwt-contract.md).

Dev proxy chuyển `/api` và `/ws` đến `localhost:8080`. Trong Compose, Nginx đảm nhiệm chuyển tiếp. Đối chiếu [danh mục API](api.md) khi thay đổi đường dẫn.

## 6.3 Luyện phỏng vấn

1. Với ngân hàng, tải danh mục và số câu khả dụng. Đợi đếm xong, bỏ qua chủ đề trống và giới hạn số câu theo bộ lọc. Với CV, chọn hồ sơ và có thể chọn phân tích JD đã hoàn tất.
2. Tạo phiên rồi vào `/interviews/:id/room`. [Giao thức STOMP](05-thiet-ke-tich-hop.md) tách thao tác gửi bài và chuyển câu để người dùng đọc nhận xét.
3. Khi kết thúc, mở `/reports/session/:sessionId` với `waitForReport=true`. Nếu thiếu báo cáo, trang chi tiết phiên vẫn cho xem lại câu trả lời đã lưu. Nội dung AI của báo cáo có thể hoàn tất sau khi đã có điểm.
