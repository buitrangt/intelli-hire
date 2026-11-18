package org.aibles.intellihireresume.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.dto.request.EducationRequest;
import org.aibles.intellihireresume.dto.response.EducationResponse;
import org.aibles.intellihireresume.entity.ResumeEducation;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.EducationMapper;
import org.aibles.intellihireresume.repository.ResumeEducationRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.service.EducationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class EducationServiceImpl implements EducationService {

    private final ResumeRepository resumeRepository;
    private final ResumeEducationRepository EducationRepository;
    private final EducationMapper EducationMapper;

    @Override
    @Transactional(readOnly = true)
    public List<EducationResponse> list(String userId, String resumeId) {
        ensureOwned(userId, resumeId);
        return EducationMapper.toResponseList(
                EducationRepository.findByResumeIdOrderByStartYearDesc(resumeId));
    }

    @Override
    @Transactional
    public EducationResponse create(String userId, String resumeId, EducationRequest request) {
        ensureOwned(userId, resumeId);
        validateDates(request);
        ResumeEducation Education = ResumeEducation.builder().resumeId(resumeId).build();
        EducationMapper.update(request, Education);
        ResumeEducation saved = EducationRepository.save(Education);
        log.info("Created Education {} for resume {}", saved.getId(), resumeId);
        return EducationMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public EducationResponse update(String userId, String resumeId, String id, EducationRequest request) {
        ensureOwned(userId, resumeId);
        validateDates(request);
        ResumeEducation Education = findInResume(id, resumeId);
        EducationMapper.update(request, Education);
        return EducationMapper.toResponse(EducationRepository.save(Education));
    }

    @Override
    @Transactional
    public void delete(String userId, String resumeId, String id) {
        ensureOwned(userId, resumeId);
        EducationRepository.delete(findInResume(id, resumeId));
        log.info("Deleted Education {} of resume {}", id, resumeId);
    }

    private void ensureOwned(String userId, String resumeId) {
        if (resumeRepository.findByIdAndUserIdAndActiveTrue(resumeId, userId).isEmpty()) {
            throw new BaseException(ErrorCode.RES_001);
        }
    }

    private ResumeEducation findInResume(String id, String resumeId) {
        return EducationRepository.findByIdAndResumeId(id, resumeId)
                .orElseThrow(() -> new BaseException(ErrorCode.EDU_001));
    }

    private void validateDates(EducationRequest request) {
        if (request.getStartYear() != null && request.getEndYear() != null
                && request.getEndYear() < request.getStartYear()) {
            throw new BaseException(ErrorCode.EDU_002);
        }
    }
}