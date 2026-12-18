package org.intellihire.authservice.oauth.usecase;

import org.intellihire.authservice.oauth.domain.OAuthProviderEntity;

import java.util.List;

public interface GetOAuthProvidersUseCase {

    List<OAuthProviderEntity> execute();
}
