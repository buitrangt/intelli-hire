package org.aibles.intellihirequestion.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.dto.request.ModerationStatusRequest;
import org.aibles.intellihirequestion.dto.request.QuestionRequest;
import org.aibles.intellihirequestion.dto.response.BaseResponse;
import org.aibles.intellihirequestion.dto.response.PageResponse;
import org.aibles.intellihirequestion.dto.response.QuestionResponse;
import org.aibles.intellihirequestion.entity.enums.QuestionStatus;
import org.aibles.intellihirequestion.entity.enums.QuestionType;
import org.aibles.intellihirequestion.filter.MdcLoggingFilter;
import org.aibles.intellihirequestion.service.QuestionModerationService;
import org.aibles.intellihirequestion.service.QuestionService;
import org.aibles.intellihirequestion.specification.QuestionFilter;
import org.aibles.intellihirequestion.utils.Pages;
import org.aibles.intellihirequestion.utils.SecurityUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Every endpoint requires X-User-Role containing ADMIN (QUE_403 otherwise). */
@Tag(name = "Admin Questions")
@RestController
@RequestMapping("/v1/admin/questions")
@RequiredArgsConstructor
public class AdminQuestionController {

    private static final String ROLE = MdcLoggingFilter.USER_ROLE_HEADER;

    private final QuestionModerationService moderationService;
    private final QuestionService questionService;

    @Operation(summary = "List questions with any filter, e.g. status=PENDING for the moderation queue")
    @GetMapping
    public BaseResponse<PageResponse<QuestionResponse>> list(
            @RequestHeader(value = ROLE, required = false) String role,
            @RequestParam(required = false) QuestionStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String topicId,
            @RequestParam(required = false) String difficultyId,
            @RequestParam(required = false) QuestionType type,
            @RequestParam(required = false) List<String> tagIds,
            @RequestParam(required = false) String submittedById,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        SecurityUtils.requireAdmin(role);
        QuestionFilter filter = QuestionFilter.builder()
                .status(status).keyword(keyword).topicId(topicId).difficultyId(difficultyId).questionType(type)
                .tagIds(tagIds).submittedById(submittedById).active(active)
                .build();
        return BaseResponse.ok(moderationService.adminList(filter, Pages.newestFirst(page, size)));
    }

    @Operation(summary = "Get any question, including soft-deleted ones")
    @GetMapping("/{id}")
    public BaseResponse<QuestionResponse> get(@RequestHeader(value = ROLE, required = false) String role,
                                              @PathVariable String id) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(moderationService.adminGet(id));
    }

    @Operation(summary = "Update a question")
    @PutMapping("/{id}")
    public BaseResponse<QuestionResponse> update(@RequestHeader(value = ROLE, required = false) String role,
                                                 @PathVariable String id,
                                                 @Valid @RequestBody QuestionRequest request) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(questionService.update(id, request));
    }

    @Operation(summary = "Set any moderation status; rejectionReason is kept only for REJECTED")
    @PatchMapping("/{id}/moderation-status")
    public BaseResponse<QuestionResponse> setStatus(@RequestHeader(value = ROLE, required = false) String role,
                                                    @PathVariable String id,
                                                    @Valid @RequestBody ModerationStatusRequest request) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(moderationService.setStatus(id, request));
    }
}
