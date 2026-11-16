package org.aibles.intellihireresume.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.dto.request.CreateJobDescriptionRequest;
import org.aibles.intellihireresume.dto.request.UpdateJobDescriptionRequest;
import org.aibles.intellihireresume.dto.response.BaseResponse;
import org.aibles.intellihireresume.dto.response.JobDescriptionResponse;
import org.aibles.intellihireresume.dto.response.PageResponse;
import org.aibles.intellihireresume.service.JobDescriptionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Job Description")
@RestController
@RequestMapping("/api/v1/job-descriptions")
@RequiredArgsConstructor
public class JobDescriptionController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final JobDescriptionService jdService;

    @Operation(summary = "Create a job description from pasted text (max 30000 characters); the AI parse runs in the background")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<JobDescriptionResponse> create(@RequestHeader(USER_ID_HEADER) String userId,
                                                       @Valid @RequestBody CreateJobDescriptionRequest request) {
        return BaseResponse.ok(jdService.create(userId, request));
    }

    @Operation(summary = "Create a job description from a PDF/DOCX file (max 5MB); text over 30000 characters is cut")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<JobDescriptionResponse> upload(@RequestHeader(USER_ID_HEADER) String userId,
                                                       @RequestPart("file") MultipartFile file,
                                                       @RequestParam("title") String title,
                                                       @RequestParam(value = "companyName", required = false)
                                                       String companyName) {
        return BaseResponse.ok(jdService.upload(userId, title, companyName, file));
    }

    @Operation(summary = "List my job descriptions (newest first, no rawText)")
    @GetMapping
    public BaseResponse<PageResponse<JobDescriptionResponse>> list(@RequestHeader(USER_ID_HEADER) String userId,
                                                                   @RequestParam(defaultValue = "0") int page,
                                                                   @RequestParam(defaultValue = "20") int size) {
        return BaseResponse.ok(jdService.list(userId, page, size));
    }

    @Operation(summary = "Get a job description with its text and parsed requirements")
    @GetMapping("/{id}")
    public BaseResponse<JobDescriptionResponse> get(@RequestHeader(USER_ID_HEADER) String userId,
                                                    @PathVariable String id) {
        return BaseResponse.ok(jdService.get(userId, id));
    }

    @Operation(summary = "Update title, company or text (a changed text is parsed again)")
    @PutMapping("/{id}")
    public BaseResponse<JobDescriptionResponse> update(@RequestHeader(USER_ID_HEADER) String userId,
                                                       @PathVariable String id,
                                                       @Valid @RequestBody UpdateJobDescriptionRequest request) {
        return BaseResponse.ok(jdService.update(userId, id, request));
    }

    @Operation(summary = "Parse the text again with AI (e.g. after a FAILED parse)")
    @PostMapping("/{id}/reparse")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public BaseResponse<JobDescriptionResponse> reparse(@RequestHeader(USER_ID_HEADER) String userId,
                                                        @PathVariable String id) {
        return BaseResponse.ok(jdService.reparse(userId, id));
    }

    @Operation(summary = "Delete a job description (soft delete)")
    @DeleteMapping("/{id}")
    public BaseResponse<Void> delete(@RequestHeader(USER_ID_HEADER) String userId, @PathVariable String id) {
        jdService.delete(userId, id);
        return BaseResponse.ok(null);
    }
}
