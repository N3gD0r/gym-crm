package org.n3gd0r.crm.gym.application.ports.in.usecase.trainee;

import java.util.List;
import org.n3gd0r.crm.gym.application.domain.model.Trainer;
import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.ports.in.command.user.ChangeUserPasswordCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;
import org.n3gd0r.crm.gym.application.ports.in.query.training.TrainingCriteria;

public interface TraineeUseCase extends AddTraineeUseCase, GetTraineeUseCase, ModifyTraineeUseCase, RemoveTraineeUseCase {
    boolean matches(MatchProfile credentials);
    void changePassword(ChangeUserPasswordCommand command);
    boolean toggleActive(MatchProfile credentials);
    List<Training> getTrainings(MatchProfile credentials, TrainingCriteria criteria);
    List<Trainer> getUnassignedTrainers(MatchProfile credentials);
    List<Trainer> updateTrainers(MatchProfile credentials, List<String> trainerUsernames);
}
