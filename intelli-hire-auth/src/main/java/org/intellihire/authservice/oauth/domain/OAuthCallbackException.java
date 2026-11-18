package org.intellihire.authservice.oauth.domain;

import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;

public class OAuthCallbackException extends BaseException {

    public OAuthCallbackException(String message) {
        super(ErrorCode.OAUTH_CALLBACK_ERROR, message);
    }
}
