package org.aibles.intellihireresume.service.jd;

import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.entity.JdAnalysis;
import org.aibles.intellihireresume.entity.enums.JdAnalysisStatus;
import org.aibles.intellihireresume.repository.JdAnalysisRepository;
import org.aibles.intellihireresume.service.ai.AiJdMatcher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Status changes of one JD analysis, each in its own short transaction (see JdParseStateService). */
@Service
@RequiredArgsConstructor
public class JdAnalysisStateService {

    private final JdAnalysisRepository analysisRepository;

    /** QUEUED -> RUNNING; the analysis, or empty when another worker got it. */
    @Transactional
    public Optional<JdAnalysis> claim(String analysisId) {
        if (analysisRepository.claim(analysisId, Instant.now(), JdAnalysisStatus.QUEUED, JdAnalysisStatus.RUNNING) == 0) {
            return Optional.empty();
        }
        return analysisRepository.findById(analysisId);
    }

    @Transactional
    public void complete(String analysisId, AiJdMatcher.Result result, String aiModel) {
        analysisRepository.findById(analysisId).filter(a -> a.getStatus() == JdAnalysisStatus.RUNNING).ifPresent(a -> {
            a.setMatchScore(result.matchScore());
            a.setMatchedSkills(result.matchedSkills());
            a.setMissingSkills(result.missingSkills());
            a.setWeakSkills(result.weakSkills());
            a.setPracticePlan(result.practicePlan());
            a.setSummary(result.summary());
            a.setAiModel(aiModel);
            a.setErrorMessage(null);
            a.setStatus(JdAnalysisStatus.COMPLETED);
            a.setFinishedAt(Instant.now());
        });
    }

    @Transactional
    public void fail(String analysisId, String reason) {
        analysisRepository.findById(analysisId).filter(a -> a.getStatus() == JdAnalysisStatus.RUNNING).ifPresent(a -> {
            a.setStatus(JdAnalysisStatus.FAILED);
            a.setErrorMessage(JdParseStateService.truncate(reason));
            a.setFinishedAt(Instant.now());
        });
    }
}
