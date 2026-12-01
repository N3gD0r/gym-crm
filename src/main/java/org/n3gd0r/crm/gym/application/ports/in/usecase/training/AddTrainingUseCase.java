package org.n3gd0r.crm.gym.application.ports.in.usecase.training;

import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.ports.in.command.training.CreateTrainingCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;

public interface AddTrainingUseCase {
    Training addTraining(MatchProfile credentials, CreateTrainingCommand command);
}
