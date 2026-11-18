package org.aibles.intellihireresume.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Bound from {@code application.github.*}. Reading the GitHub repos linked in a CV works without a token
 * (60 API calls/hour per server IP, 2 calls per repo); a token with no scopes raises that to 5000/hour.
 */
@ConfigurationProperties(prefix = "application.github")
public record GithubProperties(
        boolean enabled,
        String token,
        String apiUrl,
        String rawUrl,
        int maxRepos,
        int maxCharsPerRepo,
        int maxFileChars,
        int timeoutSeconds) {

    public boolean hasToken() {
        return token != null && !token.isBlank();
    }
}
