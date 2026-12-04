package org.n3gd0r.crm.gym.application.ports.in.usecase.trainer;

import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;

import java.time.LocalDate;
import java.util.List;

public interface TrainerUseCase extends AddTrainerUseCase, ModifyTrainerUseCase, GetTrainerUseCase {
    boolean matches(MatchProfile credentials);

    void changeActive(String username, boolean active);

    List<Training> getTrainings(String username, LocalDate fromDate, LocalDate toDate, String traineeName);
}
