package org.aibles.intellihireresume.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.dto.response.CandidateProfileResponse;
import org.aibles.intellihireresume.dto.response.JdAnalysisResponse;
import org.aibles.intellihireresume.dto.response.PracticeProfileResponse;
import org.aibles.intellihireresume.entity.JdAnalysis;
import org.aibles.intellihireresume.entity.JobDescription;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.enums.JdAnalysisStatus;
import org.aibles.intellihireresume.entity.enums.JdStatus;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.JdAnalysisMapper;
import org.aibles.intellihireresume.repository.JdAnalysisRepository;
import org.aibles.intellihireresume.repository.JobDescriptionRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.service.CandidateProfileService;
import org.aibles.intellihireresume.service.JdAnalysisService;
import org.aibles.intellihireresume.service.parse.ParseJobQueuedEvent;
import org.aibles.intellihireresume.service.parse.QueuedWorkType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class JdAnalysisServiceImpl implements JdAnalysisService {

    private final JdAnalysisRepository analysisRepository;
    private final JobDescriptionRepository jdRepository;
    private final ResumeRepository resumeRepository;
    private final CandidateProfileService candidateProfileService;
    private final JdAnalysisMapper analysisMapper;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional
    public JdAnalysisResponse create(String userId, String jobDescriptionId, String resumeId) {
        JobDescription jd = findOwnedJd(userId, jobDescriptionId);
        Resume resume = resumeRepository.findByIdAndUserIdAndActiveTrue(resumeId.strip(), userId)
                .orElseThrow(() -> new BaseException(ErrorCode.RES_001));
        if (jd.getStatus() != JdStatus.PARSED || jd.getRequirements() == null) {
            throw new BaseException(ErrorCode.JD_002);
        }
        if (resume.getRawText() == null || resume.getRawText().isBlank()) {
            throw new BaseException(ErrorCode.JD_005);
        }
        JdAnalysis saved = analysisRepository.save(JdAnalysis.builder()
                .userId(userId)
                .jobDescriptionId(jd.getId())
                .resumeId(resume.getId())
                .status(JdAnalysisStatus.QUEUED)
                .build());
        // The AI call runs in the background; the id is pushed to Redis after this transaction commits.
        events.publishEvent(new ParseJobQueuedEvent(saved.getId(), QueuedWorkType.ANALYZE_MATCH));
        log.info("Queued JD analysis {} (JD {}, resume {})", saved.getId(), jd.getId(), resume.getId());
        return analysisMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<JdAnalysisResponse> listForJobDescription(String userId, String jobDescriptionId) {
        findOwnedJd(userId, jobDescriptionId);
        return analysisRepository.findByJobDescriptionIdAndUserIdOrderByCreatedAtDesc(jobDescriptionId, userId)
                .stream().map(analysisMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public JdAnalysisResponse get(String userId, String analysisId) {
        return analysisMapper.toResponse(findOwned(userId, analysisId));
    }

    @Override
    @Transactional(readOnly = true)
    public PracticeProfileResponse practiceProfile(String userId, String analysisId) {
        JdAnalysis a = findOwned(userId, analysisId);
        if (a.getStatus() != JdAnalysisStatus.COMPLETED) {
            throw new BaseException(ErrorCode.JD_008);
        }
        // The analysis outlives a later JD delete: it is the user's own result and question service needs it.
        JobDescription jd = jdRepository.findById(a.getJobDescriptionId())
                .filter(j -> userId.equals(j.getUserId()))
                .orElseThrow(() -> new BaseException(ErrorCode.JD_001));
        return new PracticeProfileResponse(a.getId(), jd.getId(), a.getResumeId(), jd.getTitle(), jd.getCompanyName(),
                jd.getRequirements(), a.getMatchScore(), a.getMissingSkills(), a.getWeakSkills(), a.getPracticePlan(),
                a.getSummary(), candidate(userId, a.getResumeId()));
    }

    /** Null when the CV was never parsed (PRF_001) or has been deleted since (RES_001). */
    private CandidateProfileResponse candidate(String userId, String resumeId) {
        try {
            return candidateProfileService.get(userId, resumeId);
        } catch (BaseException e) {
            if (e.getErrorCode() == ErrorCode.PRF_001 || e.getErrorCode() == ErrorCode.RES_001) {
                return null;
            }
            throw e;
        }
    }

    private JdAnalysis findOwned(String userId, String analysisId) {
        return analysisRepository.findByIdAndUserId(analysisId, userId)
                .orElseThrow(() -> new BaseException(ErrorCode.JD_007));
    }

    private JobDescription findOwnedJd(String userId, String jobDescriptionId) {
        return jdRepository.findByIdAndUserIdAndStatusNot(jobDescriptionId, userId, JdStatus.DELETED)
                .orElseThrow(() -> new BaseException(ErrorCode.JD_001));
    }
}
