# gateway

Định tuyến REST và SockJS, kiểm tra JWT và chuyển tiếp thông tin người dùng. Cổng mặc định `8080`.

- [Thiết kế và luồng nghiệp vụ](../docs/services/gateway-eureka.md)
- [Cấu hình](src/main/resources/application.yml) · [Chạy local](../DEPLOYMENT_GUIDE.md) · [Kiểm thử](../docs/09-chien-luoc-kiem-thu.md)

Trong thư mục này, dùng `mvn test` để chạy test và `mvn spring-boot:run` sau khi thiết lập môi trường. Khi chạy bằng Compose, dùng `docker compose logs -f gateway` từ thư mục gốc.
