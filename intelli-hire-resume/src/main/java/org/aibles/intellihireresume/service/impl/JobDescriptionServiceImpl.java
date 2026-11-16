package org.aibles.intellihireresume.service.impl;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.dto.request.CreateJobDescriptionRequest;
import org.aibles.intellihireresume.dto.request.UpdateJobDescriptionRequest;
import org.aibles.intellihireresume.dto.response.JobDescriptionResponse;
import org.aibles.intellihireresume.dto.response.PageResponse;
import org.aibles.intellihireresume.entity.JobDescription;
import org.aibles.intellihireresume.entity.enums.FileType;
import org.aibles.intellihireresume.entity.enums.JdSourceType;
import org.aibles.intellihireresume.entity.enums.JdStatus;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.JobDescriptionMapper;
import org.aibles.intellihireresume.repository.JobDescriptionRepository;
import org.aibles.intellihireresume.service.JobDescriptionService;
import org.aibles.intellihireresume.service.extract.TextExtractor;
import org.aibles.intellihireresume.service.parse.ParseJobQueuedEvent;
import org.aibles.intellihireresume.service.parse.QueuedWorkType;
import org.aibles.intellihireresume.service.storage.ObjectStorageService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobDescriptionServiceImpl implements JobDescriptionService {

    /** Plan section 9: a JD is far shorter; the limit bounds the AI prompt and the bill. */
    public static final int MAX_TEXT_CHARS = 30_000;
    static final int MAX_PAGE_SIZE = 50;
    static final long MAX_FILE_BYTES = 5L * 1024 * 1024;

    private final JobDescriptionRepository jdRepository;
    private final JobDescriptionMapper jdMapper;
    private final ObjectStorageService storage;
    private final TextExtractor textExtractor;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional
    public JobDescriptionResponse create(String userId, CreateJobDescriptionRequest request) {
        JobDescription saved = jdRepository.save(JobDescription.builder()
                .userId(userId)
                .title(request.getTitle().strip())
                .companyName(blankToNull(request.getCompanyName()))
                .sourceType(JdSourceType.TEXT)
                .rawText(checkedText(request.getRawText()))
                .status(JdStatus.UPLOADED)
                .build());
        queueParse(saved);
        log.info("Created job description {} from pasted text ({} chars)", saved.getId(), saved.getRawText().length());
        return jdMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public JobDescriptionResponse upload(String userId, String title, String companyName, MultipartFile file) {
        String cleanTitle = blankToNull(title);
        String cleanCompany = blankToNull(companyName);
        if (cleanTitle == null || cleanTitle.length() > 255 || (cleanCompany != null && cleanCompany.length() > 255)) {
            throw new BaseException(ErrorCode.COM_001);
        }
        FileType type = validate(file);
        byte[] content = readBytes(file);
        String text = extract(content, type);
        boolean truncated = text.length() > MAX_TEXT_CHARS;
        if (truncated) {
            log.warn("Job description file has {} chars, keeping the first {}", text.length(), MAX_TEXT_CHARS);
            text = text.substring(0, MAX_TEXT_CHARS);
        }

        // UUID key: the user's file name may contain spaces or clash with another upload.
        String key = "job-descriptions/" + userId + "/" + UUID.randomUUID() + "." + type.getExtension();
        storage.put(key, new ByteArrayInputStream(content), content.length, type.getMimeType());
        // If the DB insert fails, remove the object so MinIO keeps no file nobody points to.
        try {
            JobDescription saved = jdRepository.save(JobDescription.builder()
                    .userId(userId)
                    .title(cleanTitle)
                    .companyName(cleanCompany)
                    .sourceType(JdSourceType.FILE)
                    .rawText(text)
                    .textTruncated(truncated)
                    .fileType(type)
                    .originalName(cutName(file.getOriginalFilename()))
                    .objectBucket(storage.bucket())
                    .objectKey(key)
                    .status(JdStatus.UPLOADED)
                    .build());
            queueParse(saved);
            log.info("Created job description {} from file {} ({} chars)", saved.getId(), key, text.length());
            return jdMapper.toResponse(saved);
        } catch (RuntimeException e) {
            storage.delete(storage.bucket(), key);
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<JobDescriptionResponse> list(String userId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(jdRepository.findByUserIdAndStatusNot(userId, JdStatus.DELETED, pageable)
                .map(jdMapper::toSummary));
    }

    @Override
    @Transactional(readOnly = true)
    public JobDescriptionResponse get(String userId, String id) {
        return jdMapper.toResponse(findOwned(userId, id));
    }

    @Override
    @Transactional
    public JobDescriptionResponse update(String userId, String id, UpdateJobDescriptionRequest request) {
        JobDescription jd = findOwned(userId, id);
        jd.setTitle(request.getTitle().strip());
        jd.setCompanyName(blankToNull(request.getCompanyName()));
        if (request.getRawText() != null) {
            String text = checkedText(request.getRawText());
            // Same text: keep the parse result (plan section 9, no second AI call for nothing).
            if (!text.equals(jd.getRawText())) {
                if (jd.getStatus() == JdStatus.PARSING) {
                    throw new BaseException(ErrorCode.JD_009);
                }
                jd.setRawText(text);
                jd.setTextTruncated(false);
                resetParse(jd);
                JobDescription saved = jdRepository.save(jd);
                queueParse(saved);
                return jdMapper.toResponse(saved);
            }
        }
        return jdMapper.toResponse(jdRepository.save(jd));
    }

    @Override
    @Transactional
    public JobDescriptionResponse reparse(String userId, String id) {
        JobDescription jd = findOwned(userId, id);
        if (jd.getStatus() == JdStatus.PARSING) {
            throw new BaseException(ErrorCode.JD_009);
        }
        resetParse(jd);
        JobDescription saved = jdRepository.save(jd);
        queueParse(saved);
        return jdMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void delete(String userId, String id) {
        JobDescription jd = findOwned(userId, id);
        jd.setStatus(JdStatus.DELETED);
        jdRepository.save(jd);
        log.info("Soft-deleted job description {}", id);
    }

    /** Back to UPLOADED with no result, so the parse runs again on the new text. */
    private static void resetParse(JobDescription jd) {
        jd.setStatus(JdStatus.UPLOADED);
        jd.setRequirements(null);
        jd.setErrorMessage(null);
        jd.setParseStartedAt(null);
    }

    /** The AI parse runs in the background; the id is pushed to Redis after this transaction commits. */
    private void queueParse(JobDescription jd) {
        events.publishEvent(new ParseJobQueuedEvent(jd.getId(), QueuedWorkType.PARSE_JD));
    }

    private JobDescription findOwned(String userId, String id) {
        return jdRepository.findByIdAndUserIdAndStatusNot(id, userId, JdStatus.DELETED)
                .orElseThrow(() -> new BaseException(ErrorCode.JD_001));
    }

    /** Pasted text: normalised like extracted text; empty or over the limit is JD_004 (the user can fix it). */
    static String checkedText(String raw) {
        String text = raw == null ? "" : TextExtractor.normalize(raw);
        if (text.isEmpty() || text.length() > MAX_TEXT_CHARS) {
            throw new BaseException(ErrorCode.JD_004);
        }
        return text;
    }

    static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    /** Same rules as a CV file (ResumeFileServiceImpl), but every file problem is JD_003. */
    private static FileType validate(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_FILE_BYTES) {
            throw new BaseException(ErrorCode.JD_003);
        }
        return FileType.fromFileName(file.getOriginalFilename())
                .orElseThrow(() -> new BaseException(ErrorCode.JD_003));
    }

    private static byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new BaseException(ErrorCode.JD_003);
        }
    }

    private String extract(byte[] content, FileType type) {
        String text;
        try {
            text = textExtractor.extract(content, type);
        } catch (BaseException unreadable) {
            throw new BaseException(ErrorCode.JD_003);
        }
        if (text.isBlank()) {
            // A scanned image PDF has no text layer.
            throw new BaseException(ErrorCode.JD_004);
        }
        return text;
    }

    /** The file name column is 255 characters; the end (with the extension) is kept. */
    static String cutName(String name) {
        String n = blankToNull(name);
        return n == null || n.length() <= 255 ? n : n.substring(n.length() - 255);
    }
}
