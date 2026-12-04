package org.n3gd0r.crm.gym.application.ports.in.usecase.training;

import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.domain.model.TrainingType;
import org.n3gd0r.crm.gym.application.ports.in.query.training.GetTrainingQuery;

import java.util.List;

public interface GetTrainingUseCase {
    Training getTraining(GetTrainingQuery query);

    List<TrainingType> getTrainingTypes();
}
