package org.intellihirequestion.service;

import org.intellihirequestion.dto.request.ModerationStatusRequest;
import org.intellihirequestion.dto.request.ResubmitQuestionRequest;
import org.intellihirequestion.dto.response.PageResponse;
import org.intellihirequestion.dto.response.QuestionResponse;
import org.intellihirequestion.entity.enums.QuestionStatus;
import org.intellihirequestion.specification.QuestionFilter;
import org.springframework.data.domain.Pageable;

/** Spec section 4: PENDING -> APPROVED | REJECTED, REJECTED -> PENDING (owner), APPROVED <-> ARCHIVED. */
public interface QuestionModerationService {

    /** The caller's own active questions; {@code status} null = any status. */
    PageResponse<QuestionResponse> listSubmitted(String userId, QuestionStatus status, Pageable pageable);

    /** Owner deletes a PENDING or REJECTED question for good (rubric and tags cascade): QUE_403 / QUE_012. */
    void withdraw(String id, String userId);

    /** Owner sends a REJECTED question back to PENDING: QUE_403 if not the owner, QUE_409 if not REJECTED. */
    QuestionResponse resubmit(String id, String userId, ResubmitQuestionRequest changes);

    /** Admin listing with any filter, including soft-deleted questions when active is null/false. */
    PageResponse<QuestionResponse> adminList(QuestionFilter filter, Pageable pageable);

    /** Admin view of any question, deleted or not. */
    QuestionResponse adminGet(String id);

    /** Admin may set any status; the rejection reason survives only on REJECTED. */
    QuestionResponse setStatus(String id, ModerationStatusRequest request);
}
