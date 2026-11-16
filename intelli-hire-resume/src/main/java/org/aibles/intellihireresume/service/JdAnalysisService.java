package org.aibles.intellihireresume.service;

import java.util.List;
import org.aibles.intellihireresume.dto.response.JdAnalysisResponse;
import org.aibles.intellihireresume.dto.response.PracticeProfileResponse;

/**
 * CV-vs-JD analyses of the caller. Someone else's JD is JD_001, someone else's CV RES_001, someone else's
 * analysis JD_007: all 404, so ids cannot be probed.
 */
public interface JdAnalysisService {

    /** Queues an analysis (202). JD_002 when the JD is not PARSED, JD_005 when the CV has no text. */
    JdAnalysisResponse create(String userId, String jobDescriptionId, String resumeId);

    /** Newest first. */
    List<JdAnalysisResponse> listForJobDescription(String userId, String jobDescriptionId);

    JdAnalysisResponse get(String userId, String analysisId);

    /** For question service; JD_008 until the analysis is COMPLETED. */
    PracticeProfileResponse practiceProfile(String userId, String analysisId);
}
