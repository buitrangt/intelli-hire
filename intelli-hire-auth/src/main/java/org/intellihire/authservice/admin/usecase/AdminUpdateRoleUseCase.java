package org.intellihire.authservice.admin.usecase;

import org.intellihire.authservice.admin.usecase.command.UpdateRoleCommand;
import org.intellihire.authservice.rbac.domain.RoleEntity;

public interface AdminUpdateRoleUseCase {
    RoleEntity execute(UpdateRoleCommand command);
}
