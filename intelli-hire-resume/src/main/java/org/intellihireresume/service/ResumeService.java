package org.aibles.intellihireresume.service;

import java.util.List;
import org.aibles.intellihireresume.dto.request.CreateResumeRequest;
import org.aibles.intellihireresume.dto.request.UpdateResumeRequest;
import org.aibles.intellihireresume.dto.response.ResumeResponse;

public interface ResumeService {

    ResumeResponse create(String userId, CreateResumeRequest request);

    List<ResumeResponse> list(String userId);

    ResumeResponse get(String userId, String id);

    ResumeResponse update(String userId, String id, UpdateResumeRequest request);

    void delete(String userId, String id);
}