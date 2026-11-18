package org.aibles.intellihireresume.service.jd;

import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.entity.JobDescription;
import org.aibles.intellihireresume.entity.JobDescription.Requirements;
import org.aibles.intellihireresume.entity.enums.JdStatus;
import org.aibles.intellihireresume.repository.JobDescriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Status changes of a JD parse, each in its own short transaction (the AI call must not hold one open).
 * Same split as ParseJobStateService / ParseWorker. A result is only written while the JD is still PARSING,
 * so a JD deleted during the AI call stays deleted.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JdParseStateService {

    static final int MAX_ERROR_LENGTH = 1000;

    private final JobDescriptionRepository jdRepository;

    /** UPLOADED -> PARSING; the JD text, or empty when another worker got it or it was deleted / edited. */
    @Transactional
    public Optional<String> claim(String jdId) {
        if (jdRepository.claim(jdId, Instant.now(), JdStatus.UPLOADED, JdStatus.PARSING) == 0) {
            return Optional.empty();
        }
        return jdRepository.findById(jdId).map(JobDescription::getRawText);
    }

    @Transactional
    public void parsed(String jdId, Requirements requirements) {
        jdRepository.findById(jdId).filter(jd -> jd.getStatus() == JdStatus.PARSING).ifPresentOrElse(jd -> {
            jd.setRequirements(requirements);
            jd.setErrorMessage(null);
            jd.setStatus(JdStatus.PARSED);
        }, () -> log.info("JD {} changed while parsing; result dropped", jdId));
    }

    @Transactional
    public void fail(String jdId, String reason) {
        jdRepository.findById(jdId).filter(jd -> jd.getStatus() == JdStatus.PARSING).ifPresent(jd -> {
            jd.setStatus(JdStatus.FAILED);
            jd.setErrorMessage(truncate(reason));
        });
    }

    static String truncate(String reason) {
        if (reason == null) {
            return null;
        }
        return reason.length() <= MAX_ERROR_LENGTH ? reason : reason.substring(0, MAX_ERROR_LENGTH);
    }
}
