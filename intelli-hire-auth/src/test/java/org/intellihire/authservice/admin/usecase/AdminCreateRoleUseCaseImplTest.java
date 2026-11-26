package org.intellihire.authservice.admin.usecase;

import org.intellihire.authservice.admin.usecase.command.CreateRoleCommand;
import org.intellihire.authservice.rbac.adapter.repository.RoleRepository;
import org.intellihire.authservice.rbac.domain.RoleEntity;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminCreateRoleUseCaseImplTest {

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private AdminRolePermissionsUseCase rolePermissions;

    @InjectMocks
    private AdminCreateRoleUseCaseImpl adminCreateRoleUseCase;

    @Test
    @DisplayName("Should create a role and grant its selected permissions")
    void execute_success() {
        when(roleRepository.save(any(RoleEntity.class))).thenAnswer(invocation -> {
            RoleEntity role = invocation.getArgument(0);
            role.setId(10L);
            return role;
        });

        RoleEntity saved = adminCreateRoleUseCase.execute(
                new CreateRoleCommand("interviewer", "Conduct interviews", Set.of(1L, 2L)));

        ArgumentCaptor<RoleEntity> captor = ArgumentCaptor.forClass(RoleEntity.class);
        verify(roleRepository).save(captor.capture());

        RoleEntity toSave = captor.getValue();
        assertThat(toSave.getName()).isEqualTo("INTERVIEWER");
        assertThat(toSave.getDescription()).isEqualTo("Conduct interviews");
        assertThat(toSave.getIsSystem()).isFalse();
        assertThat(toSave.getIsActive()).isTrue();
        assertThat(saved.getId()).isEqualTo(10L);
        verify(rolePermissions).update(10L, Set.of(1L, 2L));
    }

    @Test
    @DisplayName("Should throw when role name already exists")
    void execute_nameAlreadyExists() {
        when(roleRepository.existsByName("ADMIN")).thenReturn(true);

        assertThatThrownBy(() -> adminCreateRoleUseCase.execute(new CreateRoleCommand(" admin ", null, Set.of())))
                .isInstanceOf(BaseException.class)
                .satisfies(ex -> assertThat(((BaseException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.VALIDATION_ERROR));

        verify(roleRepository, never()).save(any());
    }
}
