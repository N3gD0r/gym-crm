package org.n3gd0r.crm.gym.application.ports.in.usecase.trainee;

import org.n3gd0r.crm.gym.application.ports.in.command.trainee.UpdateTraineeCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;

public interface ModifyTraineeUseCase {
    void modifyTrainee(MatchProfile credentials, UpdateTraineeCommand command);
}
