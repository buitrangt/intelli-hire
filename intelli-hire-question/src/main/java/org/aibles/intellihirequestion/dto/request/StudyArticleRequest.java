package org.aibles.intellihirequestion.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class StudyArticleRequest {

    @NotBlank
    @Size(max = 36)
    private String topicId;

    /** Optional. */
    @Size(max = 36)
    private String difficultyId;

    @NotBlank
    @Size(max = 255)
    private String title;

    @NotBlank
    @Size(max = 1000)
    @Pattern(regexp = "^https?://\\S+$", message = "must be an http(s) URL")
    private String url;

    @Size(max = 100)
    private String source;
}
