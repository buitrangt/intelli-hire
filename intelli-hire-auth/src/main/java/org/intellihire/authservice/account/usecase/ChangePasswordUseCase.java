package org.intellihire.authservice.account.usecase;

import org.intellihire.authservice.account.usecase.command.ChangePasswordCommand;

public interface ChangePasswordUseCase {
    void execute(ChangePasswordCommand command);
}
