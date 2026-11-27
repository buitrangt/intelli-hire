package org.intellihireinterview.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.*;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GradingClientTest {

    static MockWebServer mockServer;
    GradingClient client;
    ObjectMapper objectMapper = new ObjectMapper();

    @BeforeAll
    static void startServer() throws Exception {
        mockServer = new MockWebServer();
        mockServer.start();
    }

    @AfterAll
    static void stopServer() throws Exception { mockServer.shutdown(); }

    @BeforeEach
    void setup() throws Exception {
        // the server is shared: forget requests recorded by earlier tests
        while (mockServer.takeRequest(5, java.util.concurrent.TimeUnit.MILLISECONDS) != null) { }
        client = new GradingClient(WebClient.builder().baseUrl(mockServer.url("/").toString()).build());
    }

    private void respond(Object body) throws Exception {
        mockServer.enqueue(new MockResponse()
            .setBody(objectMapper.writeValueAsString(body))
            .addHeader("Content-Type", "application/json"));
    }

    @Test
    void gradeAnswer_returnsTheGrade_andSendsSnakeCaseFields() throws Exception {
        respond(Map.of("success", true, "data", Map.of(
            "score", 7.5, "max_score", 10.0, "feedback", "Đúng ý chính.", "sample_answer", "JVM chạy bytecode.")));

        var result = client.gradeAnswer("42", 9L, "Java", null, 5, "q-1", "JVM là gì?", "JVM", "Máy ảo");

        assertThat(result).isPresent();
        assertThat(result.get().score()).isEqualTo(7.5);
        assertThat(result.get().maxScore()).isEqualTo(10.0);
        assertThat(result.get().feedback()).isEqualTo("Đúng ý chính.");
        assertThat(result.get().sampleAnswer()).isEqualTo("JVM chạy bytecode.");

        var request = mockServer.takeRequest();
        assertThat(request.getMethod()).isEqualTo("POST");
        assertThat(request.getPath()).isEqualTo("/api/v1/gradings/answer");
        var body = objectMapper.readValue(request.getBody().readUtf8(), Map.class);
        assertThat(body).containsEntry("session_id", "9").containsEntry("user_id", "42")
            .containsEntry("topic", "Java").containsEntry("total_questions", 5)
            .containsEntry("question_id", "q-1").containsEntry("question_text", "JVM là gì?")
            .containsEntry("skill_name", "JVM").containsEntry("answer_text", "Máy ảo");
    }

    @Test
    void gradeAnswer_passesTheStructuredEvaluationThrough() throws Exception {
        respond(Map.of("success", true, "data", Map.of(
            "score", 6, "max_score", 10, "feedback", "ok",
            "evaluation", Map.of(
                "headline", "Đúng hướng, còn thiếu",
                "criteria", Map.of("structure", 7, "specificity", 5, "delivery", 8),
                "improvements", List.of("Nêu rõ cơ chế"),
                "tips", List.of(),
                "sample", Map.of("direct", "JVM chạy bytecode.")))));

        var result = client.gradeAnswer("42", 9L, "Java", null, 5, "q-1", "Q", null, "A");

        assertThat(result).isPresent();
        var evaluation = result.get().evaluation();
        assertThat(evaluation).containsKeys("headline", "criteria", "improvements", "tips", "sample");
        assertThat(evaluation.get("headline")).isEqualTo("Đúng hướng, còn thiếu");
    }

    @Test
    void gradeAnswer_withoutEvaluation_leavesItNull() throws Exception {
        respond(Map.of("success", true, "data", Map.of("score", 6, "max_score", 10, "feedback", "ok")));

        assertThat(client.gradeAnswer("42", 9L, "Java", null, 5, "q-1", "Q", null, "A").get().evaluation()).isNull();
    }

    @Test
    void gradeAnswer_sendsTheInterviewLanguage_onlyWhenThereIsOne() throws Exception {
        respond(Map.of("success", true, "data", Map.of("score", 6, "max_score", 10, "feedback", "ok")));
        client.gradeAnswer("42", 9L, "Java", "en", 5, "q-1", "Q", null, "A");
        var withLanguage = objectMapper.readValue(mockServer.takeRequest().getBody().readUtf8(), Map.class);
        assertThat(withLanguage).containsEntry("language", "en").doesNotContainKey("skill_name");

        respond(Map.of("success", true, "data", Map.of("score", 6, "max_score", 10, "feedback", "ok")));
        client.gradeAnswer("42", 9L, "Java", null, 5, "q-1", "Q", null, "A");
        var without = objectMapper.readValue(mockServer.takeRequest().getBody().readUtf8(), Map.class);
        assertThat(without).doesNotContainKey("language");
    }

    @Test
    void gradeAnswer_withoutSampleAnswer_leavesItNull() throws Exception {
        respond(Map.of("success", true, "data", Map.of("score", 3, "max_score", 10, "feedback", "Thiếu.")));

        var result = client.gradeAnswer("42", 9L, null, null, 5, "q-1", "Q", null, "A");

        assertThat(result).isPresent();
        assertThat(result.get().sampleAnswer()).isNull();
    }

    @Test
    void gradeAnswer_gradingServiceError_isEmpty() {
        mockServer.enqueue(new MockResponse().setResponseCode(502)
            .setBody("{\"success\":false}").addHeader("Content-Type", "application/json"));

        assertThat(client.gradeAnswer("42", 9L, "Java", null, 5, "q-1", "Q", null, "A")).isEmpty();
    }

    @Test
    void gradeAnswer_unsuccessfulOrScorelessBody_isEmpty() throws Exception {
        respond(Map.of("success", false));
        assertThat(client.gradeAnswer("42", 9L, "Java", null, 5, "q-1", "Q", null, "A")).isEmpty();

        respond(Map.of("success", true, "data", Map.of("feedback", "no score")));
        assertThat(client.gradeAnswer("42", 9L, "Java", null, 5, "q-1", "Q", null, "A")).isEmpty();

        respond(Map.of("success", true, "data", List.of()));
        assertThat(client.gradeAnswer("42", 9L, "Java", null, 5, "q-1", "Q", null, "A")).isEmpty();
    }
}
