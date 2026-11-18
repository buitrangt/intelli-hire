package org.aibles.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.Optional;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.ResumeParseJob;
import org.aibles.intellihireresume.entity.enums.JobStatus;
import org.aibles.intellihireresume.entity.enums.JobType;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.ParseJobMapper;
import org.aibles.intellihireresume.repository.ResumeFileRepository;
import org.aibles.intellihireresume.repository.ResumeParseJobRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.service.parse.ParseJobQueuedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class ParseJobServiceImplTest {

    private static final String USER = "u1";
    private static final String RESUME = "r1";
    private static final String JOB = "j1";

    @Mock ResumeRepository resumeRepository;
    @Mock ResumeFileRepository resumeFileRepository;
    @Mock ResumeParseJobRepository jobRepository;
    @Mock ParseJobMapper parseJobMapper;
    @Mock ApplicationEventPublisher events;
    @InjectMocks ParseJobServiceImpl parseJobService;

    private void resumeIsOwned() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER))
                .thenReturn(Optional.of(Resume.builder().build()));
    }

    private ResumeParseJob job(JobStatus status) {
        ResumeParseJob j = ResumeParseJob.builder().resumeId(RESUME).status(status).jobType(JobType.PARSE).build();
        j.setId(JOB);
        return j;
    }

    private void saveReturnsWithId() {
        when(jobRepository.save(any())).thenAnswer(inv -> {
            ResumeParseJob j = inv.getArgument(0);
            if (j.getId() == null) {
                j.setId(JOB);
            }
            return j;
        });
    }

    @Test
    void createOrReset_resumeOfAnotherUser_throwsRes001() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> parseJobService.createOrReset(USER, RESUME, JobType.REPARSE))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.RES_001);
        verify(jobRepository, never()).save(any());
    }

    @Test
    void createOrReset_resumeWithoutFile_throwsFile001() {
        resumeIsOwned();
        when(resumeFileRepository.existsByResumeId(RESUME)).thenReturn(false);

        assertThatThrownBy(() -> parseJobService.createOrReset(USER, RESUME, JobType.REPARSE))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_001);
    }

    @Test
    void createOrReset_jobStillRunning_throwsJob003() {
        resumeIsOwned();
        when(resumeFileRepository.existsByResumeId(RESUME)).thenReturn(true);
        when(jobRepository.findByResumeId(RESUME)).thenReturn(Optional.of(job(JobStatus.RUNNING)));

        assertThatThrownBy(() -> parseJobService.createOrReset(USER, RESUME, JobType.REPARSE))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.JOB_003);
        verify(events, never()).publishEvent(any());
    }

    @Test
    void queue_firstTime_createsQueuedJobAndPublishesEvent() {
        when(jobRepository.findByResumeId(RESUME)).thenReturn(Optional.empty());
        saveReturnsWithId();

        parseJobService.queue(RESUME, JobType.PARSE);

        ArgumentCaptor<ResumeParseJob> saved = ArgumentCaptor.forClass(ResumeParseJob.class);
        verify(jobRepository).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(JobStatus.QUEUED);
        assertThat(saved.getValue().getResumeId()).isEqualTo(RESUME);
        verify(events).publishEvent(new ParseJobQueuedEvent(JOB));
    }

    @Test
    void createOrReset_failedJob_isResetButKeepsRetryCount() {
        resumeIsOwned();
        when(resumeFileRepository.existsByResumeId(RESUME)).thenReturn(true);
        ResumeParseJob failed = job(JobStatus.FAILED);
        failed.setProgress(40);
        failed.setRetryCount(2);
        failed.setErrorMessage("No text found");
        failed.setStartedAt(Instant.now());
        failed.setFinishedAt(Instant.now());
        when(jobRepository.findByResumeId(RESUME)).thenReturn(Optional.of(failed));
        saveReturnsWithId();

        parseJobService.createOrReset(USER, RESUME, JobType.REPARSE);

        assertThat(failed.getStatus()).isEqualTo(JobStatus.QUEUED);
        assertThat(failed.getJobType()).isEqualTo(JobType.REPARSE);
        assertThat(failed.getProgress()).isZero();
        assertThat(failed.getErrorMessage()).isNull();
        assertThat(failed.getStartedAt()).isNull();
        assertThat(failed.getFinishedAt()).isNull();
        assertThat(failed.getRetryCount()).isEqualTo(2);
        verify(events).publishEvent(new ParseJobQueuedEvent(JOB));
    }

    @Test
    void cancel_queuedJob_becomesCanceled() {
        when(jobRepository.findById(JOB)).thenReturn(Optional.of(job(JobStatus.QUEUED)));
        resumeIsOwned();
        saveReturnsWithId();

        parseJobService.cancel(USER, JOB);

        ArgumentCaptor<ResumeParseJob> saved = ArgumentCaptor.forClass(ResumeParseJob.class);
        verify(jobRepository).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(JobStatus.CANCELED);
    }

    @Test
    void cancel_runningJob_throwsJob002() {
        when(jobRepository.findById(JOB)).thenReturn(Optional.of(job(JobStatus.RUNNING)));
        resumeIsOwned();

        assertThatThrownBy(() -> parseJobService.cancel(USER, JOB))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.JOB_002);
        verify(jobRepository, never()).save(any());
    }

    @Test
    void get_jobOfAnotherUsersResume_throwsJob001() {
        when(jobRepository.findById(JOB)).thenReturn(Optional.of(job(JobStatus.QUEUED)));
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> parseJobService.get(USER, JOB))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.JOB_001);
    }
}
