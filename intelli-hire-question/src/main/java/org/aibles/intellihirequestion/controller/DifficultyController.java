package org.aibles.intellihirequestion.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.dto.request.DifficultyRequest;
import org.aibles.intellihirequestion.dto.response.BaseResponse;
import org.aibles.intellihirequestion.dto.response.DifficultyResponse;
import org.aibles.intellihirequestion.filter.MdcLoggingFilter;
import org.aibles.intellihirequestion.service.DifficultyService;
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

@Tag(name = "Difficulty Levels")
@RestController
@RequestMapping("/v1/difficulties")
@RequiredArgsConstructor
public class DifficultyController {

    private final DifficultyService difficultyService;

    @Operation(summary = "List difficulty levels by weight")
    @GetMapping
    public BaseResponse<List<DifficultyResponse>> list() {
        return BaseResponse.ok(difficultyService.list());
    }

    @Operation(summary = "Get a difficulty level")
    @GetMapping("/{id}")
    public BaseResponse<DifficultyResponse> get(@PathVariable String id) {
        return BaseResponse.ok(difficultyService.get(id));
    }

    @Operation(summary = "Create a difficulty level (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<DifficultyResponse> create(
            @RequestHeader(value = MdcLoggingFilter.USER_ROLE_HEADER, required = false) String role,
            @Valid @RequestBody DifficultyRequest request) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(difficultyService.create(request));
    }

    @Operation(summary = "Update a difficulty level (ADMIN)")
    @PutMapping("/{id}")
    public BaseResponse<DifficultyResponse> update(
            @RequestHeader(value = MdcLoggingFilter.USER_ROLE_HEADER, required = false) String role,
            @PathVariable String id, @Valid @RequestBody DifficultyRequest request) {
        SecurityUtils.requireAdmin(role);
        return BaseResponse.ok(difficultyService.update(id, request));
    }

    @Operation(summary = "Delete a difficulty level (ADMIN)")
    @DeleteMapping("/{id}")
    public BaseResponse<Void> delete(
            @RequestHeader(value = MdcLoggingFilter.USER_ROLE_HEADER, required = false) String role,
            @PathVariable String id) {
        SecurityUtils.requireAdmin(role);
        difficultyService.delete(id);
        return BaseResponse.ok(null);
    }
}
