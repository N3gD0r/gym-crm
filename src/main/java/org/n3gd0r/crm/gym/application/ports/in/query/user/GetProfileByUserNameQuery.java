package org.n3gd0r.crm.gym.application.ports.in.query.user;

import jakarta.validation.constraints.NotBlank;

public record GetProfileByUserNameQuery(
        @NotBlank String username,
        @NotBlank String password) {
}
