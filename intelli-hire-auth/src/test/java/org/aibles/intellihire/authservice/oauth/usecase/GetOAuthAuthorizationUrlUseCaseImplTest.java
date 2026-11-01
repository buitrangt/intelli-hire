package org.aibles.intellihire.authservice.oauth.usecase;

import org.aibles.intellihire.authservice.oauth.adapter.repository.OAuthProviderRepository;
import org.aibles.intellihire.authservice.oauth.client.OAuthClient;
import org.aibles.intellihire.authservice.oauth.client.OAuthClientFactory;
import org.aibles.intellihire.authservice.oauth.domain.OAuthProviderDisabledException;
import org.aibles.intellihire.authservice.oauth.domain.OAuthProviderEntity;
import org.aibles.intellihire.authservice.oauth.domain.OAuthProviderNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetOAuthAuthorizationUrlUseCaseImplTest {

    @Mock
    private OAuthProviderRepository providerRepository;

    @Mock
    private OAuthClientFactory clientFactory;

    @Mock
    private OAuthClient client;

    @InjectMocks
    private GetOAuthAuthorizationUrlUseCaseImpl useCase;

    @Test
    @DisplayName("Should return authorization URL when provider is active")
    void shouldReturnAuthUrl() {
        OAuthProviderEntity provider = new OAuthProviderEntity();
        provider.setCode("google");
        provider.setIsActive(true);

        when(providerRepository.findByCode("google")).thenReturn(Optional.of(provider));
        when(clientFactory.getClient("google")).thenReturn(client);
        when(client.getAuthorizationUrl("test-state")).thenReturn("https://google.com/auth?state=test-state");

        String url = useCase.execute("google", "test-state");

        assertThat(url).isEqualTo("https://google.com/auth?state=test-state");
    }

    @Test
    @DisplayName("Should throw OAuthProviderNotFoundException when provider does not exist")
    void shouldThrowWhenProviderNotFound() {
        when(providerRepository.findByCode("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute("unknown", "state"))
                .isInstanceOf(OAuthProviderNotFoundException.class);
    }

    @Test
    @DisplayName("Should throw OAuthProviderDisabledException when provider is inactive")
    void shouldThrowWhenProviderDisabled() {
        OAuthProviderEntity provider = new OAuthProviderEntity();
        provider.setCode("google");
        provider.setIsActive(false);

        when(providerRepository.findByCode("google")).thenReturn(Optional.of(provider));

        assertThatThrownBy(() -> useCase.execute("google", "state"))
                .isInstanceOf(OAuthProviderDisabledException.class);
    }
}
