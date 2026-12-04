package org.n3gd0r.crm.gym.adapters.ports.in.web.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * The specialization is read-only and therefore cannot be sent here.
 */
public record UpdateTrainerRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotNull Boolean isActive) {
}
