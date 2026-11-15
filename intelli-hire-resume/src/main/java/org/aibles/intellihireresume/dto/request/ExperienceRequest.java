package org.aibles.intellihireresume.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Data;
import org.aibles.intellihireresume.entity.enums.ExperienceType;

@Data
public class ExperienceRequest {

    @NotBlank
    @Size(max = 255)
    private String company;

    @NotBlank
    @Size(max = 255)
    private String title;

    @PastOrPresent
    private LocalDate startDate;

    @PastOrPresent
    private LocalDate endDate;

    private boolean current;

    /** Optional; a new entry without it is WORK, an update without it keeps the current type. */
    private ExperienceType type;
}