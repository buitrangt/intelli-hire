package org.aibles.intellihirequestion.service.impl;

import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.config.CacheNames;
import org.aibles.intellihirequestion.dto.request.DifficultyRequest;
import org.aibles.intellihirequestion.dto.response.DifficultyResponse;
import org.aibles.intellihirequestion.entity.DifficultyLevel;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.mapper.CatalogMapper;
import org.aibles.intellihirequestion.repository.DifficultyLevelRepository;
import org.aibles.intellihirequestion.repository.QuestionRepository;
import org.aibles.intellihirequestion.repository.StudyArticleRepository;
import org.aibles.intellihirequestion.service.DifficultyService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DifficultyServiceImpl implements DifficultyService {

    private final DifficultyLevelRepository difficultyRepository;
    private final QuestionRepository questionRepository;
    private final StudyArticleRepository articleRepository;
    private final CatalogMapper mapper;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheNames.DIFFICULTIES, key = "'all'")
    public List<DifficultyResponse> list() {
        return mapper.toDifficultyResponses(difficultyRepository.findAllByOrderByWeightAsc());
    }

    @Override
    @Transactional(readOnly = true)
    public DifficultyResponse get(String id) {
        return mapper.toResponse(find(id));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.DIFFICULTIES, allEntries = true)
    public DifficultyResponse create(DifficultyRequest request) {
        String name = normalise(request.getName());
        if (difficultyRepository.existsByNameIgnoreCase(name)) {
            throw new BaseException(ErrorCode.QUE_009);
        }
        DifficultyLevel difficulty = DifficultyLevel.builder()
                .name(name)
                .weight(request.getWeight())
                .description(request.getDescription())
                .build();
        return mapper.toResponse(difficultyRepository.save(difficulty));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.DIFFICULTIES, allEntries = true)
    public DifficultyResponse update(String id, DifficultyRequest request) {
        DifficultyLevel difficulty = find(id);
        String name = normalise(request.getName());
        if (difficultyRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BaseException(ErrorCode.QUE_009);
        }
        difficulty.setName(name);
        difficulty.setWeight(request.getWeight());
        difficulty.setDescription(request.getDescription());
        return mapper.toResponse(difficultyRepository.save(difficulty));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.DIFFICULTIES, allEntries = true)
    public void delete(String id) {
        DifficultyLevel difficulty = find(id);
        if (questionRepository.existsByDifficultyId(id) || articleRepository.existsByDifficultyId(id)) {
            throw new BaseException(ErrorCode.QUE_010);
        }
        difficultyRepository.delete(difficulty);
    }

    private DifficultyLevel find(String id) {
        return difficultyRepository.findById(id).orElseThrow(() -> new BaseException(ErrorCode.QUE_003));
    }

    private static String normalise(String name) {
        return name.strip().toUpperCase(Locale.ROOT);
    }
}
