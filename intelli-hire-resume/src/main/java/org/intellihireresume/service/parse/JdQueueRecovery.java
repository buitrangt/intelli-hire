package org.aibles.intellihireresume.service.parse;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.entity.JdAnalysis;
import org.aibles.intellihireresume.entity.JobDescription;
import org.aibles.intellihireresume.entity.enums.JdAnalysisStatus;
import org.aibles.intellihireresume.entity.enums.JdStatus;
import org.aibles.intellihireresume.repository.JdAnalysisRepository;
import org.aibles.intellihireresume.repository.JobDescriptionRepository;
import org.aibles.intellihireresume.service.jd.JdAnalysisStateService;
import org.aibles.intellihireresume.service.jd.JdParseStateService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * ParseJobScheduler.recover() for JD work, with the same timeouts: an entry lost from Redis is pushed again,
 * a parse or analysis left running by a stopped service is failed so the user can retry.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JdQueueRecovery {

    private final ParseQueue queue;
    private final JobDescriptionRepository jdRepository;
    private final JdParseStateService jdState;
    private final JdAnalysisRepository analysisRepository;
    private final JdAnalysisStateService analysisState;

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void recover() {
        Instant now = Instant.now();
        for (JobDescription jd : jdRepository.findByStatusAndUpdatedAtBefore(JdStatus.UPLOADED,
                now.minus(ParseJobScheduler.QUEUED_TOO_LONG))) {
            if (!push(QueuedWorkType.PARSE_JD, jd.getId())) {
                return;
            }
        }
        for (JobDescription jd : jdRepository.findByStatusAndParseStartedAtBefore(JdStatus.PARSING,
                now.minus(ParseJobScheduler.RUNNING_TOO_LONG))) {
            jdState.fail(jd.getId(), ParseJobScheduler.TIMED_OUT);
            log.warn("JD parse {} timed out after {}", jd.getId(), ParseJobScheduler.RUNNING_TOO_LONG);
        }
        for (JdAnalysis a : analysisRepository.findByStatusAndUpdatedAtBefore(JdAnalysisStatus.QUEUED,
                now.minus(ParseJobScheduler.QUEUED_TOO_LONG))) {
            if (!push(QueuedWorkType.ANALYZE_MATCH, a.getId())) {
                return;
            }
        }
        for (JdAnalysis a : analysisRepository.findByStatusAndStartedAtBefore(JdAnalysisStatus.RUNNING,
                now.minus(ParseJobScheduler.RUNNING_TOO_LONG))) {
            analysisState.fail(a.getId(), ParseJobScheduler.TIMED_OUT);
            log.warn("JD analysis {} timed out after {}", a.getId(), ParseJobScheduler.RUNNING_TOO_LONG);
        }
    }

    /** False when Redis is down: stop this sweep, the next one retries. */
    private boolean push(QueuedWorkType type, String id) {
        try {
            queue.push(type.encode(id));
            log.info("Re-queued stuck {} {}", type, id);
            return true;
        } catch (RuntimeException e) {
            log.warn("Could not re-queue {} {}: {}", type, id, e.toString());
            return false;
        }
    }
}
