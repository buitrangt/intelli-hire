package org.intellihire.authservice.admin.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.account.domain.AccountNotFoundException;
import org.intellihire.authservice.account.domain.EmailAlreadyExistsException;
import org.intellihire.authservice.account.domain.UsernameAlreadyExistsException;
import org.intellihire.authservice.admin.AdminAuthorization;
import org.intellihire.authservice.auth.adapter.repository.EmailVerificationTokenRepository;
import org.intellihire.authservice.auth.adapter.repository.PasswordResetTokenRepository;
import org.intellihire.authservice.auth.adapter.repository.RefreshTokenRepository;
import org.intellihire.authservice.auth.usecase.RegisterUseCase;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.intellihire.authservice.shared.service.SessionActivityService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminManageAccountUseCase {

    private final AccountRepository accounts;
    private final AdminAuthorization authorization;
    private final EmailVerificationTokenRepository verificationTokens;
    private final PasswordResetTokenRepository resetTokens;
    private final RefreshTokenRepository refreshTokens;
    private final SessionActivityService sessions;
    private final RegisterUseCase registration;

    @Transactional
    public AccountEntity update(Long accountId, String requestedEmail, String requestedUsername) {
        AccountEntity account = accounts.findByIdForUpdate(accountId).orElseThrow(AccountNotFoundException::new);
        String email = requestedEmail.strip().toLowerCase(Locale.ROOT);
        String username = requestedUsername.strip().toLowerCase(Locale.ROOT);
        boolean emailChanged = !email.equals(account.getEmail());

        if (emailChanged && accounts.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(email);
        }
        if (!username.equals(account.getUsername()) && accounts.existsByUsername(username)) {
            throw new UsernameAlreadyExistsException(username);
        }

        account.setEmail(email);
        account.setUsername(username);
        try {
            accounts.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            throw new BaseException(ErrorCode.ACCOUNT_IDENTITY_CONFLICT, exception);
        }
        if (!emailChanged) {
            return account;
        }

        LocalDateTime now = LocalDateTime.now();
        verificationTokens.deleteByAccountId(accountId);
        resetTokens.invalidateAllByAccountId(accountId, now);
        refreshTokens.revokeAllByAccountId(accountId, now, "admin_email_change");
        accounts.clearEmailVerification(accountId);
        registration.resendVerification(email);
        expireSessionAfterCommit(accountId);
        return accounts.findById(accountId).orElseThrow(AccountNotFoundException::new);
    }

    @Transactional
    public void delete(Long accountId) {
        AccountEntity account = accounts.findByIdForUpdate(accountId).orElseThrow(AccountNotFoundException::new);
        if (authorization.isCurrentAccount(accountId) || authorization.isSuperAdminAccount(accountId)) {
            throw new BaseException(ErrorCode.ADMIN_ACCOUNT_PROTECTED);
        }
        accounts.delete(account);
        expireSessionAfterCommit(accountId);
        log.info("Account deleted by an administrator: {}", accountId);
    }

    private void expireSessionAfterCommit(Long accountId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    sessions.delete(accountId);
                } catch (RuntimeException exception) {
                    log.warn("Could not clear session for account {}", accountId, exception);
                }
            }
        });
    }
}
