# Hợp đồng JWT và phiên đăng nhập

## Phát hành

Auth ký bằng `signWith(signingKey)` của JJWT. Khóa là các byte UTF-8 của `JWT_SECRET`, tối thiểu 32 byte. JJWT chọn thuật toán HMAC theo độ dài khóa. Auth và Gateway phải dùng cùng giá trị gốc.

| Thuộc tính | Access token | Refresh token |
|---|---|---|
| `iss` | `JWT_ISSUER` | Cùng issuer |
| `sub` | ID tài khoản dưới dạng chuỗi | Cùng tài khoản |
| `aud` | `JWT_ACCESS_AUDIENCE` | `JWT_REFRESH_AUDIENCE` |
| `token_type` | `ACCESS` | `REFRESH` |
| Thời hạn mẫu | `JWT_ACCESS_EXPIRATION_SECONDS` (900 giây) | `JWT_REFRESH_EXPIRATION_SECONDS` (604800 giây) |
| Liên kết phiên | `refresh_token_id` | `jti` của refresh token |
| Thông tin | `email`, `username`, `roles`, `permissions` | `email` |

## Xử lý request

1. Angular gửi `Authorization: Bearer <access-token>` cho REST cần đăng nhập. Danh sách ngoại lệ nằm trong [cấu hình Gateway](../intelli-hire-gateway/src/main/resources/application.yml) và `JwtAuthenticationFilter`.
2. `JwtTokenValidator.parseClaims` dùng `verifyWith` và `parseSignedClaims`. Gateway ánh xạ `sub` thành `X-User-Id`, danh sách vai trò thành `X-User-Role` phân cách bằng dấu phẩy và `username` thành `X-User-Name`.
3. Auth thực hiện kiểm tra bổ sung với issuer, audience, loại token và trạng thái phiên. Gateway chưa áp dụng toàn bộ kiểm tra này. Không suy ra việc thu hồi refresh token có hiệu lực tức thời trên mọi request dùng access token.
4. `POST /api/v1/auth/refresh` đổi refresh token lấy cặp mới. ID phiên được giữ qua các lần xoay token theo migration V019. `GET /api/v1/auth/sessions` liệt kê phiên, `DELETE /api/v1/auth/sessions/{sessionId}` thu hồi một phiên và `POST /api/v1/auth/logout-all` đăng xuất tất cả.

Xem [Auth](services/auth-service.md), [Gateway](services/gateway-eureka.md) và [kênh STOMP](05-thiet-ke-tich-hop.md). Không ghi token thật vào log, ví dụ hoặc bug report.
