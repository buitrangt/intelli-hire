package org.intellihiregrading.service;

import org.intellihiregrading.dto.*;
import org.springframework.data.domain.Pageable;

public interface GradingService {

    GradingResponse grade(GradeRequest request);

    /** Grades one answer now. Idempotent per question; the session is completed later by {@link #grade}. */
    GradingResultResponse gradeAnswer(GradeAnswerRequest request);

    GradingResponse getById(String id);

    GradingResponse getBySessionId(String sessionId);

    PageResponse<GradingSummaryResponse> getHistoryByUserId(String userId, String status, Pageable pageable);

    PageResponse<GradingSummaryResponse> getAllGradings(Pageable pageable);
}
