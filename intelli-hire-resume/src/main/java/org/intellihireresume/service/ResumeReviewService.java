package org.intellihireresume.service;

import org.intellihireresume.dto.response.ResumeReviewResponse;

public interface ResumeReviewService {

    ResumeReviewResponse get(String userId, String resumeId);

    /** Synchronous AI review of the parsed CV text (plus linked GitHub code); replaces the previous review. */
    ResumeReviewResponse generate(String userId, String resumeId);
}
