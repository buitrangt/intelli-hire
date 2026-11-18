package org.aibles.intellihirequestion.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.dto.request.TagRequest;
import org.aibles.intellihirequestion.dto.response.BaseResponse;
import org.aibles.intellihirequestion.dto.response.TagResponse;
import org.aibles.intellihirequestion.filter.MdcLoggingFilter;
import org.aibles.intellihirequestion.service.TagService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Tags")
@RestController
@RequestMapping("/v1/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    @Operation(summary = "List tags")
    @GetMapping
    public BaseResponse<List<TagResponse>> list() {
        return BaseResponse.ok(tagService.list());
    }

    @Operation(summary = "Create a tag (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<TagResponse> create(
            @RequestHeader(value = MdcLoggingFilter.USER_ROLE_HEADER, required = false) String role,
            @Valid @RequestBody TagRequest request) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(tagService.create(request));
    }

    @Operation(summary = "Rename a tag (ADMIN)")
    @PutMapping("/{id}")
    public BaseResponse<TagResponse> update(
            @RequestHeader(value = MdcLoggingFilter.USER_ROLE_HEADER, required = false) String role,
            @PathVariable String id, @Valid @RequestBody TagRequest request) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(tagService.update(id, request));
    }

    @Operation(summary = "Delete a tag (ADMIN)")
    @DeleteMapping("/{id}")
    public BaseResponse<Void> delete(
            @RequestHeader(value = MdcLoggingFilter.USER_ROLE_HEADER, required = false) String role,
            @PathVariable String id) {
        SecurityUtils.requireAdmin(role);
        tagService.delete(id);
        return BaseResponse.ok(null);
    }
}
