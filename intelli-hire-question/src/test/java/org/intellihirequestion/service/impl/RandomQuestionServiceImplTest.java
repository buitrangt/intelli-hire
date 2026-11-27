package org.intellihirequestion.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Random;
import org.intellihirequestion.dto.response.RandomQuestionResponse;
import org.intellihirequestion.entity.Question;
import org.intellihirequestion.entity.Topic;
import org.intellihirequestion.entity.enums.QuestionStatus;
import org.intellihirequestion.entity.enums.QuestionType;
import org.intellihirequestion.exception.BaseException;
import org.intellihirequestion.exception.ErrorCode;
import org.intellihirequestion.repository.QuestionRepository;
import org.intellihirequestion.repository.TopicRepository;
import org.intellihirequestion.specification.RandomQuestionFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RandomQuestionServiceImplTest {

    private static final RandomQuestionFilter FILTER = new RandomQuestionFilter("t", "d", null, null);

    @Mock RandomQuestionPool pool;
    @Mock QuestionRepository questionRepository;
    @Mock TopicRepository topicRepository;
    RandomQuestionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RandomQuestionServiceImpl(pool, questionRepository, topicRepository, new Random(42));
    }

    private static Question q(String id, QuestionStatus status) {
        Question q = Question.builder().topicId("t").difficultyId("d").questionText("text " + id)
                .questionType(QuestionType.TECHNICAL).status(status).build();
        q.setId(id);
        return q;
    }

    /** Repository answers with the requested ids, all APPROVED except the given stale ones. */
    private void loadAllApprovedExcept(String... stale) {
        List<String> staleIds = List.of(stale);
        when(questionRepository.findByIdInAndActiveTrue(anyList())).thenAnswer(inv -> {
            List<String> ids = inv.getArgument(0);
            return ids.stream().map(id -> q(id, staleIds.contains(id) ? QuestionStatus.ARCHIVED : QuestionStatus.APPROVED))
                    .toList();
        });
    }

    @Test
    void pick_returnsCountDistinctQuestions_neverExcluded() {
        when(pool.approvedIds(FILTER)).thenReturn(List.of("a", "b", "c", "d", "e"));
        loadAllApprovedExcept();
        var topic = Topic.builder().name("Java").build();
        topic.setId("t");
        when(topicRepository.findAllById(List.of("t"))).thenReturn(List.of(topic));

        List<RandomQuestionResponse> picked = service.pick(FILTER, 3, List.of("a", "b"));

        assertThat(picked).extracting(RandomQuestionResponse::getId).containsExactlyInAnyOrder("c", "d", "e");
        assertThat(picked.get(0).getQuestionText()).startsWith("text ");
        assertThat(picked).extracting(RandomQuestionResponse::getTopicName).containsOnly("Java");
    }

    @Test
    void pick_notEnoughAfterExclusion_throwsQue005WithoutLoadingRows() {
        when(pool.approvedIds(FILTER)).thenReturn(List.of("a", "b", "c"));

        assertThatThrownBy(() -> service.pick(FILTER, 2, List.of("a", "b")))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_005);
        verifyNoInteractions(questionRepository);
    }

    @Test
    void pick_emptyPool_throwsQue005() {
        when(pool.approvedIds(FILTER)).thenReturn(List.of());

        assertThatThrownBy(() -> service.pick(FILTER, 1, null))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_005);
    }

    @Test
    void pick_staleCachedId_isSkippedAndToppedUp() {
        when(pool.approvedIds(FILTER)).thenReturn(List.of("a", "b", "c", "d"));
        loadAllApprovedExcept("b");

        List<RandomQuestionResponse> picked = service.pick(FILTER, 3, null);

        assertThat(picked).extracting(RandomQuestionResponse::getId)
                .hasSize(3).doesNotContain("b").containsExactlyInAnyOrder("a", "c", "d");
    }

    @Test
    void pick_staleIdsLeaveTooFew_throwsQue005() {
        when(pool.approvedIds(FILTER)).thenReturn(List.of("a", "b"));
        loadAllApprovedExcept("b");

        assertThatThrownBy(() -> service.pick(FILTER, 2, null))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_005);
        verify(questionRepository).findByIdInAndActiveTrue(anyList());
    }

    @Test
    void cacheKey_ignoresTagOrderAndDuplicates() {
        var one = new RandomQuestionFilter("t", null, QuestionType.CODING, List.of("b", "a", "a"));
        var two = new RandomQuestionFilter("t", null, QuestionType.CODING, List.of("a", "b"));

        assertThat(one.cacheKey()).isEqualTo(two.cacheKey()).isEqualTo("t=t|d=|type=coding|tags=a,b");
        assertThat(one.toQuestionFilter().status()).isEqualTo(QuestionStatus.APPROVED);
        assertThat(one.toQuestionFilter().active()).isTrue();
    }
}
