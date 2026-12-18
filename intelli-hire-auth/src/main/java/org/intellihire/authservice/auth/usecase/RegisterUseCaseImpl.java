package org.intellihire.authservice.auth.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.account.domain.AccountStatus;
import org.intellihire.authservice.account.domain.EmailAlreadyExistsException;
import org.intellihire.authservice.account.domain.UsernameAlreadyExistsException;
import org.intellihire.authservice.auth.adapter.repository.EmailVerificationTokenRepository;
import org.intellihire.authservice.auth.domain.EmailVerificationTokenEntity;
import org.intellihire.authservice.auth.usecase.command.RegisterCommand;
import org.intellihire.authservice.profile.adapter.repository.UserProfileRepository;
import org.intellihire.authservice.profile.domain.UserProfileEntity;
import org.intellihire.authservice.rbac.adapter.repository.AccountAuthorizationRepository;
import org.intellihire.authservice.shared.email.EmailService;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.intellihire.authservice.shared.util.SecureTokenGenerator;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class RegisterUseCaseImpl implements RegisterUseCase {

    private static final int VERIFICATION_TOKEN_EXPIRATION_HOURS = 24;
    private static final int VERIFICATION_RESEND_COOLDOWN_MINUTES = 1;

    private final AccountRepository accountRepository;
    private final UserProfileRepository userProfileRepository;
    private final AccountAuthorizationRepository accountAuthorizationRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Override
    @Transactional
    public RegisterResponse execute(RegisterCommand command) {
        return register(command, false);
    }

    @Override
    @Transactional
    public RegisterResponse provision(RegisterCommand command) {
        return register(command, true);
    }

    private RegisterResponse register(RegisterCommand command, boolean allowEmailRetry) {
        log.debug("Processing registration for email: {}", command.email());

        // Validate password match
        if (!command.password().equals(command.confirmPassword())) {
            throw new BaseException(ErrorCode.PASSWORD_MISMATCH) {};
        }

        // Validate email uniqueness
        String normalizedEmail = command.email().trim().toLowerCase(Locale.ROOT);
        if (accountRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyExistsException(normalizedEmail);
        }

        // Validate username uniqueness
        String normalizedUsername = command.username().toLowerCase().trim();
        if (accountRepository.existsByUsername(normalizedUsername)) {
            throw new UsernameAlreadyExistsException(normalizedUsername);
        }

        // Create account
        AccountEntity account = new AccountEntity();
        account.setEmail(normalizedEmail);
        account.setUsername(normalizedUsername);
        account.setPassword(passwordEncoder.encode(command.password()));
        account.setStatus(AccountStatus.ACTIVE);

        AccountEntity savedAccount = accountRepository.save(account);
        log.info("Account created with ID: {}", savedAccount.getId());

        // Create user profile
        UserProfileEntity profile = new UserProfileEntity();
        profile.setAccountId(savedAccount.getId());
        profile.setFirstName(command.firstName());
        profile.setLastName(command.lastName());
        userProfileRepository.save(profile);

        // Assign default role
        accountAuthorizationRepository.assignDefaultRole(savedAccount.getId());
        log.debug("Default role assigned to account: {}", savedAccount.getId());

        if (allowEmailRetry) {
            trySendVerification(savedAccount, LocalDateTime.now());
        } else {
            sendVerification(savedAccount, LocalDateTime.now());
        }

        return new RegisterResponse(
                savedAccount.getId(),
                savedAccount.getEmail(),
                savedAccount.getUsername(),
                "Registration successful. Please check your email to verify your account."
        );
    }

    @Override
    @Transactional
    public void resendVerification(String email) {
        AccountEntity account = accountRepository.findByEmailForUpdate(email.trim().toLowerCase(Locale.ROOT))
                .filter(AccountEntity::requiresEmailVerification)
                .orElse(null);
        if (account == null) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        if (emailVerificationTokenRepository.existsByAccountIdAndCreatedAtAfter(
                account.getId(), now.minusMinutes(VERIFICATION_RESEND_COOLDOWN_MINUTES))) {
            return;
        }

        trySendVerification(account, now);
    }

    private void trySendVerification(AccountEntity account, LocalDateTime now) {
        try {
            sendVerification(account, now);
        } catch (MailException exception) {
            log.warn("Could not resend verification email for account: {}", account.getId());
        }
    }

    private void sendVerification(AccountEntity account, LocalDateTime now) {
        String plainToken = SecureTokenGenerator.generateToken();
        String tokenHash = SecureTokenGenerator.hashToken(plainToken);

        EmailVerificationTokenEntity verificationToken = new EmailVerificationTokenEntity();
        verificationToken.setAccountId(account.getId());
        verificationToken.setTokenHash(tokenHash);
        verificationToken.setEmail(account.getEmail());
        verificationToken.setExpiresAt(now.plusHours(VERIFICATION_TOKEN_EXPIRATION_HOURS));
        emailVerificationTokenRepository.save(verificationToken);

        emailService.sendEmailVerificationEmail(account.getEmail(), plainToken);
        log.info("Verification email sent for account: {}", account.getId());
    }
}
