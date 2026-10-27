package org.aibles.intellihire.authservice.admin.usecase;

import org.aibles.intellihire.authservice.admin.usecase.command.UpdateRoleCommand;
import org.aibles.intellihire.authservice.rbac.adapter.repository.RoleRepository;
import org.aibles.intellihire.authservice.rbac.domain.RoleEntity;
import org.aibles.intellihire.authservice.rbac.domain.RoleNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUpdateRoleUseCaseImplTest {

    @Mock
    private RoleRepository roleRepository;

    @InjectMocks
    private AdminUpdateRoleUseCaseImpl adminUpdateRoleUseCase;

    @Test
    @DisplayName("Should update role fields successfully")
    void execute_success() {
        RoleEntity role = new RoleEntity();
        role.setId(5L);
        role.setName("CUSTOM");
        role.setDescription("Old");
        role.setIsActive(true);

        when(roleRepository.findById(5L)).thenReturn(Optional.of(role));
        when(roleRepository.save(any(RoleEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RoleEntity updated = adminUpdateRoleUseCase.execute(
                new UpdateRoleCommand(5L, "custom_v2", "New desc", false));

        assertThat(updated.getName()).isEqualTo("CUSTOM_V2");
        assertThat(updated.getDescription()).isEqualTo("New desc");
        assertThat(updated.getIsActive()).isFalse();
        verify(roleRepository).save(role);
    }

    @Test
    @DisplayName("Should throw RoleNotFoundException when role does not exist")
    void execute_notFound() {
        when(roleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminUpdateRoleUseCase.execute(
                new UpdateRoleCommand(999L, "X", null, null)))
                .isInstanceOf(RoleNotFoundException.class);
    }
}
