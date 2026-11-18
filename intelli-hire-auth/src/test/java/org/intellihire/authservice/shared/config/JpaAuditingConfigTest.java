package org.aibles.intellihire.authservice.shared.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JpaAuditingConfigTest {

    private final JpaAuditingConfig config = new JpaAuditingConfig();
    private final AuditorAware<?> auditorAware = config.auditorProvider();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        MDC.clear();
    }

    @Test
    @DisplayName("Should use numeric JWT account ID instead of the email authentication name")
    void shouldResolveFromSecurityContext() {
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(123L, "candidate@example.test", "candidate", Collections.emptyList())
        );

        assertThat(auditorAware.getCurrentAuditor().orElse(null)).isEqualTo(123L);
    }

    @Test
    @DisplayName("Should ignore client-supplied MDC userId without an authenticated principal")
    void shouldIgnoreMdcIdentity() {
        MDC.put("userId", "456");

        assertThat(auditorAware.getCurrentAuditor()).isEmpty();
    }

    @Test
    @DisplayName("Public requests should leave nullable numeric audit fields unset")
    void shouldLeaveAnonymousAuditUnset() {
        assertThat(auditorAware.getCurrentAuditor()).isEmpty();
    }

    @Test
    void shouldIgnoreAnonymousAuthentication() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "test-key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
        assertThat(auditorAware.getCurrentAuditor()).isEmpty();
    }

    @Test
    void shouldIgnoreUnauthenticatedJwt() {
        JwtAuthenticationToken authentication = new JwtAuthenticationToken(
                123L, "candidate@example.test", "candidate", Collections.emptyList());
        authentication.setAuthenticated(false);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        assertThat(auditorAware.getCurrentAuditor()).isEmpty();
    }
}
