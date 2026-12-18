package org.intellihire.authservice.oauth.usecase;

import org.intellihire.authservice.oauth.usecase.command.LinkOAuthProviderCommand;

public interface LinkOAuthProviderUseCase {

    void execute(LinkOAuthProviderCommand command);
}
