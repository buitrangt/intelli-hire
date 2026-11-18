package org.intellihire.authservice.account.usecase;

import org.intellihire.authservice.account.usecase.command.DeleteAccountCommand;

public interface DeleteAccountUseCase {
    void execute(DeleteAccountCommand command);
}
