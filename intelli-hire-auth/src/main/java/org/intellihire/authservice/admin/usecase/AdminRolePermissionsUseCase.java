package org.intellihire.authservice.admin.usecase;

import lombok.RequiredArgsConstructor;
import org.intellihire.authservice.admin.AdminAuthorization;
import org.intellihire.authservice.rbac.adapter.repository.PermissionRepository;
import org.intellihire.authservice.rbac.adapter.repository.RolePermissionRepository;
import org.intellihire.authservice.rbac.adapter.repository.RoleRepository;
import org.intellihire.authservice.rbac.domain.PermissionEntity;
import org.intellihire.authservice.rbac.domain.RoleEntity;
import org.intellihire.authservice.rbac.domain.RoleNotFoundException;
import org.intellihire.authservice.rbac.domain.RolePermissionEntity;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminRolePermissionsUseCase {

    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final RolePermissionRepository assignments;
    private final AdminAuthorization authorization;

    @Transactional(readOnly = true)
    public PermissionSelection get(Long roleId) {
        RoleEntity role = roles.findById(roleId).orElseThrow(RoleNotFoundException::new);
        boolean editable = !authorization.isSuperAdminRole(role.getName());
        Set<Long> selectedIds = assignedIds(assignments.findByRoleId(roleId));
        return new PermissionSelection(editable, permissionChoices(editable, selectedIds));
    }

    @Transactional(readOnly = true)
    public List<PermissionChoice> getCreateOptions() {
        return permissionChoices(true, Set.of()).stream().filter(PermissionChoice::assignable).toList();
    }

    @Transactional
    public void update(Long roleId, Set<Long> requestedIds) {
        RoleEntity role = roles.findByIdForUpdate(roleId).orElseThrow(RoleNotFoundException::new);
        if (authorization.isSuperAdminRole(role.getName())) {
            throw new BaseException(ErrorCode.ROLE_PERMISSIONS_PROTECTED);
        }

        Set<Long> assignableIds = permissions.findAll().stream()
                .filter(permission -> Boolean.TRUE.equals(permission.getIsActive()))
                .map(PermissionEntity::getId)
                .collect(Collectors.toSet());
        if (!assignableIds.containsAll(requestedIds)) {
            throw new BaseException(ErrorCode.ROLE_PERMISSION_NOT_ASSIGNABLE);
        }

        List<RolePermissionEntity> existing = assignments.findByRoleId(roleId);
        Set<Long> existingIds = assignedIds(existing);
        assignments.deleteAll(existing.stream()
                .filter(row -> assignableIds.contains(row.getPermissionId()) && !requestedIds.contains(row.getPermissionId()))
                .toList());
        assignments.saveAll(requestedIds.stream()
                .filter(permissionId -> !existingIds.contains(permissionId))
                .map(permissionId -> newAssignment(roleId, permissionId))
                .toList());
    }

    private List<PermissionChoice> permissionChoices(boolean editable, Set<Long> selectedIds) {
        return permissions.findAll(Sort.by("category", "code")).stream()
                .map(permission -> new PermissionChoice(permission.getId(), permission.getCode(), permission.getName(),
                        permission.getCategory(), selectedIds.contains(permission.getId()),
                        editable && Boolean.TRUE.equals(permission.getIsActive())))
                .toList();
    }

    private Set<Long> assignedIds(List<RolePermissionEntity> rows) {
        return rows.stream().map(RolePermissionEntity::getPermissionId).collect(Collectors.toSet());
    }

    private RolePermissionEntity newAssignment(Long roleId, Long permissionId) {
        RolePermissionEntity assignment = new RolePermissionEntity();
        assignment.setRoleId(roleId);
        assignment.setPermissionId(permissionId);
        return assignment;
    }

    public record PermissionSelection(boolean editable, List<PermissionChoice> permissions) {}

    public record PermissionChoice(Long id, String code, String name, String category, boolean selected, boolean assignable) {}
}
