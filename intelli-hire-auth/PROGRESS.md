# Tiến độ triển khai module `intelli-hire-auth` (Authentication & Identity Service)

> **Cập nhật:** 27/10/2026  
> **Trạng thái:** Sprint 1 & Sprint 2 Backend hoàn thành 100% (User Profile, Account Management, Admin Accounts, Admin Roles, Admin Permissions) bám sát mã nguồn gốc `intel-hire-full`.

---

## 1. Cấu trúc và Kiến trúc Đã Hoàn Thiện

Module `intelli-hire-auth` tuân thủ kiến trúc Hexagonal / Clean Architecture:
- **`account`**: Domain `AccountEntity`, `AccountStatus`, các domain exceptions, `AccountRepository`, use cases `ChangePasswordUseCase`, `DeleteAccountUseCase`, `AccountController` (`POST /v1/accounts/me/change-password`, `DELETE /v1/accounts/me`).
- **`profile`**:
  - Domain `UserProfileEntity`, `UserProfileRepository` (thêm `findByPhone`), Flyway `V002__create_user_profiles.sql`.
  - Domain exceptions: `ProfileNotFoundException`.
  - Use cases: `GetProfileUseCase` (`GetProfileUseCaseImpl`), `UpdateProfileUseCase` (`UpdateProfileUseCaseImpl`), Command `UpdateProfileCommand`.
  - Web adapter: `ProfileController` (`GET /v1/profiles/me`, `PUT /v1/profiles/me`), DTOs `ProfileResponseDTO`, `UpdateProfileRequestDTO`.
- **`admin`**:
  - `AdminAccountController` (`GET /v1/admin/accounts`, `GET /v1/admin/accounts/{id}`, `PUT /v1/admin/accounts/{id}/status`, `GET /v1/admin/accounts/{id}/roles`, `POST /v1/admin/accounts/{id}/roles/{roleId}`, `DELETE /v1/admin/accounts/{id}/roles/{roleId}`).
  - `AdminRoleController` (`GET /v1/admin/roles`, `POST /v1/admin/roles`, `PUT /v1/admin/roles/{id}`, `DELETE /v1/admin/roles/{id}`).
  - `AdminPermissionController` (`GET /v1/admin/permissions`).
  - Flyway migration `V013__alter_roles_permissions_for_admin.sql`.
- **`rbac`**: Domain entities `RoleEntity`, `PermissionEntity`, `AccountRoleEntity`, `RolePermissionEntity`, Flyway migrations `V003` → `V006`, `V012` seed data, `V013`, `AccountAuthorizationRepository` (`NamedParameterJdbcTemplate`).
- **`auth/domain`**: `RefreshTokenEntity`, `EmailVerificationTokenEntity`, `PasswordResetTokenEntity`, các domain exceptions.
- **`auth/token`**: `JwtProperties`, `AccessTokenClaims`, `RefreshTokenClaims`, `JwtTokenBundle`, `JwtTokenService`, `SecureTokenGenerator`.
- **`auth/adapter/repository`**: `RefreshTokenRepository` (với `@Lock(LockModeType.PESSIMISTIC_WRITE)`), `EmailVerificationTokenRepository`, `PasswordResetTokenRepository`.
- **`auth/usecase`**:
  - `RegisterUseCase` & `RegisterUseCaseImpl`
  - `VerifyEmailUseCase` & `VerifyEmailUseCaseImpl`
  - `LoginUseCase` & `LoginUseCaseImpl`
  - `RefreshTokenUseCase` & `RefreshTokenUseCaseImpl`
  - `LogoutUseCase` & `LogoutUseCaseImpl`
  - `ListActiveSessionsUseCase` & `ListActiveSessionsUseCaseImpl`
  - `RevokeSessionUseCase` & `RevokeSessionUseCaseImpl`
  - `ForgotPasswordUseCase` & `ForgotPasswordUseCaseImpl`
  - `ResetPasswordUseCase` & `ResetPasswordUseCaseImpl`
- **`auth/adapter/web`**:
  - `AuthController`: Đầy đủ 8 endpoints `/register`, `/login`, `/refresh`, `/forgot-password`, `/reset-password`, `/verify-email`, `/logout`, `/logout-all`.
  - `SessionController`: 2 endpoints `GET /v1/auth/sessions`, `DELETE /v1/auth/sessions/{sessionId}`.
  - DTOs chuẩn xác cho tất cả request/response.
