package org.aibles.intellihirequestion.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;
import org.aibles.intellihirequestion.entity.enums.QuestionType;

/** POST /v1/questions/generate. */
@Data
public class GenerateQuestionsRequest {

    public static final int DEFAULT_COUNT = 8;

    @NotBlank
    @Size(max = 36)
    private String resumeId;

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

    public int countOrDefault() {
        return count == null ? DEFAULT_COUNT : count;
    }

    public String languageOrDefault() {
        return language == null || language.isBlank() ? "en" : language.toLowerCase();
    }
}
