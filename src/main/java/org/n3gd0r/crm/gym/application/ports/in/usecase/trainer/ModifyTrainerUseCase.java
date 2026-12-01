package org.n3gd0r.crm.gym.application.ports.in.usecase.trainer;

import org.n3gd0r.crm.gym.application.ports.in.command.trainer.UpdateTrainerCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;

public interface ModifyTrainerUseCase {
    void updateTrainer(MatchProfile credentials, UpdateTrainerCommand command);
}
