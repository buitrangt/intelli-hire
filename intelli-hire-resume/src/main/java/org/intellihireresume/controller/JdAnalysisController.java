package org.intellihireresume.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.intellihireresume.dto.request.CreateJdAnalysisRequest;
import org.intellihireresume.dto.response.BaseResponse;
import org.intellihireresume.dto.response.CompletedJdAnalysisResponse;
import org.intellihireresume.dto.response.JdAnalysisResponse;
import org.intellihireresume.dto.response.PracticeProfileResponse;
import org.intellihireresume.service.JdAnalysisService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "JD Analysis")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class JdAnalysisController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final JdAnalysisService analysisService;

    @Operation(summary = "Compare one of my CVs with a parsed JD; the AI runs in the background (poll GET /jd-analyses/{id})")
    @PostMapping("/job-descriptions/{jobDescriptionId}/analyses")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public BaseResponse<JdAnalysisResponse> create(@RequestHeader(USER_ID_HEADER) String userId,
                                                   @PathVariable String jobDescriptionId,
                                                   @Valid @RequestBody CreateJdAnalysisRequest request) {
        return BaseResponse.ok(analysisService.create(userId, jobDescriptionId, request.getResumeId()));
    }

    @Operation(summary = "Analyses of a JD, newest first")
    @GetMapping("/job-descriptions/{jobDescriptionId}/analyses")
    public BaseResponse<List<JdAnalysisResponse>> list(@RequestHeader(USER_ID_HEADER) String userId,
                                                       @PathVariable String jobDescriptionId) {
        return BaseResponse.ok(analysisService.listForJobDescription(userId, jobDescriptionId));
    }

    @Operation(summary = "COMPLETED analyses of one of my CVs (JD title, company, match score), newest first")
    @GetMapping("/resumes/{resumeId}/jd-analyses/completed")
    public BaseResponse<List<CompletedJdAnalysisResponse>> completedForResume(
            @RequestHeader(USER_ID_HEADER) String userId, @PathVariable String resumeId) {
        return BaseResponse.ok(analysisService.listCompletedForResume(userId, resumeId));
    }

    @Operation(summary = "Get an analysis: status, match score, skills and practice plan")
    @GetMapping("/jd-analyses/{analysisId}")
    public BaseResponse<JdAnalysisResponse> get(@RequestHeader(USER_ID_HEADER) String userId,
                                                @PathVariable String analysisId) {
        return BaseResponse.ok(analysisService.get(userId, analysisId));
    }

    @Operation(summary = "Compact data for question service: JD requirements, practice plan and CV profile (no contact data)")
    @GetMapping("/jd-analyses/{analysisId}/practice-profile")
    public BaseResponse<PracticeProfileResponse> practiceProfile(@RequestHeader(USER_ID_HEADER) String userId,
                                                                 @PathVariable String analysisId) {
        return BaseResponse.ok(analysisService.practiceProfile(userId, analysisId));
    }
}
