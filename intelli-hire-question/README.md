# question

Ngân hàng câu hỏi, kiểm duyệt, danh mục, bài học và sinh câu hỏi từ CV hoặc JD. Cổng mặc định `8081`.

- [Thiết kế và luồng nghiệp vụ](../docs/services/question-service.md)
- [Cấu hình](src/main/resources/application.yml) · [Chạy local](../DEPLOYMENT_GUIDE.md) · [Kiểm thử](../docs/09-chien-luoc-kiem-thu.md)
- [REST](../docs/api.md#question) · [Migration](src/main/resources/db/migration/)

Trong thư mục này, dùng `mvn test` để chạy test và `mvn spring-boot:run` sau khi thiết lập môi trường. Khi chạy bằng Compose, dùng `docker compose logs -f question` từ thư mục gốc.
