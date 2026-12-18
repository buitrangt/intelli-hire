# 11 – Rủi ro và kiểm tra trước khi triển khai

Các biện pháp dưới đây là đề xuất vận hành và kiểm thử. Xem [thiết kế bảo mật](07-bao-mat.md) và [quy trình triển khai](../DEPLOYMENT_GUIDE.md) để đối chiếu với cơ chế đang chạy.

## 11.1 Danh tính và dữ liệu

| Phạm vi | Rủi ro | Việc cần kiểm tra |
|---|---|---|
| Gateway và Auth | Phạm vi kiểm tra JWT khác nhau, phiên đã thu hồi có thể còn access token hiệu lực | Đồng bộ yêu cầu issuer, audience, loại token và chính sách thu hồi. Kiểm tra tác động của logout từng thiết bị. |
| STOMP | Topic theo phiên, header định danh do client gửi, origin chưa bị giới hạn | Trước khi mở cho dữ liệu thật, ràng buộc người dùng đã xác thực với quyền SEND và SUBSCRIBE. |
| REST | Guard frontend không thể thay thế phân quyền tại backend | Kiểm thử quyền theo chủ sở hữu và vai trò cho CV, phiên, kết quả chấm, báo cáo và thao tác quản trị. Chỉ công bố cổng cần thiết. |
| Email, CV và JD | Log, prompt và bản sao lưu có thể chứa dữ liệu cá nhân | Dùng profile prod, giới hạn truy cập, kiểm tra việc loại bỏ dữ liệu liên hệ và quy định thời gian lưu. |

## 11.2 Tính toàn vẹn của luồng phỏng vấn

| Điểm kiểm tra | Triệu chứng | Cách đối chiếu |
|---|---|---|
| Ngân hàng | Chủ đề trống hoặc ít câu hơn yêu cầu | So sánh bộ lọc đếm và lấy ngẫu nhiên. Kiểm tra ID độ khó, loại câu và trạng thái duyệt. |
| AI | Chậm, hết hạn mức hoặc JSON không hợp lệ | Theo dõi lỗi theo model, tách trạng thái chấm câu khỏi trạng thái tạo lộ trình. |
| Chấm điểm | Rubric trong ngân hàng khác tiêu chí chấm phiên | Luồng Kafka dùng thang 10 cho từng câu trả lời. Xác nhận thang điểm trước khi so sánh giữa các phiên. |
| Kafka | Đã lưu câu trả lời nhưng thiếu báo cáo | Đối chiếu `session_completed` và `grading_completed`. Grading ghi log khi hết retry, Report bắt và ghi log lỗi. Hai luồng chưa tự chuyển lỗi sang DLT. |
| Định danh | Consumer không đọc được ID | Kiểm thử cả hai payload theo [hợp đồng Kafka](05-thiet-ke-tich-hop.md), gồm ID phiên dạng số rồi dạng chuỗi và `userId` chuyển được sang Long. |
| Tiến bộ | Thiếu kỹ năng hoặc số lượt sai sau khi xóa | Kiểm tra `question_logs.skill_name`, kết quả chấm, điểm kỹ năng và dữ liệu tính lại sau khi xóa. |

## 11.3 Hạ tầng

Simple broker lưu trạng thái theo instance. Kiểm tra luồng SockJS trước khi tăng số replica. Trước khi tạo lại container, kiểm tra hàng đợi Redis và Kafka, sao lưu PostgreSQL và MinIO theo [hướng dẫn vận hành](10-trien-khai-van-hanh.md). Sau triển khai, kiểm tra đăng nhập và một phiên đầy đủ vì hai phép thử HTTP của CI chỉ xác nhận frontend và đường dẫn OAuth.
