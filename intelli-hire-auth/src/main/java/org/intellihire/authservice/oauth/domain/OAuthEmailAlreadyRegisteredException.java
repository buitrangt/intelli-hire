package org.intellihire.authservice.oauth.domain;

import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;

public class OAuthEmailAlreadyRegisteredException extends BaseException {

    public OAuthEmailAlreadyRegisteredException() {
        super(ErrorCode.OAUTH_EMAIL_ALREADY_REGISTERED);
    }
}