- **`shared`**:
  - `RateLimitFilter` & `InMemoryRateLimiter`
  - `EmailService`, `ConsoleEmailService` (`dev`), `SmtpEmailService` (`prod`)
  - `SessionActivityService` (Redis 30-min idle TTL)
  - `JwtAuthenticationToken` (Principal kế thừa `AbstractAuthenticationToken`)
  - `JwtAuthenticationFilter` (kiểm tra token Bearer và trạng thái active session Redis)
  - `SecurityConfig`: 4 SecurityFilterChain riêng biệt (`publicSecurityFilterChain`, `docsSecurityFilterChain`, `adminSecurityFilterChain`, `defaultSecurityFilterChain`).

---

## 2. Danh Sách Kiểm Thử Tự Động (Unit Tests)

Đã triển khai 54 file unit tests đạt tỷ lệ pass 100%:
- **Admin Roles & Permissions**: `AdminRoleControllerTest`, `AdminPermissionControllerTest`, `AdminCreateRoleUseCaseImplTest`, `AdminDeleteRoleUseCaseImplTest`, `AdminListPermissionsUseCaseImplTest`, `AdminListRolesUseCaseImplTest`, `AdminUpdateRoleUseCaseImplTest`
- **Admin Accounts**: `AdminAccountControllerTest`, `AdminListAccountsUseCaseImplTest`, `AdminGetAccountUseCaseImplTest`, `AdminUpdateAccountStatusUseCaseImplTest`, `AdminGetAccountRolesUseCaseImplTest`, `AdminAssignRoleUseCaseImplTest`, `AdminRemoveRoleUseCaseImplTest`
- **Account Management**: `AccountEntityTest`, `ChangePasswordUseCaseImplTest`, `DeleteAccountUseCaseImplTest`, `AccountControllerTest`
- **User Profile**: `UserProfileEntityTest`, `GetProfileUseCaseImplTest`, `UpdateProfileUseCaseImplTest`, `ProfileControllerTest`
- **Auth Tokens & Use Cases**: `RefreshTokenEntityTest`, `EmailVerificationTokenEntityTest`, `PasswordResetTokenEntityTest`, `SecureTokenGeneratorTest`, `JwtTokenServiceTest`, `RegisterUseCaseImplTest`, `VerifyEmailUseCaseImplTest`, `LoginUseCaseImplTest`, `RefreshTokenUseCaseImplTest`, `LogoutUseCaseImplTest`, `ListActiveSessionsUseCaseImplTest`, `RevokeSessionUseCaseImplTest`, `ForgotPasswordUseCaseImplTest`, `ResetPasswordUseCaseImplTest`, `JwtAuthenticationFilterTest`, `AuthControllerTest`, `SessionControllerTest`
- **Infrastructure & RBAC**: `InMemoryRateLimiterTest`, `RateLimitFilterTest`, `SessionActivityServiceTest`, `AccountRoleEntityTest`, `PermissionEntityTest`, `RoleEntityTest`, `RolePermissionEntityTest`, `RbacExceptionsTest`, và các test nền tảng (`ApiResponseTest`, `GlobalExceptionHandlerTest`, `InputSanitizerTest`,...).

Lệnh chạy kiểm thử:
```bash
rtk test mvn test -f intelli-hire-auth/pom.xml
```

---

## 3. Kế Hoạch Tiếp Theo (Sprint 3 & Phân Hệ Tiếp Theo)

1. **Sprint 2 Hoàn thành (Backend 100%)**:
   - [x] `UserProfile`: xem/sửa hồ sơ (`/v1/profiles/me`)
   - [x] `Account`: đổi mật khẩu, xóa tài khoản (`/v1/accounts/me`)
   - [x] `Admin Accounts`: quản lý tài khoản người dùng (`/v1/admin/accounts`)
   - [x] `Admin Roles`: CRUD roles (`/v1/admin/roles`)
   - [x] `Admin Permissions`: danh mục quyền (`/v1/admin/permissions`)
2. **Frontend Sprint 2 (Nếu triển khai UI)**:
   - [ ] Màn hình Quản lý tài khoản (Account settings, đổi mật khẩu)
   - [ ] Màn hình Quên mật khẩu / Reset mật khẩu
   - [ ] Màn hình Admin (Quản lý Account, Roles, Permissions)
3. **Sprint 3 (OAuth + Gateway) - ĐÃ HOÀN THÀNH 100% (Backend)**:
   - [x] Google / GitHub OAuth callback handling (`/v1/oauth/**`)
   - [x] Spring Cloud Gateway routing & JWT token validation (`intelli-hire-gateway`)
   - [x] Eureka Service Discovery registration (`intelli-hire-eureka-service` + `docs/EUREKA_REGISTRATION_GUIDE.md`)
