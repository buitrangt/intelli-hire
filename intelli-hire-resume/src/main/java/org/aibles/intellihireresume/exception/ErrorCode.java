package org.aibles.intellihireresume.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // Lỗi chung
    COM_001("Validation failed", HttpStatus.BAD_REQUEST),
    COM_002("Missing or invalid X-User-Id header", HttpStatus.UNAUTHORIZED),
    COM_003("Resource not found", HttpStatus.NOT_FOUND),
    COM_500("Internal server error", HttpStatus.INTERNAL_SERVER_ERROR),

    // Resume
    RES_001("Resume not found", HttpStatus.NOT_FOUND),
    RES_002("Resume title already exists", HttpStatus.CONFLICT),
    CON_001("Contact not found", HttpStatus.NOT_FOUND),
    EXP_001("Experience not found", HttpStatus.NOT_FOUND),
    EXP_002("End date must be empty when current, and not before start date", HttpStatus.BAD_REQUEST),
    EDU_001("Education not found", HttpStatus.NOT_FOUND),
    EDU_002("End year must not be before start year", HttpStatus.BAD_REQUEST),
    SKL_001("Skill not found", HttpStatus.NOT_FOUND),
    SKL_002("Skill already added to this resume", HttpStatus.CONFLICT),
    SKL_003("Either skillId or skillName is required", HttpStatus.BAD_REQUEST),
    RSK_001("Resume skill not found", HttpStatus.NOT_FOUND),
    PRF_001("Skill profile not found; parse the CV or call generate first", HttpStatus.NOT_FOUND),
    
    // File
    FILE_001("File not found", HttpStatus.NOT_FOUND),
    FILE_002("Unsupported file type, only PDF and DOCX", HttpStatus.BAD_REQUEST),
    FILE_003("File exceeds 5MB", HttpStatus.BAD_REQUEST),
    FILE_004("Resume already has a file", HttpStatus.CONFLICT),
    FILE_005("File storage is unavailable", HttpStatus.BAD_GATEWAY),
    FILE_006("Cannot read text from the file (corrupt or password-protected)", HttpStatus.UNPROCESSABLE_ENTITY),
    // AI
    AI_001("AI provider is not configured (missing API key)", HttpStatus.SERVICE_UNAVAILABLE),
    AI_002("AI request failed", HttpStatus.BAD_GATEWAY),
    AI_003("AI returned an answer that could not be read", HttpStatus.BAD_GATEWAY),

    // Parse job
    JOB_001("Parse job not found", HttpStatus.NOT_FOUND),
    JOB_002("Job cannot be canceled in its current state", HttpStatus.CONFLICT),
    JOB_003("Job already queued or running", HttpStatus.CONFLICT),

    // Review
    REVIEW_001("Review not found", HttpStatus.NOT_FOUND),
    REVIEW_002("Resume has no CV text to review; upload a file and wait for the parse to finish", HttpStatus.BAD_REQUEST),
    REVIEW_003("AI review failed", HttpStatus.BAD_GATEWAY),

    // Job description (JD) and CV-vs-JD analysis
    JD_001("Job description not found", HttpStatus.NOT_FOUND),
    JD_002("Job description is not parsed yet; wait for the parse to finish or retry it", HttpStatus.CONFLICT),
    JD_003("Invalid job description file: only PDF or DOCX up to 5MB with readable text", HttpStatus.BAD_REQUEST),
    JD_004("Job description text is empty or longer than 30000 characters", HttpStatus.BAD_REQUEST),
    JD_005("Resume has no CV text yet; upload a CV file and wait for the parse to finish", HttpStatus.BAD_REQUEST),
    JD_006("AI could not read the job description or analyse the match", HttpStatus.BAD_GATEWAY),
    JD_007("JD analysis not found", HttpStatus.NOT_FOUND),
    JD_008("JD analysis is not completed yet", HttpStatus.CONFLICT),
    JD_009("Job description is being parsed; try again when the parse finishes", HttpStatus.CONFLICT);

    private final String message;
    private final HttpStatus status;
}
