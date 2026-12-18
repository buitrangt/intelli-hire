package org.intellihire.authservice.profile.usecase;

import org.intellihire.authservice.profile.domain.UserProfileEntity;

public interface GetProfileUseCase {

    UserProfileEntity execute(Long accountId);
}
