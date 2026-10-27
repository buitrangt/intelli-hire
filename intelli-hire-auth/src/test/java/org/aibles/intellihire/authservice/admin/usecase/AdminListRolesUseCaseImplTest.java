package org.aibles.intellihire.authservice.admin.usecase;

import org.aibles.intellihire.authservice.rbac.adapter.repository.RoleRepository;
import org.aibles.intellihire.authservice.rbac.domain.RoleEntity;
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
class AdminListRolesUseCaseImplTest {

    @Mock
    private RoleRepository roleRepository;

    @InjectMocks
    private AdminListRolesUseCaseImpl adminListRolesUseCase;

    @Test
    @DisplayName("Should return paginated roles")
    void execute_success() {
        RoleEntity role = new RoleEntity();
        role.setId(1L);
        role.setName("ADMIN");

        when(roleRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(role)));

        Page<RoleEntity> result = adminListRolesUseCase.execute(0, 20);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getName()).isEqualTo("ADMIN");
        verify(roleRepository).findAll(any(Pageable.class));
    }
}
