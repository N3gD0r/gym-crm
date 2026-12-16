package org.n3gd0r.crm.gym.application.domain.service;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.n3gd0r.crm.gym.application.domain.exception.AuthenticationException;
import org.n3gd0r.crm.gym.application.domain.exception.TraineeNotFoundException;
import org.n3gd0r.crm.gym.application.domain.exception.TrainerNotFoundException;
import org.n3gd0r.crm.gym.application.domain.model.*;
import org.n3gd0r.crm.gym.application.ports.in.query.user.MatchProfile;
import org.n3gd0r.crm.gym.application.ports.out.trainee.TraineeRepository;
import org.n3gd0r.crm.gym.application.ports.out.trainer.TrainerRepository;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.password.PasswordEncoder;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProfileAuthentication {
    private final TraineeRepository trainees;
    private final TrainerRepository trainers;
    private final InputValidation validation;
    private final PasswordEncoder passwordEncoder;

    public Trainee trainee(MatchProfile credentials) {
        validation.validate(credentials);
        return require(trainees.findByUsername(credentials.username()), credentials);
    }

    public Trainer trainer(MatchProfile credentials) {
        validation.validate(credentials);
        return require(trainers.findByUsername(credentials.username()), credentials);
    }

    public User participant(MatchProfile credentials) {
        validation.validate(credentials);
        Optional<? extends User> profile = trainees.findByUsername(credentials.username());
        if (profile.isEmpty()) {
            profile = trainers.findByUsername(credentials.username());
        }
        return require(profile, credentials);
    }

    /**
     * Resolves the trainee of an already authenticated username.
     */
    public Trainee trainee(String username) {
        return trainees.findByUsername(username).orElseThrow(() -> new TraineeNotFoundException(username));
    }

    /**
     * Resolves the trainer of an already authenticated username.
     */
    public Trainer trainer(String username) {
        return trainers.findByUsername(username).orElseThrow(() -> new TrainerNotFoundException(username));
    }

    public boolean matches(User user, MatchProfile credentials) {
        return user != null && user.getPassword() != null
                && passwordEncoder.matches(credentials.password(), user.getPassword());
    }

    public <T extends User> T withoutPassword(T profile) {
        profile.setPassword(null);
        return profile;
    }

    private <T extends User> T require(Optional<T> profile, MatchProfile credentials) {
        if (profile.isEmpty() || !matches(profile.get(), credentials)) {
            log.warn("Profile authentication failed");
            throw new AuthenticationException();
        }
        return profile.get();
    }
}
