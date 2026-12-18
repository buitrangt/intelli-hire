package org.intellihire.authservice.oauth.usecase;

import org.intellihire.authservice.oauth.adapter.repository.AccountOAuthLinkRepository;
import org.intellihire.authservice.oauth.adapter.repository.OAuthProviderRepository;
import org.intellihire.authservice.oauth.client.OAuthClient;
import org.intellihire.authservice.oauth.client.OAuthClientFactory;
import org.intellihire.authservice.oauth.domain.*;
import org.intellihire.authservice.oauth.usecase.command.LinkOAuthProviderCommand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LinkOAuthProviderUseCaseImplTest {

    @Mock
    private OAuthProviderRepository providerRepository;

    @Mock
    private AccountOAuthLinkRepository linkRepository;

    @Mock
    private OAuthClientFactory clientFactory;

    @Mock
    private OAuthClient client;

    @InjectMocks
    private LinkOAuthProviderUseCaseImpl useCase;

    @Test
    @DisplayName("Should successfully link OAuth provider to account")
    void shouldLinkOAuthProviderSuccessfully() {
        OAuthProviderEntity provider = new OAuthProviderEntity();
        provider.setId(1L);
        provider.setCode("google");
        provider.setIsActive(true);

        when(providerRepository.findByCode("google")).thenReturn(Optional.of(provider));
        when(linkRepository.existsByAccountIdAndProviderId(10L, 1L)).thenReturn(false);
        when(clientFactory.getClient("google")).thenReturn(client);
        when(client.exchangeCodeForUserInfo("auth-code")).thenReturn(
                new OAuthUserInfo("google-user-1", "user@gmail.com", "User", null)
        );
        when(linkRepository.findByProviderIdAndProviderUserId(1L, "google-user-1")).thenReturn(Optional.empty());

        useCase.execute(new LinkOAuthProviderCommand(10L, "google", "auth-code"));

        verify(linkRepository, times(1)).save(any(AccountOAuthLinkEntity.class));
    }

    @Test
    @DisplayName("Should throw OAuthLinkAlreadyExistsException when already linked to same account")
    void shouldThrowWhenAlreadyLinkedToAccount() {
        OAuthProviderEntity provider = new OAuthProviderEntity();
        provider.setId(1L);
        provider.setCode("google");
        provider.setIsActive(true);

        when(providerRepository.findByCode("google")).thenReturn(Optional.of(provider));
        when(linkRepository.existsByAccountIdAndProviderId(10L, 1L)).thenReturn(true);

        assertThatThrownBy(() -> useCase.execute(new LinkOAuthProviderCommand(10L, "google", "auth-code")))
                .isInstanceOf(OAuthLinkAlreadyExistsException.class);
    }

    @Test
    @DisplayName("Should report that the selected OAuth account belongs to another IntelliHire account")
    void shouldThrowWhenLinkedToAnotherUser() {
        OAuthProviderEntity provider = new OAuthProviderEntity();
        provider.setId(1L);
        provider.setCode("google");
        provider.setIsActive(true);

        when(providerRepository.findByCode("google")).thenReturn(Optional.of(provider));
        when(linkRepository.existsByAccountIdAndProviderId(10L, 1L)).thenReturn(false);
        when(clientFactory.getClient("google")).thenReturn(client);
        when(client.exchangeCodeForUserInfo("auth-code")).thenReturn(
                new OAuthUserInfo("google-user-1", "user@gmail.com", "User", null)
        );
        AccountOAuthLinkEntity existingLink = new AccountOAuthLinkEntity();
        existingLink.setAccountId(20L);
        when(linkRepository.findByProviderIdAndProviderUserId(1L, "google-user-1"))
                .thenReturn(Optional.of(existingLink));

        assertThatThrownBy(() -> useCase.execute(new LinkOAuthProviderCommand(10L, "google", "auth-code")))
                .isInstanceOf(OAuthIdentityLinkedToAnotherAccountException.class)
                .hasMessage("Tài khoản bạn vừa chọn đã được liên kết với một tài khoản IntelliHire khác.");
        verify(linkRepository, never()).save(any(AccountOAuthLinkEntity.class));
    }
}
