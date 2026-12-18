# grading

Chấm từng câu, tổng hợp kết quả và phát grading_completed. Cổng mặc định `8084`.

- [Thiết kế và luồng nghiệp vụ](../docs/services/grading-service.md)
- [Cấu hình](src/main/resources/application.yml) · [Chạy local](../DEPLOYMENT_GUIDE.md) · [Kiểm thử](../docs/09-chien-luoc-kiem-thu.md)
- [REST](../docs/api.md#grading) · [Migration](src/main/resources/db/migration/)

Trong thư mục này, dùng `mvn test` để chạy test và `mvn spring-boot:run` sau khi thiết lập môi trường. Khi chạy bằng Compose, dùng `docker compose logs -f grading` từ thư mục gốc.
