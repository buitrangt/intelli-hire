package org.aibles.intellihirequestion.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.util.List;
import org.aibles.intellihirequestion.client.ResumeProfileClient;
import org.aibles.intellihirequestion.dto.ai.GeneratedQuestionsAi;
import org.aibles.intellihirequestion.dto.ai.GeneratedQuestionsAi.Item;
import org.aibles.intellihirequestion.dto.request.GenerateQuestionsRequest;
import org.aibles.intellihirequestion.dto.response.DifficultyResponse;
import org.aibles.intellihirequestion.dto.response.GeneratedQuestionResponse;
import org.aibles.intellihirequestion.dto.response.TopicResponse;
import org.aibles.intellihirequestion.dto.resume.PracticeProfile;
import org.aibles.intellihirequestion.dto.resume.PracticeProfile.PracticeItem;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.service.DifficultyService;
import org.aibles.intellihirequestion.service.TopicService;
import org.aibles.intellihirequestion.service.ai.QuestionGenerationAiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/** POST /questions/generate with jdAnalysisId (plan phase 5). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class QuestionGenerationJdPracticeTest {

    private static final List<PracticeItem> PLAN = List.of(
            new PracticeItem("Kafka", "Kafka consumer groups", 1, "Missing must-have", List.of("technical"), "MEDIUM"),
            new PracticeItem("Spring Boot", "Transactions", 2, "Weak evidence", List.of("coding"), "HARD"));

    @Mock ResumeProfileClient resumeProfileClient;
    @Mock TopicService topicService;
    @Mock DifficultyService difficultyService;
    @Mock QuestionGenerationAiClient aiClient;
    @Mock PracticeFallbackPicker fallbackPicker;
    @InjectMocks QuestionGenerationServiceImpl service;

    private final PracticeProfile profile = new PracticeProfile("a1", "jd1", "r1", "Backend Java", "FPT", null,
            null, List.of(), List.of(), PLAN, "summary", null);

    @BeforeEach
    void setUp() {
        when(difficultyService.list()).thenReturn(List.of(new DifficultyResponse("d1", "EASY", 1, null),
                new DifficultyResponse("d2", "MEDIUM", 2, null)));
        when(topicService.list()).thenReturn(List.of(new TopicResponse("t1", "Spring Boot", null, null, 1, true)));
        when(resumeProfileClient.getPracticeProfile("a1", "u1")).thenReturn(profile);
    }

    private static GenerateQuestionsRequest request(int count) {
        GenerateQuestionsRequest r = new GenerateQuestionsRequest();
        r.setJdAnalysisId(" a1 ");
        r.setCount(count);
        return r;
    }

    @Test
    void jdAnalysis_usesPracticeProfileAndTagsEachQuestionWithAPlanSkill() {
        when(aiClient.generateForPractice(eq(profile), any(), any(), any())).thenReturn(new GeneratedQuestionsAi(List.of(
                new Item("How do consumer groups rebalance?", "technical", "Kafka", "MEDIUM", "r", List.of("rebalance"),
                        "kafka"),
                new Item("Write a @Transactional service.", "coding", "spring boot", "EASY", "r", List.of(), null))));

        List<GeneratedQuestionResponse> questions = service.generate(request(2), "u1");

        assertThat(questions).hasSize(2);
        assertThat(questions).extracting(GeneratedQuestionResponse::getSkill).containsExactly("Kafka", "Spring Boot");
        assertThat(questions).extracting(GeneratedQuestionResponse::isFallback).containsOnly(false);
        assertThat(questions.get(1).getTopicId()).isEqualTo("t1");
        verify(resumeProfileClient, never()).getProfile(any(), any());
        verifyNoInteractions(fallbackPicker);
    }

    @Test
    void jdAnalysis_focusAreasComeFromThePracticePlan() {
        when(aiClient.generateForPractice(any(), any(), any(), any())).thenReturn(new GeneratedQuestionsAi(List.of(
                new Item("Q?", "technical", "Kafka", "MEDIUM", null, null, "Kafka"))));

        service.generate(request(1), "u1");

        ArgumentCaptor<GenerateQuestionsRequest> captor = ArgumentCaptor.forClass(GenerateQuestionsRequest.class);
        verify(aiClient).generateForPractice(any(), any(), any(), captor.capture());
        assertThat(captor.getValue().getFocusAreas())
                .containsExactly("Kafka (Kafka consumer groups)", "Spring Boot (Transactions)");
    }

    @Test
    void aiFailure_returnsBankQuestionsFlaggedAsFallback() {
        when(aiClient.generateForPractice(any(), any(), any(), any())).thenThrow(new BaseException(ErrorCode.QUE_021));
        GeneratedQuestionResponse bank = GeneratedQuestionResponse.builder().questionId("q1").questionText("Bank Q")
                .skill("Kafka").fallback(true).build();
        when(fallbackPicker.pick(eq(PLAN), eq(3), any(), any(), any(), any())).thenReturn(List.of(bank));

        List<GeneratedQuestionResponse> questions = service.generate(request(3), "u1");

        assertThat(questions).containsExactly(bank);
        assertThat(questions.get(0).isFallback()).isTrue();
    }

    @Test
    void aiUnreadable_alsoFallsBack() {
        when(aiClient.generateForPractice(any(), any(), any(), any())).thenReturn(new GeneratedQuestionsAi(List.of()));
        when(fallbackPicker.pick(any(), anyInt(), any(), any(), any(), any())).thenReturn(List.of(
                GeneratedQuestionResponse.builder().questionText("Bank Q").fallback(true).build()));

        assertThat(service.generate(request(1), "u1")).hasSize(1);
    }

    @Test
    void aiFailureAndNoBankMatch_throwsTheAiError() {
        when(aiClient.generateForPractice(any(), any(), any(), any())).thenThrow(new BaseException(ErrorCode.QUE_020));
        when(fallbackPicker.pick(any(), anyInt(), any(), any(), any(), any())).thenReturn(List.of());

        assertThatThrownBy(() -> service.generate(request(2), "u1"))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.QUE_020);
    }

    @Test
    void analysisNotFound_doesNotFallBack() {
        when(resumeProfileClient.getPracticeProfile("a1", "u1")).thenThrow(new BaseException(ErrorCode.QUE_025));

        assertThatThrownBy(() -> service.generate(request(2), "u1"))
                .isInstanceOf(BaseException.class).extracting("errorCode").isEqualTo(ErrorCode.QUE_025);
        verifyNoInteractions(aiClient, fallbackPicker);
    }
}
