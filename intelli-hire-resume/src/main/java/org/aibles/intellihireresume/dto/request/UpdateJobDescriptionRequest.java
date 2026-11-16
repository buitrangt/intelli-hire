package org.aibles.intellihireresume.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** PUT /job-descriptions/{id}. rawText null keeps the text; a changed text is parsed again. */
@Data
public class UpdateJobDescriptionRequest {

    @NotBlank(message = "title must not be blank")
    @Size(max = 255, message = "title must not exceed 255 characters")
    private String title;

    @Size(max = 255, message = "companyName must not exceed 255 characters")
    private String companyName;

    private String rawText;
}
