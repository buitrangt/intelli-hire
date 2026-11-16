package org.aibles.intellihireresume.service.parse;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.ResumeParseJob;
import org.aibles.intellihireresume.entity.enums.JobStatus;
import org.aibles.intellihireresume.entity.enums.ResumeStatus;
import org.aibles.intellihireresume.repository.ResumeParseJobRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every status change of a job and its resume, each in its own short transaction.
 * Kept apart from ParseWorker because Spring's @Transactional does not apply when a class
 * calls its own methods, and the slow work (download, extract) must not hold a transaction open.
 */
@Service
@RequiredArgsConstructor
public class ParseJobStateService {

    static final int MAX_ERROR_LENGTH = 1000;

    private final ResumeParseJobRepository jobRepository;
    private final ResumeRepository resumeRepository;

    /** QUEUED -> RUNNING and resume -> PARSING. False if another worker got it or it was canceled. */
    @Transactional
    public boolean claim(String jobId) {
        if (jobRepository.claim(jobId, Instant.now(), JobStatus.QUEUED, JobStatus.RUNNING) == 0) {
            return false;
        }
        jobRepository.findById(jobId).ifPresent(job -> setResumeStatus(job.getResumeId(), ResumeStatus.PARSING));
        return true;
    }

    @Transactional
    public void progress(String jobId, int progress) {
        jobRepository.findById(jobId).ifPresent(job -> job.setProgress(progress));
    }

    /**
     * Saves the extracted text before the AI step, so a failed or slow AI call still leaves
     * the text on the resume (a reparse or the user can work from it).
     */
    @Transactional
    public void saveText(String jobId, String rawText) {
        ResumeParseJob job = jobRepository.findById(jobId).orElseThrow();
        resumeRepository.findById(job.getResumeId()).ifPresent(resume -> resume.setRawText(rawText));
        job.setProgress(60);
    }

    /** job -> SUCCEEDED, resume -> COMPLETED. */
    @Transactional
    public void succeed(String jobId) {
        ResumeParseJob job = jobRepository.findById(jobId).orElseThrow();
        setResumeStatus(job.getResumeId(), ResumeStatus.COMPLETED);
        job.setStatus(JobStatus.SUCCEEDED);
        job.setProgress(100);
        job.setFinishedAt(Instant.now());
    }

    /** job -> FAILED with the reason, retry count +1, resume -> FAILED. */
    @Transactional
    public void fail(String jobId, String reason) {
        ResumeParseJob job = jobRepository.findById(jobId).orElseThrow();
        job.setStatus(JobStatus.FAILED);
        job.setErrorMessage(truncate(reason));
        job.setRetryCount(job.getRetryCount() + 1);
        job.setFinishedAt(Instant.now());
        setResumeStatus(job.getResumeId(), ResumeStatus.FAILED);
    }

    private void setResumeStatus(String resumeId, ResumeStatus status) {
        resumeRepository.findById(resumeId).ifPresent((Resume resume) -> resume.setStatus(status));
    }

    static String truncate(String reason) {
        if (reason == null) {
            return null;
        }
        return reason.length() <= MAX_ERROR_LENGTH ? reason : reason.substring(0, MAX_ERROR_LENGTH);
    }
}
