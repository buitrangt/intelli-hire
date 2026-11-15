package org.aibles.intellihireresume.service;

import org.aibles.intellihireresume.dto.request.UpdateSkillProfileRequest;
import org.aibles.intellihireresume.dto.response.SkillProfileResponse;
import org.aibles.intellihireresume.entity.enums.CodeLevel;

public interface SkillProfileService {

    SkillProfileResponse get(String userId, String resumeId);

    /** Recomputes from the resume's current experiences and skills (e.g. after manual edits); keeps the summary and code level. */
    SkillProfileResponse generate(String userId, String resumeId);

    SkillProfileResponse update(String userId, String resumeId, UpdateSkillProfileRequest request);

    /**
     * Used by the parse worker, inside its transaction; no ownership check.
     * A null summary keeps the existing one.
     */
    void rebuild(String resumeId, String summary, CodeLevel codeLevel, String codeLevelReason);
}
