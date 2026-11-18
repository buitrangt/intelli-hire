package org.aibles.intellihirequestion.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;
import org.aibles.intellihirequestion.entity.enums.QuestionType;

/**
 * POST /v1/questions/generate. Exactly one of resumeId (questions for a CV) or jdAnalysisId (practice questions
 * for a completed CV-vs-JD analysis) is required.
 */
@Data
public class GenerateQuestionsRequest {

    public static final int DEFAULT_COUNT = 8;

    @Size(max = 36)
    private String resumeId;

    @Size(max = 36)
    private String jdAnalysisId;

    /** 1-20, default 8. */
    @Min(1)
    @Max(20)
    private Integer count;

    /** Optional: every generated question gets this type. */
    private QuestionType questionType;

    /** Optional: a difficulty name from the catalogue (case-insensitive), e.g. "medium". */
    @Size(max = 50)
    private String difficultyName;

    /** ISO 639-1 language of the questions, default "en". */
    @Pattern(regexp = "^[a-zA-Z]{2}$", message = "must be a 2-letter language code")
    private String language;

    /** Optional skills or subjects to concentrate on. */
    @Size(max = 10)
    private List<@NotBlank @Size(max = 100) String> focusAreas;

    @JsonIgnore
    @AssertTrue(message = "exactly one of resumeId or jdAnalysisId is required")
    public boolean isSourceValid() {
        return hasText(resumeId) != hasText(jdAnalysisId);
    }

    public boolean forJdAnalysis() {
        return hasText(jdAnalysisId);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public int countOrDefault() {
        return count == null ? DEFAULT_COUNT : count;
    }

    public String languageOrDefault() {
        return language == null || language.isBlank() ? "en" : language.toLowerCase();
    }
}
