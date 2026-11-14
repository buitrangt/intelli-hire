package org.aibles.intellihireresume.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.dto.request.ResumeSkillRequest;
import org.aibles.intellihireresume.dto.response.BaseResponse;
import org.aibles.intellihireresume.dto.response.ResumeSkillResponse;
import org.aibles.intellihireresume.service.ResumeSkillService;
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

@Tag(name = "Resume Skill")
@RestController
@RequestMapping("/api/v1/resumes/{resumeId}/skills")
@RequiredArgsConstructor
public class ResumeSkillController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final ResumeSkillService resumeSkillService;

    @Operation(summary = "List skills of a resume, primary skills first")
    @GetMapping
    public BaseResponse<List<ResumeSkillResponse>> list(@RequestHeader(USER_ID_HEADER) String userId,
                                                        @PathVariable String resumeId) {
        return BaseResponse.ok(resumeSkillService.list(userId, resumeId));
    }

    @Operation(summary = "Add a skill from the catalogue to a resume")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<ResumeSkillResponse> create(@RequestHeader(USER_ID_HEADER) String userId,
                                                    @PathVariable String resumeId,
                                                    @Valid @RequestBody ResumeSkillRequest request) {
        return BaseResponse.ok(resumeSkillService.create(userId, resumeId, request));
    }

    @Operation(summary = "Update a resume skill")
    @PutMapping("/{id}")
    public BaseResponse<ResumeSkillResponse> update(@RequestHeader(USER_ID_HEADER) String userId,
                                                    @PathVariable String resumeId,
                                                    @PathVariable String id,
                                                    @Valid @RequestBody ResumeSkillRequest request) {
        return BaseResponse.ok(resumeSkillService.update(userId, resumeId, id, request));
    }

    @Operation(summary = "Remove a skill from a resume")
    @DeleteMapping("/{id}")
    public BaseResponse<Void> delete(@RequestHeader(USER_ID_HEADER) String userId,
                                     @PathVariable String resumeId,
                                     @PathVariable String id) {
        resumeSkillService.delete(userId, resumeId, id);
        return BaseResponse.ok(null);
    }
}
