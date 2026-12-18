package org.intellihirequestion.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.intellihirequestion.dto.request.BulkQuestionRequest;
import org.intellihirequestion.dto.request.GenerateQuestionsRequest;
import org.intellihirequestion.dto.request.QuestionRequest;
import org.intellihirequestion.dto.request.ResubmitQuestionRequest;
import org.intellihirequestion.dto.request.RubricRequest;
import org.intellihirequestion.dto.response.BaseResponse;
import org.intellihirequestion.dto.response.GeneratedQuestionResponse;
import org.intellihirequestion.dto.response.PageResponse;
import org.intellihirequestion.dto.response.QuestionResponse;
import org.intellihirequestion.dto.response.RandomQuestionResponse;
import org.intellihirequestion.dto.response.RubricResponse;
import org.intellihirequestion.entity.enums.QuestionType;
import org.intellihirequestion.filter.MdcLoggingFilter;
import org.intellihirequestion.service.QuestionGenerationService;
import org.intellihirequestion.service.QuestionModerationService;
import org.intellihirequestion.service.QuestionService;
import org.intellihirequestion.service.RandomQuestionService;
import org.intellihirequestion.service.RubricService;
import org.intellihirequestion.specification.QuestionFilter;
import org.intellihirequestion.specification.RandomQuestionFilter;
import org.intellihirequestion.utils.Pages;
import org.intellihirequestion.entity.enums.QuestionStatus;
import org.intellihirequestion.exception.BaseException;
import org.intellihirequestion.exception.ErrorCode;
import org.intellihirequestion.utils.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Questions")
@RestController
@RequestMapping("/v1/questions")
@RequiredArgsConstructor
public class QuestionController {

    private static final String ROLE = MdcLoggingFilter.USER_ROLE_HEADER;

    private final QuestionService questionService;
    private final RubricService rubricService;
    private final RandomQuestionService randomQuestionService;
    private final QuestionModerationService moderationService;
    private final QuestionGenerationService generationService;

    @Operation(summary = "Submit a question (enters moderation as PENDING)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<QuestionResponse> create(
            @RequestHeader(MdcLoggingFilter.USER_ID_HEADER) String userId,
            @RequestHeader(value = MdcLoggingFilter.USER_NAME_HEADER, required = false) String userName,
            @Valid @RequestBody QuestionRequest request) {
        return BaseResponse.ok(questionService.create(request, userId, userName));
    }

    /** A user may send this many questions in one submission; an admin import may send up to 100. */
    static final int MAX_USER_BULK = 20;

    @Operation(summary = "Submit several questions at once, all-or-nothing (users up to 20, admins up to 100); each enters as PENDING")
    @PostMapping("/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<List<QuestionResponse>> bulk(
            @RequestHeader(MdcLoggingFilter.USER_ID_HEADER) String userId,
            @RequestHeader(value = MdcLoggingFilter.USER_NAME_HEADER, required = false) String userName,
            @RequestHeader(value = ROLE, required = false) String role,
            @Valid @RequestBody BulkQuestionRequest request) {
        if (!SecurityUtils.isAdmin(role) && request.getQuestions().size() > MAX_USER_BULK) {
            throw new BaseException(ErrorCode.QUE_013);
        }
        return BaseResponse.ok(questionService.bulkCreate(request.getQuestions(), userId, userName));
    }

    @Operation(summary = "Generate interview questions with AI for one of my CVs (resumeId) or a completed JD analysis "
            + "(jdAnalysisId; bank questions with fallback=true when the AI fails); not saved")
    @PostMapping("/generate")
    public BaseResponse<List<GeneratedQuestionResponse>> generate(
            @RequestHeader(MdcLoggingFilter.USER_ID_HEADER) String userId,
            @Valid @RequestBody GenerateQuestionsRequest request) {
        return BaseResponse.ok(generationService.generate(request, userId));
    }

    @Operation(summary = "Search approved questions by keyword and filters (paged)")
    @GetMapping("/search")
    public BaseResponse<PageResponse<QuestionResponse>> search(
            @RequestHeader(value = ROLE, required = false) String role,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String topicId,
            @RequestParam(required = false) String difficultyId,
            @RequestParam(required = false) QuestionType type,
            @RequestParam(required = false) List<String> tagIds,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        QuestionFilter filter = QuestionFilter.builder()
                .keyword(keyword).topicId(topicId).difficultyId(difficultyId).questionType(type).tagIds(tagIds)
                .active(true)
                .build();
        return BaseResponse.ok(questionService.search(filter, Pages.newestFirst(page, size), role));
    }

