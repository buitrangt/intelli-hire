package org.intellihire.authservice.admin.usecase;

import org.intellihire.authservice.admin.usecase.command.CreateRoleCommand;
import org.intellihire.authservice.rbac.domain.RoleEntity;

public interface AdminCreateRoleUseCase {
    RoleEntity execute(CreateRoleCommand command);
}
