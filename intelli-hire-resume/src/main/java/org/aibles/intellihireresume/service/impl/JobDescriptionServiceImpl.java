package org.aibles.intellihireresume.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.dto.request.CreateJobDescriptionRequest;
import org.aibles.intellihireresume.dto.request.UpdateJobDescriptionRequest;
import org.aibles.intellihireresume.dto.response.JobDescriptionResponse;
import org.aibles.intellihireresume.dto.response.PageResponse;
import org.aibles.intellihireresume.entity.JobDescription;
import org.aibles.intellihireresume.entity.enums.JdSourceType;
import org.aibles.intellihireresume.entity.enums.JdStatus;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.JobDescriptionMapper;
import org.aibles.intellihireresume.repository.JobDescriptionRepository;
import org.aibles.intellihireresume.service.JobDescriptionService;
import org.aibles.intellihireresume.service.extract.TextExtractor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobDescriptionServiceImpl implements JobDescriptionService {

    /** Plan section 9: a JD is far shorter; the limit bounds the AI prompt and the bill. */
    public static final int MAX_TEXT_CHARS = 30_000;
    static final int MAX_PAGE_SIZE = 50;

    private final JobDescriptionRepository jdRepository;
    private final JobDescriptionMapper jdMapper;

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
        log.info("Created job description {} from pasted text ({} chars)", saved.getId(), saved.getRawText().length());
        return jdMapper.toResponse(saved);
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
            }
        }
        return jdMapper.toResponse(jdRepository.save(jd));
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
}
