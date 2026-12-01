package org.n3gd0r.crm.gym.application.ports.out.training;

import org.n3gd0r.crm.gym.application.domain.model.Training;
import org.n3gd0r.crm.gym.application.ports.in.query.training.TrainingCriteria;
import org.n3gd0r.crm.gym.application.ports.out.GymRepository;

import java.time.LocalDate;
import java.util.List;

public interface TrainingRepository extends GymRepository<Training, Long> {
    List<Training> findByTrainee(String username, TrainingCriteria criteria);

    List<Training> findByTrainer(String username, LocalDate fromDate, LocalDate toDate, String traineeName);
}
