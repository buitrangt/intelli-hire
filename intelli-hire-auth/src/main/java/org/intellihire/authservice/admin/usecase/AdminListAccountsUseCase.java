package org.intellihire.authservice.admin.usecase;

import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.admin.usecase.command.ListAccountsCommand;
import org.springframework.data.domain.Page;

import java.util.Map;
import java.util.Set;

public interface AdminListAccountsUseCase {
    Page<AccountEntity> execute(ListAccountsCommand command);

    Map<Long, String> findUsernames(Set<Long> accountIds, boolean includeAdministrators);
}
