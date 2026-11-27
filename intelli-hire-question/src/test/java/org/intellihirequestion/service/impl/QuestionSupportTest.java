package org.intellihirequestion.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.intellihirequestion.entity.QuestionTag;
import org.intellihirequestion.entity.Tag;
import org.intellihirequestion.entity.Topic;
import org.intellihirequestion.entity.enums.QuestionStatus;
import org.intellihirequestion.exception.ErrorCode;
import org.intellihirequestion.mapper.CatalogMapper;
import org.intellihirequestion.mapper.QuestionMapper;
import org.intellihirequestion.repository.DifficultyLevelRepository;
import org.intellihirequestion.repository.QuestionRepository;
import org.intellihirequestion.repository.QuestionTagRepository;
import org.intellihirequestion.repository.TagRepository;
import org.intellihirequestion.repository.TopicRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuestionSupportTest {

    @Mock QuestionRepository questionRepository;
    @Mock QuestionTagRepository questionTagRepository;
    @Mock TopicRepository topicRepository;
    @Mock DifficultyLevelRepository difficultyRepository;
    @Mock TagRepository tagRepository;
    QuestionSupport support;

    @BeforeEach
    void setUp() {
        support = new QuestionSupport(questionRepository, questionTagRepository, topicRepository, difficultyRepository,
                tagRepository, Mappers.getMapper(QuestionMapper.class), Mappers.getMapper(CatalogMapper.class));
    }

    private static Tag tag(String id) {
        Tag tag = Tag.builder().name(id + "-name").build();
        tag.setId(id);
        return tag;
    }

    @Test
    void validateReferences_inactiveTopic_throwsQue002() {
        when(topicRepository.existsByIdAndActiveTrue("t")).thenReturn(false);

        assertThatThrownBy(() -> support.validateReferences("t", "d", null))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_002);
    }

    @Test
    void validateReferences_missingTag_throwsQue004() {
        when(topicRepository.existsByIdAndActiveTrue("t")).thenReturn(true);
        when(difficultyRepository.existsById("d")).thenReturn(true);
        when(tagRepository.findAllById(anyCollection())).thenReturn(List.of(tag("a")));

        assertThatThrownBy(() -> support.validateReferences("t", "d", List.of("a", "b", "a")))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_004);
    }

    @Test
    void replaceTags_dedupesAndClearsOld() {
        support.replaceTags("q1", List.of("a", " a", "b"));

        verify(questionTagRepository).deleteByQuestionId("q1");
        verify(questionTagRepository).saveAll(org.mockito.ArgumentMatchers.<List<QuestionTag>>argThat(l -> l.size() == 2));
    }

    @Test
    void replaceTags_none_onlyClears() {
        support.replaceTags("q1", null);

        verify(questionTagRepository).deleteByQuestionId("q1");
        verify(questionTagRepository, never()).saveAll(any());
    }

    @Test
    void toResponses_attachesEachQuestionsTags() {
        var q1 = QuestionServiceImplTest.question("q1", QuestionStatus.APPROVED, "u");
        var q2 = QuestionServiceImplTest.question("q2", QuestionStatus.APPROVED, "u");
        when(questionTagRepository.findByIdQuestionIdIn(List.of("q1", "q2")))
                .thenReturn(List.of(QuestionTag.of("q1", "a"), QuestionTag.of("q1", "b")));
        when(tagRepository.findAllById(anyCollection())).thenReturn(List.of(tag("a"), tag("b")));

        var responses = support.toResponses(List.of(q1, q2));

        assertThat(responses.get(0).getTags()).extracting("id").containsExactlyInAnyOrder("a", "b");
        assertThat(responses.get(1).getTags()).isEmpty();
    }

    @Test
    void toResponses_carriesTheTopicName_soClientsNeedNoTopicLookup() {
        var q1 = QuestionServiceImplTest.question("q1", QuestionStatus.APPROVED, "u");
        Topic java = Topic.builder().name("Java").build();
        java.setId("t");
        when(topicRepository.findAllById(anyCollection())).thenReturn(List.of(java));

        var responses = support.toResponses(List.of(q1));

        assertThat(responses.get(0).getTopicId()).isEqualTo("t");
        assertThat(responses.get(0).getTopicName()).isEqualTo("Java");
    }
}
