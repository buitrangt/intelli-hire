package org.intellihireinterview.controller;

import lombok.extern.slf4j.Slf4j;
import org.intellihireinterview.client.GradingClient;
import org.intellihireinterview.dto.AnswerMessage;
import org.intellihireinterview.dto.NextMessage;
import org.intellihireinterview.dto.QuestionMessage;
import org.intellihireinterview.dto.SessionDetailResponse;
import org.intellihireinterview.dto.SubmitAnswerRequest;
import org.intellihireinterview.entity.InterviewSession;
import org.intellihireinterview.entity.QuestionLog;
import org.intellihireinterview.repository.QuestionLogRepository;
import org.intellihireinterview.service.AnswerService;
import org.intellihireinterview.service.InterviewSessionService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.messaging.handler.annotation.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

/**
 * The interview room's socket. One question at a time:
 * start -> QUESTION, answer -> FEEDBACK (the grade of that answer), next -> QUESTION or SESSION_END.
 * Everything is sent to /topic/interview/{sessionId}.
 */
@Slf4j
@Controller
public class InterviewWebSocketController {

    private final AnswerService answerService;
    private final InterviewSessionService sessionService;
    private final QuestionLogRepository questionLogRepo;
    private final SimpMessagingTemplate messagingTemplate;
    private final GradingClient gradingClient;
    private final Executor feedbackExecutor;

    public InterviewWebSocketController(AnswerService answerService,
                                        InterviewSessionService sessionService,
                                        QuestionLogRepository questionLogRepo,
                                        SimpMessagingTemplate messagingTemplate,
                                        GradingClient gradingClient,
                                        @Qualifier("feedbackExecutor") Executor feedbackExecutor) {
        this.answerService = answerService;
        this.sessionService = sessionService;
        this.questionLogRepo = questionLogRepo;
        this.messagingTemplate = messagingTemplate;
        this.gradingClient = gradingClient;
        this.feedbackExecutor = feedbackExecutor;
    }

    /**
     * Client sends to: /app/interview/{sessionId}/answer
     * The answer is saved, then graded right away (off this thread: the LLM takes seconds) and the
     * grade is sent back as a FEEDBACK message. The next question only comes when the client asks for it.
     */
    @MessageMapping("/interview/{sessionId}/answer")
    public void handleAnswer(@DestinationVariable Long sessionId,
                             @Payload AnswerMessage answerMessage,
                             @Header(value = "X-User-Id", required = false) String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            log.warn("Rejected WebSocket answer for session {} — missing X-User-Id header", sessionId);
            sendError(sessionId);
            return;
        }

        var request = new SubmitAnswerRequest();
        request.setQuestionId(answerMessage.getQuestionId());
        request.setAnswerText(answerMessage.getAnswerText());

        try {
            answerService.submitAnswer(sessionId, userIdHeader, request);
        } catch (Exception e) {
            log.warn("Error submitting answer for session {}: {}", sessionId, e.getMessage());
            sendError(sessionId);
            return;
        }

        var logs = questionLogRepo.findBySessionIdOrderByQuestionOrder(sessionId);
        var current = logs.stream()
            .filter(ql -> ql.getQuestionId().equals(answerMessage.getQuestionId()))
            .findFirst();
        var session = sessionOf(sessionId, userIdHeader);
        String topic = session == null ? null : session.getTopic();
        String language = session == null ? null : session.getLanguage();

