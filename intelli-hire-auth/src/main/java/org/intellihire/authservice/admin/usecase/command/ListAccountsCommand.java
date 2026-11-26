package org.intellihire.authservice.admin.usecase.command;

import org.intellihire.authservice.account.domain.AccountStatus;

public record ListAccountsCommand(
        int page,
        int size,
        AccountStatus status,
        String search,
        boolean includeAdministrators
) {
}
