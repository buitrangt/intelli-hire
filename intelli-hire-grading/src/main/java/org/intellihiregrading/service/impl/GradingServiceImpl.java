package org.intellihiregrading.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.intellihiregrading.dto.*;
import org.intellihiregrading.dto.openrouter.LlmGradingResult;
import org.intellihiregrading.entity.GradingResult;
import org.intellihiregrading.entity.GradingSession;
import org.intellihiregrading.entity.enums.GradingStatus;
import org.intellihiregrading.exception.*;
import org.intellihiregrading.mapper.GradingMapper;
import org.intellihiregrading.repository.GradingResultRepository;
import org.intellihiregrading.repository.GradingSessionRepository;
import org.intellihiregrading.service.GradingService;
import org.intellihiregrading.service.LlmService;
import org.intellihiregrading.kafka.GradingCompletedProducer;
import org.intellihiregrading.utils.PromptBuilder;
import org.intellihiregrading.utils.Rubric;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

@Slf4j
@Service
public class GradingServiceImpl implements GradingService {

    private final GradingSessionRepository sessionRepository;
    private final GradingResultRepository resultRepository;
    private final LlmService llmService;
    private final GradingCompletedProducer gradingCompletedProducer;
    private final GradingMapper gradingMapper;
    private final PromptBuilder promptBuilder;
    private final Executor gradingTaskExecutor;
    private final TransactionTemplate transactionTemplate;
    private final CacheManager cacheManager;

    public GradingServiceImpl(
            GradingSessionRepository sessionRepository,
            GradingResultRepository resultRepository,
            LlmService llmService,
            GradingCompletedProducer gradingCompletedProducer,
            GradingMapper gradingMapper,
            PromptBuilder promptBuilder,
            @Qualifier("gradingTaskExecutor") Executor gradingTaskExecutor,
            TransactionTemplate transactionTemplate,
            CacheManager cacheManager) {
        this.sessionRepository = sessionRepository;
        this.resultRepository = resultRepository;
        this.llmService = llmService;
        this.gradingCompletedProducer = gradingCompletedProducer;
        this.gradingMapper = gradingMapper;
        this.promptBuilder = promptBuilder;
        this.gradingTaskExecutor = gradingTaskExecutor;
        this.transactionTemplate = transactionTemplate;
        this.cacheManager = cacheManager;
    }

    @Override
    public GradingResponse grade(GradeRequest request) {
        log.info("Starting grading for sessionId: {}", request.getSessionId());

        // The feedback is written in the interview's language.
        request.getAnswers().forEach(a -> {
            if (a.getLanguage() == null) a.setLanguage(request.getLanguage());
        });

        // Answers were already graded one by one during the interview: only finish what is left.
        Optional<GradingSession> incremental = sessionRepository
                .findBySessionIdAndStatus(request.getSessionId(), GradingStatus.PROCESSING)
                .filter(GradingSession::isIncremental);
        if (incremental.isPresent()) {
            return completeIncremental(incremental.get(), request);
        }

        // 1+2. Check duplicate + save session PROCESSING (single transaction to avoid race condition)
        GradingSession session = transactionTemplate.execute(status -> {
            handleDuplicateSession(request.getSessionId());
            GradingSession s = gradingMapper.toEntity(request);
            return sessionRepository.save(s);
        });

        List<GradingResult> results;
        try {
            // 3. Parallel LLM grading (NO transaction — avoid holding DB connections)
            results = gradeInParallel(request.getAnswers(), request.getTopic(), session.getId());

            // 4. Save results + update session (in transaction)
            boolean allFailed = allAttemptsFailed(results);
            transactionTemplate.executeWithoutResult(status -> {
                resultRepository.saveAll(results);
                session.setGradedCount(results.size());
                session.setStatus(allFailed ? GradingStatus.FAILED : GradingStatus.COMPLETED);
                sessionRepository.save(session);
            });
            evictSessionCache(session);
        } catch (RuntimeException e) {
            // Without this the PROCESSING row stays forever and every retry fails as a duplicate.
            markFailed(session, e);
            throw e;
        }

        // 5. Publish grading_completed event to Kafka (Report Service consumes)
        gradingCompletedProducer.publish(session, results);

        // 6. Return response
        log.info("Grading completed for sessionId: {}, gradedCount: {}",
                request.getSessionId(), results.size());
        return gradingMapper.toGradingResponse(session, results);
    }

