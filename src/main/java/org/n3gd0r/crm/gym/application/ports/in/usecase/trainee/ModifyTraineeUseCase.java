package org.n3gd0r.crm.gym.application.ports.in.usecase.trainee;

import org.n3gd0r.crm.gym.application.domain.model.TraineeProfile;
import org.n3gd0r.crm.gym.application.ports.in.command.trainee.UpdateTraineeCommand;

public interface ModifyTraineeUseCase {
    TraineeProfile modifyTrainee(String username, UpdateTraineeCommand command);
}
