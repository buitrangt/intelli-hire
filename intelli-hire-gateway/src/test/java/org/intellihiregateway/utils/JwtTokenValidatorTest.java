package org.aibles.intellihiregateway.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.aibles.intellihiregateway.config.properties.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenValidatorTest {

    private static final String TEST_SECRET = "super-secret-key-that-is-at-least-256-bits-long-for-testing-purposes-123456";

    private JwtTokenValidator validator;
    private SecretKey signingKey;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(TEST_SECRET);

        validator = new JwtTokenValidator(properties);
        validator.init();

        signingKey = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Should validate valid JWT token and extract claims accurately")
    void shouldValidateAndExtractClaims() {
        String token = Jwts.builder()
                .subject("account-42")
                .claim("username", "johndoe")
                .claim("roles", List.of("ROLE_USER", "ROLE_ADMIN"))
                .expiration(new Date(System.currentTimeMillis() + 60000))
                .signWith(signingKey)
                .compact();

        assertThat(validator.validate(token)).isTrue();

        Claims claims = validator.parseClaims(token);
        assertThat(validator.extractUserId(claims)).isEqualTo("account-42");
        assertThat(validator.extractUsername(claims)).isEqualTo("johndoe");
        assertThat(validator.extractRoles(claims)).contains("ROLE_USER", "ROLE_ADMIN");
    }

    @Test
    @DisplayName("Should fail validation for expired token")
    void shouldFailForExpiredToken() {
        String token = Jwts.builder()
                .subject("account-42")
                .expiration(new Date(System.currentTimeMillis() - 60000))
                .signWith(signingKey)
                .compact();

        assertThat(validator.validate(token)).isFalse();
    }

    @Test
    @DisplayName("Should fail validation for token signed with different key")
    void shouldFailForTamperedToken() {
        SecretKey otherKey = Keys.hmacShaKeyFor("different-super-secret-key-that-is-also-long-enough-3456789".getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .subject("account-42")
                .expiration(new Date(System.currentTimeMillis() + 60000))
                .signWith(otherKey)
                .compact();

        assertThat(validator.validate(token)).isFalse();
    }
}
