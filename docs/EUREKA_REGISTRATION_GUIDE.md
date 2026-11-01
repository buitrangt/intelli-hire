# Hướng Dẫn Đăng Ký Dịch Vụ Vào Eureka Server (Service Discovery)

> **Dành cho toàn bộ team IntelliHire (Người A, B, C):**  
> Tài liệu này hướng dẫn cách cấu hình bất kỳ microservice nào trong hệ thống IntelliHire để tự động đăng ký và tương tác với Eureka Server (`intelli-hire-eureka-service`).

---

## 1. Thông Tin Eureka Server Trung Tâm

| Thuộc tính | Giá trị môi trường Local / Docker | Ghi chú |
|---|---|---|
| **Service Name** | `eureka-service` | Tên định danh Eureka |
| **Port mặc định** | `8761` | Đặt qua biến `SERVER_PORT` |
| **Dashboard URL** | `http://localhost:8761` | Giao diện web theo dõi trạng thái các node |
| **Service URL (defaultZone)** | `http://localhost:8761/eureka` | Endpoint đăng ký của các client |

---

## 2. Bảng Tên Định Danh Dịch Vụ (Service Name Matrix)

Để Spring Cloud Gateway (`intelli-hire-gateway`) định tuyến qua load balancer `lb://<service-name>` chính xác, các microservice **bắt buộc** phải đặt tên `spring.application.name` theo đúng bảng sau:

| Thư mục dự án | `spring.application.name` | Port mặc định | Route trong Gateway |
|---|---|---|---|
| `intelli-hire-auth` | `auth-service` | `8090` | `/api/v1/auth/**`, `/api/v1/oauth/**`, `/api/v1/profiles/**`, `/api/v1/accounts/**`, `/api/v1/admin/**` |
| `intelli-hire-question` | `question-service` | `8081` | `/api/v1/questions/**`, `/api/v1/topics/**`, `/api/v1/admin/questions/**` |
| `intelli-hire-resume` | `resume-service` | `8082` | `/api/v1/resumes/**`, `/api/v1/skills/**`, `/api/v1/parse-jobs/**` |
| `intelli-hire-interviews` | `interview-service` | `8083` | `/api/v1/interviews/**`, WebSocket `/ws/interview/**` |
| `intelli-hire-grading` | `grading-service` | `8084` | `/api/v1/gradings/**` |
| `intelli-hire-report` | `report-service` | `8085` | `/api/v1/reports/**` |

---

## 3. Các Bước Tích Hợp Cho Một Microservice

### Bước 1: Khai báo dependency trong `pom.xml`

Trong khối `<dependencyManagement>` (nếu chưa có):
```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>2024.0.0</version> <!-- Tương thích với Spring Boot 3.4.x -->
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

Trong khối `<dependencies>`:
```xml
<!-- Eureka Client -->
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>

<!-- Actuator để Eureka kiểm tra health check -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```

### Bước 2: Cấu hình `src/main/resources/application.yml`

```yaml
spring:
  application:
    name: auth-service # Thay đổi tương ứng theo bảng ở Mục 2

eureka:
  client:
    enabled: ${EUREKA_ENABLED:true}
    service-url:
      defaultZone: ${EUREKA_URL:http://localhost:8761/eureka}
  instance:
    prefer-ip-address: true
    instance-id: ${spring.application.name}:${random.value}

management:
  endpoints:
    web:
      exposure:
        include: health,info
  endpoint:
    health:
      show-details: when_authorized
```

---

## 4. Kiểm Tra & Xác Minh (Verification)

1. **Khởi động Eureka Server trước:**
   ```bash
   mvn spring-boot:run -f intelli-hire-eureka-service/pom.xml
   ```
2. **Khởi động microservice client (ví dụ `auth-service`):**
   ```bash
   mvn spring-boot:run -f intelli-hire-auth/pom.xml
   ```
3. **Mở trình duyệt truy cập:**  
   `http://localhost:8761`  
   Trong bảng **Instances currently registered with Eureka**, bạn sẽ thấy `AUTH-SERVICE` xuất hiện ở trạng thái `UP`.