    @Operation(summary = "Count approved, active questions by topic / difficulty")
    @GetMapping("/count")
    public BaseResponse<Long> count(@RequestParam(required = false) String topicId,
                                    @RequestParam(required = false) String difficultyId) {
        return BaseResponse.ok(questionService.count(topicId, difficultyId));
    }

    /**
     * Called by interview-service without user headers (HeaderAuthFilter lets GET through).
     * topic_id / difficulty_id are snake_case because QuestionServiceClient sends them that way.
     */
    @Operation(summary = "Random APPROVED, active questions; QUE_005 when not enough match")
    @GetMapping("/random")
    public BaseResponse<List<RandomQuestionResponse>> random(
            @RequestParam(defaultValue = "5") @Min(1) @Max(50) int count,
            @RequestParam(name = "topic_id", required = false) String topicId,
            @RequestParam(name = "difficulty_id", required = false) String difficultyId,
            @RequestParam(required = false) QuestionType type,
            @RequestParam(required = false) List<String> tags,
            @RequestParam(required = false) List<String> excludeIds) {
        RandomQuestionFilter filter = new RandomQuestionFilter(blankToNull(topicId), blankToNull(difficultyId), type, tags);
        return BaseResponse.ok(randomQuestionService.pick(filter, count, excludeIds));
    }

    @Operation(summary = "My submitted questions, any moderation status (paged)")
    @GetMapping("/submitted")
    public BaseResponse<PageResponse<QuestionResponse>> submitted(
            @RequestHeader(MdcLoggingFilter.USER_ID_HEADER) String userId,
            @RequestParam(required = false) QuestionStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return BaseResponse.ok(moderationService.listSubmitted(userId, status, Pages.newestFirst(page, size)));
    }

    @Operation(summary = "Owner withdraws a PENDING or REJECTED question; it is deleted for good")
    @DeleteMapping("/{id}/submission")
    public BaseResponse<Void> withdraw(@RequestHeader(MdcLoggingFilter.USER_ID_HEADER) String userId,
                                       @PathVariable String id) {
        moderationService.withdraw(id, userId);
        return BaseResponse.ok(null);
    }

    @Operation(summary = "Owner resubmits a REJECTED question (back to PENDING), optionally with fixes")
    @PatchMapping("/{id}/moderation-status")
    public BaseResponse<QuestionResponse> resubmit(@RequestHeader(MdcLoggingFilter.USER_ID_HEADER) String userId,
                                                   @PathVariable String id,
                                                   @Valid @RequestBody(required = false) ResubmitQuestionRequest changes) {
        return BaseResponse.ok(moderationService.resubmit(id, userId, changes));
    }

    @Operation(summary = "Get a question")
    @GetMapping("/{id}")
    public BaseResponse<QuestionResponse> get(@RequestHeader(MdcLoggingFilter.USER_ID_HEADER) String userId,
                                              @RequestHeader(value = ROLE, required = false) String role,
                                              @PathVariable String id) {
        return BaseResponse.ok(questionService.get(id, userId, role));
    }

    @Operation(summary = "Update a question (ADMIN)")
    @PutMapping("/{id}")
    public BaseResponse<QuestionResponse> update(@RequestHeader(value = ROLE, required = false) String role,
                                                 @PathVariable String id,
                                                 @Valid @RequestBody QuestionRequest request) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(questionService.update(id, request));
    }

    @Operation(summary = "Soft-delete a question and its rubric (ADMIN)")
    @DeleteMapping("/{id}")
    public BaseResponse<Void> delete(@RequestHeader(value = ROLE, required = false) String role,
                                     @PathVariable String id) {
        SecurityUtils.requireAdmin(role);
        questionService.delete(id);
        return BaseResponse.ok(null);
    }

    @Operation(summary = "Create the rubric of a question (ADMIN)")
    @PostMapping("/{id}/rubric")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<RubricResponse> createRubric(@RequestHeader(value = ROLE, required = false) String role,
                                                     @PathVariable String id,
                                                     @Valid @RequestBody RubricRequest request) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(rubricService.create(id, request));
    }

    @Operation(summary = "Get the rubric of a question")
    @GetMapping("/{id}/rubric")
    public BaseResponse<RubricResponse> getRubric(@PathVariable String id) {
        return BaseResponse.ok(rubricService.get(id));
    }

    @Operation(summary = "Update the rubric of a question (ADMIN)")
    @PutMapping("/{id}/rubric")
    public BaseResponse<RubricResponse> updateRubric(@RequestHeader(value = ROLE, required = false) String role,
                                                     @PathVariable String id,
                                                     @Valid @RequestBody RubricRequest request) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(rubricService.update(id, request));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
