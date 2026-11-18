package org.aibles.intellihireresume.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.dto.request.UpdateSkillProfileRequest;
import org.aibles.intellihireresume.dto.response.BaseResponse;
import org.aibles.intellihireresume.dto.response.SkillProfileResponse;
import org.aibles.intellihireresume.service.SkillProfileService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Resume Skill Profile")
@RestController
@RequestMapping("/api/v1/resumes/{resumeId}/skill-profile")
@RequiredArgsConstructor
public class SkillProfileController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final SkillProfileService skillProfileService;

    @Operation(summary = "Get the skill profile (built automatically after the CV is parsed)")
    @GetMapping
    public BaseResponse<SkillProfileResponse> get(@RequestHeader(USER_ID_HEADER) String userId,
                                                  @PathVariable String resumeId) {
        return BaseResponse.ok(skillProfileService.get(userId, resumeId));
    }

    @Operation(summary = "Recompute the skill profile from the current experiences and skills")
    @PostMapping("/generate")
    public BaseResponse<SkillProfileResponse> generate(@RequestHeader(USER_ID_HEADER) String userId,
                                                       @PathVariable String resumeId) {
        return BaseResponse.ok(skillProfileService.generate(userId, resumeId));
    }

    @Operation(summary = "Correct the seniority or summary")
    @PutMapping
    public BaseResponse<SkillProfileResponse> update(@RequestHeader(USER_ID_HEADER) String userId,
                                                     @PathVariable String resumeId,
                                                     @Valid @RequestBody UpdateSkillProfileRequest request) {
        return BaseResponse.ok(skillProfileService.update(userId, resumeId, request));
    }
}
