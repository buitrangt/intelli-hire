package org.aibles.intellihiregateway.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import java.net.InetSocketAddress;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterConfigTest {

    private KeyResolver keyResolver;

    @BeforeEach
    void setUp() {
        RateLimiterConfig config = new RateLimiterConfig();
        keyResolver = config.userKeyResolver();
    }

    @Test
    @DisplayName("Should resolve key by X-User-Id header when present")
    void shouldResolveByUserId() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/resumes")
                .header("X-User-Id", "user-123")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        String key = keyResolver.resolve(exchange).block();
        assertThat(key).isEqualTo("user:user-123");
    }

    @Test
    @DisplayName("Should resolve key by IP address when X-User-Id is absent")
    void shouldResolveByIp() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/auth/login")
                .remoteAddress(new InetSocketAddress("192.168.1.100", 8080))
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        String key = keyResolver.resolve(exchange).block();
        assertThat(key).isEqualTo("ip:192.168.1.100");
    }

    @Test
    @DisplayName("Should resolve to anonymous when neither user id nor IP is present")
    void shouldResolveToAnonymous() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/auth/login")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        String key = keyResolver.resolve(exchange).block();
        assertThat(key).isEqualTo("anonymous");
    }
}

