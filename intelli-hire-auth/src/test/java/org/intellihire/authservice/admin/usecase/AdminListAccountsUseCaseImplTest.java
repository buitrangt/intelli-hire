package org.intellihire.authservice.admin.usecase;

import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.account.domain.AccountStatus;
import org.intellihire.authservice.admin.AdminAuthorization;
import org.intellihire.authservice.admin.usecase.command.ListAccountsCommand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminListAccountsUseCaseImplTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AdminListAccountsUseCaseImpl adminListAccountsUseCase;

    @Test
    @DisplayName("Should return paginated accounts")
    void execute_success() {
        AccountEntity account = new AccountEntity();
        account.setId(1L);
        account.setEmail("user@example.com");

        Page<AccountEntity> page = new PageImpl<>(List.of(account));
        when(accountRepository.findAdminAccounts(eq(true), eq(AdminAuthorization.ADMIN_ROLES),
                eq(AccountStatus.ACTIVE), eq("user"), any(Pageable.class))).thenReturn(page);

        ListAccountsCommand command = new ListAccountsCommand(0, 10, AccountStatus.ACTIVE, "user", true);
        Page<AccountEntity> result = adminListAccountsUseCase.execute(command);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getEmail()).isEqualTo("user@example.com");
        verify(accountRepository).findAdminAccounts(eq(true), eq(AdminAuthorization.ADMIN_ROLES),
                eq(AccountStatus.ACTIVE), eq("user"), any(Pageable.class));
    }
}
