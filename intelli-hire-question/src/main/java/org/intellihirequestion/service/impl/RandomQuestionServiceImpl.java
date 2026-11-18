package org.aibles.intellihirequestion.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.aibles.intellihirequestion.dto.response.RandomQuestionResponse;
import org.aibles.intellihirequestion.entity.Question;
import org.aibles.intellihirequestion.entity.enums.QuestionStatus;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.repository.QuestionRepository;
import org.aibles.intellihirequestion.service.RandomQuestionService;
import org.aibles.intellihirequestion.specification.RandomQuestionFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Spec section 5.1: cached id pool, drop excludeIds, shuffle, take N, load the rows. */
@Service
public class RandomQuestionServiceImpl implements RandomQuestionService {

    private final RandomQuestionPool pool;
    private final QuestionRepository questionRepository;
    private final Random random;

    @Autowired
    public RandomQuestionServiceImpl(RandomQuestionPool pool, QuestionRepository questionRepository) {
        this(pool, questionRepository, new Random());
    }

    RandomQuestionServiceImpl(RandomQuestionPool pool, QuestionRepository questionRepository, Random random) {
        this.pool = pool;
        this.questionRepository = questionRepository;
        this.random = random;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RandomQuestionResponse> pick(RandomQuestionFilter filter, int count, List<String> excludeIds) {
        Set<String> excluded = excludeIds == null ? Set.of() : new HashSet<>(excludeIds);
        List<String> candidates = new ArrayList<>(pool.approvedIds(filter));
        candidates.removeIf(excluded::contains);
        if (candidates.size() < count) {
            throw new BaseException(ErrorCode.QUE_005);
        }
        Collections.shuffle(candidates, random);

        // The pool can be up to 5 minutes old; re-check each row and top up from the rest of the shuffle.
        List<Question> picked = new ArrayList<>(count);
        int next = 0;
        while (picked.size() < count && next < candidates.size()) {
            List<String> batch = candidates.subList(next, Math.min(candidates.size(), next + count - picked.size()));
            next += batch.size();
            Map<String, Question> loaded = questionRepository.findByIdInAndActiveTrue(batch).stream()
                    .filter(q -> q.getStatus() == QuestionStatus.APPROVED)
                    .collect(Collectors.toMap(Question::getId, Function.identity()));
            batch.stream().map(loaded::get).filter(q -> q != null).forEach(picked::add);
        }
        if (picked.size() < count) {
            throw new BaseException(ErrorCode.QUE_005);
        }
        return picked.stream().map(RandomQuestionServiceImpl::toResponse).toList();
    }

    private static RandomQuestionResponse toResponse(Question question) {
        return RandomQuestionResponse.builder()
                .id(question.getId())
                .questionText(question.getQuestionText())
                .questionType(question.getQuestionType())
                .topicId(question.getTopicId())
                .difficultyId(question.getDifficultyId())
                .build();
    }
}
