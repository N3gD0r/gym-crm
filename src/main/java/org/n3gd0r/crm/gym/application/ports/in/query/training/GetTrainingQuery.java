package org.n3gd0r.crm.gym.application.ports.in.query.training;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;

public record GetTrainingQuery(@NotNull @Positive Long trainingId) {
}
