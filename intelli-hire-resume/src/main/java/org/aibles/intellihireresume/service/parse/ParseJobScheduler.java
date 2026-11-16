package org.aibles.intellihireresume.service.parse;

import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.entity.ResumeParseJob;
import org.aibles.intellihireresume.entity.enums.JobStatus;
import org.aibles.intellihireresume.repository.ResumeParseJobRepository;
import org.aibles.intellihireresume.service.jd.JdAnalysisWorker;
import org.aibles.intellihireresume.service.jd.JdParseWorker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * dispatch(): every few seconds, takes entries off the Redis queue and hands each to its worker
 * (CV parse, JD parse, JD analysis; see QueuedWorkType).
 * recover(): every minute, repairs jobs that Redis or a crash left behind.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ParseJobScheduler {

    static final Duration QUEUED_TOO_LONG = Duration.ofMinutes(2);
    static final Duration RUNNING_TOO_LONG = Duration.ofMinutes(10);
    static final String TIMED_OUT = "Parsing took too long and was stopped; please try again";

    private final ParseQueue queue;
    private final ParseWorker worker;
    private final JdParseWorker jdParseWorker;
    private final JdAnalysisWorker jdAnalysisWorker;
    private final ParseJobStateService state;
    private final ResumeParseJobRepository jobRepository;

    @Value("${application.worker.pool-size:10}")
    private int batchSize;

    @Scheduled(fixedDelayString = "${application.parse.poll-interval-ms:5000}")
    public void dispatch() {
        try {
            for (int i = 0; i < batchSize; i++) {
                String entry = queue.pop();
                if (entry == null) {
                    return;
                }
                route(QueuedWorkType.decode(entry));
            }
        } catch (RuntimeException e) {
            log.warn("Parse queue poll failed (is Redis running?): {}", e.toString());
        }
    }

    private void route(QueuedWorkType.Entry entry) {
        switch (entry.type()) {
            case RESUME_PARSE -> worker.process(entry.id());
            case PARSE_JD -> jdParseWorker.process(entry.id());
            case ANALYZE_MATCH -> jdAnalysisWorker.process(entry.id());
        }
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void recover() {
        Instant now = Instant.now();
        // Id lost (Redis down when it was queued, or restarted): push it again. A duplicate id
        // is harmless because only one worker can claim a QUEUED job.
        for (ResumeParseJob job : jobRepository.findByStatusAndUpdatedAtBefore(JobStatus.QUEUED, now.minus(QUEUED_TOO_LONG))) {
            try {
                queue.push(job.getId());
                log.info("Re-queued stuck parse job {}", job.getId());
            } catch (RuntimeException e) {
                log.warn("Could not re-queue parse job {}: {}", job.getId(), e.toString());
                return;
            }
        }
        // Service stopped in the middle of a job: without this it stays RUNNING forever and
        // the user can never parse again (JOB_003).
        for (ResumeParseJob job : jobRepository.findByStatusAndStartedAtBefore(JobStatus.RUNNING, now.minus(RUNNING_TOO_LONG))) {
            state.fail(job.getId(), TIMED_OUT);
            log.warn("Parse job {} timed out after {}", job.getId(), RUNNING_TOO_LONG);
        }
    }
}
