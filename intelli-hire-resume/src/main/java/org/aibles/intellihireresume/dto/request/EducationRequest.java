package org.aibles.intellihireresume.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EducationRequest {

    @NotBlank
    @Size(max = 255)
    private String school;

    @Size(max = 255)
    private String degree;

    @Size(max = 255)
    private String field;

    @Min(1950)
    @Max(2100)
    private Integer startYear;

    @Min(1950)
    @Max(2100)
    private Integer endYear;
}
