package org.n3gd0r.crm.gym.application.ports.in.usecase.training;

import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.ports.in.query.training.GetTrainingQuery;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;

public interface GetTrainingUseCase {
    Training getTraining(MatchProfile credentials, GetTrainingQuery query);
}
