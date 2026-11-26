package org.intellihire.authservice.account.adapter.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.adapter.web.dto.ChangePasswordRequestDTO;
import org.intellihire.authservice.account.domain.AccountNotFoundException;
import org.intellihire.authservice.shared.dto.ApiResponse;
import org.intellihire.authservice.account.usecase.ChangePasswordUseCase;
import org.intellihire.authservice.account.usecase.command.ChangePasswordCommand;
import org.intellihire.authservice.shared.config.JwtAuthenticationToken;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/v1/accounts")
@RequiredArgsConstructor
@Tag(name = "Account", description = "Account management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class AccountController {

    private final ChangePasswordUseCase changePasswordUseCase;
    private final AccountRepository accountRepository;

    @GetMapping("/me/password")
    @PreAuthorize("@accountAuthorizationRepository.hasPermission(principal.accountId, 'accounts:read:self')")
    public ResponseEntity<ApiResponse<PasswordStatus>> getPasswordStatus(
            @AuthenticationPrincipal JwtAuthenticationToken authentication
    ) {
        var account = accountRepository.findById(authentication.getAccountId())
                .orElseThrow(AccountNotFoundException::new);
        return ResponseEntity.ok(ApiResponse.success(new PasswordStatus(
                account.getPassword() != null, account.getEmail(),
                account.getPassword() != null && !account.requiresEmailVerification())));
    }

    public record PasswordStatus(@JsonProperty("has_password") boolean hasPassword, String email,
                                 @JsonProperty("can_sign_in_with_password") boolean canSignInWithPassword) {}

    @PostMapping("/me/change-password")
    @PreAuthorize("@accountAuthorizationRepository.hasPermission(principal.accountId, 'accounts:update:self')")
    @Operation(summary = "Change password", description = "Changes the authenticated user's password. Revokes all active sessions after success.")
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal JwtAuthenticationToken authentication,
            @Valid @RequestBody ChangePasswordRequestDTO requestDTO
    ) {
        log.info("Password change request for account: {}", authentication.getAccountId());

        ChangePasswordCommand command = new ChangePasswordCommand(
                authentication.getAccountId(),
                requestDTO.getCurrentPassword(),
                requestDTO.getNewPassword(),
                requestDTO.getConfirmPassword()
        );

        changePasswordUseCase.execute(command);

        return ResponseEntity.noContent().build();
    }
}
