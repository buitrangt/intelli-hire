package org.intellihire.authservice.rbac.domain;

import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;

public class PermissionNotFoundException extends BaseException {

    public PermissionNotFoundException() {
        super(ErrorCode.PERMISSION_NOT_FOUND);
    }

    public PermissionNotFoundException(String details) {
        super(ErrorCode.PERMISSION_NOT_FOUND, details);
    }
}
