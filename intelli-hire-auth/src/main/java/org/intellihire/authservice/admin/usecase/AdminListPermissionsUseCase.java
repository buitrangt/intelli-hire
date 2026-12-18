package org.intellihire.authservice.admin.usecase;

import org.intellihire.authservice.rbac.domain.PermissionEntity;
import org.springframework.data.domain.Page;

public interface AdminListPermissionsUseCase {
    Page<PermissionEntity> execute(int page, int size);
}
