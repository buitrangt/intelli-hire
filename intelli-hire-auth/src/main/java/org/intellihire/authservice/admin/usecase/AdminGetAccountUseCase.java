package org.intellihire.authservice.admin.usecase;

import org.intellihire.authservice.account.domain.AccountEntity;

public interface AdminGetAccountUseCase {
    AccountEntity execute(Long accountId);
}
