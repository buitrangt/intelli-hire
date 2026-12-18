package org.intellihirequestion.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.intellihirequestion.entity.enums.QuestionStatus;

/** Admin PATCH /v1/admin/questions/{id}/moderation-status; rejectionReason is kept only for REJECTED. */
@Data
public class ModerationStatusRequest {

    @NotNull
    private QuestionStatus status;

    @Size(max = 2000)
    private String rejectionReason;
}
