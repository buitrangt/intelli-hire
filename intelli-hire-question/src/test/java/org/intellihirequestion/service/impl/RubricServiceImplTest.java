package org.aibles.intellihirequestion.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihirequestion.dto.request.RubricRequest;
import org.aibles.intellihirequestion.entity.Rubric;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.mapper.QuestionMapper;
import org.aibles.intellihirequestion.repository.RubricRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RubricServiceImplTest {

    @Mock RubricRepository rubricRepository;
    @Mock QuestionSupport support;
    RubricServiceImpl rubricService;

    @BeforeEach
    void setUp() {
        rubricService = new RubricServiceImpl(rubricRepository, support, Mappers.getMapper(QuestionMapper.class));
    }

    private static RubricRequest request(Integer maxScore) {
        RubricRequest request = new RubricRequest();
        request.setCriteria(" Mentions GC roots ");
        request.setKeywords(List.of("gc", "heap"));
        request.setMaxScore(maxScore);
        return request;
    }

    private static Rubric existing(boolean active) {
        Rubric rubric = Rubric.builder().questionId("q1").criteria("old").active(active).build();
        rubric.setId("r1");
        return rubric;
    }

    @Test
    void create_new_defaultsMaxScoreTo10() {
        when(rubricRepository.findByQuestionId("q1")).thenReturn(Optional.empty());
        when(rubricRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var response = rubricService.create("q1", request(null));

        assertThat(response.getMaxScore()).isEqualTo(10);
        assertThat(response.getCriteria()).isEqualTo("Mentions GC roots");
        assertThat(response.getKeywords()).containsExactly("gc", "heap");
    }

    @Test
    void create_activeRubricExists_throwsQue007() {
        when(rubricRepository.findByQuestionId("q1")).thenReturn(Optional.of(existing(true)));

        assertThatThrownBy(() -> rubricService.create("q1", request(5)))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_007);
        verify(rubricRepository, never()).save(any());
    }

    @Test
    void create_softDeletedRubric_isReactivated() {
        Rubric old = existing(false);
        when(rubricRepository.findByQuestionId("q1")).thenReturn(Optional.of(old));
        when(rubricRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var response = rubricService.create("q1", request(20));

        assertThat(old.isActive()).isTrue();
        assertThat(response.getId()).isEqualTo("r1");
        assertThat(response.getMaxScore()).isEqualTo(20);
    }

    @Test
    void get_noActiveRubric_throwsQue006() {
        when(rubricRepository.findByQuestionIdAndActiveTrue("q1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> rubricService.get("q1"))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_006);
    }

    @Test
    void get_deletedQuestion_throwsQue001() {
        when(support.findActive("q1")).thenThrow(new BaseException(ErrorCode.QUE_001));

        assertThatThrownBy(() -> rubricService.get("q1"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_001);
    }
}
