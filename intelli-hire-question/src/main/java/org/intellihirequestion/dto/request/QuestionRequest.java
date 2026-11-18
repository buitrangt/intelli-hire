package org.aibles.intellihirequestion.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;
import org.aibles.intellihirequestion.entity.enums.QuestionType;

/** Body of POST / PUT /v1/questions and each item of POST /bulk. */
@Data
public class QuestionRequest {

    @NotBlank
    @Size(max = 36)
    private String topicId;

    @NotBlank
    @Size(max = 36)
    private String difficultyId;

    @NotBlank
    @Size(max = 5000)
    private String questionText;

    /** technical | behavioral | coding (case-insensitive). */
    @NotNull
    private QuestionType questionType;

    @Size(max = 20)
    private List<@NotBlank String> tagIds;

    /** Optional rubric created with the question; ignored by PUT (use PUT /{id}/rubric). */
    @Valid
    private RubricRequest rubric;
}
