package org.aibles.intellihirequestion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from {@code application.ai.*}; key, base URL and model come from .env (same names as resume-service). */
@ConfigurationProperties(prefix = "application.ai")
public record AiProperties(String provider, OpenRouter openrouter) {

    public record OpenRouter(String apiKey, String model, String baseUrl, int timeoutSeconds, int maxRetries) {

        public boolean hasApiKey() {
            return apiKey != null && !apiKey.isBlank();
        }
    }
}
