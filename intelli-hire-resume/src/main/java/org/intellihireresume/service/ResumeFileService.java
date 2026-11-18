package org.aibles.intellihireresume.service;

import org.aibles.intellihireresume.dto.response.ResumeFileResponse;
import org.aibles.intellihireresume.entity.enums.FileType;
import org.springframework.web.multipart.MultipartFile;

public interface ResumeFileService {

    ResumeFileResponse upload(String userId, String resumeId, MultipartFile file);

    ResumeFileResponse get(String userId, String resumeId);

    DownloadedFile download(String userId, String resumeId);

    void delete(String userId, String resumeId);

    /** File bytes plus name and type, so the controller can send it to the browser as a download. */
    record DownloadedFile(String originalName, FileType fileType, byte[] content) {
    }
}
