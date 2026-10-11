package org.aibles.intellihireresume.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.dto.request.CreateResumeRequest;
import org.aibles.intellihireresume.dto.request.UpdateResumeRequest;
import org.aibles.intellihireresume.dto.response.BaseResponse;
import org.aibles.intellihireresume.dto.response.ResumeResponse;
import org.aibles.intellihireresume.service.ResumeService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Resume")
@RestController
@RequestMapping("/api/v1/resumes")
@RequiredArgsConstructor
public class ResumeController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final ResumeService resumeService;

    @Operation(summary = "Create a resume")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<ResumeResponse> create(@RequestHeader(USER_ID_HEADER) String userId,
                                               @Valid @RequestBody CreateResumeRequest request) {
        return BaseResponse.ok(resumeService.create(userId, request));
    }

    @Operation(summary = "List my resumes")
    @GetMapping
    public BaseResponse<List<ResumeResponse>> list(@RequestHeader(USER_ID_HEADER) String userId) {
        return BaseResponse.ok(resumeService.list(userId));
    }

    @Operation(summary = "Get a resume")
    @GetMapping("/{id}")
    public BaseResponse<ResumeResponse> get(@RequestHeader(USER_ID_HEADER) String userId,
                                            @PathVariable String id) {
        return BaseResponse.ok(resumeService.get(userId, id));
    }

    @Operation(summary = "Update a resume")
    @PutMapping("/{id}")
    public BaseResponse<ResumeResponse> update(@RequestHeader(USER_ID_HEADER) String userId,
                                               @PathVariable String id,
                                               @Valid @RequestBody UpdateResumeRequest request) {
        return BaseResponse.ok(resumeService.update(userId, id, request));
    }

    @Operation(summary = "Delete a resume (soft delete)")
    @DeleteMapping("/{id}")
    public BaseResponse<Void> delete(@RequestHeader(USER_ID_HEADER) String userId,
                                     @PathVariable String id) {
        resumeService.delete(userId, id);
        return BaseResponse.ok(null);
    }
}
