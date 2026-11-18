package org.aibles.intellihireresume.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.dto.response.ParseJobResponse;
import org.aibles.intellihireresume.entity.ResumeParseJob;
import org.aibles.intellihireresume.entity.enums.JobStatus;
import org.aibles.intellihireresume.entity.enums.JobType;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.ParseJobMapper;
import org.aibles.intellihireresume.repository.ResumeFileRepository;
import org.aibles.intellihireresume.repository.ResumeParseJobRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.service.ParseJobService;
import org.aibles.intellihireresume.service.parse.ParseJobQueuedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParseJobServiceImpl implements ParseJobService {

    private final ResumeRepository resumeRepository;
    private final ResumeFileRepository resumeFileRepository;
    private final ResumeParseJobRepository jobRepository;
    private final ParseJobMapper parseJobMapper;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional
    public ParseJobResponse createOrReset(String userId, String resumeId, JobType type) {
        ensureOwned(userId, resumeId);
        if (!resumeFileRepository.existsByResumeId(resumeId)) {
            throw new BaseException(ErrorCode.FILE_001);
        }
        return parseJobMapper.toResponse(resetAndQueue(resumeId, type));
    }

    @Override
    @Transactional
    public void queue(String resumeId, JobType type) {
        resetAndQueue(resumeId, type);
    }

    @Override
    @Transactional(readOnly = true)
    public ParseJobResponse get(String userId, String jobId) {
        return parseJobMapper.toResponse(findOwnedJob(userId, jobId));
    }

    @Override
    @Transactional(readOnly = true)
    public ParseJobResponse getByResume(String userId, String resumeId) {
        ensureOwned(userId, resumeId);
        return jobRepository.findByResumeId(resumeId)
                .map(parseJobMapper::toResponse)
                .orElseThrow(() -> new BaseException(ErrorCode.JOB_001));
    }

    @Override
    @Transactional
    public ParseJobResponse cancel(String userId, String jobId) {
        ResumeParseJob job = findOwnedJob(userId, jobId);
        if (job.getStatus() != JobStatus.QUEUED) {
            throw new BaseException(ErrorCode.JOB_002);
        }
        job.setStatus(JobStatus.CANCELED);
        log.info("Canceled parse job {} of resume {}", jobId, job.getResumeId());
        return parseJobMapper.toResponse(jobRepository.save(job));
    }

    /** One job row per resume: reuse it, refuse while it is still QUEUED or RUNNING. */
    private ResumeParseJob resetAndQueue(String resumeId, JobType type) {
        ResumeParseJob job = jobRepository.findByResumeId(resumeId)
                .orElseGet(() -> ResumeParseJob.builder().resumeId(resumeId).build());
        if (job.getStatus() != null && job.getStatus().isActive()) {
            throw new BaseException(ErrorCode.JOB_003);
        }
        job.setStatus(JobStatus.QUEUED);
        job.setJobType(type);
        job.setProgress(0);
        job.setErrorMessage(null);
        job.setStartedAt(null);
        job.setFinishedAt(null);
        ResumeParseJob saved = jobRepository.save(job);
        events.publishEvent(new ParseJobQueuedEvent(saved.getId()));
        log.info("Queued {} job {} for resume {}", type, saved.getId(), resumeId);
        return saved;
    }

    /** A job of someone else's resume is reported as not found, so ids cannot be probed. */
    private ResumeParseJob findOwnedJob(String userId, String jobId) {
        ResumeParseJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new BaseException(ErrorCode.JOB_001));
        if (resumeRepository.findByIdAndUserIdAndActiveTrue(job.getResumeId(), userId).isEmpty()) {
            throw new BaseException(ErrorCode.JOB_001);
        }
        return job;
    }

    private void ensureOwned(String userId, String resumeId) {
        if (resumeRepository.findByIdAndUserIdAndActiveTrue(resumeId, userId).isEmpty()) {
            throw new BaseException(ErrorCode.RES_001);
        }
    }
}
