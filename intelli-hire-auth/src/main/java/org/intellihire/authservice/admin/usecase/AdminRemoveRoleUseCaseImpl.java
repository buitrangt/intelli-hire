package org.intellihire.authservice.admin.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.admin.AdminAuthorization;
import org.intellihire.authservice.rbac.adapter.repository.AccountRoleRepository;
import org.intellihire.authservice.rbac.domain.RoleNotFoundException;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminRemoveRoleUseCaseImpl implements AdminRemoveRoleUseCase {

    private final AccountRoleRepository accountRoleRepository;
    private final AdminAuthorization authorization;

    @Override
    @Transactional
    public void execute(Long accountId, Long roleId) {
        log.debug("Admin removing role {} from account {}", roleId, accountId);

        if (authorization.isCurrentAccount(accountId)) {
            var assignment = accountRoleRepository.findByAccountIdAndRoleId(accountId, roleId)
                    .orElseThrow(RoleNotFoundException::new);
            if (authorization.isSuperAdminRole(assignment.getRole().getName())) {
                throw new BaseException(ErrorCode.ADMIN_OWN_ROLE_PROTECTED);
            }
        } else if (!accountRoleRepository.existsByAccountIdAndRoleId(accountId, roleId)) {
            throw new RoleNotFoundException();
        }

        accountRoleRepository.deleteByAccountIdAndRoleId(accountId, roleId);

        log.info("Admin removed role {} from account {}", roleId, accountId);
    }
}
