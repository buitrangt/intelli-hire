package org.intellihire.authservice.rbac.domain;

import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;

public class RoleAlreadyAssignedException extends BaseException {

    public RoleAlreadyAssignedException() {
        super(ErrorCode.ROLE_ALREADY_ASSIGNED);
    }
}
