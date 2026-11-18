package org.aibles.intellihirequestion.service;

import java.util.List;
import org.aibles.intellihirequestion.dto.request.QuestionRequest;
import org.aibles.intellihirequestion.dto.response.PageResponse;
import org.aibles.intellihirequestion.dto.response.QuestionResponse;
import org.aibles.intellihirequestion.specification.QuestionFilter;
import org.springframework.data.domain.Pageable;

public interface QuestionService {

    /** New question in PENDING, owned by the caller (submittedById = X-User-Id). */
    QuestionResponse create(QuestionRequest request, String userId, String userName);

    /** All-or-nothing import; every question enters as PENDING, owned by the importing admin. */
    List<QuestionResponse> bulkCreate(List<QuestionRequest> requests, String userId, String userName);

    /** Active question; a non-APPROVED one is visible only to its owner or an admin (else QUE_001). */
    QuestionResponse get(String id, String userId, String role);

    /** Admin update; replaces tags, keeps the moderation status. */
    QuestionResponse update(String id, QuestionRequest request);

    /** Soft delete of the question and its rubric. */
    void delete(String id);

    /** Non-admins only ever see APPROVED, active questions, whatever the filter says. */
    PageResponse<QuestionResponse> search(QuestionFilter filter, Pageable pageable, String role);

    /** APPROVED, active questions matching topic / difficulty (both optional). */
    long count(String topicId, String difficultyId);
}
