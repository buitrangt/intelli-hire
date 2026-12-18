package org.intellihire.authservice.admin.usecase;

import org.intellihire.authservice.rbac.domain.AccountRoleEntity;

import java.util.List;

public interface AdminGetAccountRolesUseCase {
    List<AccountRoleEntity> execute(Long accountId);
}
