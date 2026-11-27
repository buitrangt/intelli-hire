package org.intellihireinterview.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.*;
import org.springframework.web.reactive.function.client.WebClient;

import org.intellihireinterview.exception.QuestionGenerationException;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuestionServiceClientTest {

    static MockWebServer mockServer;
    QuestionServiceClient client;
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
        var webClient = WebClient.builder()
            .baseUrl(mockServer.url("/").toString()).build();
        client = new QuestionServiceClient(webClient, objectMapper);
    }

    @Test
    void getRandomQuestions_returnsParsedList() throws Exception {
        var question = Map.of(
            "id", "q-001",
            "question_text", "What is JVM?",
            "topic_id", "topic-java",
            "difficulty_id", "diff-mid"
        );

        var responseBody = objectMapper.writeValueAsString(
            Map.of("success", true, "data", List.of(question))
        );

        mockServer.enqueue(new MockResponse()
            .setBody(responseBody)
            .addHeader("Content-Type", "application/json"));

        var result = client.getRandomQuestions("topic-java", "diff-mid", 1);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo("q-001");
        assertThat(result.get(0).getQuestionText()).isEqualTo("What is JVM?");
    }

    @Test
    void getRandomQuestions_sendsTopicDifficultyAndTypeFilters() throws Exception {
        mockServer.enqueue(new MockResponse()
            .setBody(objectMapper.writeValueAsString(Map.of("success", true, "data", List.of())))
            .addHeader("Content-Type", "application/json"));

        client.getRandomQuestions("topic-java", "diff-mid", "behavioral", 3);

        var request = mockServer.takeRequest();
        assertThat(request.getRequestUrl().queryParameter("topic_id")).isEqualTo("topic-java");
        assertThat(request.getRequestUrl().queryParameter("difficulty_id")).isEqualTo("diff-mid");
        assertThat(request.getRequestUrl().queryParameter("type")).isEqualTo("behavioral");
        assertThat(request.getRequestUrl().queryParameter("count")).isEqualTo("3");
    }

    @Test
    void getRandomQuestions_omitsBlankFilters() throws Exception {
        mockServer.enqueue(new MockResponse()
            .setBody(objectMapper.writeValueAsString(Map.of("success", true, "data", List.of())))
            .addHeader("Content-Type", "application/json"));

        client.getRandomQuestions(null, "", "  ", 5);

        var request = mockServer.takeRequest();
        assertThat(request.getRequestUrl().queryParameterNames()).containsExactly("count");
    }

    @Test
    void getRandomQuestions_returnsEmptyListOn503() {
        mockServer.enqueue(new MockResponse().setResponseCode(503));

        var result = client.getRandomQuestions("topic-java", "diff-mid", 5);

        assertThat(result).isEmpty();
    }

    @Test
    void getRandomQuestions_returnsEmptyListOn500() {
        mockServer.enqueue(new MockResponse().setResponseCode(500).setBody("Internal Server Error"));

        var result = client.getRandomQuestions("topic-java", "diff-mid", 5);

        assertThat(result).isEmpty();
    }

    @Test
    void getRandomQuestions_returnsEmptyListWhenSuccessFalse() throws Exception {
        var responseBody = objectMapper.writeValueAsString(
            Map.of("success", false, "error_code", "NOT_FOUND")
        );

        mockServer.enqueue(new MockResponse()
            .setBody(responseBody)
            .addHeader("Content-Type", "application/json"));

        var result = client.getRandomQuestions("unknown-topic", null, 5);

        assertThat(result).isEmpty();
    }

    private void enqueueJson(int code, Object body) throws Exception {
        mockServer.enqueue(new MockResponse().setResponseCode(code)
            .addHeader("Content-Type", "application/json").setBody(objectMapper.writeValueAsString(body)));
    }

    @Test
    void generateQuestions_sendsOnlyJdAnalysisIdWhenGiven() throws Exception {
        enqueueJson(200, Map.of("success", true, "data", List.of(Map.of("questionText", "Q1"))));

        client.generateQuestions("u1", "r1", "a1", 5, "technical", "MEDIUM", "en");

        var req = mockServer.takeRequest();
        assertThat(req.getPath()).isEqualTo("/api/v1/questions/generate");
        assertThat(req.getHeader("X-User-Id")).isEqualTo("u1");
        var body = objectMapper.readTree(req.getBody().readUtf8());
        assertThat(body.get("jdAnalysisId").asText()).isEqualTo("a1");
        assertThat(body.has("resumeId")).isFalse();
        assertThat(body.get("count").asInt()).isEqualTo(5);
        assertThat(body.get("questionType").asText()).isEqualTo("technical");
        assertThat(body.get("difficultyName").asText()).isEqualTo("MEDIUM");
        assertThat(body.get("language").asText()).isEqualTo("en");
    }

    @Test
    void generateQuestions_sendsResumeIdWhenNoJd() throws Exception {
        enqueueJson(200, Map.of("success", true, "data", List.of(Map.of("questionText", "Q1"))));

        client.generateQuestions("u1", "r1", null, 3, null, null, null);

        var body = objectMapper.readTree(mockServer.takeRequest().getBody().readUtf8());
        assertThat(body.get("resumeId").asText()).isEqualTo("r1");
        assertThat(body.has("jdAnalysisId")).isFalse();
        assertThat(body.has("questionType")).isFalse();
        assertThat(body.has("language")).isFalse();
    }

    @Test
    void generateQuestions_mapsQuestionTextAndBankId() throws Exception {
        enqueueJson(200, Map.of("success", true, "data", List.of(
            Map.of("questionText", "AI question"),
            Map.of("questionText", "Bank question", "questionId", "bank-1"))));

        var result = client.generateQuestions("u1", "r1", null, 2, null, null, null);
        mockServer.takeRequest();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).questionText()).isEqualTo("AI question");
        assertThat(result.get(0).questionId()).isNull();
        assertThat(result.get(1).questionId()).isEqualTo("bank-1");
    }

    @Test
    void generateQuestions_throwsWithServiceMessageOnHttp4xx() throws Exception {
        enqueueJson(404, Map.of("success", false,
            "errors", List.of(Map.of("field", "error", "message", "Resume not found"))));

        assertThatThrownBy(() -> client.generateQuestions("u1", "r1", null, 2, null, null, null))
            .isInstanceOf(QuestionGenerationException.class)
            .hasMessageContaining("Resume not found");
        mockServer.takeRequest();
    }

    @Test
    void generateQuestions_usesTopLevelMessageOfQuestionServiceErrors() throws Exception {
        enqueueJson(404, Map.of("success", false, "code", "QUE_024",
            "message", "Resume not found, not yours, or not parsed yet"));

        assertThatThrownBy(() -> client.generateQuestions("u1", "r1", null, 2, null, null, null))
            .isInstanceOf(QuestionGenerationException.class)
            .hasMessage("Resume not found, not yours, or not parsed yet");
        mockServer.takeRequest();
    }

    @Test
    void generateQuestions_readsCamelCaseFieldsEvenWhenAppMapperIsSnakeCase() throws Exception {
        // the real app mapper is SNAKE_CASE (application.yml) but question-service answers camelCase
        var snake = new ObjectMapper().setPropertyNamingStrategy(
            com.fasterxml.jackson.databind.PropertyNamingStrategies.SNAKE_CASE);
        var snakeClient = new QuestionServiceClient(
            WebClient.builder().baseUrl(mockServer.url("/").toString()).build(), snake);
        enqueueJson(200, Map.of("success", true, "data", List.of(
            Map.of("questionText", "AI question", "questionId", "bank-9",
                "skill", "Spring Boot", "topicName", "Java"))));

        var result = snakeClient.generateQuestions("u1", "r1", null, 1, null, null, null);
        mockServer.takeRequest();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).questionText()).isEqualTo("AI question");
        assertThat(result.get(0).questionId()).isEqualTo("bank-9");
        assertThat(result.get(0).skill()).isEqualTo("Spring Boot");
        assertThat(result.get(0).topicName()).isEqualTo("Java");
    }

    @Test
    void generateQuestions_throwsWhenQuestionServiceFellBackToBankQuestions() throws Exception {
        // the AI provider was down: question-service answers 200 with generic bank questions flagged fallback=true
        enqueueJson(200, Map.of("success", true, "data", List.of(
            Map.of("questionText", "What is INNER JOIN?", "questionId", "bank-1", "fallback", true),
            Map.of("questionText", "When add an index?", "questionId", "bank-2", "fallback", true))));

        assertThatThrownBy(() -> client.generateQuestions("u1", "r1", "a1", 5, null, null, null))
            .isInstanceOf(QuestionGenerationException.class)
            .hasMessageContaining("AI");
        mockServer.takeRequest();
    }

    @Test
    void generateQuestions_throwsOnEmptyList() throws Exception {
        enqueueJson(200, Map.of("success", true, "data", List.of()));

        assertThatThrownBy(() -> client.generateQuestions("u1", "r1", null, 2, null, null, null))
            .isInstanceOf(QuestionGenerationException.class);
        mockServer.takeRequest();
    }

    @Test
    void generateQuestions_throwsGenericMessageWhenServiceDown() throws Exception {
        mockServer.enqueue(new MockResponse().setResponseCode(503));

        assertThatThrownBy(() -> client.generateQuestions("u1", "r1", null, 2, null, null, null))
            .isInstanceOf(QuestionGenerationException.class);
        mockServer.takeRequest();
    }
}
