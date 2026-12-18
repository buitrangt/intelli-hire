package org.intellihire.authservice.admin.usecase;

import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.admin.usecase.command.UpdateAccountStatusCommand;

public interface AdminUpdateAccountStatusUseCase {
    AccountEntity execute(UpdateAccountStatusCommand command);
}
