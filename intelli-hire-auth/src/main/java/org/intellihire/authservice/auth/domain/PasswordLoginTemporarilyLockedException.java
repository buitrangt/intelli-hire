package org.intellihire.authservice.auth.domain;

import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;

public class PasswordLoginTemporarilyLockedException extends BaseException {

    public PasswordLoginTemporarilyLockedException() {
        super(ErrorCode.PASSWORD_LOGIN_TEMPORARILY_LOCKED);
    }
}
