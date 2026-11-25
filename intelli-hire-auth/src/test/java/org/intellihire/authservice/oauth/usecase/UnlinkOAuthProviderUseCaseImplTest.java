package org.intellihire.authservice.oauth.usecase;

import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.oauth.adapter.repository.AccountOAuthLinkRepository;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.intellihire.authservice.oauth.adapter.repository.OAuthProviderRepository;
import org.intellihire.authservice.oauth.domain.OAuthLinkNotFoundException;
import org.intellihire.authservice.oauth.domain.OAuthProviderEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UnlinkOAuthProviderUseCaseImplTest {

    @Mock
    private OAuthProviderRepository providerRepository;

    @Mock
    private AccountOAuthLinkRepository linkRepository;

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private UnlinkOAuthProviderUseCaseImpl useCase;

    @Test
    @DisplayName("Should unlink OAuth provider when link exists")
    void shouldUnlinkProviderSuccessfully() {
        OAuthProviderEntity provider = new OAuthProviderEntity();
        provider.setId(2L);
        provider.setCode("github");

        when(accountRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(new AccountEntity()));
        when(providerRepository.findByCode("github")).thenReturn(Optional.of(provider));
        when(linkRepository.existsByAccountIdAndProviderId(20L, 2L)).thenReturn(true);

        when(linkRepository.existsByAccountIdAndProviderIdNotAndProvider_IsActiveTrue(20L, 2L)).thenReturn(true);

        useCase.execute(20L, "github");

        verify(linkRepository, times(1)).deleteByAccountIdAndProviderId(20L, 2L);
    }

    @Test
    @DisplayName("Should throw OAuthLinkNotFoundException when link does not exist")
    void shouldThrowWhenLinkNotFound() {
        OAuthProviderEntity provider = new OAuthProviderEntity();
        provider.setId(2L);
        provider.setCode("github");

        when(accountRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(new AccountEntity()));
        when(providerRepository.findByCode("github")).thenReturn(Optional.of(provider));
        when(linkRepository.existsByAccountIdAndProviderId(20L, 2L)).thenReturn(false);

        assertThatThrownBy(() -> useCase.execute(20L, "github"))
                .isInstanceOf(OAuthLinkNotFoundException.class);
    }

    @Test
    void rejectsRemovingTheLastMethodWhenTheAccountHasNoPassword() {
        OAuthProviderEntity provider = new OAuthProviderEntity();
        provider.setId(2L);
        when(providerRepository.findByCode("github")).thenReturn(Optional.of(provider));
        when(accountRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(new AccountEntity()));
        when(linkRepository.existsByAccountIdAndProviderId(20L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> useCase.execute(20L, "github"))
                .isInstanceOfSatisfying(BaseException.class,
                        error -> org.assertj.core.api.Assertions.assertThat(error.getErrorCode())
                                .isEqualTo(ErrorCode.OAUTH_LAST_LOGIN_METHOD));
        verify(linkRepository, never()).deleteByAccountIdAndProviderId(anyLong(), anyLong());
    }
}
