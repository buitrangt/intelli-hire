package org.intellihirequestion.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;
import org.intellihirequestion.entity.enums.QuestionType;

/** Body of POST / PUT /v1/questions and each item of POST /bulk. */
@Data
public class QuestionRequest {

    /** An existing topic; or leave it empty and give topicName. */
    @Size(max = 36)
    private String topicId;

    /** A topic typed by the user: the existing one with that name (any case) is used, else it is created. */
    @Size(max = 150)
    private String topicName;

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

    @AssertTrue(message = "topicId or topicName is required")
    public boolean isTopicGiven() {
        return (topicId != null && !topicId.isBlank()) || (topicName != null && !topicName.isBlank());
    }
}
