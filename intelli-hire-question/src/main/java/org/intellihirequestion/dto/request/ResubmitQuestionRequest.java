package org.intellihirequestion.dto.request;

import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;
import org.intellihirequestion.entity.enums.QuestionType;

/**
 * Optional body of the owner's PATCH /v1/questions/{id}/moderation-status: lets the owner fix a REJECTED
 * question while sending it back to PENDING. Null fields keep their current value.
 */
@Data
public class ResubmitQuestionRequest {

    @Size(max = 36)
    private String topicId;

    /** A typed topic; wins over topicId when both are given. */
    @Size(max = 150)
    private String topicName;

    @Size(max = 36)
    private String difficultyId;

    @Size(min = 1, max = 5000)
    private String questionText;

    private QuestionType questionType;

    @Size(max = 20)
    private List<String> tagIds;
}
