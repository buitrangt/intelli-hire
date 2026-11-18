package org.aibles.intellihireresume.dto.response;

import java.time.Instant;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EducationResponse {

    private String id;
    private String resumeId;
    private String school;
    private String degree;
    private String field;
    private Integer startYear;
    private Integer endYear;
    private Instant updatedAt;
}
