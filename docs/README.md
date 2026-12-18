# Tài liệu IntelliHire

| Công việc | Tài liệu |
|---|---|
| Chạy dự án | [Khởi động bằng Docker](../README.md) · [Phát triển từng phần và triển khai](../DEPLOYMENT_GUIDE.md) |
| Tìm hiểu nghiệp vụ | [Yêu cầu và luồng sử dụng](02-dac-ta-yeu-cau.md) · [Kiểm thử](09-chien-luoc-kiem-thu.md) |
| Tìm hiểu kiến trúc | [Sơ đồ hệ thống](04-kien-truc-tong-the.md) · [Quyết định kiến trúc](08-adr.md) |
| Tích hợp dịch vụ | [REST](api.md) · [WebSocket và Kafka](05-thiet-ke-tich-hop.md) |
| Kiểm tra quyền truy cập | [Bảo mật](07-bao-mat.md) · [Hợp đồng JWT](jwt-contract.md) |
| Phát triển giao diện | [Điều hướng và cấu trúc Angular](06-thiet-ke-frontend.md) · [Quy chuẩn giao diện](design-fe.md) |
| Vận hành | [Cấu hình, xử lý sự cố và sao lưu](10-trien-khai-van-hanh.md) |

## Dịch vụ

Các cổng mặc định dùng trong mạng nội bộ. Trình duyệt gọi API qua Gateway.

| Dịch vụ | Thiết kế | Cổng |
|---|---|---|
| Auth | [services/auth-service.md](services/auth-service.md) | 8090 |
| Question | [services/question-service.md](services/question-service.md) | 8081 |
| Resume | [services/resume-service.md](services/resume-service.md) | 8082 |
| Interview | [services/interview-service.md](services/interview-service.md) | 8083 |
| Grading | [services/grading-service.md](services/grading-service.md) | 8084 |
| Report | [services/report-service.md](services/report-service.md) | 8085 |
| Gateway & Eureka | [services/gateway-eureka.md](services/gateway-eureka.md) | 8080 / 8761 |
