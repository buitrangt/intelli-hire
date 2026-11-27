package org.intellihire.authservice.auth.usecase;

import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.auth.adapter.repository.RefreshTokenRepository;
import org.intellihire.authservice.auth.domain.RefreshTokenEntity;
import org.intellihire.authservice.auth.token.JwtTokenService;
import org.intellihire.authservice.auth.token.RefreshTokenClaims;
import org.intellihire.authservice.auth.usecase.command.LogoutCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogoutUseCaseImplTest {

    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private JwtTokenService jwtTokenService;
    @Mock private AccountRepository accounts;
    @Mock private ManageSessionsUseCase sessions;

    @InjectMocks
    private LogoutUseCaseImpl logoutUseCase;

    @Test
    void execute_singleLogout_revokesTheSessionEvenAfterRotation() {
        RefreshTokenEntity token = new RefreshTokenEntity();
        token.setId(20L);
        token.setSessionId(10L);
        token.setTokenId("tid");
        token.setAccountId(1L);
        token.setExpiresAt(LocalDateTime.now().plusDays(7));
        token.revoke("rotation");

        when(jwtTokenService.parseAndValidateRefreshToken(anyString()))
                .thenReturn(new RefreshTokenClaims("tid", 1L, "test@example.com"));
        when(accounts.findByIdForUpdate(1L)).thenReturn(Optional.of(new AccountEntity()));
        when(refreshTokenRepository.findByTokenId("tid")).thenReturn(Optional.of(token));

        logoutUseCase.execute(new LogoutCommand("refresh-token"));

        verify(sessions).revokeSession(1L, 10L, "logout");
    }
}
