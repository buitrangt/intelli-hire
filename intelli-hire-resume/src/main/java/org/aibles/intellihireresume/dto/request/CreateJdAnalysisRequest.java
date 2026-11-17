package org.aibles.intellihireresume.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** POST /job-descriptions/{id}/analyses: which of my CVs to compare with the JD. */
@Data
public class CreateJdAnalysisRequest {

    @NotBlank(message = "resumeId must not be blank")
    @Size(max = 36, message = "resumeId must not exceed 36 characters")
    private String resumeId;
}
