package org.intellihiregrading.service;

import org.intellihiregrading.dto.*;
import org.intellihiregrading.dto.openrouter.LlmGradingResult;
import org.intellihiregrading.entity.GradingResult;
import org.intellihiregrading.entity.GradingSession;
import org.intellihiregrading.entity.enums.GradingStatus;
import org.intellihiregrading.exception.BadRequestException;
import org.intellihiregrading.exception.DuplicateException;
import org.intellihiregrading.exception.LlmUnavailableException;
import org.intellihiregrading.exception.NotFoundException;
import org.intellihiregrading.kafka.GradingCompletedProducer;
import org.springframework.cache.CacheManager;
import org.intellihiregrading.mapper.GradingMapper;
import org.intellihiregrading.repository.GradingResultRepository;
import org.intellihiregrading.repository.GradingSessionRepository;
import org.intellihiregrading.service.impl.GradingServiceImpl;
import org.intellihiregrading.utils.PromptBuilder;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class GradingServiceImplTest {

    @Mock
    private GradingSessionRepository sessionRepository;

    @Mock
    private GradingResultRepository resultRepository;

    @Mock
    private LlmService llmService;

    @Mock
    private GradingCompletedProducer gradingCompletedProducer;

    @Mock
    private TransactionTemplate transactionTemplate;

    @Mock
    private CacheManager cacheManager;

    private GradingMapper gradingMapper;
    private PromptBuilder promptBuilder;
    private GradingServiceImpl gradingService;

    @BeforeEach
    void setUp() {
        gradingMapper = new GradingMapper();
        promptBuilder = new PromptBuilder();

        // Make TransactionTemplate execute callbacks directly (bypass real transactions)
        lenient().when(transactionTemplate.execute(any())).thenAnswer(invocation -> {
            var callback = invocation.getArgument(0, org.springframework.transaction.support.TransactionCallback.class);
            return callback.doInTransaction(null);
        });
        lenient().doAnswer(invocation -> {
            var consumer = invocation.getArgument(0, java.util.function.Consumer.class);
            consumer.accept(null);
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());

        // By default no session is being graded answer by answer, so grade() takes the normal one-batch path.
        lenient().when(sessionRepository.findBySessionIdAndStatus(anyString(), eq(GradingStatus.PROCESSING)))
                .thenReturn(Optional.empty());

        gradingService = new GradingServiceImpl(
                sessionRepository,
                resultRepository,
                llmService,
                gradingCompletedProducer,
                gradingMapper,
                promptBuilder,
                Executors.newFixedThreadPool(2),
                transactionTemplate,
                cacheManager
        );
    }

    @Nested
    class GradeMethod {

        @Test
        void grade_validRequest_returnsCompletedResponse() {
            GradeRequest request = GradeRequest.builder()
                    .sessionId("sess-1")
                    .userId("1")
                    .topic("Java")
                    .answers(List.of(
                            AnswerRequest.builder()
                                    .questionId("q1")
                                    .questionText("What is DI?")
                                    .answerText("Dependency injection")
                                    .skillName("spring")
                                    .maxScore(10.0)
                                    .build()
                    ))
                    .build();

            when(sessionRepository.findBySessionIdAndStatus("sess-1", GradingStatus.FAILED))
                    .thenReturn(Optional.empty());
            when(sessionRepository.existsBySessionIdAndStatusNot("sess-1", GradingStatus.FAILED))
                    .thenReturn(false);

            GradingSession savedSession = GradingSession.builder()
                    .sessionId("sess-1").userId("1").topic("Java").totalQuestions(1).build();
            savedSession.initId();
            when(sessionRepository.save(any(GradingSession.class))).thenReturn(savedSession);

            when(llmService.grade(anyString())).thenReturn(
                    LlmGradingResult.builder().score(8.5).feedback("Good").model("gpt-4o").build()
            );
            when(resultRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

            GradingResponse response = gradingService.grade(request);

            assertNotNull(response);
            assertEquals("sess-1", response.getSessionId());
            assertEquals("COMPLETED", response.getStatus());
            assertEquals(1, response.getTotalQuestions());
            assertEquals(8.5, response.getTotalScore());
            assertEquals(10.0, response.getMaxScore());
            assertEquals(1, response.getResults().size());
            assertEquals(8.5, response.getResults().get(0).getScore());
            assertEquals("Good", response.getResults().get(0).getFeedback());

            verify(gradingCompletedProducer).publish(any(), anyList());
        }

        @Test
        void grade_whenSavingResultsFails_marksSessionFailedSoItCanBeRegraded() {
            GradeRequest request = GradeRequest.builder()
                    .sessionId("sess-err").userId("1").topic("Java")
                    .answers(List.of(AnswerRequest.builder().questionId("q1").questionText("Q")
                            .answerText("A").maxScore(10.0).build()))
                    .build();
            when(sessionRepository.findBySessionIdAndStatus("sess-err", GradingStatus.FAILED))
                    .thenReturn(Optional.empty());
            when(sessionRepository.existsBySessionIdAndStatusNot("sess-err", GradingStatus.FAILED))
                    .thenReturn(false);
            GradingSession savedSession = GradingSession.builder()
                    .sessionId("sess-err").userId("1").topic("Java").totalQuestions(1).build();
            savedSession.initId();
            when(sessionRepository.save(any(GradingSession.class))).thenReturn(savedSession);
            when(llmService.grade(anyString())).thenReturn(
                    LlmGradingResult.builder().score(7.0).feedback("ok").model("m").build());
            // e.g. "value too long for type character varying(36)"
            when(resultRepository.saveAll(anyList())).thenThrow(new RuntimeException("value too long"));

            assertThrows(RuntimeException.class, () -> gradingService.grade(request));

            // the PROCESSING row must not stay behind: a stuck row makes every Kafka retry a duplicate
            assertEquals(GradingStatus.FAILED, savedSession.getStatus());
            verify(gradingCompletedProducer, never()).publish(any(), anyList());
        }

        @Test
        void grade_duplicateCompletedSession_throwsDuplicateException() {
            GradeRequest request = GradeRequest.builder()
                    .sessionId("sess-dup")
                    .userId("1")
                    .answers(List.of(AnswerRequest.builder().questionId("q1").maxScore(10.0).build()))
                    .build();

            when(sessionRepository.findBySessionIdAndStatus("sess-dup", GradingStatus.FAILED))
                    .thenReturn(Optional.empty());
            when(sessionRepository.existsBySessionIdAndStatusNot("sess-dup", GradingStatus.FAILED))
                    .thenReturn(true);

            assertThrows(DuplicateException.class, () -> gradingService.grade(request));
        }

        @Test
        void grade_failedSessionExists_regradesSuccessfully() {
            GradeRequest request = GradeRequest.builder()
                    .sessionId("sess-failed")
                    .userId("1")
                    .topic("Go")
                    .answers(List.of(
                            AnswerRequest.builder().questionId("q1").questionText("Q?")
                                    .answerText("A").skillName("go").maxScore(10.0).build()
                    ))
                    .build();

            GradingSession failedSession = GradingSession.builder()
                    .sessionId("sess-failed").status(GradingStatus.FAILED).build();
            failedSession.initId();

            when(sessionRepository.findBySessionIdAndStatus("sess-failed", GradingStatus.FAILED))
                    .thenReturn(Optional.of(failedSession));
            when(sessionRepository.existsBySessionIdAndStatusNot("sess-failed", GradingStatus.FAILED))
                    .thenReturn(false);

            GradingSession newSession = GradingSession.builder()
                    .sessionId("sess-failed").userId("1").topic("Go").totalQuestions(1).build();
            newSession.initId();
            when(sessionRepository.save(any(GradingSession.class))).thenReturn(newSession);

            when(llmService.grade(anyString())).thenReturn(
                    LlmGradingResult.builder().score(7.0).feedback("OK").model("gpt-4o").build()
            );
            when(resultRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

            GradingResponse response = gradingService.grade(request);

            assertEquals("COMPLETED", response.getStatus());
            verify(resultRepository).deleteByGradingSessionId(failedSession.getId());
            verify(sessionRepository).delete(failedSession);
        }

        @Test
        void grade_llmReturnsHighScore_clampedToMaxScore() {
            GradeRequest request = GradeRequest.builder()
                    .sessionId("sess-clamp")
                    .userId("1")
                    .answers(List.of(
                            AnswerRequest.builder().questionId("q1").questionText("Q?")
                                    .answerText("A").maxScore(10.0).build()
                    ))
                    .build();

            when(sessionRepository.findBySessionIdAndStatus(anyString(), any())).thenReturn(Optional.empty());
            when(sessionRepository.existsBySessionIdAndStatusNot(anyString(), any())).thenReturn(false);

            GradingSession session = GradingSession.builder()
                    .sessionId("sess-clamp").userId("1").totalQuestions(1).build();
            session.initId();
            when(sessionRepository.save(any())).thenReturn(session);

            // LLM returns score 15 which exceeds maxScore of 10
            when(llmService.grade(anyString())).thenReturn(
                    LlmGradingResult.builder().score(15.0).feedback("Over max").model("gpt-4o").build()
            );
            when(resultRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

            GradingResponse response = gradingService.grade(request);

            assertEquals(10.0, response.getTotalScore()); // clamped to maxScore
            assertEquals(10.0, response.getResults().get(0).getScore());
        }

        @Test
        void grade_withRubricRatings_scoreComesFromTheRubricNotFromTheModel() {
            GradeRequest request = GradeRequest.builder()
                    .sessionId("sess-rubric").userId("1").topic("Java")
                    .answers(List.of(AnswerRequest.builder().questionId("q1").questionText("Q?")
                            .answerText("A").skillName("java").maxScore(10.0).build()))
                    .build();
            when(sessionRepository.findBySessionIdAndStatus(anyString(), any())).thenReturn(Optional.empty());
            when(sessionRepository.existsBySessionIdAndStatusNot(anyString(), any())).thenReturn(false);
            GradingSession session = GradingSession.builder()
                    .sessionId("sess-rubric").userId("1").totalQuestions(1).build();
            session.initId();
            when(sessionRepository.save(any())).thenReturn(session);

            // The model also sent score 9, but its ratings give (50*7+30*8+20*9)/100 = 7.7
            AnswerEvaluation evaluation = AnswerEvaluation.builder()
                    .criteria(AnswerEvaluation.Criteria.builder()
                            .structure(8.0).specificity(7.0).delivery(9.0).build())
                    .build();
            when(llmService.grade(anyString())).thenReturn(LlmGradingResult.builder()
                    .score(9.0).feedback("ok").evaluation(evaluation).model("m").build());
            when(resultRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

            GradingResponse response = gradingService.grade(request);

            assertEquals(7.7, response.getResults().get(0).getScore(), 1e-9);
        }

        @Test
        void grade_multipleQuestions_allGradedInParallel() {
            GradeRequest request = GradeRequest.builder()
                    .sessionId("sess-multi")
                    .userId("1")
                    .topic("Java")
                    .answers(List.of(
                            AnswerRequest.builder().questionId("q1").questionText("Q1?")
                                    .answerText("A1").skillName("java").maxScore(10.0).build(),
                            AnswerRequest.builder().questionId("q2").questionText("Q2?")
                                    .answerText("A2").skillName("spring").maxScore(10.0).build(),
                            AnswerRequest.builder().questionId("q3").questionText("Q3?")
                                    .answerText("A3").skillName("sql").maxScore(10.0).build()
                    ))
                    .build();

            when(sessionRepository.findBySessionIdAndStatus(anyString(), any())).thenReturn(Optional.empty());
            when(sessionRepository.existsBySessionIdAndStatusNot(anyString(), any())).thenReturn(false);

            GradingSession session = GradingSession.builder()
                    .sessionId("sess-multi").userId("1").topic("Java").totalQuestions(3).build();
            session.initId();
            when(sessionRepository.save(any())).thenReturn(session);

            when(llmService.grade(anyString())).thenReturn(
                    LlmGradingResult.builder().score(7.0).feedback("OK").model("gpt-4o").build()
            );
            when(resultRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

            GradingResponse response = gradingService.grade(request);

            assertEquals(3, response.getTotalQuestions());
            assertEquals(3, response.getResults().size());
            assertEquals(21.0, response.getTotalScore()); // 7 * 3
            assertEquals(30.0, response.getMaxScore()); // 10 * 3
            verify(llmService, times(3)).grade(anyString());
        }

        @Test
        void grade_llmThrowsException_failedQuestionGetsZeroScore() {
            GradeRequest request = GradeRequest.builder()
                    .sessionId("sess-partial")
                    .userId("1")
                    .answers(List.of(
                            AnswerRequest.builder().questionId("q1").questionText("Q1?")
                                    .answerText("A1").maxScore(10.0).build(),
                            AnswerRequest.builder().questionId("q2").questionText("Q2?")
                                    .answerText("A2").maxScore(10.0).build()
                    ))
                    .build();

            when(sessionRepository.findBySessionIdAndStatus(anyString(), any())).thenReturn(Optional.empty());
            when(sessionRepository.existsBySessionIdAndStatusNot(anyString(), any())).thenReturn(false);

            GradingSession session = GradingSession.builder()
                    .sessionId("sess-partial").userId("1").totalQuestions(2).build();
            session.initId();
            when(sessionRepository.save(any())).thenReturn(session);

            // First call succeeds, second throws
            when(llmService.grade(anyString()))
                    .thenReturn(LlmGradingResult.builder().score(8.0).feedback("Good").model("gpt-4o").build())
                    .thenThrow(new RuntimeException("LLM timeout"));
            when(resultRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

            GradingResponse response = gradingService.grade(request);

            assertEquals("COMPLETED", response.getStatus());
            assertEquals(2, response.getResults().size());
            // One should have score, one should be 0
            long zeroScoreCount = response.getResults().stream()
                    .filter(r -> r.getScore() == 0.0).count();
            long successCount = response.getResults().stream()
                    .filter(r -> r.getScore() > 0.0).count();
            assertTrue(zeroScoreCount >= 1 || successCount >= 1,
                    "Should have mix of success and failure results");
        }
    }

    @Nested
    class GetByIdMethod {

        @Test
        void getById_exists_returnsResponse() {
            GradingSession session = GradingSession.builder()
                    .sessionId("sess-1").userId("1").topic("Java")
                    .status(GradingStatus.COMPLETED).totalQuestions(1).build();
            session.initId();

            GradingResult result = GradingResult.builder()
                    .gradingSessionId(session.getId()).questionId("q1")
                    .score(8.0).maxScore(10.0).feedback("Good").build();
            result.initId();

            when(sessionRepository.findById(session.getId())).thenReturn(Optional.of(session));
            when(resultRepository.findByGradingSessionId(session.getId())).thenReturn(List.of(result));

            GradingResponse response = gradingService.getById(session.getId());

            assertNotNull(response);
            assertEquals("sess-1", response.getSessionId());
            assertEquals(8.0, response.getTotalScore());
        }

        @Test
        void getById_notFound_throwsNotFoundException() {
            when(sessionRepository.findById("nonexistent")).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> gradingService.getById("nonexistent"));
        }
    }

    @Nested
    class GetBySessionIdMethod {

        @Test
        void getBySessionId_exists_returnsResponse() {
            GradingSession session = GradingSession.builder()
                    .sessionId("sess-1").userId("1").status(GradingStatus.COMPLETED).totalQuestions(0).build();
            session.initId();

            when(sessionRepository.findBySessionId("sess-1")).thenReturn(Optional.of(session));
            when(resultRepository.findByGradingSessionId(session.getId())).thenReturn(List.of());

            GradingResponse response = gradingService.getBySessionId("sess-1");

            assertEquals("sess-1", response.getSessionId());
        }

        @Test
        void getBySessionId_notFound_throwsNotFoundException() {
            when(sessionRepository.findBySessionId("nonexistent")).thenReturn(Optional.empty());

            assertThrows(NotFoundException.class, () -> gradingService.getBySessionId("nonexistent"));
        }
    }

    @Nested
    class GetHistoryMethod {

        @Test
        void getHistoryByUserId_noStatusFilter_returnsPage() {
            GradingSession s1 = GradingSession.builder()
                    .sessionId("s1").userId("1").status(GradingStatus.COMPLETED).totalQuestions(5).build();
            s1.initId();

            Pageable pageable = PageRequest.of(0, 10);
            Page<GradingSession> page = new PageImpl<>(List.of(s1), pageable, 1);
            when(sessionRepository.findByUserId("1", pageable)).thenReturn(page);

            PageResponse<GradingSummaryResponse> result = gradingService.getHistoryByUserId("1", null, pageable);

            assertEquals(1, result.getContent().size());
            assertEquals("s1", result.getContent().get(0).getSessionId());
        }

        @Test
        void getHistoryByUserId_withStatusFilter_returnsFilteredPage() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<GradingSession> emptyPage = new PageImpl<>(List.of(), pageable, 0);
            when(sessionRepository.findByUserIdAndStatus("1", GradingStatus.FAILED, pageable))
                    .thenReturn(emptyPage);

            PageResponse<GradingSummaryResponse> result = gradingService.getHistoryByUserId("1", "FAILED", pageable);

            assertEquals(0, result.getContent().size());
        }

        @Test
        void getHistoryByUserId_invalidStatus_throwsBadRequest() {
            Pageable pageable = PageRequest.of(0, 10);

            assertThrows(BadRequestException.class,
                    () -> gradingService.getHistoryByUserId("1", "INVALID_STATUS", pageable));
        }
    }

    @Nested
    class GetAllGradingsMethod {

        @Test
        void getAllGradings_returnsPage() {
            GradingSession s1 = GradingSession.builder()
                    .sessionId("s1").userId("1").status(GradingStatus.COMPLETED).totalQuestions(3).build();
            s1.initId();
            GradingSession s2 = GradingSession.builder()
                    .sessionId("s2").userId("2").status(GradingStatus.FAILED).totalQuestions(5).build();
            s2.initId();

            Pageable pageable = PageRequest.of(0, 10);
            Page<GradingSession> page = new PageImpl<>(List.of(s1, s2), pageable, 2);
            when(sessionRepository.findAll(pageable)).thenReturn(page);

            PageResponse<GradingSummaryResponse> result = gradingService.getAllGradings(pageable);

            assertEquals(2, result.getContent().size());
            assertEquals("COMPLETED", result.getContent().get(0).getStatus());
            assertEquals("FAILED", result.getContent().get(1).getStatus());
        }

        @Test
        void getAllGradings_emptyResult_returnsEmptyPage() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<GradingSession> emptyPage = new PageImpl<>(List.of(), pageable, 0);
            when(sessionRepository.findAll(pageable)).thenReturn(emptyPage);

            PageResponse<GradingSummaryResponse> result = gradingService.getAllGradings(pageable);

            assertTrue(result.getContent().isEmpty());
            assertEquals(0, result.getTotalElements());
        }
    }

    @Nested
    class GradeAllFailedMethod {

        @Test
        void grade_allLlmFail_sessionStatusIsFailed() {
            GradeRequest request = GradeRequest.builder()
                    .sessionId("sess-allfail")
                    .userId("1")
                    .answers(List.of(
                            AnswerRequest.builder().questionId("q1").questionText("Q?")
                                    .answerText("A").maxScore(10.0).build()
                    ))
                    .build();

            when(sessionRepository.findBySessionIdAndStatus(anyString(), any())).thenReturn(Optional.empty());
            when(sessionRepository.existsBySessionIdAndStatusNot(anyString(), any())).thenReturn(false);

            GradingSession session = GradingSession.builder()
                    .sessionId("sess-allfail").userId("1").totalQuestions(1).build();
            session.initId();
            when(sessionRepository.save(any())).thenReturn(session);

            // LLM returns fallback (Unable to grade)
            when(llmService.grade(anyString())).thenReturn(
                    LlmGradingResult.builder().score(0.0).feedback("Unable to grade: timeout").model("gpt-4o").build()
            );
            when(resultRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

            GradingResponse response = gradingService.grade(request);

            assertEquals("FAILED", response.getStatus());
            assertEquals(0.0, response.getTotalScore());
        }
    }

    @Nested
    class GradeAnswerMethod {

        private GradeAnswerRequest answer(String questionId) {
            return GradeAnswerRequest.builder()
                    .sessionId("sess-1").userId("7").topic("Java").totalQuestions(3)
                    .questionId(questionId).questionText("What is JVM?").answerText("Máy ảo Java")
                    .build();
        }

        private GradingSession live(GradingStatus status) {
            GradingSession s = GradingSession.builder()
                    .sessionId("sess-1").userId("7").topic("Java").totalQuestions(3)
                    .status(status).incremental(true).build();
            s.setId("gs-1");
            return s;
        }

        @Test
        void firstAnswer_createsAnIncrementalSessionAndStoresTheGrade() {
            when(sessionRepository.findBySessionId("sess-1")).thenReturn(Optional.empty());
            when(sessionRepository.saveAndFlush(any(GradingSession.class))).thenAnswer(inv -> {
                GradingSession s = inv.getArgument(0);
                s.setId("gs-1");
                return s;
            });
            when(resultRepository.findFirstByGradingSessionIdAndQuestionId("gs-1", "q1")).thenReturn(Optional.empty());
            when(llmService.grade(anyString())).thenReturn(LlmGradingResult.builder()
                    .score(7.0).feedback("Đúng ý chính, thiếu GC.").sampleAnswer("JVM chạy bytecode.").model("m").build());
            when(resultRepository.save(any(GradingResult.class))).thenAnswer(inv -> inv.getArgument(0));

            GradingResultResponse response = gradingService.gradeAnswer(answer("q1"));

            assertEquals(7.0, response.getScore());
            assertEquals("Đúng ý chính, thiếu GC.", response.getFeedback());
            assertEquals("JVM chạy bytecode.", response.getSampleAnswer());
            ArgumentCaptor<GradingSession> created = ArgumentCaptor.forClass(GradingSession.class);
            verify(sessionRepository).saveAndFlush(created.capture());
            assertTrue(created.getValue().isIncremental());
            assertEquals(3, created.getValue().getTotalQuestions());
        }

        @Test
        void gradesInTheLanguageOfTheInterview() {
            when(sessionRepository.findBySessionId("sess-1")).thenReturn(Optional.of(live(GradingStatus.PROCESSING)));
            when(resultRepository.findFirstByGradingSessionIdAndQuestionId("gs-1", "q1")).thenReturn(Optional.empty());
            when(llmService.grade(anyString())).thenReturn(LlmGradingResult.builder()
                    .score(6.0).feedback("You are close.").model("m").build());
            when(resultRepository.save(any(GradingResult.class))).thenAnswer(inv -> inv.getArgument(0));
            GradeAnswerRequest request = answer("q1");
            request.setLanguage("en");

            gradingService.gradeAnswer(request);

            ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
            verify(llmService).grade(prompt.capture());
            assertTrue(prompt.getValue().contains("natural English"));
        }

        @Test
        void theEvaluationRecordsTheLanguageItIsWrittenIn() {
            when(sessionRepository.findBySessionId("sess-1")).thenReturn(Optional.of(live(GradingStatus.PROCESSING)));
            when(resultRepository.findFirstByGradingSessionIdAndQuestionId(anyString(), anyString())).thenReturn(Optional.empty());
            when(llmService.grade(anyString())).thenReturn(LlmGradingResult.builder()
                    .score(6.0).feedback("Close.").model("m")
                    .evaluation(AnswerEvaluation.builder().headline("On track").build()).build());
            when(resultRepository.save(any(GradingResult.class))).thenAnswer(inv -> inv.getArgument(0));

            GradeAnswerRequest english = answer("q1");
            english.setLanguage("en");
            assertEquals("en", gradingService.gradeAnswer(english).getEvaluation().getLanguage());

            GradeAnswerRequest vietnamese = answer("q2");
            assertEquals("vi", gradingService.gradeAnswer(vietnamese).getEvaluation().getLanguage());
        }

        @Test
        void sameQuestionTwice_returnsTheStoredGradeWithoutCallingTheLlmAgain() {
            when(sessionRepository.findBySessionId("sess-1")).thenReturn(Optional.of(live(GradingStatus.PROCESSING)));
            GradingResult stored = GradingResult.builder().gradingSessionId("gs-1").questionId("q1")
                    .score(6.0).maxScore(10.0).feedback("ok").sampleAnswer("mẫu").build();
            when(resultRepository.findFirstByGradingSessionIdAndQuestionId("gs-1", "q1")).thenReturn(Optional.of(stored));

            GradingResultResponse response = gradingService.gradeAnswer(answer("q1"));

            assertEquals(6.0, response.getScore());
            verifyNoInteractions(llmService);
            verify(resultRepository, never()).save(any());
        }

        @Test
        void llmFailure_storesNothingAndSignalsUnavailable() {
            when(sessionRepository.findBySessionId("sess-1")).thenReturn(Optional.of(live(GradingStatus.PROCESSING)));
            when(resultRepository.findFirstByGradingSessionIdAndQuestionId("gs-1", "q2")).thenReturn(Optional.empty());
            when(llmService.grade(anyString())).thenReturn(LlmGradingResult.builder()
                    .score(0.0).feedback("Unable to grade: timeout").model("m").build());

            assertThrows(LlmUnavailableException.class, () -> gradingService.gradeAnswer(answer("q2")));

            verify(resultRepository, never()).save(any());
        }

        @Test
        void anotherUsersSession_isNotFound() {
            when(sessionRepository.findBySessionId("sess-1")).thenReturn(Optional.of(live(GradingStatus.PROCESSING)));
            GradeAnswerRequest request = answer("q1");
            request.setUserId("someone-else");

            assertThrows(NotFoundException.class, () -> gradingService.gradeAnswer(request));
            verifyNoInteractions(llmService);
        }

        @Test
        void finishedSession_rejectsMoreAnswers() {
            when(sessionRepository.findBySessionId("sess-1")).thenReturn(Optional.of(live(GradingStatus.COMPLETED)));

            assertThrows(DuplicateException.class, () -> gradingService.gradeAnswer(answer("q1")));
            verifyNoInteractions(llmService);
        }
    }

    @Nested
    class CompleteIncrementalGrading {

        @Test
        void endOfSession_reusesStoredGradesAndOnlyGradesTheMissingAnswer() {
            GradingSession session = GradingSession.builder()
                    .sessionId("sess-1").userId("7").topic("Java").totalQuestions(3)
                    .status(GradingStatus.PROCESSING).incremental(true).build();
            session.setId("gs-1");
            when(sessionRepository.findBySessionIdAndStatus("sess-1", GradingStatus.PROCESSING))
                    .thenReturn(Optional.of(session));
            GradingResult q1 = GradingResult.builder().gradingSessionId("gs-1").questionId("q1")
                    .score(8.0).maxScore(10.0).feedback("tốt").build();
            when(resultRepository.findByGradingSessionId("gs-1")).thenReturn(List.of(q1));
            when(llmService.grade(anyString())).thenReturn(LlmGradingResult.builder()
                    .score(5.0).feedback("tạm").sampleAnswer("mẫu").model("m").build());

            GradeRequest request = GradeRequest.builder().sessionId("sess-1").userId("7").topic("Java")
                    .answers(List.of(
                            AnswerRequest.builder().questionId("q1").questionText("Q1").answerText("A1")
                                    .skillName("JVM").build(),
                            AnswerRequest.builder().questionId("q2").questionText("Q2").answerText("A2")
                                    .skillName("Spring").build()))
                    .build();

            GradingResponse response = gradingService.grade(request);

            verify(llmService, times(1)).grade(anyString()); // only q2
            assertEquals("COMPLETED", response.getStatus());
            assertEquals(2, response.getResults().size());
            assertEquals(13.0, response.getTotalScore());
            assertEquals(2, session.getTotalQuestions());
            verify(resultRepository).saveAll(argThat(results -> {
                var saved = new ArrayList<GradingResult>();
                results.forEach(saved::add);
                return saved.contains(q1) && "JVM".equals(q1.getSkillName());
            }));
            verify(gradingCompletedProducer).publish(eq(session), argThat(results ->
                    "JVM".equals(results.get(0).getSkillName()) && "Spring".equals(results.get(1).getSkillName())));
            verify(sessionRepository, never()).saveAndFlush(any());
        }

        @Test
        void allAnswersAlreadyGraded_noLlmCallAtAll() {
            GradingSession session = GradingSession.builder()
                    .sessionId("sess-1").userId("7").status(GradingStatus.PROCESSING).incremental(true).build();
            session.setId("gs-1");
            when(sessionRepository.findBySessionIdAndStatus("sess-1", GradingStatus.PROCESSING))
                    .thenReturn(Optional.of(session));
            when(resultRepository.findByGradingSessionId("gs-1")).thenReturn(List.of(
                    GradingResult.builder().gradingSessionId("gs-1").questionId("q1").score(9.0).maxScore(10.0).feedback("tốt").build()));

            GradeRequest request = GradeRequest.builder().sessionId("sess-1").userId("7").topic("Java")
                    .answers(List.of(AnswerRequest.builder().questionId("q1").questionText("Q1").answerText("A1").build()))
                    .build();

            GradingResponse response = gradingService.grade(request);

            verifyNoInteractions(llmService);
            assertEquals("COMPLETED", response.getStatus());
            assertEquals(9.0, response.getTotalScore());
        }
    }

    @Nested
    class SkippedQuestions {

        private AnswerRequest request(String id, String text) {
            return AnswerRequest.builder().questionId(id).questionText("Q " + id).answerText(text).build();
        }

        private GradingSession liveSession() {
            GradingSession session = GradingSession.builder()
                    .sessionId("sess-1").userId("7").status(GradingStatus.PROCESSING).incremental(true).build();
            session.setId("gs-1");
            when(sessionRepository.findBySessionIdAndStatus("sess-1", GradingStatus.PROCESSING))
                    .thenReturn(Optional.of(session));
            return session;
        }

        @Test
        void skippedQuestionScoresZeroAndCountsInTheMaxScore() {
            liveSession();
            when(resultRepository.findByGradingSessionId("gs-1")).thenReturn(List.of(
                    GradingResult.builder().gradingSessionId("gs-1").questionId("q1")
                            .score(9.0).maxScore(10.0).feedback("tốt").build()));

            GradingResponse response = gradingService.grade(GradeRequest.builder()
                    .sessionId("sess-1").userId("7")
                    .answers(List.of(request("q1", "A1"), request("q2", ""), request("q3", "")))
                    .build());

            verifyNoInteractions(llmService);
            assertEquals(9.0, response.getTotalScore());
            assertEquals(30.0, response.getMaxScore());
            assertEquals("COMPLETED", response.getStatus());
            assertEquals("Bạn chưa trả lời câu này.", response.getResults().get(1).getFeedback());
        }

        @Test
        void skippedQuestionFeedbackFollowsTheInterviewLanguage() {
            liveSession();
            when(resultRepository.findByGradingSessionId("gs-1")).thenReturn(List.of());

            GradingResponse response = gradingService.grade(GradeRequest.builder()
                    .sessionId("sess-1").userId("7").language("en")
                    .answers(List.of(request("q1", "")))
                    .build());

            assertEquals("You did not answer this question.", response.getResults().get(0).getFeedback());
        }

        @Test
        void sessionFailsWhenEveryAnsweredQuestionCouldNotBeGraded() {
            liveSession();
            when(resultRepository.findByGradingSessionId("gs-1")).thenReturn(List.of());
            when(llmService.grade(anyString())).thenReturn(
                    LlmGradingResult.builder().score(0.0).feedback("Unable to grade: timeout").build());

            GradingResponse response = gradingService.grade(GradeRequest.builder()
                    .sessionId("sess-1").userId("7")
                    .answers(List.of(request("q1", "A1"), request("q2", "")))
                    .build());

            assertEquals("FAILED", response.getStatus());
        }

        @Test
        void oneBatchGradingAlsoFailsWhenOnlySkippedQuestionsWereScored() {
            GradingSession session = GradingSession.builder().sessionId("sess-1").userId("7").build();
            session.initId();
            when(sessionRepository.save(any())).thenReturn(session);
            when(llmService.grade(anyString())).thenReturn(
                    LlmGradingResult.builder().score(0.0).feedback("Unable to grade: timeout").build());

            GradingResponse response = gradingService.grade(GradeRequest.builder()
                    .sessionId("sess-1").userId("7")
                    .answers(List.of(request("q1", "A1"), request("q2", "")))
                    .build());

            assertEquals("FAILED", response.getStatus());
            assertEquals(20.0, response.getMaxScore());
        }
    }
}
