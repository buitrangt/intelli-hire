package org.intellihire.authservice.oauth.adapter.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.intellihire.authservice.auth.usecase.LoginUseCase;
import org.intellihire.authservice.oauth.adapter.web.dto.OAuthCallbackRequestDTO;
import org.intellihire.authservice.oauth.domain.AccountOAuthLinkEntity;
import org.intellihire.authservice.oauth.domain.OAuthProviderEntity;
import org.intellihire.authservice.oauth.usecase.*;
import org.intellihire.authservice.oauth.usecase.command.LinkOAuthProviderCommand;
import org.intellihire.authservice.oauth.usecase.command.OAuthCallbackCommand;
import org.intellihire.authservice.shared.config.JwtAuthenticationToken;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OAuthControllerTest {

    @Mock
    private GetOAuthProvidersUseCase getOAuthProvidersUseCase;

    @Mock
    private GetOAuthAuthorizationUrlUseCase getOAuthAuthorizationUrlUseCase;

    @Mock
    private OAuthCallbackUseCase oAuthCallbackUseCase;

    @Mock
    private LinkOAuthProviderUseCase linkOAuthProviderUseCase;

    @Mock
    private UnlinkOAuthProviderUseCase unlinkOAuthProviderUseCase;

    @Mock
    private GetLinkedOAuthProvidersUseCase getLinkedOAuthProvidersUseCase;

    @Mock
    private OAuthStateService oAuthStateService;

    @InjectMocks
    private OAuthController controller;

    @Test
    @DisplayName("GET /v1/oauth/providers returns list of active providers")
    void shouldReturnProviders() {
        OAuthProviderEntity p = new OAuthProviderEntity();
        p.setCode("google");
        p.setName("Google");
        when(getOAuthProvidersUseCase.execute()).thenReturn(List.of(p));

        var response = controller.getProviders();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getData()).hasSize(1);
        assertThat(response.getBody().getData().get(0).getCode()).isEqualTo("google");
    }

    @Test
    @DisplayName("GET /v1/oauth/{provider}/authorize returns auth URL")
    void shouldReturnAuthUrl() {
        when(getOAuthAuthorizationUrlUseCase.execute(eq("google"), any())).thenReturn("https://google.com/auth");

        when(oAuthStateService.issue("google", null, "challenge")).thenReturn("state");

        var response = controller.getAuthorizationUrl("google", "challenge");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getData().getAuthorizationUrl()).isEqualTo("https://google.com/auth");
    }

    @Test
    @DisplayName("POST /v1/oauth/{provider}/callback returns tokens")
    void shouldHandleCallback() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("User-Agent", "TestBrowser");

        OAuthCallbackRequestDTO requestDTO = new OAuthCallbackRequestDTO("sample-code", "sample-state", "verifier");
        LoginUseCase.LoginResponse loginResponse = new LoginUseCase.LoginResponse(
                "access", "refresh", "Bearer", 900L, 604800L, 1L, "u@test.com", "u", List.of("ROLE_USER")
        );

        when(oAuthCallbackUseCase.execute(any(OAuthCallbackCommand.class))).thenReturn(loginResponse);

        var response = controller.callback("google", requestDTO, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getData().getAccessToken()).isEqualTo("access");
    }

    @Test
    @DisplayName("POST /v1/oauth/{provider}/link links provider to authenticated account")
    void shouldLinkProvider() {
        JwtAuthenticationToken auth = mock(JwtAuthenticationToken.class);
        when(auth.getAccountId()).thenReturn(100L);

        OAuthCallbackRequestDTO requestDTO = new OAuthCallbackRequestDTO("code", "state", "verifier");

        var response = controller.linkProvider("github", requestDTO, auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(oAuthStateService).consume("github", 100L, "state", "verifier");
        verify(linkOAuthProviderUseCase).execute(any(LinkOAuthProviderCommand.class));
    }

    @Test
    @DisplayName("DELETE /v1/oauth/{provider}/unlink removes provider link")
    void shouldUnlinkProvider() {
        JwtAuthenticationToken auth = mock(JwtAuthenticationToken.class);
        when(auth.getAccountId()).thenReturn(100L);

        var response = controller.unlinkProvider("github", auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(unlinkOAuthProviderUseCase).execute(100L, "github");
    }

    @Test
    @DisplayName("GET /v1/oauth/me/providers returns linked providers")
    void shouldReturnLinkedProviders() {
        JwtAuthenticationToken auth = mock(JwtAuthenticationToken.class);
        when(auth.getAccountId()).thenReturn(100L);

        OAuthProviderEntity provider = new OAuthProviderEntity();
        provider.setCode("google");
        provider.setName("Google");

        AccountOAuthLinkEntity link = new AccountOAuthLinkEntity();
        link.setProvider(provider);
        link.setProviderEmail("u@gmail.com");

        when(getLinkedOAuthProvidersUseCase.execute(100L)).thenReturn(List.of(link));

        var response = controller.getLinkedProviders(auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getData()).hasSize(1);
        assertThat(response.getBody().getData().get(0).getProviderCode()).isEqualTo("google");
    }
}
