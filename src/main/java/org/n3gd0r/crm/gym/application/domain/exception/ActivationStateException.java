package org.n3gd0r.crm.gym.application.domain.exception;

public class ActivationStateException extends RuntimeException {
    public ActivationStateException(String username, boolean active) {
        super("Profile %s is already %s".formatted(username, active ? "active" : "inactive"));
    }
}
