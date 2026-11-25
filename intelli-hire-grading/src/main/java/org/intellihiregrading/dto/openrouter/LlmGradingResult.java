package org.intellihiregrading.dto.openrouter;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LlmGradingResult {
    private Double score;
    private String feedback;
    /** The model answer as plain text (the sections of {@link #evaluation} joined); null when none was sent. */
    private String sampleAnswer;
    /** Sub-scores, improvements, tips and the sectioned model answer; null when the model sent none. */
    private org.intellihiregrading.dto.AnswerEvaluation evaluation;
    private String model;
}
