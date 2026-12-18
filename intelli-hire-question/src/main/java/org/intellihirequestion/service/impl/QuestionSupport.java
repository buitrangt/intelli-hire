package org.intellihirequestion.service.impl;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.intellihirequestion.dto.response.QuestionResponse;
import org.intellihirequestion.dto.response.TagResponse;
import org.intellihirequestion.entity.Question;
import org.intellihirequestion.entity.QuestionTag;
import org.intellihirequestion.entity.Tag;
import org.intellihirequestion.entity.Topic;
import org.intellihirequestion.exception.BaseException;
import org.intellihirequestion.exception.ErrorCode;
import org.intellihirequestion.mapper.CatalogMapper;
import org.intellihirequestion.mapper.QuestionMapper;
import org.intellihirequestion.repository.DifficultyLevelRepository;
import org.intellihirequestion.repository.QuestionRepository;
import org.intellihirequestion.repository.QuestionTagRepository;
import org.intellihirequestion.repository.TagRepository;
import org.intellihirequestion.repository.TopicRepository;
import org.springframework.stereotype.Component;

/** Lookups, reference checks and response assembly shared by the question services. */
@Component
@RequiredArgsConstructor
public class QuestionSupport {

    private final QuestionRepository questionRepository;
    private final QuestionTagRepository questionTagRepository;
    private final TopicRepository topicRepository;
    private final DifficultyLevelRepository difficultyRepository;
    private final TagRepository tagRepository;
    private final QuestionMapper questionMapper;
    private final CatalogMapper catalogMapper;

    /** Active (not soft-deleted) question or QUE_001. */
    public Question findActive(String id) {
        return questionRepository.findByIdAndActiveTrue(id).orElseThrow(() -> new BaseException(ErrorCode.QUE_001));
    }

    /** QUE_002 / QUE_003 / QUE_004 when the topic (active), difficulty or any tag does not exist. */
    public void validateReferences(String topicId, String difficultyId, Collection<String> tagIds) {
        if (topicId != null && !topicRepository.existsByIdAndActiveTrue(topicId)) {
            throw new BaseException(ErrorCode.QUE_002);
        }
        if (difficultyId != null && !difficultyRepository.existsById(difficultyId)) {
            throw new BaseException(ErrorCode.QUE_003);
        }
        Set<String> distinct = distinct(tagIds);
        if (!distinct.isEmpty() && tagRepository.findAllById(distinct).size() != distinct.size()) {
            throw new BaseException(ErrorCode.QUE_004);
        }
    }

    /** Replaces the question's tags with the given ones (null = keep none). */
    public void replaceTags(String questionId, Collection<String> tagIds) {
        questionTagRepository.deleteByQuestionId(questionId);
        Set<String> distinct = distinct(tagIds);
        if (!distinct.isEmpty()) {
            questionTagRepository.saveAll(distinct.stream().map(tagId -> QuestionTag.of(questionId, tagId)).toList());
        }
    }

    public QuestionResponse toResponse(Question question) {
        return toResponses(List.of(question)).get(0);
    }

    /** Loads the tags and topic names of all questions in three queries, whatever the page size. */
    public List<QuestionResponse> toResponses(List<Question> questions) {
        if (questions.isEmpty()) {
            return List.of();
        }
        List<QuestionTag> links = questionTagRepository.findByIdQuestionIdIn(
                questions.stream().map(Question::getId).toList());
        Map<String, TagResponse> tagsById = tagRepository.findAllById(
                        links.stream().map(l -> l.getId().getTagId()).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(Tag::getId, catalogMapper::toResponse));
        Map<String, List<TagResponse>> tagsByQuestion = links.stream()
                .filter(l -> tagsById.containsKey(l.getId().getTagId()))
                .collect(Collectors.groupingBy(l -> l.getId().getQuestionId(),
                        Collectors.mapping(l -> tagsById.get(l.getId().getTagId()), Collectors.toList())));
        Map<String, String> topicNames = topicRepository.findAllById(
                        questions.stream().map(Question::getTopicId).filter(Objects::nonNull).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(Topic::getId, Topic::getName));
        return questions.stream()
                .map(q -> {
                    QuestionResponse response = questionMapper.toResponse(q, tagsByQuestion.getOrDefault(q.getId(), List.of()));
                    response.setTopicName(topicNames.get(q.getTopicId()));
                    return response;
                })
                .toList();
    }

    private static Set<String> distinct(Collection<String> ids) {
        return ids == null ? Set.of() : new LinkedHashSet<>(ids.stream().map(String::strip).toList());
    }
}
