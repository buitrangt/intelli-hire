package org.aibles.intellihireresume.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from {@code application.ai.*}; the key and model come from .env. */
@ConfigurationProperties(prefix = "application.ai")
public record AiProperties(String provider, OpenRouter openrouter) {

    public record OpenRouter(String apiKey, String model, String baseUrl, int timeoutSeconds, int maxRetries) {

        public boolean hasApiKey() {
            return apiKey != null && !apiKey.isBlank();
        }
    }
}
