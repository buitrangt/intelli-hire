package org.aibles.intellihirequestion.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;

/** POST /v1/questions/bulk: all-or-nothing import of up to 100 questions (each enters as PENDING). */
@Data
public class BulkQuestionRequest {

    @NotEmpty
    @Size(max = 100)
    private List<@NotNull @Valid QuestionRequest> questions;
}
