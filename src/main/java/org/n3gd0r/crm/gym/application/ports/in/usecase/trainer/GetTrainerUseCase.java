package org.n3gd0r.crm.gym.application.ports.in.usecase.trainer;

import org.n3gd0r.crm.gym.application.domain.model.TrainerProfile;

public interface GetTrainerUseCase {
    TrainerProfile getTrainer(String username);
}
