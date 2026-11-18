package org.aibles.intellihireresume.dto.response;

import java.time.Instant;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ResumeResponse {

    private String id;
    private String title;
    private String status;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}