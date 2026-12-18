package org.intellihirequestion.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.intellihirequestion.dto.response.RandomQuestionResponse;
import org.intellihirequestion.entity.Question;
import org.intellihirequestion.entity.Topic;
import org.intellihirequestion.entity.enums.QuestionStatus;
import org.intellihirequestion.exception.BaseException;
import org.intellihirequestion.exception.ErrorCode;
import org.intellihirequestion.repository.QuestionRepository;
import org.intellihirequestion.repository.TopicRepository;
import org.intellihirequestion.service.RandomQuestionService;
import org.intellihirequestion.specification.RandomQuestionFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Spec section 5.1: cached id pool, drop excludeIds, shuffle, take N, load the rows. */
@Service
public class RandomQuestionServiceImpl implements RandomQuestionService {

    private final RandomQuestionPool pool;
    private final QuestionRepository questionRepository;
    private final TopicRepository topicRepository;
    private final Random random;

    @Autowired
    public RandomQuestionServiceImpl(RandomQuestionPool pool, QuestionRepository questionRepository,
                                     TopicRepository topicRepository) {
        this(pool, questionRepository, topicRepository, new Random());
    }

    RandomQuestionServiceImpl(RandomQuestionPool pool, QuestionRepository questionRepository,
                              TopicRepository topicRepository, Random random) {
        this.pool = pool;
        this.questionRepository = questionRepository;
        this.topicRepository = topicRepository;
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
        List<String> topicIds = picked.stream().map(Question::getTopicId)
                .filter(Objects::nonNull).distinct().toList();
        Map<String, String> topicNames = topicRepository.findAllById(topicIds).stream()
                .collect(Collectors.toMap(Topic::getId, Topic::getName));
        return picked.stream().map(question -> toResponse(question, topicNames.get(question.getTopicId()))).toList();
    }

    private static RandomQuestionResponse toResponse(Question question, String topicName) {
        return RandomQuestionResponse.builder()
                .id(question.getId())
                .questionText(question.getQuestionText())
                .questionType(question.getQuestionType())
                .topicId(question.getTopicId())
                .topicName(topicName)
                .difficultyId(question.getDifficultyId())
                .build();
    }
}
