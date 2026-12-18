package org.intellihire.authservice.admin.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.admin.usecase.command.CreateRoleCommand;
import org.intellihire.authservice.rbac.adapter.repository.RoleRepository;
import org.intellihire.authservice.rbac.domain.RoleEntity;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminCreateRoleUseCaseImpl implements AdminCreateRoleUseCase {

    private final RoleRepository roleRepository;
    private final AdminRolePermissionsUseCase rolePermissions;

    @Override
    @Transactional
    public RoleEntity execute(CreateRoleCommand command) {
        log.debug("Admin creating role: {}", command.name());

        String name = command.name().strip().toUpperCase(Locale.ROOT);
        if (roleRepository.existsByName(name)) {
            throw new RoleNameAlreadyExistsException();
        }

        RoleEntity role = new RoleEntity();
        role.setName(name);
        role.setDescription(command.description());
        role.setIsSystem(false);
        role.setIsActive(true);

        RoleEntity saved = roleRepository.save(role);
        if (!command.permissionIds().isEmpty()) {
            rolePermissions.update(saved.getId(), command.permissionIds());
        }

        log.info("Admin created role: {}", saved.getId());

        return saved;
    }

    private static class RoleNameAlreadyExistsException extends BaseException {
        RoleNameAlreadyExistsException() {
            super(ErrorCode.VALIDATION_ERROR, "Tên vai trò đã tồn tại");
        }
    }
}
