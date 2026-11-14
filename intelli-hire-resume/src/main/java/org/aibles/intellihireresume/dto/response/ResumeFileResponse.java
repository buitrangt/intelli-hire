package org.aibles.intellihireresume.dto.response;

import java.time.Instant;
import lombok.Builder;
import lombok.Data;
import org.aibles.intellihireresume.entity.enums.FileType;

/** Bucket and key stay internal: clients download through the API, never from MinIO directly. */
@Data
@Builder
public class ResumeFileResponse {

    private String id;
    private String resumeId;
    private String originalName;
    private FileType fileType;
    private long fileSizeBytes;
    private Instant createdAt;
}
