package org.n3gd0r.crm.gym.application.ports.in.usecase.trainee;

import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.ports.in.query.training.TrainingCriteria;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;

import java.util.List;

public interface TraineeUseCase extends AddTraineeUseCase, GetTraineeUseCase, ModifyTraineeUseCase, RemoveTraineeUseCase {
    boolean matches(MatchProfile credentials);

    void changeActive(String username, boolean active);

    List<Training> getTrainings(String username, TrainingCriteria criteria);

    List<Trainer> getUnassignedTrainers(String username);

    List<Trainer> updateTrainers(String username, List<String> trainerUsernames);
}
