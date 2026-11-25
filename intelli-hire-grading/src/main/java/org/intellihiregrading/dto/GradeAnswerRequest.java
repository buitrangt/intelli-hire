package org.intellihiregrading.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.*;
import lombok.*;

/** One answer to grade right away, while the interview is still running. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class GradeAnswerRequest {

    @NotBlank(message = "Session ID is required")
    private String sessionId;

    @NotBlank(message = "User ID is required")
    private String userId;

    private String topic;

    /** "en" or "vi": the language of the feedback; null means Vietnamese. */
    private String language;

    /** Questions in the interview; only used when this is the first answer of the session. */
    private Integer totalQuestions;

    @NotBlank(message = "Question ID is required")
    private String questionId;

    private String questionText;

    private String answerText;

    private String skillName;

    @Min(value = 1, message = "Max score must be >= 1")
    @Max(value = 100, message = "Max score must be <= 100")
    @Builder.Default
    private Double maxScore = 10.0;
}
