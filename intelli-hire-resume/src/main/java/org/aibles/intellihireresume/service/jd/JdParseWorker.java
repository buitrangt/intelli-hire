package org.aibles.intellihireresume.service.jd;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.config.AsyncConfig;
import org.aibles.intellihireresume.entity.JobDescription.Requirements;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.service.ai.AiJdParser;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** Runs one PARSE_JD entry on a worker thread: claim -> AI reads the JD -> PARSED, or FAILED with the reason. */
@Slf4j
@Component
@RequiredArgsConstructor
public class JdParseWorker {

    private final JdParseStateService state;
    private final AiJdParser aiJdParser;

    @Async(AsyncConfig.WORKER_POOL)
    public void process(String jdId) {
        Optional<String> text = state.claim(jdId);
        if (text.isEmpty()) {
            log.debug("JD parse {} skipped: deleted, edited, finished or taken by another worker", jdId);
            return;
        }
        long start = System.currentTimeMillis();
        try {
            Requirements requirements = aiJdParser.parse(text.get());
            state.parsed(jdId, requirements);
            log.info("JD {} parsed in {} ms: {} must-have, {} nice-to-have skills", jdId,
                    System.currentTimeMillis() - start, requirements.mustHaveSkills().size(),
                    requirements.niceToHaveSkills().size());
        } catch (BaseException e) {
            failQuietly(jdId, e.getErrorCode().getMessage());
        } catch (RuntimeException e) {
            log.error("JD parse {} crashed", jdId, e);
            failQuietly(jdId, "Unexpected error: " + e.getClass().getSimpleName());
        }
    }

    private void failQuietly(String jdId, String reason) {
        log.warn("JD parse {} failed: {}", jdId, reason);
        try {
            state.fail(jdId, reason);
        } catch (RuntimeException e) {
            // Left PARSING; JdQueueRecovery fails it after the timeout.
            log.error("Could not mark JD {} as failed", jdId, e);
        }
    }
}
