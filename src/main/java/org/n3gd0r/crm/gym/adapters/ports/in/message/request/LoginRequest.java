package org.n3gd0r.crm.gym.adapters.ports.in.message.request;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String username, @NotBlank String password) {
}
