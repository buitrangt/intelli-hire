package org.intellihireresume.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.intellihireresume.dto.request.UpsertContactRequest;
import org.intellihireresume.dto.response.BaseResponse;
import org.intellihireresume.dto.response.ContactResponse;
import org.intellihireresume.service.ContactService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Resume Contact")
@RestController
@RequestMapping("/api/v1/resumes/{resumeId}/contact")
@RequiredArgsConstructor
public class ContactController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final ContactService contactService;

    @Operation(summary = "Get contact info of a resume")
    @GetMapping
    public BaseResponse<ContactResponse> get(@RequestHeader(USER_ID_HEADER) String userId,
                                             @PathVariable String resumeId) {
        return BaseResponse.ok(contactService.get(userId, resumeId));
    }

    @Operation(summary = "Create or update contact info of a resume")
    @PutMapping
    public BaseResponse<ContactResponse> upsert(@RequestHeader(USER_ID_HEADER) String userId,
                                                @PathVariable String resumeId,
                                                @Valid @RequestBody UpsertContactRequest request) {
        return BaseResponse.ok(contactService.upsert(userId, resumeId, request));
    }
}