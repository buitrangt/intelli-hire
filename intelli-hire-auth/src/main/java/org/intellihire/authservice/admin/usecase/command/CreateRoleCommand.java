package org.intellihire.authservice.admin.usecase.command;

import java.util.Set;

public record CreateRoleCommand(
        String name,
        String description,
        Set<Long> permissionIds
) {
}
