package org.aibles.intellihirequestion.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;

/** Spec section 3.4; the three lists are stored as jsonb. */
@Data
public class RubricRequest {

    @NotBlank
    @Size(max = 5000)
    private String criteria;

    @Size(max = 50)
    private List<@NotBlank @Size(max = 200) String> keywords;

    @Size(max = 50)
    private List<@NotBlank @Size(max = 500) String> commonMistakes;

    @Size(max = 50)
    private List<@NotBlank @Size(max = 500) String> hints;

    @Size(max = 10000)
    private String exampleAnswer;

    /** 1-100; null means the default 10. */
    @Min(1)
    @Max(100)
    private Integer maxScore;
}
