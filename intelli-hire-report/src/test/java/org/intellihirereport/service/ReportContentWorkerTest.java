package org.intellihirereport.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.intellihirereport.dto.CreateReportRequest;
import org.intellihirereport.dto.QuestionScoreRequest;
import org.intellihirereport.mapper.ReportMapper;
import org.intellihirereport.repository.InterviewReportRepository;
import org.intellihirereport.repository.QuestionScoreRepository;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class ReportContentWorkerTest {
    @Autowired private ReportService reportService;
    @Autowired private ReportContentQueue queue;
    @Autowired private InterviewReportRepository reports;
    @Autowired private QuestionScoreRepository questions;
    @Autowired private ReportMapper mapper;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TransactionTemplate transactions;

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void generatesBothFieldsAndKeepsThemAfterRetryExhaustion(boolean fenced) throws Exception {
        var recordedBody = new AtomicReference<String>();
        var validResponse = new AtomicBoolean(true);
        var step = Map.of("skill", "JPA", "reason", "Bổ sung ví dụ", "exercise", "Viết test",
                "success_criterion", "Test kiểm tra được xung đột");
        String output = objectMapper.writeValueAsString(Map.of(
                "summary", "Bạn cần thêm ví dụ về JPA.", "steps", List.of(step, step, step)));
        String content = fenced ? "```json\n" + output + "\n```" : output;
        byte[] response = objectMapper.writeValueAsBytes(Map.of("choices", List.of(
                Map.of("finish_reason", "stop", "message", Map.of("content", content)))));
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/chat/completions", exchange -> {
            try (exchange) {
                recordedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                if (!validResponse.get()) {
                    exchange.sendResponseHeaders(503, -1);
                    return;
                }
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
            }
        });
        server.start();
        String id = reportService.create(CreateReportRequest.builder()
                .sessionId(UUID.randomUUID().toString())
                .userId(123L)
                .topic("Java")
                .questionScores(List.of(QuestionScoreRequest.builder().questionId("q1").questionText("JPA?")
                        .answerText("Raw candidate answer").score(5.0).maxScore(10.0).skillName("JPA")
                        .feedback("Bổ sung ví dụ").build())).build()).getId();
        try {
            var generator = new ReportContentGenerator(objectMapper,
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/api/v1", "test", "test-model");
            var worker = new ReportContentWorker(reports, questions, generator, queue, mapper, transactions);
            assertEquals("PENDING", reportService.getById(id).getGenerationStatus());
            worker.processNext();
            var completed = reportService.getById(id);
            assertEquals("COMPLETED", completed.getGenerationStatus());
            assertEquals("Bạn cần thêm ví dụ về JPA.", completed.getSummary());
            assertEquals(3, objectMapper.valueToTree(completed.getRoadmapJson()).path("steps").size());
            assertTrue(recordedBody.get().contains("JPA?"));
            assertFalse(recordedBody.get().contains("Raw candidate answer"));

            validResponse.set(false);
            queue.regenerate(id, 123L);
            worker.processNext();
            assertEquals("PENDING", reportService.getById(id).getGenerationStatus());
            for (int remaining = 2; remaining > 0; remaining--) {
                transactions.executeWithoutResult(status -> reports.findForUpdate(id).orElseThrow()
                        .setGenerationDueAt(Instant.now().minusSeconds(1)));
                worker.processNext();
            }
            var failed = reportService.getById(id);
            assertEquals("FAILED", failed.getGenerationStatus());
            assertEquals(completed.getSummary(), failed.getSummary());
            assertEquals(completed.getRoadmapJson(), failed.getRoadmapJson());
            assertEquals(5.0, failed.getTotalScore());
        } finally {
            server.stop(0);
            reportService.deleteBySessionId(reportService.getById(id).getSessionId());
        }
    }
}
