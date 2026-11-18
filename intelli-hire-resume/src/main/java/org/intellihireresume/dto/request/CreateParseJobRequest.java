package org.intellihireresume.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.intellihireresume.entity.enums.JobType;

@Data
public class CreateParseJobRequest {

    @NotBlank
    private String resumeId;

    @NotNull
    private JobType jobType;
}
