package org.aibles.intellihirequestion.utils;

import java.util.Locale;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;

/** Role checks on the X-User-Role header the gateway writes (e.g. "ADMIN", "ROLE_ADMIN,USER"). */
public final class SecurityUtils {

    private static final String ADMIN = "ADMIN";

    private SecurityUtils() {
    }

    public static boolean isAdmin(String role) {
        return role != null && role.toUpperCase(Locale.ROOT).contains(ADMIN);
    }

    /** Throws QUE_403 unless the role header contains ADMIN. */
    public static void requireAdmin(String role) {
        if (!isAdmin(role)) {
            throw new BaseException(ErrorCode.QUE_403);
        }
    }
}
