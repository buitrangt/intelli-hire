package org.aibles.intellihireresume.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.dto.request.ExperienceRequest;
import org.aibles.intellihireresume.dto.response.ExperienceResponse;
import org.aibles.intellihireresume.entity.ResumeExperience;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.ExperienceMapper;
import org.aibles.intellihireresume.repository.ResumeExperienceRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.service.ExperienceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExperienceServiceImpl implements ExperienceService {

    private final ResumeRepository resumeRepository;
    private final ResumeExperienceRepository experienceRepository;
    private final ExperienceMapper experienceMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ExperienceResponse> list(String userId, String resumeId) {
        ensureOwned(userId, resumeId);
        return experienceMapper.toResponseList(
                experienceRepository.findByResumeIdOrderByStartDateDesc(resumeId));
    }

    @Override
    @Transactional
    public ExperienceResponse create(String userId, String resumeId, ExperienceRequest request) {
        ensureOwned(userId, resumeId);
        validateDates(request);
        ResumeExperience experience = ResumeExperience.builder().resumeId(resumeId).build();
        experienceMapper.update(request, experience);
        ResumeExperience saved = experienceRepository.save(experience);
        log.info("Created experience {} for resume {}", saved.getId(), resumeId);
        return experienceMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ExperienceResponse update(String userId, String resumeId, String id, ExperienceRequest request) {
        ensureOwned(userId, resumeId);
        validateDates(request);
        ResumeExperience experience = findInResume(id, resumeId);
        experienceMapper.update(request, experience);
        return experienceMapper.toResponse(experienceRepository.save(experience));
    }

    @Override
    @Transactional
    public void delete(String userId, String resumeId, String id) {
        ensureOwned(userId, resumeId);
        experienceRepository.delete(findInResume(id, resumeId));
        log.info("Deleted experience {} of resume {}", id, resumeId);
    }

    private void ensureOwned(String userId, String resumeId) {
        if (resumeRepository.findByIdAndUserIdAndActiveTrue(resumeId, userId).isEmpty()) {
            throw new BaseException(ErrorCode.RES_001);
        }
    }

    private ResumeExperience findInResume(String id, String resumeId) {
        return experienceRepository.findByIdAndResumeId(id, resumeId)
                .orElseThrow(() -> new BaseException(ErrorCode.EXP_001));
    }

    private void validateDates(ExperienceRequest request) {
        boolean endWhileCurrent = request.isCurrent() && request.getEndDate() != null;
        boolean endBeforeStart = request.getStartDate() != null && request.getEndDate() != null
                && request.getEndDate().isBefore(request.getStartDate());
        if (endWhileCurrent || endBeforeStart) {
            throw new BaseException(ErrorCode.EXP_002);
        }
    }
}