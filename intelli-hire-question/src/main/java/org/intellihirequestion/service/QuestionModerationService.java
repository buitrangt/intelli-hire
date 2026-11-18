package org.aibles.intellihirequestion.service;

import org.aibles.intellihirequestion.dto.request.ModerationStatusRequest;
import org.aibles.intellihirequestion.dto.request.ResubmitQuestionRequest;
import org.aibles.intellihirequestion.dto.response.PageResponse;
import org.aibles.intellihirequestion.dto.response.QuestionResponse;
import org.aibles.intellihirequestion.specification.QuestionFilter;
import org.springframework.data.domain.Pageable;

/** Spec section 4: PENDING -> APPROVED | REJECTED, REJECTED -> PENDING (owner), APPROVED <-> ARCHIVED. */
public interface QuestionModerationService {

    /** The caller's own active questions, any status. */
    PageResponse<QuestionResponse> listSubmitted(String userId, Pageable pageable);

    /** Owner sends a REJECTED question back to PENDING: QUE_403 if not the owner, QUE_409 if not REJECTED. */
    QuestionResponse resubmit(String id, String userId, ResubmitQuestionRequest changes);

    /** Admin listing with any filter, including soft-deleted questions when active is null/false. */
    PageResponse<QuestionResponse> adminList(QuestionFilter filter, Pageable pageable);

    /** Admin view of any question, deleted or not. */
    QuestionResponse adminGet(String id);

    /** Admin may set any status; the rejection reason survives only on REJECTED. */
    QuestionResponse setStatus(String id, ModerationStatusRequest request);
}
