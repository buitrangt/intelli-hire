package org.intellihireresume.dto.response;

import java.time.Instant;
import lombok.Builder;
import lombok.Data;
import org.intellihireresume.entity.JobDescription.Requirements;
import org.intellihireresume.entity.enums.FileType;
import org.intellihireresume.entity.enums.JdSourceType;
import org.intellihireresume.entity.enums.JdStatus;

/** rawText is only filled on the detail endpoint; the list leaves it out (null fields are not serialised). */
@Data
@Builder
public class JobDescriptionResponse {

    private String id;
    private String title;
    private String companyName;
    private JdSourceType sourceType;
    private String rawText;
    private boolean textTruncated;
    private FileType fileType;
    private String originalName;
    private JdStatus status;
    private Requirements requirements;
    private String errorMessage;
    private Instant createdAt;
    private Instant updatedAt;
}
