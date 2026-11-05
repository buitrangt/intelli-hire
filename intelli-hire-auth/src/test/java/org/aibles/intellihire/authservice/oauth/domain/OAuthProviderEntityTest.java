package org.aibles.intellihire.authservice.oauth.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class OAuthProviderEntityTest {

    @Test
    @DisplayName("Should create OAuthProviderEntity with correct fields and trigger onCreate")
    void shouldCreateProviderEntity() {
        OAuthProviderEntity provider = new OAuthProviderEntity();
        provider.setId(1L);
        provider.setCode("google");
        provider.setName("Google");
        provider.setIsActive(true);
        provider.setIconUrl("https://example.com/google.png");
        provider.onCreate();

        assertThat(provider.getId()).isEqualTo(1L);
        assertThat(provider.getCode()).isEqualTo("google");
        assertThat(provider.getName()).isEqualTo("Google");
        assertThat(provider.getIsActive()).isTrue();
        assertThat(provider.getIconUrl()).isEqualTo("https://example.com/google.png");
        assertThat(provider.getCreatedAt()).isNotNull().isBeforeOrEqualTo(Instant.now());
    }
}
