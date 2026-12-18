package org.intellihireinterview.service;

import org.intellihireinterview.client.QuestionServiceClient;
import org.intellihireinterview.client.dto.GeneratedQuestionDto;
import org.intellihireinterview.client.dto.QuestionDto;
import org.intellihireinterview.exception.QuestionGenerationException;
import org.intellihireinterview.dto.event.SessionCompletedEvent;
import org.intellihireinterview.entity.InterviewSession;
import org.intellihireinterview.entity.QuestionLog;
import org.intellihireinterview.entity.enums.SessionStatus;
import org.intellihireinterview.dto.CreateSessionRequest;
import org.intellihireinterview.exception.SessionNotActiveException;
import org.intellihireinterview.exception.SessionNotFoundException;
import org.intellihireinterview.kafka.SessionEventProducer;
import org.intellihireinterview.mapper.SessionMapper;
import org.intellihireinterview.repository.InterviewSessionRepository;
import org.intellihireinterview.repository.QuestionLogRepository;
import org.intellihireinterview.repository.UserAnswerRawRepository;
import org.intellihireinterview.service.impl.InterviewSessionServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InterviewSessionServiceTest {

    @Mock InterviewSessionRepository sessionRepo;
    @Mock QuestionLogRepository questionLogRepo;
    @Mock UserAnswerRawRepository answerRepo;
    @Mock QuestionServiceClient questionClient;
    @Mock SessionMapper sessionMapper;
    @Mock SessionEventProducer sessionEventProducer;
    @Mock org.springframework.transaction.PlatformTransactionManager txManager;
    @InjectMocks InterviewSessionServiceImpl service;

    @Test
    void createSession_savesSessionWithActiveStatus() {
        var request = new CreateSessionRequest();
        request.setTopic("Java");
        request.setDifficulty("mid");
        request.setQuestionCount(2);

        var questionDto = new QuestionDto();
        questionDto.setId("q-001");
        questionDto.setQuestionText("What is JVM?");
        questionDto.setTopicName("Java");

        when(questionClient.getRandomQuestions(any(), any(), any(), anyInt()))
            .thenReturn(List.of(questionDto));
        when(sessionRepo.save(any())).thenAnswer(inv -> {
            var s = (InterviewSession) inv.getArgument(0);
            s.setId(1L);
            return s;
        });

        var result = service.createSession("1", request);

        assertThat(result.getTopic()).isEqualTo("Java");
        assertThat(result.getStatus()).isEqualTo(SessionStatus.ACTIVE);
        verify(questionLogRepo).saveAll(argThat(logs -> {
            var iterator = logs.iterator();
            return iterator.hasNext() && "Java".equals(iterator.next().getSkillName());
        }));
    }

    @Test
    void createSession_fromBank_asksForTheChosenTopicDifficultyAndType() {
        var request = new CreateSessionRequest();
        request.setTopic("Java");
        request.setTopicId("t-java");
        request.setDifficultyId("d-mid");
        request.setQuestionType("Behavioral");
        request.setQuestionCount(2);

        var questionDto = new QuestionDto();
        questionDto.setId("q-001");
        questionDto.setQuestionText("Tell me about a conflict");
        when(questionClient.getRandomQuestions("t-java", "d-mid", "behavioral", 2)).thenReturn(List.of(questionDto));
        when(sessionRepo.save(any())).thenAnswer(inv -> {
            var s = (InterviewSession) inv.getArgument(0);
            s.setId(1L);
            return s;
        });

        service.createSession("1", request);

        verify(questionClient).getRandomQuestions("t-java", "d-mid", "behavioral", 2);
    }

    @Test
    void createSession_keepsTheLanguageOfTheInterview() {
        var request = new CreateSessionRequest();
        request.setTopic("Java");
        request.setLanguage("English");
        request.setQuestionCount(1);
        var questionDto = new QuestionDto();
        questionDto.setId("q-001");
        questionDto.setQuestionText("What is JVM?");
        when(questionClient.getRandomQuestions(any(), any(), any(), anyInt())).thenReturn(List.of(questionDto));
        when(sessionRepo.save(any())).thenAnswer(inv -> {
            var s = (InterviewSession) inv.getArgument(0);
            s.setId(1L);
            return s;
        });

        assertThat(service.createSession("1", request).getLanguage()).isEqualTo("en");
    }

    @Test
    void createSession_fromBank_mixedOrBlankFiltersMeanAny() {
        var request = new CreateSessionRequest();
        request.setTopic("Java");
        request.setTopicId(" ");
        request.setQuestionType("mixed");
        request.setQuestionCount(3);

        var questionDto = new QuestionDto();
        questionDto.setId("q-001");
        questionDto.setQuestionText("What is JVM?");
        when(questionClient.getRandomQuestions(null, null, null, 3)).thenReturn(List.of(questionDto));
        when(sessionRepo.save(any())).thenAnswer(inv -> {
            var s = (InterviewSession) inv.getArgument(0);
            s.setId(1L);
            return s;
        });

        service.createSession("1", request);

        verify(questionClient).getRandomQuestions(null, null, null, 3);
    }

    @Test
    void createSession_withNoQuestionsReturned_throwsNoQuestionsAvailableException() {
        var request = new CreateSessionRequest();
        request.setTopic("Java");
        request.setDifficulty("mid");
        request.setQuestionCount(5);

        when(questionClient.getRandomQuestions(any(), any(), any(), anyInt()))
            .thenReturn(List.of());
        when(sessionRepo.save(any())).thenAnswer(inv -> {
            var s = (InterviewSession) inv.getArgument(0);
            s.setId(1L);
            return s;
        });

        assertThatThrownBy(() -> service.createSession("1", request))
            .isInstanceOf(org.intellihireinterview.exception.NoQuestionsAvailableException.class);
    }

    @Test
    void endSession_setsStatusCompleted() {
        var session = InterviewSession.builder()
            .id(1L).userId("1").status(SessionStatus.ACTIVE).topic("Java").build();
        when(sessionRepo.findByIdAndUserId(1L, "1")).thenReturn(Optional.of(session));
        when(sessionRepo.save(any())).thenReturn(session);

        service.endSession(1L, "1");

        assertThat(session.getStatus()).isEqualTo(SessionStatus.COMPLETED);
        assertThat(session.getEndedAt()).isNotNull();
    }

    @Test
    void endSession_throwsIfNotFound() {
        when(sessionRepo.findByIdAndUserId(anyLong(), anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.endSession(99L, "1"))
            .isInstanceOf(SessionNotFoundException.class);
    }

    @Test
    void listSessions_delegatesToRepository() {
        when(sessionRepo.findByUserIdOrderByCreatedAtDesc("42")).thenReturn(List.of());

        var result = service.listSessions("42");

        assertThat(result).isEmpty();
        verify(sessionRepo).findByUserIdOrderByCreatedAtDesc("42");
    }

    @Test
    void endSession_throwsIfAlreadyCompleted() {
        var session = InterviewSession.builder()
            .id(1L).userId("1").status(SessionStatus.COMPLETED).topic("Java").build();
        when(sessionRepo.findByIdAndUserId(1L, "1")).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> service.endSession(1L, "1"))
            .isInstanceOf(SessionNotActiveException.class);
    }

    @Test
    void endSession_publishesSessionCompletedEvent() {
        var session = InterviewSession.builder()
            .id(1L).userId("1").status(SessionStatus.ACTIVE).topic("Java")
            .difficulty("mid").build();
        when(sessionRepo.findByIdAndUserId(1L, "1")).thenReturn(Optional.of(session));
        when(sessionRepo.save(any())).thenReturn(session);
        when(questionLogRepo.findBySessionIdOrderByQuestionOrder(1L)).thenReturn(List.of());
        when(answerRepo.findBySessionIdOrderBySubmittedAt(1L)).thenReturn(List.of());

        service.endSession(1L, "1");

        verify(sessionEventProducer).publishSessionCompleted(argThat(event ->
            event.getSessionId().equals(1L) &&
            "COMPLETED".equals(event.getFinalStatus()) &&
            event.getUserId().equals("1")
        ));
    }

    private CreateSessionRequest resumeRequest(String resumeId, String jdAnalysisId) {
        var request = new CreateSessionRequest();
        request.setTopic("My CV");
        request.setDifficulty("MID");
        request.setQuestionCount(3);
        request.setQuestionSource("resume");
        request.setResumeId(resumeId);
        request.setJdAnalysisId(jdAnalysisId);
        request.setQuestionType("mixed");
        request.setLanguage("Vietnamese");
        return request;
    }

    @Test
    void resumeSource_storesGeneratedQuestionsAndIds() {
        when(questionClient.generateQuestions(eq("1"), eq("r1"), eq("a1"), eq(3), any(), any(), any()))
            .thenReturn(List.of(new GeneratedQuestionDto("Q1", null, " Spring Boot ", "Java"),
                new GeneratedQuestionDto("Q2", "bank-2", " ", "PostgreSQL"),
                new GeneratedQuestionDto("Q3", null, null, null)));
        when(sessionRepo.save(any())).thenAnswer(inv -> {
            var s = (InterviewSession) inv.getArgument(0);
            s.setId(1L);
            return s;
        });

        var result = service.createSession("1", resumeRequest("r1", "a1"));

        assertThat(result.getStatus()).isEqualTo(SessionStatus.ACTIVE);
        assertThat(result.getResumeId()).isEqualTo("r1");
        assertThat(result.getJdAnalysisId()).isEqualTo("a1");
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<QuestionLog>> logs = ArgumentCaptor.forClass(List.class);
        verify(questionLogRepo).saveAll(logs.capture());
        assertThat(logs.getValue()).extracting(QuestionLog::getQuestionText).containsExactly("Q1", "Q2", "Q3");
        assertThat(logs.getValue()).extracting(QuestionLog::getSkillName)
            .containsExactly("Spring Boot", "PostgreSQL", null);
        var ids = logs.getValue().stream().map(QuestionLog::getQuestionId).toList();
        // AI questions get a unique synthetic id (the room and answers key on it); bank fallback keeps its id
        assertThat(ids.get(0)).startsWith("ai-");
        assertThat(ids.get(1)).isEqualTo("bank-2");
        assertThat(ids.get(2)).startsWith("ai-").isNotEqualTo(ids.get(0));
        // grading_results.question_id and report.question_scores.question_id are varchar(36)
        assertThat(ids).allSatisfy(id -> assertThat(id.length()).isLessThanOrEqualTo(36));
        assertThat(logs.getValue()).extracting(QuestionLog::getQuestionOrder).containsExactly(1, 2, 3);
        verify(questionClient, never()).getRandomQuestions(any(), any(), any(), anyInt());
    }

    @Test
    void resumeSource_generatesBeforeOpeningATransaction() {
        when(questionClient.generateQuestions(any(), any(), any(), anyInt(), any(), any(), any()))
            .thenReturn(List.of(new GeneratedQuestionDto("Q1", null, null, null)));
        when(sessionRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.createSession("1", resumeRequest("r1", null));

        // the slow AI call must not hold a DB connection
        var order = inOrder(questionClient, txManager);
        order.verify(questionClient).generateQuestions(any(), any(), any(), anyInt(), any(), any(), any());
        order.verify(txManager).getTransaction(any());
    }

    @Test
    void resumeSource_mapsFormValuesToQuestionServiceValues() {
        when(questionClient.generateQuestions(any(), any(), any(), anyInt(), any(), any(), any()))
            .thenReturn(List.of(new GeneratedQuestionDto("Q1", null, null, null)));
        when(sessionRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var request = resumeRequest("r1", null);
        request.setDifficultyName("Senior");
        request.setQuestionType("behavioral");

        service.createSession("1", request);

        // senior -> HARD, behavioral kept, Vietnamese -> vi
        verify(questionClient).generateQuestions("1", "r1", null, 3, "behavioral", "HARD", "vi");
    }

    @Test
    void resumeSource_mixedTypeAndUnknownLanguageAreNotSent() {
        when(questionClient.generateQuestions(any(), any(), any(), anyInt(), any(), any(), any()))
            .thenReturn(List.of(new GeneratedQuestionDto("Q1", null, null, null)));
        when(sessionRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var request = resumeRequest("r1", null);
        request.setLanguage("Klingon");

        service.createSession("1", request);

        verify(questionClient).generateQuestions("1", "r1", null, 3, null, "MEDIUM", null);
    }

    @Test
    void resumeSource_generationFailureLeavesNoSession() {
        when(questionClient.generateQuestions(any(), any(), any(), anyInt(), any(), any(), any()))
            .thenThrow(new QuestionGenerationException("Resume not found"));

        assertThatThrownBy(() -> service.createSession("1", resumeRequest("r1", null)))
            .isInstanceOf(QuestionGenerationException.class);

        verify(sessionRepo, never()).save(any());
        verify(questionLogRepo, never()).saveAll(anyList());
    }
}
