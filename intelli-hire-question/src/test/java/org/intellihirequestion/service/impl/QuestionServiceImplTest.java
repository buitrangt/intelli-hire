package org.intellihirequestion.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.intellihirequestion.dto.request.QuestionRequest;
import org.intellihirequestion.dto.request.RubricRequest;
import org.intellihirequestion.dto.response.QuestionResponse;
import org.intellihirequestion.entity.Question;
import org.intellihirequestion.entity.Rubric;
import org.intellihirequestion.entity.enums.QuestionStatus;
import org.intellihirequestion.entity.enums.QuestionType;
import org.intellihirequestion.exception.BaseException;
import org.intellihirequestion.exception.ErrorCode;
import org.intellihirequestion.mapper.QuestionMapper;
import org.intellihirequestion.repository.QuestionRepository;
import org.intellihirequestion.repository.RubricRepository;
import org.intellihirequestion.specification.QuestionFilter;
import org.intellihirequestion.service.TopicService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class QuestionServiceImplTest {

    @Mock QuestionRepository questionRepository;
    @Mock RubricRepository rubricRepository;
    @Mock QuestionSupport support;
    @Mock RandomQuestionPool randomPool;
    @Mock TopicService topicService;
    QuestionServiceImpl questionService;

    @BeforeEach
    void setUp() {
        questionService = new QuestionServiceImpl(questionRepository, rubricRepository, support,
                Mappers.getMapper(QuestionMapper.class), randomPool, topicService);
    }

    static Question question(String id, QuestionStatus status, String ownerId) {
        Question q = Question.builder().topicId("t").difficultyId("d").questionText("Q?")
                .questionType(QuestionType.TECHNICAL).status(status).submittedById(ownerId).build();
        q.setId(id);
        return q;
    }

    static QuestionRequest request() {
        QuestionRequest request = new QuestionRequest();
        request.setTopicId("t");
        request.setDifficultyId("d");
        request.setQuestionText("  What is a JVM?  ");
        request.setQuestionType(QuestionType.TECHNICAL);
        request.setTagIds(List.of("tag1"));
        return request;
    }

    @Test
    void create_isPendingAndOwnedByCaller_withTagsAndRubric() {
        QuestionRequest request = request();
        RubricRequest rubric = new RubricRequest();
        rubric.setCriteria("Explains bytecode");
        request.setRubric(rubric);
        when(questionRepository.save(any())).thenAnswer(i -> {
            Question q = i.getArgument(0);
            q.setId("q1");
            return q;
        });

        questionService.create(request, "u1", "Alice");

        ArgumentCaptor<Question> saved = ArgumentCaptor.forClass(Question.class);
        verify(questionRepository).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(QuestionStatus.PENDING);
        assertThat(saved.getValue().getSubmittedById()).isEqualTo("u1");
        assertThat(saved.getValue().getSubmittedBy()).isEqualTo("Alice");
        assertThat(saved.getValue().getQuestionText()).isEqualTo("What is a JVM?");
        verify(support).replaceTags("q1", List.of("tag1"));
        ArgumentCaptor<Rubric> savedRubric = ArgumentCaptor.forClass(Rubric.class);
        verify(rubricRepository).save(savedRubric.capture());
        assertThat(savedRubric.getValue().getQuestionId()).isEqualTo("q1");
        assertThat(savedRubric.getValue().getMaxScore()).isEqualTo(10);
    }

    @Test
    void bulkCreate_createsEveryQuestionAsPending() {
        when(questionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        questionService.bulkCreate(List.of(request(), request()), "admin1", "Admin");

        ArgumentCaptor<Question> saved = ArgumentCaptor.forClass(Question.class);
        verify(questionRepository, org.mockito.Mockito.times(2)).save(saved.capture());
        assertThat(saved.getAllValues()).allMatch(q -> q.getStatus() == QuestionStatus.PENDING
                && "admin1".equals(q.getSubmittedById()));
    }

    @Test
    void create_unknownTopic_throwsBeforeSaving() {
        doThrow(new BaseException(ErrorCode.QUE_002)).when(support).validateReferences(eq("t"), eq("d"), anyList());

        assertThatThrownBy(() -> questionService.create(request(), "u1", "Alice"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_002);
        verify(questionRepository, never()).save(any());
    }

    @Test
    void get_pendingQuestionOfSomeoneElse_isHiddenAsQue001() {
        when(support.findActive("q1")).thenReturn(question("q1", QuestionStatus.PENDING, "owner"));

        assertThatThrownBy(() -> questionService.get("q1", "stranger", "CANDIDATE"))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_001);
    }

    @Test
    void get_pendingQuestion_visibleToOwnerAndAdmin() {
        Question q = question("q1", QuestionStatus.REJECTED, "owner");
        when(support.findActive("q1")).thenReturn(q);
        when(support.toResponse(q)).thenReturn(QuestionResponse.builder().id("q1").build());

        assertThat(questionService.get("q1", "owner", "CANDIDATE").getId()).isEqualTo("q1");
        assertThat(questionService.get("q1", "admin", "ADMIN").getId()).isEqualTo("q1");
    }

    @Test
    void delete_softDeletesQuestionAndRubric() {
        Question q = question("q1", QuestionStatus.APPROVED, "owner");
        Rubric rubric = Rubric.builder().questionId("q1").criteria("c").build();
        when(support.findActive("q1")).thenReturn(q);
        when(rubricRepository.findByQuestionId("q1")).thenReturn(Optional.of(rubric));

        questionService.delete("q1");

        assertThat(q.isActive()).isFalse();
        assertThat(rubric.isActive()).isFalse();
        verify(rubricRepository).save(rubric);
        verify(randomPool).evictAll();
    }

    @Test
    void visibleTo_nonAdmin_isPinnedToApprovedActive() {
        QuestionFilter asked = QuestionFilter.builder().status(QuestionStatus.PENDING).active(false)
                .submittedById("x").topicId("t").build();

        QuestionFilter effective = QuestionServiceImpl.visibleTo(asked, "CANDIDATE");

        assertThat(effective.status()).isEqualTo(QuestionStatus.APPROVED);
        assertThat(effective.active()).isTrue();
        assertThat(effective.submittedById()).isNull();
        assertThat(effective.topicId()).isEqualTo("t");
        assertThat(QuestionServiceImpl.visibleTo(asked, "ADMIN")).isSameAs(asked);
    }

    @Test
    @SuppressWarnings("unchecked")
    void search_returnsMappedPage() {
        Pageable pageable = PageRequest.of(0, 20);
        Question q = question("q1", QuestionStatus.APPROVED, "u");
        Page<Question> page = new PageImpl<>(List.of(q), pageable, 1);
        when(questionRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);
        when(support.toResponses(List.of(q))).thenReturn(List.of(QuestionResponse.builder().id("q1").build()));

        var result = questionService.search(QuestionFilter.builder().build(), pageable, null);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).extracting(QuestionResponse::getId).containsExactly("q1");
    }

    @Test
    void create_withTypedTopic_usesTheResolvedTopicNotTheId() {
        QuestionRequest request = request();
        request.setTopicId(null);
        request.setTopicName("  React  ");
        when(topicService.resolveIdByName("  React  ")).thenReturn("react-id");
        when(questionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        questionService.create(request, "u1", "Alice");

        ArgumentCaptor<Question> saved = ArgumentCaptor.forClass(Question.class);
        verify(questionRepository).save(saved.capture());
        assertThat(saved.getValue().getTopicId()).isEqualTo("react-id");
        verify(support).validateReferences(eq("react-id"), any(), any());
    }
}
