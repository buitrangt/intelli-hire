package org.intellihire.authservice.shared.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // Common Platform errors (COM_*)
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "COM_001", "Dữ liệu gửi lên không hợp lệ"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "COM_002", "Yêu cầu xác thực không hợp lệ hoặc thiếu thông tin"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "COM_003", "Không có quyền truy cập tài nguyên này"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "COM_004", "Không tìm thấy tài nguyên yêu cầu"),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "COM_500", "Đã xảy ra lỗi hệ thống nội bộ"),

    // General errors
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "GEN_9002", "Lỗi xác thực dữ liệu"),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "GEN_9003", "Không có quyền truy cập"),

    // Authentication errors (1000-1099)
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "AUTH_1001", "Email/tên đăng nhập hoặc mật khẩu không đúng"),
    ACCOUNT_LOCKED(HttpStatus.FORBIDDEN, "AUTH_1002", "Tài khoản đã bị khóa. Vui lòng liên hệ hỗ trợ hoặc chờ mở khóa"),
    EMAIL_NOT_VERIFIED(HttpStatus.FORBIDDEN, "AUTH_1004", "Email chưa được xác thực"),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "AUTH_1005", "Token không hợp lệ hoặc đã hết hạn"),
    REFRESH_TOKEN_NOT_FOUND(HttpStatus.UNAUTHORIZED, "AUTH_1006", "Không tìm thấy refresh token"),
    REFRESH_TOKEN_REVOKED(HttpStatus.UNAUTHORIZED, "AUTH_1007", "Refresh token đã bị thu hồi"),
    REFRESH_TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "AUTH_1008", "Refresh token đã hết hạn"),
    SESSION_INACTIVE(HttpStatus.UNAUTHORIZED, "AUTH_1009", "Phiên đã hết hạn do không hoạt động"),

    // Registration errors (1100-1199)
    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "AUTH_1101", "Tài khoản với email này đã tồn tại"),
    USERNAME_ALREADY_EXISTS(HttpStatus.CONFLICT, "AUTH_1102", "Tên đăng nhập đã được sử dụng"),
    WEAK_PASSWORD(HttpStatus.BAD_REQUEST, "AUTH_1103", "Mật khẩu không đáp ứng yêu cầu bảo mật"),

    // Password errors (1200-1299)
    PASSWORD_RESET_TOKEN_EXPIRED(HttpStatus.BAD_REQUEST, "AUTH_1201", "Token đặt lại mật khẩu đã hết hạn"),
    PASSWORD_RESET_TOKEN_INVALID(HttpStatus.BAD_REQUEST, "AUTH_1202", "Token đặt lại mật khẩu không hợp lệ"),
    PASSWORD_RESET_TOKEN_USED(HttpStatus.BAD_REQUEST, "AUTH_1203", "Token đặt lại mật khẩu đã được sử dụng"),
    PASSWORD_MISMATCH(HttpStatus.BAD_REQUEST, "AUTH_1204", "Mật khẩu mới và mật khẩu xác nhận không khớp"),
    SAME_PASSWORD(HttpStatus.BAD_REQUEST, "AUTH_1205", "Mật khẩu mới phải khác với mật khẩu hiện tại"),
    INCORRECT_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "AUTH_1206", "Mật khẩu hiện tại không đúng."),
    PASSWORD_LOGIN_TEMPORARILY_LOCKED(HttpStatus.TOO_MANY_REQUESTS, "AUTH_1207", "Bạn đã nhập sai mật khẩu quá nhiều lần. Vui lòng thử lại sau."),

    // Email verification errors (1300-1399)
    EMAIL_VERIFICATION_TOKEN_EXPIRED(HttpStatus.BAD_REQUEST, "AUTH_1301", "Token xác thực email đã hết hạn"),
    EMAIL_VERIFICATION_TOKEN_INVALID(HttpStatus.BAD_REQUEST, "AUTH_1302", "Token xác thực email không hợp lệ"),
    EMAIL_ALREADY_VERIFIED(HttpStatus.BAD_REQUEST, "AUTH_1303", "Email đã được xác thực"),

    // Account errors (2000-2099)
    ACCOUNT_NOT_FOUND(HttpStatus.NOT_FOUND, "ACCOUNT_2001", "Không tìm thấy tài khoản"),
    PROFILE_NOT_FOUND(HttpStatus.NOT_FOUND, "ACCOUNT_2002", "Không tìm thấy hồ sơ người dùng"),
    ACCOUNT_IDENTITY_CONFLICT(HttpStatus.CONFLICT, "ACCOUNT_2003", "Email hoặc tên đăng nhập đã được sử dụng"),
    ADMIN_ACCOUNT_PROTECTED(HttpStatus.CONFLICT, "ACCOUNT_2004", "Hãy dùng tài khoản quản trị khác và gỡ quyền Super Admin trước khi xóa tài khoản này"),
    ADMIN_OWN_ROLE_PROTECTED(HttpStatus.CONFLICT, "ACCOUNT_2005", "Bạn không thể tự gỡ vai trò Super Admin của mình"),

    // Role & Permission errors (3000-3099)
    ROLE_NOT_FOUND(HttpStatus.NOT_FOUND, "RBAC_3001", "Không tìm thấy vai trò"),
    PERMISSION_NOT_FOUND(HttpStatus.NOT_FOUND, "RBAC_3002", "Không tìm thấy quyền"),
    ROLE_ALREADY_ASSIGNED(HttpStatus.CONFLICT, "RBAC_3003", "Vai trò đã được gán cho tài khoản này"),
    CANNOT_DELETE_SYSTEM_ROLE(HttpStatus.BAD_REQUEST, "RBAC_3004", "Không thể xóa vai trò hệ thống"),
    ROLE_PERMISSIONS_PROTECTED(HttpStatus.CONFLICT, "RBAC_3005", "Bộ quyền SUPER_ADMIN được bảo vệ"),
    ROLE_PERMISSION_NOT_ASSIGNABLE(HttpStatus.BAD_REQUEST, "RBAC_3006", "Có quyền không thể gán cho vai trò này"),

    // OAuth errors (4000-4099)
    OAUTH_PROVIDER_NOT_FOUND(HttpStatus.NOT_FOUND, "OAUTH_4001", "Không tìm thấy nhà cung cấp OAuth"),
    OAUTH_PROVIDER_DISABLED(HttpStatus.BAD_REQUEST, "OAUTH_4002", "Nhà cung cấp OAuth đã bị vô hiệu hóa"),
    OAUTH_LINK_ALREADY_EXISTS(HttpStatus.CONFLICT, "OAUTH_4003", "Tài khoản IntelliHire của bạn đã liên kết với nhà cung cấp này."),
    OAUTH_LINK_NOT_FOUND(HttpStatus.NOT_FOUND, "OAUTH_4004", "Không tìm thấy liên kết OAuth"),
    OAUTH_CALLBACK_ERROR(HttpStatus.BAD_REQUEST, "OAUTH_4005", "Lỗi callback OAuth"),
    OAUTH_EMAIL_ALREADY_REGISTERED(HttpStatus.CONFLICT, "OAUTH_4006", "Email đã có tài khoản. Hãy đăng nhập bằng phương thức hiện tại và liên kết trong mục Bảo mật."),
    OAUTH_INVALID_STATE(HttpStatus.BAD_REQUEST, "OAUTH_4007", "Yêu cầu xác thực đã hết hạn hoặc không hợp lệ. Vui lòng thử lại."),
    OAUTH_LAST_LOGIN_METHOD(HttpStatus.CONFLICT, "OAUTH_4008", "Hãy đặt mật khẩu hoặc liên kết phương thức đăng nhập khác trước khi gỡ liên kết."),
    OAUTH_IDENTITY_LINKED_TO_ANOTHER_ACCOUNT(HttpStatus.CONFLICT, "OAUTH_4009", "Tài khoản bạn vừa chọn đã được liên kết với một tài khoản IntelliHire khác."),
    AVATAR_INVALID_IMAGE(HttpStatus.BAD_REQUEST, "ACCOUNT_2010", "Ảnh phải là JPEG hoặc PNG hợp lệ, tối đa 2 MB và 4096 × 4096 pixel."),
    AVATAR_STORAGE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "ACCOUNT_2011", "Không thể truy cập kho ảnh. Vui lòng thử lại."),
    AVATAR_NOT_FOUND(HttpStatus.NOT_FOUND, "ACCOUNT_2012", "Chưa có ảnh đại diện tải lên."),

    // Rate limiting (5000-5099)
    RATE_LIMIT_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "RATE_5001", "Quá nhiều yêu cầu. Vui lòng thử lại sau");

    private final HttpStatus httpStatus;
    private final String code;
    private final String message;
}
