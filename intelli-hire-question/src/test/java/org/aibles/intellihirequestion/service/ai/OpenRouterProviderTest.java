package org.aibles.intellihirequestion.service.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.aibles.intellihirequestion.config.AiProperties;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.service.ai.impl.OpenRouterProvider;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class OpenRouterProviderTest {

    private static final String URL = "http://ai/chat/completions";

    private MockRestServiceServer server;

    private OpenRouterProvider provider(String apiKey) {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ai");
        server = MockRestServiceServer.bindTo(builder).build();
        return new OpenRouterProvider(builder.build(), new AiProperties.OpenRouter(apiKey, "m", "http://ai", 60, 2),
                millis -> { });
    }

    @Test
    void missingKey_throwsQue020WithoutCalling() {
        OpenRouterProvider provider = provider(" ");

        assertThatThrownBy(() -> provider.completeJson("s", "u"))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_020);
        server.verify();
    }

    @Test
    void success_stripsJsonFences() {
        OpenRouterProvider provider = provider("key");
        server.expect(requestTo(URL)).andExpect(header("Authorization", "Bearer key"))
                .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"```json\\n{\\\"a\\\":1}\\n```\"}}]}",
                        MediaType.APPLICATION_JSON));

        assertThat(provider.completeJson("s", "u")).isEqualTo("{\"a\":1}");
    }

    @Test
    void unauthorized_failsFastWithQue021() {
        OpenRouterProvider provider = provider("bad");
        server.expect(times(1), requestTo(URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> provider.completeJson("s", "u"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_021);
        server.verify();
    }

    @Test
    void serverErrors_retryThenQue021() {
        OpenRouterProvider provider = provider("key");
        server.expect(times(3), requestTo(URL)).andRespond(withServerError());

        assertThatThrownBy(() -> provider.completeJson("s", "u"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_021);
        server.verify();
    }

    @Test
    void emptyContent_throwsQue022() {
        OpenRouterProvider provider = provider("key");
        server.expect(requestTo(URL)).andRespond(withSuccess("{\"choices\":[]}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> provider.completeJson("s", "u"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_022);
    }
}
