package org.aibles.intellihireresume.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.dto.response.BaseResponse;
import org.aibles.intellihireresume.dto.response.ResumeReviewResponse;
import org.aibles.intellihireresume.service.ResumeReviewService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Resume Review")
@RestController
@RequestMapping("/api/v1/resumes/{resumeId}/review")
@RequiredArgsConstructor
public class ResumeReviewController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final ResumeReviewService reviewService;

    @Operation(summary = "Get the last AI review of the CV")
    @GetMapping
    public BaseResponse<ResumeReviewResponse> get(@RequestHeader(USER_ID_HEADER) String userId,
                                                  @PathVariable String resumeId) {
        return BaseResponse.ok(reviewService.get(userId, resumeId));
    }

    @Operation(summary = "AI-review the parsed CV and check its project claims against linked GitHub code (10-40 s)")
    @PostMapping("/generate")
    public BaseResponse<ResumeReviewResponse> generate(@RequestHeader(USER_ID_HEADER) String userId,
                                                       @PathVariable String resumeId) {
        return BaseResponse.ok(reviewService.generate(userId, resumeId));
    }
}
