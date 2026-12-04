package org.n3gd0r.crm.gym.application.ports.in.command.trainer;

import jakarta.validation.constraints.NotBlank;

/**
 * Specialization is read-only after registration, so it is not part of the update.
 */
public record UpdateTrainerCommand(
        @NotBlank String firstname,
        @NotBlank String lastname,
        boolean active) {
}
