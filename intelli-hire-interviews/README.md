# interviews

Phiên phỏng vấn, câu trả lời và phản hồi qua STOMP. Cổng mặc định `8083`.

- [Thiết kế và luồng nghiệp vụ](../docs/services/interview-service.md)
- [Cấu hình](src/main/resources/application.yml) · [Chạy local](../DEPLOYMENT_GUIDE.md) · [Kiểm thử](../docs/09-chien-luoc-kiem-thu.md)
- [REST](../docs/api.md#interviews) · [Migration](src/main/resources/db/migration/)

Trong thư mục này, dùng `mvn test` để chạy test và `mvn spring-boot:run` sau khi thiết lập môi trường. Khi chạy bằng Compose, dùng `docker compose logs -f interviews` từ thư mục gốc.
