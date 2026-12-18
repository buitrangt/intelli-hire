package org.intellihire.authservice.auth.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.account.domain.AccountNotFoundException;
import org.intellihire.authservice.auth.adapter.repository.EmailVerificationTokenRepository;
import org.intellihire.authservice.auth.domain.EmailVerificationTokenEntity;
import org.intellihire.authservice.auth.usecase.command.VerifyEmailCommand;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.intellihire.authservice.shared.util.SecureTokenGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class VerifyEmailUseCaseImpl implements VerifyEmailUseCase {

    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final AccountRepository accountRepository;

    @Override
    @Transactional
    public VerifyEmailResponse execute(VerifyEmailCommand command) {
        log.debug("Processing email verification");

        String tokenHash = SecureTokenGenerator.hashToken(command.token());

        // Find valid token
        EmailVerificationTokenEntity tokenEntity = emailVerificationTokenRepository
                .findValidToken(tokenHash, LocalDateTime.now())
                .orElseThrow(() -> new BaseException(ErrorCode.EMAIL_VERIFICATION_TOKEN_INVALID) {});

        // Get account
        AccountEntity account = accountRepository.findById(tokenEntity.getAccountId())
                .orElseThrow(AccountNotFoundException::new);

        if (!account.getEmail().equalsIgnoreCase(tokenEntity.getEmail())) {
            throw new BaseException(ErrorCode.EMAIL_VERIFICATION_TOKEN_INVALID) {};
        }

        // Mark token as verified
        tokenEntity.markAsVerified();
        emailVerificationTokenRepository.save(tokenEntity);

        if (account.getEmailVerifiedAt() == null) {
            accountRepository.markEmailVerified(account.getId(), account.getEmail(), tokenEntity.getVerifiedAt());
        }
        log.info("Email verified for account: {}", account.getId());

        return new VerifyEmailResponse("Email verified successfully.");
    }
}
