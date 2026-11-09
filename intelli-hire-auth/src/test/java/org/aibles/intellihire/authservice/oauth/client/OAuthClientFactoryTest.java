package org.aibles.intellihire.authservice.oauth.client;

import org.aibles.intellihire.authservice.oauth.domain.OAuthProviderNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OAuthClientFactoryTest {

    @Mock
    private OAuthClient googleClient;

    @Mock
    private OAuthClient githubClient;

    private OAuthClientFactory factory;

    @BeforeEach
    void setUp() {
        when(googleClient.getProviderCode()).thenReturn("google");
        when(githubClient.getProviderCode()).thenReturn("github");
        factory = new OAuthClientFactory(List.of(googleClient, githubClient));
    }

    @Test
    @DisplayName("Should return correct client case-insensitively")
    void shouldReturnCorrectClient() {
        assertThat(factory.getClient("google")).isSameAs(googleClient);
        assertThat(factory.getClient("GOOGLE")).isSameAs(googleClient);
        assertThat(factory.getClient("github")).isSameAs(githubClient);
        assertThat(factory.hasClient("google")).isTrue();
        assertThat(factory.hasClient("unknown")).isFalse();
    }

    @Test
    @DisplayName("Should throw OAuthProviderNotFoundException for unknown or null provider")
    void shouldThrowWhenProviderUnknown() {
        assertThatThrownBy(() -> factory.getClient("unknown"))
                .isInstanceOf(OAuthProviderNotFoundException.class);
        assertThatThrownBy(() -> factory.getClient(null))
                .isInstanceOf(OAuthProviderNotFoundException.class);
    }
}
