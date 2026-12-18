# report

Báo cáo, lộ trình luyện tập và tiến bộ theo kỹ năng. Cổng mặc định `8085`.

- [Thiết kế và luồng nghiệp vụ](../docs/services/report-service.md)
- [Cấu hình](src/main/resources/application.yml) · [Chạy local](../DEPLOYMENT_GUIDE.md) · [Kiểm thử](../docs/09-chien-luoc-kiem-thu.md)
- [REST](../docs/api.md#report) · [Migration](src/main/resources/db/migration/)

Trong thư mục này, dùng `mvn test` để chạy test và `mvn spring-boot:run` sau khi thiết lập môi trường. Khi chạy bằng Compose, dùng `docker compose logs -f report` từ thư mục gốc.

[Bộ Postman](intelli-hire-report.postman_collection.json) dùng `http://localhost:8085/api` khi chạy trực tiếp bằng Maven. Các ví dụ tạo và sửa báo cáo dùng dữ liệu thử nghiệm. Trong Compose, cổng 8085 chỉ mở nội bộ. Để gọi REST qua Gateway, dùng `http://localhost:8080/api` với access token của tài khoản phù hợp. Đường dẫn Actuator dành cho service trực tiếp.
