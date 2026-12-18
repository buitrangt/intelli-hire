package org.intellihireresume.service;

import org.intellihireresume.dto.response.CandidateProfileResponse;

public interface CandidateProfileService {

    /** Called by question service with the user's X-User-Id; PRF_001 until the CV has been parsed. */
    CandidateProfileResponse get(String userId, String resumeId);
}
