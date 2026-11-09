package org.aibles.intellihire.authservice.oauth.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.aibles.intellihire.authservice.oauth.domain.OAuthCallbackException;
import org.aibles.intellihire.authservice.oauth.domain.OAuthUserInfo;
import org.aibles.intellihire.authservice.shared.config.properties.OAuth2Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoogleOAuthClientTest {

    @Mock
    private RestTemplate restTemplate;

    private OAuth2Properties properties;
    private GoogleOAuthClient client;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        properties = new OAuth2Properties();
        properties.getGoogle().setClientId("google-id");
        properties.getGoogle().setClientSecret("google-secret");
        properties.getGoogle().setRedirectUri("http://localhost:8080/callback");
        client = new GoogleOAuthClient(properties, restTemplate);
    }

    @Test
    @DisplayName("Should generate valid authorization URL with state")
    void shouldGenerateAuthorizationUrl() {
        String url = client.getAuthorizationUrl("test-state");
        assertThat(url).contains("accounts.google.com/o/oauth2/v2/auth")
                .contains("client_id=google-id")
                .contains("state=test-state")
                .contains("redirect_uri=http%3A%2F%2Flocalhost%3A8080%2Fcallback");
    }

    @Test
    @DisplayName("Should exchange code for user info successfully")
    void shouldExchangeCodeForUserInfo() {
        ObjectNode tokenNode = objectMapper.createObjectNode();
        tokenNode.put("access_token", "sample-google-token");

        ObjectNode userNode = objectMapper.createObjectNode();
        userNode.put("id", "google-sub-123");
        userNode.put("email", "john@gmail.com");
        userNode.put("name", "John Doe");
        userNode.put("picture", "https://avatar.png");

        when(restTemplate.exchange(eq("https://oauth2.googleapis.com/token"), eq(HttpMethod.POST), any(HttpEntity.class), eq(com.fasterxml.jackson.databind.JsonNode.class)))
                .thenReturn(ResponseEntity.ok(tokenNode));

        when(restTemplate.exchange(eq("https://www.googleapis.com/oauth2/v2/userinfo"), eq(HttpMethod.GET), any(HttpEntity.class), eq(com.fasterxml.jackson.databind.JsonNode.class)))
                .thenReturn(ResponseEntity.ok(userNode));

        OAuthUserInfo userInfo = client.exchangeCodeForUserInfo("sample-code");

        assertThat(userInfo.providerUserId()).isEqualTo("google-sub-123");
        assertThat(userInfo.email()).isEqualTo("john@gmail.com");
        assertThat(userInfo.name()).isEqualTo("John Doe");
        assertThat(userInfo.avatarUrl()).isEqualTo("https://avatar.png");
    }

    @Test
    @DisplayName("Should throw OAuthCallbackException when token response is missing access token")
    void shouldThrowWhenTokenMissing() {
        ObjectNode emptyNode = objectMapper.createObjectNode();
        when(restTemplate.exchange(eq("https://oauth2.googleapis.com/token"), eq(HttpMethod.POST), any(HttpEntity.class), eq(com.fasterxml.jackson.databind.JsonNode.class)))
                .thenReturn(ResponseEntity.ok(emptyNode));

        assertThatThrownBy(() -> client.exchangeCodeForUserInfo("bad-code"))
                .isInstanceOf(OAuthCallbackException.class);
    }
}
