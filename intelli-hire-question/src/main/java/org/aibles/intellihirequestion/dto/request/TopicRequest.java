package org.aibles.intellihirequestion.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TopicRequest {

    @NotBlank
    @Size(max = 150)
    private String name;

    @Size(max = 5000)
    private String description;

    /** Null = root topic. */
    @Size(max = 36)
    private String parentId;

    @Min(0)
    private Integer order;
}
