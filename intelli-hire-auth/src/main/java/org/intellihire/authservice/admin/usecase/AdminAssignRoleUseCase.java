package org.intellihire.authservice.admin.usecase;

import org.intellihire.authservice.admin.usecase.command.AssignRoleCommand;

public interface AdminAssignRoleUseCase {
    void execute(AssignRoleCommand command);
}
