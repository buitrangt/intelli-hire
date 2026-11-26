package org.intellihire.authservice.admin.usecase;

import org.intellihire.authservice.admin.AdminAuthorization;
import org.intellihire.authservice.rbac.adapter.repository.PermissionRepository;
import org.intellihire.authservice.rbac.adapter.repository.RolePermissionRepository;
import org.intellihire.authservice.rbac.adapter.repository.RoleRepository;
import org.intellihire.authservice.rbac.domain.PermissionEntity;
import org.intellihire.authservice.rbac.domain.RoleEntity;
import org.intellihire.authservice.rbac.domain.RolePermissionEntity;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminRolePermissionsUseCaseTest {

    @Mock
    private RoleRepository roles;
    @Mock
    private PermissionRepository permissions;
    @Mock
    private RolePermissionRepository assignments;
    @Mock
    private AdminAuthorization authorization;
    @InjectMocks
    private AdminRolePermissionsUseCase useCase;

    @Test
    void replacesOnlyEditableAssignments() {
        when(roles.findByIdForUpdate(4L)).thenReturn(Optional.of(role("CUSTOM")));
        when(permissions.findAll()).thenReturn(List.of(
                permission(1L, "profiles:read:self", true),
                permission(2L, "admin:accounts:lock", true),
                permission(3L, "profiles:update:self", false)));
        var removed = assignment(1L);
        when(assignments.findByRoleId(4L)).thenReturn(List.of(removed, assignment(3L)));

        useCase.update(4L, Set.of(2L));

        verify(assignments).deleteAll(List.of(removed));
        verify(assignments).saveAll(argThat(rows -> {
            var iterator = rows.iterator();
            if (!iterator.hasNext()) return false;
            RolePermissionEntity row = iterator.next();
            return row.getRoleId().equals(4L) && row.getPermissionId().equals(2L) && !iterator.hasNext();
        }));
    }

    @Test
    void activeCatalogPermissionsCanBeAssignedToUserRole() {
        when(roles.findByIdForUpdate(4L)).thenReturn(Optional.of(role("USER")));
        when(permissions.findAll()).thenReturn(List.of(permission(2L, "admin:roles:assign", true)));

        useCase.update(4L, Set.of(2L));

        verify(assignments).saveAll(argThat(rows -> rows.iterator().next().getPermissionId().equals(2L)));
    }

    @Test
    void superAdminPermissionsRemainProtected() {
        when(roles.findByIdForUpdate(4L)).thenReturn(Optional.of(role("SUPER_ADMIN")));
        when(authorization.isSuperAdminRole("SUPER_ADMIN")).thenReturn(true);

        assertThatThrownBy(() -> useCase.update(4L, Set.of()))
                .isInstanceOfSatisfying(BaseException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ROLE_PERMISSIONS_PROTECTED));
        verifyNoInteractions(permissions, assignments);
    }

    private RoleEntity role(String name) {
        RoleEntity role = new RoleEntity();
        role.setName(name);
        return role;
    }

    private PermissionEntity permission(Long id, String code, boolean active) {
        PermissionEntity permission = new PermissionEntity();
        permission.setId(id);
        permission.setCode(code);
        permission.setIsActive(active);
        return permission;
    }

    private RolePermissionEntity assignment(Long permissionId) {
        RolePermissionEntity assignment = new RolePermissionEntity();
        assignment.setRoleId(4L);
        assignment.setPermissionId(permissionId);
        return assignment;
    }
}
