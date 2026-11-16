package org.aibles.intellihirequestion.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.dto.request.QuestionRequest;
import org.aibles.intellihirequestion.dto.request.RubricRequest;
import org.aibles.intellihirequestion.dto.response.BaseResponse;
import org.aibles.intellihirequestion.dto.response.PageResponse;
import org.aibles.intellihirequestion.dto.response.QuestionResponse;
import org.aibles.intellihirequestion.dto.response.RubricResponse;
import org.aibles.intellihirequestion.entity.enums.QuestionType;
import org.aibles.intellihirequestion.filter.MdcLoggingFilter;
import org.aibles.intellihirequestion.service.QuestionService;
import org.aibles.intellihirequestion.service.RubricService;
import org.aibles.intellihirequestion.specification.QuestionFilter;
import org.aibles.intellihirequestion.utils.Pages;
import org.aibles.intellihirequestion.utils.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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

    @Operation(summary = "Submit a question (enters moderation as PENDING)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<QuestionResponse> create(
            @RequestHeader(MdcLoggingFilter.USER_ID_HEADER) String userId,
            @RequestHeader(value = MdcLoggingFilter.USER_NAME_HEADER, required = false) String userName,
            @Valid @RequestBody QuestionRequest request) {
        return BaseResponse.ok(questionService.create(request, userId, userName));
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
}
