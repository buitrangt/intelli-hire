package org.aibles.intellihireresume.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;
import org.aibles.intellihireresume.entity.enums.SeniorityLevel;

/** Lets the user correct what was computed. A null field is left unchanged. */
@Data
public class UpdateSkillProfileRequest {

    private SeniorityLevel seniority;

    @Size(max = 2000, message = "summary must not exceed 2000 characters")
    private String summary;
}
