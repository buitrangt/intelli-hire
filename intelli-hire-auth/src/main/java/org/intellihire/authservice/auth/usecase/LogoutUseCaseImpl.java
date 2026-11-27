package org.intellihire.authservice.auth.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.auth.adapter.repository.RefreshTokenRepository;
import org.intellihire.authservice.auth.domain.InvalidTokenException;
import org.intellihire.authservice.auth.token.JwtTokenService;
import org.intellihire.authservice.auth.token.RefreshTokenClaims;
import org.intellihire.authservice.auth.usecase.command.LogoutCommand;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LogoutUseCaseImpl implements LogoutUseCase {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtTokenService jwtTokenService;
    private final AccountRepository accounts;
    private final ManageSessionsUseCase sessions;

    @Override
    @Transactional
    public void execute(LogoutCommand command) {
        log.debug("Processing logout request");

        RefreshTokenClaims claims;
        try {
            claims = jwtTokenService.parseAndValidateRefreshToken(command.refreshToken());
        } catch (InvalidTokenException e) {
            log.debug("Logout with invalid token: {}", e.getMessage());
            return;
        }

        if (accounts.findByIdForUpdate(claims.accountId()).isEmpty()) {
            return;
        }
        refreshTokenRepository.findByTokenId(claims.tokenId())
                .filter(token -> claims.accountId().equals(token.getAccountId()))
                .ifPresent(token -> sessions.revokeSession(claims.accountId(), token.getSessionId(), "logout"));
    }
}
