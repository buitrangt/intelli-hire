package org.aibles.intellihiregateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.aibles.intellihiregateway.config.properties.PublicPathsProperties;
import org.aibles.intellihiregateway.utils.JwtTokenValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtTokenValidator validator;

    @Mock
    private GatewayFilterChain filterChain;

    private PublicPathsProperties publicPathsProperties;
    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        publicPathsProperties = new PublicPathsProperties();
        publicPathsProperties.setPublicPaths(List.of(
                "/api/v1/auth/login",
                "/api/v1/auth/register",
                "/api/v1/oauth/**"
        ));
        filter = new JwtAuthenticationFilter(validator, publicPathsProperties);
        lenient().when(filterChain.filter(any())).thenReturn(Mono.empty());
    }

    @Test
    @DisplayName("Should pass public path without requiring Authorization header, and strip spoofed headers")
    void shouldPassPublicPath() {
        MockServerHttpRequest request = MockServerHttpRequest
                .post("/api/v1/auth/login")
                .header(JwtAuthenticationFilter.HEADER_USER_ID, "attacker-spoofed-id")
                .header(JwtAuthenticationFilter.HEADER_USER_ROLE, "ROLE_ADMIN")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, filterChain).block();

        ArgumentCaptor<ServerWebExchange> captor = ArgumentCaptor.forClass(ServerWebExchange.class);
        verify(filterChain).filter(captor.capture());

        ServerWebExchange captured = captor.getValue();
        assertThat(captured.getRequest().getHeaders().containsKey(JwtAuthenticationFilter.HEADER_USER_ID)).isFalse();
        assertThat(captured.getRequest().getHeaders().containsKey(JwtAuthenticationFilter.HEADER_USER_ROLE)).isFalse();
    }

    @Test
    @DisplayName("Should reject protected path when Authorization header is missing with 401")
    void shouldRejectMissingAuthHeader() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/resumes")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, filterChain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(filterChain, never()).filter(any());
    }

    @Test
    @DisplayName("Should reject protected path when token is invalid with 401")
    void shouldRejectInvalidToken() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/resumes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        when(validator.parseClaims("invalid-token")).thenThrow(new JwtException("Invalid token signature"));

        filter.filter(exchange, filterChain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(filterChain, never()).filter(any());
    }

    @Test
    @DisplayName("Should authenticate protected path with valid token and inject user headers")
    void shouldAuthenticateAndInjectHeaders() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/resumes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer valid-token")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        Claims claims = mock(Claims.class);
        when(validator.parseClaims("valid-token")).thenReturn(claims);
        when(validator.extractUserId(claims)).thenReturn("123");
        when(validator.extractUsername(claims)).thenReturn("alice");
        when(validator.extractRoles(claims)).thenReturn("ROLE_USER");

        filter.filter(exchange, filterChain).block();

        ArgumentCaptor<ServerWebExchange> captor = ArgumentCaptor.forClass(ServerWebExchange.class);
        verify(filterChain).filter(captor.capture());

        ServerWebExchange captured = captor.getValue();
        assertThat(captured.getRequest().getHeaders().getFirst(JwtAuthenticationFilter.HEADER_USER_ID)).isEqualTo("123");
        assertThat(captured.getRequest().getHeaders().getFirst(JwtAuthenticationFilter.HEADER_USER_NAME)).isEqualTo("alice");
        assertThat(captured.getRequest().getHeaders().getFirst(JwtAuthenticationFilter.HEADER_USER_ROLE)).isEqualTo("ROLE_USER");
    }
}
