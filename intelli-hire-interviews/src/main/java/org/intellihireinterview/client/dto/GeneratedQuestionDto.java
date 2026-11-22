package org.intellihireinterview.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** One question from POST /questions/generate; questionId is the bank id, null for an AI-written question. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GeneratedQuestionDto(String questionText, String questionId) {
}
