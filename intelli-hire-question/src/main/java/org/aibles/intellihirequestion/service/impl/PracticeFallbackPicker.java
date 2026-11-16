package org.aibles.intellihirequestion.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.aibles.intellihirequestion.dto.resume.PracticeProfile.PracticeItem;
import org.aibles.intellihirequestion.dto.response.DifficultyResponse;
import org.aibles.intellihirequestion.dto.response.GeneratedQuestionResponse;
import org.aibles.intellihirequestion.dto.response.TopicResponse;
import org.aibles.intellihirequestion.entity.Question;
import org.aibles.intellihirequestion.entity.Rubric;
import org.aibles.intellihirequestion.entity.Tag;
import org.aibles.intellihirequestion.entity.enums.QuestionStatus;
import org.aibles.intellihirequestion.entity.enums.QuestionType;
import org.aibles.intellihirequestion.repository.QuestionRepository;
import org.aibles.intellihirequestion.repository.RubricRepository;
import org.aibles.intellihirequestion.repository.TagRepository;
import org.aibles.intellihirequestion.specification.RandomQuestionFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Plan phase 5 fallback: when the AI cannot write practice questions, pick APPROVED bank questions whose tag or
 * topic name equals a practice-plan skill or topic (case-insensitive). Items take turns in plan order, so the
 * first items get questions first. Uses the cached RandomQuestionPool, like GET /questions/random.
 */
@Component
public class PracticeFallbackPicker {

    private final RandomQuestionPool pool;
    private final QuestionRepository questionRepository;
    private final TagRepository tagRepository;
    private final RubricRepository rubricRepository;
    private final Random random;

    @Autowired
    public PracticeFallbackPicker(RandomQuestionPool pool, QuestionRepository questionRepository,
                                  TagRepository tagRepository, RubricRepository rubricRepository) {
        this(pool, questionRepository, tagRepository, rubricRepository, new Random());
    }

    PracticeFallbackPicker(RandomQuestionPool pool, QuestionRepository questionRepository, TagRepository tagRepository,
                           RubricRepository rubricRepository, Random random) {
        this.pool = pool;
        this.questionRepository = questionRepository;
        this.tagRepository = tagRepository;
        this.rubricRepository = rubricRepository;
        this.random = random;
    }

    /**
     * Up to {@code count} questions (fewer when the bank has fewer matches, possibly none).
     *
     * @param type       null = any type
     * @param difficulty null = any difficulty
     */
    @Transactional(readOnly = true)
    public List<GeneratedQuestionResponse> pick(List<PracticeItem> plan, int count, QuestionType type,
                                                DifficultyResponse difficulty, List<TopicResponse> topics,
                                                List<DifficultyResponse> difficulties) {
        Map<String, String> tagIdByName = byLowerName(tagRepository.findAll(), Tag::getName, Tag::getId);
        Map<String, String> topicIdByName = byLowerName(topics, TopicResponse::getName, TopicResponse::getId);
        String difficultyId = difficulty == null ? null : difficulty.getId();

        List<PracticeItem> items = plan.stream().filter(i -> i != null && i.skill() != null).toList();
        List<List<String>> candidates = items.stream()
                .map(i -> candidateIds(i, tagIdByName, topicIdByName, difficultyId, type)).toList();

        // Round robin over the plan: item 1, item 2, ..., item 1 again; each id once.
        Set<String> chosen = new LinkedHashSet<>();
        Map<String, PracticeItem> itemById = new HashMap<>();
        boolean added = true;
        for (int round = 0; chosen.size() < count && added; round++) {
            added = false;
            for (int i = 0; i < items.size() && chosen.size() < count; i++) {
                List<String> ids = candidates.get(i);
                if (round < ids.size() && chosen.add(ids.get(round))) {
                    itemById.put(ids.get(round), items.get(i));
                }
                added |= round < ids.size();
            }
        }
        if (chosen.isEmpty()) {
            return List.of();
        }

        // The pool can be up to 5 minutes old: re-check each row.
        Map<String, Question> loaded = questionRepository.findByIdInAndActiveTrue(new ArrayList<>(chosen)).stream()
                .filter(q -> q.getStatus() == QuestionStatus.APPROVED)
                .collect(Collectors.toMap(Question::getId, Function.identity()));
        Map<String, String> topicNameById = topics.stream()
                .collect(Collectors.toMap(TopicResponse::getId, TopicResponse::getName, (a, b) -> a));
        Map<String, String> difficultyNameById = difficulties.stream()
                .collect(Collectors.toMap(DifficultyResponse::getId, DifficultyResponse::getName, (a, b) -> a));
        return chosen.stream().map(loaded::get).filter(Objects::nonNull)
                .map(q -> toResponse(q, itemById.get(q.getId()), topicNameById, difficultyNameById))
                .toList();
    }

    /** Shuffled ids of approved questions tagged with, or filed under a topic named like, the item's skill or topic. */
    private List<String> candidateIds(PracticeItem item, Map<String, String> tagIdByName,
                                      Map<String, String> topicIdByName, String difficultyId, QuestionType type) {
        List<String> names = Stream.of(item.skill(), item.topic()).filter(Objects::nonNull)
                .map(PracticeFallbackPicker::lower).distinct().toList();
        List<String> tagIds = names.stream().map(tagIdByName::get).filter(Objects::nonNull).toList();
        Set<String> ids = new LinkedHashSet<>();
        if (!tagIds.isEmpty()) {
            ids.addAll(pool.approvedIds(new RandomQuestionFilter(null, difficultyId, type, tagIds)));
        }
        names.stream().map(topicIdByName::get).filter(Objects::nonNull).distinct()
                .forEach(topicId -> ids.addAll(pool.approvedIds(new RandomQuestionFilter(topicId, difficultyId, type, null))));
        List<String> shuffled = new ArrayList<>(ids);
        Collections.shuffle(shuffled, random);
        return shuffled;
    }

    private GeneratedQuestionResponse toResponse(Question q, PracticeItem item, Map<String, String> topicNameById,
                                                 Map<String, String> difficultyNameById) {
        Rubric rubric = rubricRepository.findByQuestionIdAndActiveTrue(q.getId()).orElse(null);
        return GeneratedQuestionResponse.builder()
                .questionId(q.getId())
                .questionText(q.getQuestionText())
                .questionType(q.getQuestionType())
                .topicId(q.getTopicId())
                .topicName(topicNameById.get(q.getTopicId()))
                .difficultyId(q.getDifficultyId())
                .difficultyName(difficultyNameById.get(q.getDifficultyId()))
                .skill(item.skill())
                .rationale(item.reason())
                .keywords(rubric == null || rubric.getKeywords() == null ? List.of() : rubric.getKeywords())
                .hints(rubric == null || rubric.getHints() == null ? List.of() : rubric.getHints())
                .fallback(true)
                .build();
    }

    private static <T> Map<String, String> byLowerName(List<T> items, Function<T, String> name, Function<T, String> id) {
        return items.stream().filter(i -> name.apply(i) != null)
                .collect(Collectors.toMap(i -> lower(name.apply(i)), id, (a, b) -> a));
    }

    private static String lower(String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }
}
