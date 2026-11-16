package org.aibles.intellihirequestion.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.aibles.intellihirequestion.dto.response.RandomQuestionResponse;
import org.aibles.intellihirequestion.entity.enums.QuestionType;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.exception.GlobalExceptionHandler;
import org.aibles.intellihirequestion.service.QuestionGenerationService;
import org.aibles.intellihirequestion.service.QuestionModerationService;
import org.aibles.intellihirequestion.service.QuestionService;
import org.aibles.intellihirequestion.service.RandomQuestionService;
import org.aibles.intellihirequestion.service.RubricService;
import org.aibles.intellihirequestion.specification.RandomQuestionFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.format.support.FormattingConversionService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * Pins the wire contract interview-service's QuestionServiceClient / QuestionDto rely on:
 * query params count, topic_id, difficulty_id; body {success, data:[{id, question_text, topic_id, difficulty_id}]}.
 */
class RandomQuestionContractTest {

    private final RandomQuestionService randomService = mock(RandomQuestionService.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        FormattingConversionService conversion = new FormattingConversionService();
        conversion.addConverter(String.class, QuestionType.class, QuestionType::from);
        mvc = MockMvcBuilders.standaloneSetup(new QuestionController(
                        mock(QuestionService.class), mock(RubricService.class), randomService,
                        mock(QuestionModerationService.class), mock(QuestionGenerationService.class)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setConversionService(conversion)
                .build();
    }

    @Test
    void random_usesInterviewClientParamsAndSnakeCaseFields() throws Exception {
        when(randomService.pick(any(), anyInt(), any())).thenReturn(List.of(RandomQuestionResponse.builder()
                .id("q1").questionText("What is a JVM?").questionType(QuestionType.TECHNICAL)
                .topicId("t1").difficultyId("d1").build()));

        mvc.perform(get("/v1/questions/random")
                        .param("count", "3").param("topic_id", "t1").param("difficulty_id", "d1")
                        .param("type", "Technical").param("excludeIds", "x1", "x2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value("q1"))
                .andExpect(jsonPath("$.data[0].question_text").value("What is a JVM?"))
                .andExpect(jsonPath("$.data[0].topic_id").value("t1"))
                .andExpect(jsonPath("$.data[0].difficulty_id").value("d1"))
                .andExpect(jsonPath("$.data[0].question_type").value("technical"));

        verify(randomService).pick(eq(new RandomQuestionFilter("t1", "d1", QuestionType.TECHNICAL, null)), eq(3),
                eq(List.of("x1", "x2")));
    }

    @Test
    void random_notEnough_returns422Que005() throws Exception {
        when(randomService.pick(any(), anyInt(), any())).thenThrow(new BaseException(ErrorCode.QUE_005));

        mvc.perform(get("/v1/questions/random").param("count", "5"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("QUE_005"));
    }
}
