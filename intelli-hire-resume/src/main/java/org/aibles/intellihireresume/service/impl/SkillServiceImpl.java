package org.aibles.intellihireresume.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihireresume.dto.response.SkillResponse;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.SkillMapper;
import org.aibles.intellihireresume.repository.SkillRepository;
import org.aibles.intellihireresume.service.SkillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SkillServiceImpl implements SkillService {

    private final SkillRepository skillRepository;
    private final SkillMapper skillMapper;

    @Override
    public List<SkillResponse> list(String category) {
        if (category == null || category.isBlank()) {
            return skillMapper.toResponseList(skillRepository.findByActiveTrueOrderByNameAsc());
        }
        return skillMapper.toResponseList(
                skillRepository.findByCategoryIgnoreCaseAndActiveTrueOrderByNameAsc(category.trim()));
    }

    @Override
    public SkillResponse get(String id) {
        return skillRepository.findByIdAndActiveTrue(id)
                .map(skillMapper::toResponse)
                .orElseThrow(() -> new BaseException(ErrorCode.SKL_001));
    }

    @Override
    public List<SkillResponse> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        return skillMapper.toResponseList(
                skillRepository.findTop20ByNameContainingIgnoreCaseAndActiveTrueOrderByNameAsc(keyword.trim()));
    }
}
