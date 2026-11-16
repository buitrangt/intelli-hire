package org.aibles.intellihireresume.service;

import org.aibles.intellihireresume.dto.request.CreateJobDescriptionRequest;
import org.aibles.intellihireresume.dto.request.UpdateJobDescriptionRequest;
import org.aibles.intellihireresume.dto.response.JobDescriptionResponse;
import org.aibles.intellihireresume.dto.response.PageResponse;
import org.springframework.web.multipart.MultipartFile;

/** Job descriptions of the caller; another user's JD (or a deleted one) is JD_001, like a missing one. */
public interface JobDescriptionService {

    /** Pasted text; JD_004 when it is empty or longer than 30000 characters. */
    JobDescriptionResponse create(String userId, CreateJobDescriptionRequest request);

    /**
     * PDF/DOCX up to 5MB: the text is extracted now (so a bad file fails at once with JD_003, an empty one with
     * JD_004), cut to 30000 characters (textTruncated) and the file is kept in MinIO.
     */
    JobDescriptionResponse upload(String userId, String title, String companyName, MultipartFile file);

    PageResponse<JobDescriptionResponse> list(String userId, int page, int size);

    JobDescriptionResponse get(String userId, String id);

    /** A changed text is parsed again; JD_009 while the parse is running. */
    JobDescriptionResponse update(String userId, String id, UpdateJobDescriptionRequest request);

    /** Runs the AI parse again (after a FAILED parse); JD_009 while one is running. */
    JobDescriptionResponse reparse(String userId, String id);

    /** Soft delete (status DELETED). */
    void delete(String userId, String id);
}
