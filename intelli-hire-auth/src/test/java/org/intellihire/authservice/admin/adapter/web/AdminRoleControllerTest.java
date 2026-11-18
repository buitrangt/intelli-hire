package org.aibles.intellihire.authservice.admin.adapter.web;

import org.aibles.intellihire.authservice.admin.adapter.web.dto.CreateRoleRequestDTO;
import org.aibles.intellihire.authservice.admin.adapter.web.dto.RoleResponseDTO;
import org.aibles.intellihire.authservice.admin.adapter.web.dto.UpdateRoleRequestDTO;
import org.aibles.intellihire.authservice.admin.usecase.*;
import org.aibles.intellihire.authservice.admin.usecase.command.CreateRoleCommand;
import org.aibles.intellihire.authservice.admin.usecase.command.UpdateRoleCommand;
import org.aibles.intellihire.authservice.rbac.domain.RoleEntity;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminRoleControllerTest {

    @Mock
    private AdminListRolesUseCase adminListRolesUseCase;

    @Mock
    private AdminCreateRoleUseCase adminCreateRoleUseCase;

    @Mock
    private AdminUpdateRoleUseCase adminUpdateRoleUseCase;

    @Mock
    private AdminDeleteRoleUseCase adminDeleteRoleUseCase;

    @InjectMocks
    private AdminRoleController adminRoleController;

    @Test
    @DisplayName("Should return paginated roles")
    void listRoles_success() {
        RoleEntity role = new RoleEntity();
        role.setId(1L);
        role.setName("ADMIN");
        role.setIsSystem(true);
        role.setIsActive(true);

        when(adminListRolesUseCase.execute(0, 20)).thenReturn(new PageImpl<>(List.of(role)));

        ResponseEntity<ApiResponse<Page<RoleResponseDTO>>> response =
                adminRoleController.listRoles(0, 20);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getData().getContent()).hasSize(1);
        assertThat(response.getBody().getData().getContent().get(0).getName()).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("Should create role and return 201")
    void createRole_success() {
        CreateRoleRequestDTO request = new CreateRoleRequestDTO();
        request.setName("custom");
        request.setDescription("Custom role");

        RoleEntity role = new RoleEntity();
        role.setId(10L);
        role.setName("CUSTOM");
        role.setDescription("Custom role");
        role.setIsSystem(false);
        role.setIsActive(true);

        when(adminCreateRoleUseCase.execute(any(CreateRoleCommand.class))).thenReturn(role);

        ResponseEntity<ApiResponse<RoleResponseDTO>> response = adminRoleController.createRole(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getData().getId()).isEqualTo(10L);
        assertThat(response.getBody().getData().getName()).isEqualTo("CUSTOM");
    }

    @Test
    @DisplayName("Should update role")
    void updateRole_success() {
        UpdateRoleRequestDTO request = new UpdateRoleRequestDTO();
        request.setName("custom2");
        request.setDescription("Updated");
        request.setIsActive(false);

        RoleEntity role = new RoleEntity();
        role.setId(10L);
        role.setName("CUSTOM2");
        role.setDescription("Updated");
        role.setIsActive(false);

        when(adminUpdateRoleUseCase.execute(any(UpdateRoleCommand.class))).thenReturn(role);

        ResponseEntity<ApiResponse<RoleResponseDTO>> response =
                adminRoleController.updateRole(10L, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getData().getName()).isEqualTo("CUSTOM2");
        assertThat(response.getBody().getData().getIsActive()).isFalse();
    }

    @Test
    @DisplayName("Should delete role and return 204")
    void deleteRole_success() {
        ResponseEntity<Void> response = adminRoleController.deleteRole(10L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(adminDeleteRoleUseCase).execute(10L);
    }
}
