package org.intellihire.authservice.auth.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.account.domain.AccountNotFoundException;
import org.intellihire.authservice.auth.adapter.repository.PasswordResetTokenRepository;
import org.intellihire.authservice.auth.adapter.repository.RefreshTokenRepository;
import org.intellihire.authservice.auth.domain.PasswordResetTokenEntity;
import org.intellihire.authservice.auth.usecase.command.ResetPasswordCommand;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.intellihire.authservice.shared.util.SecureTokenGenerator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResetPasswordUseCaseImpl implements ResetPasswordUseCase {

    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final AccountRepository accountRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public ResetPasswordResponse execute(ResetPasswordCommand command) {
        log.debug("Processing password reset");

        // Hash the provided token to find it in the database
        String tokenHash = SecureTokenGenerator.hashToken(command.token());

        // Find valid token
        PasswordResetTokenEntity tokenEntity = passwordResetTokenRepository
                .findValidToken(tokenHash, LocalDateTime.now())
                .orElseThrow(() -> new BaseException(ErrorCode.PASSWORD_RESET_TOKEN_INVALID) {});

        // Get account
        AccountEntity account = accountRepository.findById(tokenEntity.getAccountId())
                .orElseThrow(AccountNotFoundException::new);

        boolean firstPassword = account.getPassword() == null;
        account.setPassword(passwordEncoder.encode(command.newPassword()));
        accountRepository.save(account);
        if (firstPassword && account.getEmailVerifiedAt() == null) {
            accountRepository.markEmailVerified(account.getId(), account.getEmail(), LocalDateTime.now());
        }

        // Mark token as used
        tokenEntity.markAsUsed();
        passwordResetTokenRepository.save(tokenEntity);

        // Revoke all refresh tokens for security
        refreshTokenRepository.revokeAllByAccountId(
                account.getId(),
                LocalDateTime.now(),
                "password_reset"
        );

        log.info("Password reset successful for account: {}", account.getId());

        return new ResetPasswordResponse("Password has been reset successfully. Please login with your new password.");
    }
}
