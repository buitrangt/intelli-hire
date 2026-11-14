package org.aibles.intellihireresume.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.dto.request.ResumeSkillRequest;
import org.aibles.intellihireresume.dto.response.ResumeSkillResponse;
import org.aibles.intellihireresume.entity.ResumeSkill;
import org.aibles.intellihireresume.entity.Skill;
import org.aibles.intellihireresume.entity.enums.SkillType;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.ResumeSkillMapper;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.repository.ResumeSkillRepository;
import org.aibles.intellihireresume.repository.SkillRepository;
import org.aibles.intellihireresume.service.ResumeSkillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeSkillServiceImpl implements ResumeSkillService {

    private final ResumeRepository resumeRepository;
    private final SkillRepository skillRepository;
    private final ResumeSkillRepository resumeSkillRepository;
    private final ResumeSkillMapper resumeSkillMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ResumeSkillResponse> list(String userId, String resumeId) {
        ensureOwned(userId, resumeId);
        return resumeSkillMapper.toResponseList(
                resumeSkillRepository.findByResumeIdOrderByPrimaryDescCreatedAtAsc(resumeId));
    }

    @Override
    @Transactional
    public ResumeSkillResponse create(String userId, String resumeId, ResumeSkillRequest request) {
        ensureOwned(userId, resumeId);
        Skill skill = resolveSkill(request);
        ensureNotAdded(resumeId, skill.getId());
        ResumeSkill resumeSkill = ResumeSkill.builder().resumeId(resumeId).skill(skill).build();
        resumeSkillMapper.update(request, resumeSkill);
        ResumeSkill saved = resumeSkillRepository.save(resumeSkill);
        log.info("Added skill {} to resume {}", skill.getName(), resumeId);
        return resumeSkillMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ResumeSkillResponse update(String userId, String resumeId, String id, ResumeSkillRequest request) {
        ensureOwned(userId, resumeId);
        ResumeSkill resumeSkill = findInResume(id, resumeId);
        Skill newSkill = resolveSkill(request);
        if (!resumeSkill.getSkill().getId().equals(newSkill.getId())) {
            ensureNotAdded(resumeId, newSkill.getId());
            resumeSkill.setSkill(newSkill);
        }
        resumeSkillMapper.update(request, resumeSkill);
        return resumeSkillMapper.toResponse(resumeSkillRepository.save(resumeSkill));
    }

    @Override
    @Transactional
    public void delete(String userId, String resumeId, String id) {
        ensureOwned(userId, resumeId);
        resumeSkillRepository.delete(findInResume(id, resumeId));
        log.info("Removed resume skill {} from resume {}", id, resumeId);
    }

    private void ensureOwned(String userId, String resumeId) {
        if (resumeRepository.findByIdAndUserIdAndActiveTrue(resumeId, userId).isEmpty()) {
            throw new BaseException(ErrorCode.RES_001);
        }
    }

    /**
     * skillId picks a catalogue skill; otherwise skillName finds one ignoring case
     * ("unity" == "Unity") or adds it to the catalogue, so no role needs a migration.
     */
    private Skill resolveSkill(ResumeSkillRequest request) {
        if (request.getSkillId() != null && !request.getSkillId().isBlank()) {
            return skillRepository.findByIdAndActiveTrue(request.getSkillId())
                    .orElseThrow(() -> new BaseException(ErrorCode.SKL_001));
        }
        if (request.getSkillName() == null || request.getSkillName().isBlank()) {
            throw new BaseException(ErrorCode.SKL_003);
        }
        String name = request.getSkillName().trim();
        Skill skill = skillRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> createSkill(name, request.getSkillType()));
        if (!skill.isActive()) {
            throw new BaseException(ErrorCode.SKL_001);
        }
        return skill;
    }

    private Skill createSkill(String name, SkillType type) {
        Skill created = skillRepository.save(Skill.builder()
                .name(name)
                .type(type != null ? type : SkillType.TECHNICAL)
                .build());
        log.info("Added new skill '{}' to the catalogue", name);
        return created;
    }

    private void ensureNotAdded(String resumeId, String skillId) {
        if (resumeSkillRepository.existsByResumeIdAndSkillId(resumeId, skillId)) {
            throw new BaseException(ErrorCode.SKL_002);
        }
    }

    private ResumeSkill findInResume(String id, String resumeId) {
        return resumeSkillRepository.findByIdAndResumeId(id, resumeId)
                .orElseThrow(() -> new BaseException(ErrorCode.RSK_001));
    }
}
