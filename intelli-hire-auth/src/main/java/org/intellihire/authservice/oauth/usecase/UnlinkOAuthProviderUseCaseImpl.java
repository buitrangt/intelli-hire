package org.intellihire.authservice.oauth.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.domain.AccountNotFoundException;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.intellihire.authservice.oauth.adapter.repository.AccountOAuthLinkRepository;
import org.intellihire.authservice.oauth.adapter.repository.OAuthProviderRepository;
import org.intellihire.authservice.oauth.domain.OAuthLinkNotFoundException;
import org.intellihire.authservice.oauth.domain.OAuthProviderEntity;
import org.intellihire.authservice.oauth.domain.OAuthProviderNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UnlinkOAuthProviderUseCaseImpl implements UnlinkOAuthProviderUseCase {

    private final OAuthProviderRepository oAuthProviderRepository;
    private final AccountOAuthLinkRepository accountOAuthLinkRepository;

    private final AccountRepository accountRepository;

    @Override
    @Transactional
    public void execute(Long accountId, String providerCode) {
        log.debug("Unlinking OAuth provider {} from account {}", providerCode, accountId);

        // 1. Get provider
        OAuthProviderEntity provider = oAuthProviderRepository.findByCode(providerCode.toLowerCase())
                .orElseThrow(OAuthProviderNotFoundException::new);

        var account = accountRepository.findByIdForUpdate(accountId).orElseThrow(AccountNotFoundException::new);
        // Serialize changes that could remove the last usable login method.
        if (!accountOAuthLinkRepository.existsByAccountIdAndProviderId(accountId, provider.getId())) {
            throw new OAuthLinkNotFoundException();
        }

        boolean wouldLoseAccess = account.requiresEmailVerification() || (account.getPassword() == null &&
                !accountOAuthLinkRepository.existsByAccountIdAndProviderIdNotAndProvider_IsActiveTrue(
                        accountId, provider.getId()));
        if (wouldLoseAccess) {
            throw new BaseException(ErrorCode.OAUTH_LAST_LOGIN_METHOD);
        }

        // Delete the link only when another usable sign-in method remains.
        accountOAuthLinkRepository.deleteByAccountIdAndProviderId(accountId, provider.getId());

        log.info("Unlinked OAuth provider {} from account {}", providerCode, accountId);
    }
}
