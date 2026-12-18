package org.intellihirequestion.service;

import org.intellihirequestion.dto.request.StudyArticleRequest;
import org.intellihirequestion.dto.response.PageResponse;
import org.intellihirequestion.dto.response.StudyArticleResponse;
import org.springframework.data.domain.Pageable;

public interface StudyArticleService {

    /** Active articles, optionally by topic and/or difficulty. */
    PageResponse<StudyArticleResponse> list(String topicId, String difficultyId, Pageable pageable);

    StudyArticleResponse get(String id);

    StudyArticleResponse create(StudyArticleRequest request);

    StudyArticleResponse update(String id, StudyArticleRequest request);

    /** Soft delete (is_active = false). */
    void delete(String id);
}
