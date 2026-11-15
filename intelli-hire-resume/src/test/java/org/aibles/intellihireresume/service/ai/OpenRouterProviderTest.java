package org.aibles.intellihireresume.service.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.ArrayList;
import java.util.List;
import org.aibles.intellihireresume.config.AiProperties;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.service.ai.impl.OpenRouterProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class OpenRouterProviderTest {

    private static final String URL = "https://openrouter.test/api/v1/chat/completions";
    private static final AiProperties.OpenRouter PROPS =
            new AiProperties.OpenRouter("test-key", "test/model", "https://openrouter.test/api/v1", 60, 3);

    private MockRestServiceServer server;
    private RestClient restClient;
    private final List<Long> sleeps = new ArrayList<>();

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(PROPS.baseUrl());
        server = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();
    }

    private OpenRouterProvider provider(AiProperties.OpenRouter props) {
        return new OpenRouterProvider(restClient, props, sleeps::add);
    }

    /** Wraps the model's text the way OpenRouter does: choices[0].message.content. */
    private static String answer(String modelText) {
        String escaped = modelText.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
        return "{\"choices\":[{\"message\":{\"content\":\"" + escaped + "\"}}]}";
    }

    @Test
    void sendsModelKeyAndPrompts_returnsContent() {
        server.expect(once(), requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-key"))
                .andExpect(jsonPath("$.model").value("test/model"))
                .andExpect(jsonPath("$.response_format.type").value("json_object"))
                .andExpect(jsonPath("$.messages[0].content").value("sys"))
                .andExpect(jsonPath("$.messages[1].content").value("user"))
                .andRespond(withSuccess(answer("{\"a\":1}"), MediaType.APPLICATION_JSON));

        assertThat(provider(PROPS).completeJson("sys", "user")).isEqualTo("{\"a\":1}");
        server.verify();
    }

    @Test
    void stripsMarkdownFences() {
        server.expect(requestTo(URL))
                .andRespond(withSuccess(answer("```json\n{\"a\":1}\n```"), MediaType.APPLICATION_JSON));

        assertThat(provider(PROPS).completeJson("s", "u")).isEqualTo("{\"a\":1}");
    }

    @Test
    void missingKey_failsWithoutCalling() {
        AiProperties.OpenRouter noKey = new AiProperties.OpenRouter(" ", "m", PROPS.baseUrl(), 60, 3);

        assertThatThrownBy(() -> provider(noKey).completeJson("s", "u"))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AI_001);
        server.verify();
    }

    @Test
    void unauthorized_isNotRetried() {
        server.expect(once(), requestTo(URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> provider(PROPS).completeJson("s", "u"))
                .extracting("errorCode").isEqualTo(ErrorCode.AI_002);
        server.verify();
        assertThat(sleeps).isEmpty();
    }

    @Test
    void serverError_retriesWithBackoffThenSucceeds() {
        server.expect(times(2), requestTo(URL)).andRespond(withStatus(HttpStatus.BAD_GATEWAY));
        server.expect(once(), requestTo(URL))
                .andRespond(withSuccess(answer("{}"), MediaType.APPLICATION_JSON));

        assertThat(provider(PROPS).completeJson("s", "u")).isEqualTo("{}");
        assertThat(sleeps).containsExactly(2_000L, 4_000L);
    }

    @Test
    void serverError_givesUpAfterMaxRetries() {
        server.expect(times(4), requestTo(URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> provider(PROPS).completeJson("s", "u"))
                .extracting("errorCode").isEqualTo(ErrorCode.AI_002);
        server.verify();
        assertThat(sleeps).containsExactly(2_000L, 4_000L, 8_000L);
    }

    @Test
    void rateLimited_waitsRetryAfterCappedAt30s() {
        HttpHeaders retryAfter = new HttpHeaders();
        retryAfter.set(HttpHeaders.RETRY_AFTER, "120");
        server.expect(once(), requestTo(URL)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).headers(retryAfter));
        server.expect(once(), requestTo(URL))
                .andRespond(withSuccess(answer("{}"), MediaType.APPLICATION_JSON));

        provider(PROPS).completeJson("s", "u");
        assertThat(sleeps).containsExactly(30_000L);
    }

    @Test
    void emptyContent_isUnreadable() {
        server.expect(requestTo(URL)).andRespond(withSuccess("{\"choices\":[]}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> provider(PROPS).completeJson("s", "u"))
                .extracting("errorCode").isEqualTo(ErrorCode.AI_003);
    }
}
