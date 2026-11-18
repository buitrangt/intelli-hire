package org.aibles.intellihireresume.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.dto.response.BaseResponse;
import org.aibles.intellihireresume.dto.response.ResumeFileResponse;
import org.aibles.intellihireresume.service.ResumeFileService;
import org.aibles.intellihireresume.service.ResumeFileService.DownloadedFile;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Resume File")
@RestController
@RequestMapping("/api/v1/resumes/{resumeId}/files")
@RequiredArgsConstructor
public class ResumeFileController {

    private static final String USER_ID_HEADER = "X-User-Id";

    private final ResumeFileService resumeFileService;

    @Operation(summary = "Upload the CV file (PDF or DOCX, max 5MB, one per resume)")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponse<ResumeFileResponse> upload(@RequestHeader(USER_ID_HEADER) String userId,
                                                   @PathVariable String resumeId,
                                                   @RequestPart("file") MultipartFile file) {
        return BaseResponse.ok(resumeFileService.upload(userId, resumeId, file));
    }

    @Operation(summary = "Get the CV file metadata")
    @GetMapping
    public BaseResponse<ResumeFileResponse> get(@RequestHeader(USER_ID_HEADER) String userId,
                                                @PathVariable String resumeId) {
        return BaseResponse.ok(resumeFileService.get(userId, resumeId));
    }

    @Operation(summary = "Download the CV file")
    @GetMapping("/download")
    public ResponseEntity<byte[]> download(@RequestHeader(USER_ID_HEADER) String userId,
                                           @PathVariable String resumeId) {
        DownloadedFile file = resumeFileService.download(userId, resumeId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.originalName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(file.fileType().getMimeType()))
                .contentLength(file.content().length)
                .body(file.content());
    }

    @Operation(summary = "Delete the CV file")
    @DeleteMapping
    public BaseResponse<Void> delete(@RequestHeader(USER_ID_HEADER) String userId,
                                     @PathVariable String resumeId) {
        resumeFileService.delete(userId, resumeId);
        return BaseResponse.ok(null);
    }
}
