package org.aibles.intellihireresume.service.ai.impl;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.config.AiProperties;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.service.ai.AiProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Calls OpenRouter's OpenAI-compatible chat API. Retry policy:
 * 401/403 never (bad key), 429 waits Retry-After, 5xx and timeouts back off 2s, 4s, 8s.
 */
@Slf4j
public class OpenRouterProvider implements AiProvider {

    /** Waits between retries; tests pass a no-op so they do not really sleep. */
    @FunctionalInterface
    public interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }

    private static final long MAX_RETRY_AFTER_MS = 30_000;

    private final RestClient restClient;
    private final AiProperties.OpenRouter props;
    private final Sleeper sleeper;

    public OpenRouterProvider(RestClient restClient, AiProperties.OpenRouter props, Sleeper sleeper) {
        this.restClient = restClient;
        this.props = props;
        this.sleeper = sleeper;
    }

    @Override
    public String completeJson(String systemPrompt, String userPrompt) {
        if (!props.hasApiKey()) {
            throw new BaseException(ErrorCode.AI_001);
        }
        Map<String, Object> body = Map.of(
                "model", props.model(),
                "temperature", 0.2,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)));

        for (int attempt = 0; ; attempt++) {
            try {
                JsonNode response = restClient.post()
                        .uri("/chat/completions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + props.apiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(JsonNode.class);
                return extractContent(response);
            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();
                boolean retryable = status == 429 || status >= 500;
                if (!retryable || attempt >= props.maxRetries()) {
                    log.error("OpenRouter call failed with HTTP {} (attempt {}): {}", status, attempt + 1, shorten(e.getResponseBodyAsString()));
                    throw new BaseException(ErrorCode.AI_002);
                }
                waitBeforeRetry(status == 429 ? retryAfterMillis(e, attempt) : backoffMillis(attempt));
            } catch (ResourceAccessException e) {
                if (attempt >= props.maxRetries()) {
                    log.error("OpenRouter unreachable after {} attempts: {}", attempt + 1, e.getMessage());
                    throw new BaseException(ErrorCode.AI_002);
                }
                waitBeforeRetry(backoffMillis(attempt));
            }
        }
    }

    /** choices[0].message.content, without the ```json fences some models still add. */
    private String extractContent(JsonNode response) {
        JsonNode content = response == null ? null : response.path("choices").path(0).path("message").path("content");
        if (content == null || !content.isTextual() || content.asText().isBlank()) {
            throw new BaseException(ErrorCode.AI_003);
        }
        String text = content.asText().strip();
        if (text.startsWith("```")) {
            text = text.replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "");
        }
        return text;
    }

    static long backoffMillis(int attempt) {
        return 2_000L << attempt; // 2s, 4s, 8s
    }

    private long retryAfterMillis(RestClientResponseException e, int attempt) {
        String header = e.getResponseHeaders() == null ? null : e.getResponseHeaders().getFirst(HttpHeaders.RETRY_AFTER);
        try {
            return Math.min(Long.parseLong(header.trim()) * 1000, MAX_RETRY_AFTER_MS);
        } catch (RuntimeException notANumber) {
            return backoffMillis(attempt);
        }
    }

    private void waitBeforeRetry(long millis) {
        try {
            sleeper.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BaseException(ErrorCode.AI_002);
        }
    }

    private static String shorten(String text) {
        return text == null || text.length() <= 300 ? text : text.substring(0, 300) + "...";
    }
}
