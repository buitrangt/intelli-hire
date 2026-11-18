package org.intellihire.authservice.oauth.usecase;

import org.intellihire.authservice.oauth.domain.AccountOAuthLinkEntity;

import java.util.List;

public interface GetLinkedOAuthProvidersUseCase {

    List<AccountOAuthLinkEntity> execute(Long accountId);
}
