package org.aibles.intellihire.authservice.admin.adapter.web;

import org.aibles.intellihire.authservice.admin.adapter.web.dto.PermissionResponseDTO;
import org.aibles.intellihire.authservice.admin.usecase.AdminListPermissionsUseCase;
import org.aibles.intellihire.authservice.rbac.domain.PermissionEntity;
import org.aibles.intellihire.authservice.shared.dto.ApiResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminPermissionControllerTest {

    @Mock
    private AdminListPermissionsUseCase adminListPermissionsUseCase;

    @InjectMocks
    private AdminPermissionController adminPermissionController;

    @Test
    @DisplayName("Should return paginated permissions")
    void listPermissions_success() {
        PermissionEntity permission = new PermissionEntity();
        permission.setId(1L);
        permission.setCode("admin:permissions:read");
        permission.setName("Read permissions");
        permission.setDescription("View all permissions");
        permission.setCategory("admin:permissions");
        permission.setIsActive(true);

        when(adminListPermissionsUseCase.execute(0, 50))
                .thenReturn(new PageImpl<>(List.of(permission)));

        ResponseEntity<ApiResponse<Page<PermissionResponseDTO>>> response =
                adminPermissionController.listPermissions(0, 50);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        PermissionResponseDTO dto = response.getBody().getData().getContent().get(0);
        assertThat(dto.getCode()).isEqualTo("admin:permissions:read");
        assertThat(dto.getIsActive()).isTrue();
    }
}
