package org.n3gd0r.crm.gym.application.ports.in.command.training;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record CreateTrainingCommand(
        @NotBlank String traineeUsername,
        @NotBlank String trainerUsername,
        @NotBlank String name,
        @NotNull LocalDate trainingDate,
        @NotNull @Positive Integer duration) {
}
