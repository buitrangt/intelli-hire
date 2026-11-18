package org.aibles.intellihirequestion.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DifficultyRequest {

    /** Normalised to upper-case (EASY, MEDIUM, HARD...). */
    @NotBlank
    @Size(max = 50)
    private String name;

    @NotNull
    @Min(1)
    @Max(10)
    private Integer weight;

    @Size(max = 255)
    private String description;
}
