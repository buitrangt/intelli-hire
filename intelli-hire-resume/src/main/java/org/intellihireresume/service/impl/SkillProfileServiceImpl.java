package org.intellihireresume.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihireresume.dto.request.UpdateSkillProfileRequest;
import org.intellihireresume.dto.response.SkillProfileResponse;
import org.intellihireresume.entity.ResumeExperience;
import org.intellihireresume.entity.ResumeSkill;
import org.intellihireresume.entity.ResumeSkillProfile;
import org.intellihireresume.entity.enums.CodeLevel;
import org.intellihireresume.exception.BaseException;
import org.intellihireresume.exception.ErrorCode;
import org.intellihireresume.mapper.SkillProfileMapper;
import org.intellihireresume.repository.ResumeEducationRepository;
import org.intellihireresume.repository.ResumeExperienceRepository;
import org.intellihireresume.repository.ResumeRepository;
import org.intellihireresume.repository.ResumeSkillProfileRepository;
import org.intellihireresume.repository.ResumeSkillRepository;
import org.intellihireresume.service.SkillProfileService;
import org.intellihireresume.service.profile.SkillProfileCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SkillProfileServiceImpl implements SkillProfileService {

    private final ResumeRepository resumeRepository;
    private final ResumeSkillProfileRepository profileRepository;
    private final ResumeExperienceRepository experienceRepository;
    private final ResumeEducationRepository educationRepository;
    private final ResumeSkillRepository resumeSkillRepository;
    private final SkillProfileMapper profileMapper;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public SkillProfileResponse get(String userId, String resumeId) {
        ensureOwned(userId, resumeId);
        return profileRepository.findByResumeId(resumeId)
                .map(profileMapper::toResponse)
                .orElseThrow(() -> new BaseException(ErrorCode.PRF_001));
    }

    @Override
    @Transactional
    public SkillProfileResponse generate(String userId, String resumeId) {
        ensureOwned(userId, resumeId);
        return profileMapper.toResponse(compute(resumeId, null));
    }

    @Override
    @Transactional
    public SkillProfileResponse update(String userId, String resumeId, UpdateSkillProfileRequest request) {
        ensureOwned(userId, resumeId);
        ResumeSkillProfile profile = profileRepository.findByResumeId(resumeId)
                .orElseThrow(() -> new BaseException(ErrorCode.PRF_001));
        if (request.getSeniority() != null) {
            profile.setSeniority(request.getSeniority());
        }
        if (request.getSummary() != null) {
            profile.setSummary(request.getSummary().isBlank() ? null : request.getSummary().trim());
        }
        return profileMapper.toResponse(profileRepository.save(profile));
    }

    @Override
    @Transactional
    public void rebuild(String resumeId, String summary, CodeLevel codeLevel, String codeLevelReason) {
        ResumeSkillProfile profile = compute(resumeId, summary);
        // From this parse's GitHub code; null clears an old judgement when the CV no longer links readable code.
        profile.setCodeLevel(codeLevel);
        profile.setCodeLevelReason(codeLevel == null || codeLevelReason == null || codeLevelReason.isBlank()
                ? null : codeLevelReason.trim());
    }

    private ResumeSkillProfile compute(String resumeId, String newSummary) {
        List<ResumeExperience> experiences = experienceRepository.findByResumeIdOrderByStartDateDesc(resumeId);
        List<ResumeSkill> skills = resumeSkillRepository.findByResumeIdOrderByPrimaryDescCreatedAtAsc(resumeId);
        int educationCount = educationRepository.findByResumeIdOrderByStartYearDesc(resumeId).size();

        ResumeSkillProfile profile = profileRepository.findByResumeId(resumeId)
                .orElseGet(() -> ResumeSkillProfile.builder().resumeId(resumeId).build());
        profile.setYearsEstimated(SkillProfileCalculator.yearsEstimated(experiences, LocalDate.now(clock)));
        profile.setSeniority(SkillProfileCalculator.seniority(experiences, profile.getYearsEstimated()));
        profile.setPracticeMonths(SkillProfileCalculator.practiceMonths(experiences, LocalDate.now(clock)));
        profile.setTopSkills(SkillProfileCalculator.topSkills(skills));
        profile.setSignals(SkillProfileCalculator.signals(experiences, educationCount, skills));
        if (newSummary != null && !newSummary.isBlank()) {
            profile.setSummary(newSummary.trim());
        }
        ResumeSkillProfile saved = profileRepository.save(profile);
        log.info("Skill profile of resume {}: {} years, {}, {} practice months, {} top skills",
                resumeId, saved.getYearsEstimated(), saved.getSeniority(), saved.getPracticeMonths(),
                saved.getTopSkills().size());
        return saved;
    }

    private void ensureOwned(String userId, String resumeId) {
        if (resumeRepository.findByIdAndUserIdAndActiveTrue(resumeId, userId).isEmpty()) {
            throw new BaseException(ErrorCode.RES_001);
        }
    }
}
