package org.intellihire.authservice.auth.usecase;

import org.intellihire.authservice.auth.usecase.command.RegisterCommand;

public interface RegisterUseCase {
    RegisterResponse execute(RegisterCommand command);

    RegisterResponse provision(RegisterCommand command);

    void resendVerification(String email);

    record RegisterResponse(
            Long accountId,
            String email,
            String username,
            String message
    ) {
    }
}
