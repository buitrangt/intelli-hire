package org.intellihireresume.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import lombok.Builder;
import lombok.Data;
import org.intellihireresume.entity.enums.ExperienceType;

@Data
@Builder
public class ExperienceResponse {

    private String id;
    private String resumeId;
    private String company;
    private String title;
    private LocalDate startDate;
    private LocalDate endDate;
    private boolean current;
    private ExperienceType type;
    private Instant updatedAt;
}