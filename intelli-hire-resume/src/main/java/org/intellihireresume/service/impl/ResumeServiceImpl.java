package org.aibles.intellihireresume.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.dto.request.CreateResumeRequest;
import org.aibles.intellihireresume.dto.request.UpdateResumeRequest;
import org.aibles.intellihireresume.dto.response.ResumeResponse;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.ResumeMapper;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.service.ResumeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeServiceImpl implements ResumeService {

    private final ResumeRepository resumeRepository;
    private final ResumeMapper resumeMapper;

    @Override
    @Transactional
    public ResumeResponse create(String userId, CreateResumeRequest request) {
        if (resumeRepository.existsByUserIdAndTitle(userId, request.getTitle())) {
            throw new BaseException(ErrorCode.RES_002);
        }
        Resume resume = resumeMapper.toEntity(request);
        resume.setUserId(userId);
        Resume saved = resumeRepository.save(resume);
        log.info("Created resume {}", saved.getId());
        return resumeMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumeResponse> list(String userId) {
        return resumeRepository.findByUserIdAndActiveTrue(userId).stream()
                .map(resumeMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ResumeResponse get(String userId, String id) {
        return resumeMapper.toResponse(findOwned(userId, id));
    }

    @Override
    @Transactional
    public ResumeResponse update(String userId, String id, UpdateResumeRequest request) {
        Resume resume = findOwned(userId, id);
        boolean titleChanged = !resume.getTitle().equals(request.getTitle());
        if (titleChanged && resumeRepository.existsByUserIdAndTitle(userId, request.getTitle())) {
            throw new BaseException(ErrorCode.RES_002);
        }
        resume.setTitle(request.getTitle());
        return resumeMapper.toResponse(resumeRepository.save(resume));
    }

    @Override
    @Transactional
    public void delete(String userId, String id) {
        Resume resume = findOwned(userId, id);
        resume.setActive(false);
        resumeRepository.save(resume);
        log.info("Soft-deleted resume {}", id);
    }

    private Resume findOwned(String userId, String id) {
        return resumeRepository.findByIdAndUserIdAndActiveTrue(id, userId)
                .orElseThrow(() -> new BaseException(ErrorCode.RES_001));
    }
}