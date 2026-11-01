package org.aibles.intellihiregateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.jsonwebtoken.Claims;
import org.aibles.intellihiregateway.config.properties.PublicPathsProperties;
import org.aibles.intellihiregateway.dto.GatewayErrorResponse;
import org.aibles.intellihiregateway.utils.JwtTokenValidator;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_ROLE = "X-User-Role";
    public static final String HEADER_USER_NAME = "X-User-Name";

    private static final List<String> DEFAULT_PUBLIC_PATTERNS = List.of(
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/actuator/**",
            "/webjars/**"
    );

    private final JwtTokenValidator jwtTokenValidator;
    private final PublicPathsProperties publicPathsProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // 1. Strip any client-supplied identity headers to prevent header spoofing
        ServerHttpRequest.Builder requestBuilder = request.mutate()
                .headers(httpHeaders -> {
                    httpHeaders.remove(HEADER_USER_ID);
                    httpHeaders.remove(HEADER_USER_ROLE);
                    httpHeaders.remove(HEADER_USER_NAME);
                });

        // 2. Check if the path is public
        if (isPublicPath(path)) {
            log.debug("Public path accessed: {}, forwarding without auth", path);
            return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
        }

        // 3. Extract and validate Bearer token
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Missing or invalid Authorization header for path: {}", path);
            return onError(exchange, "AUTH_4011", "Missing or invalid Authorization header", HttpStatus.UNAUTHORIZED);
        }

        String token = authHeader.substring(7).trim();
        Claims claims;
        try {
            claims = jwtTokenValidator.parseClaims(token);
        } catch (Exception e) {
            log.warn("Failed to validate JWT token for path {}: {}", path, e.getMessage());
            return onError(exchange, "AUTH_4012", "Invalid or expired token", HttpStatus.UNAUTHORIZED);
        }

        // 4. Inject trusted downstream identity headers
        String userId = jwtTokenValidator.extractUserId(claims);
        String username = jwtTokenValidator.extractUsername(claims);
        String roles = jwtTokenValidator.extractRoles(claims);

        requestBuilder
                .header(HEADER_USER_ID, userId != null ? userId : "")
                .header(HEADER_USER_ROLE, roles != null ? roles : "ROLE_USER")
                .header(HEADER_USER_NAME, username != null ? username : "");

        log.debug("Authenticated request for user {}: path={}, roles={}", userId, path, roles);

        return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
    }

    private boolean isPublicPath(String path) {
        for (String pattern : DEFAULT_PUBLIC_PATTERNS) {
            if (pathMatcher.match(pattern, path)) {
                return true;
            }
        }
        if (publicPathsProperties.getPublicPaths() != null) {
            for (String pattern : publicPathsProperties.getPublicPaths()) {
                if (pathMatcher.match(pattern, path)) {
                    return true;
                }
            }
        }
        return false;
    }

    private Mono<Void> onError(ServerWebExchange exchange, String code, String message, HttpStatus status) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        GatewayErrorResponse errorResponse = GatewayErrorResponse.builder()
                .code(code)
                .message(message)
                .status(status.value())
                .build();

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(errorResponse);
        } catch (JsonProcessingException e) {
            bytes = ("{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        }

        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
