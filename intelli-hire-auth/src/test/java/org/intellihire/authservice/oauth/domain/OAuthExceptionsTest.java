package org.aibles.intellihire.authservice.oauth.domain;

import org.aibles.intellihire.authservice.shared.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OAuthExceptionsTest {

    @Test
    @DisplayName("Should initialize OAuth exceptions with correct ErrorCodes")
    void shouldInitializeExceptionsWithCorrectCodes() {
        OAuthProviderNotFoundException ex1 = new OAuthProviderNotFoundException();
        assertThat(ex1.getErrorCode()).isEqualTo(ErrorCode.OAUTH_PROVIDER_NOT_FOUND);

        OAuthProviderDisabledException ex2 = new OAuthProviderDisabledException();
        assertThat(ex2.getErrorCode()).isEqualTo(ErrorCode.OAUTH_PROVIDER_DISABLED);

        OAuthLinkAlreadyExistsException ex3 = new OAuthLinkAlreadyExistsException();
        assertThat(ex3.getErrorCode()).isEqualTo(ErrorCode.OAUTH_LINK_ALREADY_EXISTS);

        OAuthLinkNotFoundException ex4 = new OAuthLinkNotFoundException();
        assertThat(ex4.getErrorCode()).isEqualTo(ErrorCode.OAUTH_LINK_NOT_FOUND);

        OAuthCallbackException ex5 = new OAuthCallbackException("Custom callback error");
        assertThat(ex5.getErrorCode()).isEqualTo(ErrorCode.OAUTH_CALLBACK_ERROR);
        assertThat(ex5.getMessage()).contains("Custom callback error");

        OAuthEmailAlreadyRegisteredException ex6 = new OAuthEmailAlreadyRegisteredException();
        assertThat(ex6.getErrorCode()).isEqualTo(ErrorCode.OAUTH_EMAIL_ALREADY_REGISTERED);
    }
}
