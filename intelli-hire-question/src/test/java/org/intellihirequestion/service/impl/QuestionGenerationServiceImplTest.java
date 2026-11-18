package org.aibles.intellihirequestion.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import org.aibles.intellihirequestion.client.ResumeProfileClient;
import org.aibles.intellihirequestion.dto.ai.GeneratedQuestionsAi;
import org.aibles.intellihirequestion.dto.ai.GeneratedQuestionsAi.Item;
import org.aibles.intellihirequestion.dto.request.GenerateQuestionsRequest;
import org.aibles.intellihirequestion.dto.response.DifficultyResponse;
import org.aibles.intellihirequestion.dto.response.GeneratedQuestionResponse;
import org.aibles.intellihirequestion.dto.response.TopicResponse;
import org.aibles.intellihirequestion.dto.resume.CandidateProfile;
import org.aibles.intellihirequestion.entity.enums.QuestionType;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.service.DifficultyService;
import org.aibles.intellihirequestion.service.TopicService;
import org.aibles.intellihirequestion.service.ai.QuestionGenerationAiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class QuestionGenerationServiceImplTest {

    @Mock ResumeProfileClient resumeProfileClient;
    @Mock TopicService topicService;
    @Mock DifficultyService difficultyService;
    @Mock QuestionGenerationAiClient aiClient;
    @InjectMocks QuestionGenerationServiceImpl generationService;

    private final CandidateProfile profile = new CandidateProfile("r1", "CV", "JUNIOR", null, 0, "INTERMEDIATE",
            null, null, List.of(), List.of(), List.of(), List.of(), null, null);

    @BeforeEach
    void setUp() {
        when(difficultyService.list()).thenReturn(List.of(
                new DifficultyResponse("d1", "EASY", 1, null), new DifficultyResponse("d2", "MEDIUM", 2, null)));
        when(topicService.list()).thenReturn(List.of(new TopicResponse("t1", "Java", null, null, 1, true)));
        when(resumeProfileClient.getProfile("r1", "u1")).thenReturn(profile);
    }

    private static GenerateQuestionsRequest request(Integer count) {
        GenerateQuestionsRequest request = new GenerateQuestionsRequest();
        request.setResumeId("r1");
        request.setCount(count);
        return request;
    }

    private void aiAnswers(Item... items) {
        when(aiClient.generate(any(), any(), any(), any())).thenReturn(new GeneratedQuestionsAi(Arrays.asList(items)));
    }

    @Test
    void generate_mapsTopicAndDifficultyNamesCaseInsensitively() {
        aiAnswers(new Item(" Explain the JIT. ", "Technical", "  java ", "medium", "probes JVM claim", List.of("JIT", " ")));

        GeneratedQuestionResponse q = generationService.generate(request(1), "u1").get(0);

        assertThat(q.getQuestionText()).isEqualTo("Explain the JIT.");
        assertThat(q.getQuestionType()).isEqualTo(QuestionType.TECHNICAL);
        assertThat(q.getTopicId()).isEqualTo("t1");
        assertThat(q.getTopicName()).isEqualTo("Java");
        assertThat(q.getDifficultyId()).isEqualTo("d2");
        assertThat(q.getDifficultyName()).isEqualTo("MEDIUM");
        assertThat(q.getKeywords()).containsExactly("JIT");
    }

    @Test
    void generate_unknownTopicKeepsNameWithNullId_andUnknownTypeFallsBackToTechnical() {
        aiAnswers(new Item("Q?", "trivia", "Kubernetes", "IMPOSSIBLE", null, null));

        GeneratedQuestionResponse q = generationService.generate(request(1), "u1").get(0);

        assertThat(q.getTopicId()).isNull();
        assertThat(q.getTopicName()).isEqualTo("Kubernetes");
        assertThat(q.getDifficultyId()).isNull();
        assertThat(q.getQuestionType()).isEqualTo(QuestionType.TECHNICAL);
        assertThat(q.getKeywords()).isEmpty();
    }

    @Test
    void generate_requiredTypeAndDifficultyOverrideTheModel() {
        GenerateQuestionsRequest request = request(2);
        request.setQuestionType(QuestionType.CODING);
        request.setDifficultyName("Easy");
        aiAnswers(new Item("Q1", "behavioral", "Java", "MEDIUM", null, null),
                new Item("Q2", "technical", "Java", null, null, null));

        List<GeneratedQuestionResponse> questions = generationService.generate(request, "u1");

        assertThat(questions).allMatch(q -> q.getQuestionType() == QuestionType.CODING && "d1".equals(q.getDifficultyId()));
    }

    @Test
    void generate_dropsBlankItemsAndCapsAtCount() {
        aiAnswers(null, new Item(" ", "technical", null, null, null, null),
                new Item("A", null, null, null, null, null), new Item("B", null, null, null, null, null),
                new Item("C", null, null, null, null, null));

        assertThat(generationService.generate(request(2), "u1"))
                .extracting(GeneratedQuestionResponse::getQuestionText).containsExactly("A", "B");
    }

    @Test
    void generate_noUsableQuestion_throwsQue022() {
        aiAnswers(new Item("  ", null, null, null, null, null));

        assertThatThrownBy(() -> generationService.generate(request(3), "u1"))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_022);
    }

    @Test
    void generate_unknownDifficultyName_throwsQue003BeforeCallingResumeOrAi() {
        GenerateQuestionsRequest request = request(1);
        request.setDifficultyName("legendary");

        assertThatThrownBy(() -> generationService.generate(request, "u1"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_003);
        verifyNoInteractions(resumeProfileClient, aiClient);
    }

    @Test
    void generate_resumeFailure_propagatesWithoutCallingAi() {
        when(resumeProfileClient.getProfile("r1", "u1")).thenThrow(new BaseException(ErrorCode.QUE_024));

        assertThatThrownBy(() -> generationService.generate(request(1), "u1"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_024);
        verifyNoInteractions(aiClient);
    }

    @Test
    void generate_aiFailure_propagates() {
        when(aiClient.generate(any(), any(), any(), any())).thenThrow(new BaseException(ErrorCode.QUE_021));

        assertThatThrownBy(() -> generationService.generate(request(1), "u1"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_021);
    }
}
