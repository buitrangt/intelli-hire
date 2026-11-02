package org.aibles.intellihire.authservice.admin.usecase;

import org.aibles.intellihire.authservice.rbac.adapter.repository.RoleRepository;
import org.aibles.intellihire.authservice.rbac.domain.CannotDeleteSystemRoleException;
import org.aibles.intellihire.authservice.rbac.domain.RoleEntity;
import org.aibles.intellihire.authservice.rbac.domain.RoleNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminDeleteRoleUseCaseImplTest {

    @Mock
    private RoleRepository roleRepository;

    @InjectMocks
    private AdminDeleteRoleUseCaseImpl adminDeleteRoleUseCase;

    @Test
    @DisplayName("Should delete non-system role successfully")
    void execute_success() {
        RoleEntity role = new RoleEntity();
        role.setId(7L);
        role.setName("CUSTOM");
        role.setIsSystem(false);

        when(roleRepository.findById(7L)).thenReturn(Optional.of(role));

        adminDeleteRoleUseCase.execute(7L);

        verify(roleRepository).delete(role);
    }

    @Test
    @DisplayName("Should throw CannotDeleteSystemRoleException for system role")
    void execute_systemRole() {
        RoleEntity role = new RoleEntity();
        role.setId(1L);
        role.setName("ADMIN");
        role.setIsSystem(true);

        when(roleRepository.findById(1L)).thenReturn(Optional.of(role));

        assertThatThrownBy(() -> adminDeleteRoleUseCase.execute(1L))
                .isInstanceOf(CannotDeleteSystemRoleException.class);

        verify(roleRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Should throw RoleNotFoundException when role does not exist")
    void execute_notFound() {
        when(roleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminDeleteRoleUseCase.execute(999L))
                .isInstanceOf(RoleNotFoundException.class);
    }
}
