package org.aibles.intellihireresume.service;

import org.aibles.intellihireresume.dto.response.ParseJobResponse;
import org.aibles.intellihireresume.entity.enums.JobType;

public interface ParseJobService {

    /** User asks to (re)parse their CV: creates the job or resets a finished one to QUEUED. */
    ParseJobResponse createOrReset(String userId, String resumeId, JobType type);

    ParseJobResponse get(String userId, String jobId);

    ParseJobResponse getByResume(String userId, String resumeId);

    /** Only a QUEUED job can be canceled; a RUNNING one is already being read. */
    ParseJobResponse cancel(String userId, String jobId);

    /** Called by the upload flow, which has already checked ownership and that the file exists. */
    void queue(String resumeId, JobType type);
}
