# resume

Hồ sơ, file CV, trích xuất kỹ năng, đánh giá CV và phân tích JD. Cổng mặc định `8082`.

- [Thiết kế và luồng nghiệp vụ](../docs/services/resume-service.md)
- [Cấu hình](src/main/resources/application.yml) · [Chạy local](../DEPLOYMENT_GUIDE.md) · [Kiểm thử](../docs/09-chien-luoc-kiem-thu.md)
- [REST](../docs/api.md#resume) · [Migration](src/main/resources/db/migration/)

Trong thư mục này, dùng `mvn test` để chạy test và `mvn spring-boot:run` sau khi thiết lập môi trường. Khi chạy bằng Compose, dùng `docker compose logs -f resume` từ thư mục gốc.
