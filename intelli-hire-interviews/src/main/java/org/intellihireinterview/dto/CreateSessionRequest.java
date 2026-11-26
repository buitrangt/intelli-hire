package org.intellihireinterview.dto;

import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

@Data
public class CreateSessionRequest {
    @NotBlank(message = "topic is required")
    private String topic;

    private String difficulty;

    /** Bank source: id of a topic from the Question Service; the picked questions belong to it. Optional. */
    private String topicId;

    /** Bank source: id of a difficulty level from the Question Service. Optional. */
    private String difficultyId;

    @Min(1) @Max(20)
    private Integer questionCount = 5;

    /** "bank" (default) or "resume" (AI questions from a CV, optionally with a JD analysis). */
    private String questionSource;

    private String resumeId;

    /** Optional, resume source only: a COMPLETED CV-vs-JD analysis of resumeId. */
    private String jdAnalysisId;

    private String questionType;

    private String language;

    private String difficultyName;

    @JsonIgnore
    public boolean isResumeSource() {
        return "resume".equalsIgnoreCase(questionSource);
    }

    @JsonIgnore
    @AssertTrue(message = "resume_id is required when question_source is resume")
    public boolean isResumeSourceValid() {
        return !isResumeSource() || (resumeId != null && !resumeId.isBlank());
    }
}
