package org.aibles.intellihireresume.service;

import org.aibles.intellihireresume.dto.request.CreateJobDescriptionRequest;
import org.aibles.intellihireresume.dto.request.UpdateJobDescriptionRequest;
import org.aibles.intellihireresume.dto.response.JobDescriptionResponse;
import org.aibles.intellihireresume.dto.response.PageResponse;

/** Job descriptions of the caller; another user's JD (or a deleted one) is JD_001, like a missing one. */
public interface JobDescriptionService {

    /** Pasted text; JD_004 when it is empty or longer than 30000 characters. */
    JobDescriptionResponse create(String userId, CreateJobDescriptionRequest request);

    PageResponse<JobDescriptionResponse> list(String userId, int page, int size);

    JobDescriptionResponse get(String userId, String id);

    /** A changed text is parsed again; JD_009 while a parse is queued or running. */
    JobDescriptionResponse update(String userId, String id, UpdateJobDescriptionRequest request);

    /** Soft delete (status DELETED). */
    void delete(String userId, String id);
}
