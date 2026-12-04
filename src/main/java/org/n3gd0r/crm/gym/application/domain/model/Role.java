package org.n3gd0r.crm.gym.application.domain.model;

public enum Role {
    TRAINEE,
    TRAINER;

    public static Role of(User user) {
        return user instanceof Trainee ? TRAINEE : TRAINER;
    }
}
