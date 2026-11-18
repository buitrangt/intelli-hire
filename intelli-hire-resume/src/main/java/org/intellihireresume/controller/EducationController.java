package org.aibles.intellihireresume.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.dto.request.EducationRequest;
import org.aibles.intellihireresume.dto.response.BaseResponse;
import org.aibles.intellihireresume.dto.response.EducationResponse;
import org.aibles.intellihireresume.service.EducationService;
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

@Tag(name = "Resume Education")
@RestController
@RequestMapping("/api/v1/resumes/{resumeId}/educations")
@RequiredArgsConstructor
public class EducationController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final EducationService educationService;

    @Operation(summary = "List educations of a resume")
    @GetMapping
    public BaseResponse<List<EducationResponse>> list(@RequestHeader(USER_ID_HEADER) String userId,
                                                       @PathVariable String resumeId) {
        return BaseResponse.ok(educationService.list(userId, resumeId));
    }

    @Operation(summary = "Add an education")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<EducationResponse> create(@RequestHeader(USER_ID_HEADER) String userId,
                                                   @PathVariable String resumeId,
                                                   @Valid @RequestBody EducationRequest request) {
        return BaseResponse.ok(educationService.create(userId, resumeId, request));
    }

    @Operation(summary = "Update an education")
    @PutMapping("/{id}")
    public BaseResponse<EducationResponse> update(@RequestHeader(USER_ID_HEADER) String userId,
                                                   @PathVariable String resumeId,
                                                   @PathVariable String id,
                                                   @Valid @RequestBody EducationRequest request) {
        return BaseResponse.ok(educationService.update(userId, resumeId, id, request));
    }

    @Operation(summary = "Delete an education")
    @DeleteMapping("/{id}")
    public BaseResponse<Void> delete(@RequestHeader(USER_ID_HEADER) String userId,
                                     @PathVariable String resumeId,
                                     @PathVariable String id) {
        educationService.delete(userId, resumeId, id);
        return BaseResponse.ok(null);
    }
}