package org.intellihireresume.service;

import java.util.List;
import org.intellihireresume.dto.request.CreateResumeRequest;
import org.intellihireresume.dto.request.UpdateResumeRequest;
import org.intellihireresume.dto.response.ResumeResponse;

public interface ResumeService {

    ResumeResponse create(String userId, CreateResumeRequest request);

    List<ResumeResponse> list(String userId);

    ResumeResponse get(String userId, String id);

    ResumeResponse update(String userId, String id, UpdateResumeRequest request);

    void delete(String userId, String id);
}