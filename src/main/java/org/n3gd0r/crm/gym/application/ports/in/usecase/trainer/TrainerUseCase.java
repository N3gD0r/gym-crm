package org.n3gd0r.crm.gym.application.ports.in.usecase.trainer;

import java.util.List;
import java.time.LocalDate;
import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.ports.in.command.user.ChangeUserPasswordCommand;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;

public interface TrainerUseCase extends AddTrainerUseCase, ModifyTrainerUseCase, GetTrainerUseCase {
    boolean matches(MatchProfile credentials);
    void changePassword(ChangeUserPasswordCommand command);
    boolean toggleActive(MatchProfile credentials);
    List<Training> getTrainings(MatchProfile credentials, LocalDate fromDate, LocalDate toDate, String traineeName);
}
