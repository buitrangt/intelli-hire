package org.intellihire.authservice.profile.usecase;

import org.intellihire.authservice.profile.domain.UserProfileEntity;
import org.intellihire.authservice.profile.usecase.command.UpdateProfileCommand;

public interface UpdateProfileUseCase {

    UserProfileEntity execute(UpdateProfileCommand command);
}
