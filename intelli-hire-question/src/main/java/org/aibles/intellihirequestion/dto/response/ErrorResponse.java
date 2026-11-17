package org.aibles.intellihirequestion.dto.response;

import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ErrorResponse {

    private boolean success;
    private String code;
    private String message;
    private String path;
    private List<FieldViolation> errors;
    private Instant timestamp;

    public record FieldViolation(String field, String message) {
    }
}
