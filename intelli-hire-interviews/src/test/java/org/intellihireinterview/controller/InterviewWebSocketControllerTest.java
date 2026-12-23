package org.intellihireinterview.controller;

import org.intellihireinterview.client.GradingClient;
import org.intellihireinterview.client.GradingClient.AnswerFeedback;
import org.intellihireinterview.dto.AnswerMessage;
import org.intellihireinterview.dto.NextMessage;
import org.intellihireinterview.dto.QuestionMessage;
import org.intellihireinterview.dto.SessionDetailResponse;
import org.intellihireinterview.entity.InterviewSession;
import org.intellihireinterview.entity.QuestionLog;
import org.intellihireinterview.entity.enums.SessionStatus;
import org.intellihireinterview.repository.QuestionLogRepository;
import org.intellihireinterview.service.AnswerService;
import org.intellihireinterview.service.InterviewSessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InterviewWebSocketControllerTest {

    @Mock AnswerService answerService;
    @Mock InterviewSessionService sessionService;
    @Mock QuestionLogRepository questionLogRepo;
    @Mock SimpMessagingTemplate messagingTemplate;
    @Mock GradingClient gradingClient;

    InterviewWebSocketController controller;

    InterviewSession session = InterviewSession.builder().id(1L).userId("1").status(SessionStatus.ACTIVE).topic("Java").build();
    QuestionLog q1 = QuestionLog.builder().questionId("q-001").questionText("Q1").skillName("JVM")
        .questionOrder(1).session(session).build();
    QuestionLog q2 = QuestionLog.builder().questionId("q-002").questionText("Q2").questionOrder(2).session(session).build();

    @BeforeEach
    void setUp() {
        // grade on the calling thread so the tests can look at what was sent
        controller = new InterviewWebSocketController(answerService, sessionService, questionLogRepo,
            messagingTemplate, gradingClient, Runnable::run);
    }

    private QuestionMessage lastSent() {
        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        ArgumentCaptor<String> dest = ArgumentCaptor.forClass(String.class);
        verify(messagingTemplate).convertAndSend(dest.capture(), payload.capture());
        assertThat(dest.getValue()).isEqualTo("/topic/interview/1");
        return (QuestionMessage) payload.getValue();
    }

    private AnswerMessage answer(String questionId) {
        var msg = new AnswerMessage();
        msg.setQuestionId(questionId);
        msg.setAnswerText("My answer");
        return msg;
    }

    private NextMessage next(String questionId) {
        var msg = new NextMessage();
        msg.setQuestionId(questionId);
        return msg;
    }

    // ---- answer -> FEEDBACK -------------------------------------------------

    @Test
    void handleAnswer_sendsTheGradeInsteadOfTheNextQuestion() {
        when(questionLogRepo.findBySessionIdOrderByQuestionOrder(1L)).thenReturn(List.of(q1, q2));
        when(sessionService.getSession(1L, "1")).thenReturn(session);
        when(gradingClient.gradeAnswer("1", 1L, "Java", null, 2, "q-001", "Q1", "JVM", "My answer"))
            .thenReturn(Optional.of(new AnswerFeedback(7.0, 10.0, "Đúng ý chính, thiếu GC.", "JVM chạy bytecode.",
                java.util.Map.of("headline", "Đúng hướng, còn thiếu"))));

        controller.handleAnswer(1L, answer("q-001"), "1");

        var sent = lastSent();
        assertThat(sent.getType()).isEqualTo("FEEDBACK");
        assertThat(sent.getQuestionId()).isEqualTo("q-001");
        assertThat(sent.getQuestionOrder()).isEqualTo(1);
        assertThat(sent.getTotalQuestions()).isEqualTo(2);
        assertThat(sent.getScore()).isEqualTo(7.0);
        assertThat(sent.getMaxScore()).isEqualTo(10.0);
        assertThat(sent.getFeedback()).isEqualTo("Đúng ý chính, thiếu GC.");
        assertThat(sent.getSampleAnswer()).isEqualTo("JVM chạy bytecode.");
        assertThat(sent.getEvaluation()).containsEntry("headline", "Đúng hướng, còn thiếu");
        assertThat(sent.getGradingFailed()).isNull();
        verify(sessionService, never()).endSession(anyLong(), anyString());
    }

    @Test
    void handleAnswer_gradesInTheLanguageOfTheInterview() {
        var english = InterviewSession.builder().id(1L).userId("1").status(SessionStatus.ACTIVE)
            .topic("Java").language("en").build();
        when(questionLogRepo.findBySessionIdOrderByQuestionOrder(1L)).thenReturn(List.of(q1, q2));
        when(sessionService.getSession(1L, "1")).thenReturn(english);
        when(gradingClient.gradeAnswer("1", 1L, "Java", "en", 2, "q-001", "Q1", "JVM", "My answer"))
            .thenReturn(Optional.of(new AnswerFeedback(7.0, 10.0, "Good.", null, null)));

        controller.handleAnswer(1L, answer("q-001"), "1");

        assertThat(lastSent().getFeedback()).isEqualTo("Good.");
        verify(gradingClient).gradeAnswer("1", 1L, "Java", "en", 2, "q-001", "Q1", "JVM", "My answer");
    }

    @Test
    void handleAnswer_gradingUnavailable_stillAnswersWithAFailedFeedback() {
        when(questionLogRepo.findBySessionIdOrderByQuestionOrder(1L)).thenReturn(List.of(q1, q2));
        when(sessionService.getSession(1L, "1")).thenReturn(session);
        when(gradingClient.gradeAnswer(any(), any(), any(), any(), anyInt(), any(), any(), any(), any()))
            .thenReturn(Optional.empty());

        controller.handleAnswer(1L, answer("q-001"), "1");

        var sent = lastSent();
        assertThat(sent.getType()).isEqualTo("FEEDBACK");
        assertThat(sent.getGradingFailed()).isTrue();
        assertThat(sent.getScore()).isNull();
    }

    @Test
    void handleAnswer_saveFails_sendsError_andDoesNotGrade() {
        doThrow(new IllegalStateException("duplicate")).when(answerService).submitAnswer(anyLong(), anyString(), any());

        controller.handleAnswer(1L, answer("q-001"), "1");

        assertThat(lastSent().getType()).isEqualTo("ERROR");
        verifyNoInteractions(gradingClient);
    }

    @Test
    void handleAnswer_missingUserId_sendsError() {
        controller.handleAnswer(1L, answer("q-010"), null);

        assertThat(lastSent().getType()).isEqualTo("ERROR");
        verifyNoInteractions(answerService);
        verifyNoInteractions(gradingClient);
    }

    // ---- next -> QUESTION | SESSION_END -----------------------------------

    @Test
    void handleNext_sendsTheFollowingQuestion() {
        when(sessionService.getSession(1L, "1")).thenReturn(session);
        when(questionLogRepo.findBySessionIdOrderByQuestionOrder(1L)).thenReturn(List.of(q1, q2));

        controller.handleNext(1L, next("q-001"), "1");

        var sent = lastSent();
        assertThat(sent.getType()).isEqualTo("QUESTION");
        assertThat(sent.getQuestionId()).isEqualTo("q-002");
        assertThat(sent.getQuestionOrder()).isEqualTo(2);
        verify(sessionService, never()).endSession(anyLong(), anyString());
    }

    @Test
    void handleNext_afterTheLastQuestion_endsTheSession() {
        when(sessionService.getSession(1L, "1")).thenReturn(session);
        when(questionLogRepo.findBySessionIdOrderByQuestionOrder(1L)).thenReturn(List.of(q1));

        controller.handleNext(1L, next("q-001"), "1");

        assertThat(lastSent().getType()).isEqualTo("SESSION_END");
        verify(sessionService).endSession(1L, "1");
    }

    @Test
    void handleNext_notThisUsersSession_sendsError() {
        when(sessionService.getSession(1L, "9")).thenThrow(new RuntimeException("not found"));

        controller.handleNext(1L, next("q-001"), "9");

        assertThat(lastSent().getType()).isEqualTo("ERROR");
        verify(sessionService, never()).endSession(anyLong(), anyString());
    }

    @Test
    void handleNext_missingUserId_sendsError() {
        controller.handleNext(1L, next("q-001"), null);

        assertThat(lastSent().getType()).isEqualTo("ERROR");
        verifyNoInteractions(sessionService);
    }

    // ---- start -------------------------------------------------------------

    private void answeredSoFar(String userId, String... questionIds) {
        var detail = new SessionDetailResponse();
        detail.setAnswers(Arrays.stream(questionIds).map(id -> {
            var dto = new SessionDetailResponse.AnswerDto();
            dto.setQuestionId(id);
            return dto;
        }).toList());
        when(sessionService.getSessionDetail(1L, userId)).thenReturn(detail);
    }

    @Test
    void handleStart_sendsFirstQuestion() {
        answeredSoFar("42");
        when(questionLogRepo.findBySessionIdOrderByQuestionOrder(1L)).thenReturn(List.of(q1, q2));

        controller.handleStart(1L, "42");

        var sent = lastSent();
        assertThat(sent.getType()).isEqualTo("QUESTION");
        assertThat(sent.getQuestionId()).isEqualTo("q-001");
        assertThat(sent.getQuestionOrder()).isEqualTo(1);
        assertThat(sent.getTotalQuestions()).isEqualTo(2);
    }

    @Test
    void handleStart_afterLeavingMidway_resumesAtTheFirstUnansweredQuestion() {
        answeredSoFar("1", "q-001");
        when(questionLogRepo.findBySessionIdOrderByQuestionOrder(1L)).thenReturn(List.of(q1, q2));

        controller.handleStart(1L, "1");

        var sent = lastSent();
        assertThat(sent.getType()).isEqualTo("QUESTION");
        assertThat(sent.getQuestionId()).isEqualTo("q-002");
        assertThat(sent.getQuestionOrder()).isEqualTo(2);
        verify(sessionService, never()).endSession(anyLong(), anyString());
    }

    @Test
    void handleStart_everyQuestionAnswered_endsTheSession() {
        answeredSoFar("1", "q-001", "q-002");
        when(questionLogRepo.findBySessionIdOrderByQuestionOrder(1L)).thenReturn(List.of(q1, q2));

        controller.handleStart(1L, "1");

        assertThat(lastSent().getType()).isEqualTo("SESSION_END");
        verify(sessionService).endSession(1L, "1");
    }

    @Test
    void handleStart_notThisUsersSession_sendsError() {
        when(sessionService.getSessionDetail(1L, "9")).thenThrow(new RuntimeException("not found"));

        controller.handleStart(1L, "9");

        assertThat(lastSent().getType()).isEqualTo("ERROR");
        verifyNoInteractions(questionLogRepo);
    }

    @Test
    void handleStart_sendsError_whenUserIdMissing() {
        controller.handleStart(1L, null);

        assertThat(lastSent().getType()).isEqualTo("ERROR");
    }

    @Test
    void handleStart_sendsSessionEnd_whenNoQuestions() {
        answeredSoFar("42");
        when(questionLogRepo.findBySessionIdOrderByQuestionOrder(1L)).thenReturn(List.of());

        controller.handleStart(1L, "42");

        assertThat(lastSent().getType()).isEqualTo("SESSION_END");
    }
}
