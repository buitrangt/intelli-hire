package org.intellihire.authservice.admin.usecase;

import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.account.domain.AccountNotFoundException;
import org.intellihire.authservice.account.domain.AccountStatus;
import org.intellihire.authservice.admin.AdminAuthorization;
import org.intellihire.authservice.admin.usecase.command.UpdateAccountStatusCommand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUpdateAccountStatusUseCaseImplTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AdminAuthorization authorization;

    @InjectMocks
    private AdminUpdateAccountStatusUseCaseImpl adminUpdateAccountStatusUseCase;

    @Test
    @DisplayName("Should lock account when status is LOCKED")
    void execute_lockAccount() {
        AccountEntity account = new AccountEntity();
        account.setId(1L);
        account.setStatus(AccountStatus.ACTIVE);

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(authorization.canLockAccounts()).thenReturn(true);
        when(accountRepository.save(any(AccountEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateAccountStatusCommand command = new UpdateAccountStatusCommand(1L, AccountStatus.LOCKED, "Suspicious activity");
        AccountEntity updated = adminUpdateAccountStatusUseCase.execute(command);

        assertThat(updated.getStatus()).isEqualTo(AccountStatus.LOCKED);
        assertThat(updated.isLocked()).isTrue();
        assertThat(updated.getLockedReason()).isEqualTo("Suspicious activity");
        verify(accountRepository).save(account);
    }

    @Test
    @DisplayName("Should unlock account when status changes from LOCKED to ACTIVE")
    void execute_unlockAccount() {
        AccountEntity account = new AccountEntity();
        account.setId(1L);
        account.setStatus(AccountStatus.LOCKED);
        account.lock("Previous reason");

        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(authorization.canLockAccounts()).thenReturn(true);
        when(accountRepository.save(any(AccountEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateAccountStatusCommand command = new UpdateAccountStatusCommand(1L, AccountStatus.ACTIVE, null);
        AccountEntity updated = adminUpdateAccountStatusUseCase.execute(command);

        assertThat(updated.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(updated.isLocked()).isFalse();
        assertThat(updated.getLockedAt()).isNull();
        verify(accountRepository).save(account);
    }

    @Test
    @DisplayName("Should throw AccountNotFoundException when account does not exist")
    void execute_notFound() {
        when(accountRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());

        UpdateAccountStatusCommand command = new UpdateAccountStatusCommand(999L, AccountStatus.LOCKED, null);

        assertThatThrownBy(() -> adminUpdateAccountStatusUseCase.execute(command))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void execute_adminCannotLockAdministrator() {
        AccountEntity account = new AccountEntity();
        account.setId(1L);
        account.setStatus(AccountStatus.ACTIVE);
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(authorization.canLockAccounts()).thenReturn(true);
        when(authorization.isAdministrator(1L)).thenReturn(true);

        assertThatThrownBy(() -> adminUpdateAccountStatusUseCase.execute(
                new UpdateAccountStatusCommand(1L, AccountStatus.LOCKED, "Test")))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(account.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        verify(accountRepository, never()).save(any(AccountEntity.class));
    }
}
