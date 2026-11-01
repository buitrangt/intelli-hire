package org.aibles.intellihire.authservice.oauth.usecase;

import org.aibles.intellihire.authservice.oauth.adapter.repository.AccountOAuthLinkRepository;
import org.aibles.intellihire.authservice.oauth.adapter.repository.OAuthProviderRepository;
import org.aibles.intellihire.authservice.oauth.domain.OAuthLinkNotFoundException;
import org.aibles.intellihire.authservice.oauth.domain.OAuthProviderEntity;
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

    @InjectMocks
    private UnlinkOAuthProviderUseCaseImpl useCase;

    @Test
    @DisplayName("Should unlink OAuth provider when link exists")
    void shouldUnlinkProviderSuccessfully() {
        OAuthProviderEntity provider = new OAuthProviderEntity();
        provider.setId(2L);
        provider.setCode("github");

        when(providerRepository.findByCode("github")).thenReturn(Optional.of(provider));
        when(linkRepository.existsByAccountIdAndProviderId(20L, 2L)).thenReturn(true);

        useCase.execute(20L, "github");

        verify(linkRepository, times(1)).deleteByAccountIdAndProviderId(20L, 2L);
    }

    @Test
    @DisplayName("Should throw OAuthLinkNotFoundException when link does not exist")
    void shouldThrowWhenLinkNotFound() {
        OAuthProviderEntity provider = new OAuthProviderEntity();
        provider.setId(2L);
        provider.setCode("github");

        when(providerRepository.findByCode("github")).thenReturn(Optional.of(provider));
        when(linkRepository.existsByAccountIdAndProviderId(20L, 2L)).thenReturn(false);

        assertThatThrownBy(() -> useCase.execute(20L, "github"))
                .isInstanceOf(OAuthLinkNotFoundException.class);
    }
}
