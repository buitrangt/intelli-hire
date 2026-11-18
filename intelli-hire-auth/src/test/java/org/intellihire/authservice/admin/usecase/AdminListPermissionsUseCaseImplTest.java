package org.aibles.intellihire.authservice.admin.usecase;

import org.aibles.intellihire.authservice.rbac.adapter.repository.PermissionRepository;
import org.aibles.intellihire.authservice.rbac.domain.PermissionEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminListPermissionsUseCaseImplTest {

    @Mock
    private PermissionRepository permissionRepository;

    @InjectMocks
    private AdminListPermissionsUseCaseImpl adminListPermissionsUseCase;

    @Test
    @DisplayName("Should return paginated permissions")
    void execute_success() {
        PermissionEntity permission = new PermissionEntity();
        permission.setId(1L);
        permission.setCode("admin:roles:read");
        permission.setName("Read roles");

        when(permissionRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(permission)));

        Page<PermissionEntity> result = adminListPermissionsUseCase.execute(0, 50);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getCode()).isEqualTo("admin:roles:read");
        verify(permissionRepository).findAll(any(Pageable.class));
    }
}
