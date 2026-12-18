package org.intellihire.authservice.admin.usecase.command;

import org.intellihire.authservice.account.domain.AccountStatus;

public record UpdateAccountStatusCommand(
        Long accountId,
        AccountStatus status,
        String reason
) {
}
