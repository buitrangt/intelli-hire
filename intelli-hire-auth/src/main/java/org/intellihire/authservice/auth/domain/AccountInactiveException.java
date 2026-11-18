package org.intellihire.authservice.auth.domain;

import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;

public class AccountInactiveException extends BaseException {

    public AccountInactiveException() {
        super(ErrorCode.ACCOUNT_INACTIVE);
    }
}
