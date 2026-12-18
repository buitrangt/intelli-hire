package org.intellihire.authservice.admin.adapter.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.account.domain.AccountStatus;
import org.intellihire.authservice.admin.AdminAuthorization;
import org.intellihire.authservice.admin.adapter.web.dto.*;
import org.intellihire.authservice.admin.usecase.*;
import org.intellihire.authservice.admin.usecase.command.*;
import org.intellihire.authservice.auth.adapter.web.dto.RegisterRequestDTO;
import org.intellihire.authservice.auth.usecase.RegisterUseCase;
import org.intellihire.authservice.auth.usecase.command.RegisterCommand;
import org.intellihire.authservice.rbac.adapter.repository.AccountRoleRepository;
import org.intellihire.authservice.rbac.domain.AccountRoleEntity;
import org.intellihire.authservice.shared.dto.ApiResponse;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.springframework.data.domain.Page;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.nio.charset.StandardCharsets;

@Slf4j
@RestController
@RequestMapping("/v1/admin/accounts")
@RequiredArgsConstructor
@Tag(name = "Admin - Accounts", description = "Admin account management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class AdminAccountController {

    private final AdminListAccountsUseCase adminListAccountsUseCase;
    private final AdminGetAccountUseCase adminGetAccountUseCase;
    private final AdminUpdateAccountStatusUseCase adminUpdateAccountStatusUseCase;
    private final AdminGetAccountRolesUseCase adminGetAccountRolesUseCase;
    private final AdminAssignRoleUseCase adminAssignRoleUseCase;
    private final AdminRemoveRoleUseCase adminRemoveRoleUseCase;
    private final AccountRoleRepository accountRoleRepository;
    private final AdminAuthorization authorization;
    private final AdminManageAccountUseCase manageAccount;
    private final RegisterUseCase registration;

    @PostMapping
    @PreAuthorize("@adminAuthorization.canManage('admin:accounts:create')")
    public ResponseEntity<ApiResponse<AccountResponseDTO>> createAccount(@Valid @RequestBody RegisterRequestDTO request) {
        if (request.getEmail().length() > 100
                || request.getPassword().getBytes(StandardCharsets.UTF_8).length > 72
                || request.getUsername().strip().length() < 3
                || (request.getFirstName() != null && request.getFirstName().length() > 50)
                || (request.getLastName() != null && request.getLastName().length() > 50)) {
            throw new BaseException(ErrorCode.INVALID_REQUEST);
        }
        RegisterCommand command = new RegisterCommand(request.getEmail(), request.getUsername(), request.getPassword(),
                request.getConfirmPassword(), request.getFirstName(), request.getLastName(), null, null);
        RegisterUseCase.RegisterResponse result;
        try {
            result = registration.provision(command);
        } catch (DataIntegrityViolationException exception) {
            throw new BaseException(ErrorCode.ACCOUNT_IDENTITY_CONFLICT, exception);
        }
        AccountEntity account = adminGetAccountUseCase.execute(result.accountId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(toAccountResponseDTO(account)));
    }

    @PutMapping("/{accountId}")
    @PreAuthorize("@adminAuthorization.canManage('admin:accounts:update')")
    public ResponseEntity<ApiResponse<AccountResponseDTO>> updateAccount(@PathVariable Long accountId,
            @Valid @RequestBody AdminUpdateAccountRequest request) {
        if (request.username().strip().length() < 3) {
            throw new BaseException(ErrorCode.INVALID_REQUEST);
        }
        AccountEntity account = manageAccount.update(accountId, request.email(), request.username());
        return ResponseEntity.ok(ApiResponse.success(toAccountResponseDTO(account)));
    }

    @DeleteMapping("/{accountId}")
    @PreAuthorize("@adminAuthorization.canManage('admin:accounts:delete')")
    public ResponseEntity<Void> deleteAccount(@PathVariable Long accountId) {
        manageAccount.delete(accountId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @PreAuthorize("@adminAuthorization.hasPermission('admin:accounts:read')")
    @Operation(summary = "List accounts", description = "Returns a paginated list of all accounts")
    public ResponseEntity<ApiResponse<Page<AccountResponseDTO>>> listAccounts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) String search
    ) {
        log.debug("Admin listing accounts: page={}, size={}", page, size);

        ListAccountsCommand command = new ListAccountsCommand(page, size, status, search, authorization.isSuperAdmin());
        Page<AccountEntity> accounts = adminListAccountsUseCase.execute(command);
        Set<Long> superAdminIds = accountRoleRepository.findAccountIdsWithSuperAdminRole();

        return ResponseEntity.ok(ApiResponse.success(accounts.map(a -> toAccountResponseDTO(a, superAdminIds))));
    }

    @GetMapping("/{accountId}")
    @PreAuthorize("@adminAuthorization.canReadAccount(#accountId)")
    @Operation(summary = "Get account", description = "Returns details of a specific account")
    public ResponseEntity<ApiResponse<AccountResponseDTO>> getAccount(@PathVariable Long accountId) {
        log.debug("Admin getting account: {}", accountId);

        AccountEntity account = adminGetAccountUseCase.execute(accountId);

        Set<Long> superAdminIds = authorization.isSuperAdminAccount(accountId) ? Set.of(accountId) : Set.of();
        return ResponseEntity.ok(ApiResponse.success(toAccountResponseDTO(account, superAdminIds)));
    }

    @GetMapping("/usernames")
    @PreAuthorize("@adminAuthorization.hasPermission('admin:accounts:read')")
    @Operation(summary = "Look up usernames for up to 100 visible accounts")
    public ResponseEntity<ApiResponse<Map<Long, String>>> getUsernames(@RequestParam(required = false) Set<Long> ids) {
        if (ids == null || ids.isEmpty() || ids.size() > 100 || ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new BaseException(ErrorCode.INVALID_REQUEST);
        }
        return ResponseEntity.ok(ApiResponse.success(adminListAccountsUseCase.findUsernames(ids, authorization.isSuperAdmin())));
    }

    @PatchMapping("/{accountId}/status")
    @PreAuthorize("@adminAuthorization.canLockAccounts() or @adminAuthorization.canManage('admin:accounts:update')")
    @Operation(summary = "Lock or unlock an account")
    public ResponseEntity<ApiResponse<AccountResponseDTO>> updateAccountStatus(
            @PathVariable Long accountId,
            @Valid @RequestBody UpdateAccountStatusRequestDTO requestDTO
    ) {
        log.info("Admin updating account {} status to {}", accountId, requestDTO.getStatus());

        UpdateAccountStatusCommand command = new UpdateAccountStatusCommand(
                accountId,
                requestDTO.getStatus(),
                requestDTO.getReason()
        );

        AccountEntity account = adminUpdateAccountStatusUseCase.execute(command);

        return ResponseEntity.ok(ApiResponse.success(toAccountResponseDTO(account)));
    }

    @GetMapping("/{accountId}/roles")
    @PreAuthorize("@adminAuthorization.canReadAccount(#accountId)")
    @Operation(summary = "Get account roles", description = "Returns roles assigned to an account")
    public ResponseEntity<ApiResponse<List<AccountRoleResponseDTO>>> getAccountRoles(@PathVariable Long accountId) {
        log.debug("Admin getting roles for account: {}", accountId);

        List<AccountRoleEntity> roles = adminGetAccountRolesUseCase.execute(accountId);

        List<AccountRoleResponseDTO> response = roles.stream()
                .map(this::toAccountRoleResponseDTO)
                .toList();

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{accountId}/roles")
    @PreAuthorize("@adminAuthorization.canManage('admin:roles:assign')")
    @Operation(summary = "Assign role to account", description = "Assigns a role to an account")
    public ResponseEntity<ApiResponse<Void>> assignRole(
            @PathVariable Long accountId,
            @Valid @RequestBody AssignRoleRequestDTO requestDTO
    ) {
        log.info("Admin assigning role {} to account {}", requestDTO.getRoleId(), accountId);

        AssignRoleCommand command = new AssignRoleCommand(
                accountId,
                requestDTO.getRoleId(),
                requestDTO.getExpiresAt()
        );

        adminAssignRoleUseCase.execute(command);

        return ResponseEntity.ok(ApiResponse.success("Role assigned successfully."));
    }

    @DeleteMapping("/{accountId}/roles/{roleId}")
    @PreAuthorize("@adminAuthorization.canManage('admin:roles:assign')")
    @Operation(summary = "Remove role from account", description = "Removes a role from an account")
    public ResponseEntity<Void> removeRole(
            @PathVariable Long accountId,
            @PathVariable Long roleId
    ) {
        log.info("Admin removing role {} from account {}", roleId, accountId);

        adminRemoveRoleUseCase.execute(accountId, roleId);

        return ResponseEntity.noContent().build();
    }

    private AccountResponseDTO toAccountResponseDTO(AccountEntity account) {
        return toAccountResponseDTO(account, Set.of());
    }

    private AccountResponseDTO toAccountResponseDTO(AccountEntity account, Set<Long> superAdminIds) {
        return AccountResponseDTO.builder()
                .id(account.getId())
                .email(account.getEmail())
                .username(account.getUsername())
                .status(account.getStatus())
                .failedLoginAttempts(account.getFailedLoginAttempts())
                .lastLoginAt(account.getLastLoginAt())
                .lockedAt(account.getLockedAt())
                .lockedReason(account.getLockedReason())
                .createdAt(account.getCreatedAt())
                .updatedAt(account.getUpdatedAt())
                .isSuperAdmin(superAdminIds.contains(account.getId()))
                .build();
    }

    private AccountRoleResponseDTO toAccountRoleResponseDTO(AccountRoleEntity accountRole) {
        return AccountRoleResponseDTO.builder()
                .roleId(accountRole.getRoleId())
                .roleName(accountRole.getRole() != null ? accountRole.getRole().getName() : null)
                .assignedAt(accountRole.getAssignedAt())
                .expiresAt(accountRole.getExpiresAt())
                .build();
    }
}
