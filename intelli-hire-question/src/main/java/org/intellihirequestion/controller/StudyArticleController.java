package org.aibles.intellihirequestion.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.dto.request.StudyArticleRequest;
import org.aibles.intellihirequestion.dto.response.BaseResponse;
import org.aibles.intellihirequestion.dto.response.PageResponse;
import org.aibles.intellihirequestion.dto.response.StudyArticleResponse;
import org.aibles.intellihirequestion.filter.MdcLoggingFilter;
import org.aibles.intellihirequestion.service.StudyArticleService;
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

@Tag(name = "Study Articles")
@RestController
@RequestMapping("/v1/study-articles")
@RequiredArgsConstructor
public class StudyArticleController {

    private static final String ROLE = MdcLoggingFilter.USER_ROLE_HEADER;

    private final StudyArticleService articleService;

    @Operation(summary = "List active study articles (paged, by topic / difficulty)")
    @GetMapping
    public BaseResponse<PageResponse<StudyArticleResponse>> list(
            @RequestParam(required = false) String topicId,
            @RequestParam(required = false) String difficultyId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return BaseResponse.ok(articleService.list(topicId, difficultyId, Pages.newestFirst(page, size)));
    }

    @Operation(summary = "Get a study article")
    @GetMapping("/{id}")
    public BaseResponse<StudyArticleResponse> get(@PathVariable String id) {
        return BaseResponse.ok(articleService.get(id));
    }

    @Operation(summary = "Create a study article (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<StudyArticleResponse> create(@RequestHeader(value = ROLE, required = false) String role,
                                                     @Valid @RequestBody StudyArticleRequest request) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(articleService.create(request));
    }

    @Operation(summary = "Update a study article (ADMIN)")
    @PutMapping("/{id}")
    public BaseResponse<StudyArticleResponse> update(@RequestHeader(value = ROLE, required = false) String role,
                                                     @PathVariable String id,
                                                     @Valid @RequestBody StudyArticleRequest request) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(articleService.update(id, request));
    }

    @Operation(summary = "Deactivate a study article (ADMIN)")
    @DeleteMapping("/{id}")
    public BaseResponse<Void> delete(@RequestHeader(value = ROLE, required = false) String role,
                                     @PathVariable String id) {
        SecurityUtils.requireAdmin(role);
        articleService.delete(id);
        return BaseResponse.ok(null);
    }
}
