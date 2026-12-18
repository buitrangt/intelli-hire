package org.intellihire.authservice.admin.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.admin.AdminAuthorization;
import org.intellihire.authservice.admin.usecase.command.ListAccountsCommand;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminListAccountsUseCaseImpl implements AdminListAccountsUseCase {

    private final AccountRepository accountRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<AccountEntity> execute(ListAccountsCommand command) {
        log.debug("Admin listing accounts: page={}, size={}, status={}",
                command.page(), command.size(), command.status());

        Pageable pageable = PageRequest.of(
                command.page(),
                command.size(),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        String search = command.search() == null ? "" : command.search().strip().toLowerCase(Locale.ROOT);
        return accountRepository.findAdminAccounts(command.includeAdministrators(), AdminAuthorization.ADMIN_ROLES,
                command.status(), search, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, String> findUsernames(Set<Long> accountIds, boolean includeAdministrators) {
        return accountRepository.findAdminAccountUsernames(accountIds, includeAdministrators, AdminAuthorization.ADMIN_ROLES)
                .stream()
                .collect(Collectors.toMap(AccountRepository.AccountUsername::getId, AccountRepository.AccountUsername::getUsername));
    }
}