    @Override
    public GradingResultResponse gradeAnswer(GradeAnswerRequest request) {
        GradingSession session = findOrCreateIncrementalSession(request);
        if (!session.getUserId().equals(request.getUserId())) {
            throw new NotFoundException(ErrorCode.GRD_001);
        }
        if (!session.isIncremental() || session.getStatus() != GradingStatus.PROCESSING) {
            throw new DuplicateException(ErrorCode.GRD_002); // already finished (or graded in one batch)
        }

        Optional<GradingResult> already = resultRepository
                .findFirstByGradingSessionIdAndQuestionId(session.getId(), request.getQuestionId());
        if (already.isPresent()) {
            return gradingMapper.toResultResponse(already.get());
        }

        AnswerRequest answer = AnswerRequest.builder()
                .questionId(request.getQuestionId())
                .questionText(request.getQuestionText())
                .answerText(request.getAnswerText())
                .skillName(request.getSkillName())
                .maxScore(request.getMaxScore())
                .language(request.getLanguage())
                .build();
        GradingResult result = gradeOneQuestion(answer, request.getTopic(), session.getId());
        if (isUngraded(result)) {
            // Nothing is stored: the end-of-session grading will take this answer again.
            throw new LlmUnavailableException();
        }
        return gradingMapper.toResultResponse(resultRepository.save(result));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "grading", key = "#id", unless = "#result.status == 'PROCESSING'")
    public GradingResponse getById(String id) {
        GradingSession session = sessionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.GRD_001));
        List<GradingResult> results = resultRepository.findByGradingSessionId(id);
        return gradingMapper.toGradingResponse(session, results);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "grading_session", key = "#sessionId", unless = "#result.status == 'PROCESSING'")
    public GradingResponse getBySessionId(String sessionId) {
        GradingSession session = sessionRepository.findBySessionId(sessionId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.GRD_001));
        List<GradingResult> results = resultRepository.findByGradingSessionId(session.getId());
        return gradingMapper.toGradingResponse(session, results);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<GradingSummaryResponse> getHistoryByUserId(String userId, String status, Pageable pageable) {
        Page<GradingSession> page;
        if (status != null && !status.isBlank()) {
            GradingStatus gradingStatus;
            try {
                gradingStatus = GradingStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException(ErrorCode.GRD_004);
            }
            page = sessionRepository.findByUserIdAndStatus(userId, gradingStatus, pageable);
        } else {
            page = sessionRepository.findByUserId(userId, pageable);
        }
        return PageResponse.from(page.map(gradingMapper::toSummaryResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<GradingSummaryResponse> getAllGradings(Pageable pageable) {
        Page<GradingSession> page = sessionRepository.findAll(pageable);
        return PageResponse.from(page.map(gradingMapper::toSummaryResponse));
    }

    // --- Private helpers ---

    private GradingSession findOrCreateIncrementalSession(GradeAnswerRequest request) {
        return sessionRepository.findBySessionId(request.getSessionId()).orElseGet(() -> {
            try {
                return transactionTemplate.execute(status -> sessionRepository.saveAndFlush(GradingSession.builder()
                        .sessionId(request.getSessionId())
                        .userId(request.getUserId())
                        .topic(request.getTopic())
                        .totalQuestions(request.getTotalQuestions())
                        .incremental(true)
                        .build()));
            } catch (DataIntegrityViolationException race) {
                // Two first answers at once: the other one created it.
                return sessionRepository.findBySessionId(request.getSessionId()).orElseThrow(() -> race);
            }
        });
    }

    /** Ends a session whose answers were graded along the way: grades what is still missing, then publishes. */
    private GradingResponse completeIncremental(GradingSession session, GradeRequest request) {
        List<GradingResult> graded = resultRepository.findByGradingSessionId(session.getId());
        Set<String> gradedIds = graded.stream().map(GradingResult::getQuestionId).collect(Collectors.toSet());
        List<AnswerRequest> missing = request.getAnswers().stream()
                .filter(a -> !gradedIds.contains(a.getQuestionId()))
                .collect(Collectors.toList());
        log.info("Completing incremental grading for sessionId {}: {} already graded, {} to grade",
                request.getSessionId(), graded.size(), missing.size());

        List<GradingResult> results;
        try {
            List<GradingResult> added = missing.isEmpty()
                    ? List.of() : gradeInParallel(missing, request.getTopic(), session.getId());
            results = new ArrayList<>(graded);
            results.addAll(added);

            boolean allFailed = allAttemptsFailed(results);
            List<GradingResult> all = results;
            transactionTemplate.executeWithoutResult(status -> {
                Map<String, String> skillsByQuestion = request.getAnswers().stream()
                        .filter(answer -> answer.getSkillName() != null && !answer.getSkillName().isBlank())
                        .collect(Collectors.toMap(AnswerRequest::getQuestionId, AnswerRequest::getSkillName,
                                (first, second) -> first));
                List<GradingResult> toSave = new ArrayList<>(added);
                for (GradingResult result : graded) {
                    String skillName = skillsByQuestion.get(result.getQuestionId());
                    if (skillName != null && (result.getSkillName() == null || result.getSkillName().isBlank())) {
                        result.setSkillName(skillName);
                        toSave.add(result);
                    }
                }
                resultRepository.saveAll(toSave);
                session.setTotalQuestions(request.getAnswers().size());
                session.setGradedCount(all.size());
                session.setStatus(allFailed ? GradingStatus.FAILED : GradingStatus.COMPLETED);
                sessionRepository.save(session);
            });
            evictSessionCache(session);
        } catch (RuntimeException e) {
            markFailed(session, e);
            throw e;
        }

        gradingCompletedProducer.publish(session, results);
        log.info("Grading completed for sessionId: {}, gradedCount: {}", request.getSessionId(), results.size());
        return gradingMapper.toGradingResponse(session, results);
    }

    /** The LLM call failed or answered with something that is not a grade. */
    private boolean isUngraded(GradingResult result) {
        String feedback = result.getFeedback();
        return feedback != null && (feedback.startsWith("Unable to grade") || feedback.startsWith("Parse error"));
    }

    /** True when the LLM failed on every question the candidate answered; skipped questions do not count. */
    private boolean allAttemptsFailed(List<GradingResult> results) {
        List<GradingResult> attempted = results.stream()
                .filter(r -> r.getAnswerText() == null || !r.getAnswerText().isBlank())
                .toList();
        return !attempted.isEmpty() && attempted.stream().allMatch(this::isUngraded);
    }

    private void markFailed(GradingSession session, RuntimeException cause) {
        log.error("Grading failed for sessionId {}: {}", session.getSessionId(), cause.getMessage(), cause);
        try {
            transactionTemplate.executeWithoutResult(status -> {
                session.setStatus(GradingStatus.FAILED);
                sessionRepository.save(session);
            });
        } catch (RuntimeException markError) {
            log.error("Could not mark grading session {} FAILED: {}", session.getSessionId(), markError.getMessage());
        }
        evictSessionCache(session);
    }

    /** A status change must drop the cached copy, or readers keep seeing the old status until the TTL ends. */
    private void evictSessionCache(GradingSession session) {
        evictCache("grading", session.getId());
        evictCache("grading_session", session.getSessionId());
    }

    private void handleDuplicateSession(String sessionId) {
        sessionRepository.findBySessionIdAndStatus(sessionId, GradingStatus.FAILED)
                .ifPresent(failedSession -> {
                    log.info("Re-grading FAILED session: {}", sessionId);
                    evictCache("grading", failedSession.getId());
                    evictCache("grading_session", sessionId);
                    resultRepository.deleteByGradingSessionId(failedSession.getId());
                    sessionRepository.delete(failedSession);
                });

        if (sessionRepository.existsBySessionIdAndStatusNot(sessionId, GradingStatus.FAILED)) {
            throw new DuplicateException(ErrorCode.GRD_002);
        }
    }

    private List<GradingResult> gradeInParallel(List<AnswerRequest> answers, String topic, String sessionId) {
        List<CompletableFuture<GradingResult>> futures = answers.stream()
                .map(answer -> CompletableFuture.supplyAsync(
                                () -> gradeOneQuestion(answer, topic, sessionId), gradingTaskExecutor)
                        .handle((result, ex) -> {
                            if (ex != null) {
                                log.error("Failed to grade question {}: {}", answer.getQuestionId(), ex.getMessage());
                                return buildFailedResult(answer, sessionId, ex.getMessage());
                            }
                            return result;
                        }))
                .collect(Collectors.toList());

        return futures.stream()
                .map(CompletableFuture::join)
                .collect(Collectors.toList());
    }

    private GradingResult gradeOneQuestion(AnswerRequest answer, String topic, String sessionId) {
        if (answer.getAnswerText() == null || answer.getAnswerText().isBlank()) {
            return buildSkippedResult(answer, sessionId);
        }
        long start = System.currentTimeMillis();
        String prompt = promptBuilder.build(answer, topic);
        LlmGradingResult llmResult = llmService.grade(prompt);
        long latencyMs = System.currentTimeMillis() - start;

        // The rubric decides the score: the model only rates the criteria. Without a complete rating (an old or
        // malformed reply) fall back to the score the model gave.
        Double rubricScore = llmResult.getEvaluation() == null ? null
                : Rubric.score(llmResult.getEvaluation().getCriteria(), answer.getMaxScore());
        double rawScore = rubricScore != null ? rubricScore
                : (llmResult.getScore() != null ? llmResult.getScore() : 0.0);
        double clampedScore = Math.max(0, Math.min(rawScore, answer.getMaxScore()));

        // The screen labels around the evaluation follow the language it is written in.
        if (llmResult.getEvaluation() != null) {
            llmResult.getEvaluation().setLanguage(answer.isEnglish() ? "en" : "vi");
        }

        return GradingResult.builder()
                .gradingSessionId(sessionId)
                .questionId(answer.getQuestionId())
                .questionText(answer.getQuestionText())
                .answerText(answer.getAnswerText())
                .skillName(answer.getSkillName())
                .score(clampedScore)
                .maxScore(answer.getMaxScore())
                .feedback(llmResult.getFeedback())
                .sampleAnswer(llmResult.getSampleAnswer())
                .evaluation(AnswerEvaluation.toJson(llmResult.getEvaluation()))
                .promptUsed(prompt)
                .modelUsed(llmResult.getModel())
                .latencyMs(latencyMs)
                .build();
    }

    private GradingResult buildSkippedResult(AnswerRequest answer, String sessionId) {
        return GradingResult.builder()
                .gradingSessionId(sessionId)
                .questionId(answer.getQuestionId())
                .questionText(answer.getQuestionText())
                .answerText("")
                .skillName(answer.getSkillName())
                .score(0.0)
                .maxScore(answer.getMaxScore())
                .feedback(answer.isEnglish() ? "You did not answer this question." : "Bạn chưa trả lời câu này.")
                .modelUsed("N/A")
                .latencyMs(0L)
                .build();
    }

    private GradingResult buildFailedResult(AnswerRequest answer, String sessionId, String errorMsg) {
        return GradingResult.builder()
                .gradingSessionId(sessionId)
                .questionId(answer.getQuestionId())
                .questionText(answer.getQuestionText())
                .answerText(answer.getAnswerText())
                .skillName(answer.getSkillName())
                .score(0.0)
                .maxScore(answer.getMaxScore())
                .feedback("Unable to grade: " + errorMsg)
                .modelUsed("N/A")
                .latencyMs(0L)
                .build();
    }

    private void evictCache(String cacheName, String key) {
        try {
            var cache = cacheManager.getCache(cacheName);
            if (cache != null) cache.evict(key);
        } catch (Exception e) {
            log.warn("Failed to evict cache {}:{} — {}", cacheName, key, e.getMessage());
        }
    }
}
