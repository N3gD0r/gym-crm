package org.n3gd0r.crm.gym.adapters.ports.in.web.response;

import org.n3gd0r.crm.gym.application.domain.model.TrainingType;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDate;

@Relation(itemRelation = "training", collectionRelation = "trainings")
public record TraineeTrainingResponse(
        String trainingName,
        LocalDate trainingDate,
        TrainingType trainingType,
        Integer trainingDuration,
        String trainerName) {
}
