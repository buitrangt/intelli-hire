package org.aibles.intellihireresume.service.parse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Pushes the job id to Redis AFTER the transaction commits. Pushing earlier could let a worker
 * pop the id before the QUEUED row is visible, find nothing to claim and drop the job.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ParseJobQueuedListener {

    private final ParseQueue queue;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onQueued(ParseJobQueuedEvent event) {
        try {
            queue.push(event.queueEntry());
        } catch (RuntimeException e) {
            // The job stays QUEUED in Postgres; ParseJobScheduler.recover() pushes it again later.
            log.error("Could not push parse job {} to Redis, recovery will retry: {}", event.jobId(), e.toString());
        }
    }
}
