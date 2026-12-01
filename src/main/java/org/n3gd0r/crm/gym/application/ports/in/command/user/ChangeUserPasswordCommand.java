package org.n3gd0r.crm.gym.application.ports.in.command.user;

import jakarta.validation.constraints.NotBlank;

public record ChangeUserPasswordCommand(@NotBlank String username, @NotBlank String password,
                                        @NotBlank String newPassword) {
}
