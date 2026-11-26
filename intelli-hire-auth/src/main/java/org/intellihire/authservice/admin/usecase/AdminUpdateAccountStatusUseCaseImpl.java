package org.intellihire.authservice.admin.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.account.domain.AccountNotFoundException;
import org.intellihire.authservice.account.domain.AccountStatus;
import org.intellihire.authservice.admin.AdminAuthorization;
import org.intellihire.authservice.admin.usecase.command.UpdateAccountStatusCommand;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUpdateAccountStatusUseCaseImpl implements AdminUpdateAccountStatusUseCase {

    private final AccountRepository accountRepository;
    private final AdminAuthorization authorization;

    @Override
    @Transactional
    public AccountEntity execute(UpdateAccountStatusCommand command) {
        log.debug("Admin updating account status: accountId={}, status={}",
                command.accountId(), command.status());

        AccountEntity account = accountRepository.findByIdForUpdate(command.accountId())
                .orElseThrow(AccountNotFoundException::new);

        AccountStatus previousStatus = account.getStatus();
        boolean canLockOrUnlock = authorization.canLockAccounts()
                && !authorization.isAdministrator(account.getId());
        if (!canLockOrUnlock && !authorization.canManage("admin:accounts:update")) {
            throw new AccessDeniedException("Không có quyền cập nhật trạng thái tài khoản này");
        }

        account.setStatus(command.status());

        if (command.status() == AccountStatus.LOCKED) {
            account.lock(command.reason());
        } else if (previousStatus == AccountStatus.LOCKED && command.status() == AccountStatus.ACTIVE) {
            account.unlock();
        }

        AccountEntity saved = accountRepository.save(account);

        log.info("Admin updated account {} status from {} to {}",
                command.accountId(), previousStatus, command.status());

        return saved;
    }
}
