package org.intellihireinterview.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Asks the Grading Service to grade one answer right away, so the candidate sees the result before the next question. */
@Slf4j
@Component
public class GradingClient {

    /**
     * The grade shown to the candidate. {@code sampleAnswer} (plain text) and {@code evaluation} (headline, sub-scores,
     * improvements, tips, sectioned model answer; snake_case keys as the Grading Service sent them) may be null.
     */
    public record AnswerFeedback(double score, double maxScore, String feedback, String sampleAnswer,
                                 Map<String, Object> evaluation) {
    }

    private final WebClient gradingWebClient;

    public GradingClient(@Qualifier("gradingWebClient") WebClient gradingWebClient) {
        this.gradingWebClient = gradingWebClient;
    }

    /**
     * POST /api/v1/gradings/answer. Empty when the answer could not be graded (the interview goes on and the
     * Grading Service grades it again when the session ends). Grading-service fields are snake_case.
     */
    @SuppressWarnings("unchecked")
    public Optional<AnswerFeedback> gradeAnswer(String userId, Long sessionId, String topic, String language,
                                                int totalQuestions, String questionId, String questionText,
                                                String skillName, String answerText) {
        var body = new LinkedHashMap<String, Object>();
        body.put("session_id", String.valueOf(sessionId));
        body.put("user_id", userId);
        if (topic != null) body.put("topic", topic);
        if (language != null && !language.isBlank()) body.put("language", language);
        body.put("total_questions", totalQuestions);
        body.put("question_id", questionId);
        body.put("question_text", questionText);
        if (skillName != null && !skillName.isBlank()) body.put("skill_name", skillName);
        body.put("answer_text", answerText);

        try {
            Map<String, Object> response = gradingWebClient.post()
                .uri("/api/v1/gradings/answer")
                .bodyValue(body)
                .retrieve()
                .bodyToMono(Map.class)
                .block();

            if (response == null || !Boolean.TRUE.equals(response.get("success"))
                || !(response.get("data") instanceof Map<?, ?> data)) {
                log.warn("Grading Service gave no grade for session {} question {}", sessionId, questionId);
                return Optional.empty();
            }
            var score = data.get("score");
            if (!(score instanceof Number)) {
                return Optional.empty();
            }
            var max = data.get("max_score") instanceof Number n ? n.doubleValue() : 10.0;
            var feedback = data.get("feedback") instanceof String f ? f : "";
            var sample = data.get("sample_answer") instanceof String s && !s.isBlank() ? s : null;
            @SuppressWarnings("unchecked")
            var evaluation = data.get("evaluation") instanceof Map<?, ?> e ? (Map<String, Object>) e : null;
            return Optional.of(new AnswerFeedback(((Number) score).doubleValue(), max, feedback, sample, evaluation));
        } catch (Exception e) {
            log.warn("Could not grade session {} question {}: {}", sessionId, questionId, e.getMessage());
            return Optional.empty();
        }
    }
}
