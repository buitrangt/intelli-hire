package org.aibles.intellihire.authservice.oauth.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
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
class GitHubOAuthClientTest {

    @Mock
    private RestTemplate restTemplate;

    private OAuth2Properties properties;
    private GitHubOAuthClient client;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        properties = new OAuth2Properties();
        properties.getGithub().setClientId("github-id");
        properties.getGithub().setClientSecret("github-secret");
        properties.getGithub().setRedirectUri("http://localhost:8080/callback");
        client = new GitHubOAuthClient(properties, restTemplate);
    }

    @Test
    @DisplayName("Should generate valid GitHub authorization URL")
    void shouldGenerateAuthorizationUrl() {
        String url = client.getAuthorizationUrl("gh-state");
        assertThat(url).contains("github.com/login/oauth/authorize")
                .contains("client_id=github-id")
                .contains("state=gh-state");
    }

    @Test
    @DisplayName("Should exchange code and fetch primary email if missing in user profile")
    void shouldExchangeCodeAndFetchPrimaryEmail() {
        ObjectNode tokenNode = objectMapper.createObjectNode();
        tokenNode.put("access_token", "sample-gh-token");

        ObjectNode userNode = objectMapper.createObjectNode();
        userNode.put("id", 998877L);
        userNode.put("login", "octocat");
        userNode.put("name", "Mona Lisa");
        userNode.put("avatar_url", "https://avatar.png");
        userNode.putNull("email");

        ArrayNode emailsArray = objectMapper.createArrayNode();
        ObjectNode email1 = objectMapper.createObjectNode();
        email1.put("email", "primary@github.com");
        email1.put("primary", true);
        email1.put("verified", true);
        emailsArray.add(email1);

        when(restTemplate.exchange(eq("https://github.com/login/oauth/access_token"), eq(HttpMethod.POST), any(HttpEntity.class), eq(com.fasterxml.jackson.databind.JsonNode.class)))
                .thenReturn(ResponseEntity.ok(tokenNode));

        when(restTemplate.exchange(eq("https://api.github.com/user"), eq(HttpMethod.GET), any(HttpEntity.class), eq(com.fasterxml.jackson.databind.JsonNode.class)))
                .thenReturn(ResponseEntity.ok(userNode));

        when(restTemplate.exchange(eq("https://api.github.com/user/emails"), eq(HttpMethod.GET), any(HttpEntity.class), eq(com.fasterxml.jackson.databind.JsonNode.class)))
                .thenReturn(ResponseEntity.ok(emailsArray));

        OAuthUserInfo userInfo = client.exchangeCodeForUserInfo("gh-code");

        assertThat(userInfo.providerUserId()).isEqualTo("998877");
        assertThat(userInfo.email()).isEqualTo("primary@github.com");
        assertThat(userInfo.name()).isEqualTo("Mona Lisa");
        assertThat(userInfo.avatarUrl()).isEqualTo("https://avatar.png");
    }

    @Test
    @DisplayName("Should throw OAuthCallbackException when GitHub returns error node")
    void shouldThrowWhenGitHubReturnsError() {
        ObjectNode errorNode = objectMapper.createObjectNode();
        errorNode.put("error", "bad_verification_code");

        when(restTemplate.exchange(eq("https://github.com/login/oauth/access_token"), eq(HttpMethod.POST), any(HttpEntity.class), eq(com.fasterxml.jackson.databind.JsonNode.class)))
                .thenReturn(ResponseEntity.ok(errorNode));

        assertThatThrownBy(() -> client.exchangeCodeForUserInfo("invalid-code"))
                .isInstanceOf(OAuthCallbackException.class);
    }
}
