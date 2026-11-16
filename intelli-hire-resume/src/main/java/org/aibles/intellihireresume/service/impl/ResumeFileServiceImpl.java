package org.aibles.intellihireresume.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.dto.response.ResumeFileResponse;
import org.aibles.intellihireresume.entity.ResumeFile;
import org.aibles.intellihireresume.entity.enums.FileType;
import org.aibles.intellihireresume.entity.enums.JobType;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.ResumeFileMapper;
import org.aibles.intellihireresume.repository.ResumeFileRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.service.ParseJobService;
import org.aibles.intellihireresume.service.ResumeFileService;
import org.aibles.intellihireresume.service.storage.ObjectStorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeFileServiceImpl implements ResumeFileService {

    private static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;

    private final ResumeRepository resumeRepository;
    private final ResumeFileRepository resumeFileRepository;
    private final ObjectStorageService storage;
    private final ResumeFileMapper resumeFileMapper;
    private final ParseJobService parseJobService;

    @Override
    @Transactional
    public ResumeFileResponse upload(String userId, String resumeId, MultipartFile file) {
        ensureOwned(userId, resumeId);
        FileType type = validate(file);
        if (resumeFileRepository.existsByResumeId(resumeId)) {
            throw new BaseException(ErrorCode.FILE_004);
        }

        // UUID key: the user's file name may contain spaces or clash with another upload.
        String key = resumeId + "/" + UUID.randomUUID() + "." + type.getExtension();
        String etag;
        try (InputStream in = file.getInputStream()) {
            etag = storage.put(key, in, file.getSize(), type.getMimeType());
        } catch (IOException e) {
            throw new BaseException(ErrorCode.FILE_002);
        }

        // If the DB insert fails, remove the object so MinIO keeps no file nobody points to.
        try {
            ResumeFile saved = resumeFileRepository.save(ResumeFile.builder()
                    .resumeId(resumeId)
                    .originalName(file.getOriginalFilename())
                    .fileType(type)
                    .fileSizeBytes(file.getSize())
                    .objectBucket(storage.bucket())
                    .objectKey(key)
                    .objectEtag(etag)
                    .build());
            // Reading the CV runs in the background; it is pushed to Redis after this commits.
            parseJobService.queue(resumeId, JobType.PARSE);
            log.info("Uploaded file {} for resume {}", key, resumeId);
            return resumeFileMapper.toResponse(saved);
        } catch (RuntimeException e) {
            storage.delete(storage.bucket(), key);
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ResumeFileResponse get(String userId, String resumeId) {
        ensureOwned(userId, resumeId);
        return resumeFileMapper.toResponse(findFile(resumeId));
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadedFile download(String userId, String resumeId) {
        ensureOwned(userId, resumeId);
        ResumeFile file = findFile(resumeId);
        byte[] content = storage.get(file.getObjectBucket(), file.getObjectKey());
        return new DownloadedFile(file.getOriginalName(), file.getFileType(), content);
    }

    @Override
    @Transactional
    public void delete(String userId, String resumeId) {
        ensureOwned(userId, resumeId);
        ResumeFile file = findFile(resumeId);
        resumeFileRepository.delete(file);
        storage.delete(file.getObjectBucket(), file.getObjectKey());
        log.info("Deleted file {} of resume {}", file.getObjectKey(), resumeId);
    }

    private void ensureOwned(String userId, String resumeId) {
        if (resumeRepository.findByIdAndUserIdAndActiveTrue(resumeId, userId).isEmpty()) {
            throw new BaseException(ErrorCode.RES_001);
        }
    }

    private ResumeFile findFile(String resumeId) {
        return resumeFileRepository.findByResumeId(resumeId)
                .orElseThrow(() -> new BaseException(ErrorCode.FILE_001));
    }

    private FileType validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BaseException(ErrorCode.FILE_002);
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new BaseException(ErrorCode.FILE_003);
        }
        return FileType.fromFileName(file.getOriginalFilename())
                .orElseThrow(() -> new BaseException(ErrorCode.FILE_002));
    }
}
