package org.intellihireinterview.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.intellihireinterview.client.dto.GeneratedQuestionDto;
import org.intellihireinterview.client.dto.QuestionDto;
import org.intellihireinterview.exception.ErrorCode;
import org.intellihireinterview.exception.QuestionGenerationException;
import reactor.netty.http.client.HttpClientRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class QuestionServiceClient {

    /**
     * AI generation takes far longer than the 5s bank lookup the shared client is tuned for. question-service may
     * retry the AI a few times before it falls back to the bank, so this must outlast that.
     */
    @org.springframework.beans.factory.annotation.Value("${question-service.generate-timeout:PT4M30S}")
    private Duration generateTimeout = Duration.ofSeconds(60);

    static final String AI_UNAVAILABLE_MESSAGE =
        "Dịch vụ AI đang quá tải nên chưa sinh được câu hỏi theo CV/JD của bạn. Vui lòng thử lại sau ít phút.";

    private final WebClient questionWebClient;
    private final ObjectMapper objectMapper;

    public List<QuestionDto> getRandomQuestions(String topicId, String difficultyId, int count) {
        return getRandomQuestions(topicId, difficultyId, null, count);
    }

    /** {@code type} is a Question Service question type (technical, behavioral, coding); null/blank means any. */
    @SuppressWarnings("unchecked")
    public List<QuestionDto> getRandomQuestions(String topicId, String difficultyId, String type, int count) {
        try {
            Map<String, Object> response = questionWebClient.get()
                .uri(uriBuilder -> {
                    var builder = uriBuilder
                        .path("/api/v1/questions/random")
                        .queryParam("count", count);
                    if (topicId != null && !topicId.isBlank()) {
                        builder = builder.queryParam("topic_id", topicId);
                    }
                    if (difficultyId != null && !difficultyId.isBlank()) {
                        builder = builder.queryParam("difficulty_id", difficultyId);
                    }
                    if (type != null && !type.isBlank()) {
                        builder = builder.queryParam("type", type);
                    }
                    return builder.build();
                })
                .retrieve()
                .bodyToMono(Map.class)
                .timeout(Duration.ofSeconds(5))
                .block();

            if (response == null || !Boolean.TRUE.equals(response.get("success"))) {
                log.warn("Question Service returned unsuccessful response for topicId={}", topicId);
                return Collections.emptyList();
            }

            List<Map<String, Object>> raw = (List<Map<String, Object>>) response.get("data");
            if (raw == null) {
                log.warn("Question Service returned null data for topicId={}", topicId);
                return Collections.emptyList();
            }

            return raw.stream()
                .map(m -> objectMapper.convertValue(m, QuestionDto.class))
                .toList();

        } catch (WebClientResponseException e) {
            log.warn("Question Service returned HTTP {} for topicId={}: {}",
                     e.getStatusCode(), topicId, e.getMessage());
            return Collections.emptyList();
        } catch (Exception e) {
            log.warn("Failed to fetch questions from Question Service for topicId={}: {}",
                     topicId, e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * POST /api/v1/questions/generate. Sends jdAnalysisId when given (the analysis already contains the CV),
     * otherwise resumeId; never both. Null/blank optional values are left out of the body.
     *
     * @throws QuestionGenerationException on any failure or an empty answer; the service's own message is kept when it sent one
     */
    @SuppressWarnings("unchecked")
    public List<GeneratedQuestionDto> generateQuestions(String userId, String resumeId, String jdAnalysisId,
                                                        int count, String questionType, String difficultyName,
                                                        String language) {
        var body = new LinkedHashMap<String, Object>();
        if (jdAnalysisId != null && !jdAnalysisId.isBlank()) {
            body.put("jdAnalysisId", jdAnalysisId);
        } else {
            body.put("resumeId", resumeId);
        }
        body.put("count", count);
        putIfText(body, "questionType", questionType);
        putIfText(body, "difficultyName", difficultyName);
        putIfText(body, "language", language);

        Map<String, Object> response;
        try {
            response = questionWebClient.post()
                .uri("/api/v1/questions/generate")
                .header("X-User-Id", userId)
                .httpRequest(request -> {
                    if (request.getNativeRequest() instanceof HttpClientRequest nativeRequest) {
                        nativeRequest.responseTimeout(generateTimeout);
                    }
                })
                .bodyValue(body)
                .retrieve()
                .bodyToMono(Map.class)
                .timeout(generateTimeout)
                .block();
        } catch (WebClientResponseException e) {
            log.warn("Question Service answered HTTP {} to generate: {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new QuestionGenerationException(serviceMessage(e.getResponseBodyAsString()));
        } catch (Exception e) {
            log.warn("Question generation failed: {}", e.getMessage());
            throw new QuestionGenerationException(ErrorCode.INT_005.getMessage());
        }

        if (response == null || !Boolean.TRUE.equals(response.get("success"))
                || !(response.get("data") instanceof List<?> raw) || raw.isEmpty()) {
            throw new QuestionGenerationException(ErrorCode.INT_005.getMessage());
        }
        // question-service answers with generic bank questions (fallback=true) when its AI provider fails;
        // those do not follow the CV/JD, so no session is made from them.
        if (((List<Map<String, Object>>) raw).stream().anyMatch(m -> Boolean.TRUE.equals(m.get("fallback")))) {
            log.warn("Question Service fell back to bank questions (AI unavailable) for resume {}", resumeId);
            throw new QuestionGenerationException(AI_UNAVAILABLE_MESSAGE);
        }
        var questions = ((List<Map<String, Object>>) raw).stream()
            .map(m -> objectMapper.convertValue(m, GeneratedQuestionDto.class))
            .filter(q -> q.questionText() != null && !q.questionText().isBlank())
            .toList();
        if (questions.isEmpty()) {
            throw new QuestionGenerationException(ErrorCode.INT_005.getMessage());
        }
        return questions;
    }

    private static void putIfText(Map<String, Object> body, String key, String value) {
        if (value != null && !value.isBlank()) {
            body.put(key, value);
        }
    }

    /** question-service's error body message (top-level "message", or errors[0].message), else a generic message. */
    private String serviceMessage(String responseBody) {
        try {
            var tree = objectMapper.readTree(responseBody);
            for (var message : new com.fasterxml.jackson.databind.JsonNode[] {
                    tree.path("message"), tree.path("errors").path(0).path("message")}) {
                if (message.isTextual() && !message.asText().isBlank()) {
                    return message.asText();
                }
            }
        } catch (Exception ignored) {
            // not JSON: fall through to the generic message
        }
        return ErrorCode.INT_005.getMessage();
    }
}
