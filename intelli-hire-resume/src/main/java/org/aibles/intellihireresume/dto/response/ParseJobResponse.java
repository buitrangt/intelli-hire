package org.aibles.intellihireresume.dto.response;

import java.time.Instant;
import lombok.Builder;
import lombok.Data;
import org.aibles.intellihireresume.entity.enums.JobStatus;
import org.aibles.intellihireresume.entity.enums.JobType;

@Data
@Builder
public class ParseJobResponse {

    private String id;
    private String resumeId;
    private JobStatus status;
    private JobType jobType;
    private int progress;
    private int retryCount;
    private String errorMessage;
    private Instant startedAt;
    private Instant finishedAt;
    private Instant updatedAt;
}
