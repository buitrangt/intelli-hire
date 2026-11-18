package org.intellihire.authservice.auth.usecase;

import org.intellihire.authservice.auth.usecase.command.ForgotPasswordCommand;

public interface ForgotPasswordUseCase {
    ForgotPasswordResponse execute(ForgotPasswordCommand command);

    record ForgotPasswordResponse(
            String message
    ) {
    }
}
