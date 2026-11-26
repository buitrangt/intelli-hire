package org.intellihire.authservice.oauth.domain;

import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;

public class OAuthIdentityLinkedToAnotherAccountException extends BaseException {

    public OAuthIdentityLinkedToAnotherAccountException() {
        super(ErrorCode.OAUTH_IDENTITY_LINKED_TO_ANOTHER_ACCOUNT);
    }
}
