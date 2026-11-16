package org.aibles.intellihireresume.service;

import java.util.List;
import org.aibles.intellihireresume.dto.request.EducationRequest;
import org.aibles.intellihireresume.dto.response.EducationResponse;

public interface EducationService {

    List<EducationResponse> list(String userId, String resumeId);

    EducationResponse create(String userId, String resumeId, EducationRequest request);

    EducationResponse update(String userId, String resumeId, String id, EducationRequest request);

    void delete(String userId, String resumeId, String id);
}