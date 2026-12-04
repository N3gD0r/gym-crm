package org.n3gd0r.crm.gym.adapters.ports.in.web.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.n3gd0r.crm.gym.application.domain.model.TrainingType;

public record TrainerRegistrationRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotNull TrainingType specialization) {
}
