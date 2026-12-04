package org.n3gd0r.crm.gym.adapters.ports.in.web.request;

import jakarta.validation.constraints.NotNull;

public record ActivationRequest(
        @NotNull Boolean isActive) {
}
