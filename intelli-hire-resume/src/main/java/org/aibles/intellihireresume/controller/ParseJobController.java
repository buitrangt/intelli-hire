package org.aibles.intellihireresume.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.dto.request.CreateParseJobRequest;
import org.aibles.intellihireresume.dto.response.BaseResponse;
import org.aibles.intellihireresume.dto.response.ParseJobResponse;
import org.aibles.intellihireresume.service.ParseJobService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Resume Parse Job")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ParseJobController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final ParseJobService parseJobService;

    @Operation(summary = "Queue a parse of the resume's file (PARSE or REPARSE)")
    @PostMapping("/parse-jobs")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<ParseJobResponse> create(@RequestHeader(USER_ID_HEADER) String userId,
                                                 @Valid @RequestBody CreateParseJobRequest request) {
        return BaseResponse.ok(parseJobService.createOrReset(userId, request.getResumeId(), request.getJobType()));
    }

    @Operation(summary = "Get a parse job: status and progress (poll this while it runs)")
    @GetMapping("/parse-jobs/{id}")
    public BaseResponse<ParseJobResponse> get(@RequestHeader(USER_ID_HEADER) String userId,
                                              @PathVariable String id) {
        return BaseResponse.ok(parseJobService.get(userId, id));
    }

    @Operation(summary = "Cancel a parse job that has not started yet")
    @PutMapping("/parse-jobs/{id}/cancel")
    public BaseResponse<ParseJobResponse> cancel(@RequestHeader(USER_ID_HEADER) String userId,
                                                 @PathVariable String id) {
        return BaseResponse.ok(parseJobService.cancel(userId, id));
    }

    @Operation(summary = "Get the parse job of a resume (right after upload the FE only knows the resume id)")
    @GetMapping("/resumes/{resumeId}/parse-job")
    public BaseResponse<ParseJobResponse> getByResume(@RequestHeader(USER_ID_HEADER) String userId,
                                                      @PathVariable String resumeId) {
        return BaseResponse.ok(parseJobService.getByResume(userId, resumeId));
    }
}
