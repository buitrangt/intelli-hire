package org.intellihire.authservice.auth.adapter.web;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.intellihire.authservice.auth.adapter.web.dto.SessionResponseDTO;
import org.intellihire.authservice.auth.usecase.ManageSessionsUseCase;
import org.intellihire.authservice.shared.config.JwtAuthenticationToken;
import org.intellihire.authservice.shared.dto.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Sessions")
@SecurityRequirement(name = "bearerAuth")
public class SessionController {

    private final ManageSessionsUseCase sessions;

    @GetMapping("/sessions")
    public ApiResponse<List<SessionResponseDTO>> listSessions(
            @AuthenticationPrincipal JwtAuthenticationToken authentication
    ) {
        Long accountId = authentication.getAccountId();
        Long currentSession = sessions.findSessionId(accountId, authentication.getRefreshTokenId());
        return ApiResponse.success(sessions.listActive(accountId).stream()
                .map(token -> new SessionResponseDTO(token.getSessionId(), token.getDeviceInfo(), token.getIpAddress(),
                        token.getCreatedAt(), token.getExpiresAt(), Objects.equals(token.getSessionId(), currentSession)))
                .toList());
    }

    @DeleteMapping("/sessions/{sessionId}")
    public ApiResponse<Void> revokeSession(@AuthenticationPrincipal JwtAuthenticationToken authentication,
                                           @PathVariable Long sessionId) {
        sessions.revoke(authentication.getAccountId(), sessionId);
        return ApiResponse.success("Đã đăng xuất phiên.");
    }

    @PostMapping("/logout-all")
    public ApiResponse<Void> logoutAll(@AuthenticationPrincipal JwtAuthenticationToken authentication) {
        sessions.revokeAll(authentication.getAccountId());
        return ApiResponse.success("Đã đăng xuất tất cả phiên.");
    }
}
