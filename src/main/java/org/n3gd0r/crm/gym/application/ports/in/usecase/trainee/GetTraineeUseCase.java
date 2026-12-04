package org.n3gd0r.crm.gym.application.ports.in.usecase.trainee;

import org.n3gd0r.crm.gym.application.domain.model.TraineeProfile;

public interface GetTraineeUseCase {
    TraineeProfile getTrainee(String username);
}
