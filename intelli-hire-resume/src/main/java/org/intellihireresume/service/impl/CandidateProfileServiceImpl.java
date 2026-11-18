package org.aibles.intellihireresume.service.impl;

import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.dto.response.CandidateProfileResponse;
import org.aibles.intellihireresume.dto.response.CandidateProfileResponse.EducationItem;
import org.aibles.intellihireresume.dto.response.CandidateProfileResponse.ExperienceItem;
import org.aibles.intellihireresume.dto.response.CandidateProfileResponse.ReviewDigest;
import org.aibles.intellihireresume.dto.response.CandidateProfileResponse.SkillItem;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.ResumeSkill;
import org.aibles.intellihireresume.entity.ResumeSkillProfile;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.repository.ResumeEducationRepository;
import org.aibles.intellihireresume.repository.ResumeExperienceRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.repository.ResumeReviewRepository;
import org.aibles.intellihireresume.repository.ResumeSkillProfileRepository;
import org.aibles.intellihireresume.repository.ResumeSkillRepository;
import org.aibles.intellihireresume.service.CandidateProfileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CandidateProfileServiceImpl implements CandidateProfileService {

    private final ResumeRepository resumeRepository;
    private final ResumeSkillProfileRepository profileRepository;
    private final ResumeSkillRepository resumeSkillRepository;
    private final ResumeExperienceRepository experienceRepository;
    private final ResumeEducationRepository educationRepository;
    private final ResumeReviewRepository reviewRepository;

    @Override
    @Transactional(readOnly = true)
    public CandidateProfileResponse get(String userId, String resumeId) {
        Resume resume = resumeRepository.findByIdAndUserIdAndActiveTrue(resumeId, userId)
                .orElseThrow(() -> new BaseException(ErrorCode.RES_001));
        ResumeSkillProfile p = profileRepository.findByResumeId(resumeId)
                .orElseThrow(() -> new BaseException(ErrorCode.PRF_001));

        return new CandidateProfileResponse(resumeId, resume.getTitle(), p.getSeniority(), p.getYearsEstimated(),
                p.getPracticeMonths(), p.getCodeLevel(), p.getCodeLevelReason(), p.getSummary(), p.getTopSkills(),
                resumeSkillRepository.findByResumeIdOrderByPrimaryDescCreatedAtAsc(resumeId).stream()
                        .map(CandidateProfileServiceImpl::skill).toList(),
                experienceRepository.findByResumeIdOrderByStartDateDesc(resumeId).stream()
                        .map(e -> new ExperienceItem(e.getCompany(), e.getTitle(), e.getType(), e.getStartDate(),
                                e.getEndDate(), e.isCurrent()))
                        .toList(),
                educationRepository.findByResumeIdOrderByStartYearDesc(resumeId).stream()
                        .map(e -> new EducationItem(e.getSchool(), e.getDegree(), e.getField(), e.getStartYear(),
                                e.getEndYear()))
                        .toList(),
                p.getSignals(),
                reviewRepository.findByResumeId(resumeId)
                        .map(r -> new ReviewDigest(r.getOverallScore(), r.getWeaknesses(), r.getClaimChecks()))
                        .orElse(null));
    }

    private static SkillItem skill(ResumeSkill rs) {
        return new SkillItem(rs.getSkill().getName(), rs.getSkill().getType().name(), rs.getSkill().getCategory(),
                rs.getProficiencyLevel() == null ? null : rs.getProficiencyLevel().name(), rs.getYearsExperience(),
                rs.getConfidenceScore(), rs.isPrimary(), rs.getEvidenceText());
    }
}
