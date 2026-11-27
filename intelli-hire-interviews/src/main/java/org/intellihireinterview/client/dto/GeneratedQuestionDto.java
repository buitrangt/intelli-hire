package org.intellihireinterview.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One question from POST /questions/generate; questionId is the bank id, null for an AI-written question.
 * Explicit names: this service's mapper is SNAKE_CASE but question-service answers camelCase.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GeneratedQuestionDto(@JsonProperty("questionText") String questionText,
                                   @JsonProperty("questionId") String questionId,
                                   @JsonProperty("skill") String skill,
                                   @JsonProperty("topicName") String topicName) {
}
