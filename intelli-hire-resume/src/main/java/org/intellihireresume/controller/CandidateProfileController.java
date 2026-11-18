package org.aibles.intellihireresume.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.dto.response.BaseResponse;
import org.aibles.intellihireresume.dto.response.CandidateProfileResponse;
import org.aibles.intellihireresume.service.CandidateProfileService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Candidate Profile")
@RestController
@RequestMapping("/api/v1/resumes/{resumeId}/profile")
@RequiredArgsConstructor
public class CandidateProfileController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final CandidateProfileService profileService;

    @Operation(summary = "Everything question service needs for one CV (skills, level, experiences, review); no contact data")
    @GetMapping
    public BaseResponse<CandidateProfileResponse> get(@RequestHeader(USER_ID_HEADER) String userId,
                                                      @PathVariable String resumeId) {
        return BaseResponse.ok(profileService.get(userId, resumeId));
    }
}