        feedbackExecutor.execute(() -> sendFeedback(sessionId, userIdHeader, topic, language, logs.size(),
            current.orElse(null), answerMessage));
    }

    private void sendFeedback(Long sessionId, String userId, String topic, String language, int total,
                              QuestionLog question, AnswerMessage answer) {
        var base = QuestionMessage.builder()
            .type("FEEDBACK")
            .questionId(answer.getQuestionId())
            .questionText(question != null ? question.getQuestionText() : null)
            .questionOrder(question != null ? question.getQuestionOrder() : null)
            .totalQuestions(total);
        try {
            var graded = gradingClient.gradeAnswer(userId, sessionId, topic, language, total, answer.getQuestionId(),
                question != null ? question.getQuestionText() : "",
                question != null ? question.getSkillName() : null, answer.getAnswerText());
            if (graded.isPresent()) {
                var g = graded.get();
                base.score(g.score()).maxScore(g.maxScore()).feedback(g.feedback()).sampleAnswer(g.sampleAnswer())
                    .evaluation(g.evaluation());
            } else {
                base.gradingFailed(true);
            }
        } catch (Exception e) {
            log.warn("Feedback for session {} question {} failed: {}", sessionId, answer.getQuestionId(), e.getMessage());
            base.gradingFailed(true);
        }
        messagingTemplate.convertAndSend(topic(sessionId), base.build());
    }

    /**
     * Client sends to: /app/interview/{sessionId}/next once it has shown the feedback of {@code questionId}.
     * Sends the following question, or ends the session after the last one.
     */
    @MessageMapping("/interview/{sessionId}/next")
    public void handleNext(@DestinationVariable Long sessionId,
                           @Payload NextMessage next,
                           @Header(value = "X-User-Id", required = false) String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            log.warn("Rejected WebSocket next for session {} — missing X-User-Id header", sessionId);
            sendError(sessionId);
            return;
        }
        try {
            sessionService.getSession(sessionId, userIdHeader); // the session must be this user's
        } catch (Exception e) {
            log.warn("Rejected WebSocket next for session {}: {}", sessionId, e.getMessage());
            sendError(sessionId);
            return;
        }

        var logs = questionLogRepo.findBySessionIdOrderByQuestionOrder(sessionId);
        int nextOrder = logs.stream()
            .filter(ql -> ql.getQuestionId().equals(next.getQuestionId()))
            .findFirst()
            .map(ql -> ql.getQuestionOrder() + 1)
            .orElse(Integer.MAX_VALUE);

        var nextQuestion = logs.stream()
            .filter(ql -> ql.getQuestionOrder() == nextOrder)
            .findFirst();

        QuestionMessage message;
        if (nextQuestion.isPresent()) {
            message = questionMessage(nextQuestion.get(), logs);
        } else {
            completeSession(sessionId, userIdHeader);
            message = sessionEnd(logs.size());
        }

        messagingTemplate.convertAndSend(topic(sessionId), message);
    }

    /**
     * Client sends to: /app/interview/{sessionId}/start
     * Service pushes the first unanswered question to /topic/interview/{sessionId}, so a candidate who
     * left the room carries on where they stopped. With nothing left to answer, the session ends.
     */
    @MessageMapping("/interview/{sessionId}/start")
    public void handleStart(@DestinationVariable Long sessionId,
                            @Header(value = "X-User-Id", required = false) String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            log.warn("Rejected WebSocket start for session {} — missing X-User-Id header", sessionId);
            sendError(sessionId);
            return;
        }

        Set<String> answered;
        try {
            // also checks that the session is this user's
            answered = sessionService.getSessionDetail(sessionId, userIdHeader).getAnswers().stream()
                .map(SessionDetailResponse.AnswerDto::getQuestionId)
                .collect(Collectors.toSet());
        } catch (Exception e) {
            log.warn("Rejected WebSocket start for session {}: {}", sessionId, e.getMessage());
            sendError(sessionId);
            return;
        }

        var logs = questionLogRepo.findBySessionIdOrderByQuestionOrder(sessionId);
        var pending = logs.stream()
            .filter(ql -> !answered.contains(ql.getQuestionId()))
            .findFirst();

        if (pending.isPresent()) {
            messagingTemplate.convertAndSend(topic(sessionId), questionMessage(pending.get(), logs));
            return;
        }
        if (!logs.isEmpty()) {
            completeSession(sessionId, userIdHeader);
        }
        messagingTemplate.convertAndSend(topic(sessionId), sessionEnd(logs.size()));
    }

    private void completeSession(Long sessionId, String userId) {
        try {
            sessionService.endSession(sessionId, userId);
        } catch (Exception e) {
            log.warn("Could not auto-complete session {}: {}", sessionId, e.getMessage());
        }
    }

    private static QuestionMessage sessionEnd(int totalQuestions) {
        return QuestionMessage.builder().type("SESSION_END").totalQuestions(totalQuestions).build();
    }

    private static QuestionMessage questionMessage(QuestionLog ql, List<QuestionLog> logs) {
        return QuestionMessage.builder()
            .type("QUESTION")
            .questionId(ql.getQuestionId())
            .questionText(ql.getQuestionText())
            .questionOrder(ql.getQuestionOrder())
            .totalQuestions(logs.size())
            .build();
    }

    /** The user's session, or null when it cannot be read (the answer is then graded with defaults). */
    private InterviewSession sessionOf(Long sessionId, String userId) {
        try {
            return sessionService.getSession(sessionId, userId);
        } catch (Exception e) {
            return null;
        }
    }

    private void sendError(Long sessionId) {
        messagingTemplate.convertAndSend(topic(sessionId), QuestionMessage.builder().type("ERROR").build());
    }

    private static String topic(Long sessionId) {
        return "/topic/interview/" + sessionId;
    }
}
