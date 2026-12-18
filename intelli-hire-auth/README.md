# auth

Đăng nhập, phiên thiết bị, OAuth, hồ sơ, tài khoản và phân quyền. Cổng mặc định `8090`.

- [Thiết kế và luồng nghiệp vụ](../docs/services/auth-service.md)
- [Cấu hình](src/main/resources/application.yml) · [Chạy local](../DEPLOYMENT_GUIDE.md) · [Kiểm thử](../docs/09-chien-luoc-kiem-thu.md)
- [REST](../docs/api.md#auth) · [Migration](src/main/resources/db/migration/)

Trong thư mục này, dùng `mvn test` để chạy test và `mvn spring-boot:run` sau khi thiết lập môi trường. Khi chạy bằng Compose, dùng `docker compose logs -f auth` từ thư mục gốc.
