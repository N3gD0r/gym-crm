package org.n3gd0r.crm.gym.application.ports.in.usecase.trainer;

import org.n3gd0r.crm.gym.application.domain.model.TrainerProfile;
import org.n3gd0r.crm.gym.application.ports.in.command.trainer.UpdateTrainerCommand;

public interface ModifyTrainerUseCase {
    TrainerProfile updateTrainer(String username, UpdateTrainerCommand command);
}
