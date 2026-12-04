package org.n3gd0r.crm.gym.application.ports.in.usecase.user;

import org.n3gd0r.crm.gym.application.domain.model.AuthenticatedUser;
import org.n3gd0r.crm.gym.application.ports.in.command.user.ChangeUserPasswordCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;

public interface UserAuthenticationUseCase {
    AuthenticatedUser login(MatchProfile credentials);

    void changePassword(ChangeUserPasswordCommand command);
}
