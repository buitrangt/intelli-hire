package org.intellihiregrading.utils;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

public class SecurityUtils {

    /** Administrator roles, as the gateway forwards them from the JWT. ROLE_ADMIN is kept for older callers. */
    private static final Set<String> ADMIN_ROLES = Set.of("ADMIN", "SUPER_ADMIN", "ROLE_ADMIN");

    /**
     * Whether the X-User-Role header names an administrator. The gateway joins every role of the user with commas
     * ("ADMIN,USER"), so the header is split, trimmed and each role must match exactly: "NOT_ADMIN" is not an admin.
     */
    public static boolean isAdmin(String roleHeader) {
        if (roleHeader == null || roleHeader.isBlank()) {
            return false;
        }
        return Arrays.stream(roleHeader.split(","))
                .map(role -> role.trim().toUpperCase(Locale.ROOT))
                .anyMatch(ADMIN_ROLES::contains);
    }

    public static String getCurrentUser() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            String userFromHeader = attributes.getRequest().getHeader("X-User-Name");
            return (userFromHeader != null) ? userFromHeader : "SYSTEM";
        }
        return "SYSTEM";
    }
}
