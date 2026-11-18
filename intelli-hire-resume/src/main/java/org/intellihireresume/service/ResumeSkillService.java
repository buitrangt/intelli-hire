package org.intellihireresume.service;

import java.util.List;
import org.intellihireresume.dto.request.ResumeSkillRequest;
import org.intellihireresume.dto.response.ResumeSkillResponse;

public interface ResumeSkillService {

    List<ResumeSkillResponse> list(String userId, String resumeId);

    ResumeSkillResponse create(String userId, String resumeId, ResumeSkillRequest request);

    ResumeSkillResponse update(String userId, String resumeId, String id, ResumeSkillRequest request);

    void delete(String userId, String resumeId, String id);
}
