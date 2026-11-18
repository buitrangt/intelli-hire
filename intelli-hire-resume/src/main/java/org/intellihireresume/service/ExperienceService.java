package org.aibles.intellihireresume.service;

import java.util.List;
import org.aibles.intellihireresume.dto.request.ExperienceRequest;
import org.aibles.intellihireresume.dto.response.ExperienceResponse;

public interface ExperienceService {

    List<ExperienceResponse> list(String userId, String resumeId);

    ExperienceResponse create(String userId, String resumeId, ExperienceRequest request);

    ExperienceResponse update(String userId, String resumeId, String id, ExperienceRequest request);

    void delete(String userId, String resumeId, String id);
}