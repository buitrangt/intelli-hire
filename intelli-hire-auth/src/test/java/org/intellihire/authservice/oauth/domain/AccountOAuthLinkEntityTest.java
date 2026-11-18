package org.aibles.intellihire.authservice.oauth.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class AccountOAuthLinkEntityTest {

    @Test
    @DisplayName("Should create AccountOAuthLinkEntity with correct fields and update timestamps")
    void shouldCreateAccountOAuthLinkEntity() {
        OAuthProviderEntity provider = new OAuthProviderEntity();
        provider.setId(1L);
        provider.setCode("github");

        AccountOAuthLinkEntity link = new AccountOAuthLinkEntity();
        link.setId(10L);
        link.setAccountId(100L);
        link.setProviderId(1L);
        link.setProviderUserId("gh-12345");
        link.setProviderEmail("dev@github.com");
        link.setProvider(provider);
        link.onCreate();

        assertThat(link.getId()).isEqualTo(10L);
        assertThat(link.getAccountId()).isEqualTo(100L);
        assertThat(link.getProviderId()).isEqualTo(1L);
        assertThat(link.getProviderUserId()).isEqualTo("gh-12345");
        assertThat(link.getProviderEmail()).isEqualTo("dev@github.com");
        assertThat(link.getProvider()).isEqualTo(provider);
        assertThat(link.getLinkedAt()).isNotNull();
        assertThat(link.getLastUsedAt()).isNotNull();

        Instant previousLastUsed = link.getLastUsedAt();
        link.updateLastUsedAt();
        assertThat(link.getLastUsedAt()).isAfterOrEqualTo(previousLastUsed);
    }
}
