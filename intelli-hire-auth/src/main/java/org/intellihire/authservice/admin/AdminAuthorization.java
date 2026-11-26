package org.intellihire.authservice.admin;

import lombok.RequiredArgsConstructor;
import org.intellihire.authservice.rbac.adapter.repository.AccountAuthorizationRepository;
import org.intellihire.authservice.shared.config.JwtAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class AdminAuthorization {

    private static final Set<String> SUPER_ADMIN_ROLES = Set.of("SUPER_ADMIN", "ROLE_SUPER_ADMIN");
    public static final Set<String> ADMIN_ROLES = Set.of("ADMIN", "ROLE_ADMIN", "SUPER_ADMIN", "ROLE_SUPER_ADMIN");

    private final AccountAuthorizationRepository accounts;

    public boolean isSuperAdmin() {
        return currentRoles().stream().anyMatch(SUPER_ADMIN_ROLES::contains);
    }

    public boolean isCurrentAccount(Long accountId) {
        return SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken actor
                && actor.getAccountId().equals(accountId);
    }

    public boolean isSuperAdminAccount(Long accountId) {
        return accounts.findRolesByAccountId(accountId).stream().anyMatch(SUPER_ADMIN_ROLES::contains);
    }

    public boolean isSuperAdminRole(String role) {
        return SUPER_ADMIN_ROLES.contains(role);
    }

    public boolean canReadAccount(Long accountId) {
        return hasPermission("admin:accounts:read") && (isSuperAdmin() || !isAdministrator(accountId));
    }

    public boolean canManage(String permission) {
        return hasPermissions(Set.of(permission), SUPER_ADMIN_ROLES);
    }

    public boolean hasPermission(String permission) {
        return hasPermissions(Set.of(permission), ADMIN_ROLES);
    }

    public boolean canLockAccounts() {
        return hasPermissions(Set.of("admin:accounts:read", "admin:accounts:lock"), ADMIN_ROLES);
    }

    private boolean hasPermissions(Set<String> requiredPermissions, Set<String> allowedRoles) {
        return SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken actor
                && accounts.findRolesByAccountId(actor.getAccountId()).stream().anyMatch(allowedRoles::contains)
                && accounts.findPermissionsByAccountId(actor.getAccountId()).containsAll(requiredPermissions);
    }

    public boolean isAdministrator(Long accountId) {
        return accounts.findRolesByAccountId(accountId).stream().anyMatch(ADMIN_ROLES::contains);
    }

    private List<String> currentRoles() {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken actor) {
            return accounts.findRolesByAccountId(actor.getAccountId());
        }
        return List.of();
    }
}
