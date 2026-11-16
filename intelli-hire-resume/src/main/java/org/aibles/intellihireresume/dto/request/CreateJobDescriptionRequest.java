package org.aibles.intellihireresume.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** POST /job-descriptions. An empty or too long rawText is JD_004 (checked by the service, not here). */
@Data
public class CreateJobDescriptionRequest {

    @NotBlank(message = "title must not be blank")
    @Size(max = 255, message = "title must not exceed 255 characters")
    private String title;

    @Size(max = 255, message = "companyName must not exceed 255 characters")
    private String companyName;

    private String rawText;
}
