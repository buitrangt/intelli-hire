package org.intellihireinterview.service.impl;

import org.intellihireinterview.client.QuestionServiceClient;
import org.intellihireinterview.client.dto.GeneratedQuestionDto;
import org.intellihireinterview.dto.event.SessionCompletedEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.intellihireinterview.entity.InterviewSession;
import org.intellihireinterview.entity.QuestionLog;
import org.intellihireinterview.entity.enums.SessionStatus;
import org.intellihireinterview.dto.CreateSessionRequest;
import org.intellihireinterview.dto.SessionDetailResponse;
import org.intellihireinterview.exception.NoQuestionsAvailableException;
import org.intellihireinterview.exception.SessionNotActiveException;
import org.intellihireinterview.exception.SessionNotFoundException;
import org.intellihireinterview.kafka.SessionEventProducer;
import org.intellihireinterview.mapper.SessionMapper;
import org.intellihireinterview.repository.InterviewSessionRepository;
import org.intellihireinterview.repository.QuestionLogRepository;
import org.intellihireinterview.repository.UserAnswerRawRepository;
import org.intellihireinterview.service.InterviewSessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewSessionServiceImpl implements InterviewSessionService {

    private final InterviewSessionRepository sessionRepo;
    private final QuestionLogRepository questionLogRepo;
    private final UserAnswerRawRepository answerRepo;
    private final QuestionServiceClient questionClient;
    private final SessionMapper sessionMapper;
    private final SessionEventProducer sessionEventProducer;
    private final PlatformTransactionManager txManager;

    /** Not @Transactional: the slow AI call of the resume source must not hold a DB connection. */
    @Override
    public InterviewSession createSession(String userId, CreateSessionRequest request) {
        if (request.isResumeSource()) {
            return createFromResume(userId, request);
        }
        return new TransactionTemplate(txManager).execute(status -> createFromBank(userId, request));
    }

    private InterviewSession createFromBank(String userId, CreateSessionRequest request) {
        var session = InterviewSession.builder()
            .userId(userId)
            .topic(request.getTopic())
            .difficulty(request.getDifficulty())
            .language(mapLanguage(request.getLanguage()))
            .status(SessionStatus.CREATED)
            .build();
        session = sessionRepo.save(session);

        var questions = questionClient.getRandomQuestions(
            blankToNull(request.getTopicId()), blankToNull(request.getDifficultyId()),
            bankQuestionType(request.getQuestionType()), request.getQuestionCount());

        if (questions.isEmpty()) {
            throw new NoQuestionsAvailableException();
        }

        var counter = new AtomicInteger(1);
        var logs = new ArrayList<QuestionLog>();
        for (var q : questions) {
            logs.add(QuestionLog.builder()
                .session(session)
                .questionId(q.getId())
                .questionText(q.getQuestionText())
                .skillName(skillLabel(q.getTopicName()))
                .questionOrder(counter.getAndIncrement())
                .build());
        }
        questionLogRepo.saveAll(logs);

        session.setStatus(SessionStatus.ACTIVE);
        session = sessionRepo.save(session);

        log.info("Created interview session {} for user {} with {} questions",
                 session.getId(), userId, logs.size());
        return session;
    }

    /** Bank question type filter: only the Question Service's own types narrow the pick; "mixed"/blank mean any. */
    private static String bankQuestionType(String questionType) {
        var type = blankToNull(questionType);
        if (type == null) {
            return null;
        }
        var lower = type.strip().toLowerCase();
        return List.of("technical", "behavioral", "coding").contains(lower) ? lower : null;
    }

    /** AI questions from a CV (and optionally a JD analysis); generated first so a failure leaves no session. */
    private InterviewSession createFromResume(String userId, CreateSessionRequest request) {
        var resumeId = request.getResumeId().strip();
        var jdAnalysisId = blankToNull(request.getJdAnalysisId());
        var questions = questionClient.generateQuestions(userId, resumeId, jdAnalysisId,
            request.getQuestionCount(), mapQuestionType(request.getQuestionType()),
            mapDifficulty(blankToNull(request.getDifficultyName()) != null ? request.getDifficultyName() : request.getDifficulty()), mapLanguage(request.getLanguage()));

        return new TransactionTemplate(txManager).execute(status ->
            persistResumeSession(userId, request, resumeId, jdAnalysisId, questions));
    }

    private InterviewSession persistResumeSession(String userId, CreateSessionRequest request, String resumeId,
                                                  String jdAnalysisId, List<GeneratedQuestionDto> questions) {
        var session = sessionRepo.save(InterviewSession.builder()
            .userId(userId)
            .topic(request.getTopic())
            .difficulty(request.getDifficulty())
            .language(mapLanguage(request.getLanguage()))
            .resumeId(resumeId)
            .jdAnalysisId(jdAnalysisId)
            .status(SessionStatus.CREATED)
            .build());

        var counter = new AtomicInteger(1);
        var logs = new ArrayList<QuestionLog>();
        for (var q : questions) {
            var skill = skillLabel(q.skill());
            logs.add(QuestionLog.builder()
                .session(session)
                .questionId(questionKey(q))
                .questionText(q.questionText())
                .skillName(skill != null ? skill : skillLabel(q.topicName()))
                .questionOrder(counter.getAndIncrement())
                .build());
        }
        questionLogRepo.saveAll(logs);

        session.setStatus(SessionStatus.ACTIVE);
        session = sessionRepo.save(session);
        log.info("Created CV interview session {} for user {} (resume {}, jdAnalysis {}) with {} questions",
                 session.getId(), userId, resumeId, jdAnalysisId, logs.size());
        return session;
    }

    /**
     * The room, answers, grading and report key on question_id: an AI question has no bank id, so it gets a unique
     * one. At most 36 characters, because grading and report store it in varchar(36) ("ai-" + 32 hex = 35).
     */
    private static String questionKey(GeneratedQuestionDto q) {
        return q.questionId() != null && !q.questionId().isBlank() ? q.questionId()
            : "ai-" + UUID.randomUUID().toString().replace("-", "");
    }

    private static String skillLabel(String value) {
        var label = blankToNull(value);
        return label != null && label.codePointCount(0, label.length()) <= 255 && label.indexOf(0) < 0
            ? label : null;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    /** question-service knows technical | behavioral | coding; the form's "mixed" means no restriction. */
    static String mapQuestionType(String formValue) {
        var value = blankToNull(formValue);
        if (value == null) return null;
        var lower = value.toLowerCase();
        return lower.equals("technical") || lower.equals("behavioral") || lower.equals("coding") ? lower : null;
    }

    /** The form's Junior/Mid/Senior (or already EASY/MEDIUM/HARD) to the catalogue's difficulty names. */
    static String mapDifficulty(String formValue) {
        var value = blankToNull(formValue);
        if (value == null) return null;
        return switch (value.toLowerCase()) {
            case "junior", "easy" -> "EASY";
            case "mid", "medium" -> "MEDIUM";
            case "senior", "hard" -> "HARD";
            default -> null;
        };
    }

    /** The form's language names to the 2-letter code question-service wants; unknown -> not sent (its default). */
    static String mapLanguage(String formValue) {
        var value = blankToNull(formValue);
        if (value == null) return null;
        var lower = value.toLowerCase();
        if (lower.matches("[a-z]{2}")) return lower;
        return switch (lower) {
            case "english" -> "en";
            case "vietnamese" -> "vi";
            default -> null;
        };
    }

    @Override
    @Transactional(readOnly = true)
    public InterviewSession getSession(Long sessionId, String userId) {
        return sessionRepo.findByIdAndUserId(sessionId, userId)
            .orElseThrow(() -> new SessionNotFoundException(sessionId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterviewSession> listSessions(String userId) {
        return sessionRepo.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InterviewSession> listSessions(String userId, Pageable pageable) {
        return sessionRepo.findByUserId(userId, pageable);
    }

    @Override
    @Transactional
    public void endSession(Long sessionId, String userId) {
        var session = sessionRepo.findByIdAndUserId(sessionId, userId)
            .orElseThrow(() -> new SessionNotFoundException(sessionId));
        if (session.getStatus().isTerminal()) {
            throw new SessionNotActiveException(sessionId);
        }
        session.setStatus(SessionStatus.COMPLETED);
        session.setEndedAt(LocalDateTime.now());
        sessionRepo.save(session);

        int totalQ = questionLogRepo.findBySessionIdOrderByQuestionOrder(sessionId).size();
        int answered = answerRepo.findBySessionIdOrderBySubmittedAt(sessionId).size();
        try {
            sessionEventProducer.publishSessionCompleted(
                SessionCompletedEvent.builder()
                    .sessionId(sessionId)
                    .userId(userId)
                    .topic(session.getTopic())
                    .difficulty(session.getDifficulty())
                    .finalStatus("COMPLETED")
                    .startedAt(session.getStartedAt())
                    .endedAt(session.getEndedAt())
                    .totalQuestions(totalQ)
                    .answeredQuestions(answered)
                    .build()
            );
        } catch (Exception e) {
            log.warn("Failed to publish session-completed event for session {}: {}", sessionId, e.getMessage());
        }
        log.info("Ended session {} for user {}", sessionId, userId);
    }

    @Override
    @Transactional
    public void deleteSession(Long sessionId, String userId) {
        var session = sessionRepo.findByIdAndUserId(sessionId, userId)
            .orElseThrow(() -> new SessionNotFoundException(sessionId));
        sessionRepo.delete(session);
        log.info("Deleted session {} for user {}", sessionId, userId);
    }

    @Override
    @Transactional(readOnly = true)
    public SessionDetailResponse getSessionDetail(Long sessionId, String userId) {
        var session = sessionRepo.findByIdAndUserId(sessionId, userId)
            .orElseThrow(() -> new SessionNotFoundException(sessionId));
        var detail = sessionMapper.toDetailResponse(session);
        var questions = questionLogRepo.findBySessionIdOrderByQuestionOrder(sessionId);
        var answers = answerRepo.findBySessionIdOrderBySubmittedAt(sessionId);
        detail.setQuestions(questions.stream().map(sessionMapper::toQuestionLogDto).toList());
        detail.setAnswers(answers.stream().map(sessionMapper::toAnswerDto).toList());
        return detail;
    }
}
