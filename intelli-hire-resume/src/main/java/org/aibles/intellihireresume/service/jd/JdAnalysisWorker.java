package org.aibles.intellihireresume.service.jd;

import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.config.AiProperties;
import org.aibles.intellihireresume.config.AsyncConfig;
import org.aibles.intellihireresume.entity.JdAnalysis;
import org.aibles.intellihireresume.entity.JobDescription;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.ResumeSkill;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.repository.JobDescriptionRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.repository.ResumeSkillRepository;
import org.aibles.intellihireresume.service.ai.AiJdMatcher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Runs one ANALYZE_MATCH entry: claim -> JD requirements + CV text (+ skills read from the CV, when parsed)
 * -> AI compares them -> COMPLETED, or FAILED with the reason.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JdAnalysisWorker {

    static final String NO_JD = "The job description no longer has parsed requirements";

    private final JdAnalysisStateService state;
    private final JobDescriptionRepository jdRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeSkillRepository resumeSkillRepository;
    private final AiJdMatcher aiJdMatcher;
    private final AiProperties aiProperties;

    @Async(AsyncConfig.WORKER_POOL)
    public void process(String analysisId) {
        Optional<JdAnalysis> claimed = state.claim(analysisId);
        if (claimed.isEmpty()) {
            log.debug("JD analysis {} skipped: finished or taken by another worker", analysisId);
            return;
        }
        JdAnalysis analysis = claimed.get();
        long start = System.currentTimeMillis();
        try {
            JobDescription.Requirements requirements = jdRepository.findById(analysis.getJobDescriptionId())
                    .map(JobDescription::getRequirements)
                    .orElseThrow(() -> new AnalysisFailure(NO_JD));
            String cvText = resumeRepository.findById(analysis.getResumeId())
                    .map(Resume::getRawText)
                    .filter(t -> !t.isBlank())
                    .orElseThrow(() -> new AnalysisFailure(ErrorCode.JD_005.getMessage()));
            List<String> skills = resumeSkillRepository.findByResumeIdOrderByPrimaryDescCreatedAtAsc(analysis.getResumeId())
                    .stream().map(JdAnalysisWorker::describe).toList();

            AiJdMatcher.Result result = aiJdMatcher.match(requirements, cvText, skills);
            state.complete(analysisId, result, model());
            log.info("JD analysis {} completed in {} ms: score {}, {} practice items", analysisId,
                    System.currentTimeMillis() - start, result.matchScore(), result.practicePlan().size());
        } catch (AnalysisFailure e) {
            failQuietly(analysisId, e.getMessage());
        } catch (BaseException e) {
            failQuietly(analysisId, e.getErrorCode().getMessage());
        } catch (RuntimeException e) {
            log.error("JD analysis {} crashed", analysisId, e);
            failQuietly(analysisId, "Unexpected error: " + e.getClass().getSimpleName());
        }
    }

    /** "Java (ADVANCED, 3.0 years): built REST APIs with Spring". */
    static String describe(ResumeSkill rs) {
        StringBuilder line = new StringBuilder(rs.getSkill().getName());
        String level = rs.getProficiencyLevel() == null ? null : rs.getProficiencyLevel().name();
        if (level != null || rs.getYearsExperience() != null) {
            line.append(" (").append(level == null ? "" : level)
                    .append(level != null && rs.getYearsExperience() != null ? ", " : "")
                    .append(rs.getYearsExperience() == null ? "" : rs.getYearsExperience() + " years").append(')');
        }
        if (rs.getEvidenceText() != null) {
            line.append(": ").append(rs.getEvidenceText());
        }
        return line.toString();
    }

    private String model() {
        AiProperties.OpenRouter openrouter = aiProperties.openrouter();
        String model = openrouter == null ? null : openrouter.model();
        if (model == null || model.isBlank()) {
            return null;
        }
        return model.length() <= 100 ? model : model.substring(0, 100);
    }

    private void failQuietly(String analysisId, String reason) {
        log.warn("JD analysis {} failed: {}", analysisId, reason);
        try {
            state.fail(analysisId, reason);
        } catch (RuntimeException e) {
            // Left RUNNING; JdQueueRecovery fails it after the timeout.
            log.error("Could not mark JD analysis {} as failed", analysisId, e);
        }
    }

    /** An expected reason to stop (JD or CV text missing), not a bug. */
    static class AnalysisFailure extends RuntimeException {
        AnalysisFailure(String message) {
            super(message);
        }
    }
}
