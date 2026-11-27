package org.intellihire.authservice.auth.usecase;

import lombok.RequiredArgsConstructor;
import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.domain.AccountNotFoundException;
import org.intellihire.authservice.auth.adapter.repository.RefreshTokenRepository;
import org.intellihire.authservice.auth.domain.RefreshTokenEntity;
import org.intellihire.authservice.shared.service.SessionActivityService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ManageSessionsUseCase {

    private final AccountRepository accounts;
    private final RefreshTokenRepository refreshTokens;
    private final SessionActivityService activity;

    @Transactional(readOnly = true)
    public List<RefreshTokenEntity> listActive(Long accountId) {
        return refreshTokens.findActiveByAccountId(accountId, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public Long findSessionId(Long accountId, String refreshTokenId) {
        if (refreshTokenId == null) {
            return null;
        }
        return refreshTokens.findByTokenId(refreshTokenId)
                .filter(token -> accountId.equals(token.getAccountId()))
                .map(RefreshTokenEntity::getSessionId)
                .orElse(null);
    }

    @Transactional
    public void revoke(Long accountId, Long sessionId) {
        accounts.findByIdForUpdate(accountId).orElseThrow(AccountNotFoundException::new);
        revokeSession(accountId, sessionId, "session_revoked");
    }

    @Transactional
    public void revokeAll(Long accountId) {
        accounts.findByIdForUpdate(accountId).orElseThrow(AccountNotFoundException::new);
        refreshTokens.revokeAllByAccountId(accountId, LocalDateTime.now(), "logout_all");
        activity.delete(accountId);
    }

    // Callers hold the account lock so a concurrent refresh cannot create a successor after revocation.
    void revokeSession(Long accountId, Long sessionId, String reason) {
        LocalDateTime now = LocalDateTime.now();
        int revoked = refreshTokens.revokeBySessionId(accountId, sessionId, now, reason);
        if (revoked > 0 && !refreshTokens.existsByAccountIdAndRevokedAtIsNullAndExpiresAtAfter(accountId, now)) {
            activity.delete(accountId);
        }
    }
}
