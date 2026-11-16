package org.aibles.intellihirequestion.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.dto.request.TopicRequest;
import org.aibles.intellihirequestion.dto.response.BaseResponse;
import org.aibles.intellihirequestion.dto.response.TopicResponse;
import org.aibles.intellihirequestion.dto.response.TopicTreeNode;
import org.aibles.intellihirequestion.filter.MdcLoggingFilter;
import org.aibles.intellihirequestion.service.TopicService;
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

@Tag(name = "Topics")
@RestController
@RequestMapping("/v1/topics")
@RequiredArgsConstructor
public class TopicController {

    private final TopicService topicService;

    @Operation(summary = "List active topics (flat)")
    @GetMapping
    public BaseResponse<List<TopicResponse>> list() {
        return BaseResponse.ok(topicService.list());
    }

    @Operation(summary = "Active topics as a tree")
    @GetMapping("/tree")
    public BaseResponse<List<TopicTreeNode>> tree() {
        return BaseResponse.ok(topicService.tree());
    }

    @Operation(summary = "Get a topic")
    @GetMapping("/{id}")
    public BaseResponse<TopicResponse> get(@PathVariable String id) {
        return BaseResponse.ok(topicService.get(id));
    }

    @Operation(summary = "Create a topic (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<TopicResponse> create(
            @RequestHeader(value = MdcLoggingFilter.USER_ROLE_HEADER, required = false) String role,
            @Valid @RequestBody TopicRequest request) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(topicService.create(request));
    }

    @Operation(summary = "Update a topic (ADMIN)")
    @PutMapping("/{id}")
    public BaseResponse<TopicResponse> update(
            @RequestHeader(value = MdcLoggingFilter.USER_ROLE_HEADER, required = false) String role,
            @PathVariable String id, @Valid @RequestBody TopicRequest request) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(topicService.update(id, request));
    }

    @Operation(summary = "Deactivate a topic (ADMIN)")
    @DeleteMapping("/{id}")
    public BaseResponse<Void> delete(
            @RequestHeader(value = MdcLoggingFilter.USER_ROLE_HEADER, required = false) String role,
            @PathVariable String id) {
        SecurityUtils.requireAdmin(role);
        topicService.delete(id);
        return BaseResponse.ok(null);
    }
}
