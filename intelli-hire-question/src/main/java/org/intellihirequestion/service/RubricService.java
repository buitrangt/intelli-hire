package org.aibles.intellihirequestion.service;

import org.aibles.intellihirequestion.dto.request.RubricRequest;
import org.aibles.intellihirequestion.dto.response.RubricResponse;

public interface RubricService {

    /** QUE_007 when the question already has an active rubric; a soft-deleted one is reused. */
    RubricResponse create(String questionId, RubricRequest request);

    RubricResponse get(String questionId);

    RubricResponse update(String questionId, RubricRequest request);
}
