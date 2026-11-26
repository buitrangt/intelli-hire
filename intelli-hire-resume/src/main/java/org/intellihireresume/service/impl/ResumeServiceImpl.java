package org.intellihireresume.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihireresume.dto.request.CreateResumeRequest;
import org.intellihireresume.dto.request.UpdateResumeRequest;
import org.intellihireresume.dto.response.ResumeResponse;
import org.intellihireresume.entity.Resume;
import org.intellihireresume.entity.ResumeFile;
import org.intellihireresume.entity.ResumeParseJob;
import org.intellihireresume.entity.enums.JobStatus;
import org.intellihireresume.exception.BaseException;
import org.intellihireresume.exception.ErrorCode;
import org.intellihireresume.mapper.ResumeMapper;
import org.intellihireresume.repository.ResumeFileRepository;
import org.intellihireresume.repository.ResumeParseJobRepository;
import org.intellihireresume.repository.ResumeRepository;
import org.intellihireresume.service.ResumeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeServiceImpl implements ResumeService {

    private final ResumeRepository resumeRepository;
    private final ResumeMapper resumeMapper;
    private final ResumeFileRepository fileRepository;
    private final ResumeParseJobRepository parseJobRepository;

    @Override
    @Transactional
    public ResumeResponse create(String userId, CreateResumeRequest request) {
        if (resumeRepository.existsByUserIdAndTitleAndActiveTrue(userId, request.getTitle())) {
            throw new BaseException(ErrorCode.RES_002);
        }
        Resume resume = resumeMapper.toEntity(request);
        resume.setUserId(userId);
        Resume saved = resumeRepository.save(resume);
        log.info("Created resume {}", saved.getId());
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumeResponse> list(String userId) {
        List<Resume> resumes = resumeRepository.findByUserIdAndActiveTrue(userId);
        List<String> ids = resumes.stream().map(Resume::getId).toList();
        // Two queries for the whole list, not two per CV.
        Set<String> withFile = fileRepository.findByResumeIdIn(ids).stream()
                .map(ResumeFile::getResumeId).collect(Collectors.toSet());
        Map<String, JobStatus> jobs = parseJobRepository.findByResumeIdIn(ids).stream()
                .collect(Collectors.toMap(ResumeParseJob::getResumeId, ResumeParseJob::getStatus, (a, b) -> a));
        return resumes.stream()
                .map(r -> withStatus(r, withFile.contains(r.getId()), jobs.get(r.getId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ResumeResponse get(String userId, String id) {
        return toResponse(findOwned(userId, id));
    }

    @Override
    @Transactional
    public ResumeResponse update(String userId, String id, UpdateResumeRequest request) {
        Resume resume = findOwned(userId, id);
        boolean titleChanged = !resume.getTitle().equals(request.getTitle());
        if (titleChanged && resumeRepository.existsByUserIdAndTitleAndActiveTrue(userId, request.getTitle())) {
            throw new BaseException(ErrorCode.RES_002);
        }
        resume.setTitle(request.getTitle());
        return toResponse(resumeRepository.save(resume));
    }

    @Override
    @Transactional
    public void delete(String userId, String id) {
        Resume resume = findOwned(userId, id);
        resume.setActive(false);
        resumeRepository.save(resume);
        log.info("Soft-deleted resume {}", id);
    }

    private ResumeResponse toResponse(Resume resume) {
        return withStatus(resume, fileRepository.existsByResumeId(resume.getId()),
                parseJobRepository.findByResumeId(resume.getId()).map(ResumeParseJob::getStatus).orElse(null));
    }

    /** The stored status column is never updated (it stays UPLOADED); the shown one comes from file + parse job. */
    private ResumeResponse withStatus(Resume resume, boolean hasFile, JobStatus job) {
        ResumeResponse response = resumeMapper.toResponse(resume);
        response.setStatus(ResumeStatusResolver.of(hasFile, job).name());
        return response;
    }

    private Resume findOwned(String userId, String id) {
        return resumeRepository.findByIdAndUserIdAndActiveTrue(id, userId)
                .orElseThrow(() -> new BaseException(ErrorCode.RES_001));
    }
}