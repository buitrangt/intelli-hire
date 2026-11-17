package org.aibles.intellihirequestion.service.impl;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.aibles.intellihirequestion.config.CacheNames;
import org.aibles.intellihirequestion.repository.QuestionRepository;
import org.aibles.intellihirequestion.specification.QuestionSpecifications;
import org.aibles.intellihirequestion.specification.RandomQuestionFilter;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

/**
 * Ids of APPROVED, active questions per filter, cached 5 minutes as questions:random:{filterKey}.
 * A separate bean so the @Cacheable proxy applies when RandomQuestionService calls it.
 * Every moderation change, update or delete calls {@link #evictAll()}.
 */
@Component
@RequiredArgsConstructor
public class RandomQuestionPool {

    private final QuestionRepository questionRepository;

    @Cacheable(cacheNames = CacheNames.RANDOM_QUESTIONS, key = "#filter.cacheKey()")
    public List<String> approvedIds(RandomQuestionFilter filter) {
        return new ArrayList<>(questionRepository.findIds(QuestionSpecifications.matching(filter.toQuestionFilter())));
    }

    @CacheEvict(cacheNames = CacheNames.RANDOM_QUESTIONS, allEntries = true)
    public void evictAll() {
        // eviction is done by the annotation
    }
}
