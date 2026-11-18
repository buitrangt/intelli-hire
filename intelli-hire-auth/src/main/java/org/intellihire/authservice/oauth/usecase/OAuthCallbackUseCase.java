package org.intellihire.authservice.oauth.usecase;

import org.intellihire.authservice.auth.usecase.LoginUseCase;
import org.intellihire.authservice.oauth.usecase.command.OAuthCallbackCommand;

public interface OAuthCallbackUseCase {

    LoginUseCase.LoginResponse execute(OAuthCallbackCommand command);
}
