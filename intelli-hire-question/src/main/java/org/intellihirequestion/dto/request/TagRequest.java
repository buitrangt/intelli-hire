package org.aibles.intellihirequestion.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TagRequest {

    @NotBlank
    @Size(max = 100)
    private String name;
}
