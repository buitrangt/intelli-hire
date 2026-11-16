package org.aibles.intellihirequestion.dto.response;

import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Data;
import org.aibles.intellihirequestion.entity.enums.QuestionStatus;
import org.aibles.intellihirequestion.entity.enums.QuestionType;

@Data
@Builder(toBuilder = true)
public class QuestionResponse {

    private String id;
    private String topicId;
    private String difficultyId;
    private String questionText;
    private QuestionType questionType;
    private boolean active;
    private QuestionStatus status;
    private String submittedBy;
    private String submittedById;
    private String rejectionReason;
    private List<TagResponse> tags;
    private Instant createdAt;
    private String createdBy;
    private Instant lastUpdatedAt;
    private String lastUpdatedBy;
}
