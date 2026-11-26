package org.intellihirequestion.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // Common
    COM_001("Validation failed", HttpStatus.BAD_REQUEST),
    COM_002("Missing or invalid X-User-Id header", HttpStatus.UNAUTHORIZED),
    COM_003("Resource not found", HttpStatus.NOT_FOUND),
    COM_004("Request conflicts with existing data", HttpStatus.CONFLICT),
    COM_500("Internal server error", HttpStatus.INTERNAL_SERVER_ERROR),

    // Question bank
    QUE_001("Question not found", HttpStatus.NOT_FOUND),
    QUE_002("Topic not found", HttpStatus.NOT_FOUND),
    QUE_003("Difficulty level not found", HttpStatus.NOT_FOUND),
    QUE_004("Tag not found", HttpStatus.NOT_FOUND),
    QUE_005("Not enough approved questions match the filter", HttpStatus.UNPROCESSABLE_ENTITY),
    QUE_006("Rubric not found", HttpStatus.NOT_FOUND),
    QUE_007("Question already has a rubric", HttpStatus.CONFLICT),
    QUE_008("Study article not found", HttpStatus.NOT_FOUND),
    QUE_009("Name already exists", HttpStatus.CONFLICT),
    QUE_010("Still used by questions or study articles", HttpStatus.CONFLICT),
    QUE_011("A topic cannot be its own parent or descendant", HttpStatus.BAD_REQUEST),
    QUE_403("Permission denied", HttpStatus.FORBIDDEN),
    QUE_409("Only a REJECTED question can be resubmitted", HttpStatus.CONFLICT),
    QUE_012("Only a PENDING or REJECTED question can be withdrawn", HttpStatus.CONFLICT),
    QUE_013("Too many questions in one submission", HttpStatus.BAD_REQUEST),

    // AI question generation
    QUE_020("AI provider is not configured (missing API key)", HttpStatus.SERVICE_UNAVAILABLE),
    QUE_021("AI request failed", HttpStatus.BAD_GATEWAY),
    QUE_022("AI returned an answer that could not be read", HttpStatus.BAD_GATEWAY),
    QUE_023("Resume service is unavailable", HttpStatus.BAD_GATEWAY),
    QUE_024("Resume not found, not yours, or not parsed yet", HttpStatus.NOT_FOUND),
    QUE_025("JD analysis not found or not yours", HttpStatus.NOT_FOUND),
    QUE_026("JD analysis is not completed yet", HttpStatus.CONFLICT);

    private final String message;
    private final HttpStatus status;
}
