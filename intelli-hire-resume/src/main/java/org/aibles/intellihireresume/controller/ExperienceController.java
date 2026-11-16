package org.aibles.intellihireresume.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.dto.request.ExperienceRequest;
import org.aibles.intellihireresume.dto.response.BaseResponse;
import org.aibles.intellihireresume.dto.response.ExperienceResponse;
import org.aibles.intellihireresume.service.ExperienceService;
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

@Tag(name = "Resume Experience")
@RestController
@RequestMapping("/api/v1/resumes/{resumeId}/experiences")
@RequiredArgsConstructor
public class ExperienceController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final ExperienceService experienceService;

    @Operation(summary = "List experiences of a resume")
    @GetMapping
    public BaseResponse<List<ExperienceResponse>> list(@RequestHeader(USER_ID_HEADER) String userId,
                                                       @PathVariable String resumeId) {
        return BaseResponse.ok(experienceService.list(userId, resumeId));
    }

    @Operation(summary = "Add an experience")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<ExperienceResponse> create(@RequestHeader(USER_ID_HEADER) String userId,
                                                   @PathVariable String resumeId,
                                                   @Valid @RequestBody ExperienceRequest request) {
        return BaseResponse.ok(experienceService.create(userId, resumeId, request));
    }

    @Operation(summary = "Update an experience")
    @PutMapping("/{id}")
    public BaseResponse<ExperienceResponse> update(@RequestHeader(USER_ID_HEADER) String userId,
                                                   @PathVariable String resumeId,
                                                   @PathVariable String id,
                                                   @Valid @RequestBody ExperienceRequest request) {
        return BaseResponse.ok(experienceService.update(userId, resumeId, id, request));
    }

    @Operation(summary = "Delete an experience")
    @DeleteMapping("/{id}")
    public BaseResponse<Void> delete(@RequestHeader(USER_ID_HEADER) String userId,
                                     @PathVariable String resumeId,
                                     @PathVariable String id) {
        experienceService.delete(userId, resumeId, id);
        return BaseResponse.ok(null);
    }
}